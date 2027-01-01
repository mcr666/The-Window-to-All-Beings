package winbeings.ability;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * 玩家灵力能力数据（纯数据）：已拥有能力 id 列表与当前选中的主动能力 id。
 */
public record AbilityData(List<String> owned, String selected) {
    public static final AbilityData DEFAULT = new AbilityData(List.of(), "");

    public static final Codec<AbilityData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.listOf().fieldOf("owned").orElse(List.of()).forGetter(AbilityData::owned),
            Codec.STRING.fieldOf("selected").orElse("").forGetter(AbilityData::selected)
    ).apply(instance, AbilityData::new));

    public AbilityData {
        owned = List.copyOf(owned);
        selected = selected == null ? "" : selected;
    }

    public boolean has(String abilityId) {
        return owned.contains(abilityId);
    }

    public AbilityData withSelected(String newSelected) {
        return new AbilityData(owned, newSelected);
    }
}
