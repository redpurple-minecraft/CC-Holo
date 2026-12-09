package sh.lem.ccholo.objects.renderers

import com.mojang.blaze3d.ProjectionType
import com.mojang.blaze3d.buffers.GpuBufferSlice
import com.mojang.blaze3d.pipeline.TextureTarget
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.textures.GpuTextureView
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap
import it.unimi.dsi.fastutil.longs.LongOpenHashSet
import net.minecraft.client.renderer.Projection
import net.minecraft.client.renderer.ProjectionMatrixBuffer
import net.neoforged.api.distmarker.Dist
import net.neoforged.api.distmarker.OnlyIn
import sh.lem.ccholo.CCHolo
import sh.lem.ccholo.canvas.CanvasRoot.Companion.MAX_FRAME_HEIGHT
import sh.lem.ccholo.canvas.CanvasRoot.Companion.MAX_FRAME_WIDTH
import java.util.ArrayDeque
import kotlin.math.min

/**
 * Global pool of framebuffers for canvas rendering. Reuses framebuffers with the same dimensions to reduce allocation
 * overhead. Framebuffers are disposed after 30 seconds of inactivity to prevent VRAM leaks.
 */

object FramebufferPool {
  private const val MAX_POOL_SIZE = 256
  private const val DISPOSAL_DELAY_FRAMES = 1800 // 30 seconds at 60fps

  private const val MAX_FRAMEBUFFER_WIDTH = 8192 // should match CanvasRoot.MAX_FRAME_WIDTH (13 bits)
  private const val MAX_FRAMEBUFFER_HEIGHT = 8192 // should match CanvasRoot.MAX_FRAME_HEIGHT (13 bits)

  // Pack width and height into a single long key:
  // - Bits 0-12: height (13 bits, max 8192)
  // - Bits 13-25: width (13 bits, max 8192)
  // - Bits 26-63: nesting level (38 bits)
  // Key format: (nestingLevel shl 26) | (width shl 13) | height
  private val pool = Long2ObjectOpenHashMap<PooledFramebuffer>()
  private val usedThisFrame = LongOpenHashSet(MAX_POOL_SIZE)
  private val activeFramebuffers = LongOpenHashSet(MAX_POOL_SIZE)
  private var frameCounter = 0L

  data class FramebufferStackEntry(
    val key: Long,
    val previousColorOverride: GpuTextureView?,
    val previousDepthOverride: GpuTextureView?,
    val savedProjectionBuffer: GpuBufferSlice?,
    val savedProjectionType: ProjectionType
  )

  private val framebufferStack = ArrayDeque<FramebufferStackEntry>()

  class PooledFramebuffer(
    val framebuffer: TextureTarget,
    val projection: Projection,
    val projectionMatrixBuffer: ProjectionMatrixBuffer,
    var lastUsedFrame: Long
  ) {
    fun destroy() {
      framebuffer.destroyBuffers()
      projectionMatrixBuffer.close()
    }
  }

  /**
   * Get or create a framebuffer with the specified dimensions. Returns null if the pool is full or the framebuffer
   * is currently active. Dimensions are constrained to MAX_FRAME_WIDTH, MAX_FRAME_HEIGHT.
   *
   * Captures the current render target overrides and projection state to restore them on [release].
   */
  fun acquire(width: Int, height: Int): PooledFramebuffer? {
    val w = width.coerceIn(1, min(MAX_FRAME_WIDTH, MAX_FRAMEBUFFER_WIDTH))
    val h = height.coerceIn(1, min(MAX_FRAME_HEIGHT, MAX_FRAMEBUFFER_HEIGHT))
    var key = packDimensions(w, h)

    // Check if this dimension is already in the stack (nesting).
    var nestingLevel = 0L
    val descIter = framebufferStack.descendingIterator()
    while (descIter.hasNext()) {
      val entry = descIter.next()
      val entryDimKey = entry.key and 0x3FFFFFFL
      if (entryDimKey == key) {
        nestingLevel = (entry.key ushr 26) + 1L
        break
      }
    }

    if (nestingLevel > 0L) {
      key = key or ((nestingLevel and 0x3FFFFFFFFL) shl 26)
    }

    if (activeFramebuffers.contains(key)) {
      CCHolo.log.warn("Refusing to acquire framebuffer $w x $h - already active (nested frame?)")
      return null
    }

    val entry = FramebufferStackEntry(
      key = key,
      previousColorOverride = RenderSystem.outputColorTextureOverride,
      previousDepthOverride = RenderSystem.outputDepthTextureOverride,
      savedProjectionBuffer = RenderSystem.getProjectionMatrixBuffer(),
      savedProjectionType = RenderSystem.getProjectionType()
    )

    usedThisFrame.add(key)

    val existing = pool.get(key)
    if (existing != null) {
      existing.lastUsedFrame = frameCounter
      activeFramebuffers.add(key)
      framebufferStack.addLast(entry)
      return existing
    }

    if (pool.size >= MAX_POOL_SIZE) {
      CCHolo.log.warn("Framebuffer pool is full (${pool.size}/$MAX_POOL_SIZE), refusing to create $w x $h framebuffer")
      return null
    }

    CCHolo.log.debug("Creating framebuffer with size $w x $h (pool size: ${pool.size + 1}/$MAX_POOL_SIZE)")
    val label = "ccholo_frame_${w}x${h}_$nestingLevel"
    val framebuffer = TextureTarget(label, w, h, true)
    val pooled = PooledFramebuffer(
      framebuffer = framebuffer,
      projection = Projection(),
      projectionMatrixBuffer = ProjectionMatrixBuffer(label),
      lastUsedFrame = frameCounter
    )
    pool.put(key, pooled)
    activeFramebuffers.add(key)
    framebufferStack.addLast(entry)

    return pooled
  }

  /**
   * Pops the most recently acquired framebuffer entry and restores the saved render target overrides and projection.
   */
  fun release() {
    if (framebufferStack.isEmpty()) return

    val entry = framebufferStack.removeLast()
    activeFramebuffers.remove(entry.key)

    RenderSystem.outputColorTextureOverride = entry.previousColorOverride
    RenderSystem.outputDepthTextureOverride = entry.previousDepthOverride

    entry.savedProjectionBuffer?.let { savedProj ->
      RenderSystem.setProjectionMatrix(savedProj, entry.savedProjectionType)
    }
  }

  /**
   * Called at the start of each frame to track which framebuffers are in use.
   */
  fun beginFrame() {
    frameCounter++
    usedThisFrame.clear()
  }

  /**
   * Called at the end of each frame to clean up unused framebuffers.
   */
  fun endFrame() {
    val iterator = pool.long2ObjectEntrySet().iterator()

    while (iterator.hasNext()) {
      val entry = iterator.next()
      val key = entry.longKey
      val pooled = entry.value

      if (!usedThisFrame.contains(key) && frameCounter - pooled.lastUsedFrame > DISPOSAL_DELAY_FRAMES) {
        val (width, height) = unpackDimensions(key)
        CCHolo.log.debug("Disposing unused framebuffer $width x $height (last used ${frameCounter - pooled.lastUsedFrame} frames ago)")
        pooled.destroy()
        iterator.remove()
      }
    }
  }

  /**
   * Dispose all framebuffers in the pool.
   */
  fun clear() {
    pool.values.forEach { it.destroy() }
    pool.clear()
    usedThisFrame.clear()
    activeFramebuffers.clear()
    framebufferStack.clear()
  }

  private fun packDimensions(width: Int, height: Int): Long {
    return (width.toLong() and 0x1FFFL shl 13) or (height.toLong() and 0x1FFFL)
  }

  private fun unpackDimensions(key: Long): Pair<Int, Int> {
    val width = ((key shr 13) and 0x1FFFL).toInt()
    val height = (key and 0x1FFFL).toInt()
    return width to height
  }
}
