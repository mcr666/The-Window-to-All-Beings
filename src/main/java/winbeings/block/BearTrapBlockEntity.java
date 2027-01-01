package winbeings.block;

import java.util.EnumSet;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import winbeings.event.BearTrapEvents;
import winbeings.registry.WBBlocks;

/**
 * 捕兽夹方块实体（移植自 Trapcraft 的 BearTrapTileEntity）：
 * 困住触发它的非人类生物（含兽形玩家），每 2 秒造成 1 点伤害。
 */
public class BearTrapBlockEntity extends BlockEntity {

    /** 伤害间隔：每 2 秒（40 tick）1 点伤害。 */
    private static final int DAMAGE_INTERVAL_TICKS = 40;

    @Nullable
    private LivingEntity trapped;
    private Goal doNothingGoal;
    @Nullable
    private UUID trappedId;
    private int nextDamageTick;

    public BearTrapBlockEntity(BlockPos pos, BlockState state) {
        super(WBBlocks.BEAR_TRAP_BE.get(), pos, state);
    }

    public static void tick(Level level, BlockPos blockPos, BlockState blockState, BearTrapBlockEntity blockEntity) {
        LivingEntity trapped = blockEntity.getTrappedEntity();
        if (level.isClientSide || trapped == null) {
            return;
        }

        // 被困实体已逃出（方块边界）或死亡时解除困住
        if (!trapped.getBoundingBox().intersects(new AABB(blockPos)) || !trapped.isAlive()) {
            blockEntity.setTrappedEntity(null);
            return;
        }

        if (blockEntity.nextDamageTick > 0) {
            blockEntity.nextDamageTick--;
        } else {
            trapped.hurt(level.damageSources().thorns(trapped), 1.0F);
            blockEntity.nextDamageTick = DAMAGE_INTERVAL_TICKS;
        }
    }

    @Override
    protected void loadAdditional(CompoundTag nbt, HolderLookup.Provider registries) {
        super.loadAdditional(nbt, registries);
        if (nbt.hasUUID("trapped_entity")) {
            this.trappedId = nbt.getUUID("trapped_entity");
        }
    }

    @Override
    protected void saveAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        super.saveAdditional(compound, registries);
        if (this.trapped != null && this.trapped.isAlive()) {
            compound.putUUID("trapped_entity", this.trapped.getUUID());
        }
    }

    /** 设置被困实体；生物实体通过空转 AI 目标禁止移动，玩家通过 BearTrapEvents 限制行为。 */
    public boolean setTrappedEntity(@Nullable LivingEntity livingEntity) {
        if (this.trapped != null && livingEntity != null) {
            return false;
        }

        if (livingEntity == null) {
            if (this.trapped instanceof Mob mob && this.doNothingGoal != null) {
                mob.goalSelector.removeGoal(this.doNothingGoal);
            }
            if (this.trapped instanceof Player player) {
                BearTrapEvents.releasePlayer(player);
            }
            this.trappedId = null;
            this.doNothingGoal = null;
            this.nextDamageTick = 0;
        } else {
            if (livingEntity instanceof Mob mob) {
                mob.goalSelector.getAvailableGoals().stream().filter(WrappedGoal::isRunning).forEach(WrappedGoal::stop);
                mob.goalSelector.addGoal(0, this.doNothingGoal = new DoNothingGoal(mob, this));
            } else if (livingEntity instanceof Player player && player.level() instanceof ServerLevel serverLevel) {
                boolean cursed = this.getBlockState().getBlock() instanceof BearTrapBlock trap && trap.isCursed();
                BearTrapEvents.trapPlayer(player, this.getBlockPos(), serverLevel, cursed);
            }
        }

        this.trapped = livingEntity;
        return true;
    }

    @Nullable
    public LivingEntity getTrappedEntity() {
        if (this.trappedId != null && this.level instanceof ServerLevel serverLevel) {
            Entity entity = serverLevel.getEntity(this.trappedId);
            this.trappedId = null;
            if (entity instanceof LivingEntity living) {
                this.setTrappedEntity(living);
            }
        }
        return this.trapped;
    }

    public boolean hasTrappedEntity() {
        return this.getTrappedEntity() != null;
    }

    public boolean isEntityTrapped(LivingEntity trappedEntity) {
        return this.getTrappedEntity() == trappedEntity;
    }

    /** 困住期间禁止生物移动与跳跃的空转目标（移植自 Trapcraft）。 */
    class DoNothingGoal extends Goal {
        private final Mob trappedEntity;
        private final BearTrapBlockEntity trap;

        DoNothingGoal(Mob trappedEntity, BearTrapBlockEntity trap) {
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP));
            this.trappedEntity = trappedEntity;
            this.trap = trap;
        }

        @Override
        public boolean canUse() {
            return this.trap.isEntityTrapped(this.trappedEntity);
        }
    }
}
