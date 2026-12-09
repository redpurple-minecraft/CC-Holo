package sh.lem.ccholo.objects.object2d

import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.resources.Identifier
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.phys.Vec2
import sh.lem.ccholo.canvas.CanvasRoot
import sh.lem.ccholo.objects.BaseObject
import sh.lem.ccholo.objects.ItemObject
import sh.lem.ccholo.objects.ObjectRegistry.ITEM_2D
import sh.lem.ccholo.objects.Scalable
import sh.lem.ccholo.util.DirtyingProperty
import sh.lem.ccholo.util.readVec2
import sh.lem.ccholo.util.writeVec2

class Item2d(
  id: Int,
  parent: Int,
  canvasRoot: CanvasRoot,
) : BaseObject(id, parent, ITEM_2D, canvasRoot), Scalable, ItemObject, Positionable2d {
  override var position: Vec2 by DirtyingProperty(Vec2.ZERO)
  override var scale by DirtyingProperty(1.0f)

  internal var stack: ItemStack? = null
  override var item: Item? by DirtyingProperty(Items.STONE) { _, _, _ -> stack = null }
  override var nbt: CompoundTag? by DirtyingProperty(null) { _, _, _ -> stack = null }
  override var displayContext: ItemDisplayContext by DirtyingProperty(ItemDisplayContext.GUI)
  override var forceUnlit: Boolean by DirtyingProperty(false)

  override fun readInitial(buf: FriendlyByteBuf) {
    position = buf.readVec2()
    scale = buf.readFloat()

    val id = Identifier.tryParse(buf.readUtf())
    item = if (id != null) BuiltInRegistries.ITEM.getValue(id) else null
    nbt = buf.readNbt()
    displayContext = ItemDisplayContext.valueOf(buf.readUtf())
    forceUnlit = buf.readBoolean()
  }

  override fun writeInitial(buf: FriendlyByteBuf) {
    buf.writeVec2(position)
    buf.writeFloat(scale)
    buf.writeUtf(item?.let { BuiltInRegistries.ITEM.getKey(it).toString() } ?: "")
    buf.writeNbt(nbt)
    buf.writeUtf(displayContext.name)
    buf.writeBoolean(forceUnlit)
  }
}
