package me.seyit.modelchanger.render;

import me.seyit.modelchanger.model.Material;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

public final class RenderMaterialResolver {
    private static final Map<Key, RenderType> LAYERS = new HashMap<>();

    private RenderMaterialResolver() {
    }

    public static RenderType layer(Material material) {
        boolean translucent = material.alphaMode() == Material.AlphaMode.BLEND;
        return LAYERS.computeIfAbsent(new Key(material.texture(), translucent), RenderMaterialResolver::createLayer);
    }

    private static RenderType createLayer(Key key) {
        return key.translucent ? RenderTypes.entityTranslucent(key.texture) : RenderTypes.entityCutout(key.texture);
    }

    private record Key(Identifier texture, boolean translucent) {
    }
}
