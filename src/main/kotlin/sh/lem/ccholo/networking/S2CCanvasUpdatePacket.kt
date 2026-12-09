package sh.lem.ccholo.networking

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

data class S2CCanvasUpdatePacket(
  val canvasId: Int = 0,
  var changed: MutableList<BaseObject> = mutableListOf(),
  var removed: IntArray = IntArray(0),
) : CustomPacketPayload {
  override fun type(): CustomPacketPayload.Type<S2CCanvasUpdatePacket> = TYPE

  private fun encode(buf: RegistryFriendlyByteBuf) {
    buf.writeInt(canvasId)
    buf.writeCollection(changed, ObjectRegistry::write)
    buf.writeVarIntArray(removed)
  }

  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (javaClass != other?.javaClass) return false

    other as S2CCanvasUpdatePacket

    if (canvasId != other.canvasId) return false
    if (changed != other.changed) return false
    if (!removed.contentEquals(other.removed)) return false

    return true
  }

  override fun hashCode(): Int {
    var result = canvasId
    result = 31 * result + changed.hashCode()
    result = 31 * result + removed.contentHashCode()
    return result
  }

  companion object {
    val TYPE = CustomPacketPayload.Type<S2CCanvasUpdatePacket>(
      Identifier.fromNamespaceAndPath(MOD_ID, "canvas_update")
    )

    val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, S2CCanvasUpdatePacket> =
      StreamCodec.ofMember(S2CCanvasUpdatePacket::encode, ::decode)

    private fun decode(buf: RegistryFriendlyByteBuf) = S2CCanvasUpdatePacket(
      canvasId = buf.readInt(),
      changed = buf.readCollection({ mutableListOf<BaseObject>() }, ObjectRegistry::read)
        .apply { sortWith(BaseObject.SORTING_ORDER) }, // Sort by ID to guarantee parents load before their children
      removed = buf.readVarIntArray(),
    )

    fun handle(msg: S2CCanvasUpdatePacket, ctx: IPayloadContext) {
      ctx.enqueueWork {
        wrapPacketHandler {
          CanvasHandlerClient.onCanvasUpdatePacket(msg)
        }
      }
    }
  }
}
