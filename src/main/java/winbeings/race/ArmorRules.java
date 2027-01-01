package winbeings.race;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import winbeings.clawthorn.ClawthornService;
import winbeings.enchantment.WBEnchantments;

/**
 * 护甲穿戴规则（参考 Changed 的 denyInvalidArmor / canWear 思路）：
 * 1. 狐族兽形不能穿戴头盔以外的盔甲（胸甲、护腿、靴子、鞘翅等胸/腿/脚部装备），化形或人类不受限；
 * 2. 长出爪尖（爪棘果生效）时不能穿靴子（脚部槽），旁观者除外；
 * 3. 附有“薛定谔”附魔的盔甲不受上述限制。
 */
public final class ArmorRules {
    private static final EquipmentSlot[] BLOCKED_SLOTS = {
            EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private ArmorRules() {
    }

    /** 该玩家是否禁止在该装备槽位穿戴物品（不检查物品本身的豁免附魔）。 */
    public static boolean isBlocked(Player player, EquipmentSlot slot) {
        if (slot == EquipmentSlot.FEET && !player.isSpectator() && ClawthornService.isActive(player)) {
            return true;
        }
        return slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR
                && slot != EquipmentSlot.HEAD
                && RaceService.isFoxForm(player);
    }

    /** 该玩家是否禁止穿戴指定物品到该槽位；附有“薛定谔”附魔的盔甲可豁免。 */
    public static boolean isBlocked(Player player, EquipmentSlot slot, ItemStack stack) {
        if (!stack.isEmpty() && WBEnchantments.getSchrodingerLevel(stack) > 0) {
            return false;
        }
        return isBlocked(player, slot);
    }

    /** 服务端：强制卸下玩家身上不合法的盔甲，退回背包，背包满则掉落。 */
    public static void enforce(Player player) {
        boolean changed = false;
        boolean clawthornBoots = false;
        for (EquipmentSlot slot : BLOCKED_SLOTS) {
            ItemStack worn = player.getItemBySlot(slot);
            if (worn.isEmpty() || !isBlocked(player, slot, worn)) {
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
