package winbeings.client.collar;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import org.joml.Vector3f;

import winbeings.WinBeings;

/**
 * 兽性颈托佩戴模型（直接移植自 ssc-extras 的 TrainerNeckModel）：
 * 中空的下巴支架，前方高、后方浅、两侧连续倾斜。
 */
public final class NeckSupportModel {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "textures/entity/feral_neck_support.png");
    private static final float[] VERTICES = buildSupport();

    private NeckSupportModel() {
    }

    private static float[] buildSupport() {
        List<Float> vertices = new ArrayList<>();
        for (float[] bounds : new float[][]{
                {-3, 3, -3, -2.35f}, {-3, 3, 2.35f, 3},
                {-3, -2.35f, -2.35f, 2.35f}, {2.35f, 3, -2.35f, 2.35f}}) {
            Vector3f[] points = new Vector3f[8];
            for (int i = 0; i < 8; i++) {
                float z = bounds[(i & 4) == 0 ? 2 : 3];
                points[i] = new Vector3f(
                        bounds[(i & 1) == 0 ? 0 : 1],
                        (i & 2) == 0 ? -3 + (z + 3) * 0.375f : 1.5f,
                        z).div(16);
            }
            for (int[] face : new int[][]{
                    {0, 4, 6, 2}, {1, 3, 7, 5}, {0, 1, 5, 4},
                    {2, 6, 7, 3}, {0, 2, 3, 1}, {4, 5, 7, 6}}) {
                Vector3f normal = new Vector3f(points[face[1]]).sub(points[face[0]])
                        .cross(new Vector3f(points[face[2]]).sub(points[face[0]])).normalize();
                for (int i = 0; i < 4; i++) {
                    Vector3f p = points[face[i]];
                    for (float value : new float[]{
                            p.x, p.y, p.z,
                            i == 1 || i == 2 ? 0.1875f : 0,
                            i >= 2 ? 0.125f : 0,
                            normal.x, normal.y, normal.z}) {
                        vertices.add(value);
                    }
                }
            }
        }
        float[] data = new float[vertices.size()];
        for (int i = 0; i < data.length; i++) {
            data[i] = vertices.get(i);
        }
        return data;
    }

    /** 在头部骨骼上渲染：直立（pitch == -90）时先沿模型竖直方向上移，再按头部骨骼与姿态俯仰摆放支架。 */
    public static void render(PoseStack poseStack, ModelPart head, MultiBufferSource buffer, int light, float pitch) {
        poseStack.pushPose();
        if (pitch == -90.0F) {
            poseStack.translate(0.0F, -2.5F / 16.0F, 0.0F);
        }
        head.translateAndRotate(poseStack);
        poseStack.mulPose(Axis.XP.rotation(pitch * Mth.DEG_TO_RAD - head.xRot));
        poseStack.translate(0.0F, 0.25F / 16.0F, 2.5F / 16.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(45.0F));
        emit(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light,
                0.72F, 0.76F, 0.82F, 1.0F, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }

    private static void emit(PoseStack poseStack, VertexConsumer consumer, int light,
                             float red, float green, float blue, float alpha, int overlay) {
        PoseStack.Pose pose = poseStack.last();
        for (int i = 0; i < VERTICES.length; i += 8) {
            consumer.addVertex(pose, VERTICES[i], VERTICES[i + 1], VERTICES[i + 2])
                    .setColor(red, green, blue, alpha)
                    .setUv(VERTICES[i + 3], VERTICES[i + 4])
                    .setOverlay(overlay)
                    .setLight(light)
                    .setNormal(pose, VERTICES[i + 5], VERTICES[i + 6], VERTICES[i + 7]);
        }
    }
}
