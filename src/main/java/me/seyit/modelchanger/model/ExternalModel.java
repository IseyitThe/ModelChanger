package me.seyit.modelchanger.model;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Locale;

public final class ExternalModel implements AutoCloseable {
    private final List<MeshPart> parts;
    private final List<ModelNode> nodes;
    private final List<ModelSkin> skins;
    private final List<ModelAnimation> animations;
    private final List<Identifier> dynamicTextures;
    private final ModelBounds bounds;

    public ExternalModel(List<MeshPart> parts, List<Identifier> dynamicTextures) {
        this(parts, List.of(), List.of(), List.of(), dynamicTextures);
    }

    public ExternalModel(List<MeshPart> parts, List<ModelNode> nodes, List<ModelSkin> skins, List<ModelAnimation> animations, List<Identifier> dynamicTextures) {
        this.parts = List.copyOf(parts);
        this.nodes = List.copyOf(nodes);
        this.skins = List.copyOf(skins);
        this.animations = List.copyOf(animations);
        this.dynamicTextures = List.copyOf(dynamicTextures);
        this.bounds = calculateBounds(createPose(null, 0.0F));
    }

    public List<MeshPart> parts() {
        return parts;
    }

    public boolean isEmpty() {
        return parts.isEmpty();
    }

    public ModelBounds bounds() {
        return bounds;
    }

    public ModelPose pose(AnimationContext context) {
        ModelAnimation animation = selectAnimation(context);
        float seconds = context.ageTicks() / 20.0F;
        float time = animation == null || animation.duration() <= 0.0F ? 0.0F : seconds % animation.duration();
        return createPose(animation, time);
    }

    private ModelPose createPose(ModelAnimation animation, float time) {
        if (nodes.isEmpty()) {
            return ModelPose.EMPTY;
        }

        Vector3f[] translations = new Vector3f[nodes.size()];
        Quaternionf[] rotations = new Quaternionf[nodes.size()];
        Vector3f[] scales = new Vector3f[nodes.size()];

        for (int i = 0; i < nodes.size(); i++) {
            ModelNode node = nodes.get(i);
            translations[i] = new Vector3f(node.translation());
            rotations[i] = new Quaternionf(node.rotation());
            scales[i] = new Vector3f(node.scale());
        }

        if (animation != null) {
            animation.apply(time, translations, rotations, scales);
        }

        Matrix4f[] nodeMatrices = new Matrix4f[nodes.size()];
        boolean[] computed = new boolean[nodes.size()];
        for (int i = 0; i < nodes.size(); i++) {
            computeNodeMatrix(i, translations, rotations, scales, nodeMatrices, computed);
        }

        Matrix4f[][] skinMatrices = new Matrix4f[skins.size()][];
        for (int skinIndex = 0; skinIndex < skins.size(); skinIndex++) {
            ModelSkin skin = skins.get(skinIndex);
            Matrix4f[] matrices = new Matrix4f[skin.joints().length];
            for (int jointIndex = 0; jointIndex < skin.joints().length; jointIndex++) {
                int nodeIndex = skin.joints()[jointIndex];
                matrices[jointIndex] = new Matrix4f(nodeMatrices[nodeIndex]).mul(skin.inverseBindMatrices()[jointIndex]);
            }
            skinMatrices[skinIndex] = matrices;
        }

        return new ModelPose(nodeMatrices, skinMatrices);
    }

    private ModelAnimation selectAnimation(AnimationContext context) {
        if (!context.animationsAllowed() || animations.isEmpty()) {
            return null;
        }

        if (context.handSwinging()) {
            ModelAnimation animation = findAttackAnimation();
            if (animation != null) {
                return animation;
            }
        }

        if (context.usingItem()) {
            ModelAnimation animation = findUseAnimation();
            if (animation != null) {
                return animation;
            }
        }

        if (context.gliding()) {
            ModelAnimation animation = findGlideAnimation();
            if (animation != null) {
                return animation;
            }
        }

        if (context.swimming()) {
            ModelAnimation animation = findSwimAnimation();
            if (animation != null) {
                return animation;
            }
        }

        if (context.jumping()) {
            ModelAnimation animation = findJumpAnimation();
            if (animation != null) {
                return animation;
            }
        }

        if (context.falling()) {
            ModelAnimation animation = findFallAnimation();
            if (animation != null) {
                return animation;
            }
        }

        if (context.crouching() && context.moving()) {
            ModelAnimation animation = findCrouchWalkAnimation();
            if (animation != null) {
                return animation;
            }

            animation = findCrouchAnimation();
            if (animation != null) {
                return animation;
            }

            animation = findMovementAnimation(false);
            if (animation != null) {
                return animation;
            }
        }

        if (context.crouching()) {
            ModelAnimation animation = findCrouchAnimation();
            if (animation != null) {
                return animation;
            }
        }

        if (context.sprinting()) {
            ModelAnimation animation = findMovementAnimation(true);
            if (animation != null) {
                return animation;
            }
        }

        if (context.moving()) {
            ModelAnimation animation = findMovementAnimation(false);
            if (animation != null) {
                return animation;
            }
        }

        ModelAnimation idle = findIdleAnimation();
        return idle;
    }

    private ModelAnimation findAttackAnimation() {
        return findAnimation("swing", "attack", "punch", "hit", "slash", "melee");
    }

    private ModelAnimation findUseAnimation() {
        return findAnimation("use", "using", "item", "hold", "holding");
    }

    private ModelAnimation findGlideAnimation() {
        return findAnimation("glide", "gliding", "elytra", "fly", "flying", "flight", "soar", "soaring");
    }

    private ModelAnimation findSwimAnimation() {
        return findAnimation("swim", "swimming", "dive", "diving", "water");
    }

    private ModelAnimation findJumpAnimation() {
        return findAnimation("jump", "jumping", "leap", "leaping", "hop", "hopping", "long jump", "longjump", "airborne", "air up");
    }

    private ModelAnimation findFallAnimation() {
        return findAnimation("fall", "falling", "drop", "dropping", "airborne", "air down");
    }

    private ModelAnimation findCrouchAnimation() {
        return findAnimation("crouch", "crouching", "sneak", "sneaking");
    }

    private ModelAnimation findCrouchWalkAnimation() {
        ModelAnimation animation = findAnimation("crouch walk", "crouch walking", "crouchwalk", "sneak walk", "sneak walking", "sneakwalk");
        if (animation != null) {
            return animation;
        }
        animation = findAnimationWithAnyFromBoth(new String[]{"crouch", "sneak"}, new String[]{"walk", "walking", "move", "moving"});
        return animation;
    }

    private ModelAnimation findMovementAnimation(boolean running) {
        ModelAnimation primary = running ? findRunAnimation() : findWalkAnimation();
        if (primary != null) {
            return primary;
        }

        return running ? findWalkAnimation() : findRunAnimation();
    }

    private ModelAnimation findIdleAnimation() {
        return findAnimation("idle", "idling", "stand", "standing", "breath", "breathing");
    }

    private ModelAnimation findWalkAnimation() {
        return findAnimation("walk", "walking", "move", "moving", "locomotion");
    }

    private ModelAnimation findRunAnimation() {
        return findAnimation("run", "running", "sprint", "sprinting", "jog", "jogging");
    }

    private ModelAnimation findAnimation(String... keywords) {
        for (ModelAnimation animation : animations) {
            if (containsAnyKeyword(animation, keywords)) {
                return animation;
            }
        }
        return null;
    }

    private ModelAnimation findAnimationWithAnyFromBoth(String[] firstKeywords, String[] secondKeywords) {
        for (ModelAnimation animation : animations) {
            if (containsAnyKeyword(animation, firstKeywords) && containsAnyKeyword(animation, secondKeywords)) {
                return animation;
            }
        }
        return null;
    }

    private boolean containsAnyKeyword(ModelAnimation animation, String... keywords) {
        String name = normalizeName(animation.name());
        String compactName = name.replace(" ", "");
        for (String keyword : keywords) {
            String normalizedKeyword = normalizeName(keyword);
            if (normalizedKeyword.isEmpty()) {
                continue;
            }
            String compactKeyword = normalizedKeyword.replace(" ", "");
            if (name.contains(normalizedKeyword) || compactName.contains(compactKeyword)) {
                return true;
            }
        }
        return false;
    }

    private String normalizeName(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
    }

    private Matrix4f computeNodeMatrix(int index, Vector3f[] translations, Quaternionf[] rotations, Vector3f[] scales, Matrix4f[] matrices, boolean[] computed) {
        if (computed[index]) {
            return matrices[index];
        }

        ModelNode node = nodes.get(index);
        Matrix4f local = node.matrix() == null
            ? new Matrix4f().translationRotateScale(translations[index], rotations[index], scales[index])
            : new Matrix4f(node.matrix());

        if (node.parent() >= 0) {
            matrices[index] = new Matrix4f(computeNodeMatrix(node.parent(), translations, rotations, scales, matrices, computed)).mul(local);
        } else {
            matrices[index] = local;
        }

        computed[index] = true;
        return matrices[index];
    }

    public boolean animated() {
        return !animations.isEmpty();
    }

    private ModelBounds calculateBounds(ModelPose pose) {
        if (parts.isEmpty()) {
            return ModelBounds.EMPTY;
        }

        Vector3f position = new Vector3f();
        Vector3f skinned = new Vector3f();
        Vector3f temp = new Vector3f();
        float minX = Float.POSITIVE_INFINITY;
        float minY = Float.POSITIVE_INFINITY;
        float minZ = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        float maxY = Float.NEGATIVE_INFINITY;
        float maxZ = Float.NEGATIVE_INFINITY;

        for (MeshPart part : parts) {
            Matrix4f transform = transform(part, pose);
            for (int vertex = 0; vertex < part.vertexCount(); vertex++) {
                int offset = vertex * 3;
                position.set(part.positions()[offset], part.positions()[offset + 1], part.positions()[offset + 2]);

                if (part.skinned() && part.skinIndex() < pose.skinMatrices().length) {
                    skinPosition(part, pose.skinMatrices()[part.skinIndex()], vertex, position, skinned, temp);
                    position.set(skinned);
                } else {
                    position.mulPosition(transform);
                }

                minX = Math.min(minX, position.x);
                minY = Math.min(minY, position.y);
                minZ = Math.min(minZ, position.z);
                maxX = Math.max(maxX, position.x);
                maxY = Math.max(maxY, position.y);
                maxZ = Math.max(maxZ, position.z);
            }
        }

        if (!Float.isFinite(minX) || !Float.isFinite(maxX)) {
            return ModelBounds.EMPTY;
        }

        return new ModelBounds(minX, minY, minZ, maxX, maxY, maxZ);
    }

    private Matrix4f transform(MeshPart part, ModelPose pose) {
        if (part.nodeIndex() >= 0 && part.nodeIndex() < pose.nodeMatrices().length) {
            return pose.nodeMatrices()[part.nodeIndex()];
        }
        return part.transform();
    }

    private void skinPosition(MeshPart part, Matrix4f[] skinMatrices, int vertex, Vector3f position, Vector3f skinned, Vector3f temp) {
        skinned.zero();
        int influenceOffset = vertex * 4;

        for (int i = 0; i < 4; i++) {
            float weight = part.weights()[influenceOffset + i];
            int joint = part.joints()[influenceOffset + i];
            if (weight <= 0.0F || joint < 0 || joint >= skinMatrices.length) {
                continue;
            }
            temp.set(position).mulPosition(skinMatrices[joint]).mul(weight);
            skinned.add(temp);
        }
    }

    @Override
    public void close() {
        Minecraft client = Minecraft.getInstance();
        if (client == null) {
            return;
        }
        for (Identifier texture : dynamicTextures) {
            TextureHandle handle = client.getTextureManager().getTexture(texture);
            client.getTextureManager().release(texture);
            if (handle instanceof TextureResources resources) {
                resources.close();
            }
        }
    }
}
