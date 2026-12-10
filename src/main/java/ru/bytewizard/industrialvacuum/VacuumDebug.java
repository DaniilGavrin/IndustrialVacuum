package ru.bytewizard.industrialvacuum;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.joml.Vector3f;
import java.util.Map;
import java.util.WeakHashMap;

/** Optional player-local visualization of real scanner results.
 * Disabled by default; no debug packet traffic when nobody subscribes.
 * Normal suction particles are independent of this diagnostic overlay.
 */
final class VacuumDebug {
    enum Kind { EMPTY, BLOCK, ITEM }
    private static final DustParticleOptions EMPTY = new DustParticleOptions(new Vector3f(0.20f,0.65f,1.0f),1.35f);
    private static final DustParticleOptions BLOCK = new DustParticleOptions(new Vector3f(1.0f,0.18f,0.12f),1.35f);
    private static final DustParticleOptions ITEM = new DustParticleOptions(new Vector3f(0.25f,1.0f,0.25f),1.50f);
    private static final double RANGE_SQR=64.0*64.0;
    private static final int PACKETS_PER_TICK=192;

    // All operations occur on the server thread. Keys are not persisted across reconnects.
    private static final Map<ServerPlayer,Subscription> viewers=new WeakHashMap<>();
    private static final class Subscription {
        long tick=Long.MIN_VALUE;
        int remaining;
        int reserve(long now,int requested){
            if(tick!=now){tick=now;remaining=PACKETS_PER_TICK;}
            int n=Math.min(remaining,requested);
            remaining-=n;
            return n;
        }
    }

    static void register(RegisterCommandsEvent event){
        event.getDispatcher().register(Commands.literal("industrialvacuum")
            .requires(source->source.hasPermission(2))
            .then(Commands.literal("debug")
                .then(Commands.literal("rays")
                    .then(Commands.literal("on").executes(c->set(c.getSource(),true)))
                    .then(Commands.literal("off").executes(c->set(c.getSource(),false)))
                    .then(Commands.literal("status").executes(c->status(c.getSource()))))
                .then(AreaDebug.command())));
    }
    static boolean enabledFor(ServerPlayer player){return viewers.containsKey(player);}
    static void toggleFor(ServerPlayer player){
        if(!player.hasPermissions(2))return;
        if(viewers.containsKey(player))viewers.remove(player);
        else viewers.put(player,new Subscription());
    }
    private static int set(CommandSourceStack source,boolean enable) throws CommandSyntaxException {
        ServerPlayer player=source.getPlayerOrException();
        if(enable) viewers.computeIfAbsent(player,k->new Subscription());
        else viewers.remove(player);
        source.sendSuccess(()->Component.translatable(enable?
            "message.industrialvacuum.debug.on":"message.industrialvacuum.debug.off"),false);
        return 1;
    }
    private static int status(CommandSourceStack source) throws CommandSyntaxException {
        boolean enabled=viewers.containsKey(source.getPlayerOrException());
        source.sendSuccess(()->Component.translatable(enabled?
            "message.industrialvacuum.debug.on":"message.industrialvacuum.debug.off"),false);
        return 1;
    }
    static void trace(ServerLevel level,Vec3 origin,Vec3 end,Kind kind){
        if(viewers.isEmpty())return;
        DustParticleOptions color=switch(kind){case EMPTY->EMPTY;case BLOCK->BLOCK;case ITEM->ITEM;};
        int requested=Math.max(2,Math.min(48,(int)Math.ceil(origin.distanceTo(end)/0.35)+1));
        for(var entry:viewers.entrySet()){
            ServerPlayer player=entry.getKey();
            if(player==null||player.isRemoved()||player.serverLevel()!=level||
                player.position().distanceToSqr(origin)>RANGE_SQR)continue;
            int n=entry.getValue().reserve(level.getGameTime(),requested);
            if(n==0)continue;
            for(int j=0;j<n;j++){
                // Preserve the actual endpoint even if the remaining packet budget is small.
                double t=n==1?1.0:j/(double)(n-1);
                Vec3 p=origin.lerp(end,t);
                level.sendParticles(player,color,true,p.x,p.y,p.z,1,0,0,0,0);
            }
        }
    }
    private VacuumDebug(){}
}
