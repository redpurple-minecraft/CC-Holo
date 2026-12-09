package sh.lem.ccholo.objects.renderers.object2d

import net.neoforged.api.distmarker.Dist
import net.neoforged.api.distmarker.OnlyIn
import sh.lem.ccholo.canvas.CanvasRootClient
import sh.lem.ccholo.objects.object2d.Lines2d
import sh.lem.ccholo.objects.renderers.BaseObjectRenderer
import sh.lem.ccholo.objects.renderers.CanvasRenderContext
import sh.lem.ccholo.objects.renderers.CanvasRenderHelper


object Lines2dRenderer : BaseObjectRenderer<Lines2d> {
  override fun draw(
    obj: Lines2d,
    root: CanvasRootClient,
    ctx: CanvasRenderContext
  ) {
    with(obj) {
      val tris = cachedTriangles ?: return
      if (tris.isEmpty()) return

      val pose = ctx.poseStack.last().pose()

      CanvasRenderHelper.drawColoredTriangles { builder ->
        tris.forEach {
          builder.addVertex(pose, it.v0.x, it.v0.y, 0f).setColor(r, g, b, a)
          builder.addVertex(pose, it.v1.x, it.v1.y, 0f).setColor(r, g, b, a)
          builder.addVertex(pose, it.v2.x, it.v2.y, 0f).setColor(r, g, b, a)
        }
      }
    }
  }
}
