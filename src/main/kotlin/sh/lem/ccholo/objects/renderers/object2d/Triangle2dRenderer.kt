package sh.lem.ccholo.objects.renderers.object2d

import net.neoforged.api.distmarker.Dist
import net.neoforged.api.distmarker.OnlyIn
import sh.lem.ccholo.canvas.CanvasRootClient
import sh.lem.ccholo.objects.object2d.Triangle2d
import sh.lem.ccholo.objects.renderers.BaseObjectRenderer
import sh.lem.ccholo.objects.renderers.CanvasRenderContext
import sh.lem.ccholo.objects.renderers.CanvasRenderHelper


object Triangle2dRenderer : BaseObjectRenderer<Triangle2d> {
  override fun draw(
    obj: Triangle2d,
    root: CanvasRootClient,
    ctx: CanvasRenderContext
  ) {
    with(obj) {
      if (points.size != 3) return // should never happen

      val pose = ctx.poseStack.last().pose()

      CanvasRenderHelper.drawColoredTriangles { builder ->
        points.forEach {
          builder.addVertex(pose, it.x, it.y, 0f).setColor(r, g, b, a)
        }
      }
    }
  }
}
