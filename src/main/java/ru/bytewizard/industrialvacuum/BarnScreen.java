package ru.bytewizard.industrialvacuum;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import java.util.Locale;

public final class BarnScreen extends IndustrialScreen<BarnMenu> {
    private static final int LIST_X=10,LIST_Y=104,LIST_W=280,HEADER=16,ROW=19,VISIBLE=4;
    private int scroll;
    private Button up,down;

    public BarnScreen(BarnMenu menu,Inventory inventory,Component title){super(menu,inventory,title);}
    @Override protected void init(){
        super.init();
        up=addRenderableWidget(Button.builder(Component.literal("<"),b->move(-1)).bounds(leftPos+246,topPos+204,19,14).build());
        down=addRenderableWidget(Button.builder(Component.literal(">"),b->move(1)).bounds(leftPos+271,topPos+204,19,14).build());
    }
    private int maxScroll(){return Math.max(0,menu.entries().size()-VISIBLE);}
    private void move(int delta){scroll=Math.max(0,Math.min(maxScroll(),scroll+delta));}
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){
        if(x>=leftPos+LIST_X&&x<leftPos+LIST_X+LIST_W&&y>=topPos+LIST_Y&&y<topPos+200&&vertical!=0){
            move(vertical>0?-1:1);return true;
        }
        return super.mouseScrolled(x,y,horizontal,vertical);
    }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partialTick){
        move(0);
        up.active=scroll>0;down.active=scroll<maxScroll();
        super.render(g,mouseX,mouseY,partialTick);
        // Show full localized item name when a long title has been shortened.
        int row=(mouseY-topPos-LIST_Y-HEADER)/ROW;
        if(mouseX>=leftPos+LIST_X+5&&mouseX<leftPos+LIST_X+212&&mouseY>=topPos+LIST_Y+HEADER&&
            row>=0&&row<VISIBLE&&scroll+row<menu.entries().size()){
            var item=menu.entries().get(scroll+row).item();
            if(font.width(item.getHoverName())>180)g.renderTooltip(font,item.getHoverName(),mouseX,mouseY);
        }
    }
    private String fmt(long value){return value<0?"—":String.format(Locale.ROOT,"%,d",value).replace(',',' ');}
    private String rate(long value){return value<0?"—":fmt(value);}
    @Override protected void renderBg(GuiGraphics g,float partialTick,int mouseX,int mouseY){
        frame(g);
        panel(g,10,32,280,28);
        bar(g,18,50,264,5,menu.total(),menu.capacity(),menu.capacity()>0&&menu.total()>=menu.capacity()?WARN:CYAN);
        for(int i=0;i<4;i++)panel(g,10+i*71,66,67,31);
        panel(g,LIST_X,LIST_Y,LIST_W,HEADER+VISIBLE*ROW+2);
        rect(g,LIST_X+1,LIST_Y+1,LIST_W-2,HEADER-1,BODY);
        for(int i=0;i<VISIBLE&&scroll+i<menu.entries().size();i++){
            int y=LIST_Y+HEADER+i*ROW;
            rect(g,LIST_X+1,y,LIST_W-9,ROW,i%2==0?PANEL:0xff24343f);
            rect(g,LIST_X+4,y+ROW-1,LIST_W-16,1,EDGE);
        }
        if(maxScroll()>0){
            int h=VISIBLE*ROW-4;
            int thumb=Math.max(9,h*VISIBLE/menu.entries().size());
            int y=LIST_Y+HEADER+2+(h-thumb)*scroll/maxScroll();
            rect(g,LIST_X+LIST_W-6,LIST_Y+HEADER+2,3,h,BODY);
            rect(g,LIST_X+LIST_W-6,y,3,thumb,CYAN);
        }
    }
    private void metric(GuiGraphics g,int column,String key,String value,int color){
        int x=15+column*71;
        number(g,tr(key).getString(),x,72,57,MUTED);
        number(g,value,x,85,57,color);
    }
    @Override protected void renderLabels(GuiGraphics g,int mouseX,int mouseY){
        label(g,title,10,12,TEXT);
        Component linked=tr("barn_connections",menu.connected());
        number(g,linked.getString(),Math.max(160,290-font.width(linked)),12,130,CYAN);
        label(g,tr("fill"),18,38,MUTED);
        String fill=menu.ready()?fmt(menu.total())+" / "+fmt(menu.capacity()):"—";
        int percent=menu.capacity()>0?(int)Math.round(100.0*menu.total()/menu.capacity()):0;
        String right=fill+(menu.ready()?"   "+percent+"%":"");
        g.drawString(font,right,282-font.width(right),38,TEXT,false);
        metric(g,0,"collected",menu.ready()?fmt(menu.collected()):"—",TEXT);
        metric(g,1,"exported",menu.ready()?fmt(menu.exported()):"—",TEXT);
        metric(g,2,"barn_in_rate",rate(menu.inputRate()),CYAN);
        metric(g,3,"barn_out_rate",rate(menu.outputRate()),CYAN);
        label(g,tr("barn_resource"),16,109,MUTED);
        Component count=tr("barn_amount");
        label(g,count,279-font.width(count),109,MUTED);
        if(!menu.ready()||menu.entries().isEmpty()){
            g.drawCenteredString(font,tr(menu.ready()?"barn_empty":"barn_loading"),150,150,MUTED);
        }else{
            for(int i=0;i<VISIBLE&&scroll+i<menu.entries().size();i++){
                var entry=menu.entries().get(scroll+i);
                int y=LIST_Y+HEADER+i*ROW;
                g.renderItem(entry.item(),16,y+1);
                String name=entry.item().getHoverName().getString();
                if(font.width(name)>180)name=font.plainSubstrByWidth(name,174)+"…";
                g.drawString(font,name,39,y+6,TEXT,false);
                String amount=fmt(entry.amount());
                g.drawString(font,amount,279-font.width(amount),y+6,CYAN,false);
            }
        }
        label(g,tr("barn_types",menu.entries().size()),12,207,MUTED);
        label(g,tr("pipe_output"),115,207,MUTED);
        if(maxScroll()>0){
            String position=(scroll+1)+"–"+Math.min(scroll+VISIBLE,menu.entries().size());
            number(g,position,204,207,38,MUTED);
        }
    }
}
