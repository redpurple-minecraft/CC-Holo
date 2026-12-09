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
import sh.lem.ccholo.util.EntityHitInfo
import sh.lem.ccholo.util.OPTIONAL_BLOCK_HIT_RESULT_CODEC
import sh.lem.ccholo.util.OPTIONAL_ENTITY_HIT_INFO_CODEC
import java.util.Optional

data class C2SCanvasRaycastPacket(
  val requestId: Long = 0,
  val blockHit: BlockHitResult? = null,
  val entityHit: EntityHitInfo? = null,
): CustomPacketPayload {
  override fun type(): CustomPacketPayload.Type<C2SCanvasRaycastPacket> = TYPE

  companion object {
    // Replace "ccholo" with your mod ID constant if you have one
    val TYPE = CustomPacketPayload.Type<C2SCanvasRaycastPacket>(
      Identifier.fromNamespaceAndPath("ccholo", "canvas_raycast")
    )

    val STREAM_CODEC: StreamCodec<ByteBuf, C2SCanvasRaycastPacket> = StreamCodec.composite(
      ByteBufCodecs.VAR_LONG, C2SCanvasRaycastPacket::requestId,
      OPTIONAL_BLOCK_HIT_RESULT_CODEC, { msg -> Optional.ofNullable(msg.blockHit) },
      OPTIONAL_ENTITY_HIT_INFO_CODEC, { msg -> Optional.ofNullable(msg.entityHit) },
      { requestId, blockHit, entityHit ->
        C2SCanvasRaycastPacket(requestId, blockHit.orElse(null), entityHit.orElse(null))
      }
    )

    fun handle(msg: C2SCanvasRaycastPacket, ctx: IPayloadContext) {
      ctx.enqueueWork {
        val player = ctx.player() as? ServerPlayer ?: return@enqueueWork
        val hitTable = HitResultUtil.createHitResultTable(msg.blockHit, msg.entityHit, player.level())
        CanvasHandlerServer.respondToRaycast(player, msg.requestId, hitTable)
      }
    }
  }
}
