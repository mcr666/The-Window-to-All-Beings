package winbeings.client.collar;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

import winbeings.client.firstperson.FirstPersonManager;
import winbeings.race.RaceService;

/**
 * 玩家头部项圈渲染层：挂在 PlayerRenderer 上，跟随 head 骨骼渲染。
 */
public final class CollarLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final CollarModel model;

    public CollarLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, CollarModel model) {
        super(parent);
        this.model = model;
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (player.isSpectator() || player.isInvisible()) {
            return;
        }
        // 第一人称隐藏头部时不同步渲染项圈；狐族兽形由独立兽形渲染管线处理
        if (FirstPersonManager.isRenderingPlayer() || RaceService.isFoxForm(player)) {
            return;
        }
        CollarRenderer.renderOnHead(player, getParentModel().head, model, poseStack, buffer, light);
    }
}
