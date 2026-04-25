package me.seyit.modelchanger.mixin.client;

import me.seyit.modelchanger.render.gui.ModelPreviewGuiElementRenderer;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.SpecialGuiElementRenderer;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.render.state.special.SpecialGuiElementRenderState;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.command.RenderDispatcher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Map;

@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin {
    @Shadow
    @Final
    private Map<Class<? extends SpecialGuiElementRenderState>, SpecialGuiElementRenderer<?>> specialElementRenderers;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void modelchanger$registerPreviewRenderer(GuiRenderState state, VertexConsumerProvider.Immediate vertexConsumers, OrderedRenderCommandQueue commandQueue, RenderDispatcher dispatcher, List<SpecialGuiElementRenderer<?>> renderers, CallbackInfo ci) {
        ModelPreviewGuiElementRenderer renderer = new ModelPreviewGuiElementRenderer(vertexConsumers);
        specialElementRenderers.put(renderer.getElementClass(), renderer);
    }
}
