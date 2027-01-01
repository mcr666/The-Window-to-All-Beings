package winbeings.event;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import winbeings.WinBeings;
import winbeings.mind.MindLevel;
import winbeings.mind.MindRequirements;
import winbeings.mind.MindService;
import winbeings.race.RaceService;

@EventBusSubscriber(modid = WinBeings.MODID)
public final class MindEvents {
    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MindService.ensureValid(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MindService.restoreCleanseOnRespawn(player);
            MindService.ensureValid(player);
        }
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MindService.restoreCleanseOnLogout(player);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MindService.sync(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        MindService.tickCleanse(player);
        if (player.tickCount % 20 != 0) {
            return;
        }
        if (player.isSpectator() || player.isDeadOrDying() || !RaceService.isChosen(player)) {
            return;
        }
        MindService.addNatural(player);
        Holder<Biome> biome = player.serverLevel().getBiome(player.blockPosition());
        biome.unwrapKey().ifPresent(key -> MindService.discoverBiome(player, key.location()));
    }

    @SubscribeEvent
    public static void onAdvancement(AdvancementEvent.AdvancementEarnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (event.getAdvancement().value().display().isEmpty()) {
            return;
        }
        MindService.addPoints(player, MindService.ADVANCEMENT_GAIN);
    }

    @SubscribeEvent
    public static void onXpLevelChange(PlayerXpEvent.LevelChange event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (event.getLevels() <= 0) {
            return;
        }
        MindService.addPoints(player, MindService.XP_LEVEL_GAIN * event.getLevels());
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack stack = event.getItemStack();
        BlockState state = event.getLevel().getBlockState(event.getPos());

        MindLevel blockRequirement = MindRequirements.requiredForBlockInteraction(state);
        if (blockRequirement != null && !MindService.permits(player, blockRequirement)) {
            MindService.hint(player, "message.win_beings.mind.blocked");
            if (!stack.isEmpty() && MindService.canUseItem(player, stack)) {
                event.setUseBlock(TriState.FALSE);
                event.setUseItem(TriState.TRUE);
            } else {
                deny(event);
            }
            return;
        }

        if (stack.isEmpty()) {
            return;
        }
        if (MindRequirements.isTool(stack) && !MindService.canUseTool(player, stack)) {
            deny(event);
            MindService.hint(player, "message.win_beings.mind.blocked");
            return;
        }
        if (stack.getItem() instanceof BlockItem && !MindService.permits(player, MindLevel.PRIMAL)) {
            deny(event);
            MindService.hint(player, "message.win_beings.mind.blocked");
            return;
        }
        if (!MindService.canUseItem(player, stack)) {
            deny(event);
            MindService.hint(player, "message.win_beings.mind.blocked");
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (!MindService.canUseItem(player, stack)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            MindService.hint(player, "message.win_beings.mind.blocked");
        }
    }

    @SubscribeEvent
    public static void onUseItemStart(LivingEntityUseItemEvent.Start event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!MindService.canUseItem(player, event.getItem())) {
            event.setCanceled(true);
            MindService.hint(player, "message.win_beings.mind.blocked");
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (isEntityInteractionBlocked(event)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    @SubscribeEvent
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (isEntityInteractionBlocked(event)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    private static boolean isEntityInteractionBlocked(PlayerInteractEvent event) {
        if (event.getLevel().isClientSide()) {
            return false;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return false;
        }
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) {
            return false;
        }
        if (MindService.canUseItem(player, stack)) {
            return false;
        }
        MindService.hint(player, "message.win_beings.mind.blocked");
        return true;
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty() || !MindRequirements.isTool(stack) || MindService.canUseTool(player, stack)) {
            return;
        }
        event.setCanceled(true);
        discardTool(player);
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty() || !MindRequirements.isTool(stack) || MindService.canUseTool(player, stack)) {
            return;
        }
        event.setCanceled(true);
        discardTool(player);
    }

    private static void discardTool(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            return;
        }
        ItemStack dropped = stack.copy();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        ItemEntity item = new ItemEntity(player.level(), player.getX(), player.getEyeY() - 0.3D, player.getZ(), dropped);
        item.setDeltaMovement(player.getLookAngle().scale(0.3D).add(0.0D, 0.1D, 0.0D));
        item.setDefaultPickUpDelay();
        player.level().addFreshEntity(item);
        player.inventoryMenu.broadcastChanges();
        MindService.hint(player, "message.win_beings.mind.blocked");
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (!stack.isEmpty() && MindRequirements.isTool(stack) && !MindService.canUseTool(player, stack)) {
            event.setNewSpeed(Math.min(event.getNewSpeed(), 1.0F));
        }
    }

    private static void deny(PlayerInteractEvent.RightClickBlock event) {
        event.setUseBlock(TriState.FALSE);
        event.setUseItem(TriState.FALSE);
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
    }

    private MindEvents() {
    }
}
