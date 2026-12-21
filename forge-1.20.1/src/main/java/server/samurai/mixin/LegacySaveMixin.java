package server.samurai.mixin;

import com.mojang.datafixers.DataFixer;
import com.mojang.serialization.Dynamic;
import net.minecraft.util.datafix.DataFixTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import server.samurai.LegacyIds;

/** Minecraft calls this even when the save already has the current DataVersion. */
@Mixin(DataFixTypes.class)
public abstract class LegacySaveMixin {
 @Inject(method="update(Lcom/mojang/datafixers/DataFixer;Lcom/mojang/serialization/Dynamic;II)Lcom/mojang/serialization/Dynamic;",at=@At("RETURN"),cancellable=true)
 private <T> void samurai$upgradeIds(DataFixer fixer,Dynamic<T> data,int oldVersion,int newVersion,
                                    CallbackInfoReturnable<Dynamic<T>> result) {
  result.setReturnValue(LegacyIds.migrate(result.getReturnValue()));
 }
}
