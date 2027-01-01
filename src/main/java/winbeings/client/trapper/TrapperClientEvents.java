package winbeings.client.trapper;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

import winbeings.WinBeings;
import winbeings.registry.WBEntities;

/**
 * 流浪猎人客户端注册：烘焙模型并注册实体渲染器。
 */
@EventBusSubscriber(modid = WinBeings.MODID, value = Dist.CLIENT)
public final class TrapperClientEvents {
    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(WanderingTrapperModel.LAYER_LOCATION, WanderingTrapperModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(WBEntities.WANDERING_TRAPPER.get(), WanderingTrapperRenderer::new);
    }

    private TrapperClientEvents() {
    }
}
