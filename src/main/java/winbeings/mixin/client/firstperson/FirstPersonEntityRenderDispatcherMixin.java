package winbeings.mixin.client.firstperson;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.Vec3;

import winbeings.client.firstperson.FirstPersonLogic;

/**
 * 第一人称阴影跟随身体偏移，并隐藏相机实体的碰撞箱（移植自 FPM 的 RenderDispatcherMixin）。
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class FirstPersonEntityRenderDispatcherMixin {

    private static boolean winbeings$isFirstPersonCameraEntity(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        return entity == mc.getCameraEntity() && mc.options.getCameraType() == CameraType.FIRST_PERSON;
    }

    @Redirect(method = "renderShadow", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;lerp(DDD)D", ordinal = 0))
    private static double winbeings$shadowOffsetX(double delta, double start, double end, PoseStack poseStack,
            MultiBufferSource buffer, Entity entity, float opacity, float tickDelta, LevelReader level, float radius) {
        if (winbeings$isFirstPersonCameraEntity(entity)) {
            return Mth.lerp(delta, start, end) + FirstPersonLogic.getInstance().getOffset().x;
        }
        return Mth.lerp(delta, start, end);
    }

    @Redirect(method = "renderShadow", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;lerp(DDD)D", ordinal = 2))
    private static double winbeings$shadowOffsetZ(double delta, double start, double end, PoseStack poseStack,
            MultiBufferSource buffer, Entity entity, float opacity, float tickDelta, LevelReader level, float radius) {
        if (winbeings$isFirstPersonCameraEntity(entity)) {
            return Mth.lerp(delta, start, end) + FirstPersonLogic.getInstance().getOffset().z;
        }
        return Mth.lerp(delta, start, end);
    }

    @Inject(
            method = "renderShadow",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/vertex/PoseStack;last()Lcom/mojang/blaze3d/vertex/PoseStack$Pose;",
                    shift = Shift.BEFORE
            )
    )
    private static void winbeings$moveFirstPersonShadow(PoseStack poseStack, MultiBufferSource buffer, Entity entity,
            float opacity, float tickDelta, LevelReader level, float radius, CallbackInfo ci) {
        if (!winbeings$isFirstPersonCameraEntity(entity)) {
            return;
        }
        Vec3 offset = FirstPersonLogic.getInstance().getOffset();
        poseStack.translate(offset.x, offset.y, offset.z);
    }

    @Inject(method = "renderHitbox", at = @At("HEAD"), cancellable = true)
    private static void winbeings$hideFirstPersonHitbox(PoseStack poseStack, VertexConsumer buffer, Entity entity,
            float red, float green, float blue, float alpha, CallbackInfo ci) {
        if (winbeings$isFirstPersonCameraEntity(entity)) {
            ci.cancel();
        }
    }
}
