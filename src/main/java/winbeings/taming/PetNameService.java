package winbeings.taming;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import winbeings.registry.WBAttachments;

/**
 * 玩家宠物名（参考 SSC-Extras 的 PlayerNames）：被流浪猎人驯服后，
 * 玩家名字（getName / getDisplayName）改为一个随机宠物名。
 */
public final class PetNameService {
    public static final int PET_NAME_COUNT = 12;

    private PetNameService() {
    }

    public static boolean hasPetName(Player player) {
        return player.getData(WBAttachments.PET_NAME.get()).index() > 0;
    }

    /** 返回玩家宠物名组件；未命名返回 null。 */
    public static Component displayName(Player player) {
        int index = player.getData(WBAttachments.PET_NAME.get()).index();
        if (index <= 0) {
            return null;
        }
        return Component.translatable("message.win_beings.pet_name." + index);
    }

    /** 随机分配一个宠物名并刷新玩家列表显示名。 */
    public static void assignRandomPetName(ServerPlayer player) {
        int index = player.getRandom().nextInt(PET_NAME_COUNT) + 1;
        player.setData(WBAttachments.PET_NAME.get(), new PetNameData(index));
        player.refreshTabListName();
    }
}
