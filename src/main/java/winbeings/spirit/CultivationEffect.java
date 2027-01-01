package winbeings.spirit;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * 修炼状态：拥有该状态时，每秒将 1 点原版经验值转化为 1 点灵力修炼值。
 */
public class CultivationEffect extends MobEffect {
    public CultivationEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x7196D0);
    }
}
