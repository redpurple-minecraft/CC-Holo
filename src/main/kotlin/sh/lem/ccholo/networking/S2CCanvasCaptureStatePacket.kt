package sh.lem.ccholo.networking

import it.unimi.dsi.fastutil.ints.IntOpenHashSet
import it.unimi.dsi.fastutil.ints.IntSet
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.neoforged.neoforge.network.handling.IPayloadContext
import sh.lem.ccholo.CCHolo.MOD_ID
import sh.lem.ccholo.canvas.CanvasHandlerClient
import sh.lem.ccholo.networking.CCHoloPacketHandler.wrapPacketHandler

data class S2CCanvasCaptureStatePacket(
  val canvasId: Int,
  val capturing: Boolean,
  val capturingMouseMove: Boolean,
  val hidingMouse: Boolean,
  val hidingText: Boolean,
  val keyCaptures: IntSet
) : CustomPacketPayload {
  override fun type(): CustomPacketPayload.Type<S2CCanvasCaptureStatePacket> = TYPE

  private fun encode(buf: FriendlyByteBuf) {
    buf.writeInt(canvasId)
    buf.writeBoolean(capturing)
    buf.writeBoolean(capturingMouseMove)
    buf.writeBoolean(hidingMouse)
    buf.writeBoolean(hidingText)
    buf.writeVarIntArray(keyCaptures.toIntArray())
  }

  companion object {
    val TYPE = CustomPacketPayload.Type<S2CCanvasCaptureStatePacket>(
      Identifier.fromNamespaceAndPath(MOD_ID, "canvas_capture_state")
    )

    val STREAM_CODEC: StreamCodec<FriendlyByteBuf, S2CCanvasCaptureStatePacket> =
      StreamCodec.ofMember(S2CCanvasCaptureStatePacket::encode, ::decode)

    private fun decode(buf: FriendlyByteBuf) = S2CCanvasCaptureStatePacket(
      canvasId = buf.readInt(),
      capturing = buf.readBoolean(),
      capturingMouseMove = buf.readBoolean(),
      hidingMouse = buf.readBoolean(),
      hidingText = buf.readBoolean(),
      keyCaptures = IntOpenHashSet(buf.readVarIntArray())
    )

    fun handle(msg: S2CCanvasCaptureStatePacket, ctx: IPayloadContext) {
      ctx.enqueueWork {
        wrapPacketHandler {
          CanvasHandlerClient.onCanvasCaptureStatePacket(msg)
        }
      }
    }
  }
}
