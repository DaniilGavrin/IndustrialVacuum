package ru.bytewizard.industrialvacuum;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;

public final class VacuumMenu extends MachineMenu {
    private static final int SIZE=23;
    public static final int TOGGLE=12,DEBUG=13,AREA=14;
    private final VacuumEntity vacuum;
    public VacuumMenu(int id,Inventory inventory){this(id,inventory,null);}
    public VacuumMenu(int id,Inventory inventory,VacuumEntity vacuum){
        super(ModMenus.VACUUM.get(),id,vacuum,vacuum==null?new SimpleContainerData(SIZE):serverData(vacuum,inventory.player));
        this.vacuum=vacuum;
    }
    private static ContainerData serverData(VacuumEntity v,Player player){
        return new ContainerData(){
            public int getCount(){return SIZE;}
            public void set(int index,int value){}
            public int get(int i){
                if(i>=0&&i<6)return v.extent(i);
                if(i>=12&&i<16)return word(v.scannedRays(),i-12);
                if(i>=16&&i<20)return word(v.rayHits(),i-16);
                return switch(i){
                    case 6->v.energy().getEnergyStored();
                    case 7->v.energy().getMaxEnergyStored();
                    case 8->v.enabled()?1:0;
                    case 9->v.connected()?1:0;
                    case 10->v.targetCount();
                    case 11->v.consumption();
                    case 20->player instanceof ServerPlayer p&&VacuumDebug.enabledFor(p)?1:0;
                    case 21->player.hasPermissions(2)?1:0;
                    case 22->player instanceof ServerPlayer p&&AreaDebug.selected(p,v)?1:0;
                    default->0;
                };
            }
        };
    }
    public int extent(int i){return data.get(i);}
    public int energy(){return data.get(6);}
    public int energyMax(){return data.get(7);}
    public boolean enabled(){return data.get(8)!=0;}
    public boolean connected(){return data.get(9)!=0;}
    public int targets(){return data.get(10);}
    public int consumption(){return data.get(11);}
    public long rays(){return readWords(12,4);}
    public long hits(){return readWords(16,4);}
    public boolean debug(){return data.get(20)!=0;}
    public boolean canDebug(){return data.get(21)!=0;}
    public boolean areaVisible(){return data.get(22)!=0;}
    @Override public boolean clickMenuButton(Player player,int id){
        if(vacuum==null||!stillValid(player))return false;
        if(id>=0&&id<12){vacuum.adjustExtent(id/2,id%2==0?-1:1);AreaDebug.changed(vacuum);}
        else if(id==TOGGLE)vacuum.toggle();
        else if(id==DEBUG&&player instanceof ServerPlayer p&&p.hasPermissions(2))VacuumDebug.toggleFor(p);
        else if(id==AREA&&player instanceof ServerPlayer p)AreaDebug.toggle(p,vacuum);
        else return false;
        broadcastChanges();
        return true;
    }
}
