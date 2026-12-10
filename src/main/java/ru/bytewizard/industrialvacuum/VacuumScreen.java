package ru.bytewizard.industrialvacuum;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class VacuumScreen extends IndustrialScreen<VacuumMenu> {
    private static final String[] DIRECTIONS={"west","east","down","up","north","south"};
    private final Button[] adjust=new Button[12];
    private Button toggle,debug,area;
    public VacuumScreen(VacuumMenu menu,Inventory inventory,Component title){super(menu,inventory,title);}
    @Override protected void init(){
        super.init();
        for(int i=0;i<6;i++){
            int x=i%2==0?124:207,y=65+(i/2)*29;
            adjust[i*2]=control(x,y,17,15,Component.literal("-"),i*2);
            adjust[i*2+1]=control(x+57,y,17,15,Component.literal("+"),i*2+1);
        }
        toggle=control(10,193,90,20,tr("turn_off_short"),VacuumMenu.TOGGLE);
        debug=control(105,193,90,20,tr("debug_off"),VacuumMenu.DEBUG);
        area=control(200,193,90,20,tr("area_off"),VacuumMenu.AREA);
    }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partialTick){
        for(int i=0;i<6;i++){
            adjust[i*2].active=menu.extent(i)>(i==2?1:0);
            adjust[i*2+1].active=menu.extent(i)<32;
        }
        toggle.setMessage(tr(menu.enabled()?"turn_off_short":"turn_on_short"));
        debug.setMessage(tr(menu.debug()?"rays_on":"rays_off"));
        debug.active=menu.canDebug();
        area.setMessage(tr(menu.areaVisible()?"area_on":"area_off"));
        super.render(g,mouseX,mouseY,partialTick);
    }
    @Override protected void renderBg(GuiGraphics g,float partialTick,int mouseX,int mouseY){
        frame(g);
        panel(g,10,34,101,108);
        panel(g,117,34,173,108);
        bar(g,18,63,85,6,menu.energy(),menu.energyMax(),CYAN);
        for(int i=0;i<6;i++){
            int x=i%2==0?142:225,y=65+(i/2)*29;
            rect(g,x,y,39,15,BODY);
        }
        panel(g,10,148,137,36);
        panel(g,153,148,137,36);
    }
    @Override protected void renderLabels(GuiGraphics g,int mouseX,int mouseY){
        label(g,title,10,12,TEXT);
        Component state=tr(menu.enabled()?"enabled":"disabled");
        label(g,state,290-font.width(state),12,menu.enabled()?CYAN:WARN);
        label(g,tr("energy"),18,42,MUTED);
        number(g,menu.energy()+" / "+menu.energyMax(),18,53,85,TEXT);
        label(g,Component.literal(menu.consumption()+" FE/t"),18,73,CYAN);
        label(g,tr("barn_link"),18,92,MUTED);
        label(g,tr(menu.connected()?"connected":"disconnected"),18,103,menu.connected()?CYAN:RED);
        label(g,tr("targets",menu.targets()),18,123,TEXT);
        label(g,tr("working_area"),124,41,TEXT);
        int x=menu.extent(0)+menu.extent(1)+1,z=menu.extent(4)+menu.extent(5)+1;
        int y=menu.extent(2)+(menu.extent(3)==0?0:menu.extent(3)+1);
        String size=x+" x "+y+" x "+z;
        g.drawString(font,size,284-font.width(size),41,CYAN,false);
        for(int i=0;i<6;i++){
            int cx=i%2==0?161:244,ry=65+(i/2)*29;
            g.drawCenteredString(font,tr("dir_"+DIRECTIONS[i]),cx,ry-10,MUTED);
            g.drawCenteredString(font,Integer.toString(menu.extent(i)),cx,ry+4,TEXT);
        }
        label(g,tr("scanned"),18,156,MUTED);
        number(g,Long.toString(menu.rays()),18,168,121,TEXT);
        label(g,tr("hits"),161,156,MUTED);
        number(g,Long.toString(menu.hits()),161,168,121,CYAN);
    }
}
