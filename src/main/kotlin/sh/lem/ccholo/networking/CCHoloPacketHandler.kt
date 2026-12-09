package sh.lem.ccholo.networking

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent
import sh.lem.ccholo.CCHolo

object CCHoloPacketHandler {
  const val PROTOCOL_VERSION = "1"

  fun onRegisterPayloads(event: RegisterPayloadHandlersEvent) {
    val registrar = event.registrar(PROTOCOL_VERSION)

    // S->C (Play to Client)
    registrar.playToClient(
      S2CCanvasInitPacket.TYPE,
      S2CCanvasInitPacket.STREAM_CODEC,
      S2CCanvasInitPacket::handle
    )
    registrar.playToClient(
      S2CCanvasUpdatePacket.TYPE,
      S2CCanvasUpdatePacket.STREAM_CODEC,
      S2CCanvasUpdatePacket::handle
    )
    registrar.playToClient(
      S2CCanvasCaptureStatePacket.TYPE,
      S2CCanvasCaptureStatePacket.STREAM_CODEC,
      S2CCanvasCaptureStatePacket::handle
    )
    registrar.playToClient(
      S2CCanvasSetClipboardPacket.TYPE,
      S2CCanvasSetClipboardPacket.STREAM_CODEC,
      S2CCanvasSetClipboardPacket::handle
    )
    registrar.playToClient(
      S2CCanvasOpenLinkPacket.TYPE,
      S2CCanvasOpenLinkPacket.STREAM_CODEC,
      S2CCanvasOpenLinkPacket::handle
    )
    registrar.playToClient(
      S2CCanvasRequestRaycastPacket.TYPE,
      S2CCanvasRequestRaycastPacket.STREAM_CODEC,
      S2CCanvasRequestRaycastPacket::handle
    )

    // C->S (Play to Server)
    registrar.playToServer(
      C2SCanvasStopCapturePacket.TYPE,
      C2SCanvasStopCapturePacket.STREAM_CODEC,
      C2SCanvasStopCapturePacket::handle
    )
    registrar.playToServer(
      C2SCanvasCaptureCharPacket.TYPE,
      C2SCanvasCaptureCharPacket.STREAM_CODEC,
      C2SCanvasCaptureCharPacket::handle
    )
    registrar.playToServer(
      C2SCanvasCaptureKeyPacket.TYPE,
      C2SCanvasCaptureKeyPacket.STREAM_CODEC,
      C2SCanvasCaptureKeyPacket::handle
    )
    registrar.playToServer(
      C2SCanvasCaptureMousePacket.TYPE,
      C2SCanvasCaptureMousePacket.STREAM_CODEC,
      C2SCanvasCaptureMousePacket::handle
    )
    registrar.playToServer(
      C2SCanvasCapturePastePacket.TYPE,
      C2SCanvasCapturePastePacket.STREAM_CODEC,
      C2SCanvasCapturePastePacket::handle
    )
    registrar.playToServer(
      C2SCanvasCaptureScrollPacket.TYPE,
      C2SCanvasCaptureScrollPacket.STREAM_CODEC,
      C2SCanvasCaptureScrollPacket::handle
    )
    registrar.playToServer(
      C2SCanvasScreenSizePacket.TYPE,
      C2SCanvasScreenSizePacket.STREAM_CODEC,
      C2SCanvasScreenSizePacket::handle
    )
    registrar.playToServer(
      C2SCanvasRaycastPacket.TYPE,
      C2SCanvasRaycastPacket.STREAM_CODEC,
      C2SCanvasRaycastPacket::handle
    )
  }

  inline fun wrapPacketHandler(body: () -> Unit) = try {
    body()
  } catch (e: Exception) {
    CCHolo.log.error("Error while handling packet", e)
  } catch (e: LinkageError) {
    CCHolo.log.error("Critical error while handling packet (LinkageError)", e)
  } catch (e: VirtualMachineError) {
    CCHolo.log.error("Critical error while handling packet (VirtualMachineError)", e)
  }
}
