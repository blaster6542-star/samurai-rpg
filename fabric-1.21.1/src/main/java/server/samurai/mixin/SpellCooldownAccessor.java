package server.samurai.mixin;

import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.spell_engine.internals.cost.SpellCooldownManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = SpellCooldownManager.class, remap = false)
public interface SpellCooldownAccessor {
    @Accessor("entries")
    Map<ResourceLocation, SpellCooldownManager.Entry> samurai$getEntries();

    @Accessor("tick")
    int samurai$getTick();
}
