package server.samurai.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import server.samurai.client.FocusPose;

@Mixin(PlayerRenderer.class)
public abstract class FocusRendererMixin {
    @WrapMethod(method = {
            "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            "m_7392_(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"
    }, remap = false)
    private void samurai$focusRender(AbstractClientPlayer player, float yaw, float partial, PoseStack pose,
                                     MultiBufferSource buffers, int light, Operation<Void> original) {
        var renderer = (PlayerRenderer) (Object) this;
        FocusPose.render(player, renderer.getModel(), partial, () -> original.call(player, yaw, partial, pose, buffers, light));
    }
}
