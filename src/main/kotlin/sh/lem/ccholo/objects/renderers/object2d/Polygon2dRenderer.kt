package sh.lem.ccholo.objects.renderers.object2d

import net.neoforged.api.distmarker.Dist
import net.neoforged.api.distmarker.OnlyIn
import sh.lem.ccholo.canvas.CanvasRootClient
import sh.lem.ccholo.objects.object2d.Polygon2d
import sh.lem.ccholo.objects.renderers.BaseObjectRenderer
import sh.lem.ccholo.objects.renderers.CanvasRenderContext
import sh.lem.ccholo.objects.renderers.CanvasRenderHelper


object Polygon2dRenderer : BaseObjectRenderer<Polygon2d> {
  override fun draw(
    obj: Polygon2d,
    root: CanvasRootClient,
    ctx: CanvasRenderContext
  ) {
    with(obj) {
      if (points.size < 3) return

      val pose = ctx.poseStack.last().pose()

      CanvasRenderHelper.drawColoredTriangles { builder ->
        val pA = points[0]
        for (i in 1 until points.size - 1) {
          val pB = points[i]
          val pC = points[i + 1]
          builder.addVertex(pose, pA.x, pA.y, 0f).setColor(r, g, b, a)
          builder.addVertex(pose, pB.x, pB.y, 0f).setColor(r, g, b, a)
          builder.addVertex(pose, pC.x, pC.y, 0f).setColor(r, g, b, a)
        }
      }
    }
  }
}
