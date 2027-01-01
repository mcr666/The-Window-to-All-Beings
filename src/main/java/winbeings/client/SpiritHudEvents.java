package winbeings.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import winbeings.WinBeings;
import winbeings.client.hud.MindChangeHud;
import winbeings.client.hud.SpiritManaHud;
import winbeings.client.hud.TrapperGrabHud;

@EventBusSubscriber(modid = WinBeings.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SpiritHudEvents {
    @SubscribeEvent
    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.AIR_LEVEL, SpiritManaHud.ID, new SpiritManaHud());
        event.registerAbove(VanillaGuiLayers.EXPERIENCE_BAR, MindChangeHud.ID, new MindChangeHud());
        event.registerAbove(VanillaGuiLayers.EXPERIENCE_BAR, TrapperGrabHud.ID, new TrapperGrabHud());
    }

    private SpiritHudEvents() {
    }
}
