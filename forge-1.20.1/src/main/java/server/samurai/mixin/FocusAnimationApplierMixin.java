package server.samurai.mixin;

import dev.kosmx.playerAnim.impl.animation.AnimationApplier;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import server.samurai.client.FocusPose;

@Mixin(value = AnimationApplier.class, remap = false)
public abstract class FocusAnimationApplierMixin {
    @Inject(method = "updatePart", at = @At("HEAD"))
    private void samurai$beforeFocusPart(String bone, ModelPart part, CallbackInfo callback) {
        FocusPose.beforePart((AnimationApplier) (Object) this, bone, part);
    }

    @Inject(method = "updatePart", at = @At("RETURN"))
    private void samurai$afterFocusPart(String bone, ModelPart part, CallbackInfo callback) {
        FocusPose.afterPart((AnimationApplier) (Object) this, bone, part);
    }
}
