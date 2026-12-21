package server.samurai.mixin;
import net.minecraft.world.damagesource.CombatRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(CombatRules.class)
public abstract class TreeArmorMixin {
 @ModifyVariable(method="getDamageAfterAbsorb",at=@At("HEAD"),argsOnly=true,ordinal=1)
 private static float samurai$armor(float armor){return server.samurai.TreeCombat.piercing()?(float)(armor*(1-server.samurai.TreeData.v("tenko_armor_ignore"))):armor;}
}
