package winbeings.client.collar;

import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

import winbeings.WinBeings;

/**
 * 项圈客户端注册：烘焙项圈模型并把渲染层挂到 default / slim 玩家渲染器。
 */
@EventBusSubscriber(modid = WinBeings.MODID, value = Dist.CLIENT)
public final class CollarClientEvents {
    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(CollarModel.LAYER_LOCATION, CollarModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        CollarModel model = new CollarModel(event.getEntityModels().bakeLayer(CollarModel.LAYER_LOCATION));
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new CollarLayer(renderer, model));
            }
        }
    }

    private CollarClientEvents() {
    }
}
