package server.samurai;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;

abstract class SamuraiDataReloadListener extends SimpleJsonResourceReloadListener
        implements IdentifiableResourceReloadListener {
    private final ResourceLocation id;

    SamuraiDataReloadListener(Gson gson, String directory) {
        super(gson, directory);
        this.id = Samurai.id(directory);
    }

    @Override
    public ResourceLocation getFabricId() {
        return id;
    }
}
