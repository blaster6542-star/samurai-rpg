package server.samurai.mixin;

import java.util.List;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.spell_engine.client.casting.ClientCastController;
import net.spell_engine.internals.casting.SpellCast;
import server.samurai.client.SamuraiAimPreview;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=ClientCastController.class,remap=false)
public abstract class SamuraiTargetPreviewMixin {
 @Shadow @Final private LocalPlayer player;
 @Shadow private SpellCast.Process predictedProcess;
 @Unique private SpellCast.Process samurai$process;
 @Unique private long samurai$tick=Long.MIN_VALUE;
 @Unique private Vec3 samurai$eye,samurai$look;
 @Unique private List<Entity> samurai$targets=List.of();
 @Inject(method="currentTargets",at=@At("HEAD"),cancellable=true)
 private void samurai$preview(CallbackInfoReturnable<List<Entity>> ci){
  if(!SamuraiAimPreview.owns(predictedProcess)){samurai$process=null;samurai$targets=List.of();return;}
  long now=player.level().getGameTime();Vec3 eye=player.getEyePosition(),look=player.getLookAngle();
  if(samurai$process!=predictedProcess||samurai$tick!=now||!eye.equals(samurai$eye)||!look.equals(samurai$look)){
   samurai$process=predictedProcess;samurai$tick=now;samurai$eye=eye;samurai$look=look;samurai$targets=SamuraiAimPreview.targets(player,predictedProcess);
  }
  ci.setReturnValue(samurai$targets);
 }
}
