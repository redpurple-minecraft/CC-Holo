package sh.lem.ccholo.objects.renderers.object3d

import net.minecraft.client.Minecraft
import net.neoforged.api.distmarker.Dist
import net.neoforged.api.distmarker.OnlyIn
import sh.lem.ccholo.canvas.CanvasRootClient
import sh.lem.ccholo.objects.object3d.ObjectRoot3d
import sh.lem.ccholo.objects.renderers.BaseObjectRenderer
import sh.lem.ccholo.objects.renderers.CanvasRenderContext


object ObjectRoot3dRenderer : BaseObjectRenderer<ObjectRoot3d> {
  override fun draw(
    obj: ObjectRoot3d,
    root: CanvasRootClient,
    ctx: CanvasRenderContext
  ) {
    with(obj) {
      val children = canvasRootClient.getChildren(id) ?: return

      val poseStack = ctx.poseStack
      val mc = Minecraft.getInstance()
      val entity = mc.cameraEntity ?: return
      if (entity.level().dimension().identifier() != levelKey) return

      val view = mc.gameRenderer.mainCamera.position()

      poseStack.pushPose()
      poseStack.translate(origin.x - view.x, origin.y - view.y, origin.z - view.z)

      try {
        canvasRootClient.drawChildren(children.iterator(), ctx)
      } finally {
        poseStack.popPose()
      }
    }
  }
}
