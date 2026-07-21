package net.vulpixass.aerocali.content.block.custom.nav_tracker;

import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import com.simibubi.create.foundation.block.IBE;
import dev.simulated_team.simulated.content.blocks.nav_table.NavTableBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.NameTagItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.vulpixass.aerocali.content.AerocaliBlockEntities;
import net.vulpixass.aerocali.content.item.custom.NavigationElementItem;
import net.vulpixass.aerocali.content.item.data.NavTargetData;
import net.vulpixass.aerocali.data.AerocaliDataComponents;
import net.vulpixass.aerocali.util.config.AerocaliAllConfigs;
import net.vulpixass.aerocali.util.enums.TrackerMode;

public class NavigationTrackerBlock extends DirectionalKineticBlock implements IBE<NavigationTrackerBlockEntity> {
    public static final VoxelShape BASE = Shapes.or(
            Block.box(0, 0.1, 0, 16, 2.1, 16),
            Block.box(4, -5.9, 4, 12, -2.9, 12),
            Block.box(2, -2.9, 2, 14, 0.1, 14),
            Block.box(-4, 0.1, 6.4, 0, 2.1, 9.6),
            Block.box(6.5, 0.1, 16, 9.7, 2.1, 20),
            Block.box(6.4, 0.1, -4, 9.6, 2.1, 0),
            Block.box(16, 0.1, 6.2, 20, 2.1, 9.4),
            Block.box(-1, 2.1, -1, 17, 3.1, 17),
            Block.box(2, 3.1, 2, 14, 8.1, 14),
            Block.box(6, 5.1, 14, 10, 6.1, 17),
            Block.box(6, 5.1, -1, 10, 6.1, 2),
            Block.box(-1, 5.1, 6, 2, 6.1, 10),
            Block.box(14, 5.1, 6, 17, 6.1, 10),
            Block.box(2, 3.1, 14, 3, 8.1, 15),
            Block.box(-1, 3.1, 17, 17, 4.1, 18),
            Block.box(-2, 3.1, -1, -1, 4.1, 18),
            Block.box(-2, 3.1, -2, 17, 4.1, -1),
            Block.box(17, 3.1, -2, 18, 4.1, 18),
            Block.box(1, 3.1, 13, 2, 8.1, 14),
            Block.box(1, 3.1, 2, 2, 8.1, 3),
            Block.box(2, 3.1, 1, 3, 8.1, 2),
            Block.box(13, 3.1, 1, 14, 8.1, 2),
            Block.box(14, 3.1, 2, 15, 8.1, 3),
            Block.box(14, 3.1, 13, 15, 8.1, 14),
            Block.box(13, 3.1, 14, 14, 8.1, 15),
            Block.box(12, 9.1, 2, 14, 11.1, 4),
            Block.box(12, 11.1, 3, 13, 13.1, 4),
            Block.box(3, 11.1, 3, 4, 13.1, 4),
            Block.box(12, 11.1, 12, 13, 13.1, 13),
            Block.box(3, 11.1, 12, 4, 13.1, 13),
            Block.box(2, 9.1, 2, 4, 11.1, 4),
            Block.box(5, 9.1, 5, 11, 12.1, 11),
            Block.box(5, 9.1, 11, 11, 11.1, 12),
            Block.box(11, 9.1, 5, 12, 11.1, 11),
            Block.box(4, 9.1, 5, 5, 11.1, 11),
            Block.box(5, 9.1, 4, 11, 11.1, 5),
            Block.box(1, 8.1, 1, 15, 9.1, 15),
            Block.box(12, 9.1, 12, 14, 11.1, 14),
            Block.box(2, 9.1, 12, 4, 11.1, 14)
    );

    private static final VoxelShape COG_CORE   = Block.box(6, 2, 6, 10, 6, 10);
    private static final VoxelShape SHAFT      = Block.box(6, 2, 6, 10, 16, 10);

    private static final VoxelShape SHAPE = Shapes.or(BASE, COG_CORE, SHAFT);

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public NavigationTrackerBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face == Direction.UP;
    }
    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return Direction.Axis.Y;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public Class<NavigationTrackerBlockEntity> getBlockEntityClass() {
        return NavigationTrackerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends NavigationTrackerBlockEntity> getBlockEntityType() {
        return AerocaliBlockEntities.TRACKER.get();
    }

    @Override
    public SpeedLevel getMinimumRequiredSpeedLevel() {
        return SpeedLevel.MEDIUM;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos blockPos, BlockState state) {
        return new NavigationTrackerBlockEntity(blockPos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;

        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof NavigationTrackerBlockEntity tracker) {
            ItemStack stackInHand = player.getItemInHand(InteractionHand.MAIN_HAND);
            ItemStack stackInSlot = tracker.getInventory().getStackInSlot(0);

            // If hand is empty and slot has item -> Take it
            if (stackInHand.isEmpty() && !stackInSlot.isEmpty()) {
                player.setItemInHand(InteractionHand.MAIN_HAND, tracker.getInventory().extractItem(0, 1, false));
                return ItemInteractionResult.SUCCESS;
            }
            // If hand has compass and slot is empty -> Put it in
            else if (stackInHand.getItem() instanceof NavigationElementItem && stackInSlot.isEmpty()) {
                tracker.getInventory().insertItem(0, player.getItemInHand(InteractionHand.MAIN_HAND).split(1), false);
                return ItemInteractionResult.SUCCESS;
            }

            // If hand has a Name Tag -> set the targetID to the Name Tag name
            if (stack.getItem() instanceof NameTagItem) {
                tracker.setTargetId(stack.getHoverName().getString());
                tracker.setChanged();
                tracker.sendData();
                if (!player.isCreative()) stack.shrink(1);
                return ItemInteractionResult.SUCCESS;
            }

        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    // Drops the Compass once the Tracker is broken
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof NavigationTrackerBlockEntity tracker) {
                ItemStackHandler inv = tracker.getInventory();
                for (int i = 0; i < inv.getSlots(); i++) {
                    ItemStack stack = inv.getStackInSlot(i);
                    if (!stack.isEmpty()) {
                        Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
                        inv.setStackInSlot(i, ItemStack.EMPTY);
                    }
                }
            }
            super.onRemove(state, level, pos, newState, isMoving);
            return;
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }


    @Override
    public boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return getSignal(state, level, pos, direction);
    }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof NavigationTrackerBlockEntity tracker) {
            return tracker.getRedstoneLevel();
        }
        return 0;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof NavigationTrackerBlockEntity tracker) {
            return tracker.getRedstoneLevel();
        }
        return 0;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return false;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos belowPos = pos.below();
        BlockEntity be = level.getBlockEntity(belowPos);
        return be instanceof NavTableBlockEntity;
    }

    // Destroys all Blocks above itself that are NOT a shaft (and itself if the Navigation Table isn't there)
    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos currentPos, BlockPos neighborPos) {
        if (level instanceof Level world && !world.isClientSide) {
            if (!state.canSurvive(level, currentPos)) {
                world.destroyBlock(currentPos, true);
            }
            if (direction == Direction.UP && !neighborState.isAir()) {
                if (!(neighborState.getBlock() instanceof ShaftBlock)) {
                    world.destroyBlock(neighborPos, true);
                }
            }
        }
        return super.updateShape(state, direction, neighborState, level, currentPos, neighborPos);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }
}
