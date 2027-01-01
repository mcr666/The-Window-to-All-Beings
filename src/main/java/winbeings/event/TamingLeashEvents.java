package winbeings.event;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import winbeings.WinBeings;
import winbeings.entity.WanderingTrapperEntity;
import winbeings.item.CollarEquipment;
import winbeings.registry.WBAttachments;
import winbeings.taming.TamingLeashData;
import winbeings.taming.TamingLeashService;

/**
 * 驯服项圈：拴绳牵引交互、栅栏拴系，以及被拴住时的挖掘/放置/攻击拦截。
 */
@EventBusSubscriber(modid = WinBeings.MODID)
public final class TamingLeashEvents {
    private static final Map<UUID, Integer> LAST_HANDLED_TICK = new ConcurrentHashMap<>();

    private TamingLeashEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            TamingLeashService.tick(player);
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (handleEntityInteract(event.getEntity(), event.getLevel().isClientSide(), event.isCanceled(),
                event.getTarget(), event.getItemStack())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (handleEntityInteract(event.getEntity(), event.getLevel().isClientSide(), event.isCanceled(),
                event.getTarget(), event.getItemStack())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    private static boolean handleEntityInteract(Player actorEntity, boolean clientSide, boolean canceled,
                                                Entity target, ItemStack stack) {
        if (clientSide || canceled || !(actorEntity instanceof ServerPlayer actor)) {
            return false;
        }
        Integer lastTick = LAST_HANDLED_TICK.get(actor.getUUID());
        if (lastTick != null && lastTick == actor.tickCount) {
            return false;
        }
        if (!processEntityInteract(actor, target, stack)) {
            return false;
        }
        LAST_HANDLED_TICK.put(actor.getUUID(), actor.tickCount);
        return true;
    }

    private static boolean processEntityInteract(ServerPlayer actor, Entity target, ItemStack stack) {
        if (target instanceof Player wearer) {
            TamingLeashData data = wearer.getData(WBAttachments.TAMING_LEASH.get());
            boolean heldByActor = data.holderEntityId() == actor.getId()
                    || data.holderUuid().map(uuid -> uuid.equals(actor.getUUID())).orElse(false);
            if (heldByActor) {
                TamingLeashService.detach(wearer, !actor.isCreative());
                return true;
            }
            if (!data.restrictive() && data.holderUuid().isEmpty() && data.anchorPos().isPresent()
                    && stack.isEmpty()) {
                TamingLeashService.detach(wearer, false);
                return true;
            }
            if (stack.is(Items.LEAD) && !data.isLeashed() && wearer != actor
                    && wearer.isAlive() && !wearer.isSpectator() && !wearer.isPassenger()
                    && CollarEquipment.isCollarWorn(wearer)) {
                TamingLeashService.attachToPlayer(wearer, actor);
                if (!actor.isCreative()) {
                    stack.shrink(1);
                }
                return true;
            }
            return false;
        }
        if (target instanceof LeashFenceKnotEntity knot) {
            return TamingLeashService.releaseFromKnot(knot, !actor.isCreative());
        }
        return false;
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide() || event.isCanceled()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer actor)) {
            return;
        }
        BlockState state = event.getLevel().getBlockState(event.getPos());
        if (state.is(BlockTags.FENCES) && TamingLeashService.tieNearbyToFence(actor, event.getPos())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (denyRestrained(player)) {
            event.setCanceled(true);
            return;
        }
        // 驯服项圈佩戴者只能攻击敌对生物（不含流浪猎人）
        if (!player.isCreative() && !player.isSpectator()
                && CollarEquipment.isTamingWorn(player)
                && !isHostileTarget(event.getTarget())) {
            player.displayClientMessage(
                    Component.translatable("message.win_beings.taming_collar.attack_restricted"), true);
            event.setCanceled(true);
        }
    }

    private static boolean isHostileTarget(Entity target) {
        if (target instanceof WanderingTrapperEntity) {
            return false;
        }
        return target instanceof Enemy;
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getLevel().isClientSide() || event.isCanceled()) {
            return;
        }
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) {
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player && denyRestrained(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBreakBlock(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && denyRestrained(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlaceBlock(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && denyRestrained(player)) {
            event.setCanceled(true);
        }
    }

    private static boolean denyRestrained(ServerPlayer player) {
        if (!TamingLeashService.restricted(player)) {
            return false;
        }
        player.displayClientMessage(Component.translatable("message.win_beings.taming_collar.restrained"), true);
        return true;
    }
}
