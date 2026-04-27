package me.seyit.modelchanger.resource;

import me.seyit.modelchanger.ModelChanger;
import me.seyit.modelchanger.ModelChangerClient;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

public final class ModelReloadListener implements SimpleSynchronousResourceReloadListener {
    @Override
    public Identifier getFabricId() {
        return ModelChanger.id("model_reload");
    }

    @Override
    public void onResourceManagerReload(ResourceManager manager) {
        ModelChangerClient.reload();
    }
}
