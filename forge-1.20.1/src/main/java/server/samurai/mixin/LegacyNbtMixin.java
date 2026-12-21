package server.samurai.mixin;

import java.io.DataInput;
import net.minecraft.nbt.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import server.samurai.LegacyIds;

/** Chunk/entity storage can skip DataFixTypes for current-version saves. */
@Mixin(NbtIo.class)
public abstract class LegacyNbtMixin {
 @Inject(method="read(Ljava/io/DataInput;Lnet/minecraft/nbt/NbtAccounter;)Lnet/minecraft/nbt/CompoundTag;",at=@At("RETURN"),cancellable=true)
 private static void samurai$upgradeStoredIds(DataInput input,NbtAccounter accounter,CallbackInfoReturnable<CompoundTag> result) {
  if(result.getReturnValue()!=null)result.setReturnValue((CompoundTag)LegacyIds.migrate(result.getReturnValue()));
 }
}
