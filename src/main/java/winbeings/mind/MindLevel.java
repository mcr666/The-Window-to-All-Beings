package winbeings.mind;

import winbeings.config.WBServerConfig;

/**
 * 智力阶段：动物 / 原始 / 简单 / 智慧（妖精显示为“灵智”）。
 * 最高阶段内部统一为 WISE，仅按种族切换显示名称与描述。
 */
public enum MindLevel {
    ANIMAL("animal"),
    PRIMAL("primal"),
    SIMPLE("simple"),
    WISE("wise");

    private final String id;

    MindLevel(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    /** 进入该阶段所需的最低智力点数（以 0.01 点为单位），按服务端配置的各阶段需求累加。 */
    public int minPoints() {
        int primal = WBServerConfig.mindPrimalRequirement();
        int simple = WBServerConfig.mindSimpleRequirement();
        int wise = WBServerConfig.mindWiseRequirement();
        return switch (this) {
            case ANIMAL -> 0;
            case PRIMAL -> primal * MindData.SCALE;
            case SIMPLE -> (primal + simple) * MindData.SCALE;
            case WISE -> (primal + simple + wise) * MindData.SCALE;
        };
    }

    public boolean permits(MindLevel required) {
        return this.ordinal() >= required.ordinal();
    }

    public MindLevel next() {
        MindLevel[] values = values();
        int next = ordinal() + 1;
        return next < values.length ? values[next] : null;
    }

    /** 最高阶段在人类身上显示为“智慧”，妖精身上显示为“灵智”。 */
    public String displayKey(boolean nonHuman) {
        if (this == WISE && nonHuman) {
            return "screen.win_beings.spirit_review.stage.sapient";
        }
        return "screen.win_beings.spirit_review.stage." + id;
    }

    public String descriptionKey(boolean nonHuman) {
        if (this == WISE && nonHuman) {
            return "screen.win_beings.spirit_review.desc.sapient";
        }
        return "screen.win_beings.spirit_review.desc." + id;
    }

    public static MindLevel fromPoints(int points) {
        MindLevel result = ANIMAL;
        for (MindLevel level : values()) {
            if (points >= level.minPoints()) {
                result = level;
            }
        }
        return result;
    }

    public static MindLevel byId(String id) {
        if (id == null) {
            return null;
        }
        if ("sapient".equals(id)) {
            return WISE;
        }
        for (MindLevel level : values()) {
            if (level.id.equals(id)) {
                return level;
            }
        }
        return null;
    }
}
