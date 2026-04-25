package me.seyit.modelchanger.render;

import me.seyit.modelchanger.model.ExternalModel;
import me.seyit.modelchanger.model.Material;
import me.seyit.modelchanger.model.MeshPart;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;

public final class MeshRenderer {
    public void render(ExternalModel model, MatrixStack matrices, OrderedRenderCommandQueue queue, int light) {
        for (MeshPart part : model.parts()) {
            queue.submitCustom(matrices, RenderMaterialResolver.layer(part.material()), (entry, consumer) -> drawPart(entry, consumer, part, light));
        }
    }

    private void drawPart(MatrixStack.Entry entry, VertexConsumer consumer, MeshPart part, int light) {
        Material material = part.material();
        float[] positions = part.positions();
        float[] normals = part.normals();
        float[] uvs = part.uvs();

        for (int vertex = 0; vertex < part.vertexCount(); vertex++) {
            int positionOffset = vertex * 3;
            int uvOffset = vertex * 2;
            consumer.vertex(entry, positions[positionOffset], positions[positionOffset + 1], positions[positionOffset + 2])
                .color(material.color())
                .texture(uvs[uvOffset], uvs[uvOffset + 1])
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(light)
                .normal(entry, normals[positionOffset], normals[positionOffset + 1], normals[positionOffset + 2]);
        }
    }
}
