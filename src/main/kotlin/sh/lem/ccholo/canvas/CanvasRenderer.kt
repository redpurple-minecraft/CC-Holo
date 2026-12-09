package sh.lem.ccholo.canvas

import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.DeltaTracker
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState
import net.minecraft.resources.Identifier
import net.minecraft.util.profiling.Profiler
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.client.event.FlipFrameEvent
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent
import net.neoforged.neoforge.client.event.RenderLevelStageEvent
import net.neoforged.neoforge.client.gui.GuiLayer
import net.neoforged.neoforge.client.gui.VanillaGuiLayers
import net.neoforged.neoforge.client.pipeline.RegisterPipelineModifiersEvent
import sh.lem.ccholo.CCHolo.MOD_ID
import sh.lem.ccholo.objects.renderers.CanvasRenderContext
import sh.lem.ccholo.objects.renderers.CanvasRenderPipelines
import sh.lem.ccholo.objects.renderers.FrameRenderer
import sh.lem.ccholo.objects.renderers.FramebufferPool

@EventBusSubscriber(Dist.CLIENT)
object CanvasRenderer {
  private val mc by lazy { Minecraft.getInstance() }

  @SubscribeEvent
  fun onRegisterRenderPipelines(event: RegisterRenderPipelinesEvent) {
    CanvasRenderPipelines.onRegisterRenderPipelines(event)
  }

  @SubscribeEvent
  fun onRegisterPipelineModifiers(event: RegisterPipelineModifiersEvent) {
    CanvasRenderPipelines.onRegisterPipelineModifiers(event)
  }

  @SubscribeEvent
  fun onRegisterPictureInPictureRenderers(event: RegisterPictureInPictureRenderersEvent) {
    event.register(Canvas2dPipState::class.java, ::Canvas2dPipRenderer)
  }

  @SubscribeEvent
  fun onRegisterGuiOverlays(event: RegisterGuiLayersEvent) {
    // Render 2D canvases AFTER the hotbar (and still before the spectator tablist; this differs from the Fabric mixin
    // which in turn was meant to mirror the original Forge event, which rendered before the hotbar)
    event.registerAbove(
      VanillaGuiLayers.HOTBAR,
      Identifier.fromNamespaceAndPath(MOD_ID, Canvas2dOverlay.ID),
      Canvas2dOverlay
    )
  }

  @SubscribeEvent
  fun onRenderLevelStage(event: RenderLevelStageEvent.AfterTranslucentBlocks) {
    // Render 3D canvases after translucent blocks, so they appear in the world properly
    val profiler = Profiler.get()
    profiler.push("plethora:renderCanvas3DOverlay")
    renderCanvas3DOverlay(event.poseStack)
    profiler.pop()
  }

  @SubscribeEvent
  fun onFlipFrame(event: FlipFrameEvent) {
    FramebufferPool.endFrame()
    FramebufferPool.beginFrame()
  }

  fun renderCanvas3DOverlay(poseStack: PoseStack) {
    val children = CanvasRootClient.getChildren(CanvasRoot.ID_3D) ?: return
    val buf = mc.renderBuffers().bufferSource()
    val ctx = CanvasRenderContext(poseStack, buf, is3d = true)

    CanvasRootClient.drawChildren(children.iterator(), ctx)
    buf.endBatch()
  }

  object Canvas2dOverlay : GuiLayer {
    const val ID = "canvas_2d"

    override fun render(
      guiGraphics: GuiGraphicsExtractor,
      deltaTracker: DeltaTracker
    ) {
      CanvasRootClient.getChildren(CanvasRoot.ID_2D) ?: return
      if (mc.font == null) return

      val width = guiGraphics.guiWidth()
      val height = guiGraphics.guiHeight()
      if (width <= 0 || height <= 0) return

      val guiScale = mc.window.guiScale
      guiGraphics.submitPictureInPictureRenderState(
        Canvas2dPipState(width, height, guiScale)
      )
    }
  }

  class Canvas2dPipState(
    private val width: Int,
    private val height: Int,
    val guiScale: Int
  ) : PictureInPictureRenderState {
    private val boundsRect = PictureInPictureRenderState.getBounds(0, 0, width, height, null)

    override fun x0(): Int = 0
    override fun x1(): Int = width
    override fun y0(): Int = 0
    override fun y1(): Int = height
    override fun scale(): Float = 1.0f
    override fun scissorArea(): ScreenRectangle? = null
    override fun bounds(): ScreenRectangle? = boundsRect
  }

  class Canvas2dPipRenderer(
    bufferSource: MultiBufferSource.BufferSource
  ) : PictureInPictureRenderer<Canvas2dPipState>(bufferSource) {
    override fun getRenderStateClass(): Class<Canvas2dPipState> = Canvas2dPipState::class.java

    override fun getTextureLabel(): String = "ccholo_canvas_2d"

    override fun textureIsReadyToBlit(renderState: Canvas2dPipState): Boolean = false

    override fun renderToTexture(renderState: Canvas2dPipState, poseStack: PoseStack) {
      val children = CanvasRootClient.getChildren(CanvasRoot.ID_2D) ?: return
      if (Minecraft.getInstance().font == null) return

      val profiler = Profiler.get()
      profiler.push("plethora:renderCanvas2DOverlay")

      val modelViewStack = RenderSystem.getModelViewStack()
      modelViewStack.pushMatrix()
      modelViewStack.identity()
      FrameRenderer.saveAndSetFog()

      try {
        poseStack.setIdentity()
        val s = renderState.guiScale.toFloat()
        poseStack.scale(s, s, s)

        val ctx = CanvasRenderContext(poseStack, bufferSource, is3d = false)
        CanvasRootClient.drawChildren(children.iterator(), ctx)
        bufferSource.endBatch()
      } finally {
        FrameRenderer.restoreFog()
        modelViewStack.popMatrix()
        profiler.pop()
      }
    }
  }
}
