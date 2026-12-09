package sh.lem.ccholo.networking

import io.netty.buffer.ByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerPlayer
import net.neoforged.neoforge.network.handling.IPayloadContext
import sh.lem.ccholo.canvas.CanvasHandlerServer

data class C2SCanvasStopCapturePacket(
  val canvasId: Int = 0,
) : CustomPacketPayload {
  override fun type(): CustomPacketPayload.Type<C2SCanvasStopCapturePacket> = TYPE

  companion object {
    // Replace "ccholo" with your mod ID constant if you have one
    val TYPE = CustomPacketPayload.Type<C2SCanvasStopCapturePacket>(
      Identifier.fromNamespaceAndPath("ccholo", "canvas_stop_capture")
    )

    val STREAM_CODEC: StreamCodec<ByteBuf, C2SCanvasStopCapturePacket> = StreamCodec.composite(
      ByteBufCodecs.INT, C2SCanvasStopCapturePacket::canvasId,
      ::C2SCanvasStopCapturePacket
    )

    fun handle(msg: C2SCanvasStopCapturePacket, ctx: IPayloadContext) {
      ctx.enqueueWork {
        val player = ctx.player() as? ServerPlayer ?: return@enqueueWork

        val root = CanvasHandlerServer.getRootForPlayer(player)
        root.stopCapture(player, false)
      }
    }
  }
}
