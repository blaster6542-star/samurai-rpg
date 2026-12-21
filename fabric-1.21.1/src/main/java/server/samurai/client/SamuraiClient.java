package server.samurai.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.Vec3;
import net.rpg_foundation.armor_api.client.ArmorRenderers;
import net.rpg_foundation.armor_api.client.GeoArmorRenderer;
import server.samurai.*;

public final class SamuraiClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        for (String tier : SamuraiArmor.TIERS) {
            var renderer = GeoArmorRenderer.of(Samurai.id("geo/" + tier + ".geo.json"),
                    Samurai.id("textures/armor/" + tier + ".png"));
            if (tier.equals("crimson_moon")) renderer.glow();
            ArmorRenderers.register(renderer, SamuraiArmor.SETS.get(tier).toArray(ItemLike[]::new));
        }

        ParryClient.setup();
        SkillClient.setup();
        BushidoVisuals.setup();
        CombatTooltips.setup();
        WeaponTooltips.setup();
        AnimationCompatibility.setup();

        ClientPlayNetworking.registerGlobalReceiver(ArmorData.Sync.TYPE, (payload, context) -> ArmorData.receive(payload));
        ClientPlayNetworking.registerGlobalReceiver(WeaponData.Sync.TYPE, (payload, context) -> WeaponData.receive(payload));
        ClientPlayNetworking.registerGlobalReceiver(CombatData.Sync.TYPE, (payload, context) -> CombatData.receive(payload));
        ClientPlayNetworking.registerGlobalReceiver(TreeData.Sync.TYPE, (payload, context) -> TreeData.receive(payload));
        ClientPlayNetworking.registerGlobalReceiver(ParryPresentation.Motion.TYPE, (payload, context) -> ParryPresentation.receiver.accept(payload));
        ClientPlayNetworking.registerGlobalReceiver(ParryEffects.Cue.TYPE, (payload, context) -> ParryEffects.receiver.accept(payload));
        ClientPlayNetworking.registerGlobalReceiver(SkillPresentation.Cue.TYPE, (payload, context) -> SkillPresentation.receiver.accept(payload));
        ClientPlayNetworking.registerGlobalReceiver(Visuals.Burst.TYPE, (payload, context) -> BladeVfx.accept(payload));
        ClientTickEvents.END_CLIENT_TICK.register(SkillFx::tick);
        ModelLoadingPlugin.register(context -> context.addModels(SkillClient.SAYA.id()));
        ParticleFactoryRegistry.getInstance().register(Samurai.SAKURA_PETAL,
                sprites -> (type, level, x, y, z, dx, dy, dz) -> new SakuraPetal(level, x, y, z, dx, dy, dz, sprites));
        ParticleFactoryRegistry.getInstance().register(Samurai.BLADE, sprites -> {
            BladeVfx.sprites = sprites;
            return (type, level, x, y, z, dx, dy, dz) ->
                    new BladeVfx.Ribbon(level, 5, new Vec3(x, y, z), new Vec3(0, 0, 1), 1, 360);
        });
    }
}
