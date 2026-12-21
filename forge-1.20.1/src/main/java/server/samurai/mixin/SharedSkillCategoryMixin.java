package server.samurai.mixin;

import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.puffish.skillsmod.api.config.ConfigContext;
import net.puffish.skillsmod.api.json.JsonElement;
import net.puffish.skillsmod.api.util.Problem;
import net.puffish.skillsmod.api.util.Result;
import net.puffish.skillsmod.config.CategoryConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import server.samurai.SharedSkillTree;

@Pseudo
@Mixin(targets = "net.puffish.skillsmod.config.CategoryConfig", remap = false)
public abstract class SharedSkillCategoryMixin {
    @Inject(method = "parse(Lnet/minecraft/resources/ResourceLocation;ILnet/puffish/skillsmod/api/json/JsonElement;"
        + "Lnet/puffish/skillsmod/api/json/JsonElement;Lnet/puffish/skillsmod/api/json/JsonElement;"
        + "Lnet/puffish/skillsmod/api/json/JsonElement;Ljava/util/Optional;Ljava/util/Optional;"
        + "Lnet/puffish/skillsmod/api/config/ConfigContext;)Lnet/puffish/skillsmod/api/util/Result;",
        at = @At("RETURN"), cancellable = true, require = 0)
    private static void samurai$extend(ResourceLocation id, int position, JsonElement general, JsonElement definitions,
            JsonElement skills, JsonElement connections, Optional<JsonElement> experience, Optional<JsonElement> exchange,
            ConfigContext context, CallbackInfoReturnable<Result<CategoryConfig, Problem>> callback) {
        var original = callback.getReturnValue();
        var extended = SharedSkillTree.extend(id, position, general, definitions, skills, connections, experience, exchange,
            context, original);
        if (extended != original) callback.setReturnValue(extended);
    }
}
