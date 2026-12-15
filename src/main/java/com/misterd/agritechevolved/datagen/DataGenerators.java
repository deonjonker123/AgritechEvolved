package com.misterd.agritechevolved.datagen;

import com.misterd.agritechevolved.AgritechEvolved;
import com.misterd.agritechevolved.datagen.custom.*;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;

@EventBusSubscriber(modid = AgritechEvolved.MODID)
public class DataGenerators {

    @SubscribeEvent
    public static void gatherRegistryEntries(GatherDataRegistryEntriesEvent event) {
        event.lootTable(new LootTableProvider.SubProviderEntry(ATELootTableProvider::new, LootContextParamSets.BLOCK)).recipe(ATERecipeProvider::new);
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event) {
        event.addProvider(ATEBlockTagProvider::new);
        event.addProvider(ATEModelProvider::new);
        event.addProvider(ATEItemTagProvider::new);
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Server event) {
        event.addProvider(ATEBlockTagProvider::new);
        event.addProvider(ATEModelProvider::new);
        event.addProvider(ATEItemTagProvider::new);
    }
}
