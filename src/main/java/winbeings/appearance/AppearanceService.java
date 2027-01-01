package winbeings.appearance;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import winbeings.config.WBServerConfig;
import winbeings.network.OpenAppearanceGuiPayload;
import winbeings.network.SyncAppearancePayload;
import winbeings.race.RaceService;
import winbeings.registry.WBAttachments;
import winbeings.registry.WBItems;

/**
 * 外观服务：颜色/体型数据读写、属性应用触发、同步与界面打开。
 */
public final class AppearanceService {
    private static final Map<Integer, AppearanceData> CLIENT_APPEARANCES = new ConcurrentHashMap<>();

    private AppearanceService() {
    }

    public static AppearanceData getAppearance(Player player) {
        AppearanceData data;
        if (player.level().isClientSide) {
            data = CLIENT_APPEARANCES.getOrDefault(player.getId(), AppearanceData.DEFAULT);
        } else {
            data = player.getExistingDataOrNull(WBAttachments.APPEARANCE);
            if (data == null) {
                data = AppearanceData.DEFAULT;
            }
        }
        AppearanceData sanitized = AppearanceData.sanitize(data);
        return WBServerConfig.allowBodySizeAdjustment()
                ? sanitized
                : sanitized.withSize(AppearanceData.SIZE_NORMAL);
    }

    /** 服务端：保存外观并应用到属性与同步。仅非人类生效。 */
    public static void setAppearance(ServerPlayer player, AppearanceData data) {
        if (!RaceService.isNonHuman(player)) {
            return;
        }
        AppearanceData sanitized = AppearanceData.sanitize(data);
        if (!WBServerConfig.allowBodySizeAdjustment()) {
            sanitized = sanitized.withSize(AppearanceData.SIZE_NORMAL);
        }
        player.setData(WBAttachments.APPEARANCE, sanitized);
        RaceService.applyAttributes(player);
        player.refreshDimensions();
        broadcastAppearance(player);
    }

    public static void openAppearance(ServerPlayer player) {
        openAppearance(player, false);
    }

    public static void openAppearance(ServerPlayer player, boolean consumeRainbowFlower) {
        PacketDistributor.sendToPlayer(player, new OpenAppearanceGuiPayload(consumeRainbowFlower));
    }

    /**
     * 服务端：处理调色界面确认。若来自彩虹之花，需确认时背包里仍有彩虹之花，成功后消耗 1 个；
     * 不在背包则调色失败（不保存、不消耗）。初始调色与指令来源不消耗物品。
     */
    public static boolean confirmFromGui(ServerPlayer player, AppearanceData data, boolean consumeRainbowFlower) {
        if (!RaceService.isNonHuman(player)) {
            if (consumeRainbowFlower) {
                player.displayClientMessage(Component.translatable("message.win_beings.rainbow_flower.fail"), false);
            }
            return false;
        }
        if (consumeRainbowFlower && !consumeRainbowFlower(player)) {
            player.displayClientMessage(Component.translatable("message.win_beings.rainbow_flower.fail"), false);
            return false;
        }
        setAppearance(player, data);
        return true;
    }

    private static boolean consumeRainbowFlower(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(WBItems.RAINBOW_FLOWER.get())) {
                stack.shrink(1);
                inventory.setChanged();
                return true;
            }
        }
        return false;
    }

    // ==================== 客户端同步缓存 ====================

    public static void rememberClientAppearance(int entityId, AppearanceData data) {
        if (data == null) {
            CLIENT_APPEARANCES.remove(entityId);
        } else {
            CLIENT_APPEARANCES.put(entityId, AppearanceData.sanitize(data));
        }
    }

    // ==================== 同步 ====================

    public static void sendAppearanceTo(ServerPlayer target, ServerPlayer subject) {
        AppearanceData data = getAppearance(subject);
        PacketDistributor.sendToPlayer(target, new SyncAppearancePayload(
                subject.getId(), data.primary(), data.secondary(), data.third(), data.iris(), data.pupil(), data.pawPads(), data.size()));
    }

    public static void broadcastAppearance(ServerPlayer subject) {
        if (subject.getServer() == null) {
            return;
        }
        for (ServerPlayer online : subject.getServer().getPlayerList().getPlayers()) {
            sendAppearanceTo(online, subject);
        }
        for (ServerPlayer online : subject.getServer().getPlayerList().getPlayers()) {
            sendAppearanceTo(subject, online);
        }
    }

    public static void syncAll(ServerPlayer subject) {
        broadcastAppearance(subject);
    }
}
