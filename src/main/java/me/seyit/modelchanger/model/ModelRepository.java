package me.seyit.modelchanger.model;

import me.seyit.modelchanger.ModelChanger;
import me.seyit.modelchanger.config.ModelChangerConfig;
import me.seyit.modelchanger.model.loader.GltfModelLoader;
import net.minecraft.util.Identifier;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;

public final class ModelRepository {
    private ExternalModel model;
    private Exception lastError;

    public void reload(ModelChangerConfig config) {
        clear();
        lastError = null;

        if (!config.enabled) {
            return;
        }

        Optional<Path> selectedModelPath = config.selectedModelPath();
        if (selectedModelPath.isEmpty()) {
            ModelChanger.LOGGER.warn("No local GLB player model is selected");
            return;
        }

        Path path = selectedModelPath.get();
        Identifier modelId = Identifier.of(ModelChanger.MOD_ID, "local/" + sanitize(path.getFileName().toString()));
        try {
            model = new GltfModelLoader().load(modelId, Files.readAllBytes(path), path.getParent(), config.ignoreMaterialAlpha, config.forceDoubleSided);
            ModelChanger.LOGGER.info("Loaded local player model: {}", path);
        } catch (Exception exception) {
            lastError = exception;
            ModelChanger.LOGGER.error("Failed to load local player model: {}", path, exception);
        }
    }

    public ExternalModel model() {
        return model;
    }

    public boolean hasModel() {
        return model != null && !model.isEmpty();
    }

    public Exception lastError() {
        return lastError;
    }

    private void clear() {
        if (model != null) {
            model.close();
            model = null;
        }
    }

    private static String sanitize(String value) {
        return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_./-]", "_");
    }
}
