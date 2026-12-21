package server.samurai;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.spell_engine.api.spell.Spell;
import net.spell_engine.api.spell.registry.SpellRegistry;
import net.spell_engine.internals.SpellParameters;
import net.spell_engine.internals.casting.SpellCaster;
import net.spell_engine.internals.cost.SpellCooldownManager;
import server.samurai.mixin.SpellCooldownAccessor;

public final class Bloom {
    private static final float REFUND_FRACTION = 0.20f;
    private static final Set<String> RELIC_NAMESPACES = Set.of("relics_rpgs", "more_relics");

    private Bloom() {}

    public static void refundCooldowns(ServerPlayer player) {
        WeaponPassives.updateCooldown(player);
        var manager = ((SpellCaster.Player) player).getCooldownManager();
        var access = (SpellCooldownAccessor) manager;
        var registry = SpellRegistry.from(player.level());
        var timers = access.samurai$getEntries();
        Set<ResourceLocation> relicGroups = timers.keySet().stream().anyMatch(id -> id.getNamespace().equals("group"))
            ? relicCooldownGroups(registry) : Set.of();
        var entries = timers.entrySet().iterator();
        int now = access.samurai$getTick();
        boolean changed = false;
        while (entries.hasNext()) {
            var entry = entries.next();
            var id = entry.getKey();
            var timer = entry.getValue();
            int remaining = timer.endTick() - now;
            if (remaining <= 0 || relicGroups.contains(id)) {
                continue;
            }

            var spell = registry.getHolder(ResourceKey.create(SpellRegistry.KEY, id));
            if (spell.isPresent() && isRelicActive(id, spell.get().value())) {
                continue;
            }
            int fullTicks;
            if (spell.isPresent() && spell.get().value().cost != null && spell.get().value().cost.cooldown != null) {
                fullTicks = Math.round(20 * SpellParameters.getCooldownDuration(player, spell.get()));
            } else if (id.getNamespace().equals("group")) {
                // Spell Engine stores shared cooldowns under their own key.
                fullTicks = timer.endTick() - timer.startTick();
            } else {
                continue;
            }
            int refund = Math.round(fullTicks * REFUND_FRACTION);
            if (id.equals(WeaponPassives.BERSERK_SPELL)) {
                refund = WeaponPassives.retainBloomRefund(player, Math.min(refund, remaining));
            }
            if (refund <= 0) {
                continue;
            }
            if (refund >= remaining) {
                entries.remove();
            } else {
                // Preserve the full interval for HUD progress and future shared refunds.
                entry.setValue(new SpellCooldownManager.Entry(timer.startTick() - refund, timer.endTick() - refund));
            }
            changed = true;
        }
        if (changed) {
            manager.pushSync();
        }
    }

    private static boolean isRelicActive(ResourceLocation id, Spell spell) {
        return RELIC_NAMESPACES.contains(id.getNamespace()) && spell.type == Spell.Type.ACTIVE;
    }

    private static Set<ResourceLocation> relicCooldownGroups(Registry<Spell> registry) {
        Set<ResourceLocation> groups = new HashSet<>();
        registry.holders().filter(holder -> isRelicActive(holder.key().location(), holder.value())).forEach(holder -> {
            var cost = holder.value().cost;
            if (cost != null && cost.cooldown != null && cost.cooldown.group != null) {
                var id = ResourceLocation.tryParse("group:" + cost.cooldown.group);
                if (id != null) {
                    groups.add(id);
                }
            }
        });
        return groups;
    }
}
