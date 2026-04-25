package me.seyit.modelchanger.render;

import me.seyit.modelchanger.config.ModelChangerConfig;
import me.seyit.modelchanger.config.ModelTransformConfig;
import me.seyit.modelchanger.model.AnimationContext;
import me.seyit.modelchanger.model.ExternalModel;
import me.seyit.modelchanger.model.ModelRepository;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityPose;
import net.minecraft.util.math.RotationAxis;

public final class LocalPlayerModelRenderer {
    private static final float PLAYER_MODEL_HEIGHT = 1.8F;
    private final ModelRepository repository;
    private final ModelChangerConfig config;
    private final MeshRenderer meshRenderer = new MeshRenderer();

    public LocalPlayerModelRenderer(ModelRepository repository, ModelChangerConfig config) {
        this.repository = repository;
        this.config = config;
    }

    public boolean render(PlayerEntityRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue) {
        if (!config.enabled || state.spectator || !repository.hasModel()) {
            return false;
        }

        ExternalModel model = repository.model();
        ModelTransformConfig transform = config.transform;
        matrices.push();
        matrices.translate(transform.offsetX, transform.offsetY, transform.offsetZ);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(transform.rotationX));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(transform.rotationY));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(transform.rotationZ));
        float autoScale = config.autoScaleToPlayer ? model.bounds().scaleToHeight(PLAYER_MODEL_HEIGHT) : 1.0F;
        float scale = transform.scale * autoScale;
        matrices.scale(scale, scale, scale);
        if (config.autoScaleToPlayer) {
            matrices.translate(-model.bounds().centerX(), -model.bounds().minY(), -model.bounds().centerZ());
        }
        meshRenderer.render(model, matrices, queue, state.light, animationContext(state));
        matrices.pop();
        return true;
    }

    private AnimationContext animationContext(PlayerEntityRenderState state) {
        MinecraftClient client = MinecraftClient.getInstance();
        boolean sprinting = client.player != null && client.player.isSprinting();
        double yVelocity = client.player == null ? 0.0D : client.player.getVelocity().y;
        boolean airborne = client.player != null && !client.player.isOnGround() && !state.isSwimming && !state.isGliding;
        boolean jumping = airborne && (yVelocity > 0.03D || state.pose == EntityPose.LONG_JUMPING);
        boolean falling = airborne && !jumping;
        boolean crouching = state.isInSneakingPose || state.sneaking;
        boolean handSwinging = state.handSwingProgress > 0.02F;
        return new AnimationContext(
            state.age,
            state.limbSwingAmplitude,
            sprinting,
            crouching,
            handSwinging,
            state.isUsingItem,
            state.isSwimming,
            state.isGliding,
            jumping,
            falling,
            config.allowAnimations
        );
    }
}
