package ru.bytewizard.industrialvacuum;

import net.minecraft.core.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.*;
import java.util.Map;

public final class DuctBlock extends Block {
    public static final BooleanProperty DOWN=BooleanProperty.create("down"), UP=BooleanProperty.create("up"),
        NORTH=BooleanProperty.create("north"), SOUTH=BooleanProperty.create("south"),
        WEST=BooleanProperty.create("west"), EAST=BooleanProperty.create("east");
    private static final Map<Direction, BooleanProperty> SIDES=Map.of(Direction.DOWN,DOWN,Direction.UP,UP,Direction.NORTH,NORTH,Direction.SOUTH,SOUTH,Direction.WEST,WEST,Direction.EAST,EAST);
    public DuctBlock(Properties properties) {
        super(properties);
        BlockState s=stateDefinition.any();
        for (BooleanProperty p:SIDES.values()) s=s.setValue(p,false);
        registerDefaultState(s);
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
        b.add(DOWN,UP,NORTH,SOUTH,WEST,EAST);
    }
    static boolean connects(BlockState neighbor, Direction direction) {
        return neighbor.getBlock() instanceof DuctBlock ||
            direction == Direction.DOWN && neighbor.getBlock() instanceof MachineBlock ||
            direction == Direction.UP && neighbor.getBlock() instanceof MachineBlock machine && !machine.isVacuum();
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState state=defaultBlockState();
        for (Direction d:Direction.values()) state=state.setValue(SIDES.get(d),connects(ctx.getLevel().getBlockState(ctx.getClickedPos().relative(d)),d));
        return state;
    }
    @Override protected BlockState updateShape(BlockState state,Direction d,BlockState neighbor,LevelAccessor level,BlockPos pos,BlockPos neighborPos) {
        return state.setValue(SIDES.get(d),connects(neighbor,d));
    }
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext ctx) {
        VoxelShape shape=Block.box(3,3,3,13,13,13);
        for (Direction d:Direction.values()) if (state.getValue(SIDES.get(d))) shape=Shapes.or(shape,switch(d) {
            case DOWN -> Block.box(3,0,3,13,8,13);
            case UP -> Block.box(3,8,3,13,16,13);
            case NORTH -> Block.box(3,3,0,13,13,8);
            case SOUTH -> Block.box(3,3,8,13,13,16);
            case WEST -> Block.box(0,3,3,8,13,13);
            case EAST -> Block.box(8,3,3,16,13,13);
        });
        return shape;
    }
    @Override protected void onPlace(BlockState state,Level level,BlockPos pos,BlockState old,boolean moving) {
        super.onPlace(state,level,pos,old,moving);
        if(!state.is(old.getBlock())) DuctNetwork.invalidate(level);
    }
    @Override protected void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving) {
        if(!state.is(next.getBlock())) DuctNetwork.invalidate(level);
        super.onRemove(state,level,pos,next,moving);
    }
}
