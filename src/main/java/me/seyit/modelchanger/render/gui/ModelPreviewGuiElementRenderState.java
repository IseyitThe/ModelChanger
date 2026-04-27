package me.seyit.modelchanger.render.gui;

import me.seyit.modelchanger.model.AnimationContext;
import me.seyit.modelchanger.model.ExternalModel;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;

public record ModelPreviewGuiElementRenderState(
    ExternalModel model,
    AnimationContext animationContext,
    float rotationDegrees,
    int x0,
    int y0,
    int x1,
    int y1,
    float scale,
    ScreenRectangle scissorArea,
    ScreenRectangle bounds
) implements PictureInPictureRenderState {
    public ModelPreviewGuiElementRenderState(ExternalModel model, AnimationContext animationContext, float rotationDegrees, int x0, int y0, int x1, int y1, float scale, ScreenRectangle scissorArea) {
        this(model, animationContext, rotationDegrees, x0, y0, x1, y1, scale, scissorArea, PictureInPictureRenderState.getBounds(x0, y0, x1, y1, scissorArea));
    }
}
