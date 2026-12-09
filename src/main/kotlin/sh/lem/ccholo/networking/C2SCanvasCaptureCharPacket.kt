package sh.lem.ccholo.networking

import io.netty.buffer.ByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerPlayer
import net.neoforged.neoforge.network.handling.IPayloadContext
import sh.lem.ccholo.canvas.CanvasHandlerServer
import sh.lem.ccholo.peripheral.HologramEvents.EVENT_CHAR

data class C2SCanvasCaptureCharPacket(
  val canvasId: Int = 0,
  val char: Int = 0,
) : CustomPacketPayload {
  override fun type(): CustomPacketPayload.Type<C2SCanvasCaptureCharPacket> = TYPE

  companion object {
    // Replace "ccholo" with your mod ID constant if you have one
    val TYPE = CustomPacketPayload.Type<C2SCanvasCaptureCharPacket>(
      Identifier.fromNamespaceAndPath("ccholo", "canvas_capture_char")
    )

    val STREAM_CODEC: StreamCodec<ByteBuf, C2SCanvasCaptureCharPacket> = StreamCodec.composite(
      ByteBufCodecs.INT, C2SCanvasCaptureCharPacket::canvasId,
      ByteBufCodecs.INT, C2SCanvasCaptureCharPacket::char,
      ::C2SCanvasCaptureCharPacket
    )

    fun handle(msg: C2SCanvasCaptureCharPacket, ctx: IPayloadContext) {
      ctx.enqueueWork {
        val player = ctx.player() as? ServerPlayer ?: return@enqueueWork

        val root = CanvasHandlerServer.getRootForPlayer(player)
        root.queuePlayerEvent(EVENT_CHAR, player, byteArrayOf(msg.char.toByte()))
      }
    }
  }
}
