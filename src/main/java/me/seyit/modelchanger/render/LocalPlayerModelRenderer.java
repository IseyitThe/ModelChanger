package me.seyit.modelchanger.render;

import me.seyit.modelchanger.config.ModelChangerConfig;
import me.seyit.modelchanger.config.ModelTransformConfig;
import me.seyit.modelchanger.model.AnimationContext;
import me.seyit.modelchanger.model.ExternalModel;
import me.seyit.modelchanger.model.ModelRepository;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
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

    public boolean render(AbstractClientPlayerEntity player, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        if (!shouldReplace(player)) {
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
        meshRenderer.render(model, matrices, vertexConsumers, light, animationContext(player, tickDelta));
        matrices.pop();
        return true;
    }

    public boolean shouldReplace(AbstractClientPlayerEntity player) {
        if (!config.enabled || player.isSpectator() || !repository.hasModel()) {
            return false;
        }
        if (isLocalPlayer(player)) {
            return true;
        }
        if (!config.replacePlayers || config.replacePlayerLimit <= 0) {
            return false;
        }
        updateReplaceTargets();
        return replaceTargetIds.contains(player.getId());
    }

    private AnimationContext animationContext(AbstractClientPlayerEntity player, float tickDelta) {
        boolean localPlayer = isLocalPlayer(player);
        double yVelocity = yVelocity(player, localPlayer);
        boolean airborne = airborne(player, localPlayer, yVelocity);
        boolean jumping = airborne && (yVelocity > 0.03D || player.getPose() == EntityPose.LONG_JUMPING);
        boolean falling = airborne && !jumping;
        boolean crouching = player.isInSneakingPose() || player.isSneaking();
        boolean handSwinging = player.getHandSwingProgress(tickDelta) > 0.02F;
        return new AnimationContext(
            player.age + tickDelta,
            player.limbAnimator.getSpeed(tickDelta),
            player.isSprinting(),
            crouching,
            handSwinging,
            player.isUsingItem(),
            player.isSwimming(),
            player.isFallFlying(),
            jumping,
            falling,
            config.allowAnimations
        );
    }

    private boolean isLocalPlayer(AbstractClientPlayerEntity player) {
        MinecraftClient client = MinecraftClient.getInstance();
        return client.player != null && player.getId() == client.player.getId();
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

    private double yVelocity(AbstractClientPlayerEntity player, boolean localPlayer) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (localPlayer && client.player != null) {
            previousPlayerY.put(player.getId(), player.getY());
            return client.player.getVelocity().y;
        }
        Double previousY = previousPlayerY.put(player.getId(), player.getY());
        return previousY == null ? 0.0D : player.getY() - previousY;
    }

    private boolean airborne(AbstractClientPlayerEntity player, boolean localPlayer, double yVelocity) {
        if (player.isSwimming() || player.isFallFlying()) {
            return false;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (localPlayer && client.player != null) {
            return !client.player.isOnGround();
        }
        return Math.abs(yVelocity) > 0.01D || player.getPose() == EntityPose.LONG_JUMPING;
    }

    private record ReplaceCandidate(int id, double distanceSquared) {
    }
}
