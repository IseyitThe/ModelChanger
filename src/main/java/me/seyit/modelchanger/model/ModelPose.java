package me.seyit.modelchanger.model;

import org.joml.Matrix4f;

public record ModelPose(Matrix4f[] nodeMatrices, Matrix4f[][] skinMatrices) {
    public static final ModelPose EMPTY = new ModelPose(new Matrix4f[0], new Matrix4f[0][]);
}
