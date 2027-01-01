package winbeings.entity;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import winbeings.registry.WBEntities;
import winbeings.spirit.SpiritService;

/**
 * 灵：类似原版经验球的漂浮实体，拾取后增加玩家的修为。
 */
public class SpiritEntity extends Entity {
    private static final int LIFETIME = 6000;
    private static final int ENTITY_SCAN_PERIOD = 20;
    private static final int MAX_FOLLOW_DIST = 8;
    private static final int GROUPS_PER_AREA = 40;
    private static final EntityDataAccessor<Integer> DATA_VALUE =
            SynchedEntityData.defineId(SpiritEntity.class, EntityDataSerializers.INT);

    private int age;
    private int health = 5;
    private int count = 1;
    private Player followingPlayer;

    public SpiritEntity(Level level, double x, double y, double z, int value) {
        this(WBEntities.SPIRIT.get(), level);
        this.setPos(x, y, z);
        this.setYRot((float) (this.random.nextDouble() * 360.0));
        this.setDeltaMovement(
                (this.random.nextDouble() * 0.2F - 0.1F) * 2.0,
                this.random.nextDouble() * 0.2 * 2.0,
                (this.random.nextDouble() * 0.2F - 0.1F) * 2.0);
        this.setValue(value);
    }

    public SpiritEntity(EntityType<? extends SpiritEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected Entity.MovementEmission getMovementEmission() {
        return Entity.MovementEmission.NONE;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_VALUE, 1);
    }

    @Override
    protected double getDefaultGravity() {
        return 0.03;
    }

    public int getValue() {
        return this.entityData.get(DATA_VALUE);
    }

    public void setValue(int value) {
        this.entityData.set(DATA_VALUE, value);
    }

    @Override
    public void tick() {
        super.tick();
        this.xo = this.getX();
        this.yo = this.getY();
        this.zo = this.getZ();
        if (this.isEyeInFluid(FluidTags.WATER)) {
            this.setUnderwaterMovement();
        } else {
            this.applyGravity();
        }

        if (this.level().getFluidState(this.blockPosition()).is(FluidTags.LAVA)) {
            this.setDeltaMovement(
                    (double) ((this.random.nextFloat() - this.random.nextFloat()) * 0.2F),
                    0.2F,
                    (double) ((this.random.nextFloat() - this.random.nextFloat()) * 0.2F));
        }

        if (!this.level().noCollision(this.getBoundingBox())) {
            this.moveTowardsClosestSpace(this.getX(),
                    (this.getBoundingBox().minY + this.getBoundingBox().maxY) / 2.0, this.getZ());
        }

        if (this.tickCount % ENTITY_SCAN_PERIOD == 1) {
            this.scanForEntities();
        }

        if (this.followingPlayer != null
                && (this.followingPlayer.isSpectator() || this.followingPlayer.isDeadOrDying())) {
            this.followingPlayer = null;
        }

        if (this.followingPlayer != null) {
            Vec3 vec3 = new Vec3(
                    this.followingPlayer.getX() - this.getX(),
                    this.followingPlayer.getY() + (double) this.followingPlayer.getEyeHeight() / 2.0 - this.getY(),
                    this.followingPlayer.getZ() - this.getZ());
            double d0 = vec3.lengthSqr();
            if (d0 < (double) (MAX_FOLLOW_DIST * MAX_FOLLOW_DIST)) {
                double d1 = 1.0 - Math.sqrt(d0) / (double) MAX_FOLLOW_DIST;
                this.setDeltaMovement(this.getDeltaMovement().add(vec3.normalize().scale(d1 * d1 * 0.1)));
            }
        }

        this.move(MoverType.SELF, this.getDeltaMovement());
        float f = 0.98F;
        if (this.onGround()) {
            f = this.level().getBlockState(this.getBlockPosBelowThatAffectsMyMovement()).getBlock().getFriction()
                    * 0.98F;
        }

        this.setDeltaMovement(this.getDeltaMovement().multiply((double) f, 0.98, (double) f));
        if (this.onGround()) {
            this.setDeltaMovement(this.getDeltaMovement().multiply(1.0, -0.9, 1.0));
        }

        this.age++;
        if (this.age >= LIFETIME) {
            this.discard();
        }
    }

    @Override
    public BlockPos getBlockPosBelowThatAffectsMyMovement() {
        return this.getOnPos(0.999999F);
    }

    private void scanForEntities() {
        if (this.followingPlayer == null || this.followingPlayer.distanceToSqr(this) > 64.0) {
            this.followingPlayer = this.level().getNearestPlayer(this, MAX_FOLLOW_DIST);
        }

        if (this.level() instanceof ServerLevel) {
            for (SpiritEntity other : this.level()
                    .getEntities(EntityTypeTest.forClass(SpiritEntity.class), this.getBoundingBox().inflate(0.5),
                            this::canMerge)) {
                this.merge(other);
            }
        }
    }

    /** 在指定位置生成一批灵（数值按与原版经验球相同的档位拆分并尝试合并）。 */
    public static void award(ServerLevel level, Vec3 pos, int amount) {
        while (amount > 0) {
            int split = splitValue(amount);
            amount -= split;
            if (!tryMergeToExisting(level, pos, split)) {
                level.addFreshEntity(new SpiritEntity(level, pos.x(), pos.y(), pos.z(), split));
            }
        }
    }

    private static boolean tryMergeToExisting(ServerLevel level, Vec3 pos, int value) {
        AABB aabb = AABB.ofSize(pos, 1.0, 1.0, 1.0);
        int group = level.getRandom().nextInt(GROUPS_PER_AREA);
        List<SpiritEntity> list = level.getEntities(EntityTypeTest.forClass(SpiritEntity.class), aabb,
                orb -> canMerge(orb, group, value));
        if (!list.isEmpty()) {
            SpiritEntity existing = list.get(0);
            existing.count++;
            existing.age = 0;
            return true;
        }
        return false;
    }

    private boolean canMerge(SpiritEntity other) {
        return other != this && canMerge(other, this.getId(), this.getValue());
    }

    private static boolean canMerge(SpiritEntity other, int id, int value) {
        return !other.isRemoved() && (other.getId() - id) % GROUPS_PER_AREA == 0 && other.getValue() == value;
    }

    private void merge(SpiritEntity other) {
        this.count += other.count;
        this.age = Math.min(this.age, other.age);
        other.discard();
    }

    private void setUnderwaterMovement() {
        Vec3 vec3 = this.getDeltaMovement();
        this.setDeltaMovement(vec3.x * 0.99F, Math.min(vec3.y + 5.0E-4F, 0.06F), vec3.z * 0.99F);
    }

    @Override
    protected void doWaterSplashEffect() {
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.isInvulnerableTo(source)) {
            return false;
        } else if (this.level().isClientSide) {
            return true;
        } else {
            this.markHurt();
            this.health = (int) ((float) this.health - amount);
            if (this.health <= 0) {
                this.discard();
            }
            return true;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        tag.putShort("Health", (short) this.health);
        tag.putShort("Age", (short) this.age);
        tag.putInt("Value", this.getValue());
        tag.putInt("Count", this.count);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        this.health = tag.getShort("Health");
        this.age = tag.getShort("Age");
        this.setValue(tag.getInt("Value"));
        this.count = Math.max(tag.getInt("Count"), 1);
    }

    @Override
    public void playerTouch(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (player.takeXpDelay != 0) {
            return;
        }
        if (!SpiritService.addCultivation(serverPlayer, this.getValue())) {
            return;
        }
        player.takeXpDelay = 2;
        serverPlayer.level().playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.1F,
                (serverPlayer.getRandom().nextFloat() - serverPlayer.getRandom().nextFloat()) * 0.35F + 0.9F);
        this.count--;
        if (this.count == 0) {
            this.discard();
        }
    }

    /** 按数值区间返回对应贴图帧序号（0~10，与原版经验球一致）。 */
    public int getIcon() {
        int value = this.getValue();
        if (value >= 2477) {
            return 10;
        } else if (value >= 1237) {
            return 9;
        } else if (value >= 617) {
            return 8;
        } else if (value >= 307) {
            return 7;
        } else if (value >= 149) {
            return 6;
        } else if (value >= 73) {
            return 5;
        } else if (value >= 37) {
            return 4;
        } else if (value >= 17) {
            return 3;
        } else if (value >= 7) {
            return 2;
        } else {
            return value >= 3 ? 1 : 0;
        }
    }

    public static int splitValue(int amount) {
        if (amount >= 2477) {
            return 2477;
        } else if (amount >= 1237) {
            return 1237;
        } else if (amount >= 617) {
            return 617;
        } else if (amount >= 307) {
            return 307;
        } else if (amount >= 149) {
            return 149;
        } else if (amount >= 73) {
            return 73;
        } else if (amount >= 37) {
            return 37;
        } else if (amount >= 17) {
            return 17;
        } else if (amount >= 7) {
            return 7;
        } else {
            return amount >= 3 ? 3 : 1;
        }
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public SoundSource getSoundSource() {
        return SoundSource.AMBIENT;
    }
}
