package winbeings.entity;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import winbeings.mind.MindLevel;
import winbeings.mind.MindService;
import winbeings.network.SyncTrapperGrabPayload;
import winbeings.network.SyncTrapperGrabbedPayload;
import winbeings.race.RaceService;
import winbeings.registry.WBEntities;
import winbeings.registry.WBItems;
import winbeings.spirit.SpiritService;
import winbeings.taming.TamingLeashService;
import winbeings.trapper.TrapperGrabService;
import winbeings.trapper.TrapperTrades;

/**
 * 流浪猎人（移植自 WanderingTrapper 并改造）：
 * 对人类友好且可交易，会用弓箭远程攻击怪物；
 * 对智力在原始及以下的兽形玩家有敌意但不会攻击，而是走近将玩家抱起，
 * 玩家 5 秒内挣扎失败会被戴上驯服项圈并拴上绳子（抱起与挣扎机制参考 Changed）。
 */
public class WanderingTrapperEntity extends AbstractVillager implements RangedAttackMob {
    /** 抱起后留给玩家挣扎的时间（5 秒）。 */
    private static final int GRAB_DURATION_TICKS = 100;
    private static final float GRAB_DECAY_PER_TICK = 0.002F;
    private static final float STRUGGLE_CORRECT_REDUCTION = 0.2F;
    private static final float STRUGGLE_WRONG_PENALTY = 0.15F;
    private static final int GRAB_COOLDOWN_TICKS = 100;
    private static final double GRAB_RANGE = 16.0D;
    private static final double GRAB_REACH = 1.8D;

    @Nullable
    private BlockPos wanderTarget;
    /** 交易等级：1 初始，2 需完成 4 次交易，3 需完成 10 次交易。 */
    private static final int LEVEL_2_TRADES = 4;
    private static final int LEVEL_3_TRADES = 10;

    private int despawnDelay;
    private int tradeLevel = 1;
    private int tradesDone;

    @Nullable
    private UUID grabbedPlayerUuid;
    private int grabbedPlayerEntityId = -1;
    private int grabTicks;
    private float grabStrength;
    private int escapeKey;
    private int grabCooldown;

    public WanderingTrapperEntity(EntityType<? extends AbstractVillager> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.MOVEMENT_SPEED, 0.5D)
                .add(Attributes.FOLLOW_RANGE, 28.0D)
                .add(Attributes.MAX_HEALTH, 24.0D)
                .add(Attributes.ARMOR, 1.2D)
                .add(Attributes.ATTACK_DAMAGE, 2.0D)
                .add(Attributes.ATTACK_KNOCKBACK, 0.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new GrabPlayerGoal());
        this.goalSelector.addGoal(2, new TradeWithPlayerGoal(this));
        this.goalSelector.addGoal(2, new LookAtTradingPlayerGoal(this));
        this.goalSelector.addGoal(3, new TrapperRangedAttackGoal(this));
        this.goalSelector.addGoal(4, new MoveToGoal(this, 2.5D, 0.4D));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.55D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Monster.class, true,
                entity -> entity instanceof Monster && entity.isAlive()));
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, @Nullable SpawnGroupData spawnData) {
        this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
        return super.finalizeSpawn(level, difficulty, reason, spawnData);
    }

    @Nullable
    @Override
    public net.minecraft.world.entity.AgeableMob getBreedOffspring(ServerLevel level, net.minecraft.world.entity.AgeableMob partner) {
        return null;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof SpawnEggItem) && this.isAlive() && !this.isTrading() && !this.isGrabbing()) {
            if (hand == InteractionHand.MAIN_HAND) {
                player.awardStat(Stats.TALKED_TO_VILLAGER);
            }
            if (!this.level().isClientSide()) {
                if (this.getOffers().isEmpty()) {
                    return InteractionResult.sidedSuccess(false);
                }
                this.setTradingPlayer(player);
                this.openTradingScreen(player, this.getDisplayName(), this.tradeLevel);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void updateTrades() {
        MerchantOffers offers = this.getOffers();
        offers.clear();
        this.addOffersFromItemListings(offers, TrapperTrades.LEVEL_1, 3);
        if (this.tradeLevel >= 2) {
            this.addOffersFromItemListings(offers, TrapperTrades.LEVEL_2, 2);
        }
        if (this.tradeLevel >= 3) {
            this.addOffersFromItemListings(offers, TrapperTrades.LEVEL_3, 3);
        }
    }

    @Override
    protected float getEquipmentDropChance(EquipmentSlot slot) {
        return 0.3F;
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
        if (offer.shouldRewardExp()) {
            int xp = 3 + this.getRandom().nextInt(4);
            this.level().addFreshEntity(new ExperienceOrb(this.level(), this.getX(), this.getY() + 0.5D, this.getZ(), xp));
        }
        this.tradesDone++;
        int newLevel = this.tradesDone >= LEVEL_3_TRADES ? 3
                : this.tradesDone >= LEVEL_2_TRADES ? 2 : 1;
        if (newLevel > this.tradeLevel) {
            this.tradeLevel = newLevel;
            this.updateTrades();
            this.refreshTradingOffers();
        }
    }

    /** 升级后刷新当前打开的交易界面。 */
    private void refreshTradingOffers() {
        if (this.getTradingPlayer() instanceof ServerPlayer player
                && player.containerMenu instanceof MerchantMenu menu) {
            menu.setOffers(this.getOffers());
            player.sendMerchantOffers(menu.containerId, this.getOffers(), this.tradeLevel,
                    this.getVillagerXp(), false, false);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return this.isTrading() ? SoundEvents.WANDERING_TRADER_TRADE : SoundEvents.WANDERING_TRADER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WANDERING_TRADER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WANDERING_TRADER_DEATH;
    }

    @Override
    protected SoundEvent getDrinkingSound(ItemStack stack) {
        return stack.is(Items.MILK_BUCKET) ? SoundEvents.WANDERING_TRADER_DRINK_MILK : SoundEvents.WANDERING_TRADER_DRINK_POTION;
    }

    @Override
    protected SoundEvent getTradeUpdatedSound(boolean positive) {
        return positive ? SoundEvents.WANDERING_TRADER_YES : SoundEvents.WANDERING_TRADER_NO;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.WANDERING_TRADER_YES;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    public void setDespawnDelay(int delay) {
        this.despawnDelay = delay;
    }

    public int getDespawnDelay() {
        return this.despawnDelay;
    }

    public void setWanderTarget(@Nullable BlockPos target) {
        this.wanderTarget = target;
    }

    @Nullable
    public BlockPos getWanderTarget() {
        return this.wanderTarget;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("DespawnDelay", this.despawnDelay);
        compound.putInt("TradeLevel", this.tradeLevel);
        compound.putInt("TradesDone", this.tradesDone);
        if (this.wanderTarget != null) {
            compound.put("WanderTarget", NbtUtils.writeBlockPos(this.wanderTarget));
        }
        if (this.grabbedPlayerUuid != null) {
            compound.putUUID("GrabbedPlayer", this.grabbedPlayerUuid);
            compound.putInt("GrabTicks", this.grabTicks);
            compound.putFloat("GrabStrength", this.grabStrength);
            compound.putInt("EscapeKey", this.escapeKey);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (compound.contains("DespawnDelay")) {
            this.despawnDelay = compound.getInt("DespawnDelay");
        }
        this.tradeLevel = Math.max(1, compound.getInt("TradeLevel"));
        this.tradesDone = compound.getInt("TradesDone");
        if (compound.contains("WanderTarget")) {
            NbtUtils.readBlockPos(compound, "WanderTarget").ifPresent(pos -> this.wanderTarget = pos);
        }
        if (compound.hasUUID("GrabbedPlayer")) {
            this.grabbedPlayerUuid = compound.getUUID("GrabbedPlayer");
            this.grabTicks = compound.getInt("GrabTicks");
            this.grabStrength = compound.getFloat("GrabStrength");
            this.escapeKey = compound.getInt("EscapeKey");
        }
    }

    private void handleDespawn() {
        if (this.despawnDelay > 0 && !this.isTrading() && !this.isGrabbing() && --this.despawnDelay == 0) {
            this.discard();
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()) {
            if (this.grabCooldown > 0) {
                this.grabCooldown--;
            }
            if (this.level() instanceof ServerLevel serverLevel) {
                this.tickGrab(serverLevel);
            }
            this.handleDespawn();
        }
    }

    @Override
    public void die(DamageSource source) {
        if (!this.level().isClientSide()) {
            this.releaseGrab();
            this.dropDeathLoot();
        }
        super.die(source);
    }

    /** 死亡掉落：1~3 个破碎残魂、1~3 个诅咒精华、1 个捕兽夹（普通版）。 */
    private void dropDeathLoot() {
        int brokenSouls = 1 + this.getRandom().nextInt(3);
        int curseEssences = 1 + this.getRandom().nextInt(3);
        for (int i = 0; i < brokenSouls; i++) {
            this.spawnAtLocation(new ItemStack(WBItems.BROKEN_REMNANT_SOUL.get()));
        }
        for (int i = 0; i < curseEssences; i++) {
            this.spawnAtLocation(new ItemStack(WBItems.CURSE_ESSENCE.get()));
        }
        this.spawnAtLocation(new ItemStack(WBItems.BEAR_TRAP.get()));
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!this.level().isClientSide() && this.isGrabbing()) {
            this.releaseGrab();
        }
        super.remove(reason);
    }

    // ==================== 远程攻击 ====================

    @Override
    public void performRangedAttack(LivingEntity target, float distanceFactor) {
        InteractionHand hand = ProjectileUtil.getWeaponHoldingHand(this, Items.BOW);
        ItemStack bow = this.getItemInHand(hand);
        AbstractArrow arrow = ProjectileUtil.getMobArrow(this, this.getProjectile(bow), distanceFactor, bow);
        double dx = target.getX() - this.getX();
        double dy = target.getBoundingBox().minY + target.getBbHeight() * 0.7D - arrow.getY();
        double dz = target.getZ() - this.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        arrow.shoot(dx, dy + horizontal * 0.2D, dz, 1.6F, (float) (14 - this.level().getDifficulty().getId() * 4));
        this.playSound(SoundEvents.SKELETON_SHOOT, 1.0F, 1.0F / (this.getRandom().nextFloat() * 0.4F + 0.8F));
        this.level().addFreshEntity(arrow);
    }

    // ==================== 抱起玩家 ====================

    public boolean isGrabbing() {
        return this.grabbedPlayerUuid != null;
    }

    public boolean isGrabbingPlayer(Player player) {
        return this.grabbedPlayerUuid != null && this.grabbedPlayerUuid.equals(player.getUUID());
    }

    /** 对智力在原始及以下的兽形玩家有敌意（创造/旁观与已拴绳者除外）。 */
    public boolean isValidGrabTarget(Player player) {
        if (!player.isAlive() || player.isSpectator() || player.isCreative()) {
            return false;
        }
        if (!RaceService.isNonHuman(player) || SpiritService.isHumanForm(player)) {
            return false;
        }
        if (MindService.getLevel(player).ordinal() > MindLevel.PRIMAL.ordinal()) {
            return false;
        }
        return !TrapperGrabService.isGrabbed(player) && !TamingLeashService.isLeashed(player);
    }

    /** 开始抱起玩家：重置挣扎状态并同步给该玩家。 */
    public void startGrab(ServerPlayer player) {
        this.grabbedPlayerUuid = player.getUUID();
        this.grabbedPlayerEntityId = player.getId();
        this.grabTicks = 0;
        this.grabStrength = 1.0F;
        this.escapeKey = this.getRandom().nextInt(4);
        this.getNavigation().stop();
        this.setTarget(null);
        this.setDeltaMovement(Vec3.ZERO);
        TrapperGrabService.register(player, this);
        player.displayClientMessage(Component.translatable("message.win_beings.trapper.grabbed"), true);
        this.syncGrab(player);
        PacketDistributor.sendToAllPlayers(new SyncTrapperGrabbedPayload(player.getId(), true));
    }

    /** 服务端处理挣扎按键：按对减少挣脱条，按错增加。 */
    public void onStruggleKey(int key) {
        if (!this.isGrabbing()) {
            return;
        }
        if (key == this.escapeKey) {
            this.grabStrength = Math.max(0.0F, this.grabStrength - STRUGGLE_CORRECT_REDUCTION);
            int next = this.getRandom().nextInt(4);
            if (next == this.escapeKey) {
                next = (next + 1) % 4;
            }
            this.escapeKey = next;
        } else {
            this.grabStrength = Math.min(1.0F, this.grabStrength + STRUGGLE_WRONG_PENALTY);
        }
    }

    private void tickGrab(ServerLevel serverLevel) {
        if (this.grabbedPlayerUuid == null) {
            return;
        }
        Player online = serverLevel.getPlayerByUUID(this.grabbedPlayerUuid);
        if (!(online instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator() || player.isCreative()
                || !RaceService.isNonHuman(player) || SpiritService.isHumanForm(player)) {
            this.releaseGrab();
            return;
        }

        // 读档恢复后补发被抱起状态，保证观察者播放抱起动画
        if (this.grabbedPlayerEntityId != player.getId()) {
            this.grabbedPlayerEntityId = player.getId();
            PacketDistributor.sendToAllPlayers(new SyncTrapperGrabbedPayload(player.getId(), true));
        }

        this.grabTicks++;
        this.grabStrength = Math.max(0.0F, this.grabStrength - GRAB_DECAY_PER_TICK);

        // 将玩家固定在流浪猎人面前（参考 Changed：被抱起者位置与抱起者同步）
        Vec3 look = this.getLookAngle();
        double x = this.getX() + look.x * 0.8D;
        double z = this.getZ() + look.z * 0.8D;
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        player.teleportTo(serverLevel, x, this.getY(), z, java.util.Set.of(), this.getYRot() + 180.0F, 0.0F);

        if (this.grabStrength <= 0.0F) {
            this.releaseGrab();
            player.displayClientMessage(Component.translatable("message.win_beings.trapper.escaped"), true);
            return;
        }
        if (this.grabTicks >= GRAB_DURATION_TICKS) {
            TrapperGrabService.applyCollarAndLeash(player, this);
            this.releaseGrab();
            return;
        }
        this.syncGrab(player);
    }

    private void syncGrab(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player,
                new SyncTrapperGrabPayload(true, this.escapeKey, this.grabStrength, this.grabTicks));
    }

    /** 解除抱起状态并通知客户端关闭挣扎界面。 */
    public void releaseGrab() {
        UUID uuid = this.grabbedPlayerUuid;
        int entityId = this.grabbedPlayerEntityId;
        this.grabbedPlayerUuid = null;
        this.grabbedPlayerEntityId = -1;
        this.grabTicks = 0;
        this.grabStrength = 0.0F;
        this.grabCooldown = GRAB_COOLDOWN_TICKS;
        if (uuid != null) {
            TrapperGrabService.unregister(uuid);
            if (this.level() instanceof ServerLevel serverLevel
                    && serverLevel.getPlayerByUUID(uuid) instanceof ServerPlayer player) {
                PacketDistributor.sendToPlayer(player, new SyncTrapperGrabPayload(false, 0, 0.0F, 0));
            }
        }
        if (entityId >= 0) {
            PacketDistributor.sendToAllPlayers(new SyncTrapperGrabbedPayload(entityId, false));
        }
    }

    /** 走近并抱起符合条件的目标玩家。 */
    class GrabPlayerGoal extends Goal {
        @Nullable
        private Player target;

        GrabPlayerGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (WanderingTrapperEntity.this.level().isClientSide()
                    || WanderingTrapperEntity.this.isGrabbing()
                    || WanderingTrapperEntity.this.isTrading()
                    || WanderingTrapperEntity.this.grabCooldown > 0) {
                return false;
            }
            this.target = this.findTarget();
            return this.target != null;
        }

        @Nullable
        private Player findTarget() {
            List<Player> players = WanderingTrapperEntity.this.level().getEntitiesOfClass(Player.class,
                    WanderingTrapperEntity.this.getBoundingBox().inflate(GRAB_RANGE),
                    player -> WanderingTrapperEntity.this.isValidGrabTarget(player));
            Player nearest = null;
            double best = Double.MAX_VALUE;
            for (Player player : players) {
                double distance = player.distanceToSqr(WanderingTrapperEntity.this);
                if (distance < best) {
                    best = distance;
                    nearest = player;
                }
            }
            return nearest;
        }

        @Override
        public void start() {
            if (this.target != null) {
                WanderingTrapperEntity.this.getNavigation().moveTo(this.target, 0.55D);
            }
        }

        @Override
        public boolean canContinueToUse() {
            if (WanderingTrapperEntity.this.isGrabbing()) {
                return true;
            }
            return WanderingTrapperEntity.this.grabCooldown <= 0
                    && this.target != null && this.target.isAlive()
                    && WanderingTrapperEntity.this.isValidGrabTarget(this.target)
                    && WanderingTrapperEntity.this.distanceToSqr(this.target) <= GRAB_RANGE * GRAB_RANGE * 2.0D;
        }

        @Override
        public void tick() {
            if (WanderingTrapperEntity.this.isGrabbing() || this.target == null) {
                return;
            }
            WanderingTrapperEntity.this.getLookControl().setLookAt(this.target, 30.0F, 30.0F);
            WanderingTrapperEntity.this.getNavigation().moveTo(this.target, 0.55D);
            if (WanderingTrapperEntity.this.distanceToSqr(this.target) <= GRAB_REACH * GRAB_REACH
                    && this.target instanceof ServerPlayer serverPlayer) {
                WanderingTrapperEntity.this.getNavigation().stop();
                WanderingTrapperEntity.this.startGrab(serverPlayer);
            }
        }

        @Override
        public void stop() {
            if (!WanderingTrapperEntity.this.isGrabbing()) {
                WanderingTrapperEntity.this.getNavigation().stop();
            }
            this.target = null;
        }
    }

    /** 远程弓箭攻击（移植自 WanderingTrapper 的 CustomRangedAttackGoal + BowWeapon）。 */
    class TrapperRangedAttackGoal extends Goal {
        private static final int ATTACK_COOLDOWN = 20;
        private static final int WEAPON_LOAD_TIME = 20;
        private static final float MAX_ATTACK_DISTANCE = 48.0F;
        private static final float MIN_ATTACK_DISTANCE = 4.0F;
        private final WanderingTrapperEntity trapper;
        private final double moveSpeedAmp = 0.45D;
        private int attackTime = -1;
        private int seeTime;
        private int closeTime = -1;
        private boolean strafingClockwise;
        private boolean strafingBackwards;
        private int strafingTime = -1;

        TrapperRangedAttackGoal(WanderingTrapperEntity trapper) {
            this.trapper = trapper;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean isWeaponInHand() {
            return this.trapper.getMainHandItem().getItem() instanceof BowItem
                    || this.trapper.getOffhandItem().getItem() instanceof BowItem;
        }

        @Override
        public boolean canUse() {
            return this.trapper.getTarget() != null && this.isWeaponInHand()
                    && !this.trapper.isGrabbing() && !this.trapper.isTrading();
        }

        @Override
        public boolean canContinueToUse() {
            if (this.closeTime > 40) {
                return false;
            }
            return (this.canUse() || !this.trapper.getNavigation().isDone()) && this.isWeaponInHand();
        }

        @Override
        public void start() {
            super.start();
            this.trapper.setAggressive(true);
        }

        @Override
        public void stop() {
            super.stop();
            this.trapper.setAggressive(false);
            this.seeTime = 0;
            this.attackTime = -1;
            this.closeTime = 0;
            this.trapper.stopUsingItem();
        }

        @Override
        public void tick() {
            LivingEntity target = this.trapper.getTarget();
            if (target == null) {
                return;
            }
            double distanceSqr = this.trapper.distanceToSqr(target.getX(), target.getBoundingBox().minY, target.getZ());
            boolean canSee = this.trapper.getSensing().hasLineOfSight(target);
            boolean seeing = this.seeTime > 0;
            if (canSee != seeing) {
                this.seeTime = 0;
                this.closeTime = 0;
            }
            if (canSee) {
                ++this.seeTime;
            } else {
                --this.seeTime;
            }
            if (distanceSqr < MIN_ATTACK_DISTANCE) {
                this.closeTime++;
            } else {
                this.closeTime = 0;
            }
            if (!(distanceSqr > MAX_ATTACK_DISTANCE * MAX_ATTACK_DISTANCE) && this.seeTime >= 20) {
                this.trapper.getNavigation().stop();
                ++this.strafingTime;
            } else {
                this.trapper.getNavigation().moveTo(target, this.moveSpeedAmp);
                this.strafingTime = -1;
            }
            if (this.strafingTime >= 20) {
                if ((double) this.trapper.getRandom().nextFloat() < 0.3D) {
                    this.strafingClockwise = !this.strafingClockwise;
                }
                if ((double) this.trapper.getRandom().nextFloat() < 0.3D) {
                    this.strafingBackwards = !this.strafingBackwards;
                }
                this.strafingTime = 0;
            }
            if (this.strafingTime > -1) {
                double maxSqr = MAX_ATTACK_DISTANCE * MAX_ATTACK_DISTANCE;
                if (distanceSqr > maxSqr * 0.75D) {
                    this.strafingBackwards = false;
                } else if (distanceSqr < maxSqr * 0.25D) {
                    this.strafingBackwards = true;
                }
                this.trapper.getMoveControl().strafe(this.strafingBackwards ? -0.5F : 0.5F,
                        this.strafingClockwise ? 0.5F : -0.5F);
                this.trapper.lookAt(target, 30.0F, 30.0F);
            } else {
                this.trapper.getLookControl().setLookAt(target, 30.0F, 30.0F);
            }
            if (this.trapper.isUsingItem()) {
                if (!canSee && this.seeTime < -60) {
                    this.trapper.stopUsingItem();
                } else if (canSee) {
                    int ticks = this.trapper.getTicksUsingItem();
                    if (ticks >= WEAPON_LOAD_TIME) {
                        this.trapper.stopUsingItem();
                        this.trapper.performRangedAttack(target, BowItem.getPowerForTime(ticks));
                        this.attackTime = ATTACK_COOLDOWN;
                        this.closeTime = 0;
                    }
                }
            } else if (--this.attackTime <= 0 && this.seeTime >= -60) {
                this.trapper.startUsingItem(ProjectileUtil.getWeaponHoldingHand(this.trapper, Items.BOW));
            }
        }
    }

    /** 走到指定徘徊目标（移植自 WanderingTrapper 的 MoveToGoal）。 */
    class MoveToGoal extends Goal {
        private final WanderingTrapperEntity trapper;
        private final double maxDistance;
        private final double speed;

        MoveToGoal(WanderingTrapperEntity trapper, double maxDistance, double speed) {
            this.trapper = trapper;
            this.maxDistance = maxDistance;
            this.speed = speed;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public void stop() {
            this.trapper.setWanderTarget(null);
            this.trapper.getNavigation().stop();
        }

        @Override
        public boolean canUse() {
            BlockPos pos = this.trapper.getWanderTarget();
            return pos != null && this.isBeyondDistance(pos, this.maxDistance) && !this.trapper.isGrabbing();
        }

        @Override
        public void tick() {
            BlockPos pos = this.trapper.getWanderTarget();
            if (pos != null && this.trapper.getNavigation().isDone()) {
                if (this.isBeyondDistance(pos, 10.0D)) {
                    Vec3 direction = new Vec3(pos.getX() - this.trapper.getX(), pos.getY() - this.trapper.getY(),
                            pos.getZ() - this.trapper.getZ()).normalize();
                    Vec3 target = direction.scale(10.0D).add(this.trapper.getX(), this.trapper.getY(), this.trapper.getZ());
                    this.trapper.getNavigation().moveTo(target.x, target.y, target.z, this.speed);
                } else {
                    this.trapper.getNavigation().moveTo(pos.getX(), pos.getY(), pos.getZ(), this.speed);
                }
            }
        }

        private boolean isBeyondDistance(BlockPos pos, double distance) {
            return !pos.closerThan(this.trapper.blockPosition(), distance);
        }
    }
}
