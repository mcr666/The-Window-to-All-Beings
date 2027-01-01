package winbeings.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * 客户端配置。在模组构造函数中注册为 CLIENT 配置。
 */
public final class WBConfig {

    /** “渲染前腿”总开关：仅非人类（四足形态）第一人称生效；关闭后所有种族使用原版第一人称手臂 */
    public static final ModConfigSpec.BooleanValue RENDER_FORELEGS;
    public static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("client");
        RENDER_FORELEGS = builder
                .comment("Whether to render first-person forelegs/body for non-human (quadruped) races. When disabled, vanilla first-person arms are used for all races. Default: true")
                .translation("win_beings.configuration.render_forelegs")
                .define("renderForelegs", true);
        builder.pop();
        SPEC = builder.build();
    }

    public static boolean isRenderForelegsEnabled() {
        return !SPEC.isLoaded() || RENDER_FORELEGS.get();
    }

    private WBConfig() {
    }
}
