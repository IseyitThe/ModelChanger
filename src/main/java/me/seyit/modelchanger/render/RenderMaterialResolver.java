package me.seyit.modelchanger.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import me.seyit.modelchanger.ModelChanger;
import me.seyit.modelchanger.model.Material;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.util.Identifier;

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
        RenderSetup.Builder setup = RenderSetup.builder(pipeline)
            .texture("Sampler0", key.texture)
            .useLightmap()
            .useOverlay()
            .expectedBufferSize(786432);

        if (key.translucent) {
            setup.translucent();
        }

        return RenderLayer.of(key.translucent ? "modelchanger_triangles_translucent" : "modelchanger_triangles", setup.build());
    }

    private record Key(Identifier texture, boolean translucent) {
    }
}
