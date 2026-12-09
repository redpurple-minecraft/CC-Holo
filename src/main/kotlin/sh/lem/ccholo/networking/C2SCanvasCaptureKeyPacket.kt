package sh.lem.ccholo.networking

import io.netty.buffer.ByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerPlayer
import net.neoforged.neoforge.network.handling.IPayloadContext
import sh.lem.ccholo.canvas.CanvasHandlerServer
import sh.lem.ccholo.peripheral.HologramEvents.EVENT_KEY
import sh.lem.ccholo.peripheral.HologramEvents.EVENT_KEY_UP

data class C2SCanvasCaptureKeyPacket(
  val canvasId: Int = 0,
  val key: Int = 0,
  val repeat: Boolean = false,
  val down: Boolean = true,
  val captureMode: Boolean = false,
) : CustomPacketPayload {

  override fun type(): CustomPacketPayload.Type<C2SCanvasCaptureKeyPacket> = TYPE

  companion object {
    // Replace "ccholo" with your mod ID constant if you have one
    val TYPE = CustomPacketPayload.Type<C2SCanvasCaptureKeyPacket>(
      Identifier.fromNamespaceAndPath("ccholo", "canvas_capture_key")
    )

    val STREAM_CODEC: StreamCodec<ByteBuf, C2SCanvasCaptureKeyPacket> = StreamCodec.composite(
      ByteBufCodecs.INT, C2SCanvasCaptureKeyPacket::canvasId,
      ByteBufCodecs.INT, C2SCanvasCaptureKeyPacket::key,
      ByteBufCodecs.BOOL, C2SCanvasCaptureKeyPacket::repeat,
      ByteBufCodecs.BOOL, C2SCanvasCaptureKeyPacket::down,
      ByteBufCodecs.BOOL, C2SCanvasCaptureKeyPacket::captureMode,
      ::C2SCanvasCaptureKeyPacket
    )

    fun handle(msg: C2SCanvasCaptureKeyPacket, ctx: IPayloadContext) {
      ctx.enqueueWork {
        val player = ctx.player() as? ServerPlayer ?: return@enqueueWork

        val root = CanvasHandlerServer.getRootForPlayer(player)
        if (msg.down) {
          root.queuePlayerEvent(EVENT_KEY, player, msg.key, msg.repeat, msg.captureMode)
        } else {
          root.queuePlayerEvent(EVENT_KEY_UP, player, msg.key, msg.captureMode)
        }
      }
    }
  }
}
