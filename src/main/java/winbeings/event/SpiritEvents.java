package winbeings.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import winbeings.WinBeings;
import winbeings.race.InventoryRules;
import winbeings.race.RaceService;
import winbeings.registry.WBMobEffects;
import winbeings.spirit.SpiritService;
import winbeings.spirit.SpiritStage;
import winbeings.spirit.SpiritMana;

@EventBusSubscriber(modid = WinBeings.MODID)
public final class SpiritEvents {
    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SpiritService.ensureValid(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SpiritService.applyStageEffects(player);
            SpiritService.syncAll(player);
            SpiritMana.sync(player);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SpiritService.syncAll(player);
            SpiritMana.sync(player);
        }
    }

    /** 死亡时将非人类已解锁的背包空间（灵质空间）物品转移到重生后的玩家身上。 */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) {
            return;
        }
        if (!(event.getOriginal() instanceof ServerPlayer original)
                || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!RaceService.isNonHuman(original)) {
            return;
        }
        if (original.isSpectator()
                || original.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            return;
        }
        int keep = InventoryRules.keptOnDeathBackpackSlots(original);
        for (int i = 0; i < keep; i++) {
            int slot = InventoryRules.BACKPACK_FIRST_SLOT + i;
            ItemStack stack = original.getInventory().getItem(slot);
            if (!stack.isEmpty()) {
                player.getInventory().setItem(slot, stack.copy());
                original.getInventory().setItem(slot, ItemStack.EMPTY);
            }
        }
    }

    /** 平凡修为的人类首次获得“修炼”状态时，晋升为初心。 */
    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!event.getEffectInstance().is(WBMobEffects.CULTIVATION)) {
            return;
        }
        if (RaceService.isNonHuman(player)) {
            return;
        }
        if (SpiritService.getStage(player) != SpiritStage.MORTAL) {
            return;
        }
        SpiritService.setStage(player, SpiritStage.BEGINNER, 1);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        SpiritMana.tickRegen(player);
        if (player.tickCount % 20 != 0) {
            return;
        }
        SpiritService.tickCultivation(player);
    }

    private SpiritEvents() {
    }
}
