package winbeings.ability;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Mob;

/**
 * 清洗对生物的效果：临时取消 AI，到期后恢复原有 AI 状态。
 * 截止时间与原状态保存在实体持久化数据中，跨区块卸载/服务器重启仍可恢复。
 */
public final class CleanseHelper {
    private static final String TAG_UNTIL = "win_beings_cleanse_until";
    private static final String TAG_PREV_NOAI = "win_beings_cleanse_prev_noai";

    private CleanseHelper() {
    }

    public static void applyToMob(Mob mob, long durationTicks) {
        CompoundTag tag = mob.getPersistentData();
        boolean previousNoAi = tag.contains(TAG_UNTIL) ? tag.getBoolean(TAG_PREV_NOAI) : mob.isNoAi();
        tag.putLong(TAG_UNTIL, mob.level().getGameTime() + durationTicks);
        tag.putBoolean(TAG_PREV_NOAI, previousNoAi);
        mob.setNoAi(true);
    }

    public static void tickMob(Mob mob) {
        CompoundTag tag = mob.getPersistentData();
        if (!tag.contains(TAG_UNTIL)) {
            return;
        }
        if (mob.level().getGameTime() < tag.getLong(TAG_UNTIL)) {
            return;
        }
        mob.setNoAi(tag.getBoolean(TAG_PREV_NOAI));
        tag.remove(TAG_UNTIL);
        tag.remove(TAG_PREV_NOAI);
    }
}
