package ru.bytewizard.industrialvacuum;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** A client-only wireframe. No blocks, entities, particles or collision boxes are created. */
@EventBusSubscriber(modid=IndustrialVacuum.MODID,value=Dist.CLIENT)
public final class AreaRenderer {
    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;
        Minecraft mc=Minecraft.getInstance();
        // World overlays are unnecessary behind our opaque machine terminal.
        // This only skips drawing; scan physics, packets and debug settings continue.
        if(mc.screen instanceof IndustrialScreen<?>)return;
        if(mc.player==null||mc.level==null)return;
        AreaSnapshot data=AreaSnapshot.current(mc.player);
        if(data==null||!data.visible())return;
        PoseStack pose=event.getPoseStack();
        if(pose==null)return;
        var camera=event.getCamera().getPosition();
        // Keep all vertex coordinates camera-relative before float conversion.
        double x0=data.min().getX()-camera.x,y0=data.min().getY()-camera.y,z0=data.min().getZ()-camera.z;
        int w=data.max().getX()-data.min().getX(),h=data.max().getY()-data.min().getY(),d=data.max().getZ()-data.min().getZ();
        if(w<1||w>65||h<1||h>65||d<1||d>65)return;
        double x1=x0+w,y1=y0+h,z1=z0+d;
        var buffers=mc.renderBuffers().bufferSource();
        var type=RenderType.lines();
        VertexConsumer out=buffers.getBuffer(type);
        PoseStack.Pose matrix=pose.last();
        // Block-spaced grid, only on the six outer faces; O(w+h+d), not O(w*h*d).
        for(int i=1;i<w;i++){
            double x=x0+i;
            line(out,matrix,x,y0,z0,x,y0,z1);line(out,matrix,x,y1,z0,x,y1,z1);
            line(out,matrix,x,y0,z0,x,y1,z0);line(out,matrix,x,y0,z1,x,y1,z1);
        }
        for(int i=1;i<h;i++){
            double y=y0+i;
            line(out,matrix,x0,y,z0,x1,y,z0);line(out,matrix,x0,y,z1,x1,y,z1);
            line(out,matrix,x0,y,z0,x0,y,z1);line(out,matrix,x1,y,z0,x1,y,z1);
        }
        for(int i=1;i<d;i++){
            double z=z0+i;
            line(out,matrix,x0,y0,z,x1,y0,z);line(out,matrix,x0,y1,z,x1,y1,z);
            line(out,matrix,x0,y0,z,x0,y1,z);line(out,matrix,x1,y0,z,x1,y1,z);
        }
        LevelRenderer.renderLineBox(pose,out,new AABB(x0,y0,z0,x1,y1,z1),0.25f,0.95f,0.90f,1.0f);
        buffers.endBatch(type);
    }
    private static void line(VertexConsumer out,PoseStack.Pose pose,double ax,double ay,double az,double bx,double by,double bz){
        double dx=bx-ax,dy=by-ay,dz=bz-az,len=Math.sqrt(dx*dx+dy*dy+dz*dz);
        if(len==0)return;
        float nx=(float)(dx/len),ny=(float)(dy/len),nz=(float)(dz/len);
        out.addVertex(pose,(float)ax,(float)ay,(float)az).setColor(40,190,185,90).setNormal(pose,nx,ny,nz);
        out.addVertex(pose,(float)bx,(float)by,(float)bz).setColor(40,190,185,90).setNormal(pose,nx,ny,nz);
    }
    private AreaRenderer(){}
}
