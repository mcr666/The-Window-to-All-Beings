package winbeings.client.collar;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import winbeings.WinBeings;
import winbeings.item.CollarEquipment;
import winbeings.registry.WBItems;

/**
 * 将项圈渲染到玩家头部骨骼上：按项圈类型选择独立贴图，lock 仅在绑定诅咒存在时显示。
 */
public final class CollarRenderer {
    private static final ResourceLocation COLLAR_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "textures/entity/collar.png");
    private static final ResourceLocation FERALIZING_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "textures/entity/feralizing_collar.png");
    private static final ResourceLocation SPIRIT_LOCKER_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "textures/entity/spirit_locker_collar.png");
    private static final ResourceLocation FERAL_NECK_SUPPORT_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "textures/entity/feral_neck_support.png");

    private static CollarModel cachedModel;

    private CollarRenderer() {
    }

    private static CollarModel model() {
        if (cachedModel == null) {
            cachedModel = new CollarModel(
                    Minecraft.getInstance().getEntityModels().bakeLayer(CollarModel.LAYER_LOCATION));
        }
        return cachedModel;
    }

    /** 供兽形渲染等未持有 CollarLayer 模型实例的路径调用。 */
    public static void renderOnHead(AbstractClientPlayer player, ModelPart head,
                                    PoseStack poseStack, MultiBufferSource buffer, int light) {
        renderOnHead(player, head, model(), poseStack, buffer, light);
    }

    public static void renderOnHead(AbstractClientPlayer player, ModelPart head, CollarModel model,
                                    PoseStack poseStack, MultiBufferSource buffer, int light) {
        if (player.isSpectator() || player.isInvisible()) {
            return;
        }
        ItemStack stack = CollarEquipment.getWornCollar(player);
        if (stack.isEmpty()) {
            stack = CollarEquipment.getWornNeckSupport(player);
        }
        if (stack.isEmpty()) {
            return;
        }
        poseStack.pushPose();
        head.translateAndRotate(poseStack);
        // 沿头部局部方向下移 2 个模型单位（2/16 方块），让项圈落在颈部
        poseStack.translate(0.0F, 2.0F / 16.0F, 0.0F);
        var consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(textureFor(stack)));
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0);
        model.renderBase(poseStack, consumer, light, overlay);
        if (EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE)) {
            model.renderLock(poseStack, consumer, light, overlay);
        }
        poseStack.popPose();
    }

    private static ResourceLocation textureFor(ItemStack stack) {
        if (stack.is(WBItems.FERALIZING_COLLAR.get())) {
            return FERALIZING_TEXTURE;
        }
        if (stack.is(WBItems.SPIRIT_LOCKER_COLLAR.get())) {
            return SPIRIT_LOCKER_TEXTURE;
        }
        if (stack.is(WBItems.FERAL_NECK_SUPPORT.get())) {
            return FERAL_NECK_SUPPORT_TEXTURE;
        }
        return COLLAR_TEXTURE;
    }
}
