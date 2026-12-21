package server.samurai.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import server.samurai.SamuraiPlayerData;

@Mixin(ServerPlayer.class)
abstract class SamuraiPlayerDataMixin implements SamuraiPlayerData {
    @Unique private CompoundTag samurai$data = new CompoundTag();

    @Override
    public CompoundTag samuraiData() {
        return samurai$data;
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void samurai$load(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains("samurai_rpg:data", Tag.TAG_COMPOUND)) {
            samurai$data = tag.getCompound("samurai_rpg:data");
        } else {
            var forge = tag.getCompound("NeoForgeData");
            if (forge.isEmpty()) forge = tag.getCompound("ForgeData");
            if (forge.contains("PlayerPersisted", Tag.TAG_COMPOUND)) {
                var persisted = forge.getCompound("PlayerPersisted");
                var samurai = new CompoundTag();
                for (String key : persisted.getAllKeys()) {
                    if (key.startsWith("samurai_") || key.startsWith("server_samurai_")) {
                        samurai.put(key, persisted.get(key).copy());
                    }
                }
                samurai$data.put("PlayerPersisted", samurai);
            }
            if (forge.contains("server_samurai_berserk_active")) {
                samurai$data.putBoolean("server_samurai_berserk_active", forge.getBoolean("server_samurai_berserk_active"));
            }
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    private void samurai$save(CompoundTag tag, CallbackInfo ci) {
        if (!samurai$data.isEmpty()) tag.put("samurai_rpg:data", samurai$data.copy());
    }

    @Inject(method = "restoreFrom", at = @At("RETURN"))
    private void samurai$copy(ServerPlayer original, boolean alive, CallbackInfo ci) {
        var old = SamuraiPlayerData.of(original);
        if (alive) {
            samurai$data = old.copy();
        } else if (old.contains("PlayerPersisted", Tag.TAG_COMPOUND)) {
            samurai$data.put("PlayerPersisted", old.getCompound("PlayerPersisted").copy());
        }
    }
}
