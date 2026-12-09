package sh.lem.ccholo.objects.renderers.object3d

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.client.Minecraft
import net.minecraft.world.phys.Vec3
import net.neoforged.api.distmarker.Dist
import net.neoforged.api.distmarker.OnlyIn


object Rotatable3dRenderer {
  fun applyRotation(poseStack: PoseStack, rot: Vec3?, flipPitch: Boolean) {
    val mc = Minecraft.getInstance()

    if (rot == null) {
      val cam = mc.gameRenderer.mainCamera
      poseStack.mulPose(Axis.YP.rotationDegrees(180f - cam.yRot()))
      poseStack.mulPose(Axis.XP.rotationDegrees(if (flipPitch) -cam.xRot() else cam.xRot()))
    } else {
      poseStack.mulPose(Axis.XP.rotationDegrees(rot.x.toFloat()))
      poseStack.mulPose(Axis.YP.rotationDegrees(rot.y.toFloat()))
      poseStack.mulPose(Axis.ZP.rotationDegrees(rot.z.toFloat()))
    }
  }
}
