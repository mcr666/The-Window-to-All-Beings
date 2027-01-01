package winbeings.mixin.client.firstperson;

import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import winbeings.client.firstperson.FirstPersonLogic;
import winbeings.client.firstperson.FirstPersonManager;

/**
 * 第一人称渲染本地玩家身体（移植自 FPM 的 WorldRendererMixin）。
 *
 * <p>在原版实体渲染结束后触发一次相机实体的渲染，期间置 renderingPlayer=true，
 * 让模型/图层隐藏头部与头盔，并配合 PlayerRenderer 偏移把身体放到相机后方。
 */
@Mixin(LevelRenderer.class)
public abstract class FirstPersonLevelRendererMixin {
    @Shadow
    private RenderBuffers renderBuffers;

    @Shadow
    private void renderEntity(Entity entity, double cameraX, double cameraY, double cameraZ, float tickDelta,
            PoseStack matrices, MultiBufferSource buffer) {
    }

    @Inject(
            method = "renderLevel",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/LevelRenderer;checkPoseStack(Lcom/mojang/blaze3d/vertex/PoseStack;)V",
                    ordinal = 0
            )
    )
    private void winbeings$renderFirstPersonPlayer(DeltaTracker deltaTracker, boolean renderBlockOutline, Camera camera,
            GameRenderer gameRenderer, LightTexture lightTexture, Matrix4f frustumMatrix, Matrix4f projectionMatrix,
            CallbackInfo ci) {
        if (camera.isDetached() || !FirstPersonLogic.getInstance().shouldApplyThirdPerson(false)) {
            return;
        }
        Vec3 cameraPos = camera.getPosition();
        MultiBufferSource.BufferSource buffer = this.renderBuffers.bufferSource();
        FirstPersonManager.setRenderingPlayer(true);
        renderEntity(camera.getEntity(), cameraPos.x(), cameraPos.y(), cameraPos.z(),
                deltaTracker.getGameTimeDeltaPartialTick(false), new PoseStack(), buffer);
        FirstPersonManager.setRenderingPlayer(false);
    }
}
