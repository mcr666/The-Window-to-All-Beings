package winbeings.race;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import winbeings.clawthorn.ClawthornService;

/**
 * 护甲穿戴规则（参考 Changed 的 denyInvalidArmor / canWear 思路）：
 * 1. 狐族兽形不能穿戴头盔以外的盔甲（胸甲、护腿、靴子、鞘翅等胸/腿/脚部装备），化形或人类不受限；
 * 2. 长出爪尖（爪棘果生效）时不能穿靴子（脚部槽），旁观者除外。
 */
public final class ArmorRules {
    private static final EquipmentSlot[] BLOCKED_SLOTS = {
            EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private ArmorRules() {
    }

    /** 该玩家是否禁止在该装备槽位穿戴物品。 */
    public static boolean isBlocked(Player player, EquipmentSlot slot) {
        if (slot == EquipmentSlot.FEET && !player.isSpectator() && ClawthornService.isActive(player)) {
            return true;
        }
        return slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR
                && slot != EquipmentSlot.HEAD
                && RaceService.isFoxForm(player);
    }

    /** 服务端：强制卸下玩家身上不合法的盔甲，退回背包，背包满则掉落。 */
    public static void enforce(Player player) {
        boolean changed = false;
        boolean clawthornBoots = false;
        for (EquipmentSlot slot : BLOCKED_SLOTS) {
            if (!isBlocked(player, slot)) {
                continue;
            }
            ItemStack worn = player.getItemBySlot(slot);
            if (worn.isEmpty()) {
                continue;
            }
            if (slot == EquipmentSlot.FEET && !RaceService.isFoxForm(player) && ClawthornService.isActive(player)) {
                clawthornBoots = true;
            }
            ItemStack removed = worn.copy();
            worn.setCount(0);
            if (!player.addItem(removed)) {
                player.drop(removed, false);
            }
            changed = true;
        }
        if (changed && player.containerMenu != null) {
            player.containerMenu.broadcastChanges();
        }
        if (clawthornBoots && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.displayClientMessage(
                    Component.translatable("message.win_beings.clawthorn.no_boots"), true);
        }
    }
}
