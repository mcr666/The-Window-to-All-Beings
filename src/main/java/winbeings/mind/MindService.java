package winbeings.mind;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import winbeings.WinBeings;
import winbeings.ability.AbilityService;
import winbeings.item.CollarEquipment;
import winbeings.network.SyncMindPayload;
import winbeings.race.Race;
import winbeings.race.RaceService;
import winbeings.registry.WBAttachments;
import winbeings.registry.WBItems;
import winbeings.review.ReviewNotifier;
import winbeings.spirit.SpiritService;

/**
 * 智力服务：点数读写、自然增长、行为增减、阶段权限与同步。
 */
public final class MindService {
    public static final TagKey<Item> RAW_MEAT = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "diet/raw_meat"));
    public static final TagKey<Item> COOKED_MEAT = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "diet/cooked_meat"));

    /** 自然增长：每秒 +0.05 点（以 0.01 点为单位即每秒 +5）。 */
    public static final int NATURAL_GAIN_PER_SECOND = 5;
    /** 野性项圈：自然智力改为每秒 -0.1 点（以 0.01 点为单位即每秒 -10）。 */
    public static final int FERALIZING_DRAIN_PER_SECOND = 10;
    public static final int BIOME_GAIN = 10 * MindData.SCALE;
    public static final int ADVANCEMENT_GAIN = 5 * MindData.SCALE;
    public static final int XP_LEVEL_GAIN = 5 * MindData.SCALE;
    public static final int RAW_MEAT_LOSS = -1 * MindData.SCALE;
    public static final int COOKED_MEAT_GAIN = 1 * MindData.SCALE;

    private static final long HINT_COOLDOWN_TICKS = 40L;

    private static final Map<Integer, Integer> CLIENT_POINTS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> HINT_TIMES = new ConcurrentHashMap<>();
    /** 被“清洗”的玩家：截止时间与原智力点数，到期或离线/重生时恢复。 */
    private static final Map<UUID, CleanseState> CLEANSES = new ConcurrentHashMap<>();

    private record CleanseState(long until, int originalPoints) {
    }

    private MindService() {
    }

    public static MindData getData(Player player) {
        if (player.level().isClientSide) {
            int points = CLIENT_POINTS.getOrDefault(player.getId(), MindLevel.WISE.minPoints());
            return new MindData(points, Set.of());
        }
        MindData data = player.getExistingDataOrNull(WBAttachments.MIND);
        if (data == null) {
            return RaceService.isNonHuman(player) ? new MindData(0, Set.of()) : MindData.DEFAULT;
        }
        return data;
    }

    public static MindLevel getLevel(Player player) {
        return getData(player).level();
    }

    /** 创造/旁观不受智力限制。 */
    public static boolean permits(Player player, MindLevel required) {
        if (player == null) {
            return true;
        }
        if (player.isCreative() || player.isSpectator()) {
            return true;
        }
        return getLevel(player).permits(required);
    }

    public static boolean canUseItem(Player player, ItemStack stack) {
        if (stack.isEmpty()) {
            return true;
        }
        if (player.isCreative() || player.isSpectator()) {
            return true;
        }
        if (stack.is(WBItems.SPIRIT_TELLER.get())) {
            return true;
        }
        MindLevel level = getLevel(player);
        if (level.ordinal() >= MindLevel.SIMPLE.ordinal()) {
            return !MindRequirements.isTool(stack) || canUseTool(player, stack);
        }
        if (level == MindLevel.ANIMAL) {
            return stack.get(DataComponents.FOOD) != null;
        }
        if (MindRequirements.isTool(stack)) {
            return false;
        }
        if (MindRequirements.isBook(stack) || MindRequirements.isPotion(stack)) {
            return false;
        }
        return MindRequirements.isReadableAtPrimal(stack);
    }

    public static boolean canUseTool(Player player, ItemStack stack) {
        if (!MindRequirements.isTool(stack)) {
            return true;
        }
        if (player.isCreative() || player.isSpectator()) {
            return true;
        }
        MindLevel level = getLevel(player);
        if (level.ordinal() >= MindLevel.WISE.ordinal()) {
            return true;
        }
        if (level == MindLevel.SIMPLE) {
            return MindRequirements.isBasicTool(stack);
        }
        return false;
    }

    public static boolean canCraft(Player player, AbstractContainerMenu menu) {
        if (player.isCreative() || player.isSpectator()) {
            return true;
        }
        if (menu instanceof InventoryMenu) {
            return permits(player, MindLevel.PRIMAL);
        }
        if (menu instanceof CraftingMenu) {
            return permits(player, MindLevel.SIMPLE);
        }
        return true;
    }

    public static void resetForRace(ServerPlayer player, boolean nonHuman) {
        CLEANSES.remove(player.getUUID());
        MindLevel oldLevel = getLevel(player);
        int points = nonHuman ? 0 : MindLevel.WISE.minPoints();
        player.setData(WBAttachments.MIND, new MindData(points, Set.of()));
        MindLevel newLevel = getLevel(player);
        sync(player);
        if (newLevel != oldLevel) {
            onStageChanged(player, oldLevel, newLevel);
        }
        if (nonHuman && player.server != null) {
            player.resetRecipes(player.server.getRecipeManager().getRecipes());
        }
    }

    /** 登录/重生时按当前配置的阶段门槛校正点数（人类补足到最高阶段下限，非人类钳制上限）。 */
    public static void ensureValid(ServerPlayer player) {
        if (isCleansed(player)) {
            sync(player);
            return;
        }
        MindData data = getData(player);
        int min = minPoints(player);
        int max = MindLevel.WISE.minPoints();
        int clamped = Math.max(min, Math.min(max, data.points()));
        if (clamped == data.points()) {
            sync(player);
            return;
        }
        MindLevel oldLevel = getLevel(player);
        player.setData(WBAttachments.MIND, new MindData(clamped, data.visitedBiomes()));
        sync(player);
        MindLevel newLevel = getLevel(player);
        if (newLevel != oldLevel) {
            onStageChanged(player, oldLevel, newLevel);
        }
    }

    public static void setPoints(ServerPlayer player, int points) {
        if (isCleansed(player)) {
            return;
        }
        MindData data = getData(player);
        int min = minPoints(player);
        int clamped = Math.max(min, Math.min(MindLevel.WISE.minPoints(), points));
        if (clamped == data.points()) {
            return;
        }
        MindData updated = new MindData(clamped, data.visitedBiomes());
        MindLevel oldLevel = getLevel(player);
        player.setData(WBAttachments.MIND, updated);
        sync(player, true);
        MindLevel newLevel = getLevel(player);
        if (newLevel != oldLevel) {
            onStageChanged(player, oldLevel, newLevel);
            AbilityService.ensureEntitlement(player);
            ReviewNotifier.notifyIfChanged(player);
        }
    }

    public static void addNatural(ServerPlayer player) {
        if (isCleansed(player)) {
            return;
        }
        int delta = CollarEquipment.isFeralizingWorn(player)
                ? -FERALIZING_DRAIN_PER_SECOND
                : NATURAL_GAIN_PER_SECOND;
        MindData data = getData(player);
        int newPoints = Math.max(minPoints(player),
                Math.min(MindLevel.WISE.minPoints(), data.points() + delta));
        if (newPoints == data.points()) {
            return;
        }
        MindData updated = new MindData(newPoints, data.visitedBiomes());
        MindLevel oldLevel = getLevel(player);
        player.setData(WBAttachments.MIND, updated);
        MindLevel newLevel = getLevel(player);
        sync(player, newLevel != oldLevel);
        if (oldLevel != newLevel) {
            onStageChanged(player, oldLevel, newLevel);
            boolean up = newLevel.ordinal() > oldLevel.ordinal();
            player.displayClientMessage(Component.translatable(
                    up ? "message.win_beings.mind.stage_up" : "message.win_beings.mind.stage_down",
                    Component.translatable(newLevel.displayKey(RaceService.isNonHuman(player)))), true);
            AbilityService.ensureEntitlement(player);
            ReviewNotifier.notifyIfChanged(player);
        }
    }

    public static void addPoints(ServerPlayer player, int delta) {
        if (isCleansed(player)) {
            return;
        }
        MindData data = getData(player);
        int min = minPoints(player);
        int newPoints = Math.max(min, Math.min(MindLevel.WISE.minPoints(), data.points() + delta));
        int actual = newPoints - data.points();
        if (actual == 0) {
            return;
        }
        MindData updated = new MindData(newPoints, data.visitedBiomes());
        MindLevel oldLevel = getLevel(player);
        player.setData(WBAttachments.MIND, updated);
        sync(player, true);
        MindLevel newLevel = getLevel(player);
        Component message = Component.translatable("message.win_beings.mind.change",
                (actual > 0 ? "+" : "-") + formatAmount(Math.abs(actual)));
        if (newLevel != oldLevel) {
            boolean up = newLevel.ordinal() > oldLevel.ordinal();
            message = message.copy().append(" ").append(Component.translatable(
                    up ? "message.win_beings.mind.stage_up" : "message.win_beings.mind.stage_down",
                    Component.translatable(newLevel.displayKey(RaceService.isNonHuman(player)))));
        }
        player.displayClientMessage(message, true);
        if (newLevel != oldLevel) {
            onStageChanged(player, oldLevel, newLevel);
            AbilityService.ensureEntitlement(player);
            ReviewNotifier.notifyIfChanged(player);
        }
    }

    /** 人类的默认智力为最高阶段（显示为智慧），行为增减不会把人类拉到该阶段以下；野性项圈佩戴期间解除该下限锁定。 */
    private static int minPoints(Player player) {
        if (CollarEquipment.isFeralizingWorn(player)) {
            return 0;
        }
        Race race = RaceService.getRace(player);
        if (race != null && !race.traits().nonHuman()) {
            return MindLevel.WISE.minPoints();
        }
        return 0;
    }

    private static String formatAmount(int centiPoints) {
        return String.valueOf(Math.round(centiPoints / (float) MindData.SCALE));
    }

    public static void onEat(ServerPlayer player, ItemStack stack) {
        if (stack.is(RAW_MEAT)) {
            addPoints(player, RAW_MEAT_LOSS);
        } else if (stack.is(COOKED_MEAT)) {
            addPoints(player, COOKED_MEAT_GAIN);
        }
    }

    public static void discoverBiome(ServerPlayer player, ResourceLocation biomeId) {
        if (!RaceService.isChosen(player)) {
            return;
        }
        MindData data = getData(player);
        if (data.visitedBiomes().contains(biomeId)) {
            return;
        }
        Set<ResourceLocation> visited = new HashSet<>(data.visitedBiomes());
        visited.add(biomeId);
        player.setData(WBAttachments.MIND, new MindData(data.points(), Set.copyOf(visited)));
        addPoints(player, BIOME_GAIN);
    }

    public static void onStageChanged(ServerPlayer player, MindLevel oldLevel, MindLevel newLevel) {
        if (newLevel.ordinal() < oldLevel.ordinal()) {
            player.stopUsingItem();
            if (player.containerMenu != null && !(player.containerMenu instanceof InventoryMenu)) {
                player.closeContainer();
            }
            if (player.inventoryMenu != null) {
                player.inventoryMenu.broadcastChanges();
            }
        }
        if (newLevel == MindLevel.ANIMAL && oldLevel != MindLevel.ANIMAL) {
            if (player.server != null) {
                player.resetRecipes(player.server.getRecipeManager().getRecipes());
            }
        } else if (oldLevel == MindLevel.ANIMAL && newLevel != MindLevel.ANIMAL) {
            if (player.server != null) {
                player.awardRecipes(player.server.getRecipeManager().getRecipes());
            }
        }
        // 智力降到灵智以下的妖精会被收回初心 lv.1
        SpiritService.enforceCultivationCap(player);
    }

    public static void hint(ServerPlayer player, String key) {
        long now = player.level().getGameTime();
        Long last = HINT_TIMES.get(player.getUUID());
        if (last != null && now - last < HINT_COOLDOWN_TICKS) {
            return;
        }
        HINT_TIMES.put(player.getUUID(), now);
        player.displayClientMessage(Component.translatable(key), true);
    }

    public static void sync(ServerPlayer player) {
        sync(player, false);
    }

    private static void sync(ServerPlayer player, boolean showPopup) {
        PacketDistributor.sendToPlayer(player,
                new SyncMindPayload(player.getId(), getData(player).points(), showPopup));
    }

    public static void rememberClientMind(int entityId, int points) {
        CLIENT_POINTS.put(entityId, MindData.clamp(points));
    }

    // ==================== 清洗临时效果 ====================

    public static boolean isCleansed(Player player) {
        return CLEANSES.containsKey(player.getUUID());
    }

    /** 对目标玩家施加“清洗”：durationTicks 内智力强制清零，期间不受自然/行为增减影响，到期恢复原智力。 */
    public static boolean cleanse(ServerPlayer target, long durationTicks) {
        MindData data = getData(target);
        CleanseState existing = CLEANSES.get(target.getUUID());
        int originalPoints = existing != null ? existing.originalPoints() : data.points();
        CLEANSES.put(target.getUUID(), new CleanseState(target.level().getGameTime() + durationTicks, originalPoints));
        applyCleanseMind(target, 0);
        return true;
    }

    public static void tickCleanse(ServerPlayer player) {
        CleanseState state = CLEANSES.get(player.getUUID());
        if (state == null || player.level().getGameTime() < state.until()) {
            return;
        }
        CLEANSES.remove(player.getUUID());
        restoreCleanse(player, state);
    }

    public static void restoreCleanseOnRespawn(ServerPlayer player) {
        CleanseState state = CLEANSES.remove(player.getUUID());
        if (state != null) {
            restoreCleanse(player, state);
        }
    }

    public static void restoreCleanseOnLogout(ServerPlayer player) {
        CleanseState state = CLEANSES.remove(player.getUUID());
        if (state == null) {
            return;
        }
        MindData data = getData(player);
        int restored = Math.max(minPoints(player), Math.min(MindLevel.WISE.minPoints(), state.originalPoints()));
        player.setData(WBAttachments.MIND, new MindData(restored, data.visitedBiomes()));
    }

    private static void applyCleanseMind(ServerPlayer player, int points) {
        MindData data = getData(player);
        MindLevel oldLevel = getLevel(player);
        player.setData(WBAttachments.MIND, new MindData(points, data.visitedBiomes()));
        sync(player, true);
        MindLevel newLevel = getLevel(player);
        if (newLevel != oldLevel) {
            onStageChanged(player, oldLevel, newLevel);
            ReviewNotifier.notifyIfChanged(player);
        }
    }

    private static void restoreCleanse(ServerPlayer player, CleanseState state) {
        MindData data = getData(player);
        int restored = Math.max(minPoints(player), Math.min(MindLevel.WISE.minPoints(), state.originalPoints()));
        MindLevel oldLevel = getLevel(player);
        player.setData(WBAttachments.MIND, new MindData(restored, data.visitedBiomes()));
        sync(player, true);
        MindLevel newLevel = getLevel(player);
        if (newLevel != oldLevel) {
            onStageChanged(player, oldLevel, newLevel);
            AbilityService.ensureEntitlement(player);
            ReviewNotifier.notifyIfChanged(player);
        }
    }
}
