package me.seyit.modelchanger.mixin.client;

import me.seyit.modelchanger.ModelChangerClient;
import me.seyit.modelchanger.render.LocalPlayerModelRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Shadow
    protected abstract void setupTransforms(LivingEntityRenderState state, MatrixStack matrices, float bodyYaw, float baseScale);

    @Inject(method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V", at = @At("HEAD"), cancellable = true)
    private void modelchanger$render(LivingEntityRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraRenderState, CallbackInfo callbackInfo) {
        if (!(state instanceof PlayerEntityRenderState playerState)) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || playerState.id != client.player.getId()) {
            return;
        }

        LocalPlayerModelRenderer renderer = ModelChangerClient.renderer();
        if (renderer == null) {
            return;
        }

        matrices.push();
        float baseScale = playerState.baseScale == 0.0F ? 1.0F : playerState.baseScale;
        matrices.scale(baseScale, baseScale, baseScale);
        setupTransforms(playerState, matrices, playerState.bodyYaw, baseScale);

        if (renderer.render(playerState, matrices, queue)) {
            matrices.pop();
            callbackInfo.cancel();
            return;
        }

        matrices.pop();
    }
}
