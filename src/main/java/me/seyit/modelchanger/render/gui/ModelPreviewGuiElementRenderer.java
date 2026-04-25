package me.seyit.modelchanger.render.gui;

import me.seyit.modelchanger.model.AnimationContext;
import me.seyit.modelchanger.model.ExternalModel;
import me.seyit.modelchanger.model.ModelBounds;
import me.seyit.modelchanger.render.MeshRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

public final class ModelPreviewGuiElementRenderer {
    private static final int FULL_BRIGHT = 15728880;
    private static final MeshRenderer MESH_RENDERER = new MeshRenderer();

    private ModelPreviewGuiElementRenderer() {
    }

    public static void render(DrawContext context, ExternalModel model, AnimationContext animationContext, float rotationDegrees, int x, int y, int size, float scale) {
        context.enableScissor(x, y, x + size, y + size);
        MatrixStack matrices = context.getMatrices();
        matrices.push();
        try {
            ModelBounds bounds = model.bounds();
            matrices.translate(x + size / 2.0F, y + size / 2.0F, 50.0F);
            matrices.scale(scale, -scale, scale);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(12.0F));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(rotationDegrees));
            matrices.translate(-bounds.centerX(), -((bounds.minY() + bounds.maxY()) * 0.5F), -bounds.centerZ());

            context.draw();
            DiffuseLighting.enableGuiShaderLighting();
            context.draw(vertexConsumers -> MESH_RENDERER.render(model, matrices, vertexConsumers, FULL_BRIGHT, animationContext));
            context.draw();
            DiffuseLighting.enableGuiDepthLighting();
        } finally {
            matrices.pop();
            context.disableScissor();
        }
    }
}
