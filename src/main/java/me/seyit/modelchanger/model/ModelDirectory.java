package me.seyit.modelchanger.model;

import me.seyit.modelchanger.ModelChanger;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

public final class ModelDirectory {
    private static final Path PATH = FabricLoader.getInstance().getGameDir().resolve("ModelChanger");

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
}
