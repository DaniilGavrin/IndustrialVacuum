package ru.bytewizard.industrialvacuum;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.Locale;

public final class VacuumScreen extends IndustrialScreen<VacuumMenu> {
    private static final String[] DIRECTIONS={"west","east","down","up","north","south"};
    private final Button[] adjust=new Button[12],presets=new Button[4];
    private Button toggle,debug,area;
    private PerformanceSlider rays,speed;
    private float scale=1;
    private int w,h,leftW,rightX,rightW,footer,mainY,mainH,cell,chartY,chartH;
    private final int[][] history=new int[3][60];
    private int samples,head,sampleTicks;
    private boolean charts;
    @Override protected void containerTick(){
        super.containerTick();
        if(++sampleTicks>=20){sampleTicks=0;
            history[0][head]=menu.measuredRays();history[1][head]=menu.measuredHits();history[2][head]=menu.measuredCollected();
            head=(head+1)%60;samples=Math.min(60,samples+1);
        }
    }
    public VacuumScreen(VacuumMenu menu,Inventory inventory,Component title){super(menu,inventory,title);}
    private int px(float n){return Math.round(n*scale);}
    private Button action(int x,int y,int width,int height,Component text,int id){
        return control(px(x),px(y),px(width),px(height),text,id);
    }
    private void fill(GuiGraphics g,int x,int y,int width,int height,int color){
        rect(g,px(x),px(y),px(x+width)-px(x),px(y+height)-px(y),color);
    }
    private void tile(GuiGraphics g,int x,int y,int width,int height){
        fill(g,x,y,width,height,EDGE);fill(g,x+1,y+1,width-2,height-2,PANEL);
    }
    private void progress(GuiGraphics g,int x,int y,int width,int height,long n,long max,int color){
        fill(g,x,y,width,height,BODY);
        if(max>0&&n>0)fill(g,x,y,(int)Math.round(width*Math.min(1,n/(double)max)),height,color);
    }
    @Override protected void init(){
        super.init();
        // Scale the CONTENT, not just the frame. Retain the full viewport.
        scale=Math.min(1.0f,Math.min(imageWidth/416f,imageHeight/282f));
        w=(int)(imageWidth/scale);h=(int)(imageHeight/scale);
        footer=h-25;mainY=70;
        charts=h>=345;
        mainH=charts?Math.min(190,Math.max(168,(footer-mainY)*52/100)):footer-mainY-6;
        chartY=mainY+mainH+6;chartH=footer-chartY-6;
        leftW=(w-28)/2;rightX=18+leftW;rightW=w-rightX-10;
        cell=Math.min(105,(leftW-16)/2);
        for(int i=0;i<6;i++){
            int x=17+(i%2)*cell,y=mainY+26+(i/2)*25;
            adjust[i*2]=action(x,y,16,15,Component.literal("-"),i*2);
            adjust[i*2+1]=action(x+cell-20,y,16,15,Component.literal("+"),i*2+1);
        }
        int third=(w-30)/3;
        toggle=action(10,footer,third,19,tr("turn_off_short"),VacuumMenu.TOGGLE);
        debug=action(15+third,footer,third,19,tr("rays_off"),VacuumMenu.DEBUG);
        area=action(20+2*third,footer,w-30-2*third,19,tr("area_off"),VacuumMenu.AREA);
        rays=addRenderableWidget(new PerformanceSlider(rightX+8,mainY+26,Math.min(320,rightW-16),0));
        speed=addRenderableWidget(new PerformanceSlider(rightX+8,mainY+61,Math.min(320,rightW-16),1));
        int pw=(Math.min(320,rightW-16)-3)/4;
        for(int i=0;i<4;i++)presets[i]=action(rightX+8+i*(pw+1),mainY+97,pw,17,Component.literal(""+(i+1)),15+i);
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
            String name=rightW>=200?t.name():new String[]{"B","A","E","U"}[i];
            presets[i].setMessage(Component.literal((selected?"*":"")+name));
            presets[i].setTooltip(Tooltip.create(Component.literal(t.name()+" / "+t.rays+" / "+String.format(Locale.ROOT,"%.2f",t.speed/100.0))));
        }
        toggle.setMessage(tr(menu.enabled()?"turn_off_short":"turn_on_short"));
        debug.setMessage(tr(menu.debug()?"rays_on":"rays_off"));debug.active=menu.canDebug();
        area.setMessage(tr(menu.areaVisible()?"area_on":"area_off"));
        rays.sync();speed.sync();
        super.render(g,mx,my,partial);
    }
    private int cardX(int i){return 10+i*((w-20)/4);}
    private int cardW(int i){return i==3?w-10-cardX(i):(w-20)/4-4;}
    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
        rect(g,0,0,imageWidth,imageHeight,FRAME);
        rect(g,2,2,imageWidth-4,imageHeight-4,BODY);
        fill(g,2,2,w-4,2,menu.tier().color);
        fill(g,10,26,w-20,1,EDGE);
        for(int i=0;i<4;i++)tile(g,cardX(i),32,cardW(i),32);
        progress(g,cardX(2)+6,59,cardW(2)-12,2,menu.energy(),menu.energyMax(),CYAN);
        tile(g,10,mainY,leftW,mainH);
        tile(g,rightX,mainY,rightW,mainH);
        for(int i=0;i<6;i++){
            int x=17+(i%2)*cell,y=mainY+26+(i/2)*25;
            fill(g,x+17,y,Math.max(1,cell-38),15,BODY);
        }
        int dx=leftW>=310?17+2*cell+5:17;
        int dy=leftW>=310?mainY+17:mainY+105;
        int dh=leftW>=310?mainH-24:mainH-110;
        int dw=10+leftW-dx-7;
        if(dh>=30&&dw>=60)diagram(g,dx,dy,dw,dh);
        if(mainH>=146){
            int y=mainY+122;
            fill(g,rightX+8,y,rightW-16,1,EDGE);
            progress(g,rightX+8,y+18,Math.min(320,rightW-16),5,menu.measuredRays(),menu.rayBudget()*20L,CYAN);
        }
        if(charts){for(int i=0;i<3;i++)chart(g,i);}
    }
    private int graphX(int i){return 10+i*((w-20)/3);}
    private int graphW(int i){return i==2?w-10-graphX(i):(w-20)/3-5;}
    private int graphColor(int i){return i==0?CYAN:i==1?0xff83aaff:0xff7dd7a0;}
    private int graphMax(int i){int max=i==0?menu.rayBudget()*20:1;for(int n:history[i])max=Math.max(max,n);return Math.max(1,max);}
    private void chart(GuiGraphics g,int i){
        int x=graphX(i),width=graphW(i),y=chartY,height=chartH;
        tile(g,x,y,width,height);
        int gx=x+8,gy=y+33,gw=width-16,gh=height-51;
        if(gh<8)return;
        fill(g,gx,gy,gw,gh,BODY);
        for(int k=0;k<=4;k++)fill(g,gx,gy+(gh-1)*k/4,gw,1,EDGE);
        int max=graphMax(i),color=graphColor(i);
        int prevX=0,prevY=0;
        for(int n=0;n<samples;n++){
            int idx=(head-samples+n+60)%60;
            int xx=gx+(gw-1)*(60-samples+n)/59;
            int yy=gy+gh-1-(int)Math.round((gh-1)*Math.min(1,history[i][idx]/(double)max));
            fill(g,xx,yy,1,Math.max(1,gy+gh-yy),0xff26434a);
            if(n>0){int steps=Math.max(1,Math.max(Math.abs(xx-prevX),Math.abs(yy-prevY)));for(int j=0;j<=steps;j++)fill(g,prevX+(xx-prevX)*j/steps,prevY+(yy-prevY)*j/steps,1,1,color);}
            prevX=xx;prevY=yy;
        }
    }
    // Top view: position of the vacuum and the true asymmetric X/Z extents.
    private void diagram(GuiGraphics g,int x,int y,int width,int height){
        fill(g,x,y,width,height,BODY);
        int sideW=Math.max(20,width/4),bw=width-sideW-12;
        int rx=menu.extent(0)+menu.extent(1)+1,rz=menu.extent(4)+menu.extent(5)+1;
        float unit=Math.min((bw-6)/(float)rx,(height-6)/(float)rz);
        int rw=Math.max(1,Math.round(rx*unit)),rh=Math.max(1,Math.round(rz*unit));
        int ox=x+3+(bw-rw)/2,oy=y+(height-rh)/2;
        fill(g,ox,oy,rw,rh,0xff203b42);
        fill(g,ox,oy,rw,1,CYAN);fill(g,ox,oy+rh-1,rw,1,CYAN);
        fill(g,ox,oy,1,rh,CYAN);fill(g,ox+rw-1,oy,1,rh,CYAN);
        int stride=Math.max(1,(int)Math.ceil(4/Math.max(.01,unit)));
        for(int i=stride;i<rx;i+=stride)fill(g,ox+Math.round(i*unit),oy,1,rh,0xff36545b);
        for(int i=stride;i<rz;i+=stride)fill(g,ox,oy+Math.round(i*unit),rw,1,0xff36545b);
        int cx=ox+Math.round((menu.extent(0)+.5f)*unit),cz=oy+Math.round((menu.extent(4)+.5f)*unit);
        fill(g,cx-2,cz-2,5,5,TEXT);
        int sx=x+width-sideW,down=menu.extent(2),up=menu.extent(3);
        float u=(height-6)/(float)Math.max(1,down+up+1);
        int middle=y+3+Math.round(up*u);
        int bot=y+height-3;
        fill(g,sx+3,y+3,sideW-7,bot-y-3,0xff203b42);
        fill(g,sx+3,y+3,1,bot-y-3,CYAN);fill(g,sx+sideW-5,y+3,1,bot-y-3,CYAN);
        fill(g,sx+3,middle,sideW-7,Math.max(2,Math.round(u)),TEXT);
    }
    private void fit(GuiGraphics g,String value,int x,int y,int width,int color,float size){
        large(g,value,x,y,Math.max(1,width),color,size);
    }
    private void metric(GuiGraphics g,int i,String key,String value,int color){
        int x=cardX(i)+6,width=cardW(i)-12;
        fit(g,tr(key).getString(),x,37,width,MUTED,1);
        fit(g,value,x,48,width,color,1.35f);
    }
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){
        g.pose().pushPose();g.pose().scale(scale,scale,1);
        fit(g,title.getString(),12,10,w-105,TEXT,1.25f);
        String tier=menu.tier().name();
        g.drawString(font,tier,w-12-font.width(tier),11,menu.tier().color,false);
        metric(g,0,"actual_ray_rate",fmt(menu.measuredRays()),CYAN);
        metric(g,1,"actual_hit_rate",fmt(menu.measuredHits()),TEXT);
        metric(g,2,"energy",fmt(menu.energy())+" / "+fmt(menu.energyMax()),TEXT);
        metric(g,3,"machine_status",tr("state_"+Math.max(0,Math.min(5,menu.status()))).getString(),menu.status()==0||menu.status()==5?CYAN:WARN);
        fit(g,tr("working_area").getString(),17,mainY+6,leftW-14,MUTED,1);
        int x=menu.extent(0)+menu.extent(1)+1,z=menu.extent(4)+menu.extent(5)+1;
        int y=menu.extent(2)+(menu.extent(3)==0?0:menu.extent(3)+1);
        String dims=x+" x "+y+" x "+z;
        if(leftW>=165)g.drawString(font,dims,10+leftW-7-font.width(dims),mainY+6,CYAN,false);
        for(int i=0;i<6;i++){
            int xx=17+(i%2)*cell,yy=mainY+26+(i/2)*25;
            fit(g,tr("dir_"+DIRECTIONS[i]).getString(),xx,yy-9,cell-3,MUTED,1);
            g.drawCenteredString(font,Integer.toString(menu.extent(i)),xx+(cell-4)/2,yy+4,TEXT);
        }
        fit(g,tr("performance").getString(),rightX+8,mainY+6,rightW-16,MUTED,1);
        fit(g,tr("ray_setting").getString(),rightX+8,mainY+16,rightW-16,TEXT,1);
        fit(g,tr("speed_setting").getString(),rightX+8,mainY+51,rightW-16,TEXT,1);
        fit(g,tr("profiles").getString(),rightX+8,mainY+87,rightW-16,MUTED,1);
        if(mainH>=146){
            int yy=mainY+122;
            fit(g,tr("ray_rate",fmt(menu.rayBudget()*20L)).getString(),rightX+8,yy+6,rightW-16,CYAN,1);
            if(mainH>=173){
                fit(g,tr("target_limit",menu.targets(),menu.targetLimit()).getString(),rightX+8,yy+28,rightW-16,MUTED,1);
                fit(g,menu.consumption()+" / "+menu.energyCost()+" FE/t",rightX+8,yy+39,rightW-16,TEXT,1);
            }
        }
        if(charts){
            String[] keys={"actual_ray_rate","actual_hit_rate","collection_rate"};
            int[] rates={menu.measuredRays(),menu.measuredHits(),menu.measuredCollected()};
            String[] totals={fmt(menu.rays()),fmt(menu.hits()),fmt(menu.collected())};
            for(int i=0;i<3;i++){
                int xx=graphX(i)+8,ww=graphW(i)-16;
                fit(g,tr(keys[i]).getString(),xx,chartY+6,ww,MUTED,1);
                fit(g,fmt(rates[i]),xx,chartY+17,ww,graphColor(i),1.25f);
                fit(g,tr("total_stat",totals[i]).getString(),xx,chartY+chartH-12,Math.max(1,ww-42),MUTED,1);
                fit(g,"60s",xx+ww-26,chartY+chartH-12,26,MUTED,1);
            }
            if(chartH>=90&&rightW>=180){
                double hit=menu.measuredRays()==0?0:100.0*menu.measuredHits()/menu.measuredRays();
                String note=tr("hit_efficiency",String.format(Locale.ROOT,"%.2f",hit)).getString();
                if(mainH>=180)fit(g,note,rightX+8,mainY+169,rightW-16,MUTED,1);
            }
        }
        g.pose().popPose();
    }

    private final class PerformanceSlider extends AbstractSliderButton {
        final int field;
        private int last=-1,hold;
        PerformanceSlider(int x,int y,int width,int field){
            super(leftPos+px(x),topPos+px(y),px(width),px(20),Component.empty(),0);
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
        @Override public void renderWidget(GuiGraphics g,int mx,int my,float partial){
            int x=getX(),y=getY(),w=getWidth(),h=getHeight();
            int p=px(5),track=y+h-px(6),knob=x+p+(int)Math.round((w-2*p)*value);
            g.fill(x,y,x+w,y+h,BODY);
            g.fill(x+p,track,x+w-p,track+px(3),EDGE);
            g.fill(x+p,track,Math.max(x+p+1,knob),track+px(3),CYAN);
            g.fill(knob-px(2),track-px(2),knob+px(2),track+px(5),isHoveredOrFocused()?TEXT:CYAN);
            g.pose().pushPose();g.pose().translate(x+w/2.0,y+px(2),0);g.pose().scale(scale,scale,1);
            g.drawCenteredString(font,getMessage(),0,0,TEXT);g.pose().popPose();
        }
    }
}
