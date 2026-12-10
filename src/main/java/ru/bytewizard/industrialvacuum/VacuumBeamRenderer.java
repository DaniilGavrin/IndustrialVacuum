package ru.bytewizard.industrialvacuum;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import java.util.*;

@EventBusSubscriber(modid=IndustrialVacuum.MODID,value=Dist.CLIENT)
public final class VacuumBeamRenderer {
    private static final int MAX_DRAW_FLOWS=256,MAX_DRAW_RAYS=16384;
    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;
        Minecraft mc=Minecraft.getInstance();
        // World overlays are unnecessary behind our opaque machine terminal.
        // This only skips drawing; scan physics, packets and debug settings continue.
        if(mc.screen instanceof IndustrialScreen<?>)return;
        if(mc.player==null||mc.level==null||event.getPoseStack()==null)return;
        var machines=VisualFrame.current(mc.player);if(machines.isEmpty())return;
        var camera=event.getCamera().getPosition();
        PoseStack.Pose pose=event.getPoseStack().last();
        var buffers=mc.renderBuffers().bufferSource();
        var sorted=new ArrayList<>(machines.entrySet());
        sorted.sort(Comparator.comparingDouble(e->VisualFrame.mouth(e.getKey()).distanceToSqr(camera)));
        float partial=event.getPartialTick().getGameTimeDeltaPartialTick(false);
        // Draw translucent airflow in a single render type/batch before diagnostic lines.
        if(VacuumShaders.ready()){
            VertexConsumer out=buffers.getBuffer(VacuumShaders.AIRFLOW);
            int count=0;
            outer:for(var entry:sorted){
                var pos=entry.getKey();
                if(!mc.level.hasChunkAt(pos)||!(mc.level.getBlockState(pos).getBlock() instanceof MachineBlock machine && machine.isVacuum()))continue;
                Vec3 mouth=VisualFrame.mouth(pos).subtract(camera);
                for(int id:entry.getValue().flows){
                    if(!(mc.level.getEntity(id) instanceof ItemEntity item)||!item.isAlive())continue;
                    Vec3 target=item.getPosition(partial).add(0,item.getBbHeight()*0.5,0).subtract(camera);
                    if(target.distanceToSqr(mouth)>12000)continue;
                    ribbon(out,pose,mouth,target);
                    if(++count>=MAX_DRAW_FLOWS)break outer;
                }
            }
            buffers.endBatch(VacuumShaders.AIRFLOW);
        }
        var type=RenderType.lines();
        VertexConsumer out=buffers.getBuffer(type);int count=0;
        outer:for(var entry:sorted){
            var pos=entry.getKey();
            if(!mc.level.hasChunkAt(pos)||!(mc.level.getBlockState(pos).getBlock() instanceof MachineBlock machine && machine.isVacuum()))continue;
            Vec3 mouth=VisualFrame.mouth(pos).subtract(camera);
            for(var ray:entry.getValue().rays){
                Vec3 end=mouth.add(ray.x(),ray.y(),ray.z());
                int color=switch(ray.kind()){case 1->0xc0ff5050;case 2->0xff65ff95;default->0x9055adff;};
                line(out,pose,mouth,end,color);
                // Only hits get endpoint markers; empty rays remain thin lines.
                if(ray.kind()!=0){
                double s=0.055;
                line(out,pose,end.add(-s,0,0),end.add(s,0,0),color);
                line(out,pose,end.add(0,-s,0),end.add(0,s,0),color);
                line(out,pose,end.add(0,0,-s),end.add(0,0,s),color);
                }
                if(++count>=MAX_DRAW_RAYS)break outer;
            }
        }
        buffers.endBatch(type);
    }
    private static void line(VertexConsumer out,PoseStack.Pose pose,Vec3 a,Vec3 b,int color){
        Vec3 dir=b.subtract(a);if(dir.lengthSqr()<1.0E-8)return;
        dir=dir.normalize();
        out.addVertex(pose,(float)a.x,(float)a.y,(float)a.z).setColor(color).setNormal(pose,(float)dir.x,(float)dir.y,(float)dir.z);
        out.addVertex(pose,(float)b.x,(float)b.y,(float)b.z).setColor(color).setNormal(pose,(float)dir.x,(float)dir.y,(float)dir.z);
    }
    private static void ribbon(VertexConsumer out,PoseStack.Pose pose,Vec3 mouth,Vec3 target){
        Vec3 delta=target.subtract(mouth);
        double length=delta.length();if(length<0.08)return;
        Vec3 axis=delta.scale(1.0/length);
        Vec3 side=axis.cross(mouth.lerp(target,0.5));
        if(side.lengthSqr()<1.0E-7)side=axis.cross(new Vec3(0,1,0));
        if(side.lengthSqr()<1.0E-7)side=axis.cross(new Vec3(1,0,0));
        side=side.normalize();
        // Camera-facing ribbon with tapered intake and soft vertex fades at both ends.
        // UV.x is physical distance (blocks); UV.y spans the ribbon's width.
        double[] t={0,Math.min(0.18,0.22/length),Math.max(0.82,1-0.22/length),1};
        for(int i=0;i<3;i++){
            double a=t[i],b=t[i+1];
            Vec3 p=mouth.lerp(target,a),q=mouth.lerp(target,b);
            Vec3 s=side.scale(width(a)),r=side.scale(width(b));
            int alphaA=i==0?35:210,alphaB=i==2?20:210;
            vertex(out,pose,p.subtract(s),(float)(a*length),0,alphaA);
            vertex(out,pose,p.add(s),(float)(a*length),1,alphaA);
            vertex(out,pose,q.add(r),(float)(b*length),1,alphaB);
            vertex(out,pose,q.subtract(r),(float)(b*length),0,alphaB);
        }
    }
    private static double width(double t){return 0.075+0.20*t+0.055*Math.sin(Math.PI*t);}
    private static void vertex(VertexConsumer out,PoseStack.Pose pose,Vec3 p,float u,float v,int alpha){
        out.addVertex(pose,(float)p.x,(float)p.y,(float)p.z).setUv(u,v).setColor(112,224,234,alpha);
    }
    private VacuumBeamRenderer(){}
}
