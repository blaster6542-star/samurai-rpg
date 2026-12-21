package server.samurai;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.puffish.skillsmod.api.config.ConfigContext;
import net.puffish.skillsmod.api.json.JsonElement;
import net.puffish.skillsmod.api.util.Problem;
import net.puffish.skillsmod.api.util.Result;
import net.puffish.skillsmod.config.CategoryConfig;
import net.puffish.skillsmod.impl.json.JsonElementImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Combines our own tree resources with the category Pufferfish actually parsed. */
public final class SharedSkillTree {
    private static final Logger LOG = LoggerFactory.getLogger("SamuraiSkillTree");
    private static final ThreadLocal<Boolean> PARSING_MERGE = new ThreadLocal<>();

    private SharedSkillTree() {}

    public static Result<CategoryConfig, Problem> extend(ResourceLocation id, int position, JsonElement general,
            JsonElement definitions, JsonElement skills, JsonElement connections, Optional<JsonElement> experience,
            Optional<JsonElement> exchange, ConfigContext context, Result<CategoryConfig, Problem> original) {
        if (!id.getNamespace().equals("skill_tree_rpgs") || Boolean.TRUE.equals(PARSING_MERGE.get())
                || original.getSuccess().isEmpty() || context.getServer() == null) return original;
        boolean classTab = id.getPath().equals("class_skills");
        if (!classTab && !id.getPath().equals("weapon_skills")) return original;

        try {
            var resources = context.getServer().getResourceManager();
            String directory = "puffish_skills/categories/" + (classTab ? "samurai_class" : "samurai_weapon") + "/";
            var branch = read(resources, directory + "skills.json");
            if (original.getSuccess().orElseThrow().skills().getMap().keySet().containsAll(branch.keySet())) return original;

            var mergedDefinitions = definitions.getJson().getAsJsonObject().deepCopy();
            var mergedSkills = skills.getJson().getAsJsonObject().deepCopy();
            var mergedConnections = connections.getJson().getAsJsonObject().deepCopy();
            checkNewIds(mergedSkills, branch);
            addEntries(mergedDefinitions, read(resources, directory + "definitions.json"));
            var layout = read(resources, "samurai_tree/shared_layout.json");
            if (classTab) SkillBranchLayout.addClassBranch(mergedSkills, mergedConnections, branch, layout);
            else SkillBranchLayout.addWeaponBranch(mergedSkills, branch, layout);
            addEntries(mergedSkills, branch);
            addConnections(mergedConnections, read(resources, directory + "connections.json"));

            PARSING_MERGE.set(true);
            var merged = CategoryConfig.parse(id, position, general, new JsonElementImpl(mergedDefinitions, definitions.getPath()),
                new JsonElementImpl(mergedSkills, skills.getPath()), new JsonElementImpl(mergedConnections, connections.getPath()),
                experience, exchange, context);
            if (merged.getSuccess().filter(config -> config.skills().getMap().keySet().containsAll(branch.keySet())).isPresent()) {
                return merged;
            }
            LOG.warn("Could not add Samurai to {}. Keeping the loaded category: {}", id,
                merged.getFailure().map(Object::toString).orElse("Samurai skills were filtered out"));
        } catch (IOException | RuntimeException e) {
            LOG.warn("Could not add Samurai to {}. Keeping the loaded category: {}", id, e.toString());
        } finally {
            PARSING_MERGE.remove();
        }
        return original;
    }

    public static void hideMergedFallbacks(Map<ResourceLocation, CategoryConfig> categories) {
        hideFallback(categories, "class_skills", "samurai_class");
        hideFallback(categories, "weapon_skills", "samurai_weapon");
    }

    private static void hideFallback(Map<ResourceLocation, CategoryConfig> categories, String tab, String fallback) {
        var fallbackId = Samurai.id(fallback);
        var local = categories.get(fallbackId);
        var shared = categories.get(new ResourceLocation("skill_tree_rpgs", tab));
        if (local != null && shared != null && !local.skills().getMap().isEmpty()
                && shared.skills().getMap().keySet().containsAll(local.skills().getMap().keySet())) {
            categories.remove(fallbackId);
        }
    }

    private static JsonObject read(ResourceManager manager, String path) throws IOException {
        try (var reader = manager.openAsReader(Samurai.id(path))) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static void checkNewIds(JsonObject destination, JsonObject additions) {
        if (additions.size() == 0) throw new IllegalArgumentException("empty Samurai branch file");
        for (var id : additions.keySet()) {
            if (destination.has(id)) throw new IllegalArgumentException("duplicate skill or definition: " + id);
        }
    }

    private static void addEntries(JsonObject destination, JsonObject additions) {
        checkNewIds(destination, additions);
        for (var entry : additions.entrySet()) destination.add(entry.getKey(), entry.getValue());
    }

    private static void addConnections(JsonObject destination, JsonObject additions) {
        for (var kind : additions.entrySet()) {
            if (!destination.has(kind.getKey())) destination.add(kind.getKey(), new JsonObject());
            var types = destination.getAsJsonObject(kind.getKey());
            for (var part : kind.getValue().getAsJsonObject().entrySet()) {
                if (!types.has(part.getKey())) types.add(part.getKey(), new JsonArray());
                types.getAsJsonArray(part.getKey()).addAll(part.getValue().getAsJsonArray());
            }
        }
    }
}
