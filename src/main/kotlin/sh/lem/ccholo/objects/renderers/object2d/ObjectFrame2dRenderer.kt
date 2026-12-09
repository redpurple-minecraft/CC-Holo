package sh.lem.ccholo.objects.renderers.object2d

import net.neoforged.api.distmarker.Dist
import net.neoforged.api.distmarker.OnlyIn
import sh.lem.ccholo.canvas.CanvasRootClient
import sh.lem.ccholo.objects.object2d.ObjectFrame2d
import sh.lem.ccholo.objects.renderers.BaseObjectRenderer
import sh.lem.ccholo.objects.renderers.CanvasRenderContext
import sh.lem.ccholo.objects.renderers.FrameRenderer
import sh.lem.ccholo.objects.renderers.object3d.Rotatable3dRenderer


object ObjectFrame2dRenderer : BaseObjectRenderer<ObjectFrame2d> {
  private const val GUI_FAR_PLANE = 1000.0f

  override fun draw(
    obj: ObjectFrame2d,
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
        GUI_FAR_PLANE
      )
      if (framebuffer == null) {
        FrameRenderer.restoreFog()
        return
      }

      // ==============================
      // Draw the framebuffer on the screen

      val poseStack = ctx.poseStack
      poseStack.pushPose()
      try {
        poseStack.translate(position.x.toDouble(), position.y.toDouble(), 0.0)
        poseStack.scale(scale, scale, 1.0f)
        Rotatable3dRenderer.applyRotation(poseStack, rotation, true)

        FrameRenderer.drawFramebufferQuad(framebuffer, poseStack, w, h, depthTest = false)
      } finally {
        FrameRenderer.restoreFog()
        poseStack.popPose()
      }
    }
  }
}
