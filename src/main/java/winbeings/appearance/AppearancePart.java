package winbeings.appearance;

/**
 * 外观调色部位。
 */
public enum AppearancePart {
    PUPIL("pupil"),
    IRIS("iris"),
    PRIMARY("primary"),
    SECONDARY("secondary"),
    THIRD("third"),
    PAW_PADS("paw_pads");

    private final String id;

    AppearancePart(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public String nameKey() {
        return "screen.win_beings.appearance.part." + id;
    }
}
