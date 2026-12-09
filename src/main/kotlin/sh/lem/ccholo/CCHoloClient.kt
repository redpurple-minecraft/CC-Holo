package sh.lem.ccholo

import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.KeyMapping
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent
import net.neoforged.neoforge.client.settings.KeyConflictContext
import net.neoforged.neoforge.common.util.Lazy
import org.lwjgl.glfw.GLFW
import sh.lem.ccholo.CCHolo.MOD_ID
import thedarkcolour.kotlinforforge.neoforge.forge.MOD_BUS

object CCHoloClient {
  object KeyBindings {
    internal val CAPTURE_CLOSE: Lazy<KeyMapping> = Lazy.of {
      KeyMapping(
        "key.${MOD_ID}.capture_close",
        KeyConflictContext.GUI,
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_ESCAPE,
        KeyMapping.Category.GAMEPLAY
      )
    }

    fun onRegisterKeyMappings(event: RegisterKeyMappingsEvent) {
      event.register(CAPTURE_CLOSE.get())
    }
  }

  fun init() {
    MOD_BUS.addListener(KeyBindings::onRegisterKeyMappings)
  }
}
