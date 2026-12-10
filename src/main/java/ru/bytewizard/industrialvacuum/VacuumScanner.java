package ru.bytewizard.industrialvacuum;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import java.util.Optional;

/** Invisible, independently generated scan rays. No entity is targeted before intersection. */
final class VacuumScanner {
    private VacuumScanner() {}

    // Low-discrepancy sample sequence. Each successive pass explores new sub-block positions.
    private static double halton(long index,int base){
        double result=0.0,weight=1.0/base;
        while(index>0){result+=(index%base)*weight;index/=base;weight/=base;}
        return result;
    }
    private static double fract(double x){return x-Math.floor(x);}
    private static double mix(double a,double b,double t){return a+(b-a)*t;}

    static Vec3 endpoint(AABB area,Vec3 mouth,long index,long salt){
        // Three of seven rays sample the bottom; four sample the side faces.
        // Together these five faces cover the entire downward volume, including near-horizontal rays.
        boolean upper=area.maxY-mouth.y>0.5;
        int faces=upper?8:7;
        int face=(int)Math.floorMod(index,(long)faces);
        long sample=index/faces+1;
        double u=fract(halton(sample,2)+(salt&65535L)/65536.0);
        double v=fract(halton(sample,3)+((salt>>>16)&65535L)/65536.0);
        double x=mix(area.minX,area.maxX,u),z=mix(area.minZ,area.maxZ,v);
        double y=mix(area.minY,upper?area.maxY:mouth.y,v);
        return switch(face){
            case 0,1,2 -> {
                // Different phases prevent three bottom rays from repeating the same point.
                double phase=face/3.0;
                yield new Vec3(mix(area.minX,area.maxX,fract(u+phase)),area.minY,
                    mix(area.minZ,area.maxZ,fract(v+phase*0.61803398875)));
            }
            case 3 -> new Vec3(area.minX,y,mix(area.minZ,area.maxZ,u));
            case 4 -> new Vec3(area.maxX,y,mix(area.minZ,area.maxZ,u));
            case 5 -> new Vec3(x,y,area.minZ);
            case 6 -> new Vec3(x,y,area.maxZ);
            default -> new Vec3(x,area.maxY,z);
        };
    }

    record CastResult(boolean executed,ItemEntity item){}
    private static final CastResult UNLOADED=new CastResult(false,null), MISS=new CastResult(true,null);
    static CastResult cast(ServerLevel level,Vec3 origin,Vec3 end,VacuumVisuals visuals){
        // Conservative loaded-chunk guard: scanning must never load a chunk.
        int x0=((int)Math.floor(Math.min(origin.x,end.x)))>>4;
        int x1=((int)Math.floor(Math.max(origin.x,end.x)))>>4;
        int z0=((int)Math.floor(Math.min(origin.z,end.z)))>>4;
        int z1=((int)Math.floor(Math.max(origin.z,end.z)))>>4;
        for(int x=x0;x<=x1;x++)for(int z=z0;z<=z1;z++)
            if(!level.hasChunk(x,z))return UNLOADED;

        // First resolve solid geometry, then intersect item hitboxes only along
        // the unobstructed segment. A wall always wins over an item behind it.
        var block=level.clip(new ClipContext(origin,end,ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE,CollisionContext.empty()));
        Vec3 limit=block.getType()==HitResult.Type.MISS?end:block.getLocation();
        double nearest=origin.distanceToSqr(limit);
        Vec3 hitPoint=limit;
        ItemEntity result=null;
        AABB broadphase=new AABB(origin,limit).inflate(1.0E-6);
        for(ItemEntity item:level.getEntitiesOfClass(ItemEntity.class,broadphase,ItemEntity::isAlive)){
            AABB box=item.getBoundingBox();
            Optional<Vec3> intersection=box.contains(origin)?Optional.of(origin):box.clip(origin,limit);
            if(intersection.isEmpty())continue;
            double distance=origin.distanceToSqr(intersection.get());
            if(distance<nearest){nearest=distance;result=item;hitPoint=intersection.get();}
        }
        // Render the actual tested segment, never an independently fabricated ray.
        visuals.ray(origin,hitPoint,
            result!=null?VacuumDebug.Kind.ITEM:block.getType()==HitResult.Type.MISS?VacuumDebug.Kind.EMPTY:VacuumDebug.Kind.BLOCK);
        return result==null?MISS:new CastResult(true,result);
    }
}
