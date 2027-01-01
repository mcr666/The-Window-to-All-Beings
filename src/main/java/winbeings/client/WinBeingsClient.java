package winbeings.client;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import winbeings.client.gui.RaceSelectionScreen;
import winbeings.client.gui.SpiritTellerScreen;
import winbeings.race.RaceService;

@OnlyIn(Dist.CLIENT)
public final class WinBeingsClient {
    public static void openSpiritTellerScreen() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        if (!RaceService.isChosen(minecraft.player)) {
            minecraft.setScreen(new RaceSelectionScreen());
        } else {
            minecraft.setScreen(new SpiritTellerScreen());
        }
    }

    private WinBeingsClient() {
    }
}
