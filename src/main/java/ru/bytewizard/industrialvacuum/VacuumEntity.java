package ru.bytewizard.industrialvacuum;

import net.minecraft.core.*;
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
    private final Power power;
    private int rayBudget,speedLimit;
    public MachineTier tier(){return MachineTier.of(getBlockState());}
    public int rayBudget(){return rayBudget==0?Math.min(tier().rays,Config.RAYS_PER_SCAN.get()*(1<<tier().ordinal())):rayBudget;}
    public int speedLimit(){return speedLimit==0?tier().speed:speedLimit;}
    public int targetLimit(){return Math.min(Math.min(tier().targets,Config.TARGETS.get()*(1<<tier().ordinal())),Math.max(1,(rayBudget()*2+2)/3));}
    public int energyCost(){
        double factor=Math.max(rayBudget()/48.0,speedLimit()/75.0);
        return Math.max(1,(int)Math.ceil(Config.ENERGY_COST.get()*factor));
    }
    public void performance(int field,int value){
        if(field==0)rayBudget=Math.max(1,Math.min(tier().rays,value));
        else if(field==1)speedLimit=Math.max(5,Math.min(tier().speed,value));
        else return;
        setChanged();
    }
    public void preset(int index){if(index<0||index>tier().ordinal())return;MachineTier t=MachineTier.byId(index);performance(0,t.rays);performance(1,t.speed);}
    private final Set<UUID> targets=new LinkedHashSet<>();
    private DuctNetwork.Route route;
    private long revision=-1,nextRoute;
    private long rateTick=Long.MIN_VALUE,rateRays,rateHits;
    private int measuredRays,measuredHits,measuredCollected;
    private long collected,rateCollected;
    private int status;
    public long collected(){return collected;}
    public int measuredCollected(){return measuredCollected;}
    public int status(){return status;}
    public int measuredRays(){return measuredRays;}
    public int measuredHits(){return measuredHits;}
    private void sampleRate(long tick){
        if(rateTick==Long.MIN_VALUE){rateTick=tick;rateRays=scannedRays;rateHits=rayHits;rateCollected=collected;}
        else if(tick-rateTick>=20){
            measuredRays=(int)Math.round((scannedRays-rateRays)*20.0/(tick-rateTick));
            measuredHits=(int)Math.round((rayHits-rateHits)*20.0/(tick-rateTick));
            measuredCollected=(int)Math.min(Integer.MAX_VALUE,Math.round((collected-rateCollected)*20.0/(tick-rateTick)));
            rateTick=tick;rateRays=scannedRays;rateHits=rayHits;rateCollected=collected;
        }
    }
    private static final long BLOCKED_RETRY_TICKS=10;
    private final TargetScanOrder<ItemEntity> scanOrder=new TargetScanOrder<>();
    private final Map<UUID,Long> retryAfter=new HashMap<>();
    private long nextRetryPrune;
    private long scannedRays, rayHits;
    private final VacuumVisuals visuals=new VacuumVisuals();
    // -X,+X,-Y,+Y,-Z,+Z. Null until initialized from server defaults.
    private int[] extents;
    private boolean enabled=true;
    private boolean connected;
    private int consumption;
    public void initExtents(){
        if(extents==null){
            int r=Config.RADIUS.get();
            extents=new int[]{r,r,Config.DEPTH.get(),0,r,r};
        }
    }
    public int extent(int i){initExtents();return extents[i];}
    public void adjustExtent(int i,int delta){
        if(i<0||i>=6)return;
        initExtents();
        int n=Math.max(i==2?1:0,Math.min(32,extents[i]+delta));
        if(n!=extents[i]){extents[i]=n;setChanged();}
    }
    public AABB workingArea(){
        initExtents();
        return new AABB(worldPosition.getX()-extents[0],worldPosition.getY()-extents[2],worldPosition.getZ()-extents[4],
            worldPosition.getX()+extents[1]+1,worldPosition.getY()+(extents[3]==0?0:extents[3]+1),worldPosition.getZ()+extents[5]+1);
    }
    public boolean enabled(){return enabled;}
    public void toggle(){enabled=!enabled;setChanged();}
    public boolean connected(){return connected;}
    public int consumption(){return consumption;}
    private final class Power extends EnergyStorage {
        Power(int cap){super(cap,1000*(cap/10000),0);}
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
    public VacuumEntity(BlockPos pos,BlockState state){super(IndustrialVacuum.VACUUM_BE.get(),pos,state);power=new Power(MachineTier.of(state).buffer);}
    public EnergyStorage energy(){return power;}
    public int targetCount(){return targets.size();}
    public boolean hasRoute(){return route!=null;}
    public long scannedRays(){return scannedRays;}
    public long rayHits(){return rayHits;}
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries){super.saveAdditional(tag,registries);tag.putInt("Energy",power.getEnergyStored());if(extents!=null)tag.putIntArray("Extents",extents);tag.putBoolean("Enabled",enabled);tag.putInt("RayBudget",rayBudget);tag.putInt("SpeedLimit",speedLimit);tag.putLong("VacuumCollected",collected);}
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries){super.loadAdditional(tag,registries);power.restore(tag.getInt("Energy"));
        int[] saved=tag.getIntArray("Extents");
        extents=saved.length==6?saved:null;
        if(extents!=null)for(int i=0;i<6;i++)extents[i]=Math.max(i==2?1:0,Math.min(32,extents[i]));
        enabled=!tag.contains("Enabled")||tag.getBoolean("Enabled");
        collected=Math.max(0,tag.getLong("VacuumCollected"));
        rayBudget=tag.getInt("RayBudget");if(rayBudget!=0)rayBudget=Math.max(1,Math.min(tier().rays,rayBudget));
        speedLimit=tag.getInt("SpeedLimit");if(speedLimit!=0)speedLimit=Math.max(5,Math.min(tier().speed,speedLimit));
    }
    public static void tick(Level level,BlockPos pos,BlockState state,VacuumEntity self){
        if(level instanceof ServerLevel server){
            self.visuals.begin(server,pos);
            self.work(server);
            self.sampleRate(server.getGameTime());
            self.visuals.publish(server,pos);
        }
    }
    private void release(ServerLevel level,UUID id){
        if(level.getEntity(id) instanceof ItemEntity item){
            CompoundTag d=item.getPersistentData();
            if(d.getLong(CLAIM)==worldPosition.asLong()){d.remove(CLAIM);d.remove(UNTIL);}
        }
    }
    private void clear(ServerLevel level){for(UUID id:targets)release(level,id);targets.clear();retryAfter.clear();}
    private boolean canClaim(ItemEntity item,long now){
        CompoundTag d=item.getPersistentData();
        return !d.contains(UNTIL)||d.getLong(UNTIL)<=now||d.getLong(CLAIM)==worldPosition.asLong();
    }
    private void claim(ItemEntity item,long now){
        CompoundTag d=item.getPersistentData();d.putLong(CLAIM,worldPosition.asLong());d.putLong(UNTIL,now+20);
    }
    private Vec3 center(ItemEntity e){return e.getBoundingBox().getCenter();}
    private void scanTargets(ServerLevel level,BarnEntity barn,AABB area,Vec3 mouth,long now){
        if(now>=nextRetryPrune){
            retryAfter.values().removeIf(until->until<=now);
            nextRetryPrune=now+20;
        }
        // The entity section index is queried at most once per vacuum per tick.
        // No blind rays, and no entity query inside the visibility trace.
        List<TargetScanOrder.Candidate<ItemEntity>> candidates=new ArrayList<>();
        for(ItemEntity item:level.getEntitiesOfClass(ItemEntity.class,area,ItemEntity::isAlive)){
            UUID id=item.getUUID();
            if(targets.contains(id)||!canClaim(item,now)||retryAfter.getOrDefault(id,0L)>now)continue;
            if(item.getItem().isEmpty()||barn.room(item.getItem())<=0)continue;
            candidates.add(new TargetScanOrder.Candidate<>(item.getId(),mouth.distanceToSqr(center(item)),item.getItem().getCount(),item));
        }
        var batch=scanOrder.begin(candidates);
        // Keep the existing per-tier ray budget as the upper bound on new LOS tests.
        for(int i=0;i<rayBudget()&&targets.size()<targetLimit();i++){
            ItemEntity item=batch.next();
            if(item==null)break;
            VacuumScanner.CastResult result=VacuumScanner.cast(level,mouth,item,visuals);
            if(result!=VacuumScanner.CastResult.UNLOADED)scannedRays++;
            if(result==VacuumScanner.CastResult.HIT){
                rayHits++;
                claim(item,now);
                targets.add(item.getUUID());
            }else{
                // Failed candidates cannot consume the entire budget every tick.
                retryAfter.put(item.getUUID(),now+BLOCKED_RETRY_TICKS);
            }
        }
    }
    private void work(ServerLevel level){
        initExtents();
        consumption=0;
        long now=level.getGameTime(), rev=DuctNetwork.revision(level);
        if(rev!=revision||now>=nextRoute){
            revision=rev;route=DuctNetwork.find(level,worldPosition);nextRoute=now+(route==null?40:200);
        }
        BarnEntity barn=route==null?null:route.resolve(level);
        connected=barn!=null;
        if(barn!=null)barn.reportConnection(worldPosition,now);
        AreaDebug.refresh(level,this,now);
        status=!enabled?1:barn==null?2:barn.total()>=barn.capacity()?3:power.getEnergyStored()<energyCost()?4:0;
        if(status!=0){clear(level);return;}
        // Mouth below the collision box. Items must reach it physically.
        Vec3 mouth=new Vec3(worldPosition.getX()+0.5,worldPosition.getY()-0.15,worldPosition.getZ()+0.5);
        AABB area=workingArea();
        for(Iterator<UUID> it=targets.iterator();it.hasNext();){
            UUID id=it.next();Entity e=level.getEntity(id);
            if(!(e instanceof ItemEntity item)||!item.isAlive()||!area.intersects(item.getBoundingBox())||barn.room(item.getItem())==0||!canClaim(item,now)){
                release(level,id);it.remove();continue;
            }
            // Revalidate active suction every tick: newly placed walls still stop items.
            if(VacuumScanner.cast(level,mouth,item,null)!=VacuumScanner.CastResult.HIT){
                retryAfter.put(id,now+BLOCKED_RETRY_TICKS);
                release(level,id);it.remove();
            }
        }
        while(targets.size()>targetLimit()){
            UUID id=targets.iterator().next();release(level,id);targets.remove(id);
        }
        if(targets.size()<targetLimit())scanTargets(level,barn,area,mouth,now);
        if(targets.isEmpty()||!power.consume(energyCost()))return;
        consumption=energyCost();status=5;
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
                    collected+=inserted;setChanged();
                    if(inserted==stack.getCount())item.discard();
                    else item.setItem(stack.copyWithCount(stack.getCount()-inserted));
                }
                release(level,id);it.remove();continue;
            }
            claim(item,now);
            double cap=speedLimit()/100.0;
            double ratio=cap/0.75;
            double speed=Math.min(0.65*ratio,Math.max(0.12*ratio,distance*0.22*ratio));
            Vec3 v=item.getDeltaMovement().scale(0.25).add(delta.normalize().scale(speed));
            double limit=Math.min(cap,distance);
            if(v.length()>limit)v=v.normalize().scale(limit);
            item.setDeltaMovement(v);item.hasImpulse=true;
            visuals.flow(item.getId());
        }
    }
}
