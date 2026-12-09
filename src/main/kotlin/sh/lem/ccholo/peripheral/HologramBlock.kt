package sh.lem.ccholo.peripheral

import net.minecraft.core.BlockPos
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.GameMasterBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.material.MapColor

class HologramBlock(properties: Properties) : Block(
  properties
    .mapColor(MapColor.STONE)
    .requiresCorrectToolForDrops()
    .strength(-1.0F, 3600000.0F)
    .noLootTable()
), EntityBlock, GameMasterBlock {
  override fun newBlockEntity(pos: BlockPos, state: BlockState) = HologramBlockEntity(pos, state)

  override fun playerDestroy(
    level: Level,
    player: Player,
    pos: BlockPos,
    state: BlockState,
    blockEntity: BlockEntity?,
    destroyedWith: ItemStack
  ) {
    (blockEntity as? HologramBlockEntity ?: level.getBlockEntity(pos) as? HologramBlockEntity)?.onBreak()

    super.playerDestroy(level, player, pos, state, blockEntity, destroyedWith)
  }
}
