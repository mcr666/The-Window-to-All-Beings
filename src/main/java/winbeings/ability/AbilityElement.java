package winbeings.ability;

/**
 * 御灵系元素种类。御灵系能力以元素为单位获取，每个元素包含三个子能力，获得时随机拥有其中两个。
 */
public enum AbilityElement {
    METAL("metal"),
    WOOD("wood"),
    WATER("water"),
    FIRE("fire"),
    EARTH("earth");

    private final String id;

    AbilityElement(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public String displayKey() {
        return "ability.win_beings.element." + id;
    }

    public static AbilityElement byId(String id) {
        if (id == null) {
            return null;
        }
        for (AbilityElement element : values()) {
            if (element.id.equals(id)) {
                return element;
            }
        }
        return null;
    }
}
