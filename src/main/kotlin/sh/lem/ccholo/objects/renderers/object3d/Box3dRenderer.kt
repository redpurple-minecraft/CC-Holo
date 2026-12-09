package sh.lem.ccholo.objects.renderers.object3d

import com.mojang.blaze3d.vertex.VertexConsumer
import net.neoforged.api.distmarker.Dist
import net.neoforged.api.distmarker.OnlyIn
import org.joml.Matrix4f
import sh.lem.ccholo.canvas.CanvasRootClient
import sh.lem.ccholo.objects.object3d.Box3d
import sh.lem.ccholo.objects.renderers.BaseObjectRenderer
import sh.lem.ccholo.objects.renderers.CanvasRenderContext
import sh.lem.ccholo.objects.renderers.CanvasRenderHelper


object Box3dRenderer : BaseObjectRenderer<Box3d> {
  override fun draw(
    obj: Box3d,
    root: CanvasRootClient,
    ctx: CanvasRenderContext
  ) {
    with(obj) {
      val poseStack = ctx.poseStack
      poseStack.pushPose()

      try {
        poseStack.translate(position.x, position.y, position.z)

        poseStack.translate(width / 2.0, height / 2.0, depth / 2.0)
        Rotatable3dRenderer.applyRotation(poseStack, rotation, true)
        poseStack.translate(-width / 2.0, -height / 2.0, -depth / 2.0)

        val pose = poseStack.last().pose()

        CanvasRenderHelper.drawColoredTriangles(depthTest = hasDepthTest) { builder ->
          // Down (Y-)
          builder.addVertex(pose, 0.0, 0.0, 0.0).setColor(r, g, b, a)
          builder.addVertex(pose, width, 0.0, 0.0).setColor(r, g, b, a)
          builder.addVertex(pose, width, 0.0, depth).setColor(r, g, b, a)

          builder.addVertex(pose, 0.0, 0.0, 0.0).setColor(r, g, b, a)
          builder.addVertex(pose, width, 0.0, depth).setColor(r, g, b, a)
          builder.addVertex(pose, 0.0, 0.0, depth).setColor(r, g, b, a)

          // Up (Y+)
          builder.addVertex(pose, 0.0, height, 0.0).setColor(r, g, b, a)
          builder.addVertex(pose, 0.0, height, depth).setColor(r, g, b, a)
          builder.addVertex(pose, width, height, depth).setColor(r, g, b, a)

          builder.addVertex(pose, 0.0, height, 0.0).setColor(r, g, b, a)
          builder.addVertex(pose, width, height, depth).setColor(r, g, b, a)
          builder.addVertex(pose, width, height, 0.0).setColor(r, g, b, a)

          // North (Z-)
          builder.addVertex(pose, 0.0, 0.0, 0.0).setColor(r, g, b, a)
          builder.addVertex(pose, 0.0, height, 0.0).setColor(r, g, b, a)
          builder.addVertex(pose, width, height, 0.0).setColor(r, g, b, a)

          builder.addVertex(pose, 0.0, 0.0, 0.0).setColor(r, g, b, a)
          builder.addVertex(pose, width, height, 0.0).setColor(r, g, b, a)
          builder.addVertex(pose, width, 0.0, 0.0).setColor(r, g, b, a)

          // South (Z+)
          builder.addVertex(pose, 0.0, 0.0, depth).setColor(r, g, b, a)
          builder.addVertex(pose, width, 0.0, depth).setColor(r, g, b, a)
          builder.addVertex(pose, width, height, depth).setColor(r, g, b, a)

          builder.addVertex(pose, 0.0, 0.0, depth).setColor(r, g, b, a)
          builder.addVertex(pose, width, height, depth).setColor(r, g, b, a)
          builder.addVertex(pose, 0.0, height, depth).setColor(r, g, b, a)

          // East (X+)
          builder.addVertex(pose, width, 0.0, 0.0).setColor(r, g, b, a)
          builder.addVertex(pose, width, height, 0.0).setColor(r, g, b, a)
          builder.addVertex(pose, width, height, depth).setColor(r, g, b, a)

          builder.addVertex(pose, width, 0.0, 0.0).setColor(r, g, b, a)
          builder.addVertex(pose, width, height, depth).setColor(r, g, b, a)
          builder.addVertex(pose, width, 0.0, depth).setColor(r, g, b, a)

          // West (X-)
          builder.addVertex(pose, 0.0, 0.0, 0.0).setColor(r, g, b, a)
          builder.addVertex(pose, 0.0, 0.0, depth).setColor(r, g, b, a)
          builder.addVertex(pose, 0.0, height, depth).setColor(r, g, b, a)

          builder.addVertex(pose, 0.0, 0.0, 0.0).setColor(r, g, b, a)
          builder.addVertex(pose, 0.0, height, depth).setColor(r, g, b, a)
          builder.addVertex(pose, 0.0, height, 0.0).setColor(r, g, b, a)
        }
      } finally {
        poseStack.popPose()
      }
    }
  }

  @Suppress("NOTHING_TO_INLINE")
  private inline fun VertexConsumer.addVertex(matrix: Matrix4f, x: Double, y: Double, z: Double): VertexConsumer =
    addVertex(matrix, x.toFloat(), y.toFloat(), z.toFloat())
}
