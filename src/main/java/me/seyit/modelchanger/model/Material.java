package me.seyit.modelchanger.model;

import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.resources.Identifier;

public record Material(Identifier texture, int color, AlphaMode alphaMode, boolean doubleSided) {
    public static final Material DEFAULT = new Material(MissingTextureAtlasSprite.getLocation(), -1, AlphaMode.OPAQUE, true);

    public enum AlphaMode {
        OPAQUE,
        MASK,
        BLEND
    }
}
