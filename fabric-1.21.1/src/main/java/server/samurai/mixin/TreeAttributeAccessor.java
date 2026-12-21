package server.samurai.mixin;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.Accessor;
@Pseudo
@Mixin(targets="net.puffish.skillsmod.reward.builtin.AttributeReward",remap=false)
public interface TreeAttributeAccessor {
 @Accessor("attribute") Holder<Attribute> samurai$attribute();
 @Accessor("value") float samurai$value();
 @Accessor("operation") AttributeModifier.Operation samurai$operation();
}
