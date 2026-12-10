package ru.bytewizard.industrialvacuum;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import java.io.IOException;

@EventBusSubscriber(modid=IndustrialVacuum.MODID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class VacuumShaders extends RenderStateShard {
    private static ShaderInstance airflow;
    private VacuumShaders(){super("industrialvacuum_unused",()->{},()->{});}
    @SubscribeEvent public static void register(RegisterShadersEvent event)throws IOException{
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
            ResourceLocation.fromNamespaceAndPath(IndustrialVacuum.MODID,"airflow"),
            DefaultVertexFormat.POSITION_TEX_COLOR),shader->airflow=shader);
    }
    static boolean ready(){return airflow!=null;}
    static final RenderType AIRFLOW=RenderType.create("industrialvacuum_airflow",
        DefaultVertexFormat.POSITION_TEX_COLOR,VertexFormat.Mode.QUADS,16384,false,true,
        RenderType.CompositeState.builder()
            .setShaderState(new ShaderStateShard(()->airflow))
            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
            .setCullState(NO_CULL)
            .setDepthTestState(LEQUAL_DEPTH_TEST)
            .setWriteMaskState(COLOR_WRITE)
            .createCompositeState(false));
}
