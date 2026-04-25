package me.seyit.modelchanger.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import me.seyit.modelchanger.ModelChanger;
import me.seyit.modelchanger.model.Material;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderPhase;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.util.Identifier;
import net.minecraft.util.TriState;

import java.util.HashMap;
import java.util.Map;

public final class RenderMaterialResolver {
    private static final RenderPipeline OPAQUE_TRIANGLES = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
        .withLocation(ModelChanger.id("pipeline/model_triangles"))
        .withCull(false)
        .withVertexFormat(VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL, VertexFormat.DrawMode.TRIANGLES)
        .build());
    private static final RenderPipeline TRANSLUCENT_TRIANGLES = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
        .withLocation(ModelChanger.id("pipeline/model_triangles_translucent"))
        .withCull(false)
        .withBlend(BlendFunction.TRANSLUCENT)
        .withDepthWrite(false)
        .withVertexFormat(VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL, VertexFormat.DrawMode.TRIANGLES)
        .build());
    private static final Map<Key, RenderLayer> LAYERS = new HashMap<>();

    private RenderMaterialResolver() {
    }

    public static RenderLayer layer(Material material) {
        boolean translucent = material.alphaMode() == Material.AlphaMode.BLEND;
        return LAYERS.computeIfAbsent(new Key(material.texture(), translucent), RenderMaterialResolver::createLayer);
    }

    private static RenderLayer createLayer(Key key) {
        RenderPipeline pipeline = key.translucent ? TRANSLUCENT_TRIANGLES : OPAQUE_TRIANGLES;
        RenderLayer.MultiPhaseParameters phases = RenderLayer.MultiPhaseParameters.builder()
            .texture(new RenderPhase.Texture(key.texture, TriState.FALSE, false))
            .lightmap(new RenderPhase.Lightmap(true))
            .overlay(new RenderPhase.Overlay(true))
            .build(false);

        return new RenderLayer.MultiPhase(
            key.translucent ? "modelchanger_triangles_translucent" : "modelchanger_triangles",
            786432,
            false,
            key.translucent,
            pipeline,
            phases
        );
    }

    private record Key(Identifier texture, boolean translucent) {
    }
}
