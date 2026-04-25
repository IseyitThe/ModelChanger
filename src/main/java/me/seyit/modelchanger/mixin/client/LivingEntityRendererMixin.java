package me.seyit.modelchanger.mixin.client;

import me.seyit.modelchanger.ModelChangerClient;
import me.seyit.modelchanger.render.LocalPlayerModelRenderer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<T extends LivingEntity> {
    @Shadow
    protected abstract void setupTransforms(T entity, MatrixStack matrices, float animationProgress, float bodyYaw, float tickDelta, float scale);

    @Shadow
    protected abstract float getAnimationProgress(T entity, float tickDelta);

    @Inject(method = "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V", at = @At("HEAD"), cancellable = true)
    private void modelchanger$render(T entity, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, CallbackInfo callbackInfo) {
        if (!(entity instanceof AbstractClientPlayerEntity player)) {
            return;
        }

        LocalPlayerModelRenderer renderer = ModelChangerClient.renderer();
        if (renderer == null || !renderer.shouldReplace(player)) {
            return;
        }

        matrices.push();
        modelchanger$applyVanillaTransforms(entity, matrices, tickDelta);

        if (renderer.render(player, tickDelta, matrices, vertexConsumers, light)) {
            matrices.pop();
            callbackInfo.cancel();
            return;
        }

        matrices.pop();
    }

    private void modelchanger$applyVanillaTransforms(T entity, MatrixStack matrices, float tickDelta) {
        if (entity.isInPose(EntityPose.SLEEPING)) {
            Direction direction = entity.getSleepingDirection();
            if (direction != null) {
                float eyeOffset = entity.getEyeHeight(EntityPose.STANDING) - 0.1F;
                matrices.translate(-direction.getOffsetX() * eyeOffset, 0.0F, -direction.getOffsetZ() * eyeOffset);
            }
        }

        float scale = entity.getScale();
        matrices.scale(scale, scale, scale);
        setupTransforms(entity, matrices, getAnimationProgress(entity, tickDelta), modelchanger$bodyYaw(entity, tickDelta), tickDelta, scale);
    }

    private float modelchanger$bodyYaw(T entity, float tickDelta) {
        float bodyYaw = MathHelper.lerpAngleDegrees(tickDelta, entity.prevBodyYaw, entity.bodyYaw);
        float headYaw = MathHelper.lerpAngleDegrees(tickDelta, entity.prevHeadYaw, entity.headYaw);
        float relativeHeadYaw = headYaw - bodyYaw;
        if (entity.hasVehicle() && entity.getVehicle() instanceof LivingEntity vehicle) {
            bodyYaw = MathHelper.lerpAngleDegrees(tickDelta, vehicle.prevBodyYaw, vehicle.bodyYaw);
            relativeHeadYaw = MathHelper.wrapDegrees(headYaw - bodyYaw);
            relativeHeadYaw = MathHelper.clamp(relativeHeadYaw, -85.0F, 85.0F);
            bodyYaw = headYaw - relativeHeadYaw;
            if (relativeHeadYaw * relativeHeadYaw > 2500.0F) {
                bodyYaw += relativeHeadYaw * 0.2F;
            }
        }
        return bodyYaw;
    }
}
