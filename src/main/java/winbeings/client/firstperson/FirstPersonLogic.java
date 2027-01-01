package winbeings.client.firstperson;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.phys.Vec3;

import winbeings.config.WBConfig;
import winbeings.race.RaceService;

/**
 * 第一人称渲染逻辑（移植自 FirstPersonModel 2.4.5 的 LogicHandler）。
 *
 * <p>固定采用 FPM 默认配置：vanillaHandsMode=OFF（原版第一人称手臂/物品隐藏，改由玩家模型渲染）、
 * dynamicMode 关闭、auto 物品列表为空、各 X 偏移为 0。
 *
 * <p>同时包含 Murmol 对 FPM 的兼容：狐族（兽形）第一人称时在 FPM 后向偏移基础上再向后推一段距离。
 */
public final class FirstPersonLogic {

    private static final FirstPersonLogic INSTANCE = new FirstPersonLogic();

    private static final float SNEAK_BODY_OFFSET = 0.27F;
    private static final float SWIM_UP_BODY_OFFSET = 0.60F;
    private static final float SWIM_DOWN_BODY_OFFSET = 0.50F;
    private static final float IN_VEHICLE_BODY_OFFSET = 0.20F;
    private static final float BODY_OFFSET = 0.25F;

    /** Murmol 兼容：第一人称下狐族兽身额外后移的格数（scale=1、水平视角基准） */
    private static final double FOX_BACK_OFFSET_BLOCKS = 0.35D;
    /** Murmol 兼容：视角抬到竖直（90°）时在基础量上线性追加的后移格数 */
    private static final double FOX_PITCH_BACK_GAIN = 0.35D;

    /** 当前帧用于渲染的偏移 */
    private Vec3 offset = Vec3.ZERO;
    private long timeout;

    public static FirstPersonLogic getInstance() {
        return INSTANCE;
    }

    public Vec3 getOffset() {
        return offset;
    }

    /**
     * 是否启用内置第一人称身体渲染：受“渲染前腿”总开关控制，且仅对非人类（四足形态）生效；
     * 人类保持原版第一人称手臂与手持物品。
     */
    public boolean shouldUseFirstPersonBody() {
        if (!FirstPersonManager.isEnabled() || !WBConfig.isRenderForelegsEnabled()) {
            return false;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && RaceService.isNonHuman(player);
    }

    /** 对齐 FPM 的 LogicHandler#shouldApplyThirdPerson。 */
    public boolean shouldApplyThirdPerson(boolean thirdPerson) {
        if (thirdPerson || !shouldUseFirstPersonBody()) {
            return false;
        }
        return !preventFirstPerson();
    }

    /** 对应 FPM 默认 ActivationHandler：返回 true 时本帧不渲染第一人称身体。 */
    private boolean preventFirstPerson() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return true;
        }
        if (player.isSleeping() || player.isAutoSpinAttack() || player.isFallFlying()
                || (player.getSwimAmount(1.0F) != 0.0F && !isCrawlingOrSwimming(player))) {
            timeout = System.currentTimeMillis() + 100;
            return true;
        }
        // 修复鞘翅落地时出现 1 帧异常
        if (System.currentTimeMillis() < timeout) {
            return true;
        }
        return player.isScoping();
    }

    /**
     * 计算把玩家模型相对原版相机位置摆放所需的 X/Y/Z 偏移（FPM LogicHandler#updatePositionOffset）。
     */
    public void updatePositionOffset(Entity entity, Vec3 defValue, float delta) {
        offset = defValue;
        Minecraft client = Minecraft.getInstance();
        LocalPlayer localPlayer = client.player;
        if (localPlayer == null) {
            return;
        }
        // 处理睡觉
        if (entity == client.getCameraEntity() && localPlayer.isSleeping()) {
            return;
        }
        if (entity != localPlayer || client.options.getCameraType() != CameraType.FIRST_PERSON
                || !FirstPersonManager.isRenderingPlayer()) {
            return;
        }
        double x = 0.0D;
        double y = 0.0D;
        double z = 0.0D;
        if (entity instanceof LivingEntity living) {
            double realYaw = Mth.rotLerp(delta, living.yBodyRotO, living.yBodyRot);
            float bodyOffset;
            if (isCrawlingOrSwimming(localPlayer)) {
                living.yBodyRot = living.yHeadRot;
                if (living.xRotO > 0.0F) {
                    bodyOffset = SWIM_UP_BODY_OFFSET;
                } else {
                    bodyOffset = SWIM_DOWN_BODY_OFFSET;
                }
                // 有些模组会破坏 isCrouching 判断，因此同时检查 Pose
            } else if (living.isCrouching() || living.getPose() == Pose.CROUCHING) {
                bodyOffset = SNEAK_BODY_OFFSET;
            } else if (living.isPassenger()) {
                if (living.getVehicle() instanceof Boat || living.getVehicle() instanceof Minecart) {
                    realYaw = Mth.rotLerp(delta, living.yBodyRotO, living.yBodyRot);
                } else if (living.getVehicle() instanceof LivingEntity vehicle) {
                    realYaw = calculateBodyRot(Mth.rotLerp(delta, vehicle.yBodyRotO, vehicle.yBodyRot),
                            living.getYRot());
                }
                bodyOffset = IN_VEHICLE_BODY_OFFSET;
            } else {
                bodyOffset = BODY_OFFSET;
            }
            x += bodyOffset * Math.sin(Math.toRadians(realYaw));
            z -= bodyOffset * Math.cos(Math.toRadians(realYaw));
            if (isCrawlingOrSwimming(localPlayer)) {
                if (living.xRotO > 0.0F && living.isUnderWater()) {
                    y += 0.6F * Math.sin(Math.toRadians(living.xRotO));
                } else {
                    y += 0.01F * -Math.sin(Math.toRadians(living.xRotO));
                }
            }
        }
        offset = new Vec3(x, y, z);
        // Murmol 兼容：狐族兽身沿后向再推一段距离，随仰角/体型缩放
        if (entity instanceof AbstractClientPlayer player && RaceService.isFoxForm(player)) {
            offset = applyFoxOffset(player, delta, offset);
        }
    }

    /**
     * Murmol FPMCompat.FoxOffsetHandler 的等价实现：沿 FPM 后向偏移方向（(sin(yaw), 0, -cos(yaw))）
     * 再推 0.35 格，视角越向上追加越多，位移量随体型 scale 缩放。
     */
    private static Vec3 applyFoxOffset(AbstractClientPlayer entity, float delta, Vec3 current) {
        float realYaw = Mth.rotLerp(delta, entity.yBodyRotO, entity.yBodyRot);
        double rad = Math.toRadians(realYaw);
        double scale = entity.getScale();
        double lookUp = Math.max(0.0D, -entity.getXRot()) / 90.0D;
        double back = (FOX_BACK_OFFSET_BLOCKS + FOX_PITCH_BACK_GAIN * lookUp) * scale;
        return current.add(Math.sin(rad) * back, 0.0D, -Math.cos(rad) * back);
    }

    /**
     * 按指定身体朝向计算一次性的第一人称身体偏移（供爪印在生成时冻结偏移方向，
     * 之后玩家转向不再改变已生成爪印的偏移）。仅含水平分量，与 {@link #updatePositionOffset} 同源。
     */
    public static Vec3 computeFrozenSpawnOffset(AbstractClientPlayer player, float bodyYawDegrees) {
        double rad = Math.toRadians(bodyYawDegrees);
        double sin = Math.sin(rad);
        double cos = Math.cos(rad);
        double bodyOffset = (player.isCrouching() || player.getPose() == Pose.CROUCHING)
                ? SNEAK_BODY_OFFSET
                : BODY_OFFSET;
        double x = bodyOffset * sin;
        double z = -bodyOffset * cos;
        if (RaceService.isFoxForm(player)) {
            double scale = player.getScale();
            double lookUp = Math.max(0.0D, -player.getXRot()) / 90.0D;
            double back = (FOX_BACK_OFFSET_BLOCKS + FOX_PITCH_BACK_GAIN * lookUp) * scale;
            x += sin * back;
            z -= cos * back;
        }
        return new Vec3(x, 0.0D, z);
    }

    private static float calculateBodyRot(float entityBodyRot, float riderHeadRot) {
        float wrappedHeadRot = Mth.wrapDegrees(riderHeadRot);
        float rotDiff = Mth.wrapDegrees(wrappedHeadRot - entityBodyRot);
        if (Mth.abs(rotDiff) > 50.0F) {
            entityBodyRot = wrappedHeadRot - 50.0F * Math.signum(rotDiff);
        }
        return Mth.wrapDegrees(entityBodyRot);
    }

    public boolean isSwimming(Player player) {
        return player.isSwimming();
    }

    public boolean isCrawlingOrSwimming(Player player) {
        return player.isVisuallySwimming();
    }

    /**
     * 是否隐藏玩家模型的手臂与手持物品。FPM 默认 vanillaHandsMode=OFF 时为 false
     * （手臂和物品由玩家模型本身渲染），auto 物品列表为空。
     */
    public boolean hideArmsAndItems(LivingEntity livingEntity) {
        return false;
    }
}
