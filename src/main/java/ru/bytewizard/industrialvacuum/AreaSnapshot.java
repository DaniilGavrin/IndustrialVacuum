package ru.bytewizard.industrialvacuum;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import java.util.Map;
import java.util.WeakHashMap;

/** Six integer bounds, sent only to the player who requested the overlay. */
public record AreaSnapshot(boolean visible,BlockPos min,BlockPos max) implements CustomPacketPayload {
    public static final Type<AreaSnapshot> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(IndustrialVacuum.MODID,"area_snapshot"));
    public static final StreamCodec<RegistryFriendlyByteBuf,AreaSnapshot> CODEC=new StreamCodec<>(){
        public AreaSnapshot decode(RegistryFriendlyByteBuf b){return new AreaSnapshot(b.readBoolean(),b.readBlockPos(),b.readBlockPos());}
        public void encode(RegistryFriendlyByteBuf b,AreaSnapshot p){b.writeBoolean(p.visible);b.writeBlockPos(p.min);b.writeBlockPos(p.max);}
    };
    public static AreaSnapshot hidden(){return new AreaSnapshot(false,BlockPos.ZERO,BlockPos.ZERO);}
    public static AreaSnapshot from(AABB box){
        return new AreaSnapshot(true,new BlockPos((int)box.minX,(int)box.minY,(int)box.minZ),
            new BlockPos((int)box.maxX,(int)box.maxY,(int)box.maxZ));
    }
    @Override public Type<AreaSnapshot> type(){return TYPE;}
    // Client-only data, but no client classes are referenced by the packet handler.
    private record View(Level level,AreaSnapshot snapshot,int expires){}
    private static final Map<Player,View> VIEWS=new WeakHashMap<>();
    static void register(RegisterPayloadHandlersEvent event){
        event.registrar("1").playToClient(TYPE,CODEC,(payload,context)->context.enqueueWork(()->{
            Player p=context.player();
            if(payload.visible)VIEWS.put(p,new View(p.level(),payload,p.tickCount+40));
            else VIEWS.remove(p);
        }));
    }
    static AreaSnapshot current(Player player){
        View view=VIEWS.get(player);
        if(view==null)return null;
        if(view.level!=player.level()||player.tickCount>view.expires){VIEWS.remove(player);return null;}
        return view.snapshot;
    }
}
