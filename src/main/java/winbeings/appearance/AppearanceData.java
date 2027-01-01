package winbeings.appearance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * 玩家外观数据：六个部位的颜色（0xRRGGBB）与体型档位（0=75%，1=100%，2=125%）。
 */
public record AppearanceData(
        int primary,
        int secondary,
        int third,
        int iris,
        int pupil,
        int pawPads,
        int size
) {
    public static final int SIZE_SMALL = 0;
    public static final int SIZE_NORMAL = 1;
    public static final int SIZE_LARGE = 2;
    private static final double[] SIZE_SCALES = {0.75D, 1.0D, 1.25D};

    public static final int DEFAULT_PRIMARY = 0xE8782B;
    public static final int DEFAULT_SECONDARY = 0xF0F0F0;
    public static final int DEFAULT_THIRD = 0x606160;
    public static final int DEFAULT_IRIS = 0xCDD3CD;
    public static final int DEFAULT_PUPIL = 0x5A8F7C;
    public static final int DEFAULT_PAW_PADS = 0xBD6464;

    public static final AppearanceData DEFAULT = new AppearanceData(
            DEFAULT_PRIMARY, DEFAULT_SECONDARY, DEFAULT_THIRD, DEFAULT_IRIS, DEFAULT_PUPIL, DEFAULT_PAW_PADS, SIZE_NORMAL);

    public static final Codec<AppearanceData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("primary").orElse(DEFAULT_PRIMARY).forGetter(AppearanceData::primary),
            Codec.INT.fieldOf("secondary").orElse(DEFAULT_SECONDARY).forGetter(AppearanceData::secondary),
            Codec.INT.fieldOf("third").orElse(DEFAULT_THIRD).forGetter(AppearanceData::third),
            Codec.INT.fieldOf("iris").orElse(DEFAULT_IRIS).forGetter(AppearanceData::iris),
            Codec.INT.fieldOf("pupil").orElse(DEFAULT_PUPIL).forGetter(AppearanceData::pupil),
            Codec.INT.fieldOf("paw_pads").orElse(DEFAULT_PAW_PADS).forGetter(AppearanceData::pawPads),
            Codec.INT.fieldOf("size").orElse(SIZE_NORMAL).forGetter(AppearanceData::size)
    ).apply(instance, AppearanceData::new));

    public int color(AppearancePart part) {
        return switch (part) {
            case PUPIL -> pupil;
            case IRIS -> iris;
            case PRIMARY -> primary;
            case SECONDARY -> secondary;
            case THIRD -> third;
            case PAW_PADS -> pawPads;
        };
    }

    public AppearanceData withColor(AppearancePart part, int color) {
        int rgb = color & 0xFFFFFF;
        return switch (part) {
            case PUPIL -> new AppearanceData(primary, secondary, third, iris, rgb, pawPads, size);
            case IRIS -> new AppearanceData(primary, secondary, third, rgb, pupil, pawPads, size);
            case PRIMARY -> new AppearanceData(rgb, secondary, third, iris, pupil, pawPads, size);
            case SECONDARY -> new AppearanceData(primary, rgb, third, iris, pupil, pawPads, size);
            case THIRD -> new AppearanceData(primary, secondary, rgb, iris, pupil, pawPads, size);
            case PAW_PADS -> new AppearanceData(primary, secondary, third, iris, pupil, rgb, size);
        };
    }

    public AppearanceData withSize(int newSize) {
        return new AppearanceData(primary, secondary, third, iris, pupil, pawPads, clampSize(newSize));
    }

    public double sizeScale() {
        return SIZE_SCALES[clampSize(size)];
    }

    public static int clampSize(int size) {
        return Math.max(SIZE_SMALL, Math.min(SIZE_LARGE, size));
    }

    public static AppearanceData sanitize(AppearanceData data) {
        return new AppearanceData(
                data.primary() & 0xFFFFFF,
                data.secondary() & 0xFFFFFF,
                data.third() & 0xFFFFFF,
                data.iris() & 0xFFFFFF,
                data.pupil() & 0xFFFFFF,
                data.pawPads() & 0xFFFFFF,
                clampSize(data.size()));
    }
}
