package winbeings.client.taming;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

import winbeings.WinBeings;
import winbeings.registry.WBAttachments;
import winbeings.taming.TamingLeashData;

/**
 * 客户端绘制驯服项圈的拴绳：从佩戴者颈部连到持有者/栅栏结。
 */
@EventBusSubscriber(modid = WinBeings.MODID, value = Dist.CLIENT)
public final class TamingLeashRenderer {
    private static final int STEPS = 24;

    private TamingLeashRenderer() {
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        Player player = event.getEntity();
        TamingLeashData data = player.getData(WBAttachments.TAMING_LEASH.get());
        int holderId = data.holderEntityId();
        Entity holder = holderId != 0 ? player.level().getEntity(holderId) : null;
        float partialTick = event.getPartialTick();
        Vec3 endWorld;
        if (holder != null) {
            endWorld = holder.getRopeHoldPosition(partialTick);
        } else if (data.anchorPos().isPresent()) {
            endWorld = Vec3.atCenterOf(data.anchorPos().get());
        } else {
            return;
        }
        double collarHeight = player.getBbHeight() * 0.75D;
        Vec3 startWorld = player.getPosition(partialTick).add(0.0D, collarHeight, 0.0D);
        Vec3 delta = endWorld.subtract(startWorld);

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(0.0D, collarHeight, 0.0D);
        VertexConsumer consumer = event.getMultiBufferSource().getBuffer(RenderType.leash());
        drawRope(consumer, poseStack.last().pose(), delta, event.getPackedLight());
        poseStack.popPose();
    }

    private static void drawRope(VertexConsumer consumer, Matrix4f matrix, Vec3 delta, int light) {
        float x = (float) delta.x;
        float y = (float) delta.y;
        float z = (float) delta.z;
        float width = 0.0125F / Math.max(0.001F, (float) Math.sqrt(x * x + z * z));
        float sideX = z * width;
        float sideZ = x * width;
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i <= STEPS; i++) {
                int index = pass == 0 ? i : STEPS - i;
                float t = index / (float) STEPS;
                float shade = index % 2 == (pass == 0 ? 0 : 1) ? 0.7F : 1.0F;
                float height = y > 0.0F ? y * t * t : y - y * (1.0F - t) * (1.0F - t);
                float offset = pass == 0 ? 0.025F : 0.0F;
                consumer.addVertex(matrix, x * t - sideX, height + offset, z * t + sideZ)
                        .setColor(0.5F * shade, 0.4F * shade, 0.3F * shade, 1.0F)
                        .setLight(light);
                consumer.addVertex(matrix, x * t + sideX, height + 0.025F - offset, z * t - sideZ)
                        .setColor(0.5F * shade, 0.4F * shade, 0.3F * shade, 1.0F)
                        .setLight(light);
            }
        }
    }
}
