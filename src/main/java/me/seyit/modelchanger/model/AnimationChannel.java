package me.seyit.modelchanger.model;

import org.joml.Quaternionf;
import org.joml.Vector3f;

public record AnimationChannel(int node, Path path, String interpolation, float[] times, float[] values) {
    public void apply(float time, Vector3f[] translations, Quaternionf[] rotations, Vector3f[] scales) {
        if (node < 0 || node >= translations.length || times.length == 0) {
            return;
        }

        int first = 0;
        int second = 0;
        float progress = 0.0F;

        if (time <= times[0] || times.length == 1) {
            first = 0;
            second = 0;
        } else if (time >= times[times.length - 1]) {
            first = times.length - 1;
            second = first;
        } else {
            for (int i = 0; i < times.length - 1; i++) {
                if (time >= times[i] && time <= times[i + 1]) {
                    first = i;
                    second = i + 1;
                    float span = times[second] - times[first];
                    progress = span <= 0.0F ? 0.0F : (time - times[first]) / span;
                    break;
                }
            }
        }

        if ("STEP".equals(interpolation)) {
            second = first;
            progress = 0.0F;
        }

        switch (path) {
            case TRANSLATION -> translations[node].set(sampleVector(first, second, progress, 3));
            case SCALE -> scales[node].set(sampleVector(first, second, progress, 3));
            case ROTATION -> rotations[node].set(sampleRotation(first, second, progress));
        }
    }

    private Vector3f sampleVector(int first, int second, float progress, int size) {
        int firstOffset = valueOffset(first, size);
        int secondOffset = valueOffset(second, size);
        return new Vector3f(
            lerp(values[firstOffset], values[secondOffset], progress),
            lerp(values[firstOffset + 1], values[secondOffset + 1], progress),
            lerp(values[firstOffset + 2], values[secondOffset + 2], progress)
        );
    }

    private Quaternionf sampleRotation(int first, int second, float progress) {
        int firstOffset = valueOffset(first, 4);
        int secondOffset = valueOffset(second, 4);
        Quaternionf firstRotation = new Quaternionf(values[firstOffset], values[firstOffset + 1], values[firstOffset + 2], values[firstOffset + 3]).normalize();
        Quaternionf secondRotation = new Quaternionf(values[secondOffset], values[secondOffset + 1], values[secondOffset + 2], values[secondOffset + 3]).normalize();
        return firstRotation.slerp(secondRotation, progress);
    }

    private int valueOffset(int key, int size) {
        if ("CUBICSPLINE".equals(interpolation)) {
            return (key * 3 + 1) * size;
        }
        return key * size;
    }

    private static float lerp(float first, float second, float progress) {
        return first + (second - first) * progress;
    }

    public enum Path {
        TRANSLATION,
        ROTATION,
        SCALE
    }
}
