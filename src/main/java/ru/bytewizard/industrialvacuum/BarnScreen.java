package ru.bytewizard.industrialvacuum;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class BarnScreen extends IndustrialScreen<BarnMenu> {
    private Button prev,next;
    public BarnScreen(BarnMenu menu,Inventory inventory,Component title){super(menu,inventory,title);}
    @Override protected void init(){
        super.init();
        prev=control(10,193,52,20,Component.literal("<"),0);
        next=control(142,193,52,20,Component.literal(">"),1);
    }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partialTick){
        prev.active=menu.page()>0;next.active=menu.page()<BarnMenu.PAGES-1;
        super.render(g,mouseX,mouseY,partialTick);
    }
    @Override protected void renderBg(GuiGraphics g,float partialTick,int mouseX,int mouseY){
        frame(g);
        panel(g,10,32,280,25);
        bar(g,18,48,264,5,menu.total(),menu.capacity(),menu.total()>=menu.capacity()&&menu.capacity()>0?WARN:CYAN);
        panel(g,10,60,184,121);
        panel(g,200,60,90,121);
        for(int i=0;i<BarnMenu.PAGE_SIZE;i++){
            int x=12+(i%8)*23,y=63+(i/8)*27;
            rect(g,x,y,18,18,EDGE);
            rect(g,x+1,y+1,16,16,BODY);
        }
    }
    @Override protected void renderLabels(GuiGraphics g,int mouseX,int mouseY){
        label(g,title,10,12,TEXT);
        Component view=tr("read_only");
        label(g,view,290-font.width(view),12,MUTED);
        label(g,tr("fill"),18,38,MUTED);
        String fill=menu.total()+" / "+menu.capacity();
        g.drawString(font,fill,282-font.width(fill),38,TEXT,false);
        for(int i=0;i<BarnMenu.PAGE_SIZE;i++){
            int amount=menu.amount(i);
            if(amount>0)number(g,Integer.toString(amount),12+(i%8)*23,82+(i/8)*27,21,CYAN);
        }
        label(g,tr("collected"),207,69,MUTED);
        number(g,Long.toString(menu.collected()),207,81,75,TEXT);
        label(g,tr("exported"),207,102,MUTED);
        number(g,Long.toString(menu.exported()),207,114,75,TEXT);
        label(g,tr("vacuums"),207,135,MUTED);
        number(g,Integer.toString(menu.connected()),207,147,75,CYAN);
        g.drawCenteredString(font,tr("page",menu.page()+1,BarnMenu.PAGES),102,199,TEXT);
        label(g,tr("pipe_output"),200,199,MUTED);
    }
}
