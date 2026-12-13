package ru.bytewizard.industrialvacuum;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import java.util.*;

final class DuctNetwork {
    private static final int LIMIT=4096;
    private static final Map<Level,Long> REVISIONS=new WeakHashMap<>();
    static void invalidate(Level level) { if(!level.isClientSide) REVISIONS.merge(level,1L,Long::sum); }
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
    /** A bottom outlet may only feed a barn strictly lower than its source.
     * This makes every native barn edge acyclic, even with looped ducts. */
    static Route findOutlet(ServerLevel level,BlockPos source) {
        return findFrom(level,source.below(),source);
    }
    private static Route findFrom(ServerLevel level,BlockPos first,BlockPos source) {
        if(!level.hasChunkAt(first)||!level.getBlockState(first).is(IndustrialVacuum.DUCT.get())) return null;
        ArrayDeque<BlockPos> queue=new ArrayDeque<>();
        Map<BlockPos,BlockPos> parent=new HashMap<>();
        queue.add(first); parent.put(first,first);
        while(!queue.isEmpty()) {
            BlockPos p=queue.remove();
            BlockPos below=p.below();
            if((source==null||below.getY()<source.getY())&&level.hasChunkAt(below)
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
