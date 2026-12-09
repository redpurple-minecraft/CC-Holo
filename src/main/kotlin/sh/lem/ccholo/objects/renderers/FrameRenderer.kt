package sh.lem.ccholo.objects.renderers

import com.mojang.blaze3d.ProjectionType
import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.buffers.GpuBufferSlice
import com.mojang.blaze3d.buffers.Std140Builder
import com.mojang.blaze3d.pipeline.TextureTarget
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.ByteBufferBuilder
import com.mojang.blaze3d.vertex.PoseStack
import it.unimi.dsi.fastutil.ints.IntIterator
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.fog.FogRenderer
import net.neoforged.api.distmarker.Dist
import net.neoforged.api.distmarker.OnlyIn
import org.joml.Vector4f
import org.lwjgl.system.MemoryStack
import sh.lem.ccholo.canvas.CanvasRootClient
import java.util.ArrayDeque


object FrameRenderer {
  private val fogStack = ArrayDeque<GpuBufferSlice?>()
  private val emptyFogBuffer: GpuBuffer by lazy {
    val device = RenderSystem.getDevice()
    MemoryStack.stackPush().use { stack ->
      val buf = Std140Builder.onStack(stack, FogRenderer.FOG_UBO_SIZE)
        .putVec4(Vector4f(0.0f))
        .putFloat(Float.MAX_VALUE)
        .putFloat(Float.MAX_VALUE)
        .putFloat(Float.MAX_VALUE)
        .putFloat(Float.MAX_VALUE)
        .putFloat(Float.MAX_VALUE)
        .putFloat(Float.MAX_VALUE)
        .get()
      device.createBuffer({ "CC-Holo Empty Fog UBO" }, 128, buf)
    }
  }

  private val emptyFogSlice: GpuBufferSlice by lazy {
    emptyFogBuffer.slice(0L, FogRenderer.FOG_UBO_SIZE.toLong())
  }

  private val sharedBuffer by lazy { ByteBufferBuilder(786432) }
  private val frameBufferSource by lazy { MultiBufferSource.immediate(sharedBuffer) }

  fun saveAndSetFog() {
    fogStack.addLast(RenderSystem.getShaderFog())
    RenderSystem.setShaderFog(emptyFogSlice)
  }

  fun restoreFog() {
    if (fogStack.isNotEmpty()) {
      val prev = fogStack.removeLast()
      if (prev != null) {
        RenderSystem.setShaderFog(prev)
      }
    }
  }

  /**
   * Renders children into a pooled offscreen framebuffer and returns it.
   * Returns null if framebuffer acquisition fails.
   */
  fun renderToFramebuffer(
    width: Int,
    height: Int,
    children: IntIterator,
    canvasRootClient: CanvasRootClient,
    farPlane: Float
  ): TextureTarget? {
    val pooled = FramebufferPool.acquire(width, height) ?: return null
    val framebuffer = pooled.framebuffer

    // Flush any buffered draws from an outer frame before switching targets
    frameBufferSource.endBatch()

    val colorTex = framebuffer.colorTexture
    val colorView = framebuffer.colorTextureView
    val depthTex = framebuffer.depthTexture
    val depthView = framebuffer.depthTextureView
    if (colorTex == null || colorView == null || depthTex == null || depthView == null) {
      FramebufferPool.release()
      return null
    }

    val modelViewStack = RenderSystem.getModelViewStack()
    modelViewStack.pushMatrix()
    modelViewStack.identity()

    try {
      RenderSystem.getDevice()
        .createCommandEncoder()
        .clearColorAndDepthTextures(colorTex, 0, depthTex, 1.0)

      RenderSystem.outputColorTextureOverride = colorView
      RenderSystem.outputDepthTextureOverride = depthView

      pooled.projection.setupOrtho(-1000.0f, farPlane, width.toFloat(), height.toFloat(), true)
      RenderSystem.setProjectionMatrix(
        pooled.projectionMatrixBuffer.getBuffer(pooled.projection),
        ProjectionType.ORTHOGRAPHIC
      )

      val pose = PoseStack()
      val ctx = CanvasRenderContext(pose, frameBufferSource, is3d = false)
      canvasRootClient.drawChildren(children, ctx)
      frameBufferSource.endBatch()
    } finally {
      modelViewStack.popMatrix()
      FramebufferPool.release()
    }

    return framebuffer
  }

  /**
   * Draws a framebuffer as a premultiplied-alpha textured quad.
   */
  fun drawFramebufferQuad(
    framebuffer: TextureTarget,
    poseStack: PoseStack,
    width: Float,
    height: Float,
    depthTest: Boolean = false
  ) {
    CanvasRenderHelper.drawFrameQuad(framebuffer, poseStack, width, height, depthTest)
  }
}
