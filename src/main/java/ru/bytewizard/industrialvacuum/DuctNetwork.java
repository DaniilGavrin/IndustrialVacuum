package ru.bytewizard.industrialvacuum;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import java.util.*;

final class DuctNetwork {
    private static final int LIMIT=4096;
    private static final Map<Level,Long> REVISIONS=new WeakHashMap<>();
    private record OutletEpoch(long revision,long bucket,OutletGraph<BlockPos,Route> graph) {}
    private static final Map<Level,OutletEpoch> OUTLETS=new WeakHashMap<>();
    static void invalidate(Level level) {
        if(!level.isClientSide){REVISIONS.merge(level,1L,Long::sum);OUTLETS.remove(level);}
    }
    static long revision(Level level) { return REVISIONS.getOrDefault(level,0L); }
    record Route(BlockPos barn,List<BlockPos> ducts) {
        BarnEntity resolve(ServerLevel level) {
            if (!level.hasChunkAt(barn)) return null;
            for (BlockPos p:ducts) if(!level.hasChunkAt(p)||!level.getBlockState(p).is(IndustrialVacuum.DUCT.get())) return null;
            return level.getBlockEntity(barn) instanceof BarnEntity b && !b.isRemoved() ? b : null;
        }
    }
    static Route find(ServerLevel level,BlockPos vacuum) {
        return findFrom(level,vacuum.above(),null);
    }
    /** All barns use one cached directed graph per world/topology epoch.
     * No route changes independently of its downstream cycle check.
     * Periodic refresh also discovers newly loaded chunks. */
    static OutletGraph.Decision<Route> outlet(ServerLevel level,BlockPos source) {
        long rev=revision(level),bucket=level.getGameTime()/40;
        OutletEpoch epoch=OUTLETS.get(level);
        if(epoch==null||epoch.revision()!=rev||epoch.bucket()!=bucket){
            epoch=new OutletEpoch(rev,bucket,new OutletGraph<>(256));
            OUTLETS.put(level,epoch);
        }
        return epoch.graph().decide(source.immutable(),p->findFrom(level,p.below(),p),Route::barn);
    }
    private static Route findFrom(ServerLevel level,BlockPos first,BlockPos source) {
        if(!level.hasChunkAt(first)||!level.getBlockState(first).is(IndustrialVacuum.DUCT.get())) return null;
        ArrayDeque<BlockPos> queue=new ArrayDeque<>();
        Map<BlockPos,BlockPos> parent=new HashMap<>();
        queue.add(first); parent.put(first,first);
        while(!queue.isEmpty()) {
            BlockPos p=queue.remove();
            BlockPos below=p.below();
            if((source==null||!below.equals(source))&&level.hasChunkAt(below)
                    &&level.getBlockEntity(below) instanceof BarnEntity barn&&!barn.isRemoved()) {
                ArrayList<BlockPos> path=new ArrayList<>();
                BlockPos step=p;
                while(true) { path.add(step); if(step.equals(first)) break; step=parent.get(step); }
                return new Route(below,List.copyOf(path));
            }
            for(Direction d:Direction.values()) {
                BlockPos next=p.relative(d);
                if(parent.size()>=LIMIT || parent.containsKey(next)||!level.hasChunkAt(next)||!level.getBlockState(next).is(IndustrialVacuum.DUCT.get())) continue;
                parent.put(next,p); queue.add(next);
            }
        }
        return null;
    }
    private DuctNetwork() {}
}
