package winbeings.mixin.client.firstperson;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.model.geom.ModelPart;

import winbeings.client.firstperson.FirstPersonPartAccess;

/**
 * ModelPart 隐藏支持（移植自 FPM 的 ModelPartMixin）。
 */
@Mixin(ModelPart.class)
public class FirstPersonModelPartMixin implements FirstPersonPartAccess {
    @Shadow
    public float z;
    @Shadow
    public boolean visible;

    private float winbeings$zCopy;
    private boolean winbeings$hidden;

    @Override
    public void winbeings$setHidden() {
        if (!winbeings$hidden) {
            winbeings$zCopy = this.z;
        }
        this.z = 5000.0F;
        winbeings$hidden = true;
        this.visible = false;
    }

    @Override
    public void winbeings$showAgain() {
        if (winbeings$hidden) {
            this.z = winbeings$zCopy;
            winbeings$hidden = false;
            this.visible = true;
        }
    }

    @Override
    public boolean winbeings$isHidden() {
        return winbeings$hidden;
    }

    @Inject(method = "setPos", at = @At("RETURN"))
    private void winbeings$keepHiddenZ(float x, float y, float z, CallbackInfo ci) {
        if (winbeings$hidden) {
            winbeings$zCopy = z;
            this.z = 5000.0F;
        }
    }

    @Inject(method = "copyFrom", at = @At("RETURN"))
    private void winbeings$keepHiddenAfterCopy(ModelPart modelPart, CallbackInfo ci) {
        if (winbeings$hidden) {
            winbeings$zCopy = this.z;
            this.z = 5000.0F;
        }
    }
}
