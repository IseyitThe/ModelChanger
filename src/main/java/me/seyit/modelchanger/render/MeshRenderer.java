package me.seyit.modelchanger.render;

import me.seyit.modelchanger.model.AnimationContext;
import me.seyit.modelchanger.model.ExternalModel;
import me.seyit.modelchanger.model.Material;
import me.seyit.modelchanger.model.MeshPart;
import me.seyit.modelchanger.model.ModelPose;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class MeshRenderer {
    public void render(ExternalModel model, MatrixStack matrices, OrderedRenderCommandQueue queue, int light, AnimationContext animationContext) {
        ModelPose pose = model.pose(animationContext);
        for (MeshPart part : model.parts()) {
            queue.submitCustom(matrices, RenderMaterialResolver.layer(part.material()), (entry, consumer) -> drawPart(entry, consumer, part, pose, light));
        }
    }

    public void renderImmediate(ExternalModel model, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, AnimationContext animationContext) {
        ModelPose pose = model.pose(animationContext);
        MatrixStack.Entry entry = matrices.peek();
        for (MeshPart part : model.parts()) {
            drawPart(entry, vertexConsumers.getBuffer(RenderMaterialResolver.layer(part.material())), part, pose, light);
        }
    }

    private void drawPart(MatrixStack.Entry entry, VertexConsumer consumer, MeshPart part, ModelPose pose, int light) {
        Material material = part.material();
        float[] positions = part.positions();
        float[] normals = part.normals();
        float[] uvs = part.uvs();
        Matrix4f transform = transform(part, pose);
        Vector3f position = new Vector3f();
        Vector3f normal = new Vector3f();
        Vector3f skinnedPosition = new Vector3f();
        Vector3f skinnedNormal = new Vector3f();
        Vector3f tempPosition = new Vector3f();
        Vector3f tempNormal = new Vector3f();

        for (int vertex = 0; vertex < part.vertexCount(); vertex++) {
            int positionOffset = vertex * 3;
            int uvOffset = vertex * 2;
            position.set(positions[positionOffset], positions[positionOffset + 1], positions[positionOffset + 2]);
            normal.set(normals[positionOffset], normals[positionOffset + 1], normals[positionOffset + 2]);

            if (part.skinned() && part.skinIndex() < pose.skinMatrices().length) {
                skinVertex(part, pose.skinMatrices()[part.skinIndex()], vertex, position, normal, skinnedPosition, skinnedNormal, tempPosition, tempNormal);
                position.set(skinnedPosition);
                normal.set(skinnedNormal);
            } else {
                position.mulPosition(transform);
                normal.mulDirection(transform);
            }

            normalize(normal);
            consumer.vertex(entry, position.x, position.y, position.z)
                .color(material.color())
                .texture(uvs[uvOffset], uvs[uvOffset + 1])
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(light)
                .normal(entry, normal.x, normal.y, normal.z);
        }
    }

    private Matrix4f transform(MeshPart part, ModelPose pose) {
        if (part.nodeIndex() >= 0 && part.nodeIndex() < pose.nodeMatrices().length) {
            return pose.nodeMatrices()[part.nodeIndex()];
        }
        return part.transform();
    }

    private void skinVertex(MeshPart part, Matrix4f[] skinMatrices, int vertex, Vector3f position, Vector3f normal, Vector3f skinnedPosition, Vector3f skinnedNormal, Vector3f tempPosition, Vector3f tempNormal) {
        skinnedPosition.zero();
        skinnedNormal.zero();
        int influenceOffset = vertex * 4;

        for (int i = 0; i < 4; i++) {
            float weight = part.weights()[influenceOffset + i];
            int joint = part.joints()[influenceOffset + i];
            if (weight <= 0.0F || joint < 0 || joint >= skinMatrices.length) {
                continue;
            }

            tempPosition.set(position).mulPosition(skinMatrices[joint]).mul(weight);
            tempNormal.set(normal).mulDirection(skinMatrices[joint]).mul(weight);
            skinnedPosition.add(tempPosition);
            skinnedNormal.add(tempNormal);
        }
    }

    private void normalize(Vector3f normal) {
        if (normal.lengthSquared() <= 1.0E-8F) {
            normal.set(0.0F, 1.0F, 0.0F);
        } else {
            normal.normalize();
        }
    }
}
