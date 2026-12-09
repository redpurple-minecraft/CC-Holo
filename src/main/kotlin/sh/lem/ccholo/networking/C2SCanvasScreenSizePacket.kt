package sh.lem.ccholo.networking

import io.netty.buffer.ByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerPlayer
import net.neoforged.neoforge.network.handling.IPayloadContext
import sh.lem.ccholo.canvas.CanvasHandlerServer
import sh.lem.ccholo.peripheral.HologramEvents.EVENT_SCREEN_SIZE

data class C2SCanvasScreenSizePacket(
  val canvasId: Int = 0,
  val screenWidth: Int,
  val screenHeight: Int,
  val guiScaledWidth: Int,
  val guiScaledHeight: Int,
  val guiScale: Double,
  val timezone: String,
  val timezoneOffsetSeconds: Int
): CustomPacketPayload {
  override fun type(): CustomPacketPayload.Type<C2SCanvasScreenSizePacket> = TYPE

  companion object {
    // Replace "ccholo" with your mod ID constant if you have one
    val TYPE = CustomPacketPayload.Type<C2SCanvasScreenSizePacket>(
      Identifier.fromNamespaceAndPath("ccholo", "canvas_screen_size")
    )

    // Composite codecs top out at six fields; this packet has eight, so encode
    // the fields explicitly.
    val STREAM_CODEC: StreamCodec<ByteBuf, C2SCanvasScreenSizePacket> =
      StreamCodec.of<ByteBuf, C2SCanvasScreenSizePacket>(
        { buf, msg ->
          ByteBufCodecs.INT.encode(buf, msg.canvasId)
          ByteBufCodecs.INT.encode(buf, msg.screenWidth)
          ByteBufCodecs.INT.encode(buf, msg.screenHeight)
          ByteBufCodecs.INT.encode(buf, msg.guiScaledWidth)
          ByteBufCodecs.INT.encode(buf, msg.guiScaledHeight)
          ByteBufCodecs.DOUBLE.encode(buf, msg.guiScale)
          ByteBufCodecs.STRING_UTF8.encode(buf, msg.timezone)
          ByteBufCodecs.INT.encode(buf, msg.timezoneOffsetSeconds)
        },
        { buf ->
          C2SCanvasScreenSizePacket(
            canvasId = ByteBufCodecs.INT.decode(buf),
            screenWidth = ByteBufCodecs.INT.decode(buf),
            screenHeight = ByteBufCodecs.INT.decode(buf),
            guiScaledWidth = ByteBufCodecs.INT.decode(buf),
            guiScaledHeight = ByteBufCodecs.INT.decode(buf),
            guiScale = ByteBufCodecs.DOUBLE.decode(buf),
            timezone = ByteBufCodecs.STRING_UTF8.decode(buf),
            timezoneOffsetSeconds = ByteBufCodecs.INT.decode(buf),
          )
        }
      )

    fun handle(msg: C2SCanvasScreenSizePacket, ctx: IPayloadContext) {
      ctx.enqueueWork {
        val player = ctx.player() as? ServerPlayer ?: return@enqueueWork

        val root = CanvasHandlerServer.getRootForPlayer(player)

        root.screenWidth = msg.screenWidth.coerceAtLeast(1)
        root.screenHeight = msg.screenHeight.coerceAtLeast(1)
        root.guiScaledWidth = msg.guiScaledWidth.coerceAtLeast(1)
        root.guiScaledHeight = msg.guiScaledHeight.coerceAtLeast(1)
        root.guiScale = msg.guiScale.coerceAtLeast(0.1)

        root.timezone = msg.timezone
        root.timezoneOffsetSeconds = msg.timezoneOffsetSeconds

        if (root.pollScreenSizeDirty()) {
          root.queuePlayerEvent(
            EVENT_SCREEN_SIZE,
            player,
            root.screenWidth,
            root.screenHeight,
            root.guiScaledWidth,
            root.guiScaledHeight,
            root.guiScale
          )
        }
      }
    }
  }
}
