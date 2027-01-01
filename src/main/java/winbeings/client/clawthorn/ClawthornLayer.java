package winbeings.client.clawthorn;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;

import winbeings.clawthorn.ClawthornService;
import winbeings.race.RaceService;

/**
 * 爪棘果渲染层（挂在正式玩家渲染管线内，经 {@code EntityRenderersEvent.AddLayers} 注册到玩家渲染器）：
 * 已长出肉垫与爪尖的玩家（人类 / 化形人身的狐族）在双手掌心与双脚脚底渲染肉垫，
 * 并在双手与双脚渲染爪棘果式网格爪尖（脚部穿靴时跳过）。
 * 狐族兽形不渲染肉垫，爪尖改由 {@code FoxFormRenderer} 在兽形模型肢体上渲染。
 */
public final class ClawthornLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    public ClawthornLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buf, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (player.isSpectator() || player.isInvisible() || !ClawthornService.isActive(player)) {
            return;
        }
        // 兽形不渲染肉垫；兽形爪尖由 FoxFormRenderer 在兽形模型上绘制
        if (RaceService.isFoxForm(player)) {
            return;
        }
        HumanoidModel<?> humanoid = getParentModel();
        ModelPart[] limbs = {humanoid.leftArm, humanoid.rightArm, humanoid.leftLeg, humanoid.rightLeg};
        boolean slim = isSlimArm(limbs[0]);

        // 肉垫：掌心 1 块 + 三趾各 1 块
        ModelPart pads = PadsModel.pads(slim);
        String[] names = {"left_arm", "right_arm", "left_leg", "right_leg"};
        var padConsumer = buf.getBuffer(RenderType.entityCutoutNoCull(PadsModel.TEXTURE));
        for (int i = 0; i < limbs.length; i++) {
            ps.pushPose();
            limbs[i].translateAndRotate(ps);
            pads.getChild(names[i]).render(ps, padConsumer, light, OverlayTexture.NO_OVERLAY);
            ps.popPose();
        }

        // 爪尖：双臂 + 双腿各 3 根，脚部被盔甲靴覆盖时跳过
        boolean boots = !player.getItemBySlot(EquipmentSlot.FEET).isEmpty()
                && player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof ArmorItem;
        for (int i = 0; i < limbs.length; i++) {
            if (i >= 2 && boots) {
                continue;
            }
            ClawTipsModel.renderLimb(limbs[i], i, slim, false, ps, buf, light);
        }
    }

    /** 按手臂子树立方体的最大 X 向宽度判定粗细臂：≥3.5px 为宽臂（4px/多数形态），其余（含 3px 细臂与退化空壳）按细臂。 */
    public static boolean isSlimArm(ModelPart arm) {
        final float[] widest = {0.0F};
        arm.visit(new PoseStack(), (pose, name, random, cube) ->
                widest[0] = Math.max(widest[0], Math.abs(cube.maxX - cube.minX)));
        return widest[0] < 3.5F;
    }
}
