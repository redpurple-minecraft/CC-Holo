package sh.lem.ccholo.objects.renderers

import com.mojang.blaze3d.pipeline.BlendFunction
import com.mojang.blaze3d.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.DepthStencilState
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.VertexFormat
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.neoforged.api.distmarker.Dist
import net.neoforged.api.distmarker.OnlyIn
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent
import net.neoforged.neoforge.client.pipeline.PipelineModifier
import net.neoforged.neoforge.client.pipeline.RegisterPipelineModifiersEvent
import sh.lem.ccholo.CCHolo.MOD_ID
import java.util.Optional


object CanvasRenderPipelines {
  val FLAT_TRIANGLES: RenderPipeline = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
    .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/flat_triangles"))
    .withVertexShader("core/position_color")
    .withFragmentShader("core/position_color")
    .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
    .withDepthStencilState(Optional.empty())
    .withCull(false)
    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLES)
    .build()

  val FLAT_TRIANGLES_DEPTH: RenderPipeline = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
    .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/flat_triangles_depth"))
    .withVertexShader("core/position_color")
    .withFragmentShader("core/position_color")
    .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
    .withDepthStencilState(DepthStencilState.DEFAULT)
    .withCull(false)
    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLES)
    .build()

  val TEXTURED_TRIANGLES: RenderPipeline = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
    .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/textured_triangles"))
    .withVertexShader("core/position_tex_color")
    .withFragmentShader("core/position_tex_color")
    .withSampler("Sampler0")
    .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
    .withDepthStencilState(Optional.empty())
    .withCull(false)
    .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.TRIANGLES)
    .build()

  val FRAME_QUAD: RenderPipeline = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
    .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/frame_quad"))
    .withVertexShader("core/position_tex")
    .withFragmentShader("core/position_tex")
    .withSampler("Sampler0")
    .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA))
    .withDepthStencilState(Optional.empty())
    .withCull(false)
    .withVertexFormat(DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS)
    .build()

  val FRAME_QUAD_DEPTH: RenderPipeline = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
    .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/frame_quad_depth"))
    .withVertexShader("core/position_tex")
    .withFragmentShader("core/position_tex")
    .withSampler("Sampler0")
    .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA))
    .withDepthStencilState(DepthStencilState.DEFAULT)
    .withCull(false)
    .withVertexFormat(DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS)
    .build()

  val NO_DEPTH_TEST_MODIFIER: ResourceKey<PipelineModifier> = ResourceKey.create(
    PipelineModifier.MODIFIERS_KEY,
    Identifier.fromNamespaceAndPath(MOD_ID, "no_depth_test")
  )

  fun onRegisterRenderPipelines(event: RegisterRenderPipelinesEvent) {
    event.registerPipeline(FLAT_TRIANGLES)
    event.registerPipeline(FLAT_TRIANGLES_DEPTH)
    event.registerPipeline(TEXTURED_TRIANGLES)
    event.registerPipeline(FRAME_QUAD)
    event.registerPipeline(FRAME_QUAD_DEPTH)
  }

  fun onRegisterPipelineModifiers(event: RegisterPipelineModifiersEvent) {
    event.register(NO_DEPTH_TEST_MODIFIER) { pipeline, name ->
      pipeline.toBuilder()
        .withLocation(name)
        .withDepthStencilState(Optional.empty())
        .build()
    }
  }
}
