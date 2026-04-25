package me.seyit.modelchanger.render.gui;

import me.seyit.modelchanger.model.AnimationContext;
import me.seyit.modelchanger.model.ExternalModel;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.special.SpecialGuiElementRenderState;

public record ModelPreviewGuiElementRenderState(
    ExternalModel model,
    AnimationContext animationContext,
    float rotationDegrees,
    int x1,
    int y1,
    int x2,
    int y2,
    float scale,
    ScreenRect scissorArea,
    ScreenRect bounds
) implements SpecialGuiElementRenderState {
    public ModelPreviewGuiElementRenderState(ExternalModel model, AnimationContext animationContext, float rotationDegrees, int x1, int y1, int x2, int y2, float scale, ScreenRect scissorArea) {
        this(model, animationContext, rotationDegrees, x1, y1, x2, y2, scale, scissorArea, SpecialGuiElementRenderState.createBounds(x1, y1, x2, y2, scissorArea));
    }
}
