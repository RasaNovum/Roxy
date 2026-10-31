package net.rasanovum.roxyhost;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Quaternion;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class RoxyLegacyMatrixBridge {
    private RoxyLegacyMatrixBridge() {
    }

    public static void translate(PoseStack pose, float x, float y, float z) {
        pose.translate(x, y, z);
    }

    public static void rotate(PoseStack pose, Quaternionf rotation) {
        pose.mulPose(new Quaternion(rotation.x, rotation.y, rotation.z, rotation.w));
    }

    public static Matrix4f pose(PoseStack.Pose pose) {
        java.nio.FloatBuffer values = java.nio.FloatBuffer.allocate(16);
        pose.pose().store(values);
        return new Matrix4f().set(values.array());
    }
}
