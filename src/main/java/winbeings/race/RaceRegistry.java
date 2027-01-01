package winbeings.race;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;

import winbeings.WinBeings;

/**
 * 种族注册表。种族定义两端写死，客户端界面与渲染直接查询。
 */
public final class RaceRegistry {
    public static final ResourceLocation HUMAN_ID = ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "human");
    public static final ResourceLocation FOX_ID = ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "fox");

    public static final Race HUMAN = new Race(
            HUMAN_ID,
            "race.win_beings.human.name",
            "race.win_beings.human.description",
            List.of(
                    "race.win_beings.human.trait.vanilla",
                    "race.win_beings.human.trait.cultivation"
            ),
            Items.PLAYER_HEAD,
            0,
            new RaceTraits(false, 0.0D, 0.0D, 0.0D, false, false, false, 1.0D, null));

    public static final Race FOX = new Race(
            FOX_ID,
            "race.win_beings.fox.name",
            "race.win_beings.fox.description",
            List.of(
                    "race.win_beings.common.trait.reach",
                    "race.win_beings.common.trait.attack",
                    "race.win_beings.common.trait.backpack",
                    "race.win_beings.common.trait.human_npc",
                    "race.win_beings.fox.trait.diet"
            ),
            Items.SWEET_BERRIES,
            1,
            new RaceTraits(true, 2.5D, 2.5D, 2.0D, true, true, true, 1.0D, "meat"));

    private static final Map<ResourceLocation, Race> BY_ID = new LinkedHashMap<>();
    private static final List<Race> ALL = new ArrayList<>();

    static {
        register(HUMAN);
        register(FOX);
    }

    private RaceRegistry() {
    }

    private static void register(Race race) {
        BY_ID.put(race.id(), race);
        ALL.add(race);
        ALL.sort(Comparator.comparingInt(Race::order));
    }

    public static Race get(ResourceLocation id) {
        return id == null ? null : BY_ID.get(id);
    }

    public static List<Race> all() {
        return List.copyOf(ALL);
    }
}
