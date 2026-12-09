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
import sh.lem.ccholo.networking.C2SCanvasCaptureMousePacket.Event.CLICK
import sh.lem.ccholo.networking.C2SCanvasCaptureMousePacket.Event.MOVE
import sh.lem.ccholo.peripheral.HologramEvents.EVENT_MOUSE_CLICK
import sh.lem.ccholo.peripheral.HologramEvents.EVENT_MOUSE_DRAG
import sh.lem.ccholo.peripheral.HologramEvents.EVENT_MOUSE_MOVE
import sh.lem.ccholo.peripheral.HologramEvents.EVENT_MOUSE_UP
import sh.lem.ccholo.util.EntityHitInfo
import sh.lem.ccholo.util.OPTIONAL_BLOCK_HIT_RESULT_CODEC
import sh.lem.ccholo.util.OPTIONAL_ENTITY_HIT_INFO_CODEC
import java.util.Optional

data class C2SCanvasCaptureMousePacket(
  val canvasId: Int = 0,
  val event: Event = CLICK,
  val button: Int = 0,
  val x: Double = 0.0,
  val y: Double = 0.0,
  val blockHit: BlockHitResult? = null,
  val entityHit: EntityHitInfo? = null,
): CustomPacketPayload {
  override fun type(): CustomPacketPayload.Type<C2SCanvasCaptureMousePacket> = TYPE

  companion object {
    // Replace "ccholo" with your mod ID constant if you have one
    val TYPE = CustomPacketPayload.Type<C2SCanvasCaptureMousePacket>(
      Identifier.fromNamespaceAndPath("ccholo", "canvas_capture_mouse")
    )

    private val EVENT_CODEC: StreamCodec<ByteBuf, Event> =
      ByteBufCodecs.VAR_INT.map({ Event.entries[it] }, { it.ordinal })

    // Composite codecs top out at six fields; this packet has seven, so encode
    // the fields explicitly.
    val STREAM_CODEC: StreamCodec<ByteBuf, C2SCanvasCaptureMousePacket> =
      StreamCodec.of<ByteBuf, C2SCanvasCaptureMousePacket>(
        { buf, msg ->
          ByteBufCodecs.INT.encode(buf, msg.canvasId)
          EVENT_CODEC.encode(buf, msg.event)
          ByteBufCodecs.INT.encode(buf, msg.button)
          ByteBufCodecs.DOUBLE.encode(buf, msg.x)
          ByteBufCodecs.DOUBLE.encode(buf, msg.y)
          OPTIONAL_BLOCK_HIT_RESULT_CODEC.encode(buf, Optional.ofNullable(msg.blockHit))
          OPTIONAL_ENTITY_HIT_INFO_CODEC.encode(buf, Optional.ofNullable(msg.entityHit))
        },
        { buf ->
          C2SCanvasCaptureMousePacket(
            canvasId = ByteBufCodecs.INT.decode(buf),
            event = EVENT_CODEC.decode(buf),
            button = ByteBufCodecs.INT.decode(buf),
            x = ByteBufCodecs.DOUBLE.decode(buf),
            y = ByteBufCodecs.DOUBLE.decode(buf),
            blockHit = OPTIONAL_BLOCK_HIT_RESULT_CODEC.decode(buf).orElse(null),
            entityHit = OPTIONAL_ENTITY_HIT_INFO_CODEC.decode(buf).orElse(null),
          )
        }
      )

    fun handle(msg: C2SCanvasCaptureMousePacket, ctx: IPayloadContext) {
      ctx.enqueueWork {
        val player = ctx.player() as? ServerPlayer ?: return@enqueueWork
        val root = CanvasHandlerServer.getRootForPlayer(player)

        val hitTable = HitResultUtil.createHitResultTable(msg.blockHit, msg.entityHit, player.level())

        // For mouse_move, always send the first argument (e.g. button, direction) as 1, to maintain backwards
        // compatibility with programs that perform blanket-handling for all mouse events.
        val button = if (msg.event == MOVE) 1 else msg.button
        root.queuePlayerEvent(msg.event.ccEvent, player, button, msg.x, msg.y, hitTable)
      }
    }
  }

  enum class Event(val ccEvent: String) {
    CLICK(EVENT_MOUSE_CLICK),
    UP(EVENT_MOUSE_UP),
    DRAG(EVENT_MOUSE_DRAG),
    MOVE(EVENT_MOUSE_MOVE)
  }
}
