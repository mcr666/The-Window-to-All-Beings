package winbeings.ability;

/**
 * 灵力能力系别。
 */
public enum AbilityCategory {
    YULING("yuling"),
    CREATION("creation"),
    LOCKING("locking"),
    LIFEBEING("life"),
    MIND("mind"),
    SPACE("space");

    private final String id;

    AbilityCategory(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public String displayKey() {
        return "ability.win_beings.category." + id;
    }
}
