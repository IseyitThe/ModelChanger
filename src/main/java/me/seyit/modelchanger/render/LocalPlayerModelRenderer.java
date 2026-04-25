package me.seyit.modelchanger.render;

import me.seyit.modelchanger.config.ModelChangerConfig;
import me.seyit.modelchanger.config.ModelTransformConfig;
import me.seyit.modelchanger.model.AnimationContext;
import me.seyit.modelchanger.model.ExternalModel;
import me.seyit.modelchanger.model.ModelRepository;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityPose;
import net.minecraft.util.math.RotationAxis;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class LocalPlayerModelRenderer {
    private static final float PLAYER_MODEL_HEIGHT = 1.8F;
    private final ModelRepository repository;
    private final ModelChangerConfig config;
    private final MeshRenderer meshRenderer = new MeshRenderer();
    private final Map<Integer, Double> previousPlayerY = new HashMap<>();
    private final Set<Integer> replaceTargetIds = new HashSet<>();
    private long replaceTargetTick = Long.MIN_VALUE;

    public LocalPlayerModelRenderer(ModelRepository repository, ModelChangerConfig config) {
        this.repository = repository;
        this.config = config;
    }

    public boolean render(PlayerEntityRenderState state, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        if (!shouldReplace(state)) {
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
        meshRenderer.render(model, matrices, vertexConsumers, light, animationContext(state));
        matrices.pop();
        return true;
    }

    public boolean shouldReplace(PlayerEntityRenderState state) {
        if (!config.enabled || state.spectator || !repository.hasModel()) {
            return false;
        }
        if (isLocalPlayer(state)) {
            return true;
        }
        if (!config.replacePlayers || config.replacePlayerLimit <= 0) {
            return false;
        }
        updateReplaceTargets();
        return replaceTargetIds.contains(state.id);
    }

    private AnimationContext animationContext(PlayerEntityRenderState state) {
        MinecraftClient client = MinecraftClient.getInstance();
        boolean localPlayer = isLocalPlayer(state);
        boolean sprinting = localPlayer ? client.player.isSprinting() : state.limbAmplitudeMultiplier > 0.75F;
        double yVelocity = yVelocity(state, localPlayer);
        boolean airborne = airborne(state, localPlayer, yVelocity);
        boolean jumping = airborne && (yVelocity > 0.03D || state.pose == EntityPose.LONG_JUMPING);
        boolean falling = airborne && !jumping;
        boolean crouching = state.isInSneakingPose || state.sneaking;
        boolean handSwinging = state.handSwingProgress > 0.02F;
        return new AnimationContext(
            state.age,
            state.limbAmplitudeMultiplier,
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

    private boolean isLocalPlayer(PlayerEntityRenderState state) {
        MinecraftClient client = MinecraftClient.getInstance();
        return client.player != null && state.id == client.player.getId();
    }

    private void updateReplaceTargets() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null) {
            replaceTargetIds.clear();
            replaceTargetTick = Long.MIN_VALUE;
            return;
        }

        long tick = client.world.getTime();
        if (replaceTargetTick == tick) {
            return;
        }

        replaceTargetTick = tick;
        replaceTargetIds.clear();
        float range = Math.max(1.0F, config.replacePlayerRange);
        double maxDistanceSquared = range * range;
        ArrayList<ReplaceCandidate> candidates = new ArrayList<>();

        for (var player : client.world.getPlayers()) {
            if (player.getId() == client.player.getId() || player.isSpectator()) {
                continue;
            }
            double distanceSquared = player.squaredDistanceTo(client.player);
            if (distanceSquared <= maxDistanceSquared) {
                candidates.add(new ReplaceCandidate(player.getId(), distanceSquared));
            }
        }

        candidates.sort(Comparator.comparingDouble(ReplaceCandidate::distanceSquared));
        int limit = Math.min(config.replacePlayerLimit, candidates.size());
        for (int i = 0; i < limit; i++) {
            replaceTargetIds.add(candidates.get(i).id());
        }
    }

    private double yVelocity(PlayerEntityRenderState state, boolean localPlayer) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (localPlayer && client.player != null) {
            previousPlayerY.put(state.id, state.y);
            return client.player.getVelocity().y;
        }
        Double previousY = previousPlayerY.put(state.id, state.y);
        return previousY == null ? 0.0D : state.y - previousY;
    }

    private boolean airborne(PlayerEntityRenderState state, boolean localPlayer, double yVelocity) {
        if (state.isSwimming || state.isGliding) {
            return false;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (localPlayer && client.player != null) {
            return !client.player.isOnGround();
        }
        return Math.abs(yVelocity) > 0.01D || state.pose == EntityPose.LONG_JUMPING;
    }

    private record ReplaceCandidate(int id, double distanceSquared) {
    }
}
