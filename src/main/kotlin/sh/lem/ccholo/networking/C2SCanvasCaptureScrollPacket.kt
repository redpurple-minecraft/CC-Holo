package sh.lem.ccholo.networking

import io.netty.buffer.ByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.phys.BlockHitResult
import net.neoforged.neoforge.network.handling.IPayloadContext
import sh.lem.ccholo.canvas.CanvasHandlerServer
import sh.lem.ccholo.peripheral.HologramEvents.EVENT_MOUSE_SCROLL
import sh.lem.ccholo.util.EntityHitInfo
import sh.lem.ccholo.util.OPTIONAL_BLOCK_HIT_RESULT_CODEC
import sh.lem.ccholo.util.OPTIONAL_ENTITY_HIT_INFO_CODEC
import java.util.Optional

data class C2SCanvasCaptureScrollPacket(
  val canvasId: Int = 0,
  val direction: Int = 0,
  val x: Double = 0.0,
  val y: Double = 0.0,
  val blockHit: BlockHitResult? = null,
  val entityHit: EntityHitInfo? = null,
): CustomPacketPayload {
  override fun type(): CustomPacketPayload.Type<C2SCanvasCaptureScrollPacket> = TYPE

  companion object {
    // Replace "ccholo" with your mod ID constant if you have one
    val TYPE = CustomPacketPayload.Type<C2SCanvasCaptureScrollPacket>(
      Identifier.fromNamespaceAndPath("ccholo", "canvas_capture_scroll")
    )

    val STREAM_CODEC: StreamCodec<ByteBuf, C2SCanvasCaptureScrollPacket> = StreamCodec.composite(
      ByteBufCodecs.INT, C2SCanvasCaptureScrollPacket::canvasId,
      ByteBufCodecs.INT, C2SCanvasCaptureScrollPacket::direction,
      ByteBufCodecs.DOUBLE, C2SCanvasCaptureScrollPacket::x,
      ByteBufCodecs.DOUBLE, C2SCanvasCaptureScrollPacket::y,
      OPTIONAL_BLOCK_HIT_RESULT_CODEC, { msg -> Optional.ofNullable(msg.blockHit) },
      OPTIONAL_ENTITY_HIT_INFO_CODEC, { msg -> Optional.ofNullable(msg.entityHit) },
      { canvasId, direction, x, y, blockHit, entityHit ->
        C2SCanvasCaptureScrollPacket(
          canvasId, direction, x, y, blockHit.orElse(null), entityHit.orElse(null)
        )
      }
    )

    fun handle(msg: C2SCanvasCaptureScrollPacket, ctx: IPayloadContext) {
      ctx.enqueueWork {
        val player = ctx.player() as? ServerPlayer ?: return@enqueueWork

        val root = CanvasHandlerServer.getRootForPlayer(player)
        val hitTable = HitResultUtil.createHitResultTable(msg.blockHit, msg.entityHit, player.level())
        root.queuePlayerEvent(EVENT_MOUSE_SCROLL, player, msg.direction, msg.x, msg.y, hitTable)
      }
    }
  }
}
