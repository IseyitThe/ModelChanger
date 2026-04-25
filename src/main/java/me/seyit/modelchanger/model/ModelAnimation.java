package me.seyit.modelchanger.model;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

public record ModelAnimation(String name, float duration, List<AnimationChannel> channels) {
    public void apply(float time, Vector3f[] translations, Quaternionf[] rotations, Vector3f[] scales) {
        for (AnimationChannel channel : channels) {
            channel.apply(time, translations, rotations, scales);
        }
    }
}
