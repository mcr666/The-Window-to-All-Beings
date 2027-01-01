package winbeings.client.firstperson;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;

import winbeings.WinBeings;

/**
 * 隐藏原版第一人称手臂/手持物品（对应 FPM 在 NeoForge 下取消 RenderHandEvent 的处理）。
 */
@EventBusSubscriber(modid = WinBeings.MODID, value = Dist.CLIENT)
public final class FirstPersonRenderEvents {

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (FirstPersonLogic.getInstance().shouldUseFirstPersonBody()) {
            event.setCanceled(true);
        }
    }

    private FirstPersonRenderEvents() {
    }
}
