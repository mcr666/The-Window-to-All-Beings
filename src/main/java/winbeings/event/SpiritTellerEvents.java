package winbeings.event;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import winbeings.WinBeings;
import winbeings.registry.WBItems;

@EventBusSubscriber(modid = WinBeings.MODID)
public final class SpiritTellerEvents {
    private static final String FLAG_SPIRIT_TELLER_GIVEN = "win_beings_spirit_teller_given";

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (persisted.getBoolean(FLAG_SPIRIT_TELLER_GIVEN)) {
            return;
        }
        if (player.getInventory().contains(new ItemStack(WBItems.SPIRIT_TELLER.get()))) {
            persisted.putBoolean(FLAG_SPIRIT_TELLER_GIVEN, true);
            player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
            return;
        }
        if (player.getInventory().add(new ItemStack(WBItems.SPIRIT_TELLER.get()))) {
            persisted.putBoolean(FLAG_SPIRIT_TELLER_GIVEN, true);
            player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        }
    }

    private SpiritTellerEvents() {
    }
}
