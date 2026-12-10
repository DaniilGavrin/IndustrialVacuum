package ru.bytewizard.industrialvacuum;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;

/** Per-vacuum server accumulator; no effect entities or particle packets. */
final class VacuumVisuals {
    private static final double RANGE_SQR=64.0*64.0;
    private final List<VisualFrame.Ray> rays=new ArrayList<>(VisualFrame.MAX_RAYS);
    private final List<Integer> flows=new ArrayList<>();
    private boolean debug,wasFlowing;
    void begin(ServerLevel level,BlockPos pos){
        rays.clear();flows.clear();debug=false;
        for(ServerPlayer p:level.players()){
            if(VacuumDebug.enabledFor(p)&&near(p,pos)){debug=true;break;}
        }
    }
    void ray(Vec3 origin,Vec3 end,VacuumDebug.Kind kind){
        if(!debug)return;
        Vec3 delta=end.subtract(origin);
        VisualFrame.Ray ray=new VisualFrame.Ray((float)delta.x,(float)delta.y,(float)delta.z,kind.ordinal());
        if(rays.size()<VisualFrame.MAX_RAYS)rays.add(ray);
        else if(kind==VacuumDebug.Kind.ITEM){
            // Preserve item hits preferentially when the diagnostic batch is full.
            for(int i=rays.size()-1;i>=0;i--)if(rays.get(i).kind()!=VacuumDebug.Kind.ITEM.ordinal()){rays.set(i,ray);break;}
        }
    }
    void flow(int entityId){if(flows.size()<VisualFrame.MAX_FLOWS)flows.add(entityId);}
    private static boolean near(ServerPlayer p,BlockPos pos){
        return p.distanceToSqr(pos.getX()+0.5,pos.getY()+0.5,pos.getZ()+0.5)<=RANGE_SQR;
    }
    void publish(ServerLevel level,BlockPos pos){
        boolean active=!flows.isEmpty();
        // Active entity IDs are refreshed at 10 Hz; stop is sent immediately.
        boolean replace=active!=wasFlowing||(active&&level.getGameTime()%2==0);
        wasFlowing=active;
        if(!replace&&rays.isEmpty())return;
        List<Integer> items=replace?List.copyOf(flows):List.of();
        List<VisualFrame.Ray> sample=List.copyOf(rays);
        VisualFrame normal=new VisualFrame(pos,false,replace,List.of(),items);
        VisualFrame diagnostic=new VisualFrame(pos,false,replace,sample,items);
        for(ServerPlayer p:level.players()){
            if(!near(p,pos))continue;
            if(VacuumDebug.enabledFor(p)&&!sample.isEmpty())PacketDistributor.sendToPlayer(p,diagnostic);
            else if(replace)PacketDistributor.sendToPlayer(p,normal);
        }
    }
}
