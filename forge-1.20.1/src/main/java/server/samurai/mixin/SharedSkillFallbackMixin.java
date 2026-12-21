package server.samurai.mixin;

import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.puffish.skillsmod.config.CategoryConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import server.samurai.SharedSkillTree;

@Pseudo
@Mixin(targets = "net.puffish.skillsmod.SkillsMod", remap = false)
public abstract class SharedSkillFallbackMixin {
    @Inject(method = "loadPackConfig(Lnet/minecraft/server/MinecraftServer;Ljava/util/Map;Z)Z",
        at = @At("RETURN"), require = 0)
    private void samurai$hideFallbacks(MinecraftServer server, Map<ResourceLocation, CategoryConfig> categories,
            boolean warnings, CallbackInfoReturnable<Boolean> callback) {
        if (callback.getReturnValueZ()) SharedSkillTree.hideMergedFallbacks(categories);
    }
}
