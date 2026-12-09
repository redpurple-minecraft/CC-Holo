package sh.lem.ccholo.networking

import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.neoforged.neoforge.network.handling.IPayloadContext
import sh.lem.ccholo.CCHolo.MOD_ID
import sh.lem.ccholo.canvas.CanvasHandlerClient
import sh.lem.ccholo.canvas.DEFAULT_RAYCAST_RANGE
import sh.lem.ccholo.networking.CCHoloPacketHandler.wrapPacketHandler

data class S2CCanvasRequestRaycastPacket(
  val requestId: Long = 0,
  val range: Double = DEFAULT_RAYCAST_RANGE,
) : CustomPacketPayload {
  override fun type(): CustomPacketPayload.Type<S2CCanvasRequestRaycastPacket> = TYPE

  private fun encode(buf: FriendlyByteBuf) {
    buf.writeLong(requestId)
    buf.writeDouble(range)
  }

  companion object {
    val TYPE = CustomPacketPayload.Type<S2CCanvasRequestRaycastPacket>(
      Identifier.fromNamespaceAndPath(MOD_ID, "canvas_request_raycast")
    )

    val STREAM_CODEC: StreamCodec<FriendlyByteBuf, S2CCanvasRequestRaycastPacket> =
      StreamCodec.ofMember(S2CCanvasRequestRaycastPacket::encode, ::decode)

    private fun decode(buf: FriendlyByteBuf) = S2CCanvasRequestRaycastPacket(
      requestId = buf.readLong(),
      range = buf.readDouble()
    )

    fun handle(msg: S2CCanvasRequestRaycastPacket, ctx: IPayloadContext) {
      ctx.enqueueWork {
        wrapPacketHandler {
          CanvasHandlerClient.onCanvasRequestRaycastPacket(msg)
        }
      }
    }
  }
}
