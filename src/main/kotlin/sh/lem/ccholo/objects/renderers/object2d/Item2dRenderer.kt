package sh.lem.ccholo.objects.renderers.object2d

import net.minecraft.CrashReport
import net.minecraft.ReportedException
import net.minecraft.core.registries.BuiltInRegistries
import net.neoforged.api.distmarker.Dist
import net.neoforged.api.distmarker.OnlyIn
import sh.lem.ccholo.canvas.CanvasRootClient
import sh.lem.ccholo.objects.ItemObject
import sh.lem.ccholo.objects.object2d.Item2d
import sh.lem.ccholo.objects.renderers.BaseObjectRenderer
import sh.lem.ccholo.objects.renderers.CanvasItemRenderer
import sh.lem.ccholo.objects.renderers.CanvasRenderContext
import sh.lem.ccholo.objects.renderers.CanvasRenderHelper


object Item2dRenderer : BaseObjectRenderer<Item2d> {
  override fun draw(
    obj: Item2d,
    root: CanvasRootClient,
    ctx: CanvasRenderContext
  ) {
    with(obj) {
      val item = item ?: return
      val stack = stack ?: ItemObject.tryMakeStack(item, nbt).also { stack = it }
      if (stack.isEmpty) return

      val poseStack = ctx.poseStack
      poseStack.pushPose()
      poseStack.translate(position.x, position.y, 0.0f)
      poseStack.scale(scale, scale, scale)
      poseStack.translate(8.0f, 8.0f, 0.0f)
      poseStack.scale(16.0f, -16.0f, 16.0f)

      try {
        CanvasItemRenderer.renderItem(
          stack = stack,
          displayContext = displayContext,
          poseStack = poseStack,
          forceUnlit = forceUnlit,
          depthTest = true,
          is3d = false,
          seed = id
        )
        // Clear offscreen depth buffer so subsequent 2D items layer cleanly in painter's order
        CanvasRenderHelper.clearOffscreenDepth()
      } catch (e: Throwable) {
        val report = CrashReport.forThrowable(e, "Rendering item")
        val cat = report.addCategory("Item being rendered")
        cat.setDetail("Item Type") { stack.item.toString() }
        cat.setDetail("Registry Name") { BuiltInRegistries.ITEM.getKey(stack.item).toString() }
        cat.setDetail("Item Damage") { stack.damageValue.toString() }
        cat.setDetail("Item Components") { stack.components.toString() }
        cat.setDetail("Item Foil") { stack.hasFoil().toString() }
        throw ReportedException(report)
      } finally {
        poseStack.popPose()
      }
    }
  }
}
