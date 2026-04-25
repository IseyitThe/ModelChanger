package me.seyit.modelchanger.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.seyit.modelchanger.ModelChanger;
import me.seyit.modelchanger.model.ModelDirectory;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

public final class ModelChangerConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("modelchanger.json");

    public boolean enabled = true;
    public String selectedModel = "";
    public boolean ignoreMaterialAlpha = true;
    public boolean forceDoubleSided = true;
    public boolean autoScaleToPlayer = true;
    public boolean allowAnimations = true;
    public ModelTransformConfig transform = new ModelTransformConfig();

    public static ModelChangerConfig load() {
        ModelChangerConfig config = read();
        config.save();
        return config;
    }

    public void reload() {
        copyFrom(read());
        save();
    }

    public Optional<Path> selectedModelPath() {
        if (!ModelDirectory.exists(selectedModel)) {
            return Optional.empty();
        }
        return Optional.of(ModelDirectory.resolve(selectedModel));
    }

    public void save() {
        try {
            Files.createDirectories(PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(PATH)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException exception) {
            ModelChanger.LOGGER.error("Failed to save ModelChanger config", exception);
        }
    }

    private static ModelChangerConfig read() {
        if (!Files.exists(PATH)) {
            return new ModelChangerConfig();
        }

        try (Reader reader = Files.newBufferedReader(PATH)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            ModelChangerConfig config = GSON.fromJson(root, ModelChangerConfig.class);
            config = normalize(config == null ? new ModelChangerConfig() : config);
            if (!root.has("ignoreMaterialAlpha")) {
                config.ignoreMaterialAlpha = true;
            }
            if (!root.has("forceDoubleSided")) {
                config.forceDoubleSided = true;
            }
            if (!root.has("autoScaleToPlayer")) {
                config.autoScaleToPlayer = true;
            }
            if (!root.has("allowAnimations")) {
                config.allowAnimations = true;
            }
            return config;
        } catch (Exception exception) {
            ModelChanger.LOGGER.error("Failed to read ModelChanger config", exception);
            return new ModelChangerConfig();
        }
    }

    private static ModelChangerConfig normalize(ModelChangerConfig config) {
        if (config.selectedModel == null || !ModelDirectory.exists(config.selectedModel)) {
            config.selectedModel = "";
        }
        if (config.transform == null) {
            config.transform = new ModelTransformConfig();
        }
        return config;
    }

    private void copyFrom(ModelChangerConfig config) {
        enabled = config.enabled;
        selectedModel = config.selectedModel;
        ignoreMaterialAlpha = config.ignoreMaterialAlpha;
        forceDoubleSided = config.forceDoubleSided;
        autoScaleToPlayer = config.autoScaleToPlayer;
        allowAnimations = config.allowAnimations;
        transform = config.transform;
    }
}
