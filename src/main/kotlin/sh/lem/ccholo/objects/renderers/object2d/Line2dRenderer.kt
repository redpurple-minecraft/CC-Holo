package sh.lem.ccholo.objects.renderers.object2d

import net.neoforged.api.distmarker.Dist
import net.neoforged.api.distmarker.OnlyIn
import sh.lem.ccholo.canvas.CanvasRootClient
import sh.lem.ccholo.objects.object2d.Line2d
import sh.lem.ccholo.objects.renderers.BaseObjectRenderer
import sh.lem.ccholo.objects.renderers.CanvasRenderContext
import sh.lem.ccholo.objects.renderers.CanvasRenderHelper


object Line2dRenderer : BaseObjectRenderer<Line2d> {
  override fun draw(
    obj: Line2d,
    root: CanvasRootClient,
    ctx: CanvasRenderContext
  ) {
    with(obj) {
      // Calculate thickness and the perpendicular direction to do it in.
      // OpenGL has some limitations on normal lines, so we instead create a quad using two triangles.
      // @fatboychummy — https://github.com/ReconnectedCC/Re-Plethora/pull/7
      val dx = end.y - start.y
      val dy = -(end.x - start.x)
      val length = kotlin.math.sqrt(dx * dx + dy * dy)
      if (length == 0f) return

      val thickness = scale / 2f
      val offsetX = (dx / length) * thickness
      val offsetY = (dy / length) * thickness

      // Create four corners of the quad
      val x1 = start.x - offsetX
      val y1 = start.y - offsetY
      val x2 = start.x + offsetX
      val y2 = start.y + offsetY
      val x3 = end.x - offsetX
      val y3 = end.y - offsetY
      val x4 = end.x + offsetX
      val y4 = end.y + offsetY

      val pose = ctx.poseStack.last().pose()

      CanvasRenderHelper.drawColoredTriangles { builder ->
        // First Triangle: x1/y1 -> x2/y2 -> x3/y3
        builder.addVertex(pose, x1, y1, 0f).setColor(r, g, b, a)
        builder.addVertex(pose, x2, y2, 0f).setColor(r, g, b, a)
        builder.addVertex(pose, x3, y3, 0f).setColor(r, g, b, a)

        // Second Triangle: x3/y3 -> x2/y2 -> x4/y4
        builder.addVertex(pose, x3, y3, 0f).setColor(r, g, b, a)
        builder.addVertex(pose, x2, y2, 0f).setColor(r, g, b, a)
        builder.addVertex(pose, x4, y4, 0f).setColor(r, g, b, a)
      }
    }
  }
}
