package me.seyit.modelchanger.model;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;

import java.util.List;

public final class ExternalModel implements AutoCloseable {
    private final List<MeshPart> parts;
    private final List<Identifier> dynamicTextures;

    public ExternalModel(List<MeshPart> parts, List<Identifier> dynamicTextures) {
        this.parts = List.copyOf(parts);
        this.dynamicTextures = List.copyOf(dynamicTextures);
    }

    public List<MeshPart> parts() {
        return parts;
    }

    public boolean isEmpty() {
        return parts.isEmpty();
    }

    @Override
    public void close() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) {
            return;
        }
        for (Identifier texture : dynamicTextures) {
            client.getTextureManager().destroyTexture(texture);
        }
    }
}
