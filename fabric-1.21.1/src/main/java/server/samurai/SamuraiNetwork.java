package server.samurai;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

final class SamuraiNetwork {
    private SamuraiNetwork() {}

    static void sendNear(ServerLevel level, Vec3 origin, CustomPacketPayload payload) {
        for (var player : PlayerLookup.around(level, origin, 64)) {
            if (ServerPlayNetworking.canSend(player, payload.type())) {
                ServerPlayNetworking.send(player, payload);
            }
        }
    }
}
