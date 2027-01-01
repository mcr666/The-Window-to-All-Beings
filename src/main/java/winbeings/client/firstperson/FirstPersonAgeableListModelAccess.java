package winbeings.client.firstperson;

import net.minecraft.client.model.geom.ModelPart;

/** 暴露 AgeableListModel 的头部部件列表（移植自 FPM 的 AgeableListModelAccess）。 */
public interface FirstPersonAgeableListModelAccess {

    Iterable<ModelPart> winbeings$headParts();
}
