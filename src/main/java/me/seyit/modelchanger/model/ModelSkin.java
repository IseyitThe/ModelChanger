package me.seyit.modelchanger.model;

import org.joml.Matrix4f;

public record ModelSkin(int[] joints, Matrix4f[] inverseBindMatrices) {
}
