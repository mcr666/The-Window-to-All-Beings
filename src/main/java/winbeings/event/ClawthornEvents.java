package winbeings.event;

import java.util.List;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import winbeings.WinBeings;
import winbeings.clawthorn.ClawthornService;

/**
 * 爪棘果效果处理（合并移植自合金爪尖与魔法肉球）：
 * 徒手近战伤害 +3、徒手挖掘速度 ×4（石质工具水平）、摔落伤害 -50%、击退抗性 +50%；
 * 长着爪尖时无法穿靴子（规则见 {@link winbeings.race.ArmorRules}，与兽形护甲限制同一套入口）。
 */
@EventBusSubscriber(modid = WinBeings.MODID)
public final class ClawthornEvents {
    private static final AttributeModifier KNOCKBACK = new AttributeModifier(
            ClawthornService.MOD_KNOCKBACK, 0.5D, AttributeModifier.Operation.ADD_VALUE);
    private static final AttributeModifier ATTACK_DAMAGE = new AttributeModifier(
            ClawthornService.MOD_ATTACK_DAMAGE, 3.0D, AttributeModifier.Operation.ADD_VALUE);

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        boolean active = !player.isSpectator() && ClawthornService.isActive(player);
        AttributeInstance knockback = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (knockback != null) {
            syncModifier(knockback, ClawthornService.MOD_KNOCKBACK, KNOCKBACK, active);
        }
        AttributeInstance attack = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) {
            // 徒手（主手为空）才有攻击加成，对齐爪棘果只在空手时生效
            boolean bare = active && player.getMainHandItem().isEmpty();
            syncModifier(attack, ClawthornService.MOD_ATTACK_DAMAGE, ATTACK_DAMAGE, bare);
        }
    }

    private static void syncModifier(AttributeInstance instance, ResourceLocation id,
                                     AttributeModifier modifier, boolean shouldHave) {
        if (shouldHave && instance.getModifier(id) == null) {
            instance.addTransientModifier(modifier);
        } else if (!shouldHave && instance.getModifier(id) != null) {
            instance.removeModifier(id);
        }
    }

    /** 爪尖徒手挖掘：主手为空时挖掘速度按石质工具水平加成（×4）。 */
    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        if (player.isSpectator() || !ClawthornService.isActive(player) || !player.getMainHandItem().isEmpty()) {
            return;
        }
        event.setNewSpeed(event.getNewSpeed() * 4.0F);
    }

    /** 肉垫缓冲摔落：摔落伤害 ×0.5。 */
    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && !player.isSpectator() && ClawthornService.isActive(player)) {
            event.setDamageMultiplier(event.getDamageMultiplier() * 0.5F);
        }
    }

    /**
     * 爪尖横扫（参考 Changed-Addon-Rework 的爪击横扫）：长有爪尖且徒手、攻击蓄力充分时，
     * 对目标周围 1 格内的其他生物造成按数量平摊的爪击伤害与击退，并播放横扫粒子与音效。
     */
    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.isSpectator()) {
            return;
        }
        if (player.getAttackStrengthScale(0.0F) < 0.9F) {
            return;
        }
        if (!ClawthornService.isActive(player) || !player.getMainHandItem().isEmpty()) {
            return;
        }
        Entity target = event.getTarget();
        AABB attackArea = target.getBoundingBox().inflate(1.0D, 0.25D, 1.0D);
        List<LivingEntity> nearby = player.level().getEntitiesOfClass(LivingEntity.class, attackArea);
        float damage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float sweepDamage = nearby.isEmpty() ? damage : damage / nearby.size();
        double reachSqr = Mth.square(player.entityInteractionRange());
        DamageSource source = player.damageSources().playerAttack(player);
        for (LivingEntity living : nearby) {
            if (living == target || living == player || player.isAlliedTo(living)
                    || (living instanceof ArmorStand stand && stand.isMarker())
                    || player.distanceToSqr(living) >= reachSqr) {
                continue;
            }
            living.knockback(0.4D, Mth.sin(player.getYRot() * ((float) Math.PI / 180F)),
                    -Mth.cos(player.getYRot() * ((float) Math.PI / 180F)));
            living.hurt(source, sweepDamage);
        }
        double d0 = -Mth.sin(player.getYRot() * 0.017453292F);
        double d1 = Mth.cos(player.getYRot() * 0.017453292F);
        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK, player.getX() + d0, player.getY(0.5D), player.getZ() + d1,
                    0, d0, 0.0D, d1, 0.0D);
            serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK, player.getX() + d0, player.getY(0.6D), player.getZ() + d1,
                    0, d0, 0.0D, d1, 0.0D);
            serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK, player.getX() + d0, player.getY(0.7D), player.getZ() + d1,
                    0, d0, 0.0D, d1, 0.0D);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.75F);
        }
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ClawthornService.syncAll(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ClawthornService.syncAll(player);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ClawthornService.syncAll(player);
        }
    }

    private ClawthornEvents() {
    }
}
