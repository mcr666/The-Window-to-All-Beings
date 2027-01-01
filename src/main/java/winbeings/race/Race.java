package winbeings.race;

import java.util.List;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/**
 * 种族定义（纯数据）。
 */
public record Race(
        ResourceLocation id,
        String nameKey,
        String descriptionKey,
        List<String> traitKeys,
        Item icon,
        int order,
        RaceTraits traits
) {
}
