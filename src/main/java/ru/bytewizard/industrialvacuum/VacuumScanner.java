package ru.bytewizard.industrialvacuum;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Directed visibility test against world collision geometry; never searches for entities. */
final class VacuumScanner {
    private VacuumScanner() {}

    enum CastResult { UNLOADED, BLOCKED, HIT }

    static CastResult cast(ServerLevel level,Vec3 origin,ItemEntity target,VacuumVisuals visuals){
        Vec3 end=target.getBoundingBox().getCenter();
        // Keep the conservative loaded-chunk guard for both acquisition and active suction.
        int x0=((int)Math.floor(Math.min(origin.x,end.x)))>>4;
        int x1=((int)Math.floor(Math.max(origin.x,end.x)))>>4;
        int z0=((int)Math.floor(Math.min(origin.z,end.z)))>>4;
        int z1=((int)Math.floor(Math.max(origin.z,end.z)))>>4;
        for(int x=x0;x<=x1;x++)for(int z=z0;z<=z1;z++)
            if(!level.hasChunk(x,z))return CastResult.UNLOADED;

        // A ray to the actual hitbox center must be unobstructed. Other loose
        // items are not walls and do not occlude the intended target.
        var block=level.clip(new ClipContext(origin,end,ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE,target));
        if(block.getType()!=HitResult.Type.MISS){
            if(visuals!=null)visuals.ray(origin,block.getLocation(),VacuumDebug.Kind.BLOCK);
            return CastResult.BLOCKED;
        }
        if(visuals!=null)visuals.ray(origin,end,VacuumDebug.Kind.ITEM);
        return CastResult.HIT;
    }
}
