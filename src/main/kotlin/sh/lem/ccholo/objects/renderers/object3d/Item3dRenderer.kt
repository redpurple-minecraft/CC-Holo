package sh.lem.ccholo.objects.renderers.object3d

import net.neoforged.api.distmarker.Dist
import net.neoforged.api.distmarker.OnlyIn
import sh.lem.ccholo.canvas.CanvasRootClient
import sh.lem.ccholo.objects.ItemObject
import sh.lem.ccholo.objects.object3d.Item3d
import sh.lem.ccholo.objects.renderers.BaseObjectRenderer
import sh.lem.ccholo.objects.renderers.CanvasItemRenderer
import sh.lem.ccholo.objects.renderers.CanvasRenderContext


object Item3dRenderer : BaseObjectRenderer<Item3d> {
  override fun draw(
    obj: Item3d,
    root: CanvasRootClient,
    ctx: CanvasRenderContext
  ) {
    with(obj) {
      val item = item ?: return
      val stack = stack ?: ItemObject.tryMakeStack(item, nbt).also { stack = it }
      if (stack.isEmpty) return

      val poseStack = ctx.poseStack
      poseStack.pushPose()

      try {
        poseStack.translate(position.x, position.y, position.z)
        poseStack.scale(scale, scale, scale)
        Rotatable3dRenderer.applyRotation(poseStack, rotation, true)

        CanvasItemRenderer.renderItem(
          stack = stack,
          displayContext = displayContext,
          poseStack = poseStack,
          forceUnlit = forceUnlit,
          depthTest = hasDepthTest,
          is3d = true,
          seed = id
        )
      } finally {
        poseStack.popPose()
      }
    }
  }
}
