package me.seyit.modelchanger;

import me.seyit.modelchanger.config.ModelChangerConfig;
import me.seyit.modelchanger.model.ModelDirectory;
import me.seyit.modelchanger.model.ModelRepository;
import me.seyit.modelchanger.render.LocalPlayerModelRenderer;
import me.seyit.modelchanger.resource.ModelReloadListener;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.resource.ResourceType;

public final class ModelChangerClient implements ClientModInitializer {
    private static ModelChangerConfig config;
    private static ModelRepository repository;
    private static LocalPlayerModelRenderer renderer;

    @Override
    public void onInitializeClient() {
        ModelDirectory.installBundledModels();
        config = ModelChangerConfig.load();
        repository = new ModelRepository();
        renderer = new LocalPlayerModelRenderer(repository, config);
        ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES).registerReloadListener(new ModelReloadListener());
    }

    public static void reload() {
        config.reload();
        repository.reload(config);
    }

    public static void reloadSelectedModel() {
        repository.reload(config);
    }

    public static LocalPlayerModelRenderer renderer() {
        return renderer;
    }

    public static ModelChangerConfig config() {
        return config;
    }

    public static ModelRepository repository() {
        return repository;
    }
}
