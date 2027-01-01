package winbeings.client;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import winbeings.WinBeings;
import winbeings.network.SwitchAbilityPayload;
import winbeings.network.UseAbilityPayload;

@EventBusSubscriber(modid = WinBeings.MODID, value = Dist.CLIENT)
public final class WBClientEvents {
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (WBKeyMappings.SPIRIT_TELLER.consumeClick()) {
            if (minecraft.screen == null && minecraft.player != null) {
                WinBeingsClient.openSpiritTellerScreen();
            }
        }
        while (WBKeyMappings.ABILITY.consumeClick()) {
            if (minecraft.screen == null && minecraft.player != null) {
                PacketDistributor.sendToServer(new UseAbilityPayload());
            }
        }
        while (WBKeyMappings.SWITCH_ABILITY.consumeClick()) {
            if (minecraft.screen == null && minecraft.player != null) {
                PacketDistributor.sendToServer(new SwitchAbilityPayload());
            }
        }
        winbeings.client.trapper.TrapperGrabClientInput.tick(minecraft);
    }

    private WBClientEvents() {
    }
}
