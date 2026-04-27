package me.seyit.modelchanger.render.gui;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import me.seyit.modelchanger.model.ModelBounds;
import me.seyit.modelchanger.render.MeshRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MultiBufferSource;

public final class ModelPreviewGuiElementRenderer extends PictureInPictureRenderer<ModelPreviewGuiElementRenderState> {
    private static final int FULL_BRIGHT = 15728880;
    private final MeshRenderer meshRenderer = new MeshRenderer();

    public ModelPreviewGuiElementRenderer(MultiBufferSource.BufferSource bufferSource) {
        super(bufferSource);
    }

    @Override
    public Class<ModelPreviewGuiElementRenderState> getRenderStateClass() {
        return ModelPreviewGuiElementRenderState.class;
    }

    @Override
    protected void renderToTexture(ModelPreviewGuiElementRenderState state, PoseStack matrices) {
        Minecraft.getInstance().gameRenderer.getLighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
        ModelBounds bounds = state.model().bounds();
        matrices.scale(1.0F, -1.0F, 1.0F);
        matrices.mulPose(Axis.XP.rotationDegrees(12.0F));
        matrices.mulPose(Axis.YP.rotationDegrees(state.rotationDegrees()));
        matrices.translate(-bounds.centerX(), -((bounds.minY() + bounds.maxY()) * 0.5F), -bounds.centerZ());
        meshRenderer.renderImmediate(state.model(), matrices, bufferSource, FULL_BRIGHT, state.animationContext());
    }

    @Override
    protected float getTranslateY(int height, int scaleFactor) {
        return height / 2.0F;
    }

    @Override
    protected String getTextureLabel() {
        return "modelchanger preview";
    }
}
