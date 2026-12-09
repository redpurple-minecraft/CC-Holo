package sh.lem.ccholo.objects.renderers.object3d

import net.neoforged.api.distmarker.Dist
import net.neoforged.api.distmarker.OnlyIn
import sh.lem.ccholo.canvas.CanvasRootClient
import sh.lem.ccholo.objects.object3d.ObjectFrame3d
import sh.lem.ccholo.objects.renderers.BaseObjectRenderer
import sh.lem.ccholo.objects.renderers.CanvasRenderContext
import sh.lem.ccholo.objects.renderers.FrameRenderer


object ObjectFrame3dRenderer : BaseObjectRenderer<ObjectFrame3d> {
  override fun draw(
    obj: ObjectFrame3d,
    root: CanvasRootClient,
    ctx: CanvasRenderContext
  ) {
    with(obj) {
      val children = canvasRootClient.getChildren(id) ?: return
      val w = width.toFloat()
      val h = height.toFloat()

      // ==============================
      // Draw the children into the framebuffer

      FrameRenderer.saveAndSetFog()
      val framebuffer = FrameRenderer.renderToFramebuffer(
        width,
        height,
        children.iterator(),
        canvasRootClient,
        1000.0f
      )
      if (framebuffer == null) {
        FrameRenderer.restoreFog()
        return
      }

      // ==============================
      // Draw the framebuffer in the world

      val poseStack = ctx.poseStack
      poseStack.pushPose()
      try {
        poseStack.translate(position.x, position.y, position.z)

        poseStack.scale(scale, -scale, scale)
        poseStack.translate(w / 2f, h / 2f, 0f)
        Rotatable3dRenderer.applyRotation(poseStack, rotation, false)
        poseStack.translate(-w / 2f, -h / 2f, 0f)

        FrameRenderer.drawFramebufferQuad(framebuffer, poseStack, w, h, depthTest = hasDepthTest)
      } finally {
        FrameRenderer.restoreFog()
        poseStack.popPose()
      }
    }
  }
}
