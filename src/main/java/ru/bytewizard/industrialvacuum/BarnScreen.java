package ru.bytewizard.industrialvacuum;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class BarnScreen extends IndustrialScreen<BarnMenu> {
    private static final int LIST_X=10,LIST_Y=104,HEADER=16,ROW=23;
    private int scroll,listW,listH,visible,footer;
    private Button up,down;
    public BarnScreen(BarnMenu menu,Inventory inventory,Component title){super(menu,inventory,title);}
    @Override protected void init(){
        super.init();
        footer=imageHeight-22;listW=imageWidth-20;listH=footer-LIST_Y-4;
        visible=Math.max(1,(listH-HEADER-2)/ROW);
        up=addRenderableWidget(Button.builder(Component.literal("<"),b->move(-1)).bounds(leftPos+imageWidth-57,topPos+footer,20,14).build());
        down=addRenderableWidget(Button.builder(Component.literal(">"),b->move(1)).bounds(leftPos+imageWidth-32,topPos+footer,20,14).build());
    }
    private int maxScroll(){return Math.max(0,menu.entries().size()-visible);}
    private void move(int delta){scroll=Math.max(0,Math.min(maxScroll(),scroll+delta));}
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){
        if(x>=leftPos+LIST_X&&x<leftPos+LIST_X+listW&&y>=topPos+LIST_Y&&y<topPos+footer&&vertical!=0){
            move(vertical>0?-1:1);return true;
        }
        return super.mouseScrolled(x,y,horizontal,vertical);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        move(0);up.active=scroll>0;down.active=scroll<maxScroll();
        super.render(g,mx,my,partial);
        int row=(my-topPos-LIST_Y-HEADER)/ROW;
        if(mx>=leftPos+LIST_X+6&&mx<leftPos+LIST_X+listW-90&&my>=topPos+LIST_Y+HEADER&&row>=0&&row<visible&&scroll+row<menu.entries().size()){
            var item=menu.entries().get(scroll+row).item();
            g.renderTooltip(font,item.getHoverName(),mx,my);
        }
    }
    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
        frame(g);
        panel(g,10,31,imageWidth-20,31);
        bar(g,18,53,imageWidth-36,5,menu.total(),menu.capacity(),menu.capacity()>0&&menu.total()>=menu.capacity()?WARN:CYAN);
        int col=(imageWidth-32)/4;
        for(int i=0;i<4;i++)panel(g,10+i*(col+4),68,col,29);
        panel(g,LIST_X,LIST_Y,listW,listH);
        rect(g,LIST_X+1,LIST_Y+1,listW-2,HEADER-1,BODY);
        for(int i=0;i<visible&&scroll+i<menu.entries().size();i++){
            int y=LIST_Y+HEADER+i*ROW;
            rect(g,LIST_X+1,y,listW-9,ROW,i%2==0?PANEL:0xff24343f);
            rect(g,LIST_X+5,y+ROW-1,listW-15,1,EDGE);
            var entry=menu.entries().get(scroll+i);
            int barW=Math.max(30,(listW-110)/2);
            bar(g,39,y+17,barW,2,entry.amount(),menu.total(),0xff438c8e);
        }
        if(maxScroll()>0){
            int h=visible*ROW-4;
            int thumb=Math.max(9,h*visible/menu.entries().size());
            int y=LIST_Y+HEADER+2+(h-thumb)*scroll/maxScroll();
            rect(g,LIST_X+listW-6,LIST_Y+HEADER+2,3,h,BODY);
            rect(g,LIST_X+listW-6,y,3,thumb,CYAN);
        }
    }
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){
        header(g,menu.tier());
        label(g,tr("fill"),18,37,MUTED);
        String fill=menu.ready()?fmt(menu.total())+" / "+fmt(menu.capacity()):"—";
        int percent=menu.capacity()>0?(int)Math.round(100.0*menu.total()/menu.capacity()):0;
        String right=fill+(menu.ready()?"   "+percent+"%":"");
        g.drawString(font,right,imageWidth-18-font.width(right),37,TEXT,false);
        int col=(imageWidth-32)/4;
        metric(g,0,col,"collected",menu.ready()?fmt(menu.collected()):"—",TEXT);
        metric(g,1,col,"exported",menu.ready()?fmt(menu.exported()):"—",TEXT);
        metric(g,2,col,"barn_in_rate",fmt(menu.inputRate()),CYAN);
        metric(g,3,col,"barn_out_rate",fmt(menu.outputRate()),CYAN);
        label(g,tr("barn_resource"),16,109,MUTED);
        Component count=tr("barn_amount");
        label(g,count,imageWidth-21-font.width(count),109,MUTED);
        if(!menu.ready()||menu.entries().isEmpty()){
            g.drawCenteredString(font,tr(menu.ready()?"barn_empty":"barn_loading"),imageWidth/2,LIST_Y+listH/2,MUTED);
        }else for(int i=0;i<visible&&scroll+i<menu.entries().size();i++){
            var entry=menu.entries().get(scroll+i);int y=LIST_Y+HEADER+i*ROW;
            g.renderItem(entry.item(),16,y+3);
            int maxName=listW-114;String name=entry.item().getHoverName().getString();
            if(font.width(name)>maxName)name=font.plainSubstrByWidth(name,Math.max(1,maxName-6))+"…";
            g.drawString(font,name,39,y+4,TEXT,false);
            String amount=fmt(entry.amount());
            g.drawString(font,amount,imageWidth-21-font.width(amount),y+7,CYAN,false);
        }
        String info=tr("barn_types",menu.entries().size()).getString()+"  |  "+tr("barn_connections",menu.connected()).getString();
        number(g,info,12,footer+3,imageWidth-76,MUTED);
    }
    private void metric(GuiGraphics g,int i,int col,String key,String value,int color){
        int x=15+i*(col+4);
        number(g,tr(key).getString(),x,73,col-10,MUTED);
        large(g,value,x,85,col-10,color,1.2f);
    }
}
