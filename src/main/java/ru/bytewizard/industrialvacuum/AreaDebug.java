package ru.bytewizard.industrialvacuum;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.Map;
import java.util.WeakHashMap;

final class AreaDebug {
    private static final double MAX_DISTANCE_SQR=96.0*96.0;
    private record Selection(ResourceKey<Level> dimension,BlockPos pos){}
    private static final Map<ServerPlayer,Selection> SELECTED=new WeakHashMap<>();
    private AreaDebug(){}
    static boolean selected(ServerPlayer p,VacuumEntity v){
        Selection s=SELECTED.get(p);
        return s!=null&&v.getLevel()!=null&&p.level()==v.getLevel()&&s.dimension.equals(p.level().dimension())&&s.pos.equals(v.getBlockPos());
    }
    static void toggle(ServerPlayer p,VacuumEntity v){
        if(selected(p,v))hide(p);else show(p,v);
    }
    private static void show(ServerPlayer p,VacuumEntity v){
        SELECTED.put(p,new Selection(p.level().dimension(),v.getBlockPos().immutable()));
        send(p,v);
    }
    private static void hide(ServerPlayer p){
        SELECTED.remove(p);PacketDistributor.sendToPlayer(p,AreaSnapshot.hidden());
    }
    private static void send(ServerPlayer p,VacuumEntity v){
        PacketDistributor.sendToPlayer(p,AreaSnapshot.from(v.workingArea()));
    }
    static void changed(VacuumEntity v){
        if(v.getLevel() instanceof ServerLevel level)publish(level,v);
    }
    static void refresh(ServerLevel level,VacuumEntity v,long now){
        if(now%10==0)publish(level,v);
    }
    private static void publish(ServerLevel level,VacuumEntity v){
        if(SELECTED.isEmpty())return;
        for(var it=SELECTED.entrySet().iterator();it.hasNext();){
            var entry=it.next();ServerPlayer p=entry.getKey();
            if(p==null||p.isRemoved()){it.remove();continue;}
            if(!selected(p,v))continue;
            BlockPos pos=v.getBlockPos();
            if(p.distanceToSqr(pos.getX()+0.5,pos.getY()+0.5,pos.getZ()+0.5)>MAX_DISTANCE_SQR){
                it.remove();PacketDistributor.sendToPlayer(p,AreaSnapshot.hidden());continue;
            }
            send(p,v);
        }
    }
    static LiteralArgumentBuilder<CommandSourceStack> command(){
        return Commands.literal("area")
            .then(Commands.literal("on")
                .executes(c->look(c.getSource()))
                .then(Commands.argument("pos",BlockPosArgument.blockPos())
                    .executes(c->at(c.getSource(),BlockPosArgument.getLoadedBlockPos(c,"pos")))))
            .then(Commands.literal("off").executes(c->{
                ServerPlayer p=c.getSource().getPlayerOrException();hide(p);
                c.getSource().sendSuccess(()->Component.translatable("message.industrialvacuum.area.off"),false);return 1;
            }))
            .then(Commands.literal("status").executes(c->{
                ServerPlayer p=c.getSource().getPlayerOrException();
                Selection s=SELECTED.get(p);
                boolean on=s!=null&&s.dimension.equals(p.level().dimension())&&p.serverLevel().hasChunkAt(s.pos)
                    &&p.serverLevel().getBlockEntity(s.pos) instanceof VacuumEntity;
                c.getSource().sendSuccess(()->Component.translatable(on?"message.industrialvacuum.area.on":"message.industrialvacuum.area.off"),false);return 1;
            }));
    }
    private static int look(CommandSourceStack source)throws CommandSyntaxException{
        ServerPlayer p=source.getPlayerOrException();
        if(p.pick(8,1,false) instanceof BlockHitResult hit&&hit.getType()==HitResult.Type.BLOCK)return at(source,hit.getBlockPos());
        source.sendFailure(Component.translatable("message.industrialvacuum.area.look"));return 0;
    }
    private static int at(CommandSourceStack source,BlockPos pos)throws CommandSyntaxException{
        ServerPlayer p=source.getPlayerOrException();
        ServerLevel level=p.serverLevel();
        if(p.distanceToSqr(pos.getX()+0.5,pos.getY()+0.5,pos.getZ()+0.5)>MAX_DISTANCE_SQR||
            !level.hasChunkAt(pos)||!(level.getBlockEntity(pos) instanceof VacuumEntity v)){
            source.sendFailure(Component.translatable("message.industrialvacuum.area.look"));return 0;
        }
        show(p,v);source.sendSuccess(()->Component.translatable("message.industrialvacuum.area.on"),false);return 1;
    }
}
