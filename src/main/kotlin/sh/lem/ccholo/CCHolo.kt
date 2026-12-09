package sh.lem.ccholo

import dan200.computercraft.api.peripheral.PeripheralCapability
import net.minecraft.core.registries.Registries
import net.minecraft.resources.Identifier
import net.minecraft.world.item.GameMasterBlockItem
import net.minecraft.world.item.Rarity
import net.minecraft.world.level.block.entity.BlockEntityType
import net.neoforged.api.distmarker.Dist
import net.neoforged.fml.ModList
import net.neoforged.fml.common.Mod
import net.neoforged.fml.loading.FMLEnvironment
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent
import net.neoforged.neoforge.registries.DeferredBlock
import net.neoforged.neoforge.registries.DeferredHolder
import net.neoforged.neoforge.registries.DeferredItem
import net.neoforged.neoforge.registries.DeferredRegister
import org.slf4j.LoggerFactory
import sh.lem.ccholo.CCHolo.Items.HOLOGRAM_BLOCK_ITEM
import sh.lem.ccholo.networking.CCHoloPacketHandler
import sh.lem.ccholo.peripheral.HologramBlock
import sh.lem.ccholo.peripheral.HologramBlockEntity
import thedarkcolour.kotlinforforge.neoforge.forge.MOD_BUS
import java.util.function.Supplier

@Mod(CCHolo.MOD_ID)
object CCHolo {
  const val MOD_ID: String = "ccholo"
  val MOD_VERSION: String by lazy {
    ModList.get()
      .getModContainerById(MOD_ID)
      .map { it.modInfo.version.toString() }
      .orElse("unknown")
  }

  @JvmField
  val log = LoggerFactory.getLogger(MOD_ID)!!

  object Blocks {
    internal val REGISTRY: DeferredRegister.Blocks = DeferredRegister.createBlocks(MOD_ID)

    val HOLOGRAM_BLOCK: DeferredBlock<HologramBlock> = REGISTRY.registerBlock("hologram", ::HologramBlock)
  }

  object BlockEntities {
    internal val REGISTRY: DeferredRegister<BlockEntityType<*>> =
      DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID)

    val HOLOGRAM_BLOCK_ENTITY: DeferredHolder<BlockEntityType<*>, BlockEntityType<HologramBlockEntity>> =
      REGISTRY.register("hologram", Supplier {
        BlockEntityType(::HologramBlockEntity, Blocks.HOLOGRAM_BLOCK.get())
      })
  }

  object Items {
    internal val REGISTRY: DeferredRegister.Items = DeferredRegister.createItems(MOD_ID)

    val HOLOGRAM_BLOCK_ITEM: DeferredItem<GameMasterBlockItem> = REGISTRY.registerItem("hologram") { props ->
      GameMasterBlockItem(Blocks.HOLOGRAM_BLOCK.get(), props.rarity(Rarity.EPIC).useBlockDescriptionPrefix())
    }
  }

  object Peripherals {
    val HOLOGRAM_PERIPHERAL_ID: Identifier = Identifier.fromNamespaceAndPath(MOD_ID, "hologram")

    fun onRegisterCapabilities(event: RegisterCapabilitiesEvent) {
      event.registerBlockEntity(
        PeripheralCapability.get(),
        BlockEntities.HOLOGRAM_BLOCK_ENTITY.get()
      ) { be, _ -> be.getPeripheral() }
    }
  }

  object CreativeTabs {
    // Add the peripheral to CC's creative tab
    internal val TAB: Identifier = Identifier.fromNamespaceAndPath("computercraft", "tab")

    fun onCreativeTabBuildContents(event: BuildCreativeModeTabContentsEvent) {
      if (event.tabKey.identifier() == TAB) {
        event.accept(HOLOGRAM_BLOCK_ITEM)
      }
    }
  }

  init {
    // Registries
    Blocks.REGISTRY.register(MOD_BUS)
    BlockEntities.REGISTRY.register(MOD_BUS)
    Items.REGISTRY.register(MOD_BUS)

    // Mod bus listeners
    MOD_BUS.addListener(Peripherals::onRegisterCapabilities)
    MOD_BUS.addListener(CreativeTabs::onCreativeTabBuildContents)
    MOD_BUS.addListener(CCHoloPacketHandler::onRegisterPayloads)

    if (FMLEnvironment.getDist() == Dist.CLIENT) {
      CCHoloClient.init()
    }
  }
}
