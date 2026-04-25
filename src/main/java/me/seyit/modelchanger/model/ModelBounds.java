package me.seyit.modelchanger.model;

public record ModelBounds(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
    public static final ModelBounds EMPTY = new ModelBounds(0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F);

    public float height() {
        return maxY - minY;
    }

    public float centerX() {
        return (minX + maxX) * 0.5F;
    }

    public float centerZ() {
        return (minZ + maxZ) * 0.5F;
    }

    public float scaleToHeight(float targetHeight) {
        float height = height();
        if (height <= 1.0E-5F || targetHeight <= 0.0F) {
            return 1.0F;
        }
        return targetHeight / height;
    }
}
