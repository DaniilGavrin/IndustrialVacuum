package ru.bytewizard.industrialvacuum;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import java.util.ArrayList;
import java.util.List;

/** Read-only telemetry, not an inventory or a slot synchronization packet. */
public record BarnSnapshot(int menuId,int tier,int total,int capacity,long collected,long exported,
                           int connected,long inputRate,long outputRate,List<Entry> entries)
    implements CustomPacketPayload {
    public record Entry(ItemStack item,int amount){}
    public static final Type<BarnSnapshot> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(IndustrialVacuum.MODID,"barn_snapshot"));
    public static final StreamCodec<RegistryFriendlyByteBuf,BarnSnapshot> CODEC=new StreamCodec<>(){
        @Override public BarnSnapshot decode(RegistryFriendlyByteBuf b){
            int id=b.readVarInt(),tier=b.readVarInt(),total=b.readVarInt(),capacity=b.readVarInt();
            long collected=b.readVarLong(),exported=b.readVarLong();
            int connected=b.readVarInt();
            long input=b.readVarLong(),output=b.readVarLong();
            int n=b.readVarInt();
            if(n<0||n>64)throw new IllegalArgumentException("Invalid barn snapshot size");
            List<Entry> entries=new ArrayList<>(n);
            for(int i=0;i<n;i++)entries.add(new Entry(ItemStack.STREAM_CODEC.decode(b),b.readVarInt()));
            return new BarnSnapshot(id,tier,total,capacity,collected,exported,connected,input,output,List.copyOf(entries));
        }
        @Override public void encode(RegistryFriendlyByteBuf b,BarnSnapshot p){
            b.writeVarInt(p.menuId);b.writeVarInt(p.tier);b.writeVarInt(p.total);b.writeVarInt(p.capacity);
            b.writeVarLong(p.collected);b.writeVarLong(p.exported);b.writeVarInt(p.connected);
            b.writeVarLong(p.inputRate);b.writeVarLong(p.outputRate);
            b.writeVarInt(p.entries.size());
            for(Entry e:p.entries){ItemStack.STREAM_CODEC.encode(b,e.item);b.writeVarInt(e.amount);}
        }
    };
    @Override public Type<BarnSnapshot> type(){return TYPE;}
    static void register(RegisterPayloadHandlersEvent event){
        event.registrar("1").playToClient(TYPE,CODEC,(payload,context)->{
            context.enqueueWork(()->{
                if(context.player().containerMenu instanceof BarnMenu menu&&menu.containerId==payload.menuId)
                    menu.accept(payload);
            });
        });
    }
    boolean sameContent(BarnSnapshot other){
        if(other==null||tier!=other.tier||total!=other.total||capacity!=other.capacity||collected!=other.collected||
            exported!=other.exported||connected!=other.connected||inputRate!=other.inputRate||
            outputRate!=other.outputRate||entries.size()!=other.entries.size())return false;
        for(int i=0;i<entries.size();i++){
            Entry a=entries.get(i),b=other.entries.get(i);
            if(a.amount!=b.amount||!ItemStack.matches(a.item,b.item))return false;
        }
        return true;
    }
}
