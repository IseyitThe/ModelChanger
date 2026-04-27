package me.seyit.modelchanger.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import me.seyit.modelchanger.config.ModelChangerConfig;
import me.seyit.modelchanger.config.ModelTransformConfig;
import me.seyit.modelchanger.model.AnimationContext;
import me.seyit.modelchanger.model.ExternalModel;
import me.seyit.modelchanger.model.ModelRepository;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Pose;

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

    public boolean render(AvatarRenderState state, PoseStack matrices, SubmitNodeCollector queue) {
        if (!shouldReplace(state)) {
            return false;
        }

        ExternalModel model = repository.model();
        ModelTransformConfig transform = config.transform;
        matrices.pushPose();
        matrices.translate(transform.offsetX, transform.offsetY, transform.offsetZ);
        matrices.mulPose(Axis.XP.rotationDegrees(transform.rotationX));
        matrices.mulPose(Axis.YP.rotationDegrees(transform.rotationY));
        matrices.mulPose(Axis.ZP.rotationDegrees(transform.rotationZ));
        float autoScale = config.autoScaleToPlayer ? model.bounds().scaleToHeight(PLAYER_MODEL_HEIGHT) : 1.0F;
        float scale = transform.scale * autoScale;
        matrices.scale(scale, scale, scale);
        if (config.autoScaleToPlayer) {
            matrices.translate(-model.bounds().centerX(), -model.bounds().minY(), -model.bounds().centerZ());
        }
        meshRenderer.render(model, matrices, queue, state.lightCoords, animationContext(state));
        matrices.popPose();
        return true;
    }

    public boolean shouldReplace(AvatarRenderState state) {
        if (!config.enabled || state.isSpectator || !repository.hasModel()) {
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

    private AnimationContext animationContext(AvatarRenderState state) {
        Minecraft client = Minecraft.getInstance();
        boolean localPlayer = isLocalPlayer(state);
        boolean sprinting = localPlayer ? client.player.isSprinting() : state.walkAnimationSpeed > 0.75F;
        double yVelocity = yVelocity(state, localPlayer);
        boolean airborne = airborne(state, localPlayer, yVelocity);
        boolean jumping = airborne && (yVelocity > 0.03D || state.pose == Pose.LONG_JUMPING);
        boolean falling = airborne && !jumping;
        boolean crouching = state.isCrouching;
        boolean handSwinging = state.attackTime > 0.02F;
        return new AnimationContext(
            state.ageInTicks,
            state.walkAnimationSpeed,
            sprinting,
            crouching,
            handSwinging,
            state.isUsingItem,
            state.isVisuallySwimming,
            state.isFallFlying,
            jumping,
            falling,
            config.allowAnimations
        );
    }

    private boolean isLocalPlayer(AvatarRenderState state) {
        Minecraft client = Minecraft.getInstance();
        return client.player != null && state.id == client.player.getId();
    }

    private void updateReplaceTargets() {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null) {
            replaceTargetIds.clear();
            replaceTargetTick = Long.MIN_VALUE;
            return;
        }

        long tick = client.player.tickCount;
        if (replaceTargetTick == tick) {
            return;
        }

        replaceTargetTick = tick;
        replaceTargetIds.clear();
        float range = Math.max(1.0F, config.replacePlayerRange);
        double maxDistanceSquared = range * range;
        ArrayList<ReplaceCandidate> candidates = new ArrayList<>();

        for (var player : client.level.players()) {
            if (player.getId() == client.player.getId() || player.isSpectator()) {
                continue;
            }
            double distanceSquared = player.distanceToSqr(client.player);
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

    private double yVelocity(AvatarRenderState state, boolean localPlayer) {
        Minecraft client = Minecraft.getInstance();
        if (localPlayer && client.player != null) {
            previousPlayerY.put(state.id, state.y);
            return client.player.getDeltaMovement().y;
        }
        Double previousY = previousPlayerY.put(state.id, state.y);
        return previousY == null ? 0.0D : state.y - previousY;
    }

    private boolean airborne(AvatarRenderState state, boolean localPlayer, double yVelocity) {
        if (state.isVisuallySwimming || state.isFallFlying) {
            return false;
        }
        Minecraft client = Minecraft.getInstance();
        if (localPlayer && client.player != null) {
            return !client.player.onGround();
        }
        return Math.abs(yVelocity) > 0.01D || state.pose == Pose.LONG_JUMPING;
    }

    private record ReplaceCandidate(int id, double distanceSquared) {
    }
}
