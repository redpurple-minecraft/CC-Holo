package sh.lem.ccholo.networking

import io.netty.buffer.ByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerPlayer
import net.neoforged.neoforge.network.handling.IPayloadContext
import sh.lem.ccholo.canvas.CanvasHandlerServer
import sh.lem.ccholo.peripheral.HologramEvents.EVENT_PASTE
import sh.lem.ccholo.util.BYTE_BUFFER_CODEC
import sh.lem.ccholo.util.CCStringUtil
import java.nio.ByteBuffer

data class C2SCanvasCapturePastePacket(
  val canvasId: Int = 0,
  val text: ByteBuffer = ByteBuffer.allocate(0),
): CustomPacketPayload {
  override fun type(): CustomPacketPayload.Type<C2SCanvasCapturePastePacket> = TYPE

  companion object {
    // Replace "ccholo" with your mod ID constant if you have one
    val TYPE = CustomPacketPayload.Type<C2SCanvasCapturePastePacket>(
      Identifier.fromNamespaceAndPath("ccholo", "canvas_capture_paste")
    )

    val STREAM_CODEC: StreamCodec<ByteBuf, C2SCanvasCapturePastePacket> = StreamCodec.composite(
      ByteBufCodecs.INT, C2SCanvasCapturePastePacket::canvasId,
      BYTE_BUFFER_CODEC, C2SCanvasCapturePastePacket::text,
      ::C2SCanvasCapturePastePacket
    )

    fun handle(msg: C2SCanvasCapturePastePacket, ctx: IPayloadContext) {
      ctx.enqueueWork {
        val player = ctx.player() as? ServerPlayer ?: return@enqueueWork

        val root = CanvasHandlerServer.getRootForPlayer(player)
        if (msg.text.remaining() > 0 && isValidClipboard(msg.text)) {
          root.queuePlayerEvent(EVENT_PASTE, player, Charsets.UTF_8.decode(msg.text).toString())
        }
      }
    }

    private fun isValidClipboard(buffer: ByteBuffer): Boolean {
      for (i in buffer.position() until buffer.limit()) {
        if (!CCStringUtil.isTypableChar(buffer.get(i).toInt() and 0xFF)) return false
      }
      return true
    }
  }
}
