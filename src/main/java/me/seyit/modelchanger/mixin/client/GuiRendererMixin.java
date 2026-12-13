package me.seyit.modelchanger.mixin.client;

import me.seyit.modelchanger.render.gui.ModelPreviewGuiElementRenderer;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin {
    @Shadow
    @Final
    @Mutable
    private Map<Class<? extends PictureInPictureRenderState>, PictureInPictureRenderer<?>> pictureInPictureRenderers;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void modelchanger$registerPreviewRenderer(GuiRenderState state, FeatureRenderDispatcher featureRenderDispatcher, List<PictureInPictureRenderer<?>> renderers, CallbackInfo ci) {
        ModelPreviewGuiElementRenderer renderer = new ModelPreviewGuiElementRenderer();
        Map<Class<? extends PictureInPictureRenderState>, PictureInPictureRenderer<?>> updated = new HashMap<>(pictureInPictureRenderers);
        updated.put(renderer.getRenderStateClass(), renderer);
        pictureInPictureRenderers = updated;
    }
}
