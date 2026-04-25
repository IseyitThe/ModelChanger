package me.seyit.modelchanger.model;

public record MeshPart(float[] positions, float[] normals, float[] uvs, Material material) {
    public int vertexCount() {
        return positions.length / 3;
    }
}
