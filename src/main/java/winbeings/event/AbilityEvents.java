package winbeings.event;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import winbeings.WinBeings;
import winbeings.ability.AbilityService;
import winbeings.ability.CleanseHelper;

/**
 * 灵力能力事件：登录/重生/换维度校正与同步能力数据；焰刃持续期间攻击附带火焰。
 */
@EventBusSubscriber(modid = WinBeings.MODID)
public final class AbilityEvents {
    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AbilityService.ensureEntitlement(player);
            AbilityService.sync(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AbilityService.ensureEntitlement(player);
            AbilityService.sync(player);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AbilityService.sync(player);
        }
    }

    /** 清洗：生物失去 AI 的临时效果到期后恢复原有 AI 状态。 */
    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (event.getEntity() instanceof Mob mob) {
            CleanseHelper.tickMob(mob);
        }
    }

    /** 焰刃：持续时间内攻击命中使目标着火 5 秒。 */
    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!AbilityService.isFlameBladeActive(player)) {
            return;
        }
        if (!(event.getTarget() instanceof LivingEntity target)) {
            return;
        }
        target.setRemainingFireTicks(Math.max(target.getRemainingFireTicks(), 100));
        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.FLAME,
                    target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ(),
                    8, 0.25D, 0.25D, 0.25D, 0.02D);
        }
    }

    private AbilityEvents() {
    }
}
