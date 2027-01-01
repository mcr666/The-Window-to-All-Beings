package winbeings.event;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import winbeings.WinBeings;
import winbeings.block.BearTrapBlock;

/**
 * 捕兽夹对玩家的限制：兽形玩家被困时固定在捕兽夹位置，无法移动与攻击；
 * 若被困在诅咒捕兽夹中，额外无法破坏/放置方块、无法使用灵力，并被施加失明效果。
 * （由 {@link winbeings.block.BearTrapBlockEntity} 调用）
 */
@EventBusSubscriber(modid = WinBeings.MODID)
public final class BearTrapEvents {

    private record TrapInfo(BlockPos pos, boolean cursed) {
    }

    /** 被困玩家 -> 困住其的捕兽夹位置与类型（仅服务端）。 */
    private static final Map<UUID, TrapInfo> TRAPPED_PLAYERS = new ConcurrentHashMap<>();

    private BearTrapEvents() {
    }

    /** 注册被困玩家。 */
    public static void trapPlayer(Player player, BlockPos trapPos, ServerLevel level, boolean cursed) {
        TRAPPED_PLAYERS.put(player.getUUID(), new TrapInfo(trapPos.immutable(), cursed));
    }

    /** 解除玩家被困状态。 */
    public static void releasePlayer(Player player) {
        TRAPPED_PLAYERS.remove(player.getUUID());
    }

    public static boolean isTrapped(Player player) {
        return TRAPPED_PLAYERS.containsKey(player.getUUID());
    }

    /** 被困且非创造/旁观（创造与旁观只受移动限制）。 */
    private static boolean isRestricted(Player player) {
        return !player.isCreative() && !player.isSpectator() && isTrapped(player);
    }

    /** 被困在诅咒捕兽夹中且非创造/旁观：限制破坏、放置与灵力使用。 */
    public static boolean isCursedRestricted(Player player) {
        if (player.isCreative() || player.isSpectator()) {
            return false;
        }
        TrapInfo info = TRAPPED_PLAYERS.get(player.getUUID());
        return info != null && info.cursed();
    }

    /** 灵力使用是否被封锁（诅咒捕兽夹）。 */
    public static boolean isSpiritRestricted(Player player) {
        return isCursedRestricted(player);
    }

    /** 每 tick 将被困玩家拉回捕兽夹中心并清空移动，实现"无法移动"；诅咒夹额外施加失明。 */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        TrapInfo info = TRAPPED_PLAYERS.get(player.getUUID());
        if (info == null) {
            return;
        }
        BlockPos trapPos = info.pos();

        // 捕兽夹已不在原位时解除困住
        BlockState state = player.level().getBlockState(trapPos);
        if (!(state.getBlock() instanceof BearTrapBlock trap)) {
            TRAPPED_PLAYERS.remove(player.getUUID());
            return;
        }
        // 方块被替换为其他类型的捕兽夹时同步诅咒标记
        if (trap.isCursed() != info.cursed()) {
            info = new TrapInfo(trapPos, trap.isCursed());
            TRAPPED_PLAYERS.put(player.getUUID(), info);
        }

        double targetX = trapPos.getX() + 0.5D;
        double targetY = trapPos.getY();
        double targetZ = trapPos.getZ() + 0.5D;
        player.setDeltaMovement(Vec3.ZERO);
        if (player.getX() != targetX || player.getY() != targetY || player.getZ() != targetZ) {
            player.teleportTo(targetX, targetY, targetZ);
        }

        if (info.cursed() && !player.isCreative() && !player.isSpectator()) {
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false, true));
        }
    }

    /** 被困玩家无法攻击（创造/旁观不受限）。 */
    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (isRestricted(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    /** 仅诅咒捕兽夹封锁破坏方块。 */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (isCursedRestricted(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    /** 仅诅咒捕兽夹封锁放置方块。 */
    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof Player player && isCursedRestricted(player)) {
            event.setCanceled(true);
        }
    }
}
