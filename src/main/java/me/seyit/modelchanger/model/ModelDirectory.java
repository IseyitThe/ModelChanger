package me.seyit.modelchanger.model;

import me.seyit.modelchanger.ModelChanger;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

public final class ModelDirectory {
    private static final Path PATH = FabricLoader.getInstance().getGameDir().resolve("ModelChanger");
    private static final String BUNDLED_MODELS_PATH = "assets/modelchanger/default_models";

    private ModelDirectory() {
    }

    public static Path path() {
        ensure();
        return PATH;
    }

    public static void ensure() {
        try {
            Files.createDirectories(PATH);
        } catch (IOException exception) {
            ModelChanger.LOGGER.error("Failed to create ModelChanger model directory", exception);
        }
    }

    public static void installBundledModels() {
        ensure();
        Optional<Path> bundledModels = FabricLoader.getInstance()
                .getModContainer(ModelChanger.MOD_ID)
                .flatMap(ModelDirectory::bundledModelsPath);
        if (bundledModels.isEmpty() || !Files.isDirectory(bundledModels.get())) {
            return;
        }

        try (Stream<Path> stream = Files.walk(bundledModels.get(), 1)) {
            stream
                    .filter(Files::isRegularFile)
                    .filter(path -> isModelFile(path.getFileName().toString()))
                    .forEach(ModelDirectory::copyBundledModel);
        } catch (IOException exception) {
            ModelChanger.LOGGER.error("Failed to copy bundled ModelChanger models", exception);
        }
    }

    public static List<String> listModels() {
        ensure();
        try (Stream<Path> stream = Files.list(PATH)) {
            return stream
                    .filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(ModelDirectory::isModelFile)
                    .sorted(Comparator.naturalOrder())
                    .toList();
        } catch (IOException exception) {
            ModelChanger.LOGGER.error("Failed to list ModelChanger model directory", exception);
            return List.of();
        }
    }

    public static Path resolve(String fileName) {
        Path root = path().toAbsolutePath().normalize();
        Path resolved = root.resolve(fileName == null ? "" : fileName).normalize();
        if (!resolved.startsWith(root)) {
            return root;
        }
        return resolved;
    }

    public static boolean exists(String fileName) {
        return isModelFile(fileName) && Files.isRegularFile(resolve(fileName));
    }

    private static boolean isModelFile(String fileName) {
        return fileName != null && fileName.toLowerCase(Locale.ROOT).endsWith(".glb");
    }

    private static Optional<Path> bundledModelsPath(ModContainer container) {
        return container.findPath(BUNDLED_MODELS_PATH);
    }

    private static void copyBundledModel(Path source) {
        Path target = resolve(source.getFileName().toString());
        if (Files.exists(target)) {
            return;
        }

        try {
            Files.copy(source, target);
            ModelChanger.LOGGER.info("Installed bundled ModelChanger model: {}", target.getFileName());
        } catch (IOException exception) {
            ModelChanger.LOGGER.error("Failed to install bundled ModelChanger model: {}", source.getFileName(), exception);
        }
    }
}