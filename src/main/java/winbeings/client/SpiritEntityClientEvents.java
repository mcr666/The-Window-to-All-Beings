package winbeings.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

import winbeings.WinBeings;
import winbeings.client.entity.SpiritEntityRenderer;
import winbeings.registry.WBEntities;

/**
 * 灵实体的客户端渲染注册。
 */
@EventBusSubscriber(modid = WinBeings.MODID, value = Dist.CLIENT)
public final class SpiritEntityClientEvents {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(WBEntities.SPIRIT.get(), SpiritEntityRenderer::new);
        event.registerEntityRenderer(WBEntities.SPIRIT_BOTTLE.get(), ThrownItemRenderer::new);
    }

    private SpiritEntityClientEvents() {
    }
}
