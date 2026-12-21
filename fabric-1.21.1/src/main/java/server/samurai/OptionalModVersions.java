package server.samurai;

import net.fabricmc.loader.api.FabricLoader;

/** Used by mixin selection before any optional integration classes are loaded. */
public final class OptionalModVersions {
    private OptionalModVersions() {}

    private static String release(String modId) {
        return FabricLoader.getInstance().getModContainer(modId)
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString())
                .orElse("").split("\\+", 2)[0];
    }

    public static boolean betterCombat() {
        return release("bettercombat").matches("2\\.[34]\\.\\d+");
    }

    public static boolean betterCombatModern() {
        return release("bettercombat").matches("2\\.4\\.\\d+");
    }

    public static boolean sharedSkillTree() {
        return release("puffish_skills").matches("0\\.19\\.\\d+");
    }
}
