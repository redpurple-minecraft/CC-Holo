package sh.lem.ccholo.peripheral

import net.minecraft.core.BlockPos
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import sh.lem.ccholo.CCHolo

class HologramBlockEntity(
  pos: BlockPos,
  state: BlockState,
) : BlockEntity(
  CCHolo.BlockEntities.HOLOGRAM_BLOCK_ENTITY.get(),
  pos,
  state,
) {
  private var peripheral: HologramPeripheral? = null

  fun getPeripheral(): HologramPeripheral? {
    if (isRemoved) return null
    return peripheral ?: HologramPeripheral(this).also { peripheral = it }
  }

  fun onBreak() {
    peripheral?.onBreak()
  }
}
