package winbeings.mixin.client.firstperson;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.geom.ModelPart;

import winbeings.client.firstperson.FirstPersonAgeableListModelAccess;

/**
 * 暴露 AgeableListModel 的头部部件（移植自 FPM 的 AgeableListModelMixin）。
 */
@Mixin(AgeableListModel.class)
public abstract class FirstPersonAgeableListModelMixin implements FirstPersonAgeableListModelAccess {

    @Shadow
    public abstract Iterable<ModelPart> headParts();

    @Override
    public Iterable<ModelPart> winbeings$headParts() {
        return headParts();
    }
}
