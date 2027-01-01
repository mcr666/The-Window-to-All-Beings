package winbeings.client;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import winbeings.ability.AbilityService;
import winbeings.ability.SpiritAbility;
import winbeings.config.WBServerConfig;
import winbeings.mind.MindData;
import winbeings.mind.MindLevel;
import winbeings.mind.MindService;
import winbeings.race.Race;
import winbeings.race.RaceService;
import winbeings.registry.WBMobEffects;
import winbeings.spirit.SpiritData;
import winbeings.spirit.SpiritService;
import winbeings.spirit.SpiritStage;

/**
 * 述灵界面展示数据：种族、食性、智力（阶段与进度）、修为（阶段/等级）。
 */
public record SpiritTellerState(
        Component race,
        Component diet,
        Component intelligence,
        Component intelligenceProgress,
        Component spirit,
        Component abilitySystem,
        float experienceProgress,
        float cultivationProgress,
        boolean intelligenceComplete,
        boolean canCultivate,
        boolean mortalHuman
) {
    private static final Component UNKNOWN = Component.translatable("screen.win_beings.spirit_teller.unknown");
    private static final SpiritTellerState PLACEHOLDER =
            new SpiritTellerState(UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN, 0.0F, 0.0F, false, false, false);

    public static SpiritTellerState of(Player player) {
        Race race = player == null ? null : RaceService.getRace(player);
        if (race == null) {
            return PLACEHOLDER;
        }
        Component raceName = Component.translatable(race.nameKey());
        String dietTag = RaceService.effectiveDietTag(player);
        Component diet = Component.translatable("meat".equals(dietTag)
                ? "race.win_beings.diet.meat"
                : "race.win_beings.diet.omnivore");

        MindData mind = MindService.getData(player);
        MindLevel mindLevel = MindService.getLevel(player);
        Component intelligence = Component.translatable(mindLevel.displayKey(race.traits().nonHuman()));
        Component intelligenceProgress = intelligenceProgress(mind, mindLevel);

        SpiritData spiritData = SpiritService.getData(player);
        SpiritStage stage = spiritData.stage();
        boolean canCultivate = SpiritService.canCultivate(player);
        boolean cultivating = canCultivate && player.hasEffect(WBMobEffects.CULTIVATION);
        Component spirit = Component.translatable("screen.win_beings.spirit_teller.spirit_value",
                Component.translatable(stage.displayKey()), spiritData.levelInStage());
        int requiredXp = WBServerConfig.spiritXpPerLevel(stage);
        if (cultivating) {
            spirit = spirit.copy().append(Component.literal(" " + spiritData.cultivationProgress() + "/" + requiredXp));
        }
        float cultivationProgress = canCultivate && requiredXp > 0
                ? Math.min(1.0F, spiritData.cultivationProgress() / (float) requiredXp)
                : 0.0F;
        List<SpiritAbility> abilities = AbilityService.ownedAbilities(player);
        Component abilitySystem = abilities.isEmpty()
                ? Component.translatable("screen.win_beings.spirit_teller.ability_system.none")
                : AbilityService.joinAbilityNames(abilities);
        boolean mortalHuman = !race.traits().nonHuman() && stage == SpiritStage.MORTAL;
        return new SpiritTellerState(raceName, diet, intelligence, intelligenceProgress, spirit, abilitySystem,
                mind.progress(), cultivationProgress, mindLevel == MindLevel.WISE, canCultivate, mortalHuman);
    }

    /** 当前阶段内智力进度文本：“当前/所需”（以智力点为单位），最高阶段显示“已满”。 */
    private static Component intelligenceProgress(MindData mind, MindLevel level) {
        MindLevel next = level.next();
        if (next == null) {
            return Component.translatable("screen.win_beings.spirit_teller.intelligence.complete");
        }
        int current = Math.max(0, mind.points() - level.minPoints());
        int required = Math.max(1, next.minPoints() - level.minPoints());
        return Component.literal((current / MindData.SCALE) + "/" + (required / MindData.SCALE));
    }

    public boolean showIntelligenceHint() {
        return !intelligenceComplete;
    }
}
