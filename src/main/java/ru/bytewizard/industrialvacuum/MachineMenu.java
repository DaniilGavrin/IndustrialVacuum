package ru.bytewizard.industrialvacuum;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

abstract class MachineMenu extends AbstractContainerMenu {
    private static final org.slf4j.Logger LOG=com.mojang.logging.LogUtils.getLogger();
    private final BlockEntity machine;
    private final long openedAt;
    private String invalidReason;
    private boolean loggedClose;
    protected final ContainerData data;
    protected MachineMenu(MenuType<?> type,int id,BlockEntity machine,ContainerData data){
        super(type,id);this.machine=machine;this.data=data;
        this.openedAt=machine!=null&&machine.getLevel()!=null?machine.getLevel().getGameTime():0;
        addDataSlots(data);
    }
    @Override public boolean stillValid(Player player){
        if(machine==null)return true;
        var level=machine.getLevel();
        var pos=machine.getBlockPos();
        // Use the same eye-to-block reach geometry as Minecraft's block interaction.
        // Preserve the usual 8-block menu allowance and honor extended block reach.
        String reason=null;
        if(level==null||player.level()!=level)reason="level_changed";
        else if(machine.isRemoved())reason="machine_removed";
        else if(!level.hasChunkAt(pos))reason="chunk_unloaded";
        else if(level.getBlockEntity(pos)!=machine)reason="machine_replaced";
        else if(!player.canInteractWithBlock(pos,Math.max(0.0,8.0-player.blockInteractionRange())))reason="out_of_reach";
        invalidReason=reason;
        return reason==null;
    }
    boolean isFor(BlockEntity other){return machine==other;}
    @Override public void removed(Player player){
        super.removed(player);
        if(!loggedClose&&machine!=null&&player instanceof net.minecraft.server.level.ServerPlayer&&machine.getLevel()!=null){
            long elapsed=machine.getLevel().getGameTime()-openedAt;
            if(elapsed>=0&&elapsed<=10){
                loggedClose=true;
                LOG.warn("IndustrialVacuum: terminal {} closed after {} ticks at {} (reason={}, eyeDistance={}, reach={})",
                    containerId,elapsed,machine.getBlockPos(),invalidReason==null?"not_rejected_by_stillValid":invalidReason,
                    player.getEyePosition().distanceTo(net.minecraft.world.phys.Vec3.atCenterOf(machine.getBlockPos())),
                    player.blockInteractionRange());
            }
        }
    }
    @Override public ItemStack quickMoveStack(Player player,int index){return ItemStack.EMPTY;}
    @Override public void clicked(int slotId,int button,ClickType type,Player player){
        // This terminal has no physical inventory slots; never act on ghost stacks.
    }
    static int word(long value,int index){return (int)(value>>>(16*index))&65535;}
    long readWords(int start,int count){
        long result=0;
        for(int i=0;i<count;i++)result|=(long)(data.get(start+i)&65535)<<(16*i);
        return result;
    }
}
