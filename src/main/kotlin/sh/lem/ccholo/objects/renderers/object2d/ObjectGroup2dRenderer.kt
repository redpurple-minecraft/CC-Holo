package sh.lem.ccholo.objects.renderers.object2d

import net.neoforged.api.distmarker.Dist
import net.neoforged.api.distmarker.OnlyIn
import sh.lem.ccholo.canvas.CanvasRootClient
import sh.lem.ccholo.objects.object2d.ObjectGroup2d
import sh.lem.ccholo.objects.renderers.BaseObjectRenderer
import sh.lem.ccholo.objects.renderers.CanvasRenderContext


object ObjectGroup2dRenderer : BaseObjectRenderer<ObjectGroup2d> {
  override fun draw(
    obj: ObjectGroup2d,
    root: CanvasRootClient,
    ctx: CanvasRenderContext
  ) {
    with(obj) {
      val children = canvasRootClient.getChildren(id) ?: return

      val poseStack = ctx.poseStack
      poseStack.pushPose()
      poseStack.translate(position.x, position.y, 0f)

      try {
        canvasRootClient.drawChildren(children.iterator(), ctx)
      } finally {
        poseStack.popPose()
      }
    }
  }
}
