package winbeings.client.firstperson;

import net.minecraft.client.model.geom.ModelPart;

/** 暴露 PlayerModel 的披风部件（移植自 FPM 的 PlayerModelAccess，游泳时需隐藏）。 */
public interface FirstPersonPlayerModelAccess {

    ModelPart winbeings$getCloak();
}
