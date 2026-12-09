package sh.lem.ccholo.objects.renderers.object2d

import com.google.common.cache.CacheBuilder
import com.google.common.cache.CacheLoader
import com.google.common.cache.RemovalNotification
import com.mojang.blaze3d.platform.NativeImage
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.texture.AbstractTexture
import net.minecraft.client.renderer.texture.DynamicTexture
import net.minecraft.resources.Identifier
import net.neoforged.api.distmarker.Dist
import net.neoforged.api.distmarker.OnlyIn
import org.apache.commons.lang3.concurrent.BasicThreadFactory
import sh.lem.ccholo.CCHolo
import sh.lem.ccholo.CCHolo.MOD_ID
import sh.lem.ccholo.canvas.CanvasRootClient
import sh.lem.ccholo.objects.object2d.Image2d
import sh.lem.ccholo.objects.renderers.BaseObjectRenderer
import sh.lem.ccholo.objects.renderers.CanvasRenderContext
import sh.lem.ccholo.objects.renderers.CanvasRenderHelper
import java.io.Closeable
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger


object Image2dRenderer : BaseObjectRenderer<Image2d> {
  private val mc by lazy { Minecraft.getInstance() }

  private val imageCache = CacheBuilder.newBuilder()
    .expireAfterAccess(Duration.ofMinutes(2))
    .maximumSize(128)
    .removalListener { notif: RemovalNotification<String, CachedImage> ->
      notif.value?.close()
    }
    .build(CacheLoader.from { url: String ->
      CachedImage(url).also { it.load() }
    })

  private val httpClient = HttpClient.newHttpClient()
  private val imageFetcher = Executors.newFixedThreadPool(
    4,
    BasicThreadFactory.Builder()
      .namingPattern("CC-Holo-Image-Fetch-%d")
      .daemon(true)
      .build()
  )
  private val textureId = AtomicInteger(0)

  override fun draw(
    obj: Image2d,
    root: CanvasRootClient,
    ctx: CanvasRenderContext
  ) {
    with(obj) {
      val minX = position.x
      val minY = position.y
      val maxX = minX + imageWidth
      val maxY = minY + imageHeight
      val pose = ctx.poseStack.last().pose()

      val cachedImage = if (imageUrl.isNotEmpty()) imageCache.get(imageUrl) else null
      val cachedTex = cachedImage?.texture

      if (cachedImage?.loaded == true && cachedTex != null) {
        CanvasRenderHelper.drawTexturedTriangles(cachedTex.textureView, cachedTex.sampler) { builder ->
          builder.addVertex(pose, minX, minY, 0.0f).setColor(r, g, b, a).setUv(0f, 0f)
          builder.addVertex(pose, minX, maxY, 0.0f).setColor(r, g, b, a).setUv(0f, 1f)
          builder.addVertex(pose, maxX, maxY, 0.0f).setColor(r, g, b, a).setUv(1f, 1f)

          builder.addVertex(pose, minX, minY, 0.0f).setColor(r, g, b, a).setUv(0f, 0f)
          builder.addVertex(pose, maxX, maxY, 0.0f).setColor(r, g, b, a).setUv(1f, 1f)
          builder.addVertex(pose, maxX, minY, 0.0f).setColor(r, g, b, a).setUv(1f, 0f)
        }
      } else {
        val fr = fallbackColour shr 24 and 0xFF
        val fg = fallbackColour shr 16 and 0xFF
        val fb = fallbackColour shr 8 and 0xFF
        val fa = fallbackColour and 0xFF

        CanvasRenderHelper.drawColoredTriangles { builder ->
          builder.addVertex(pose, minX, minY, 0.0f).setColor(fr, fg, fb, fa)
          builder.addVertex(pose, minX, maxY, 0.0f).setColor(fr, fg, fb, fa)
          builder.addVertex(pose, maxX, maxY, 0.0f).setColor(fr, fg, fb, fa)

          builder.addVertex(pose, minX, minY, 0.0f).setColor(fr, fg, fb, fa)
          builder.addVertex(pose, maxX, maxY, 0.0f).setColor(fr, fg, fb, fa)
          builder.addVertex(pose, maxX, minY, 0.0f).setColor(fr, fg, fb, fa)
        }
      }
    }
  }

  class CachedImage(val url: String) : Closeable {
    @Volatile
    var texture: AbstractTexture? = null

    @Volatile
    var textureLocation: Identifier? = null

    @Volatile
    var loaded = false

    @Volatile
    private var closed = false

    fun load() {
      imageFetcher.submit {
        loadImpl()
      }
    }

    private fun loadImpl() {
      CCHolo.log.debug("Loading image $url")

      try {
        val res = httpClient.send(
          HttpRequest.newBuilder()
            .uri(URI.create(url))
            .header("User-Agent", "CC-Holo/${CCHolo.MOD_VERSION}")
            .header("Accept", "image/png;q=1.0, image/jpeg;q=0.8, image/*;q=0.5")
            .timeout(Duration.ofSeconds(5))
            .build(),
          HttpResponse.BodyHandlers.ofInputStream()
        )

        if (res.statusCode() != 200) {
          CCHolo.log.warn("Failed to load image $url: ${res.statusCode()}")
          return
        }

        val image = NativeImage.read(res.body())
        if (image.width > Image2d.MAX_IMAGE_WIDTH || image.height > Image2d.MAX_IMAGE_HEIGHT) {
          CCHolo.log.warn("Image $url is too large: ${image.width}x${image.height}")
          image.close()
          return
        }

        val id = Identifier.fromNamespaceAndPath(MOD_ID, "image_${textureId.getAndIncrement()}")
        mc.execute {
          if (closed) {
            image.close()
            return@execute
          }

          val dynTex = DynamicTexture({ "ccholo_$id" }, image)
          mc.textureManager.register(id, dynTex)
          textureLocation = id
          texture = dynTex
          loaded = true
          CCHolo.log.debug("Loaded image $url")
        }
      } catch (e: Exception) {
        CCHolo.log.warn("Failed to load image $url", e)
      } catch (e: VirtualMachineError) {
        CCHolo.log.warn("Failed to load image $url", e)
      } catch (e: LinkageError) {
        CCHolo.log.warn("Failed to load image $url", e)
      }
    }

    override fun close() {
      closed = true
      loaded = false
      val releaseTask = Runnable {
        CCHolo.log.debug("Disposing image $url")
        val loc = textureLocation
        val tex = texture
        textureLocation = null
        texture = null
        if (loc != null) {
          mc.textureManager.release(loc)
        } else {
          tex?.close()
        }
      }
      if (mc.isSameThread) {
        releaseTask.run()
      } else {
        mc.execute(releaseTask)
      }
    }
  }
}
