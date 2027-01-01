package winbeings.spirit;

/**
 * 灵力阶段。括号里的 lv.N 为该阶段内的最高等级，神阶段无上限（maxLevel = -1）。
 */
public enum SpiritStage {
    MORTAL("mortal", 0, RaceMask.HUMAN),
    BEGINNER("beginner", 3, RaceMask.ANY),
    BEAST("beast", 5, RaceMask.NON_HUMAN),
    YAOGUAI("yaoguai", 10, RaceMask.NON_HUMAN),
    TAOIST("taoist", 10, RaceMask.HUMAN),
    HALF_IMMORTAL("half_immortal", 20, RaceMask.ANY),
    IMMORTAL("immortal", 50, RaceMask.ANY),
    DEMIGOD("demigod", 100, RaceMask.ANY),
    GOD("god", -1, RaceMask.ANY);

    public enum RaceMask {
        ANY,
        HUMAN,
        NON_HUMAN
    }

    private final String id;
    private final int maxLevel;
    private final RaceMask mask;

    SpiritStage(String id, int maxLevel, RaceMask mask) {
        this.id = id;
        this.maxLevel = maxLevel;
        this.mask = mask;
    }

    public String id() {
        return id;
    }

    public int maxLevel() {
        return maxLevel;
    }

    public boolean unlimited() {
        return maxLevel < 0;
    }

    public boolean allows(boolean nonHuman) {
        return mask == RaceMask.ANY || (mask == RaceMask.NON_HUMAN) == nonHuman;
    }

    /** 沿枚举顺序找到下一个该种族可进入的阶段（自动跳过种族专属阶段）。 */
    public SpiritStage nextFor(boolean nonHuman) {
        SpiritStage[] values = values();
        for (int i = ordinal() + 1; i < values.length; i++) {
            if (values[i].allows(nonHuman)) {
                return values[i];
            }
        }
        return null;
    }

    public String displayKey() {
        return "screen.win_beings.spirit_review.spirit." + id;
    }

    public String descriptionKey() {
        return "screen.win_beings.spirit_review.spirit_desc." + id;
    }

    public static SpiritStage byId(String id) {
        if (id == null) {
            return null;
        }
        for (SpiritStage stage : values()) {
            if (stage.id.equals(id)) {
                return stage;
            }
        }
        return null;
    }
}
