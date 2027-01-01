package winbeings.mixin.client.firstperson;

import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.VillagerHeadModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Shulker;

import winbeings.client.firstperson.FirstPersonAgeableListModelAccess;
import winbeings.client.firstperson.FirstPersonLogic;
import winbeings.client.firstperson.FirstPersonManager;
import winbeings.client.firstperson.FirstPersonPartAccess;
import winbeings.client.firstperson.FirstPersonPlayerModelAccess;

/**
 * 第一人称渲染玩家身体时隐藏头部/帽子等部件（移植自 FPM 的 LivingEntityRendererMixin）。
 */
@Mixin(LivingEntityRenderer.class)
public abstract class FirstPersonLivingEntityRendererMixin {

    private static final List<Runnable> winbeings$revert = new ArrayList<>();

    @Inject(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V",
                    shift = At.Shift.AFTER
            ),
            cancellable = true
    )
    private void winbeings$hideFirstPersonParts(LivingEntity livingEntity, float entityYaw, float partialTick,
            PoseStack poseStack, MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        if (!winbeings$revert.isEmpty()) {
            for (Runnable r : winbeings$revert) {
                r.run();
            }
            winbeings$revert.clear();
        }
        if (!FirstPersonManager.isRenderingPlayer()) {
            return;
        }
        if (livingEntity instanceof Shulker) {
            return;
        }
        EntityModel<LivingEntity> model = this.getModel();
        boolean headHidden = false;
        if (model instanceof FirstPersonAgeableListModelAccess ageable) {
            ageable.winbeings$headParts().forEach(part -> {
                FirstPersonPartAccess access = (FirstPersonPartAccess) (Object) part;
                access.winbeings$setHidden();
                winbeings$revert.add(access::winbeings$showAgain);
            });
            headHidden = true;
        }
        if (model instanceof HeadedModel headed) {
            FirstPersonPartAccess access = (FirstPersonPartAccess) (Object) headed.getHead();
            access.winbeings$setHidden();
            winbeings$revert.add(access::winbeings$showAgain);
            headHidden = true;
        }
        if (model instanceof VillagerHeadModel villagerHead) {
            villagerHead.hatVisible(false);
            winbeings$revert.add(() -> villagerHead.hatVisible(true));
        }
        if (model instanceof PlayerModel<?> playerModel) {
            headHidden = true;
            FirstPersonPartAccess hatAccess = (FirstPersonPartAccess) (Object) playerModel.hat;
            hatAccess.winbeings$setHidden();
            winbeings$revert.add(hatAccess::winbeings$showAgain);
        }
        if (livingEntity instanceof AbstractClientPlayer player && model instanceof PlayerModel<?> playerModel
                && FirstPersonLogic.getInstance().isSwimming(player)) {
            FirstPersonPartAccess bodyAccess = (FirstPersonPartAccess) (Object) playerModel.body;
            bodyAccess.winbeings$setHidden();
            winbeings$revert.add(bodyAccess::winbeings$showAgain);
            FirstPersonPartAccess cloakAccess = (FirstPersonPartAccess) (Object) ((FirstPersonPlayerModelAccess) (Object) playerModel)
                    .winbeings$getCloak();
            cloakAccess.winbeings$setHidden();
            winbeings$revert.add(cloakAccess::winbeings$showAgain);
        }
        if (!headHidden) {
            // 没能隐藏头部（比如无头生物或出现异常），直接取消这次第一人称渲染
            poseStack.popPose();
            ci.cancel();
        }
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void winbeings$restoreFirstPersonParts(LivingEntity livingEntity, float entityYaw, float partialTick,
            PoseStack poseStack, MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        if (!winbeings$revert.isEmpty()) {
            for (Runnable r : winbeings$revert) {
                r.run();
            }
            winbeings$revert.clear();
        }
        FirstPersonManager.setRenderingPlayer(false);
    }

    @Shadow
    public abstract EntityModel<LivingEntity> getModel();
}
