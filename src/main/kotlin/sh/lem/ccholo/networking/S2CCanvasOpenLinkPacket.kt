package sh.lem.ccholo.networking

import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.neoforged.neoforge.network.handling.IPayloadContext
import sh.lem.ccholo.CCHolo.MOD_ID
import sh.lem.ccholo.canvas.CanvasHandlerClient
import sh.lem.ccholo.networking.CCHoloPacketHandler.wrapPacketHandler

data class S2CCanvasOpenLinkPacket(
  val url: String
) : CustomPacketPayload {
  override fun type(): CustomPacketPayload.Type<S2CCanvasOpenLinkPacket> = TYPE

  private fun encode(buf: FriendlyByteBuf) {
    buf.writeUtf(url)
  }

  companion object {
    const val URL_LIMIT = 512

    val TYPE = CustomPacketPayload.Type<S2CCanvasOpenLinkPacket>(
      Identifier.fromNamespaceAndPath(MOD_ID, "canvas_open_link")
    )

    val STREAM_CODEC: StreamCodec<FriendlyByteBuf, S2CCanvasOpenLinkPacket> =
      StreamCodec.ofMember(S2CCanvasOpenLinkPacket::encode, ::decode)

    private fun decode(buf: FriendlyByteBuf) = S2CCanvasOpenLinkPacket(
      url = buf.readUtf(URL_LIMIT)
    )

    fun handle(msg: S2CCanvasOpenLinkPacket, ctx: IPayloadContext) {
      ctx.enqueueWork {
        wrapPacketHandler {
          CanvasHandlerClient.onCanvasOpenLinkPacket(msg)
        }
      }
    }
  }
}
