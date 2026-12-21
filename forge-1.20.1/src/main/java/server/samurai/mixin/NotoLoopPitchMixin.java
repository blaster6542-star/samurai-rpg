package server.samurai.mixin;

import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.modifier.AdjustmentModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import server.samurai.Samurai;

/** A loop boundary is not the end of Noto. Keep pitch adjustment until a real exit. */
@Mixin(value = AdjustmentModifier.class, remap = false)
public abstract class NotoLoopPitchMixin {
    @Unique private static final ResourceLocation SAMURAI_NOTO = Samurai.id("noto_release");
    @Shadow private int remainingFadeout;

    @Inject(method = "getFadeOut", at = @At("HEAD"), cancellable = true)
    private void samurai$keepLoopPitch(float delta, CallbackInfoReturnable<Float> cir) {
        // Explicit interruption still owns its native fade-out timing.
        if (remainingFadeout > 0) return;
        var animation = ((AdjustmentModifier) (Object) this).getAnim();
        if (!(animation instanceof KeyframeAnimationPlayer player) || !player.isInfinite()) return;
        // Spell Engine clones the registered data while preserving its UUID. Resolve after reloads.
        var registered = net.spell_engine.client.animation.AnimationRegistry.get(SAMURAI_NOTO.toString());
        if (registered != null && registered.get().equals(player.getData().get())) {
            cir.setReturnValue(1.0f);
        }
    }
}
