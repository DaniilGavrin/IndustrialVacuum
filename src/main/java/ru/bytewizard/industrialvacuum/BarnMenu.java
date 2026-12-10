package ru.bytewizard.industrialvacuum;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.SimpleContainerData;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.ArrayList;
import java.util.List;

public final class BarnMenu extends MachineMenu {
    private final BarnEntity barn;
    private final ServerPlayer viewer;
    private BarnSnapshot snapshot;
    private BarnSnapshot lastSent;
    private long nextUpdate=Long.MIN_VALUE,lastSend=Long.MIN_VALUE;
    private long sampleTick=Long.MIN_VALUE,sampleIn,sampleOut,inputRate,outputRate;

    public BarnMenu(int id,Inventory inventory){this(id,inventory,null);}
    public BarnMenu(int id,Inventory inventory,BarnEntity barn){
        super(ModMenus.BARN.get(),id,barn,new SimpleContainerData(0));
        this.barn=barn;
        this.viewer=inventory.player instanceof ServerPlayer p?p:null;
        // No physical or ghost slots are created.
    }

    void accept(BarnSnapshot data){if(barn==null&&data.menuId()==containerId)snapshot=data;}
    public boolean ready(){return snapshot!=null;}
    public MachineTier tier(){return ready()?MachineTier.byId(snapshot.tier()):MachineTier.BASIC;}
    public int total(){return ready()?snapshot.total():0;}
    public int capacity(){return ready()?snapshot.capacity():0;}
    public long collected(){return ready()?snapshot.collected():0;}
    public long exported(){return ready()?snapshot.exported():0;}
    public int connected(){return ready()?snapshot.connected():0;}
    public long inputRate(){return ready()?snapshot.inputRate():-1;}
    public long outputRate(){return ready()?snapshot.outputRate():-1;}
    public List<BarnSnapshot.Entry> entries(){return ready()?snapshot.entries():List.of();}

    @Override public void broadcastChanges(){
        super.broadcastChanges();
        if(barn==null||viewer==null||viewer.containerMenu!=this||!stillValid(viewer)||barn.getLevel()==null)return;
        long tick=barn.getLevel().getGameTime();
        if(tick<nextUpdate)return;
        nextUpdate=tick+5;
        long in=barn.collected(),out=barn.exported();
        if(sampleTick==Long.MIN_VALUE){
            sampleTick=tick;sampleIn=in;sampleOut=out;inputRate=-1;outputRate=-1;
        }else if(tick-sampleTick>=20){
            long elapsed=tick-sampleTick;
            inputRate=Math.round(Math.max(0,in-sampleIn)*20.0/elapsed);
            outputRate=Math.round(Math.max(0,out-sampleOut)*20.0/elapsed);
            sampleTick=tick;sampleIn=in;sampleOut=out;
        }
        List<BarnSnapshot.Entry> items=new ArrayList<>();
        for(int i=0;i<barn.kinds();i++){
            int amount=barn.amountAt(i);
            if(amount>0)items.add(new BarnSnapshot.Entry(barn.viewAt(i),amount));
        }
        // Preserve storage order so scrolling remains stable while amounts change.
        BarnSnapshot data=new BarnSnapshot(containerId,barn.tier().ordinal(),barn.total(),barn.capacity(),in,out,
            barn.connectedCount(),inputRate,outputRate,List.copyOf(items));
        if(!data.sameContent(lastSent)||lastSend==Long.MIN_VALUE||tick-lastSend>=40){
            PacketDistributor.sendToPlayer(viewer,data);
            lastSent=data;lastSend=tick;
        }
    }
}
