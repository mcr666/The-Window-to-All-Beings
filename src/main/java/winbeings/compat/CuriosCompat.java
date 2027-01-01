package winbeings.compat;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import winbeings.registry.WBItems;

/**
 * Curios 可选兼容：仅在检测到 Curios 时加载，注册项圈为项链饰品。
 */
public final class CuriosCompat {
    private CuriosCompat() {
    }

    public static void register() {
        ICurioItem collar = new ICurioItem() {
            @Override
            public boolean canEquipFromUse(SlotContext slotContext, ItemStack stack) {
                return true;
            }

            @Override
            public boolean canUnequip(SlotContext slotContext, ItemStack stack) {
                return slotContext.entity() instanceof Player player
                        && (player.isCreative() || player.isSpectator());
            }
        };
        CuriosApi.registerCurio(WBItems.FERALIZING_COLLAR.get(), collar);
        CuriosApi.registerCurio(WBItems.SPIRIT_LOCKER_COLLAR.get(), collar);
    }

    public static boolean isEquipped(Player player, Item item) {
        return CuriosApi.getCuriosInventory(player)
                .map(handler -> handler.isEquipped(item))
                .orElse(false);
    }
}
