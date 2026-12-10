package ru.bytewizard.industrialvacuum;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

abstract class MachineMenu extends AbstractContainerMenu {
    private final BlockEntity machine;
    protected final ContainerData data;
    protected MachineMenu(MenuType<?> type,int id,BlockEntity machine,ContainerData data){
        super(type,id);this.machine=machine;this.data=data;addDataSlots(data);
    }
    @Override public boolean stillValid(Player player){
        if(machine==null)return true;
        var level=machine.getLevel();
        var pos=machine.getBlockPos();
        return level!=null&&player.level()==level&&!machine.isRemoved()&&level.hasChunkAt(pos)
            &&level.getBlockEntity(pos)==machine&&player.distanceToSqr(pos.getX()+0.5,pos.getY()+0.5,pos.getZ()+0.5)<=64.0;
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
