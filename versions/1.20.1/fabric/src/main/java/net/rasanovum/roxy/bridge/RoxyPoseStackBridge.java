package net.rasanovum.roxy.bridge;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;

public final class RoxyPoseStackBridge {
    private RoxyPoseStackBridge() {
    }

    public static void mulPoseQuaternion(Object poseStack, Quaternionfc quaternion) {
        if (!(poseStack instanceof PoseStack stack) || quaternion == null) return;
        Quaternionf mutable = quaternion instanceof Quaternionf direct ? direct : new Quaternionf(quaternion);
        stack.mulPose(mutable);
    }

    public static void mulPoseMatrix(Object poseStack, Matrix4fc matrix) {
        if (!(poseStack instanceof PoseStack stack) || matrix == null) return;
        Matrix4f mutable = matrix instanceof Matrix4f direct ? direct : new Matrix4f(matrix);
        stack.mulPoseMatrix(mutable);
    }
}
