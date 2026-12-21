package server.samurai.mixin;

import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import server.samurai.AttributeRevision;

@Mixin(AttributeInstance.class)
public abstract class AttributeRevisionMixin implements AttributeRevision {
 @Unique private long samurai$revision;
 @Inject(method="setDirty",at=@At("HEAD"))
 private void samurai$changed(CallbackInfo ci){samurai$revision++;}
 public long samurai$revision(){return samurai$revision;}
}
