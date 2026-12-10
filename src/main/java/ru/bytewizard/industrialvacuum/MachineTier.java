package ru.bytewizard.industrialvacuum;

public enum MachineTier {
    BASIC(48,75,32,100,10000,1000,0xffa4adb8),
    ADVANCED(96,100,64,200,20000,10000,0xff42c579),
    ELITE(192,150,128,400,40000,100000,0xff458dff),
    ULTIMATE(384,200,256,800,80000,1000000,0xffb36cff);
    public final int rays,speed,targets,energy,buffer,storage,color;
    MachineTier(int rays,int speed,int targets,int energy,int buffer,int storage,int color){
        this.rays=rays;this.speed=speed;this.targets=targets;this.energy=energy;this.buffer=buffer;this.storage=storage;this.color=color;
    }
    public static MachineTier byId(int i){return values()[Math.max(0,Math.min(values().length-1,i))];}
    public String key(){return name().toLowerCase(java.util.Locale.ROOT);}
    public static MachineTier of(net.minecraft.world.level.block.state.BlockState state){
        return state.getBlock() instanceof MachineBlock b?b.tier():BASIC;
    }
}
