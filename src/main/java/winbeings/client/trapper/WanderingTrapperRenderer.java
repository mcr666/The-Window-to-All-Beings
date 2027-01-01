package winbeings.client.trapper;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;

import winbeings.WinBeings;
import winbeings.entity.WanderingTrapperEntity;

/**
 * 流浪猎人渲染器（移植自 WanderingTrapper 的 WanderingTrapperRenderer）。
 */
public class WanderingTrapperRenderer
        extends MobRenderer<WanderingTrapperEntity, WanderingTrapperModel<WanderingTrapperEntity>> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            WinBeings.MODID, "textures/entity/wandering_trapper.png");

    public WanderingTrapperRenderer(EntityRendererProvider.Context context) {
        super(context, new WanderingTrapperModel<>(context.bakeLayer(WanderingTrapperModel.LAYER_LOCATION)), 0.5F);
        this.addLayer(new CustomHeadLayer<>(this, context.getModelSet(), context.getItemInHandRenderer()));
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(WanderingTrapperEntity entity) {
        return TEXTURE;
    }
}
