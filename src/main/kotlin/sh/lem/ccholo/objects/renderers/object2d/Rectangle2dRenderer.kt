package sh.lem.ccholo.objects.renderers.object2d

import net.neoforged.api.distmarker.Dist
import net.neoforged.api.distmarker.OnlyIn
import sh.lem.ccholo.canvas.CanvasRootClient
import sh.lem.ccholo.objects.object2d.Rectangle2d
import sh.lem.ccholo.objects.renderers.BaseObjectRenderer
import sh.lem.ccholo.objects.renderers.CanvasRenderContext
import sh.lem.ccholo.objects.renderers.CanvasRenderHelper


object Rectangle2dRenderer : BaseObjectRenderer<Rectangle2d> {
  override fun draw(
    obj: Rectangle2d,
    root: CanvasRootClient,
    ctx: CanvasRenderContext
  ) {
    with(obj) {
      val minX = position.x
      val minY = position.y
      val maxX = minX + width
      val maxY = minY + height
      val pose = ctx.poseStack.last().pose()

      CanvasRenderHelper.drawColoredTriangles { builder ->
        builder.addVertex(pose, minX, minY, 0.0f).setColor(r, g, b, a)
        builder.addVertex(pose, minX, maxY, 0.0f).setColor(r, g, b, a)
        builder.addVertex(pose, maxX, maxY, 0.0f).setColor(r, g, b, a)

        builder.addVertex(pose, minX, minY, 0.0f).setColor(r, g, b, a)
        builder.addVertex(pose, maxX, maxY, 0.0f).setColor(r, g, b, a)
        builder.addVertex(pose, maxX, minY, 0.0f).setColor(r, g, b, a)
      }
    }
  }
}
