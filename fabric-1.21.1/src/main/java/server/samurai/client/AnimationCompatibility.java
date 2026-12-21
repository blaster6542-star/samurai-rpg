package server.samurai.client;

import com.mojang.logging.LogUtils;


import server.samurai.Samurai;

/** Keeps the optional EMF API out of client initialization when EMF is absent. */
public final class AnimationCompatibility {
    public static void setup() {
        
            if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("entity_model_features")) return;
            try {
                EmfSkillCompatibility.register();
            } catch (Exception | LinkageError error) {
                LogUtils.getLogger().warn("Samurai could not register optional EMF animation compatibility", error);
            }
    }
}
