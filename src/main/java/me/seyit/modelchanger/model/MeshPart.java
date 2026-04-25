package me.seyit.modelchanger.model;

import org.joml.Matrix4f;

public record MeshPart(float[] positions, float[] normals, float[] uvs, int[] joints, float[] weights, int nodeIndex, int skinIndex, Matrix4f transform, Material material) {
    public int vertexCount() {
        return positions.length / 3;
    }

    public boolean skinned() {
        return skinIndex >= 0 && joints.length == vertexCount() * 4 && weights.length == vertexCount() * 4;
    }
}
