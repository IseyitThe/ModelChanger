package me.seyit.modelchanger.resource;

import me.seyit.modelchanger.ModelChanger;
import me.seyit.modelchanger.ModelChangerClient;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;

public final class ModelReloadListener implements SimpleSynchronousResourceReloadListener {
    @Override
    public Identifier getFabricId() {
        return ModelChanger.id("model_reload");
    }

    @Override
    public void reload(ResourceManager manager) {
        ModelChangerClient.reload();
    }
}
