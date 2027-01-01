package winbeings.block;

import com.mojang.serialization.MapCodec;

import net.minecraft.world.level.block.BaseEntityBlock;

/**
 * 诅咒捕兽夹：与普通捕兽夹相同的困住与伤害逻辑，
 * 但额外封锁被困玩家的破坏、放置方块与灵力使用，并施加失明效果。
 */
public class CursedBearTrapBlock extends BearTrapBlock {

    public static final MapCodec<CursedBearTrapBlock> CODEC = simpleCodec(CursedBearTrapBlock::new);

    public CursedBearTrapBlock(Properties properties) {
        super(properties, true);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
