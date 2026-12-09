package sh.lem.ccholo.networking

import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.neoforged.api.distmarker.Dist
import net.neoforged.api.distmarker.OnlyIn
import net.neoforged.neoforge.client.network.ClientPacketDistributor


fun CustomPacketPayload.send() {
  ClientPacketDistributor.sendToServer(this)
}
