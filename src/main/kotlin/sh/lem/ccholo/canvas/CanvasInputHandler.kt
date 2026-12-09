package sh.lem.ccholo.canvas

import net.minecraft.client.Minecraft
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.client.event.ClientTickEvent
import net.neoforged.neoforge.client.event.InputEvent
import org.lwjgl.glfw.GLFW.GLFW_PRESS
import org.lwjgl.glfw.GLFW.GLFW_REPEAT
import sh.lem.ccholo.networking.C2SCanvasCaptureKeyPacket
import sh.lem.ccholo.networking.send

@EventBusSubscriber(Dist.CLIENT)
object CanvasInputHandler {
  private val mc by lazy { Minecraft.getInstance() }

  @SubscribeEvent
  fun onClientTick(event: ClientTickEvent.Post) {
    if (mc.level != null) {
      val root = CanvasRootClient

      // Open the key capture screen if an open is pending
      if (root.capturePendingOpen && mc.screen == null) {
        mc.setScreen(CanvasCapturingScreen())
        root.capturePendingOpen = false
      }

      // Send screen size packet if the screen size has changed
      root.updateScreenSize()
      if (root.pollScreenSizeDirty()) {
        root.sendScreenSizePacket()
      }
    }
  }

  @SubscribeEvent
  fun onKeyInput(event: InputEvent.Key) {
    // Forward subscribed key captures
    if (mc.screen == null && CanvasRootClient.keyCaptures.contains(event.key)) {
      C2SCanvasCaptureKeyPacket(
        key = event.key,
        down = event.action == GLFW_PRESS || event.action == GLFW_REPEAT,
        repeat = event.action == GLFW_REPEAT,
        captureMode = false
      ).send()
    }
  }
}
