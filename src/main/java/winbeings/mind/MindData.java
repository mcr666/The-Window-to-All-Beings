package winbeings.mind;

import java.util.List;
import java.util.Set;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.ResourceLocation;

/**
 * 玩家智力数据。点数以 0.01 点为单位保存，避免自然增长（每秒 +0.05）产生浮点误差。
 */
public record MindData(int points, Set<ResourceLocation> visitedBiomes) {
    public static final int SCALE = 100;
    public static final MindData DEFAULT = new MindData(MindLevel.WISE.minPoints(), Set.of());

    public static final Codec<MindData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("points").orElse(0).forGetter(MindData::points),
            ResourceLocation.CODEC.listOf().fieldOf("visited_biomes").orElse(List.of())
                    .forGetter(data -> List.copyOf(data.visitedBiomes()))
    ).apply(instance, (points, biomes) -> new MindData(clamp(points), Set.copyOf(biomes))));

    public static int clamp(int points) {
        return Math.max(0, Math.min(MindLevel.WISE.minPoints(), points));
    }

    public MindLevel level() {
        return MindLevel.fromPoints(points);
    }

    /** 当前阶段内的进度（0~1），最高阶段恒为 1。 */
    public float progress() {
        MindLevel current = level();
        MindLevel next = current.next();
        if (next == null) {
            return 1.0F;
        }
        int span = next.minPoints() - current.minPoints();
        if (span <= 0) {
            return 1.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, (points - current.minPoints()) / (float) span));
    }
}
