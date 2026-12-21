package server.samurai;

import net.neoforged.fml.loading.LoadingModList;

/** Used by mixin selection before any optional integration classes are loaded. */
public final class OptionalModVersions {
    private OptionalModVersions() {}

    private static String release(String modId) {
        var file = LoadingModList.get().getModFileById(modId);
        if (file == null) return "";
        return file.getMods().stream().filter(mod -> mod.getModId().equals(modId))
                .findFirst().map(mod -> mod.getVersion().toString())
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
