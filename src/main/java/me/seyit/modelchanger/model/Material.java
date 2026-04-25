package me.seyit.modelchanger.model;

import net.minecraft.client.texture.TextureManager;
import net.minecraft.util.Identifier;

public record Material(Identifier texture, int color, AlphaMode alphaMode, boolean doubleSided) {
    public static final Material DEFAULT = new Material(TextureManager.MISSING_IDENTIFIER, -1, AlphaMode.OPAQUE, true);

    public enum AlphaMode {
        OPAQUE,
        MASK,
        BLEND
    }
}
