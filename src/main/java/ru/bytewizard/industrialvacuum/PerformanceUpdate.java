package ru.bytewizard.industrialvacuum;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public record PerformanceUpdate(int menuId,int field,int value) implements CustomPacketPayload {
    public static final Type<PerformanceUpdate> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(IndustrialVacuum.MODID,"performance_update"));
    public static final StreamCodec<RegistryFriendlyByteBuf,PerformanceUpdate> CODEC=new StreamCodec<>(){
        public PerformanceUpdate decode(RegistryFriendlyByteBuf b){return new PerformanceUpdate(b.readVarInt(),b.readVarInt(),b.readVarInt());}
        public void encode(RegistryFriendlyByteBuf b,PerformanceUpdate p){b.writeVarInt(p.menuId);b.writeVarInt(p.field);b.writeVarInt(p.value);}
    };
    public Type<PerformanceUpdate> type(){return TYPE;}
    static void register(RegisterPayloadHandlersEvent event){
        event.registrar("1").playToServer(TYPE,CODEC,(p,ctx)->ctx.enqueueWork(()->{
            if(ctx.player().containerMenu instanceof VacuumMenu menu&&menu.containerId==p.menuId)
                menu.performance(ctx.player(),p.field,p.value);
        }));
    }
}
