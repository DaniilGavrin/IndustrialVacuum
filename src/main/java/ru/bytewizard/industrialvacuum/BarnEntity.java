package ru.bytewizard.industrialvacuum;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

public final class BarnEntity extends BlockEntity {
    private static final int KINDS=64;
    private final BarnStorage<ItemStack> storage=new BarnStorage<>(KINDS,ItemStack::isSameItemSameComponents,s->s.copyWithCount(1));
    private long collected,exported;
    private int transferCursor;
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
    public int amountAt(int slot){return storage.amount(slot);}
    public ItemStack viewAt(int slot){return amountAt(slot)>0?storage.key(slot).copyWithCount(1):ItemStack.EMPTY;}
    public int kinds(){return KINDS;}
    public BarnEntity(BlockPos pos,BlockState state) {
        super(IndustrialVacuum.BARN_BE.get(),pos,state);
    }
    public MachineTier tier(){return MachineTier.of(getBlockState());}
    public int capacity(){return tier()==MachineTier.BASIC?Config.BARN_CAPACITY.get():tier().storage;}
    public int total(){return storage.total();}
    public long collected(){return collected;}
    public long exported(){return exported;}
    public int room(ItemStack stack) {
        return stack.isEmpty()?0:storage.room(stack,stack.getCount(),capacity());
    }
    public int receive(ItemStack stack) {
        if(stack.isEmpty())return 0;
        int n=storage.receive(stack,stack.getCount(),capacity(),false);
        if(n>0){collected+=n;setChanged();}
        return n;
    }
    // Top is input-only (old behavior never allowed extraction there).
    // Other faces retain extraction and now also accept external insertions.
    private IItemHandler handler(boolean extract) {
        return new IItemHandler() {
            public int getSlots(){return KINDS;}
            public ItemStack getStackInSlot(int slot){
                ItemStack key=storage.key(slot);
                return key==null?ItemStack.EMPTY:key.copyWithCount(Math.min(storage.amount(slot),key.getMaxStackSize()));
            }
            public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){
                if(stack.isEmpty())return ItemStack.EMPTY;
                int n=storage.insert(slot,stack,stack.getCount(),capacity(),simulate);
                if(n>0&&!simulate){collected+=n;setChanged();}
                return n==0?stack:n==stack.getCount()?ItemStack.EMPTY:stack.copyWithCount(stack.getCount()-n);
            }
            public ItemStack extractItem(int slot,int amount,boolean simulate){
                ItemStack key=storage.key(slot);
                if(!extract||key==null||amount<=0)return ItemStack.EMPTY;
                int n=storage.remove(slot,Math.min(amount,key.getMaxStackSize()),simulate);
                if(n<=0)return ItemStack.EMPTY;
                if(!simulate){exported+=n;setChanged();}
                return key.copyWithCount(n);
            }
            // Bulk slots share the barn's overall capacity, not 64 independent stacks.
            public int getSlotLimit(int slot){return storage.valid(slot)?capacity():0;}
            public boolean isItemValid(int slot,ItemStack stack){return storage.valid(slot)&&!stack.isEmpty();}
        };
    }
    private final IItemHandler io=handler(true),input=handler(false);
    public IItemHandler items(Direction side){return side==Direction.UP?input:io;}
    public IItemHandler output(){return io;}

    public static void tick(Level level,BlockPos pos,BlockState state,BarnEntity self){
        if(level instanceof ServerLevel server)self.forward(server);
    }
    private void forward(ServerLevel level){
        int budget=Config.BARN_TRANSFER.get();
        if(total()==0||budget==0)return;
        var decision=DuctNetwork.outlet(level,worldPosition);
        if(decision.state()!=OutletGraph.State.READY)return;
        BarnEntity destination=decision.route().resolve(level);
        // A route may have become unloaded since discovery; keep the items.
        if(destination==null||destination==this)return;
        if(destination.total()>=destination.capacity())return;
        int moved=0;
        // Visit each identity at most once per tick and rotate the starting slot.
        for(int scanned=0;scanned<KINDS&&budget>0;scanned++){
            int slot=transferCursor;transferCursor=(transferCursor+1)%KINDS;
            int n=storage.moveTo(slot,destination.storage,budget,destination.capacity());
            budget-=n;moved+=n;
        }
        if(moved>0){
            exported+=moved;destination.collected+=moved;
            setChanged();destination.setChanged();
        }
    }

    public net.minecraft.network.chat.Component outletStatus(ServerLevel level){
        String prefix="message.industrialvacuum.outlet.";
        if(Config.BARN_TRANSFER.get()==0)return net.minecraft.network.chat.Component.translatable(prefix+"disabled");
        var decision=DuctNetwork.outlet(level,worldPosition);
        if(decision.state()!=OutletGraph.State.READY)
            return net.minecraft.network.chat.Component.translatable(prefix+decision.state().name().toLowerCase(java.util.Locale.ROOT));
        BarnEntity destination=decision.route().resolve(level);
        if(destination==null)return net.minecraft.network.chat.Component.translatable(prefix+"unavailable");
        BlockPos p=destination.getBlockPos();
        return net.minecraft.network.chat.Component.translatable(prefix+(destination.total()>=destination.capacity()?"full":"ready"),p.getX(),p.getY(),p.getZ());
    }

    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries){
        super.saveAdditional(tag,registries);
        ListTag list=new ListTag();
        for(int i=0;i<KINDS;i++)if(storage.amount(i)>0){
            CompoundTag entry=new CompoundTag();entry.putInt("Slot",i);entry.putInt("Amount",storage.amount(i));
            entry.put("Stack",storage.key(i).saveOptional(registries));list.add(entry);
        }
        tag.put("Items",list);tag.putLong("Collected",collected);tag.putLong("Exported",exported);
    }
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries){
        super.loadAdditional(tag,registries);
        storage.clear();
        ListTag list=tag.getList("Items",Tag.TAG_COMPOUND);
        for(int j=0;j<list.size();j++){
            CompoundTag entry=list.getCompound(j);int i=entry.getInt("Slot"),n=entry.getInt("Amount");
            if(!storage.valid(i)||n<=0||storage.amount(i)!=0||n>Integer.MAX_VALUE-total())continue;
            ItemStack key=ItemStack.parseOptional(registries,entry.getCompound("Stack"));
            if(!key.isEmpty())storage.restore(i,key,n);
        }
        collected=tag.getLong("Collected");exported=tag.getLong("Exported");
        transferCursor=0;
    }
    public void dropContents(Level level,BlockPos pos){
        for(int i=0;i<KINDS;i++)while(storage.amount(i)>0){
            ItemStack key=storage.key(i);
            int n=Math.min(storage.amount(i),key.getMaxStackSize());
            Block.popResource(level,pos,key.copyWithCount(n));storage.remove(i,n,false);
        }
        setChanged();
    }
}
