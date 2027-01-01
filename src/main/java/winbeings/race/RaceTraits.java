package winbeings.race;

/**
 * 种族规则数据。数值为 0 或 false 时表示不启用对应修饰。
 */
public record RaceTraits(
        boolean nonHuman,
        double blockInteractionRange,
        double entityInteractionRange,
        double attackDamageBonus,
        boolean restrictBackpack,
        boolean blocksNpcInteraction,
        boolean fearedByHumans,
        double scale,
        String dietTag
) {
}
