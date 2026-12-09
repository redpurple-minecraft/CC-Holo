package sh.lem.ccholo.networking

import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.server.level.ServerPlayer
import net.neoforged.neoforge.network.PacketDistributor

fun CustomPacketPayload.send(player: ServerPlayer) {
  PacketDistributor.sendToPlayer(player, this)
}
