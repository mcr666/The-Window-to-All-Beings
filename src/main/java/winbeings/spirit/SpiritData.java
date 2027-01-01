package winbeings.spirit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * 玩家灵力（修为）数据。
 */
public record SpiritData(String stageId, int levelInStage, int cultivationProgress, boolean humanForm,
                         float currentMana) {
    /** currentMana < 0 表示尚未初始化，读取时按上限补满。 */
    public static final SpiritData DEFAULT = new SpiritData("mortal", 0, 0, false, -1.0F);

    public static final Codec<SpiritData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("stage").orElse("mortal").forGetter(SpiritData::stageId),
            Codec.INT.fieldOf("level").orElse(0).forGetter(SpiritData::levelInStage),
            Codec.INT.fieldOf("cultivation").orElse(0).forGetter(SpiritData::cultivationProgress),
            Codec.BOOL.fieldOf("human_form").orElse(false).forGetter(SpiritData::humanForm),
            Codec.FLOAT.fieldOf("current_mana").orElse(-1.0F).forGetter(SpiritData::currentMana)
    ).apply(instance, SpiritData::new));

    public SpiritStage stage() {
        SpiritStage stage = SpiritStage.byId(stageId);
        return stage == null ? SpiritStage.MORTAL : stage;
    }

    public SpiritData withCurrentMana(float mana) {
        return new SpiritData(stageId, levelInStage, cultivationProgress, humanForm, mana);
    }

    public static SpiritData defaultFor(boolean nonHuman) {
        return nonHuman
                ? new SpiritData("beginner", 1, 0, false, -1.0F)
                : new SpiritData("mortal", 0, 0, false, -1.0F);
    }

    /** 总等级 = 已完成阶段最高等级之和 + 当前阶段等级。 */
    public int totalLevel(boolean nonHuman) {
        SpiritStage current = stage();
        SpiritStage stage = nonHuman ? SpiritStage.BEGINNER : SpiritStage.MORTAL;
        int sum = 0;
        while (stage != null && stage != current) {
            if (!stage.unlimited()) {
                sum += Math.max(0, stage.maxLevel());
            }
            stage = stage.nextFor(nonHuman);
        }
        return sum + levelInStage;
    }
}
