package me.seyit.modelchanger.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import me.seyit.modelchanger.ModelChangerClient;
import me.seyit.modelchanger.render.LocalPlayerModelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Shadow
    protected abstract void setupRotations(LivingEntityRenderState state, PoseStack matrices, float bodyYaw, float baseScale);

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("HEAD"), cancellable = true)
    private void modelchanger$submit(LivingEntityRenderState state, PoseStack matrices, SubmitNodeCollector queue, CameraRenderState cameraRenderState, CallbackInfo callbackInfo) {
        if (!(state instanceof AvatarRenderState playerState)) {
            return;
        }

        LocalPlayerModelRenderer renderer = ModelChangerClient.renderer();
        if (renderer == null || !renderer.shouldReplace(playerState)) {
            return;
        }

        matrices.pushPose();
        float baseScale = playerState.scale == 0.0F ? 1.0F : playerState.scale;
        matrices.scale(baseScale, baseScale, baseScale);
        setupRotations(playerState, matrices, playerState.bodyRot, baseScale);

        if (renderer.render(playerState, matrices, queue)) {
            matrices.popPose();
            callbackInfo.cancel();
            return;
        }

        matrices.popPose();
    }
}
