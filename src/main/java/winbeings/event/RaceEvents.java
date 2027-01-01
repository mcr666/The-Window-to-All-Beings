package winbeings.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import winbeings.WinBeings;
import winbeings.appearance.AppearanceService;
import winbeings.race.ArmorRules;
import winbeings.race.RaceService;
import winbeings.review.ReviewNotifier;

@EventBusSubscriber(modid = WinBeings.MODID)
public final class RaceEvents {
    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        RaceService.applyAttributes(player);
        player.refreshDimensions();
        RaceService.syncAll(player);
        AppearanceService.syncAll(player);
        ReviewNotifier.capture(player);
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        RaceService.applyAttributes(player);
        player.refreshDimensions();
        RaceService.syncAll(player);
        AppearanceService.syncAll(player);
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        player.refreshDimensions();
        RaceService.syncAll(player);
        AppearanceService.syncAll(player);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onPlayerClone(PlayerEvent.Clone event) {
        event.getEntity().refreshDimensions();
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer)) {
            return;
        }
        // 切换种族或登录时属性可能尚未应用，保证修饰符存在
        if (RaceService.getRace(player) != null) {
            RaceService.applyAttributesIfMissing(player);
        }
        // 兽形强制卸下头盔以外的盔甲（种族切换、化形结束、读档等场景兜底）
        ArmorRules.enforce(player);
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (shouldBlockNpcInteraction(event.getEntity(), event.getTarget())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    @SubscribeEvent
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (shouldBlockNpcInteraction(event.getEntity(), event.getTarget())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    private static boolean shouldBlockNpcInteraction(Player player, Entity target) {
        if (!RaceService.isNonHuman(player)) {
            return false;
        }
        return target instanceof Villager || target instanceof AbstractVillager || target instanceof IronGolem;
    }

    private RaceEvents() {
    }
}
