package me.seyit.modelchanger.render.gui;

import me.seyit.modelchanger.model.ModelBounds;
import me.seyit.modelchanger.render.MeshRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.render.SpecialGuiElementRenderer;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

public final class ModelPreviewGuiElementRenderer extends SpecialGuiElementRenderer<ModelPreviewGuiElementRenderState> {
    private static final int FULL_BRIGHT = 15728880;
    private final MeshRenderer meshRenderer = new MeshRenderer();

    public ModelPreviewGuiElementRenderer(VertexConsumerProvider.Immediate vertexConsumers) {
        super(vertexConsumers);
    }

    @Override
    public Class<ModelPreviewGuiElementRenderState> getElementClass() {
        return ModelPreviewGuiElementRenderState.class;
    }

    @Override
    protected void render(ModelPreviewGuiElementRenderState state, MatrixStack matrices) {
        MinecraftClient.getInstance().gameRenderer.getDiffuseLighting().setShaderLights(DiffuseLighting.Type.ENTITY_IN_UI);
        ModelBounds bounds = state.model().bounds();
        matrices.scale(1.0F, -1.0F, 1.0F);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(12.0F));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(state.rotationDegrees()));
        matrices.translate(-bounds.centerX(), -((bounds.minY() + bounds.maxY()) * 0.5F), -bounds.centerZ());
        meshRenderer.renderImmediate(state.model(), matrices, vertexConsumers, FULL_BRIGHT, state.animationContext());
    }

    @Override
    protected float getYOffset(int height, int scaleFactor) {
        return height / 2.0F;
    }

    @Override
    protected String getName() {
        return "modelchanger preview";
    }
}
