package winbeings.client.firstperson;

/**
 * ModelPart 的隐藏状态访问口（移植自 FPM 的 ModelPartBase）。
 *
 * <p>隐藏时把 z 推到 5000 并置 visible=false，避免渲染；showAgain 恢复原状态。
 */
public interface FirstPersonPartAccess {

    void winbeings$setHidden();

    void winbeings$showAgain();

    boolean winbeings$isHidden();
}
