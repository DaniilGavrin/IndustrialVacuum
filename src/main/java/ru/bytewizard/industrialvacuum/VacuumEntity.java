package ru.bytewizard.industrialvacuum;

import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.energy.EnergyStorage;
import java.util.*;

public final class VacuumEntity extends BlockEntity {
    private static final String CLAIM="industrialvacuum_owner", UNTIL="industrialvacuum_until";
    private final Power power=new Power();
    private final Set<UUID> targets=new LinkedHashSet<>();
    private DuctNetwork.Route route;
    private long revision=-1,nextRoute,nextScan;
    private int scanCursor;
    private final class Power extends EnergyStorage {
        Power(){super(10000,1000,1000);}
        @Override public int receiveEnergy(int amount,boolean simulate){
            int n=super.receiveEnergy(amount,simulate);if(n>0&&!simulate)setChanged();return n;
        }
        @Override public int extractEnergy(int amount,boolean simulate){return 0;}
        @Override public boolean canExtract(){return false;}
        boolean consume(int n){
            if(energy<n)return false;
            energy-=n;setChanged();return true;
        }
        void restore(int n){energy=Math.max(0,Math.min(capacity,n));}
    }
    public VacuumEntity(BlockPos pos,BlockState state){super(IndustrialVacuum.VACUUM_BE.get(),pos,state);}
    public EnergyStorage energy(){return power;}
    public int targetCount(){return targets.size();}
    public boolean hasRoute(){return route!=null;}
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries){super.saveAdditional(tag,registries);tag.putInt("Energy",power.getEnergyStored());}
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries){super.loadAdditional(tag,registries);power.restore(tag.getInt("Energy"));}
    public static void tick(Level level,BlockPos pos,BlockState state,VacuumEntity self){
        if(level instanceof ServerLevel server)self.work(server);
    }
    private void release(ServerLevel level,UUID id){
        if(level.getEntity(id) instanceof ItemEntity item){
            CompoundTag d=item.getPersistentData();
            if(d.getLong(CLAIM)==worldPosition.asLong()){d.remove(CLAIM);d.remove(UNTIL);}
        }
    }
    private void clear(ServerLevel level){for(UUID id:targets)release(level,id);targets.clear();}
    private boolean canClaim(ItemEntity item,long now){
        CompoundTag d=item.getPersistentData();
        return !d.contains(UNTIL)||d.getLong(UNTIL)<=now||d.getLong(CLAIM)==worldPosition.asLong();
    }
    private void claim(ItemEntity item,long now){
        CompoundTag d=item.getPersistentData();d.putLong(CLAIM,worldPosition.asLong());d.putLong(UNTIL,now+20);
    }
    private boolean clearRay(ServerLevel level,Vec3 from,ItemEntity item){
        Vec3 to=center(item);
        int x0=((int)Math.floor(Math.min(from.x,to.x)))>>4,x1=((int)Math.floor(Math.max(from.x,to.x)))>>4;
        int z0=((int)Math.floor(Math.min(from.z,to.z)))>>4,z1=((int)Math.floor(Math.max(from.z,to.z)))>>4;
        for(int x=x0;x<=x1;x++)for(int z=z0;z<=z1;z++)if(!level.hasChunk(x,z))return false;
        return level.clip(new ClipContext(from,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,item)).getType()==HitResult.Type.MISS;
    }
    private Vec3 center(ItemEntity e){return e.getBoundingBox().getCenter();}
    private void work(ServerLevel level){
        long now=level.getGameTime(), rev=DuctNetwork.revision(level);
        if(rev!=revision||now>=nextRoute){
            revision=rev;route=DuctNetwork.find(level,worldPosition);nextRoute=now+(route==null?40:200);
        }
        BarnEntity barn=route==null?null:route.resolve(level);
        if(barn==null||barn.total()>=barn.capacity()||power.getEnergyStored()<Config.ENERGY_COST.get()){
            clear(level);return;
        }
        // Mouth below the collision box. Items must reach it physically.
        Vec3 mouth=new Vec3(worldPosition.getX()+0.5,worldPosition.getY()-0.15,worldPosition.getZ()+0.5);
        int r=Config.RADIUS.get(), depth=Config.DEPTH.get();
        AABB area=new AABB(worldPosition.getX()-r,worldPosition.getY()-depth,worldPosition.getZ()-r,
            worldPosition.getX()+r+1,worldPosition.getY(),worldPosition.getZ()+r+1);
        for(Iterator<UUID> it=targets.iterator();it.hasNext();){
            UUID id=it.next();Entity e=level.getEntity(id);
            if(!(e instanceof ItemEntity item)||!item.isAlive()||!area.intersects(item.getBoundingBox())||barn.room(item.getItem())==0||!canClaim(item,now)||!clearRay(level,mouth,item)){
                release(level,id);it.remove();
            }
        }
        if(now>=nextScan){
            nextScan=now+Config.SCAN_INTERVAL.get();
            if(targets.size()<Config.TARGETS.get()){
                List<ItemEntity> found=level.getEntitiesOfClass(ItemEntity.class,area,e->e.isAlive()&&!targets.contains(e.getUUID())&&canClaim(e,now)&&barn.room(e.getItem())>0);
                found.sort(Comparator.comparingDouble(e->e.distanceToSqr(mouth)));
                int budget=Math.min(found.size(),Config.TARGETS.get()*2);
                if(!found.isEmpty()){
                    int start=Math.floorMod(scanCursor,found.size()), scanned=0;
                    while(scanned<budget&&targets.size()<Config.TARGETS.get()){
                        ItemEntity item=found.get((start+scanned++)%found.size());
                        if(clearRay(level,mouth,item)){claim(item,now);targets.add(item.getUUID());}
                    }
                    scanCursor=(start+scanned)%found.size();
                }
            }
        }
        if(targets.isEmpty()||!power.consume(Config.ENERGY_COST.get()))return;
        for(Iterator<UUID> it=targets.iterator();it.hasNext();){
            UUID id=it.next();
            if(!(level.getEntity(id) instanceof ItemEntity item)||!item.isAlive()){it.remove();continue;}
            if(barn.room(item.getItem())<=0){release(level,id);it.remove();continue;}
            Vec3 delta=mouth.subtract(center(item));
            double distance=delta.length();
            if(distance<=0.38){
                ItemStack stack=item.getItem();
                int inserted=barn.receive(stack);
                if(inserted>0){
                    if(inserted==stack.getCount())item.discard();
                    else item.setItem(stack.copyWithCount(stack.getCount()-inserted));
                }
                release(level,id);it.remove();continue;
            }
            claim(item,now);
            double speed=Math.min(0.65,Math.max(0.12,distance*0.22));
            Vec3 v=item.getDeltaMovement().scale(0.25).add(delta.normalize().scale(speed));
            if(v.length()>0.75)v=v.normalize().scale(0.75);
            item.setDeltaMovement(v);item.hasImpulse=true;
            if(now%4==0){
                Vec3 p=center(item).lerp(mouth,0.5);
                level.sendParticles(ParticleTypes.END_ROD,p.x,p.y,p.z,1,0,0,0,0);
            }
        }
    }
}
