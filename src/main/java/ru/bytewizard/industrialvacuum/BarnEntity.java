package ru.bytewizard.industrialvacuum;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

public final class BarnEntity extends BlockEntity {
    // Stable virtual slots: stack identity includes all data components; amount is separate.
    private static final int KINDS=64;
    private final ItemStack[] keys=new ItemStack[KINDS];
    private final int[] amounts=new int[KINDS];
    private int total;
    private long collected,exported;
    private final java.util.Map<BlockPos,Long> connections=new java.util.HashMap<>();
    public void reportConnection(BlockPos pos,long tick){
        connections.put(pos.immutable(),tick);
        if(tick%20==0)connections.values().removeIf(t->tick-t>2);
    }
    public int connectedCount(){
        if(level==null)return 0;
        long tick=level.getGameTime();
        connections.values().removeIf(t->tick-t>2);
        return connections.size();
    }
    public int amountAt(int slot){return slot>=0&&slot<KINDS?amounts[slot]:0;}
    public ItemStack viewAt(int slot){return amountAt(slot)>0?keys[slot].copyWithCount(1):ItemStack.EMPTY;}
    public int kinds(){return KINDS;}
    public BarnEntity(BlockPos pos,BlockState state) {
        super(IndustrialVacuum.BARN_BE.get(),pos,state);
        java.util.Arrays.fill(keys,ItemStack.EMPTY);
    }
    public MachineTier tier(){return MachineTier.of(getBlockState());}
    public int capacity(){return tier()==MachineTier.BASIC?Config.BARN_CAPACITY.get():tier().storage;}
    public int total(){return total;}
    public long collected(){return collected;}
    public long exported(){return exported;}
    private int find(ItemStack stack) {
        int free=-1;
        for(int i=0;i<KINDS;i++) {
            if(amounts[i]==0) { if(free<0) free=i; }
            else if(ItemStack.isSameItemSameComponents(keys[i],stack)) return i;
        }
        return free;
    }
    public int room(ItemStack stack) {
        return stack.isEmpty()||find(stack)<0 ? 0 : Math.min(stack.getCount(),Math.max(0,capacity()-total));
    }
    public int receive(ItemStack stack) {
        int amount=room(stack);
        if(amount<=0) return 0;
        int i=find(stack);
        if(amounts[i]==0) keys[i]=stack.copyWithCount(1);
        amounts[i]+=amount; total+=amount; collected+=amount; setChanged();
        return amount;
    }
    private final IItemHandler output=new IItemHandler() {
        public int getSlots(){return KINDS;}
        public ItemStack getStackInSlot(int slot){
            return slot<0||slot>=KINDS||amounts[slot]==0?ItemStack.EMPTY:keys[slot].copyWithCount(Math.min(amounts[slot],keys[slot].getMaxStackSize()));
        }
        public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){return stack;}
        public ItemStack extractItem(int slot,int amount,boolean simulate){
            if(slot<0||slot>=KINDS||amount<=0||amounts[slot]==0) return ItemStack.EMPTY;
            int n=Math.min(Math.min(amount,amounts[slot]),keys[slot].getMaxStackSize());
            ItemStack result=keys[slot].copyWithCount(n);
            if(!simulate){amounts[slot]-=n;total-=n;exported+=n;if(amounts[slot]==0)keys[slot]=ItemStack.EMPTY;setChanged();}
            return result;
        }
        public int getSlotLimit(int slot){return 64;}
        public boolean isItemValid(int slot,ItemStack stack){return false;}
    };
    public IItemHandler output(){return output;}
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries){
        super.saveAdditional(tag,registries);
        ListTag list=new ListTag();
        for(int i=0;i<KINDS;i++)if(amounts[i]>0){
            CompoundTag entry=new CompoundTag();entry.putInt("Slot",i);entry.putInt("Amount",amounts[i]);
            entry.put("Stack",keys[i].saveOptional(registries));list.add(entry);
        }
        tag.put("Items",list);tag.putLong("Collected",collected);tag.putLong("Exported",exported);
    }
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries){
        super.loadAdditional(tag,registries);
        java.util.Arrays.fill(keys,ItemStack.EMPTY);java.util.Arrays.fill(amounts,0);total=0;
        ListTag list=tag.getList("Items",Tag.TAG_COMPOUND);
        for(int j=0;j<list.size();j++){
            CompoundTag entry=list.getCompound(j);int i=entry.getInt("Slot"),n=entry.getInt("Amount");
            if(i<0||i>=KINDS||n<=0||amounts[i]!=0||n>Integer.MAX_VALUE-total)continue;
            ItemStack key=ItemStack.parseOptional(registries,entry.getCompound("Stack"));
            if(!key.isEmpty()){keys[i]=key.copyWithCount(1);amounts[i]=n;total+=n;}
        }
        collected=tag.getLong("Collected");exported=tag.getLong("Exported");
    }
    public void dropContents(Level level,BlockPos pos){
        for(int i=0;i<KINDS;i++)while(amounts[i]>0){
            int n=Math.min(amounts[i],keys[i].getMaxStackSize());
            Block.popResource(level,pos,keys[i].copyWithCount(n));amounts[i]-=n;
        }
        java.util.Arrays.fill(keys,ItemStack.EMPTY);total=0;setChanged();
    }
}
