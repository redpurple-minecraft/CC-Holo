package sh.lem.ccholo.objects.renderers.object2d

import net.neoforged.api.distmarker.Dist
import net.neoforged.api.distmarker.OnlyIn
import sh.lem.ccholo.canvas.CanvasRootClient
import sh.lem.ccholo.objects.object2d.Dot2d
import sh.lem.ccholo.objects.renderers.BaseObjectRenderer
import sh.lem.ccholo.objects.renderers.CanvasRenderContext
import sh.lem.ccholo.objects.renderers.CanvasRenderHelper


object Dot2dRenderer : BaseObjectRenderer<Dot2d> {
  override fun draw(
    obj: Dot2d,
    root: CanvasRootClient,
    ctx: CanvasRenderContext
  ) {
    with(obj) {
      val x = position.x
      val y = position.y
      val delta = scale / 2
      val pose = ctx.poseStack.last().pose()

      CanvasRenderHelper.drawColoredTriangles { builder ->
        builder.addVertex(pose, x - delta, y - delta, 0f).setColor(r, g, b, a)
        builder.addVertex(pose, x - delta, y + delta, 0f).setColor(r, g, b, a)
        builder.addVertex(pose, x + delta, y + delta, 0f).setColor(r, g, b, a)

        builder.addVertex(pose, x - delta, y - delta, 0f).setColor(r, g, b, a)
        builder.addVertex(pose, x + delta, y + delta, 0f).setColor(r, g, b, a)
        builder.addVertex(pose, x + delta, y - delta, 0f).setColor(r, g, b, a)
      }
    }
  }
}
