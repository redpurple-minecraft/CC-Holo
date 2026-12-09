package sh.lem.ccholo.datagen

import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.data.event.GatherDataEvent
import sh.lem.ccholo.CCHolo

@EventBusSubscriber(modid = CCHolo.MOD_ID)
object CCHoloDatagen {
  @SubscribeEvent
  fun onGatherData(event: GatherDataEvent.Client) {
    event.createProvider(::CCHoloModelProvider)
    event.createProvider(::CCHoloLangProvider)
  }
}
