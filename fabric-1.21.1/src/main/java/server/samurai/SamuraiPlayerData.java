package server.samurai;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

public interface SamuraiPlayerData {
    CompoundTag samuraiData();

    static CompoundTag of(ServerPlayer player) {
        return ((SamuraiPlayerData) player).samuraiData();
    }
}
