package winbeings.neck;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

import winbeings.item.CollarEquipment;
import winbeings.race.RaceService;

/**
 * 兽性颈托服务：佩戴检测与头部俯仰锁定（移植自 ssc-extras QuadrupedalTrainer 的颈部支架逻辑）。
 */
public final class FeralNeckSupportService {
    /** 锁定范围：以俯仰中心为中点左右各 45°。 */
    private static final float LOCK_RANGE = 45.0F;

    private FeralNeckSupportService() {
    }

    /** 佩戴兽性颈托、存活且非旁观时锁定头部俯仰（玩家构造期间 gameMode/饰品能力尚未初始化，直接放行）。 */
    public static boolean isNeckLocked(Player player) {
        if (player instanceof ServerPlayer server && server.gameMode == null) {
            return false;
        }
        if (player.tickCount == 0 || player.getInventory() == null) {
            return false;
        }
        return CollarEquipment.isFeralNeckSupportWorn(player) && player.isAlive() && !player.isSpectator();
    }

    /** 俯仰中心：四足姿态（狐族兽形、游泳、鞘翅飞行）为 0°（朝前），直立时为 -90°（与 ssc-extras 一致）。 */
    public static float pitchCenter(Player player) {
        return RaceService.isFoxForm(player) || player.isSwimming() || player.isFallFlying() ? 0.0F : -90.0F;
    }

    public static float clampPitch(Player player, float requested) {
        float center = pitchCenter(player);
        return Mth.clamp(requested, Math.max(-90.0F, center - LOCK_RANGE), Math.min(90.0F, center + LOCK_RANGE));
    }
}
