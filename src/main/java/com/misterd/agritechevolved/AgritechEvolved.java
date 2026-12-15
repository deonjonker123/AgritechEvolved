package com.misterd.agritechevolved;

import com.misterd.agritechevolved.block.ATEBlocks;
import com.misterd.agritechevolved.blockentity.ATEBlockEntities;
import com.misterd.agritechevolved.blockentity.custom.*;
import com.misterd.agritechevolved.client.ber.AdvancedPlanterBlockEntityRenderer;
import com.misterd.agritechevolved.client.ber.PlanterBlockEntityRenderer;
import com.misterd.agritechevolved.component.ATEDataComponents;
import com.misterd.agritechevolved.datamap.ATEDataMaps;
import com.misterd.agritechevolved.gui.ATEMenuTypes;
import com.misterd.agritechevolved.gui.custom.*;
import com.misterd.agritechevolved.item.ATECreativeTab;
import com.misterd.agritechevolved.item.ATEItems;
import com.misterd.agritechevolved.recipe.ATERecipe;
import com.mojang.logging.LogUtils;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.slf4j.Logger;

@Mod(AgritechEvolved.MODID)
public class AgritechEvolved {
    public static final String MODID = "agritechevolved";
    public static int RECIPE_REVISION = 0;
    public static final Logger LOGGER = LogUtils.getLogger();

    public AgritechEvolved(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        NeoForge.EVENT_BUS.register(this);

        ATEBlocks.register(modEventBus);
        ATEBlockEntities.register(modEventBus);
        ATEItems.register(modEventBus);
        ATECreativeTab.register(modEventBus);
        ATEMenuTypes.register(modEventBus);
        ATEDataComponents.register(modEventBus);
        ATERecipe.register(modEventBus);
        ATEDataMaps.register(modEventBus);

        modEventBus.addListener(AdvancedPlanterBlockEntity::registerCapabilities);
        modEventBus.addListener(ComposterBlockEntity::registerCapabilities);
        modEventBus.addListener(BiomassBurnerBlockEntity::registerCapabilities);
        modEventBus.addListener(CapacitorBlockEntity::registerCapabilities);
        modEventBus.addListener(SiloBlockEntity::registerCapabilities);
        modEventBus.addListener(FertilizerSpreaderBlockEntity::registerCapabilities);

        Config.register(modContainer);
        modEventBus.register(Config.class);
    }

    private void commonSetup(FMLCommonSetupEvent event) {

    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {

    }

    @SubscribeEvent
    public void onServerReload(AddServerReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath(MODID, "recipe_revision_tracker"),
                new SimplePreparableReloadListener<Void>() {
                    @Override
                    protected Void prepare(ResourceManager manager, ProfilerFiller profiler) {
                        return null;
                    }
                    @Override
                    protected void apply(Void object, ResourceManager manager, ProfilerFiller profiler) {
                        RECIPE_REVISION++;
                    }
                });
    }

    @EventBusSubscriber(modid = MODID, value = Dist.CLIENT)
    public static class ClientModEvents {

        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {

        }

        @SubscribeEvent
        public static void registerClientObjects(RegisterEvent event) {
            event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, helper -> {
                ber(helper, "planter_block_be", PlanterBlockEntityRenderer::new);
                ber(helper, "advanced_planter_block_be", AdvancedPlanterBlockEntityRenderer::new);
            });
            event.register(ClientRegistries.MENU_SCREEN, helper -> {
                screen(helper, ATEMenuTypes.PLANTER_BLOCK_MENU, BasicPlanterScreen::new);
                screen(helper, ATEMenuTypes.ADVANCED_PLANTER_BLOCK_MENU, AdvancedPlanterScreen::new);
                screen(helper, ATEMenuTypes.COMPOSTER_MENU, ComposterScreen::new);
                screen(helper, ATEMenuTypes.BURNER_MENU, BiomassBurnerScreen::new);
                screen(helper, ATEMenuTypes.CAPACITOR_MENU, CapacitorScreen::new);
                screen(helper, ATEMenuTypes.FERTILIZER_SPREADER_MENU, FertilizerSpreaderScreen::new);
                screen(helper, ATEMenuTypes.SILO_MENU, SiloScreen::new);
            });
        }

        private static <B extends BlockEntity, S extends BlockEntityRenderState> void ber(RegisterEvent.RegisterHelper<BlockEntityRendererProvider<?, ?>> helper, String name, BlockEntityRendererProvider<B, S> provider) {
            helper.register(Identifier.fromNamespaceAndPath(MODID, name), provider);
        }

        private static <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void screen(RegisterEvent.RegisterHelper<MenuScreens.ScreenConstructor<?, ?>> helper, DeferredHolder<MenuType<?>, MenuType<M>> menu, MenuScreens.ScreenConstructor<M, U> constructor) {
            helper.register(menu.getId(), constructor);
        }

        @SubscribeEvent
        public static void onRegisterStandaloneModels(ModelEvent.RegisterStandalone event) {
            PlanterBlockEntityRenderer.onRegisterStandaloneModels(event);
        }
    }
}