package winbeings.client.fox;

import java.util.Collections;
import java.util.Map;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

import winbeings.WinBeings;

/**
 * 狐族模型烘焙与持有。
 */
@EventBusSubscriber(modid = WinBeings.MODID, value = Dist.CLIENT)
public final class FoxFormModels {
    private static final Map<String, ModelPart> EMPTY_PARTS = Collections.emptyMap();
    private static PlayerModel FOX_BODY_MODEL;

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(FoxModel.LAYER_LOCATION, FoxModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void bakeModels(EntityRenderersEvent.AddLayers event) {
        try {
            ModelLayerLocation layer = new ModelLayerLocation(
                    ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "fox"), "main");
            ModelPart root = event.getEntityModels().bakeLayer(layer);
            FoxModel<?> temp = new FoxModel<>(root);

            ModelPart wrapper = new ModelPart(Collections.emptyList(), Map.ofEntries(
                    Map.entry("hat", new ModelPart(Collections.emptyList(), EMPTY_PARTS)),
                    Map.entry("head", temp.head),
                    Map.entry("body", temp.torso),
                    Map.entry("left_arm", temp.left_arm),
                    Map.entry("right_arm", temp.right_arm),
                    Map.entry("left_leg", temp.left_leg),
                    Map.entry("right_leg", temp.right_leg),
                    Map.entry("left_sleeve", new ModelPart(Collections.emptyList(), EMPTY_PARTS)),
                    Map.entry("right_sleeve", new ModelPart(Collections.emptyList(), EMPTY_PARTS)),
                    Map.entry("left_pants", new ModelPart(Collections.emptyList(), EMPTY_PARTS)),
                    Map.entry("right_pants", new ModelPart(Collections.emptyList(), EMPTY_PARTS)),
                    Map.entry("jacket", new ModelPart(Collections.emptyList(), EMPTY_PARTS)),
                    Map.entry("cloak", new ModelPart(Collections.emptyList(), EMPTY_PARTS)),
                    Map.entry("ear", new ModelPart(Collections.emptyList(), EMPTY_PARTS))));
            FOX_BODY_MODEL = new PlayerModel(wrapper, false);
        } catch (Exception exception) {
            throw new RuntimeException("Failed to bake fox body model", exception);
        }
    }

    public static PlayerModel getBodyModel() {
        return FOX_BODY_MODEL;
    }

    private FoxFormModels() {
    }
}
