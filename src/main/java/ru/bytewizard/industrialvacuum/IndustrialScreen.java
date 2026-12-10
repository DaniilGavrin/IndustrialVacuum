package ru.bytewizard.industrialvacuum;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

abstract class IndustrialScreen<T extends MachineMenu> extends AbstractContainerScreen<T> {
    static final int FRAME=0xff4b606c, BODY=0xff111c25, PANEL=0xff1d2b36, EDGE=0xff314652;
    static final int TEXT=0xffe6edf2, MUTED=0xff9aafbd, CYAN=0xff56ceca, WARN=0xffe8b55d, RED=0xffe37a76;
    IndustrialScreen(T menu,Inventory inventory,Component title){
        super(menu,inventory,title);
        imageWidth=300;imageHeight=222;
    }
    @Override protected void init(){
        imageWidth=Math.max(296,width-20);
        imageHeight=Math.max(216,height-16);
        super.init();
    }
    static String fmt(long value){return value<0?"—":String.format(java.util.Locale.ROOT,"%,d",value).replace(',',' ');}
    void large(GuiGraphics g,String value,int x,int y,int maxWidth,int color,float preferred){
        float scale=Math.min(preferred,maxWidth/(float)Math.max(1,font.width(value)));
        g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale(scale,scale,1);
        g.drawString(font,value,0,0,color,false);g.pose().popPose();
    }
    void header(GuiGraphics g,MachineTier tier){
        number(g,title.getString(),12,12,Math.max(100,imageWidth-114),TEXT);
        String text=tier.name();
        g.drawString(font,text,imageWidth-12-font.width(text),12,tier.color,false);
    }
    static Component tr(String key,Object... values){return Component.translatable("gui.industrialvacuum."+key,values);}
    void rect(GuiGraphics g,int x,int y,int w,int h,int color){g.fill(leftPos+x,topPos+y,leftPos+x+w,topPos+y+h,color);}
    void panel(GuiGraphics g,int x,int y,int w,int h){
        rect(g,x,y,w,h,EDGE);rect(g,x+1,y+1,w-2,h-2,PANEL);
    }
    void frame(GuiGraphics g){
        rect(g,0,0,imageWidth,imageHeight,FRAME);
        rect(g,2,2,imageWidth-4,imageHeight-4,BODY);
        rect(g,2,2,imageWidth-4,2,CYAN);
        rect(g,2,imageHeight-4,imageWidth-4,1,EDGE);
        rect(g,10,26,imageWidth-20,1,EDGE);
    }
    void label(GuiGraphics g,Component text,int x,int y,int color){g.drawString(font,text,x,y,color,false);}
    void number(GuiGraphics g,String value,int x,int y,int width,int color){
        int actual=font.width(value);
        if(actual<=width){g.drawString(font,value,x,y,color,false);return;}
        float scale=width/(float)actual;
        g.pose().pushPose();
        g.pose().translate(x,y,0);
        g.pose().scale(scale,scale,1);
        g.drawString(font,value,0,0,color,false);
        g.pose().popPose();
    }
    void bar(GuiGraphics g,int x,int y,int w,int h,long value,long max,int color){
        rect(g,x,y,w,h,0xff0a131a);
        int filled=max<=0?0:(int)Math.round(w*Math.max(0.0,Math.min(1.0,value/(double)max)));
        if(filled>0)rect(g,x,y,filled,h,color);
    }
    Button control(int x,int y,int w,int h,Component label,int id){
        return addRenderableWidget(new PanelButton(leftPos+x,topPos+y,w,h,label,b->send(id)));
    }
    protected void send(int id){if(minecraft!=null&&minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id);}
    // Keep vanilla keyboard handling, narration, focus and click sounds.
    private final class PanelButton extends Button {
        PanelButton(int x,int y,int w,int h,Component text,OnPress press){
            super(x,y,w,h,text,press,DEFAULT_NARRATION);
        }
        @Override protected void renderWidget(GuiGraphics g,int mouseX,int mouseY,float partialTick){
            int x=getX(),y=getY(),w=getWidth(),h=getHeight();
            int border=!active?EDGE:isHoveredOrFocused()?CYAN:FRAME;
            g.fill(x,y,x+w,y+h,border);
            g.fill(x+1,y+1,x+w-1,y+h-1,!active?BODY:isHoveredOrFocused()?0xff294955:PANEL);
            float scale=Math.min(Math.max(1f,h/18f),(w-4)/(float)Math.max(1,font.width(getMessage())));
            g.pose().pushPose();
            g.pose().translate(x+w/2.0,y+(h-8*scale)/2.0,0);g.pose().scale(scale,scale,1);
            g.drawCenteredString(font,getMessage(),0,0,!active?MUTED:TEXT);
            g.pose().popPose();
        }
    }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partialTick){
        super.render(g,mouseX,mouseY,partialTick);
        renderTooltip(g,mouseX,mouseY);
    }
}
