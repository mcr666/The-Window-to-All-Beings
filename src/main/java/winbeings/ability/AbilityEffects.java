package winbeings.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import winbeings.mind.MindService;
import winbeings.spirit.SpiritService;
import winbeings.spirit.SpiritStage;

/**
 * 灵力能力效果实现（韧化为被动，由耐久损耗 mixin 调用 {@link AbilityService#tryOffsetDurabilityLoss}）。
 */
final class AbilityEffects {
    private static final double TARGET_RANGE = 5.0D;
    private static final double MIST_RADIUS = 8.0D;
    private static final double COLD_RADIUS = 6.0D;
    private static final long CLEANSE_DURATION_TICKS = 200L;

    private AbilityEffects() {
    }

    /** 执行能力效果；返回 false 表示失败（不扣除灵力与冷却），失败提示由效果内部发出。 */
    static boolean execute(ServerPlayer player, SpiritAbility ability) {
        return switch (ability) {
            case NOURISH -> nourish(player);
            case QUICK_DIG -> buff(player, MobEffects.DIG_SPEED, 600, 0);
            case FLAME_BLADE -> flameBlade(player);
            case MIGHT -> might(player);
            case HEAL -> heal(player);
            case SEIZE -> seize(player);
            case MIST_HIDE -> mistHide(player);
            case COLD_STREAM -> coldStream(player);
            case CLEANSE -> cleanse(player);
            default -> {
                AbilityService.hint(player, "message.win_beings.ability.not_implemented");
                yield false;
            }
        };
    }

    /** 滋养：对注视的方块施加一次骨粉（含水草等水下植物）。 */
    private static boolean nourish(ServerPlayer player) {
        HitResult hit = player.pick(TARGET_RANGE, 0.0F, false);
        if (!(hit instanceof BlockHitResult blockHit)) {
            AbilityService.hint(player, "message.win_beings.ability.no_target");
            return false;
        }
        BlockPos pos = blockHit.getBlockPos();
        ItemStack bonemeal = new ItemStack(Items.BONE_MEAL);
        boolean applied = BoneMealItem.applyBonemeal(bonemeal, player.level(), pos, player);
        BlockPos effectPos = pos;
        if (!applied) {
            BlockPos above = pos.relative(blockHit.getDirection());
            applied = BoneMealItem.growWaterPlant(bonemeal, player.level(), above, blockHit.getDirection());
            if (applied) {
                effectPos = above;
            }
        }
        if (!applied) {
            AbilityService.hint(player, "message.win_beings.ability.no_target");
            return false;
        }
        player.level().levelEvent(1505, effectPos, 15);
        return true;
    }

    /** 增益类能力（速掘 / 巨力）。 */
    private static boolean buff(ServerPlayer player, Holder<MobEffect> effect, int durationTicks, int amplifier) {
        player.addEffect(new MobEffectInstance(effect, durationTicks, amplifier), player);
        return true;
    }

    private static boolean flameBlade(ServerPlayer player) {
        AbilityService.startFlameBlade(player);
        return true;
    }

    /** 巨力：力量效果等级随修为阶段提升（初心 I、妖兽 II、妖精/道士 III、半仙 IV、仙及以上 V）。 */
    private static boolean might(ServerPlayer player) {
        SpiritStage stage = SpiritService.getStage(player);
        int level = switch (stage) {
            case MORTAL, BEGINNER -> 1;
            case BEAST -> 2;
            case YAOGUAI, TAOIST -> 3;
            case HALF_IMMORTAL -> 4;
            case IMMORTAL, DEMIGOD, GOD -> 5;
        };
        return buff(player, MobEffects.DAMAGE_BOOST, 600, level - 1);
    }

    /** 清洗：使目标玩家 10 秒内智力清零（人类也不例外），或使生物 10 秒内失去 AI，之后恢复。 */
    private static boolean cleanse(ServerPlayer player) {
        LivingEntity target = findTarget(player, TARGET_RANGE);
        if (target == null) {
            AbilityService.hint(player, "message.win_beings.ability.no_target");
            return false;
        }
        if (target instanceof ServerPlayer targetPlayer) {
            if (targetPlayer.isCreative() || targetPlayer.isSpectator()) {
                AbilityService.hint(player, "message.win_beings.ability.failed");
                return false;
            }
            MindService.cleanse(targetPlayer, CLEANSE_DURATION_TICKS);
        } else if (target instanceof Mob mob) {
            CleanseHelper.applyToMob(mob, CLEANSE_DURATION_TICKS);
        } else {
            AbilityService.hint(player, "message.win_beings.ability.failed");
            return false;
        }
        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.WITCH,
                    target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ(),
                    20, 0.35D, 0.45D, 0.35D, 0.02D);
            serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 0.8F, 1.1F);
        }
        return true;
    }

    /** 治愈：对视线内最近的生物治疗；未指向生物时治疗自己。 */
    private static boolean heal(ServerPlayer player) {
        LivingEntity target = findTarget(player, TARGET_RANGE);
        if (target == null) {
            target = player;
        }
        if (target.getHealth() >= target.getMaxHealth()) {
            AbilityService.hint(player, "message.win_beings.ability.full_health");
            return false;
        }
        target.heal(8.0F);
        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.HEART,
                    target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ(),
                    8, 0.35D, 0.35D, 0.35D, 0.02D);
        }
        return true;
    }

    /** 豪夺：对视线内最近的生物造成魔法伤害，并为自己恢复造成伤害 50% 的生命。 */
    private static boolean seize(ServerPlayer player) {
        LivingEntity target = findTarget(player, TARGET_RANGE);
        if (target == null) {
            AbilityService.hint(player, "message.win_beings.ability.no_target");
            return false;
        }
        float damage = 6.0F;
        if (!target.hurt(player.damageSources().magic(), damage)) {
            AbilityService.hint(player, "message.win_beings.ability.failed");
            return false;
        }
        player.heal(damage * 0.5F);
        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.HEART,
                    player.getX(), player.getY() + player.getBbHeight() * 0.6D, player.getZ(),
                    4, 0.3D, 0.3D, 0.3D, 0.02D);
        }
        return true;
    }

    /** 雾隐：周围扬起水雾，使附近其他生物失明并减速。 */
    private static boolean mistHide(ServerPlayer player) {
        double radiusSqr = MIST_RADIUS * MIST_RADIUS;
        for (LivingEntity target : nearbyTargets(player, MIST_RADIUS, radiusSqr)) {
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 160, 0), player);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 160, 1), player);
        }
        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.CLOUD,
                    player.getX(), player.getY() + 1.0D, player.getZ(),
                    80, 4.0D, 1.5D, 4.0D, 0.02D);
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.8F, 1.0F);
        }
        return true;
    }

    /** 寒流：降低周围温度，冻结附近其他生物并将完整水方块（水源）凝成冰。 */
    private static boolean coldStream(ServerPlayer player) {
        double radiusSqr = COLD_RADIUS * COLD_RADIUS;
        for (LivingEntity target : nearbyTargets(player, COLD_RADIUS, radiusSqr)) {
            target.setTicksFrozen(Math.max(target.getTicksFrozen(), 200));
        }
        if (player.level() instanceof ServerLevel serverLevel) {
            freezeWater(serverLevel, player.blockPosition());
            serverLevel.sendParticles(ParticleTypes.SNOWFLAKE,
                    player.getX(), player.getY() + 1.0D, player.getZ(),
                    100, 3.0D, 1.5D, 3.0D, 0.03D);
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.POWDER_SNOW_PLACE, SoundSource.PLAYERS, 1.0F, 0.8F);
        }
        return true;
    }

    /** 将范围内完整水方块（水源，LEVEL=0）替换为冰；流动水与水合方块不转化。 */
    private static void freezeWater(ServerLevel level, BlockPos center) {
        int radius = (int) COLD_RADIUS;
        for (BlockPos pos : BlockPos.betweenClosed(
                center.offset(-radius, -radius, -radius),
                center.offset(radius, radius, radius))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.WATER) && state.getValue(LiquidBlock.LEVEL) == 0) {
                level.setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
            }
        }
    }

    private static java.util.List<LivingEntity> nearbyTargets(ServerPlayer player, double radius, double radiusSqr) {
        return player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(radius),
                entity -> entity != player && entity.isAlive() && !entity.isSpectator()
                        && entity.distanceToSqr(player) <= radiusSqr);
    }

    /** 视线射线检测（受方块阻挡）：返回射程内最近的生物。 */
    private static LivingEntity findTarget(ServerPlayer player, double range) {
        Vec3 start = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = start.add(look.scale(range));
        BlockHitResult blockHit = player.level().clip(new ClipContext(
                start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double maxDistSqr = range * range;
        if (blockHit.getType() != HitResult.Type.MISS) {
            maxDistSqr = blockHit.getLocation().distanceToSqr(start);
        }
        AABB area = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, start, end, area,
                entity -> entity instanceof LivingEntity living && living != player
                        && living.isAlive() && !entity.isSpectator() && entity.isPickable(),
                maxDistSqr);
        if (hit != null && hit.getEntity() instanceof LivingEntity living) {
            return living;
        }
        return null;
    }
}
