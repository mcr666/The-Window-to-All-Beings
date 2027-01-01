package winbeings.block;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import winbeings.registry.WBBlocks;
import winbeings.race.RaceService;
import winbeings.spirit.SpiritService;

/**
 * 捕兽夹方块（移植自 Trapcraft 的 BearTrapBlock）：
 * 可踩入触发，困住非人类生物与兽形玩家；右键可手动收起未夹住实体的夹子。
 * 诅咒变种（{@link CursedBearTrapBlock}）额外封锁被困玩家的破坏、放置与灵力使用，并施加失明。
 */
public class BearTrapBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {

    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final BooleanProperty TRIGGERED = BooleanProperty.create("triggered");
    protected static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 2.0D, 16.0D);

    public static final MapCodec<BearTrapBlock> CODEC = simpleCodec(BearTrapBlock::new);

    private final boolean cursed;

    public BearTrapBlock(Properties properties) {
        this(properties, false);
    }

    protected BearTrapBlock(Properties properties, boolean cursed) {
        super(properties);
        this.cursed = cursed;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(TRIGGERED, Boolean.FALSE)
                .setValue(WATERLOGGED, Boolean.FALSE));
    }

    /** 是否为诅咒捕兽夹。 */
    public boolean isCursed() {
        return this.cursed;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BearTrapBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, WBBlocks.BEAR_TRAP_BE.get(), BearTrapBlockEntity::tick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(TRIGGERED)) {
            if (level.isClientSide) {
                return InteractionResult.SUCCESS;
            }

            BearTrapBlockEntity bearTrap = (BearTrapBlockEntity) level.getBlockEntity(pos);
            if (bearTrap == null || !bearTrap.hasTrappedEntity()) {
                level.setBlock(pos, state.setValue(TRIGGERED, Boolean.FALSE), 3);
            }

            return InteractionResult.SUCCESS;
        }

        return InteractionResult.PASS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (state.getValue(TRIGGERED) || !canTrap(entity) || level.isClientSide) {
            return;
        }

        level.setBlock(pos, state.setValue(TRIGGERED, Boolean.TRUE), 3);
        if (level.getBlockEntity(pos) instanceof BearTrapBlockEntity bearTrap) {
            bearTrap.setTrappedEntity((LivingEntity) entity);
        }
    }

    /** 可被捕兽夹困住：所有生物；玩家仅限非人类兽形（创造与旁观豁免）。 */
    private static boolean canTrap(Entity entity) {
        if (entity instanceof Mob) {
            return entity.isAlive();
        }
        if (entity instanceof Player player) {
            return !player.isSpectator() && !player.isCreative()
                    && RaceService.isNonHuman(player) && !SpiritService.isHumanForm(player);
        }
        return false;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof BearTrapBlockEntity bearTrap) {
                bearTrap.setTrappedEntity(null);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction facing, BlockState facingState, LevelAccessor level, BlockPos currentPos, BlockPos facingPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(currentPos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }

        return facing == Direction.DOWN && !state.canSurvive(level, currentPos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, facing, facingState, level, currentPos, facingPos);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState fluid = context.getLevel().getFluidState(context.getClickedPos());
        return this.defaultBlockState().setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(TRIGGERED) ? 15 : 0;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TRIGGERED, WATERLOGGED);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return state.getValue(TRIGGERED);
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return state.getValue(TRIGGERED) ? 15 : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return side == Direction.UP ? state.getSignal(level, pos, side) : 0;
    }
}
