package sh.lem.ccholo.objects.renderers

import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.pipeline.TextureTarget
import com.mojang.blaze3d.platform.Lighting
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.textures.FilterMode
import com.mojang.blaze3d.textures.GpuSampler
import com.mojang.blaze3d.textures.GpuTextureView
import com.mojang.blaze3d.vertex.*
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.SubmitNodeStorage
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher
import net.minecraft.client.renderer.item.ItemStackRenderState
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.util.LightCoordsUtil
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import net.neoforged.api.distmarker.Dist
import net.neoforged.api.distmarker.OnlyIn
import org.joml.Matrix4f
import org.joml.Vector3f
import org.joml.Vector4f
import java.util.OptionalDouble
import java.util.OptionalInt


class CanvasRenderContext(
  val poseStack: PoseStack,
  val bufferSource: MultiBufferSource.BufferSource,
  val is3d: Boolean = false
)


object CanvasRenderHelper {
  private val mc by lazy { Minecraft.getInstance() }

  fun drawMesh(
    pipeline: RenderPipeline,
    mesh: MeshData,
    textureView: GpuTextureView? = null,
    sampler: GpuSampler? = null
  ) {
    mesh.use { data ->
      val indexCount = data.drawState().indexCount()
      if (indexCount <= 0) return

      val dynamicTransforms = RenderSystem.getDynamicUniforms().writeTransform(
        RenderSystem.getModelViewMatrix(),
        Vector4f(1.0f, 1.0f, 1.0f, 1.0f),
        Vector3f(),
        Matrix4f()
      )

      val vertices = pipeline.vertexFormat.uploadImmediateVertexBuffer(data.vertexBuffer())
      val indexBuf = data.indexBuffer()
      val indices = if (indexBuf == null) {
        val autoIndices = RenderSystem.getSequentialBuffer(data.drawState().mode())
        autoIndices.getBuffer(indexCount) to autoIndices.type()
      } else {
        pipeline.vertexFormat.uploadImmediateIndexBuffer(indexBuf) to data.drawState().indexType()
      }

      val mainTarget = mc.mainRenderTarget
      val colorTexture = RenderSystem.outputColorTextureOverride ?: mainTarget.colorTextureView ?: return
      val depthTexture = if (pipeline.depthStencilState != null) {
        RenderSystem.outputDepthTextureOverride ?: if (mainTarget.useDepth) mainTarget.depthTextureView else null
      } else {
        null
      }

      RenderSystem.getDevice()
        .createCommandEncoder()
        .createRenderPass(
          { "CC-Holo immediate draw (${pipeline.location})" },
          colorTexture,
          OptionalInt.empty(),
          depthTexture,
          OptionalDouble.empty()
        ).use { renderPass ->
          renderPass.setPipeline(pipeline)

          val scissorState = RenderSystem.getScissorStateForRenderTypeDraws()
          if (scissorState.enabled()) {
            renderPass.enableScissor(scissorState.x(), scissorState.y(), scissorState.width(), scissorState.height())
          }

          RenderSystem.bindDefaultUniforms(renderPass)
          renderPass.setUniform("DynamicTransforms", dynamicTransforms)
          renderPass.setVertexBuffer(0, vertices)

          if (textureView != null && sampler != null) {
            renderPass.bindTexture("Sampler0", textureView, sampler)
          }

          renderPass.setIndexBuffer(indices.first, indices.second)
          renderPass.drawIndexed(0, 0, indexCount, 1)
        }
    }
  }

  inline fun drawColoredTriangles(
    depthTest: Boolean = false,
    build: (BufferBuilder) -> Unit
  ) {
    val builder = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR)
    build(builder)
    val mesh = builder.build() ?: return
    val pipeline = if (depthTest) CanvasRenderPipelines.FLAT_TRIANGLES_DEPTH else CanvasRenderPipelines.FLAT_TRIANGLES
    drawMesh(pipeline, mesh)
  }

  inline fun drawTexturedTriangles(
    textureView: GpuTextureView,
    sampler: GpuSampler,
    build: (BufferBuilder) -> Unit
  ) {
    val builder = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR)
    build(builder)
    val mesh = builder.build() ?: return
    drawMesh(CanvasRenderPipelines.TEXTURED_TRIANGLES, mesh, textureView, sampler)
  }

  fun drawFrameQuad(
    framebuffer: TextureTarget,
    poseStack: PoseStack,
    width: Float,
    height: Float,
    depthTest: Boolean = false
  ) {
    val colorView = framebuffer.colorTextureView ?: return
    val pose = poseStack.last().pose()
    val builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX)
    builder.addVertex(pose, 0.0f, height, 0.0f).setUv(0.0f, 0.0f)
    builder.addVertex(pose, width, height, 0.0f).setUv(1.0f, 0.0f)
    builder.addVertex(pose, width, 0.0f, 0.0f).setUv(1.0f, 1.0f)
    builder.addVertex(pose, 0.0f, 0.0f, 0.0f).setUv(0.0f, 1.0f)
    val mesh = builder.build() ?: return

    val pipeline = if (depthTest) CanvasRenderPipelines.FRAME_QUAD_DEPTH else CanvasRenderPipelines.FRAME_QUAD
    val sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST)
    drawMesh(pipeline, mesh, colorView, sampler)
  }

  /**
   * Clears the depth buffer of the currently overridden offscreen target (2D HUD PIP or ObjectFrame).
   * Does nothing when rendering directly to the main world target.
   */
  fun clearOffscreenDepth() {
    val depthView = RenderSystem.outputDepthTextureOverride ?: return
    RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(depthView.texture(), 1.0)
  }
}


object CanvasItemRenderer {
  private val mc by lazy { Minecraft.getInstance() }
  private val itemRenderState = ItemStackRenderState()
  private val submitNodeStorage = SubmitNodeStorage()
  private val sharedBuffer by lazy { ByteBufferBuilder(786432) }
  private val bufferSource by lazy { MultiBufferSource.immediate(sharedBuffer) }
  private val featureRenderDispatcher by lazy {
    FeatureRenderDispatcher(
      submitNodeStorage,
      mc.modelManager,
      bufferSource,
      mc.atlasManager,
      mc.renderBuffers().outlineBufferSource(),
      mc.renderBuffers().crumblingBufferSource(),
      mc.font,
      mc.gameRenderer.gameRenderState
    )
  }

  fun renderItem(
    stack: ItemStack,
    displayContext: ItemDisplayContext,
    poseStack: PoseStack,
    forceUnlit: Boolean,
    depthTest: Boolean,
    is3d: Boolean,
    seed: Int
  ) {
    mc.itemModelResolver.updateForTopItem(itemRenderState, stack, displayContext, mc.level, mc.player, seed)
    if (itemRenderState.isEmpty) return

    val savedLights = RenderSystem.getShaderLights()
    val lighting = when {
      forceUnlit || !itemRenderState.usesBlockLight() -> Lighting.Entry.ITEMS_FLAT
      is3d -> Lighting.Entry.LEVEL
      else -> Lighting.Entry.ITEMS_3D
    }
    mc.gameRenderer.lighting.setupFor(lighting)

    try {
      itemRenderState.submit(
        poseStack,
        submitNodeStorage,
        LightCoordsUtil.FULL_BRIGHT,
        OverlayTexture.NO_OVERLAY,
        0
      )

      if (!depthTest) {
        RenderSystem.pushPipelineModifier(CanvasRenderPipelines.NO_DEPTH_TEST_MODIFIER)
      }
      try {
        featureRenderDispatcher.renderAllFeatures()
        bufferSource.endBatch()
      } finally {
        if (!depthTest) {
          RenderSystem.popPipelineModifier()
        }
      }
    } finally {
      submitNodeStorage.clear()
      if (savedLights != null) {
        RenderSystem.setShaderLights(savedLights)
      }
    }
  }
}
