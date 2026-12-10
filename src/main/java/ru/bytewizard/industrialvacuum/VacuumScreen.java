package ru.bytewizard.industrialvacuum;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.Locale;

public final class VacuumScreen extends IndustrialScreen<VacuumMenu> {
    private static final String[] DIRECTIONS={"west","east","down","up","north","south"};
    private final Button[] adjust=new Button[12],presets=new Button[4];
    private Button toggle,debug,area;
    private PerformanceSlider rays,speed;
    private int leftW,rightX,rightW,footer,step,statsY;
    public VacuumScreen(VacuumMenu menu,Inventory inventory,Component title){super(menu,inventory,title);}
    @Override protected void init(){
        super.init();
        leftW=(imageWidth-28)/2;rightX=18+leftW;rightW=imageWidth-rightX-10;
        footer=imageHeight-27;statsY=footer-36;
        step=Math.max(24,(statsY-55)/3);
        int cell=(leftW-12)/2;
        for(int i=0;i<6;i++){
            int x=16+(i%2)*cell,y=55+(i/2)*step;
            adjust[i*2]=control(x,y,16,15,Component.literal("-"),i*2);
            adjust[i*2+1]=control(x+cell-21,y,16,15,Component.literal("+"),i*2+1);
        }
        int third=(imageWidth-30)/3;
        toggle=control(10,footer,third,19,tr("turn_off_short"),VacuumMenu.TOGGLE);
        debug=control(15+third,footer,third,19,tr("rays_off"),VacuumMenu.DEBUG);
        area=control(20+2*third,footer,imageWidth-30-2*third,19,tr("area_off"),VacuumMenu.AREA);
        int sw=rightW-16;
        rays=addRenderableWidget(new PerformanceSlider(rightX+8,58,sw,0));
        speed=addRenderableWidget(new PerformanceSlider(rightX+8,91,sw,1));
        int pw=(rightW-19)/4;
        for(int i=0;i<4;i++)presets[i]=control(rightX+8+i*(pw+1),119,pw,15,Component.literal(""+(i+1)),15+i);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        for(int i=0;i<6;i++){
            adjust[i*2].active=menu.extent(i)>(i==2?1:0);
            adjust[i*2+1].active=menu.extent(i)<32;
        }
        for(int i=0;i<4;i++){
            MachineTier t=MachineTier.byId(i);
            boolean selected=menu.rayBudget()==t.rays&&menu.speedLimit()==t.speed;
            presets[i].active=i<=menu.tier().ordinal();
            presets[i].setMessage(Component.literal((selected?"*":"")+(rightW>=260?t.name():String.valueOf(i+1))));
            presets[i].setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(t.name()+" / "+t.rays+" / "+String.format(Locale.ROOT,"%.2f",t.speed/100.0))));
        }
        toggle.setMessage(tr(menu.enabled()?"turn_off_short":"turn_on_short"));
        debug.setMessage(tr(menu.debug()?"rays_on":"rays_off"));debug.active=menu.canDebug();
        area.setMessage(tr(menu.areaVisible()?"area_on":"area_off"));
        rays.sync();speed.sync();
        super.render(g,mx,my,partial);
    }
    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
        frame(g);
        panel(g,10,32,leftW,statsY-37);
        panel(g,rightX,32,rightW,statsY-37);
        panel(g,10,statsY,imageWidth-20,31);
        int cell=(leftW-12)/2;
        for(int i=0;i<6;i++){
            int x=16+(i%2)*cell,y=55+(i/2)*step;
            rect(g,x+17,y,Math.max(1,cell-39),15,BODY);
        }
        if(statsY>=177){
            int y=146;
            bar(g,rightX+8,y+13,rightW-16,5,menu.energy(),menu.energyMax(),CYAN);
        }
    }
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){
        header(g,menu.tier());
        label(g,tr("working_area"),16,37,MUTED);
        int x=menu.extent(0)+menu.extent(1)+1,z=menu.extent(4)+menu.extent(5)+1;
        int y=menu.extent(2)+(menu.extent(3)==0?0:menu.extent(3)+1);
        String dims=x+" × "+y+" × "+z;
        if(leftW>=184)g.drawString(font,dims,10+leftW-6-font.width(dims),37,CYAN,false);
        else number(g,dims,16,statsY-16,leftW-12,CYAN);
        int cell=(leftW-12)/2;
        for(int i=0;i<6;i++){
            int xx=16+(i%2)*cell,yy=55+(i/2)*step;
            String name=tr("dir_"+DIRECTIONS[i]).getString();
            number(g,name,xx,yy-9,cell-4,MUTED);
            g.drawCenteredString(font,Integer.toString(menu.extent(i)),xx+(cell-5)/2,yy+4,TEXT);
        }
        label(g,tr("performance"),rightX+8,37,MUTED);
        number(g,tr("ray_setting").getString(),rightX+8,49,rightW-16,TEXT);
        number(g,tr("speed_setting").getString(),rightX+8,82,rightW-16,TEXT);
        if(statsY>=177){
            label(g,tr("energy"),rightX+8,146,MUTED);
            String en=fmt(menu.energy())+" / "+fmt(menu.energyMax());
            number(g,en,rightX+8,166,rightW-16,TEXT);
            if(statsY>=207){
                number(g,tr("ray_rate",fmt((long)menu.rayBudget()*20/menu.scanInterval())).getString(),rightX+8,181,rightW-16,CYAN);
                number(g,tr("target_limit",menu.targets(),menu.targetLimit()).getString(),rightX+8,193,rightW-16,MUTED);
            }
        }
        int col=(imageWidth-32)/4;
        stat(g,16,statsY+5,col-5,"scanned",fmt(menu.rays()),TEXT);
        stat(g,16+col,statsY+5,col-5,"hits",fmt(menu.hits()),CYAN);
        int ex=16+2*col,bx=16+3*col;
        number(g,tr("energy").getString(),ex,statsY+3,col-5,MUTED);
        number(g,fmt(menu.energy())+" / "+fmt(menu.energyMax()),ex,statsY+12,col-5,TEXT);
        number(g,menu.consumption()+" / "+menu.energyCost()+" FE/t",ex,statsY+21,col-5,CYAN);
        number(g,tr("barn_link").getString(),bx,statsY+3,col-5,MUTED);
        number(g,tr(menu.connected()?"connected":"disconnected").getString(),bx,statsY+12,col-5,menu.connected()?CYAN:RED);
        number(g,tr("target_limit",menu.targets(),menu.targetLimit()).getString(),bx,statsY+21,col-5,TEXT);
    }
    private void stat(GuiGraphics g,int x,int y,int w,String key,String value,int color){
        number(g,tr(key).getString(),x,y,w,MUTED);
        large(g,value,x,y+12,w,color,1.15f);
    }

    private final class PerformanceSlider extends AbstractSliderButton {
        final int field;
        private int last=-1,hold;
        PerformanceSlider(int x,int y,int width,int field){
            super(x+leftPos,y+topPos,width,18,Component.empty(),0);
            this.field=field;sync();
        }
        private int min(){return field==0?1:5;}
        private int max(){return field==0?menu.tier().rays:menu.tier().speed;}
        private int selected(){return min()+(int)Math.round(value*(max()-min()));}
        private int serverValue(){return field==0?menu.rayBudget():menu.speedLimit();}
        void sync(){
            if(hold>0&&serverValue()!=last){hold--;return;}
            hold=0;
            value=Math.max(0,Math.min(1,(serverValue()-min())/(double)Math.max(1,max()-min())));
            last=serverValue();updateMessage();
        }
        @Override protected void updateMessage(){
            int n=selected();
            setMessage(Component.literal(field==0?n+" / "+max():String.format(Locale.ROOT,"%.2f / %.2f",n/100.0,max()/100.0)));
        }
        @Override protected void applyValue(){
            int n=selected();if(n==last)return;
            last=n;hold=30;
            PacketDistributor.sendToServer(new PerformanceUpdate(menu.containerId,field,n));
        }
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){
            int x=getX(),y=getY(),w=getWidth(),h=getHeight();
            g.fill(x,y,x+w,y+h,BODY);g.fill(x+3,y+h-5,x+w-3,y+h-2,EDGE);
            int k=(int)Math.round((w-10)*value);
            g.fill(x+3,y+h-5,x+5+k,y+h-2,CYAN);
            g.fill(x+3+k,y+h-7,x+7+k,y+h, isHoveredOrFocused()?TEXT:CYAN);
            g.drawCenteredString(font,getMessage(),x+w/2,y+2,TEXT);
        }
    }
}
