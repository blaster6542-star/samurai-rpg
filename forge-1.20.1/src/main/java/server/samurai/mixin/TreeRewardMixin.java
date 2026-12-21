package server.samurai.mixin;
import java.util.List;
import net.spell_engine.api.spell.container.SpellContainer;
import net.spell_engine.internals.container.SpellContainerSource;
import net.puffish.skillsmod.api.reward.RewardDisposeContext;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** The upstream reward's empty dispose leaves stale containers after /reload.
 * Remove only this Samurai reward's own container, retaining every other class source. */
@Pseudo
@Mixin(targets="net.skill_tree_rpgs.node.SpellContainerReward",remap=false)
public abstract class TreeRewardMixin {
 @Shadow @Final private String rawId;
 @Shadow private List<SpellContainer> containers;
 @Inject(method="dispose",at=@At("HEAD"))
 private void samurai$dispose(RewardDisposeContext context,CallbackInfo ci){
  if(containers.stream().noneMatch(c->c.spell_ids().stream().anyMatch(s->s.startsWith("samurai_rpg:tree_"))))return;
  for(var p:context.getServer().getPlayerList().getPlayers()){
   ((SpellContainerSource.Owner)p).serverSideSpellContainers().remove(rawId);SpellContainerSource.setDirtyServerSide(p);
  }
 }
}
