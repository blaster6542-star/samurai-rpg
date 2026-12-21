package server.samurai.mixin;
import net.skill_tree_rpgs.attributes.ConditionalAttributeModifier;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.Accessor;
@Pseudo
@Mixin(targets="net.skill_tree_rpgs.node.ConditionalAttributeReward",remap=false)
public interface TreeConditionalAccessor {
 @Accessor("conditionalModifier") ConditionalAttributeModifier samurai$modifier();
}
