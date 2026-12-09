package sh.lem.ccholo.networking

import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.neoforged.neoforge.network.handling.IPayloadContext
import sh.lem.ccholo.CCHolo.MOD_ID
import sh.lem.ccholo.canvas.CanvasHandlerClient
import sh.lem.ccholo.networking.CCHoloPacketHandler.wrapPacketHandler

data class S2CCanvasSetClipboardPacket(
  val text: String
) : CustomPacketPayload {
  override fun type(): CustomPacketPayload.Type<S2CCanvasSetClipboardPacket> = TYPE

  private fun encode(buf: FriendlyByteBuf) {
    buf.writeUtf(text)
  }

  companion object {
    const val PASTE_LIMIT = 512

    val TYPE = CustomPacketPayload.Type<S2CCanvasSetClipboardPacket>(
      Identifier.fromNamespaceAndPath(MOD_ID, "canvas_set_clipboard")
    )

    val STREAM_CODEC: StreamCodec<FriendlyByteBuf, S2CCanvasSetClipboardPacket> =
      StreamCodec.ofMember(S2CCanvasSetClipboardPacket::encode, ::decode)

    private fun decode(buf: FriendlyByteBuf) = S2CCanvasSetClipboardPacket(
      text = buf.readUtf(PASTE_LIMIT)
    )

    fun handle(msg: S2CCanvasSetClipboardPacket, ctx: IPayloadContext) {
      ctx.enqueueWork {
        wrapPacketHandler {
          CanvasHandlerClient.onCanvasSetClipboardPacket(msg)
        }
      }
    }
  }
}
