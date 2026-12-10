package ru.bytewizard.industrialvacuum;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> TYPES=DeferredRegister.create(Registries.MENU,IndustrialVacuum.MODID);
    public static final DeferredHolder<MenuType<?>,MenuType<VacuumMenu>> VACUUM=TYPES.register("vacuum",()->new MenuType<>(VacuumMenu::new,FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>,MenuType<BarnMenu>> BARN=TYPES.register("barn",()->new MenuType<>(BarnMenu::new,FeatureFlags.DEFAULT_FLAGS));
    private ModMenus(){}
}
