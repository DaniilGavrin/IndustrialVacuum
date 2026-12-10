package ru.bytewizard.industrialvacuum;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import java.util.*;

/** One batch per machine, not one packet per vertex or particle. */
public record VisualFrame(BlockPos pos,boolean clearRays,boolean replaceFlows,
                          List<Ray> rays,List<Integer> flows) implements CustomPacketPayload {
    static final int MAX_RAYS=384,MAX_FLOWS=256;
    // Endpoints are relative to the intake, preserving precision at world borders.
    public record Ray(float x,float y,float z,int kind){}
    public static final Type<VisualFrame> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(IndustrialVacuum.MODID,"visual_frame"));
    public static final StreamCodec<RegistryFriendlyByteBuf,VisualFrame> CODEC=new StreamCodec<>(){
        public VisualFrame decode(RegistryFriendlyByteBuf b){
            BlockPos pos=b.readBlockPos();boolean clear=b.readBoolean(),replace=b.readBoolean();
            int n=b.readVarInt();if(n<0||n>MAX_RAYS)throw new IllegalArgumentException("Invalid ray count");
            List<Ray> rays=new ArrayList<>(n);
            for(int i=0;i<n;i++)rays.add(new Ray(b.readFloat(),b.readFloat(),b.readFloat(),b.readUnsignedByte()));
            int m=b.readVarInt();if(m<0||m>MAX_FLOWS)throw new IllegalArgumentException("Invalid flow count");
            List<Integer> flows=new ArrayList<>(m);
            for(int i=0;i<m;i++)flows.add(b.readVarInt());
            return new VisualFrame(pos,clear,replace,List.copyOf(rays),List.copyOf(flows));
        }
        public void encode(RegistryFriendlyByteBuf b,VisualFrame frame){
            b.writeBlockPos(frame.pos);b.writeBoolean(frame.clearRays);b.writeBoolean(frame.replaceFlows);
            b.writeVarInt(frame.rays.size());
            for(Ray r:frame.rays){b.writeFloat(r.x);b.writeFloat(r.y);b.writeFloat(r.z);b.writeByte(r.kind);}
            b.writeVarInt(frame.flows.size());for(int id:frame.flows)b.writeVarInt(id);
        }
    };
    public static VisualFrame clearDebug(){return new VisualFrame(BlockPos.ZERO,true,false,List.of(),List.of());}
    public static Vec3 mouth(BlockPos pos){return new Vec3(pos.getX()+0.5,pos.getY()-0.15,pos.getZ()+0.5);}
    @Override public Type<VisualFrame> type(){return TYPE;}

    // All packet writes and render reads of this cache occur on the client main thread.
    private static final Map<Player,View> VIEWS=new WeakHashMap<>();
    private static final class View {
        final Level level;
        final Map<BlockPos,Machine> machines=new LinkedHashMap<>();
        View(Level level){this.level=level;}
    }
    static final class Machine {
        List<Ray> rays=List.of();List<Integer> flows=List.of();
        int rayExpires,flowExpires;
    }
    static void register(RegisterPayloadHandlersEvent event){
        event.registrar("1").playToClient(TYPE,CODEC,(payload,context)->context.enqueueWork(()->accept(context.player(),payload)));
    }
    private static void accept(Player p,VisualFrame frame){
        View view=VIEWS.get(p);
        if(view==null||view.level!=p.level()){view=new View(p.level());VIEWS.put(p,view);}
        if(frame.clearRays){
            for(Machine m:view.machines.values())m.rays=List.of();
            return;
        }
        Machine m=view.machines.computeIfAbsent(frame.pos,k->new Machine());
        if(!frame.rays.isEmpty()){m.rays=frame.rays;m.rayExpires=p.tickCount+5;}
        if(frame.replaceFlows){m.flows=frame.flows;m.flowExpires=p.tickCount+8;}
        if(view.machines.size()>256){
            Iterator<BlockPos> it=view.machines.keySet().iterator();it.next();it.remove();
        }
    }
    static Map<BlockPos,Machine> current(Player p){
        View view=VIEWS.get(p);
        if(view==null||view.level!=p.level()){VIEWS.remove(p);return Map.of();}
        for(var it=view.machines.values().iterator();it.hasNext();){
            Machine m=it.next();
            if(p.tickCount>=m.rayExpires)m.rays=List.of();
            if(p.tickCount>=m.flowExpires)m.flows=List.of();
            if(m.rays.isEmpty()&&m.flows.isEmpty())it.remove();
        }
        return view.machines;
    }
}
