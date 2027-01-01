package winbeings.trapper;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import winbeings.compat.CuriosCompat;
import winbeings.entity.WanderingTrapperEntity;
import winbeings.item.CollarEquipment;
import winbeings.item.CollarItem;
import winbeings.registry.WBItems;
import winbeings.taming.PetNameService;
import winbeings.taming.TamingLeashService;

/**
 * 流浪猎人抱起玩家：维护"被抱起玩家 -> 猎人实体 id"映射，
 * 处理挣扎按键路由，以及 5 秒挣扎失败后为玩家戴上驯服项圈并拴上绳子。
 */
public final class TrapperGrabService {
    private static final Map<UUID, Integer> GRABBED_BY = new ConcurrentHashMap<>();

    private TrapperGrabService() {
    }

    public static boolean isGrabbed(Player player) {
        return GRABBED_BY.containsKey(player.getUUID());
    }

    public static void register(Player player, WanderingTrapperEntity trapper) {
        GRABBED_BY.put(player.getUUID(), trapper.getId());
    }

    public static void unregister(UUID playerUuid) {
        GRABBED_BY.remove(playerUuid);
    }

    /** 客户端挣扎按键：仅当按键者正被对应猎人抱起时转发给猎人。 */
    public static void handleStruggle(ServerPlayer player, int key) {
        Integer trapperId = GRABBED_BY.get(player.getUUID());
        if (trapperId == null || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (level.getEntity(trapperId) instanceof WanderingTrapperEntity trapper
                && trapper.isGrabbingPlayer(player)) {
            trapper.onStruggleKey(key);
        }
    }

    /** 挣扎失败：给玩家戴上驯服项圈（头盔槽），装有 Curios 时额外在项链饰品槽戴上兽性颈托，并拴在猎人身上。 */
    public static void applyCollarAndLeash(ServerPlayer player, WanderingTrapperEntity trapper) {
        // 已经戴着驯服项圈时不再重复佩戴，直接拴上绳子
        if (!CollarEquipment.isTamingWorn(player)) {
            ItemStack collar = new ItemStack(WBItems.TAMING_COLLAR.get());
            CollarItem.ensureBindingCurse(collar, player.level());
            ItemStack replaced = ItemStack.EMPTY;
            ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
            if (!head.isEmpty()) {
                replaced = head.copy();
            }
            player.setItemSlot(EquipmentSlot.HEAD, collar);
            if (ModList.get().isLoaded("curios")) {
                ItemStack support = new ItemStack(WBItems.FERAL_NECK_SUPPORT.get());
                CollarItem.ensureBindingCurse(support, player.level());
                ItemStack previousNecklace = CuriosCompat.equipNecklace(player, support);
                if (previousNecklace != null && !previousNecklace.isEmpty()) {
                    if (replaced.isEmpty()) {
                        replaced = previousNecklace;
                    } else if (!player.getInventory().add(previousNecklace)) {
                        player.drop(previousNecklace, false);
                    }
                }
            }
            // 之前佩戴的其他装备返还背包，背包满则丢弃
            if (!replaced.isEmpty() && !player.getInventory().add(replaced)) {
                player.drop(replaced, false);
            }
        }
        TamingLeashService.attachToEntity(player, trapper);
        if (!PetNameService.hasPetName(player)) {
            PetNameService.assignRandomPetName(player);
        }
        player.displayClientMessage(Component.translatable("message.win_beings.trapper.collared"), true);
    }
}
