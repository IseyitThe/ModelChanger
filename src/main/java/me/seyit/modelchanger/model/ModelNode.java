package me.seyit.modelchanger.model;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public record ModelNode(int parent, int[] children, Matrix4f matrix, Vector3f translation, Quaternionf rotation, Vector3f scale) {
}
