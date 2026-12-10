package ru.bytewizard.industrialvacuum;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid=IndustrialVacuum.MODID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class ModScreens {
    @SubscribeEvent public static void register(RegisterMenuScreensEvent event){
        event.register(ModMenus.VACUUM.get(),VacuumScreen::new);
        event.register(ModMenus.BARN.get(),BarnScreen::new);
    }
    private ModScreens(){}
}
