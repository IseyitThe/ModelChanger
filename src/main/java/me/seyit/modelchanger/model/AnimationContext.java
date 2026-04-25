package me.seyit.modelchanger.model;

public record AnimationContext(
    float ageTicks,
    float movementAmount,
    boolean sprinting,
    boolean crouching,
    boolean handSwinging,
    boolean usingItem,
    boolean swimming,
    boolean gliding,
    boolean jumping,
    boolean falling,
    boolean animationsAllowed
) {
    public boolean moving() {
        return movementAmount > 0.03F;
    }
}
