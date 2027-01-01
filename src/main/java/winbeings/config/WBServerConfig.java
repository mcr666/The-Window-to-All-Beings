package winbeings.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import winbeings.spirit.SpiritStage;

/**
 * 服务端配置。在模组构造函数中注册为 SERVER 配置（随世界存档并同步到客户端）。
 */
public final class WBServerConfig {
    public static final ModConfigSpec.IntValue MIND_PRIMAL_REQUIREMENT;
    public static final ModConfigSpec.IntValue MIND_SIMPLE_REQUIREMENT;
    public static final ModConfigSpec.IntValue MIND_WISE_REQUIREMENT;

    public static final ModConfigSpec.IntValue SPIRIT_BEGINNER_XP;
    public static final ModConfigSpec.IntValue SPIRIT_BEAST_XP;
    public static final ModConfigSpec.IntValue SPIRIT_YAOGUAI_XP;
    public static final ModConfigSpec.IntValue SPIRIT_TAOIST_XP;
    public static final ModConfigSpec.IntValue SPIRIT_HALF_IMMORTAL_XP;
    public static final ModConfigSpec.IntValue SPIRIT_IMMORTAL_XP;
    public static final ModConfigSpec.IntValue SPIRIT_DEMIGOD_XP;
    public static final ModConfigSpec.IntValue SPIRIT_GOD_XP;

    public static final ModConfigSpec.BooleanValue ENABLE_REACH_MODIFICATION;
    public static final ModConfigSpec.BooleanValue ENABLE_INVENTORY_MODIFICATION;
    public static final ModConfigSpec.BooleanValue ALLOW_BODY_SIZE_ADJUSTMENT;

    public static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("mind");
        MIND_PRIMAL_REQUIREMENT = builder
                .comment("动物阶段升至原始阶段所需的智力点数。默认：100")
                .defineInRange("primalRequirement", 100, 1, 1_000_000);
        MIND_SIMPLE_REQUIREMENT = builder
                .comment("原始阶段升至简单阶段所需的智力点数。默认：250")
                .defineInRange("simpleRequirement", 250, 1, 1_000_000);
        MIND_WISE_REQUIREMENT = builder
                .comment("简单阶段升至最高智力阶段所需的智力点数（人类显示为智慧，妖精显示为灵智）。默认：1000")
                .defineInRange("wiseRequirement", 1000, 1, 1_000_000);
        builder.pop();

        builder.push("spirit");
        SPIRIT_BEGINNER_XP = builder
                .comment("初心阶段每升一级所需的灵力修炼值（每秒消耗 1 点原版经验值转化 1 点修炼值）。默认：100")
                .defineInRange("beginnerXpPerLevel", 100, 1, 1_000_000);
        SPIRIT_BEAST_XP = builder
                .comment("妖兽阶段每升一级所需的灵力修炼值。默认：250")
                .defineInRange("beastXpPerLevel", 250, 1, 1_000_000);
        SPIRIT_YAOGUAI_XP = builder
                .comment("妖精阶段每升一级所需的灵力修炼值。默认：500")
                .defineInRange("yaoguaiXpPerLevel", 500, 1, 1_000_000);
        SPIRIT_TAOIST_XP = builder
                .comment("道士阶段每升一级所需的灵力修炼值。默认：500")
                .defineInRange("taoistXpPerLevel", 500, 1, 1_000_000);
        SPIRIT_HALF_IMMORTAL_XP = builder
                .comment("半仙阶段每升一级所需的灵力修炼值。默认：1000")
                .defineInRange("halfImmortalXpPerLevel", 1000, 1, 1_000_000);
        SPIRIT_IMMORTAL_XP = builder
                .comment("仙阶段每升一级所需的灵力修炼值。默认：2000")
                .defineInRange("immortalXpPerLevel", 2000, 1, 1_000_000);
        SPIRIT_DEMIGOD_XP = builder
                .comment("半神阶段每升一级所需的灵力修炼值。默认：5000")
                .defineInRange("demigodXpPerLevel", 5000, 1, 1_000_000);
        SPIRIT_GOD_XP = builder
                .comment("神阶段每升一级所需的灵力修炼值。默认：10000")
                .defineInRange("godXpPerLevel", 10000, 1, 1_000_000);
        builder.pop();

        builder.push("modifications");
        ENABLE_REACH_MODIFICATION = builder
                .comment("是否启用种族/灵力系统对触及距离（方块与实体交互距离）的修改。默认：true")
                .define("enableReachModification", true);
        ENABLE_INVENTORY_MODIFICATION = builder
                .comment("是否启用种族/灵力系统对背包空间的修改（关闭后非人类不再锁定背包格，也不保留灵质空间）。默认：true")
                .define("enableInventoryModification", true);
        ALLOW_BODY_SIZE_ADJUSTMENT = builder
                .comment("是否允许玩家在外观界面调整体型（关闭后所有非人类体型固定为 100%）。默认：true")
                .define("allowBodySizeAdjustment", true);
        builder.pop();

        SPEC = builder.build();
    }

    public static int mindPrimalRequirement() {
        return SPEC.isLoaded() ? MIND_PRIMAL_REQUIREMENT.get() : 100;
    }

    public static int mindSimpleRequirement() {
        return SPEC.isLoaded() ? MIND_SIMPLE_REQUIREMENT.get() : 250;
    }

    public static int mindWiseRequirement() {
        return SPEC.isLoaded() ? MIND_WISE_REQUIREMENT.get() : 1000;
    }

    public static int spiritXpPerLevel(SpiritStage stage) {
        if (stage == null || stage == SpiritStage.MORTAL) {
            return 0;
        }
        if (!SPEC.isLoaded()) {
            return defaultSpiritXp(stage);
        }
        return switch (stage) {
            case MORTAL -> 0;
            case BEGINNER -> SPIRIT_BEGINNER_XP.get();
            case BEAST -> SPIRIT_BEAST_XP.get();
            case YAOGUAI -> SPIRIT_YAOGUAI_XP.get();
            case TAOIST -> SPIRIT_TAOIST_XP.get();
            case HALF_IMMORTAL -> SPIRIT_HALF_IMMORTAL_XP.get();
            case IMMORTAL -> SPIRIT_IMMORTAL_XP.get();
            case DEMIGOD -> SPIRIT_DEMIGOD_XP.get();
            case GOD -> SPIRIT_GOD_XP.get();
        };
    }

    private static int defaultSpiritXp(SpiritStage stage) {
        return switch (stage) {
            case MORTAL -> 0;
            case BEGINNER -> 100;
            case BEAST -> 250;
            case YAOGUAI, TAOIST -> 500;
            case HALF_IMMORTAL -> 1000;
            case IMMORTAL -> 2000;
            case DEMIGOD -> 5000;
            case GOD -> 10000;
        };
    }

    public static boolean enableReachModification() {
        return !SPEC.isLoaded() || ENABLE_REACH_MODIFICATION.get();
    }

    public static boolean enableInventoryModification() {
        return !SPEC.isLoaded() || ENABLE_INVENTORY_MODIFICATION.get();
    }

    public static boolean allowBodySizeAdjustment() {
        return !SPEC.isLoaded() || ALLOW_BODY_SIZE_ADJUSTMENT.get();
    }

    private WBServerConfig() {
    }
}
