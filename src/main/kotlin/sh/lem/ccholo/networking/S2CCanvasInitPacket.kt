package sh.lem.ccholo.networking

import it.unimi.dsi.fastutil.ints.IntOpenHashSet
import it.unimi.dsi.fastutil.ints.IntSet
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.neoforged.neoforge.network.handling.IPayloadContext
import sh.lem.ccholo.CCHolo.MOD_ID
import sh.lem.ccholo.canvas.CanvasHandlerClient
import sh.lem.ccholo.networking.CCHoloPacketHandler.wrapPacketHandler
import sh.lem.ccholo.objects.BaseObject
import sh.lem.ccholo.objects.ObjectRegistry

data class S2CCanvasInitPacket(
  val canvasId: Int,
  val objects: Collection<BaseObject>,
  val capturing: Boolean,
  val capturingMouseMove: Boolean,
  val hidingMouse: Boolean,
  val hidingText: Boolean,
  val keyCaptures: IntSet
) : CustomPacketPayload {
  override fun type(): CustomPacketPayload.Type<S2CCanvasInitPacket> = TYPE

  private fun encode(buf: RegistryFriendlyByteBuf) {
    buf.writeInt(canvasId)
    buf.writeCollection(objects, ObjectRegistry::write)
    buf.writeBoolean(capturing)
    buf.writeBoolean(capturingMouseMove)
    buf.writeBoolean(hidingMouse)
    buf.writeBoolean(hidingText)
    buf.writeVarIntArray(keyCaptures.toIntArray())
  }

  companion object {
    val TYPE = CustomPacketPayload.Type<S2CCanvasInitPacket>(
      Identifier.fromNamespaceAndPath(MOD_ID, "canvas_init")
    )

    val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, S2CCanvasInitPacket> =
      StreamCodec.ofMember(S2CCanvasInitPacket::encode, ::decode)

    private fun decode(buf: RegistryFriendlyByteBuf) = S2CCanvasInitPacket(
      canvasId = buf.readInt(),
      objects = buf.readCollection({ mutableListOf<BaseObject>() }, ObjectRegistry::read)
        .apply { sortWith(BaseObject.SORTING_ORDER) }, // Sort by ID to guarantee parents load before their children
      capturing = buf.readBoolean(),
      capturingMouseMove = buf.readBoolean(),
      hidingMouse = buf.readBoolean(),
      hidingText = buf.readBoolean(),
      keyCaptures = IntOpenHashSet(buf.readVarIntArray())
    )

    fun handle(msg: S2CCanvasInitPacket, ctx: IPayloadContext) {
      ctx.enqueueWork {
        wrapPacketHandler {
          CanvasHandlerClient.onCanvasInitPacket(msg)
        }
      }
    }
  }
}
