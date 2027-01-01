package winbeings.clawthorn;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

import winbeings.WinBeings;
import winbeings.network.SyncClawthornPayload;
import winbeings.registry.WBAttachments;

/**
 * 爪棘果效果服务：食用后切换肉垫与爪尖状态（合并自合金爪尖与魔法肉球），
 * 服务端存于附件 {@code win_beings:clawthorn}，客户端通过同步缓存读取。
 */
public final class ClawthornService {
    /** 击退抗性修饰符 id（爪尖 +25% 与肉垫 +25% 合并为 +50%）。 */
    public static final ResourceLocation MOD_KNOCKBACK = ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "clawthorn/knockback");
    /** 徒手攻击伤害修饰符 id（爪尖 +3）。 */
    public static final ResourceLocation MOD_ATTACK_DAMAGE = ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "clawthorn/attack_damage");

    /** 客户端缓存：实体 id -> 是否处于肉垫与爪尖状态。 */
    private static final Map<Integer, Boolean> CLIENT_STATE = new ConcurrentHashMap<>();

    private ClawthornService() {
    }

    /** 是否处于肉垫与爪尖状态（服务端读附件，客户端读同步缓存）。 */
    public static boolean isActive(Player player) {
        if (player.level().isClientSide) {
            return Boolean.TRUE.equals(CLIENT_STATE.get(player.getId()));
        }
        ClawthornData data = player.getExistingDataOrNull(WBAttachments.CLAWTHORN);
        return data != null && data.active();
    }

    /** 食用爪棘果：在长出与收回肉垫 / 爪尖之间切换，并同步给所有在线玩家。 */
    public static void toggle(ServerPlayer player) {
        boolean next = !isActive(player);
        player.setData(WBAttachments.CLAWTHORN, new ClawthornData(next));
        syncAll(player);
        player.displayClientMessage(Component.translatable(
                next ? "message.win_beings.clawthorn.grown" : "message.win_beings.clawthorn.removed"), true);
    }

    // ==================== 客户端同步缓存 ====================

    public static void rememberClientState(int entityId, boolean active) {
        if (active) {
            CLIENT_STATE.put(entityId, true);
        } else {
            CLIENT_STATE.remove(entityId);
        }
    }

    // ==================== 同步 ====================

    /** 广播该玩家状态给所有在线玩家，并把全部在线玩家的状态发给该玩家。 */
    public static void syncAll(ServerPlayer subject) {
        if (subject.getServer() == null) {
            return;
        }
        broadcast(subject);
        for (ServerPlayer online : subject.getServer().getPlayerList().getPlayers()) {
            PacketDistributor.sendToPlayer(subject, new SyncClawthornPayload(online.getId(), isActive(online)));
        }
    }

    public static void broadcast(ServerPlayer subject) {
        if (subject.getServer() == null) {
            return;
        }
        boolean active = isActive(subject);
        for (ServerPlayer online : subject.getServer().getPlayerList().getPlayers()) {
            PacketDistributor.sendToPlayer(online, new SyncClawthornPayload(subject.getId(), active));
        }
    }
}
