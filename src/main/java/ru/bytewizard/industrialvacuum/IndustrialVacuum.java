package ru.bytewizard.industrialvacuum;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.*;

@Mod(IndustrialVacuum.MODID)
public final class IndustrialVacuum {
    public static final String MODID = "industrialvacuum";
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F).noOcclusion();
    }
    public static final DeferredBlock<MachineBlock> VACUUM = BLOCKS.register("vacuum", () -> new MachineBlock(metal(), true));
    public static final DeferredBlock<MachineBlock> BARN = BLOCKS.register("barn", () -> new MachineBlock(metal(), false));
    public static final DeferredBlock<MachineBlock> VACUUM_ADVANCED=BLOCKS.register("vacuum_advanced",()->new MachineBlock(metal(),true,MachineTier.ADVANCED));
    public static final DeferredItem<BlockItem> VACUUM_ADVANCED_ITEM=ITEMS.registerSimpleBlockItem("vacuum_advanced",VACUUM_ADVANCED);
    public static final DeferredBlock<MachineBlock> BARN_ADVANCED=BLOCKS.register("barn_advanced",()->new MachineBlock(metal(),false,MachineTier.ADVANCED));
    public static final DeferredItem<BlockItem> BARN_ADVANCED_ITEM=ITEMS.registerSimpleBlockItem("barn_advanced",BARN_ADVANCED);
    public static final DeferredBlock<MachineBlock> VACUUM_ELITE=BLOCKS.register("vacuum_elite",()->new MachineBlock(metal(),true,MachineTier.ELITE));
    public static final DeferredItem<BlockItem> VACUUM_ELITE_ITEM=ITEMS.registerSimpleBlockItem("vacuum_elite",VACUUM_ELITE);
    public static final DeferredBlock<MachineBlock> BARN_ELITE=BLOCKS.register("barn_elite",()->new MachineBlock(metal(),false,MachineTier.ELITE));
    public static final DeferredItem<BlockItem> BARN_ELITE_ITEM=ITEMS.registerSimpleBlockItem("barn_elite",BARN_ELITE);
    public static final DeferredBlock<MachineBlock> VACUUM_ULTIMATE=BLOCKS.register("vacuum_ultimate",()->new MachineBlock(metal(),true,MachineTier.ULTIMATE));
    public static final DeferredItem<BlockItem> VACUUM_ULTIMATE_ITEM=ITEMS.registerSimpleBlockItem("vacuum_ultimate",VACUUM_ULTIMATE);
    public static final DeferredBlock<MachineBlock> BARN_ULTIMATE=BLOCKS.register("barn_ultimate",()->new MachineBlock(metal(),false,MachineTier.ULTIMATE));
    public static final DeferredItem<BlockItem> BARN_ULTIMATE_ITEM=ITEMS.registerSimpleBlockItem("barn_ultimate",BARN_ULTIMATE);
    public static final DeferredBlock<DuctBlock> DUCT = BLOCKS.register("duct", () -> new DuctBlock(metal()));
    public static final DeferredItem<BlockItem> VACUUM_ITEM = ITEMS.registerSimpleBlockItem("vacuum", VACUUM);
    public static final DeferredItem<BlockItem> BARN_ITEM = ITEMS.registerSimpleBlockItem("barn", BARN);
    public static final DeferredItem<BlockItem> DUCT_ITEM = ITEMS.registerSimpleBlockItem("duct", DUCT);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VacuumEntity>> VACUUM_BE = ENTITIES.register("vacuum", () -> BlockEntityType.Builder.of(VacuumEntity::new, VACUUM.get(), VACUUM_ADVANCED.get(), VACUUM_ELITE.get(), VACUUM_ULTIMATE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BarnEntity>> BARN_BE = ENTITIES.register("barn", () -> BlockEntityType.Builder.of(BarnEntity::new, BARN.get(), BARN_ADVANCED.get(), BARN_ELITE.get(), BARN_ULTIMATE.get()).build(null));
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.industrialvacuum"))
        .icon(() -> VACUUM_ITEM.get().getDefaultInstance())
        .displayItems((p, o) -> { o.accept(VACUUM_ITEM.get()); o.accept(DUCT_ITEM.get()); o.accept(BARN_ITEM.get()); o.accept(VACUUM_ADVANCED_ITEM.get()); o.accept(BARN_ADVANCED_ITEM.get()); o.accept(VACUUM_ELITE_ITEM.get()); o.accept(BARN_ELITE_ITEM.get()); o.accept(VACUUM_ULTIMATE_ITEM.get()); o.accept(BARN_ULTIMATE_ITEM.get()); }).build());

    public IndustrialVacuum(IEventBus bus, ModContainer container) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        TABS.register(bus);
        ModMenus.TYPES.register(bus);
        bus.addListener(BarnSnapshot::register);
        bus.addListener(AreaSnapshot::register);
        bus.addListener(VisualFrame::register);
        bus.addListener(PerformanceUpdate::register);
        bus.addListener(this::capabilities);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(VacuumDebug::register);
        container.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
    }

    private void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, VACUUM_BE.get(),
            (be, side) -> side == net.minecraft.core.Direction.DOWN ? null : be.energy());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BARN_BE.get(),
            (be, side) -> side == net.minecraft.core.Direction.UP ? null : be.output());
    }
}
