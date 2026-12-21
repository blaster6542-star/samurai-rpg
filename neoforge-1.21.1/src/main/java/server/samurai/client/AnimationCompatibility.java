package server.samurai.client;

import com.mojang.logging.LogUtils;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import server.samurai.Samurai;

/** Keeps the optional EMF API out of client initialization when EMF is absent. */
@EventBusSubscriber(modid = Samurai.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AnimationCompatibility {
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            if (!ModList.get().isLoaded("entity_model_features")) return;
            try {
                EmfSkillCompatibility.register();
            } catch (Exception | LinkageError error) {
                LogUtils.getLogger().warn("Samurai could not register optional EMF animation compatibility", error);
            }
        });
    }
}
