package winbeings.taming;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import winbeings.item.CollarEquipment;
import winbeings.registry.WBAttachments;

/**
 * 驯服项圈拴绳逻辑：被其他玩家用拴绳牵走、拉到身边、拴在栅栏/固定位置，以及被拴住时的行为限制。
 */
public final class TamingLeashService {
    private static final double SLACK_DISTANCE = 6.0D;
    private static final double BREAK_DISTANCE = 9.0D;
    private static final double TIE_RADIUS = 7.0D;

    private TamingLeashService() {
    }

    public static boolean isLeashed(Player player) {
        return player.getData(WBAttachments.TAMING_LEASH.get()).isLeashed();
    }

    /**
     * 只要被拴住且佩戴驯服项圈（无论拴住来源是项圈还是 /wab lock），生存模式下就禁止挖掘、放置方块与攻击；
     * 佩戴其他项圈或未佩戴项圈时不限制操作；创造/旁观仅受移动牵引限制。
     */
    public static boolean restricted(Player player) {
        TamingLeashData data = player.getData(WBAttachments.TAMING_LEASH.get());
        return !player.isCreative() && !player.isSpectator()
                && CollarEquipment.isTamingWorn(player) && data.isLeashed();
    }

    public static void attachToPlayer(Player wearer, Player holder) {
        setData(wearer, new TamingLeashData(holder.getId(), Optional.of(holder.getUUID()), Optional.empty(), true));
    }

    public static void attachToKnot(Player wearer, LeashFenceKnotEntity knot) {
        setData(wearer, new TamingLeashData(knot.getId(), Optional.empty(), Optional.of(knot.blockPosition()), true));
    }

    /** 被任意实体（如流浪猎人）用驯服项圈拴住：限制交互。 */
    public static void attachToEntity(Player wearer, Entity holder) {
        setData(wearer, new TamingLeashData(holder.getId(), Optional.of(holder.getUUID()), Optional.empty(), true));
    }

    /** /wab lock 指令：拴到实体（玩家或生物），不限制交互。 */
    public static void attachByCommand(Player wearer, Entity holder) {
        setData(wearer, new TamingLeashData(holder.getId(), Optional.of(holder.getUUID()), Optional.empty(), false));
    }

    /** /wab lock 指令：拴到位置，不限制交互；若该位置是栅栏则使用栅栏结，否则使用固定锚点。 */
    public static void attachToPositionByCommand(Player wearer, BlockPos pos) {
        LeashFenceKnotEntity knot = null;
        if (wearer.level().getBlockState(pos).is(BlockTags.FENCES)) {
            knot = LeashFenceKnotEntity.getOrCreateKnot(wearer.level(), pos);
        }
        setData(wearer, new TamingLeashData(knot == null ? 0 : knot.getId(), Optional.empty(), Optional.of(pos), false));
    }

    /** /wab lock 指令：把玩家或生物拴到实体（不限制交互）。 */
    public static boolean lockToEntity(Entity target, Entity holder) {
        if (target == holder || target.level() != holder.level()) {
            return false;
        }
        if (target instanceof Player player) {
            attachByCommand(player, holder);
            return true;
        }
        if (target instanceof Leashable leashable) {
            leashable.setLeashedTo(holder, true);
            return leashable.isLeashed();
        }
        return false;
    }

    /** /wab lock 指令：把玩家或生物拴到位置（玩家可用任意锚点，生物需要栅栏）。 */
    public static boolean lockToPosition(Entity target, BlockPos pos) {
        if (target instanceof Player player) {
            attachToPositionByCommand(player, pos);
            return true;
        }
        if (target instanceof Leashable leashable) {
            if (!target.level().getBlockState(pos).is(BlockTags.FENCES)) {
                return false;
            }
            LeashFenceKnotEntity knot = LeashFenceKnotEntity.getOrCreateKnot(target.level(), pos);
            leashable.setLeashedTo(knot, true);
            return leashable.isLeashed();
        }
        return false;
    }

    public static void detach(Player wearer, boolean dropLead) {
        TamingLeashData data = wearer.getData(WBAttachments.TAMING_LEASH.get());
        if (!data.isLeashed()) {
            return;
        }
        setData(wearer, TamingLeashData.EMPTY);
        if (dropLead && !wearer.level().isClientSide()) {
            wearer.drop(new ItemStack(Items.LEAD), false);
        }
    }

    /** 持有者右键栅栏时，把其牵着的玩家一起拴到栅栏结上。 */
    public static boolean tieNearbyToFence(Player holder, BlockPos pos) {
        if (holder.level().isClientSide()) {
            return false;
        }
        AABB area = new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1)
                .inflate(TIE_RADIUS);
        List<Player> targets = holder.level().getEntitiesOfClass(Player.class, area,
                player -> player != holder && isLeashedTo(player, holder));
        if (targets.isEmpty()) {
            return false;
        }
        LeashFenceKnotEntity knot = LeashFenceKnotEntity.getOrCreateKnot(holder.level(), pos);
        for (Player target : targets) {
            attachToKnot(target, knot);
        }
        knot.playPlacementSound();
        return true;
    }

    public static boolean releaseFromKnot(LeashFenceKnotEntity knot, boolean dropLead) {
        List<Player> tied = knot.level().getEntitiesOfClass(Player.class, knot.getBoundingBox().inflate(16.0D),
                player -> player.getData(WBAttachments.TAMING_LEASH.get()).holderEntityId() == knot.getId());
        if (tied.isEmpty()) {
            return false;
        }
        boolean anyRestrictive = false;
        for (Player player : tied) {
            anyRestrictive |= player.getData(WBAttachments.TAMING_LEASH.get()).restrictive();
            detach(player, false);
        }
        if (dropLead && anyRestrictive && !knot.level().isClientSide()) {
            net.minecraft.world.Containers.dropItemStack(knot.level(), knot.getX(), knot.getY(), knot.getZ(),
                    new ItemStack(Items.LEAD));
        }
        return true;
    }

    public static void tick(Player player) {
        if (player.level().isClientSide()) {
            return;
        }
        TamingLeashData data = player.getData(WBAttachments.TAMING_LEASH.get());
        if (!data.isLeashed()) {
            return;
        }
        if (!player.isAlive() || player.isSpectator()) {
            detach(player, data.restrictive());
            return;
        }
        if (data.restrictive() && !CollarEquipment.isCollarWorn(player)) {
            detach(player, true);
            return;
        }
        Vec3 anchor = resolveAnchor(player, data);
        if (anchor == null) {
            return;
        }
        double distance = anchor.distanceTo(player.position());
        if (distance > BREAK_DISTANCE) {
            // 绳子拉直时把被拴者限制在最大长度内，而不是直接断开
            Vec3 clamped = anchor.add(player.position().subtract(anchor).scale(BREAK_DISTANCE / distance));
            if (player instanceof ServerPlayer serverPlayer && player.level() instanceof ServerLevel serverLevel) {
                serverPlayer.teleportTo(serverLevel, clamped.x, clamped.y, clamped.z,
                        serverPlayer.getYRot(), serverPlayer.getXRot());
            } else {
                player.setPos(clamped.x, clamped.y, clamped.z);
            }
            distance = BREAK_DISTANCE;
        }
        if (distance > SLACK_DISTANCE) {
            Vec3 delta = anchor.subtract(player.position());
            Vec3 direction = delta.normalize();
            double x = Math.copySign(direction.x * direction.x * 0.4D, direction.x);
            double y = player.isInWater() || player.isInLava() ? 0.0D
                    : Math.copySign(direction.y * direction.y * 0.4D, direction.y);
            double z = Math.copySign(direction.z * direction.z * 0.4D, direction.z);
            player.addDeltaMovement(new Vec3(x, y, z));
            player.hasImpulse = true;
            // 服务端玩家需要标记 hurtMarked 才会把拉拽速度同步给客户端
            player.hurtMarked = true;
            player.resetFallDistance();
        }
    }

    private static Vec3 resolveAnchor(Player wearer, TamingLeashData data) {
        if (data.holderUuid().isPresent()) {
            if (wearer.level() instanceof ServerLevel serverLevel) {
                Entity holder = serverLevel.getEntity(data.holderUuid().get());
                if (holder == null) {
                    return null;
                }
                if (!holder.isAlive() || holder.level() != wearer.level()) {
                    detach(wearer, data.restrictive());
                    return null;
                }
                if (data.holderEntityId() != holder.getId()) {
                    setData(wearer, new TamingLeashData(holder.getId(), data.holderUuid(), Optional.empty(),
                            data.restrictive()));
                }
                return holder.position();
            }
            return null;
        }
        if (data.anchorPos().isPresent()) {
            BlockPos pos = data.anchorPos().get();
            if (wearer.level().getBlockState(pos).is(BlockTags.FENCES)) {
                LeashFenceKnotEntity knot = LeashFenceKnotEntity.getOrCreateKnot(wearer.level(), pos);
                if (data.holderEntityId() != knot.getId()) {
                    setData(wearer, new TamingLeashData(knot.getId(), Optional.empty(), Optional.of(pos),
                            data.restrictive()));
                }
                return knot.position();
            }
            // 指令拴到非栅栏位置：作为固定锚点；若是栅栏被破坏则解除
            if (data.holderEntityId() != 0) {
                detach(wearer, data.restrictive());
                return null;
            }
            return Vec3.atCenterOf(pos);
        }
        return null;
    }

    private static boolean isLeashedTo(Player wearer, Player holder) {
        TamingLeashData data = wearer.getData(WBAttachments.TAMING_LEASH.get());
        return data.holderEntityId() == holder.getId()
                || data.holderUuid().map(uuid -> uuid.equals(holder.getUUID())).orElse(false);
    }

    private static void setData(Player player, TamingLeashData data) {
        player.setData(WBAttachments.TAMING_LEASH.get(), data);
        player.syncData(WBAttachments.TAMING_LEASH.get());
    }
}
