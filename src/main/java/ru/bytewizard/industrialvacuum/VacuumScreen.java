package ru.bytewizard.industrialvacuum;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class VacuumScreen extends IndustrialScreen<VacuumMenu> {
    private static final String[] AXES={"X","Y","Z"};
    private final Button[] adjust=new Button[12];
    private Button toggle,debug;
    public VacuumScreen(VacuumMenu menu,Inventory inventory,Component title){super(menu,inventory,title);}
    @Override protected void init(){
        super.init();
        for(int i=0;i<6;i++){
            int x=i%2==0?134:212,y=68+(i/2)*25;
            adjust[i*2]=control(x,y,17,18,Component.literal("-"),i*2);
            adjust[i*2+1]=control(x+43,y,17,18,Component.literal("+"),i*2+1);
        }
        toggle=control(10,193,137,20,tr("turn_off"),VacuumMenu.TOGGLE);
        debug=control(153,193,137,20,tr("debug_off"),VacuumMenu.DEBUG);
    }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partialTick){
        for(int i=0;i<6;i++){
            adjust[i*2].active=menu.extent(i)>(i==2?1:0);
            adjust[i*2+1].active=menu.extent(i)<32;
        }
        toggle.setMessage(tr(menu.enabled()?"turn_off":"turn_on"));
        debug.setMessage(tr(menu.debug()?"debug_on":"debug_off"));
        debug.active=menu.canDebug();
        super.render(g,mouseX,mouseY,partialTick);
    }
    @Override protected void renderBg(GuiGraphics g,float partialTick,int mouseX,int mouseY){
        frame(g);
        panel(g,10,34,101,108);
        panel(g,117,34,173,108);
        bar(g,18,63,85,6,menu.energy(),menu.energyMax(),CYAN);
        for(int i=0;i<6;i++){
            int x=i%2==0?153:231,y=68+(i/2)*25;
            rect(g,x,y,22,18,BODY);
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
        label(g,tr("working_area"),125,42,TEXT);
        g.drawCenteredString(font,Component.literal("-"),164,56,MUTED);
        g.drawCenteredString(font,Component.literal("+"),242,56,MUTED);
        for(int i=0;i<3;i++){
            int y=68+i*25;
            label(g,Component.literal(AXES[i]),123,y+5,MUTED);
            g.drawCenteredString(font,Integer.toString(menu.extent(i*2)),164,y+5,TEXT);
            g.drawCenteredString(font,Integer.toString(menu.extent(i*2+1)),242,y+5,TEXT);
        }
        int x=menu.extent(0)+menu.extent(1)+1,z=menu.extent(4)+menu.extent(5)+1;
        int y=menu.extent(2)+(menu.extent(3)==0?0:menu.extent(3)+1);
        // Show the real bounding volume, not an assumed symmetrical radius.
        label(g,Component.literal(x+" x "+y+" x "+z),220,42,CYAN);
        label(g,tr("scanned"),18,156,MUTED);
        number(g,Long.toString(menu.rays()),18,168,121,TEXT);
        label(g,tr("hits"),161,156,MUTED);
        number(g,Long.toString(menu.hits()),161,168,121,CYAN);
    }
}
