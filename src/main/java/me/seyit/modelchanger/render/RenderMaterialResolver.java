package me.seyit.modelchanger.render;

import com.mojang.blaze3d.systems.RenderSystem;
import me.seyit.modelchanger.model.Material;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderPhase;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.util.TriState;

import java.util.HashMap;
import java.util.Map;

public final class RenderMaterialResolver {
    private static final RenderPhase.ShaderProgram ENTITY_SOLID_PROGRAM = new RenderPhase.ShaderProgram(ShaderProgramKeys.RENDERTYPE_ENTITY_SOLID);
    private static final RenderPhase.ShaderProgram ENTITY_TRANSLUCENT_PROGRAM = new RenderPhase.ShaderProgram(ShaderProgramKeys.RENDERTYPE_ENTITY_TRANSLUCENT);
    private static final RenderPhase.Cull DISABLE_CULLING = new RenderPhase.Cull(false);
    private static final RenderPhase.Lightmap ENABLE_LIGHTMAP = new RenderPhase.Lightmap(true);
    private static final RenderPhase.Overlay ENABLE_OVERLAY = new RenderPhase.Overlay(true);
    private static final RenderPhase.WriteMaskState COLOR_MASK = new RenderPhase.WriteMaskState(true, false);
    private static final RenderPhase.Transparency TRANSLUCENT_TRANSPARENCY = new RenderPhase.Transparency(
        "translucent_transparency",
        () -> {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
        },
        RenderSystem::disableBlend
    );
    private static final Map<Key, RenderLayer> LAYERS = new HashMap<>();

    private RenderMaterialResolver() {
    }

    public static RenderLayer layer(Material material) {
        boolean translucent = material.alphaMode() == Material.AlphaMode.BLEND;
        return LAYERS.computeIfAbsent(new Key(material.texture(), translucent), RenderMaterialResolver::createLayer);
    }

    private static RenderLayer createLayer(Key key) {
        RenderLayer.MultiPhaseParameters.Builder builder = RenderLayer.MultiPhaseParameters.builder()
            .texture(new RenderPhase.Texture(key.texture, TriState.FALSE, false))
            .program(key.translucent ? ENTITY_TRANSLUCENT_PROGRAM : ENTITY_SOLID_PROGRAM)
            .cull(DISABLE_CULLING)
            .lightmap(ENABLE_LIGHTMAP)
            .overlay(ENABLE_OVERLAY);

        if (key.translucent) {
            builder.transparency(TRANSLUCENT_TRANSPARENCY)
                .writeMaskState(COLOR_MASK);
        }

        return new RenderLayer.MultiPhase(
            key.translucent ? "modelchanger_triangles_translucent" : "modelchanger_triangles",
            VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL,
            VertexFormat.DrawMode.TRIANGLES,
            786432,
            false,
            key.translucent,
            builder.build(false)
        );
    }

    private record Key(Identifier texture, boolean translucent) {
    }
}
