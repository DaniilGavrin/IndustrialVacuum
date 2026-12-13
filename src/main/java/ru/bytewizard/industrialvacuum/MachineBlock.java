package ru.bytewizard.industrialvacuum;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class MachineBlock extends BaseEntityBlock {
    private final boolean vacuum;
    private final MachineTier tier;
    public MachineBlock(Properties properties,boolean vacuum){this(properties,vacuum,MachineTier.BASIC);}
    public MachineBlock(Properties properties,boolean vacuum,MachineTier tier){super(properties);this.vacuum=vacuum;this.tier=tier;}
    public MachineTier tier(){return tier;}
    public boolean isVacuum(){return vacuum;}
    @Override protected MapCodec<? extends BaseEntityBlock> codec(){return simpleCodec(p->new MachineBlock(p,vacuum,tier));}
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return vacuum ? new VacuumEntity(pos, state) : new BarnEntity(pos, state);
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if(level.isClientSide)return null;
        return vacuum ? createTickerHelper(type, IndustrialVacuum.VACUUM_BE.get(), VacuumEntity::tick)
            : createTickerHelper(type, IndustrialVacuum.BARN_BE.get(), BarnEntity::tick);
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Block.box(1, 1, 1, 15, 16, 15);
    }
    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!state.is(old.getBlock())) DuctNetwork.invalidate(level);
    }
    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof BarnEntity barn) barn.dropContents(level, pos);
            DuctNetwork.invalidate(level);
        }
        super.onRemove(state, level, pos, next, moving);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            BlockEntity be = level.getBlockEntity(pos);
            if (!player.isShiftKeyDown() && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                // Repeated use packets must not replace an already open menu for this block.
                if(serverPlayer.containerMenu instanceof MachineMenu menu&&menu.isFor(be)&&menu.stillValid(serverPlayer))return InteractionResult.CONSUME;
                if(be instanceof VacuumEntity v){
                    v.initExtents();
                    serverPlayer.openMenu(new net.minecraft.world.SimpleMenuProvider((id,inv,p)->new VacuumMenu(id,inv,v),state.getBlock().getName()));
                    return InteractionResult.CONSUME;
                }
                if(be instanceof BarnEntity barn){
                    serverPlayer.openMenu(new net.minecraft.world.SimpleMenuProvider((id,inv,p)->new BarnMenu(id,inv,barn),state.getBlock().getName()));
                    return InteractionResult.CONSUME;
                }
            }
            if (be instanceof BarnEntity barn) {
                player.displayClientMessage(Component.translatable("message.industrialvacuum.barn", barn.total(), barn.capacity(), barn.collected(), barn.exported()), false);
                if(level instanceof net.minecraft.server.level.ServerLevel server)player.displayClientMessage(barn.outletStatus(server),false);
            }
            if (be instanceof VacuumEntity v) player.displayClientMessage(Component.translatable("message.industrialvacuum.vacuum", v.energy().getEnergyStored(), v.targetCount(), v.hasRoute() ? "OK" : "--", v.scannedRays(), v.rayHits()), false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
