package winbeings.clawthorn;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * 爪棘果效果数据（纯数据）：食用后是否已长出肉垫与爪尖。
 */
public record ClawthornData(boolean active) {
    public static final ClawthornData DEFAULT = new ClawthornData(false);
    public static final Codec<ClawthornData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.fieldOf("active").forGetter(ClawthornData::active)
    ).apply(instance, ClawthornData::new));

    public ClawthornData withActive(boolean value) {
        return new ClawthornData(value);
    }
}
