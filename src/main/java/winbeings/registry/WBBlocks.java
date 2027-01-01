package winbeings.registry;

import java.util.Set;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import winbeings.WinBeings;
import winbeings.block.BearTrapBlock;
import winbeings.block.BearTrapBlockEntity;
import winbeings.block.CursedBearTrapBlock;

/**
 * 本模组的方块与方块实体注册。
 */
public final class WBBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(WinBeings.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, WinBeings.MODID);

    /** 捕兽夹：困住非人类生物与兽形玩家，每 2 秒造成 1 点伤害。 */
    public static final DeferredBlock<BearTrapBlock> BEAR_TRAP =
            BLOCKS.register("bear_trap", () -> new BearTrapBlock(trapProperties()));

    /** 诅咒捕兽夹：额外封锁被困玩家的破坏、放置与灵力使用，并施加失明效果。 */
    public static final DeferredBlock<CursedBearTrapBlock> CURSED_BEAR_TRAP =
            BLOCKS.register("cursed_bear_trap", () -> new CursedBearTrapBlock(trapProperties()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BearTrapBlockEntity>> BEAR_TRAP_BE =
            BLOCK_ENTITIES.register("bear_trap", () -> new BlockEntityType<>(
                    BearTrapBlockEntity::new, Set.of(WBBlocks.BEAR_TRAP.get(), WBBlocks.CURSED_BEAR_TRAP.get()), null));

    /** 捕兽夹方块属性：挖掘时间与铁栅栏一致（硬度 5.0、需镐挖掘、爆炸抗性 6.0）。 */
    private static Block.Properties trapProperties() {
        return Block.Properties.of()
                .mapColor(MapColor.METAL)
                .requiresCorrectToolForDrops()
                .strength(5.0F, 6.0F)
                .sound(SoundType.METAL)
                .noOcclusion();
    }

    private WBBlocks() {
    }
}
