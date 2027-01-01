package winbeings.mixin.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import winbeings.client.firstperson.FirstPersonPlayerModelAccess;
import winbeings.client.fox.FoxBedrockPlayerAnimator;

@Mixin(PlayerModel.class)
public abstract class FoxPlayerModelMixin<T extends LivingEntity> extends HumanoidModel<T> implements FirstPersonPlayerModelAccess {
    @Shadow
    @Final
    private ModelPart cloak;

    private FoxPlayerModelMixin(ModelPart root) {
        super(root);
    }

    @Override
    public ModelPart winbeings$getCloak() {
        return this.cloak;
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
    private void winbeings$clearPreviousFoxPose(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        PlayerModel<?> model = (PlayerModel<?>) (Object) this;
        if (FoxBedrockPlayerAnimator.shouldAnimate(entity, ageInTicks)) {
            this.attackTime = 0.0F;
            this.leftArmPose = ArmPose.EMPTY;
            this.rightArmPose = ArmPose.EMPTY;
        }
        model.head.resetPose();
        model.body.resetPose();
        model.rightArm.resetPose();
        model.leftArm.resetPose();
        model.rightLeg.resetPose();
        model.leftLeg.resetPose();
        model.hat.resetPose();
        model.jacket.resetPose();
        model.rightSleeve.resetPose();
        model.leftSleeve.resetPose();
        model.rightPants.resetPose();
        model.leftPants.resetPose();
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void winbeings$applyFoxAnimation(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (FoxBedrockPlayerAnimator.shouldAnimate(entity, ageInTicks)) {
            this.attackTime = 0.0F;
            this.leftArmPose = ArmPose.EMPTY;
            this.rightArmPose = ArmPose.EMPTY;
        }
        FoxBedrockPlayerAnimator.apply((PlayerModel<?>) (Object) this, entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
    }
}
