package winbeings.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import winbeings.race.RaceService;

@Mixin(CapeLayer.class)
public abstract class FoxCapeLayerMixin extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private FoxCapeLayerMixin(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer) {
        super(renderer);
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void winbeings$hideFoxCape(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
                                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch,
                                       CallbackInfo ci) {
        if (RaceService.isFoxForm(player)) {
            ci.cancel();
        }
    }
}
