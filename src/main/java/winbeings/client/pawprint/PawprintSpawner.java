package winbeings.client.pawprint;

import java.util.Map;
import java.util.WeakHashMap;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

import winbeings.WinBeings;
import winbeings.appearance.AppearanceService;
import winbeings.client.fox.FoxBedrockPlayerAnimator;
import winbeings.race.RaceService;
import winbeings.registry.WBParticles;
import winbeings.spirit.SpiritService;
import winbeings.spirit.SpiritStage;

/**
 * 爪印生成：拥有灵力的狐族兽形玩家贴地行走时，跟踪四个模型 Pad 块（左右前掌 LeftPad_r1/RightPad_r1、
 * 左右后掌 LeftPad_r2/RightPad_r2）：
 * <ul>
 *   <li>生成时机：腿部旋转回到初始位置（0°）且误差 ≤ 2°，并须从负向（摆动落地侧）进入误差带；</li>
 *   <li>位置限制：爪印最前端不超过玩家静止（idle）时前爪 Pad 着地最前端的前向位置（按体型缩放）；</li>
 *   <li>朝向 = 玩家身体朝向，大小 = 外观体型缩放。</li>
 * </ul>
 */
@EventBusSubscriber(modid = WinBeings.MODID, value = Dist.CLIENT)
public final class PawprintSpawner {
    private static final String[] PAD_NAMES = {"LeftPad_r1", "RightPad_r1", "LeftPad_r2", "RightPad_r2"};
    private static final Map<Player, PadTrack> TRACKS = new WeakHashMap<>();
    /** 回到初始旋转的允许角度误差：2°。 */
    private static final float REST_ANGLE = 2.0F * Mth.DEG_TO_RAD;
    /** 爪垫中心距脚底的最大高度（按体型缩放）：仅贴地的爪垫（后爪）生成爪印，胸前悬空的前爪不生成。 */
    private static final float GROUND_MARGIN = 0.35F;
    /** 静止姿态保持 tick 数：覆盖行走过渡（4 tick）与兽形入场过渡（20 tick），避免混合期间测量参考位置。 */
    private static final int IDLE_SETTLE_TICKS = 25;
    /** 静止姿态前爪 Pad 着地最前端相对脚底的前向偏移默认值（乘黄模型，约 0.395 格，按体型归一）。 */
    private static float staticFrontOffset = 0.394695F;

    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(WBParticles.PAWPRINT.get(), PawprintParticle::provider);
    }

    /**
     * 在 {@code FoxFormRenderer.renderHumanoid} 中模型已完成 setupAnim 后调用：
     * 直接用已摆好姿态的模型部件计算四只爪垫的世界坐标并检测落地。
     */
    public static void onPlayerRender(AbstractClientPlayer player, PlayerModel<?> model, float partialTick, float bodyYaw) {
        if (Minecraft.getInstance().screen != null) {
            return; // 界面预览渲染不参与落地检测
        }
        PadTrack track = TRACKS.computeIfAbsent(player, ignored -> new PadTrack());
        if (player.isSpectator() || player.isInvisible()
                || !RaceService.isFoxForm(player)
                || SpiritService.getStage(player) == SpiritStage.MORTAL
                || !player.onGround() || player.isPassenger() || player.isInWater()) {
            track.reset();
            return;
        }
        ModelPart[] limbs = {model.leftArm, model.rightArm, model.leftLeg, model.rightLeg};
        ModelPart[] pads = new ModelPart[PAD_NAMES.length];
        for (int i = 0; i < pads.length; i++) {
            pads[i] = FoxBedrockPlayerAnimator.findBone(limbs[i], PAD_NAMES[i]);
        }
        Vec3 position = player.getPosition(partialTick);
        float bodyScale = player.getScale();
        float ageInTicks = player.tickCount + partialTick;
        PoseStack world = new PoseStack();
        world.translate(position.x, position.y, position.z);
        world.scale(bodyScale, bodyScale, bodyScale);
        world.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        FoxBedrockPlayerAnimator.applyBodyRenderTransform(player, world, ageInTicks);
        world.scale(-0.938F, -0.938F, 0.938F);
        world.translate(0.0D, -1.5D, 0.0D);
        boolean walking = player.getDeltaMovement().horizontalDistanceSqr() > 0.0004D
                && player.walkAnimation.speed() > 0.05F;
        if (!walking) {
            // 静止：测量静止姿态下前爪 Pad 着地最前端位置，作为爪印最前端上限
            updateStaticFront(player, track, limbs, pads, world, position, bodyYaw, bodyScale);
            track.resetLanding();
            return;
        }
        track.idleSinceTick = -1;
        float sizeScale = (float) AppearanceService.getAppearance(player).sizeScale();
        float yawRad = bodyYaw * Mth.DEG_TO_RAD;
        float forwardX = -Mth.sin(yawRad);
        float forwardZ = Mth.cos(yawRad);
        float maxForward = staticFrontOffset * bodyScale;
        for (int i = 0; i < pads.length; i++) {
            ModelPart limb = limbs[i];
            if (pads[i] == null) {
                continue;
            }
            float angle = (float) Math.sqrt(limb.xRot * limb.xRot + limb.yRot * limb.yRot + limb.zRot * limb.zRot);
            boolean landed = track.initialized[i]
                    && track.prevAngle[i] > REST_ANGLE
                    && angle <= REST_ANGLE
                    && track.prevXRot[i] < 0.0F;
            track.prevAngle[i] = angle;
            track.prevXRot[i] = limb.xRot;
            track.initialized[i] = true;
            if (!landed) {
                continue;
            }
            Vector3f center = padCenter(limbs[i], pads[i], world);
            // 仅贴地的爪垫（后爪）留印：狐族模型前爪（手臂 Pad）静止时悬在身前约 0.6 格高度，
            // 若也留印会在玩家前方地面凭空出现爪印
            if (center.y - position.y > GROUND_MARGIN * bodyScale) {
                continue;
            }
            // 爪印最前端不超过静止时前爪 Pad 着地最前端：超出则沿身体前向回退
            float centerForward = (float) ((center.x - position.x) * forwardX + (center.z - position.z) * forwardZ);
            float excess = centerForward + PawprintParticle.halfLength(sizeScale) - maxForward;
            float spawnX = center.x;
            float spawnZ = center.z;
            if (excess > 0.0F) {
                spawnX -= forwardX * excess;
                spawnZ -= forwardZ * excess;
            }
            // zSpeed 通道传递生成者实体 id，供粒子在真实第一人称渲染本地玩家时跟随 FPM 身体偏移
            player.level().addParticle(WBParticles.PAWPRINT.get(),
                    spawnX, position.y + 0.012D, spawnZ,
                    bodyYaw, sizeScale, player.getId());
        }
    }

    /** 静止姿态（四肢回正并保持片刻）下测量前爪 Pad 着地最前端相对脚底的前向偏移，按体型归一缓存。 */
    private static void updateStaticFront(AbstractClientPlayer player, PadTrack track, ModelPart[] limbs, ModelPart[] pads,
                                          PoseStack world, Vec3 position, float bodyYaw, float bodyScale) {
        for (ModelPart limb : limbs) {
            if (limb.xRot * limb.xRot + limb.yRot * limb.yRot + limb.zRot * limb.zRot > REST_ANGLE * REST_ANGLE) {
                track.idleSinceTick = -1;
                return;
            }
        }
        if (track.idleSinceTick < 0) {
            track.idleSinceTick = player.tickCount;
        }
        if (player.tickCount - track.idleSinceTick < IDLE_SETTLE_TICKS) {
            return;
        }
        float yawRad = bodyYaw * Mth.DEG_TO_RAD;
        float forwardX = -Mth.sin(yawRad);
        float forwardZ = Mth.cos(yawRad);
        float frontmost = Float.NEGATIVE_INFINITY;
        for (int i = 0; i < 2; i++) {
            if (pads[i] == null) {
                continue;
            }
            float[] maxOffset = {Float.NEGATIVE_INFINITY};
            world.pushPose();
            limbs[i].translateAndRotate(world);
            pads[i].visit(world, (pose, name, index, cube) -> {
                for (int corner = 0; corner < 8; corner++) {
                    float x = ((corner & 1) == 0 ? cube.minX : cube.maxX) / 16.0F;
                    float y = ((corner & 2) == 0 ? cube.minY : cube.maxY) / 16.0F;
                    float z = ((corner & 4) == 0 ? cube.minZ : cube.maxZ) / 16.0F;
                    Vector3f point = new Vector3f(x, y, z);
                    pose.pose().transformPosition(point);
                    float offset = (float) ((point.x - position.x) * forwardX + (point.z - position.z) * forwardZ);
                    maxOffset[0] = Math.max(maxOffset[0], offset);
                }
            });
            world.popPose();
            frontmost = Math.max(frontmost, maxOffset[0]);
        }
        if (frontmost > Float.NEGATIVE_INFINITY && bodyScale > 0.0F) {
            staticFrontOffset = frontmost / bodyScale;
        }
    }

    /** 计算 Pad 部件内全部立方体中心经当前姿态变换后的世界坐标（模型像素 /16 后变换）。 */
    private static Vector3f padCenter(ModelPart limb, ModelPart pad, PoseStack world) {
        world.pushPose();
        limb.translateAndRotate(world);
        Vector3f sum = new Vector3f();
        int[] count = {0};
        pad.visit(world, (pose, name, index, cube) -> {
            Vector3f center = new Vector3f(
                    (cube.minX + cube.maxX) * 0.5F / 16.0F,
                    (cube.minY + cube.maxY) * 0.5F / 16.0F,
                    (cube.minZ + cube.maxZ) * 0.5F / 16.0F);
            pose.pose().transformPosition(center);
            sum.add(center);
            count[0]++;
        });
        world.popPose();
        if (count[0] > 0) {
            sum.mul(1.0F / count[0]);
        }
        return sum;
    }

    private static final class PadTrack {
        final float[] prevAngle = new float[PAD_NAMES.length];
        final float[] prevXRot = new float[PAD_NAMES.length];
        final boolean[] initialized = new boolean[PAD_NAMES.length];
        int idleSinceTick = -1;

        void resetLanding() {
            for (int i = 0; i < initialized.length; i++) {
                initialized[i] = false;
            }
        }

        void reset() {
            resetLanding();
            idleSinceTick = -1;
        }
    }

    private PawprintSpawner() {
    }
}
