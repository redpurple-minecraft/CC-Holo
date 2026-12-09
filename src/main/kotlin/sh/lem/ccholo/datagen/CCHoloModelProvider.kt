package sh.lem.ccholo.datagen

import net.minecraft.client.data.models.BlockModelGenerators
import net.minecraft.client.data.models.ItemModelGenerators
import net.minecraft.client.data.models.ModelProvider
import net.minecraft.data.PackOutput
import sh.lem.ccholo.CCHolo.Blocks
import sh.lem.ccholo.CCHolo.MOD_ID

class CCHoloModelProvider(output: PackOutput) : ModelProvider(output, MOD_ID) {
  override fun registerModels(blockModels: BlockModelGenerators, itemModels: ItemModelGenerators) {
    blockModels.createTrivialCube(Blocks.HOLOGRAM_BLOCK.get())
  }
}
