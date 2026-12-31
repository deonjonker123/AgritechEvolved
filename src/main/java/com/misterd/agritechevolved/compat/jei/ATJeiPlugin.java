package com.misterd.agritechevolved.compat.jei;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.misterd.agritechevolved.block.ATEBlocks;
import com.misterd.agritechevolved.gui.custom.AdvancedPlanterScreen;
import com.misterd.agritechevolved.gui.custom.BasicPlanterScreen;
import com.misterd.agritechevolved.gui.custom.ComposterScreen;
import com.misterd.agritechevolved.recipe.ATERecipeTypes;
import com.misterd.agritechevolved.recipe.CropRecipe;
import com.misterd.agritechevolved.recipe.TreeRecipe;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGuiClickableArea;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusFactory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.runtime.IRecipesGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Compostable;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.neoforged.fml.ModList;

import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

@JeiPlugin
public class ATJeiPlugin implements IModPlugin {

    private static final Identifier PLUGIN_ID =
            Identifier.fromNamespaceAndPath("agritechevolved", "jei_plugin");

    private static IJeiRuntime jeiRuntime;
    private static boolean recipesRegistered = false;

    @Override
    public Identifier getPluginUid() {
        return PLUGIN_ID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new PlanterRecipeCategory(guiHelper),
                new CompostRecipeCategory(guiHelper),
                new FarmlandRecipeCategory(guiHelper)
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<PlanterRecipe> planter = buildPlanterRecipes();
        recipesRegistered = !planter.isEmpty();
        if (recipesRegistered) {
            registration.addRecipes(PlanterRecipeCategory.PLANTER_RECIPE_TYPE, planter);
        }
        registration.addRecipes(CompostRecipeCategory.COMPOST_RECIPE_TYPE, generateCompostRecipes());
        registration.addRecipes(FarmlandRecipeCategory.FARMLAND_RECIPE_TYPE, generateFarmlandRecipes());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(PlanterRecipeCategory.PLANTER_RECIPE_TYPE, new ItemStack(ATEBlocks.OAK_PLANTER.get()));
        registration.addCraftingStation(CompostRecipeCategory.COMPOST_RECIPE_TYPE, new ItemStack(ATEBlocks.COMPOSTER.get()));
        registration.addCraftingStation(FarmlandRecipeCategory.FARMLAND_RECIPE_TYPE, new ItemStack(Items.DIAMOND_HOE));
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        jeiRuntime = runtime;
        if (!recipesRegistered && Minecraft.getInstance().getConnection() != null) {
            List<PlanterRecipe> recipes = buildPlanterRecipes();
            if (!recipes.isEmpty()) {
                runtime.getRecipeManager().addRecipes(PlanterRecipeCategory.PLANTER_RECIPE_TYPE, recipes);
                LogUtils.getLogger().info("[ATE JEI] Injected {} planter recipes from onRuntimeAvailable", recipes.size());
            }
        }
    }

    public static IJeiRuntime getJeiRuntime() {
        return jeiRuntime;
    }

    static List<PlanterRecipe> buildPlanterRecipes() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null) {
            LogUtils.getLogger().warn("[ATE JEI] No connection — deferred");
            return List.of();
        }
        List<PlanterRecipe> recipes = new ArrayList<>();
        DynamicOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, mc.getConnection().registryAccess());

        Path modFilePath = ModList.get().getModFileById("agritechevolved").getFile().getFilePath();
        try {
            if (Files.isDirectory(modFilePath)) {
                Path resourcesDir = modFilePath.getParent().getParent().getParent().resolve("resources").resolve("main");
                Path recipePath = resourcesDir.resolve("data").resolve("agritechevolved").resolve("recipe");
                if (!Files.exists(recipePath)) {
                    recipePath = modFilePath.resolve("data").resolve("agritechevolved").resolve("recipe");
                }
                if (Files.exists(recipePath)) {
                    walkRecipes(recipePath, ops, recipes);
                } else {
                    LogUtils.getLogger().error("[ATE JEI] Recipe path not found: {}", recipePath);
                }
            } else {
                try (FileSystem fs = FileSystems.newFileSystem(modFilePath, Map.of())) {
                    Path recipePath = fs.getPath("/data/agritechevolved/recipe");
                    if (Files.exists(recipePath)) {
                        walkRecipes(recipePath, ops, recipes);
                    }
                }
            }
        } catch (Exception e) {
            LogUtils.getLogger().error("[ATE JEI] Failed to walk mod recipes: {}", e.getMessage());
        }

        var server = mc.getSingleplayerServer();
        if (server != null) {
            try {
                Path datapackDir = server.getWorldPath(LevelResource.DATAPACK_DIR);
                if (Files.isDirectory(datapackDir)) {
                    try (var dpStream = Files.list(datapackDir)) {
                        dpStream.forEach(dp -> {
                            try {
                                if (Files.isDirectory(dp)) {
                                    Path recipePath = dp.resolve("data").resolve("agritechevolved").resolve("recipe");
                                    if (Files.exists(recipePath)) {
                                        walkRecipes(recipePath, ops, recipes);
                                    }
                                } else if (dp.toString().endsWith(".zip")) {
                                    try (FileSystem fs = FileSystems.newFileSystem(dp, Map.of())) {
                                        Path recipePath = fs.getPath("/data/agritechevolved/recipe");
                                        if (Files.exists(recipePath)) {
                                            walkRecipes(recipePath, ops, recipes);
                                        }
                                    }
                                }
                            } catch (Exception e) {
                                LogUtils.getLogger().error("[ATE JEI] Failed to walk datapack {}: {}", dp.getFileName(), e.getMessage());
                            }
                        });
                    }
                }
            } catch (Exception e) {
                LogUtils.getLogger().error("[ATE JEI] Failed to access datapack dir: {}", e.getMessage());
            }

            try {
                server.getRecipeManager().getRecipes().forEach(holder -> {
                    try {
                        if (holder.value().getType() == ATERecipeTypes.CROP_TYPE.get()) {
                            CropRecipe crop = (CropRecipe) holder.value();
                            if (crop.isDisabled()) return;
                            PlanterRecipe pr = PlanterRecipe.fromCrop(crop);
                            if (recipes.stream().noneMatch(r -> r.getPlant().equals(pr.getPlant()))) {
                                recipes.add(pr);
                            }
                        } else if (holder.value().getType() == ATERecipeTypes.TREE_TYPE.get()) {
                            TreeRecipe tree = (TreeRecipe) holder.value();
                            if (tree.isDisabled()) return;
                            PlanterRecipe pr = PlanterRecipe.fromTree(tree);
                            if (recipes.stream().noneMatch(r -> r.getPlant().equals(pr.getPlant()))) {
                                recipes.add(pr);
                            }
                        }
                    } catch (Exception e) {
                        LogUtils.getLogger().error("[ATE JEI] Failed to process server recipe: {}", e.getMessage());
                    }
                });
            } catch (Exception e) {
                LogUtils.getLogger().error("[ATE JEI] Failed to read server RecipeManager: {}", e.getMessage());
            }
        }

        LogUtils.getLogger().info("[ATE JEI] Built {} planter recipes", recipes.size());
        return recipes;
    }

    private static void walkRecipes(Path recipePath, DynamicOps<JsonElement> ops, List<PlanterRecipe> recipes) throws Exception {
        try (var stream = Files.walk(recipePath)) {
            stream.filter(p -> p.toString().endsWith(".json")).forEach(p -> {
                try (var reader = Files.newBufferedReader(p)) {
                    JsonElement json = JsonParser.parseReader(reader);
                    if (!json.isJsonObject()) return;
                    var obj = json.getAsJsonObject();
                    var typeEl = obj.get("type");
                    if (typeEl == null) return;
                    String type = typeEl.getAsString();
                    if ("agritechevolved:crop".equals(type)) {
                        CropRecipe.CODEC.codec().parse(ops, obj)
                                .result().ifPresent(crop -> recipes.add(PlanterRecipe.fromCrop(crop)));
                    } else if ("agritechevolved:tree".equals(type)) {
                        TreeRecipe.CODEC.codec().parse(ops, obj)
                                .result().ifPresent(tree -> recipes.add(PlanterRecipe.fromTree(tree)));
                    }
                } catch (Exception e) {
                    LogUtils.getLogger().error("[ATE JEI] Failed to parse {}: {}", p, e.getMessage());
                }
            });
        }
    }

    private float getCompostChance(ItemStack stack) {
        Compostable compostable = stack.get(DataComponents.COMPOSTABLE);
        if (compostable == null) {
            return 0.0f;
        }

        ResolvableInt layers = compostable.layers();

        if (layers instanceof ResolvableInt.Constant constant) {
            return constant.value() > 0 ? 1.0f : 0.0f;
        }

        var encoded = ResolvableInt.CODEC.encodeStart(JsonOps.INSTANCE, layers);

        if (encoded.result().isEmpty()) {
            return 0.0f;
        }

        JsonElement json = encoded.result().get();

        if (!json.isJsonPrimitive()) {
            return 0.0f;
        }

        if (!json.getAsJsonPrimitive().isString()) {
            return 0.0f;
        }

        return switch (json.getAsString()) {
            case "minecraft:compostable/low" -> 0.30f;
            case "minecraft:compostable/low_medium" -> 0.50f;
            case "minecraft:compostable/medium" -> 0.65f;
            case "minecraft:compostable/medium_high" -> 0.85f;
            case "minecraft:compostable/always_add_one" -> 1.00f;
            default -> 0.0f;
        };
    }

    private List<CompostRecipe> generateCompostRecipes() {
        List<CompostRecipe> recipes = new ArrayList<>();

        for (var item : BuiltInRegistries.ITEM) {
            ItemStack stack = new ItemStack(item);

            float chance = getCompostChance(stack);

            if (chance <= 0.0f) {
                continue;
            }

            String itemId = BuiltInRegistries.ITEM.getKey(item).toString();

            try {
                recipes.add(CompostRecipe.create(itemId, chance));
            } catch (Exception e) {
                LogUtils.getLogger().error(
                        "[ATE JEI] Failed compost recipe for {}",
                        itemId,
                        e
                );
            }
        }

        LogUtils.getLogger().info(
                "[ATE JEI] Generated {} compost recipes",
                recipes.size()
        );

        return recipes;
    }

    private List<FarmlandRecipe> generateFarmlandRecipes() {
        List<FarmlandRecipe> recipes = new ArrayList<>();
        try {
            Ingredient hoe = Ingredient.of(BuiltInRegistries.ITEM.getOrThrow(ItemTags.HOES));
            addTilling(recipes, hoe, Items.DIRT, Items.FARMLAND);
            addTilling(recipes, hoe, Items.ROOTED_DIRT, Items.FARMLAND);
            addTilling(recipes, hoe, Items.COARSE_DIRT, Items.FARMLAND);
            addTilling(recipes, hoe, Items.GRASS_BLOCK, Items.FARMLAND);
            addTilling(recipes, hoe, ATEBlocks.MULCH.get().asItem(), ATEBlocks.INFUSED_FARMLAND.get().asItem());
            addTillingModded(recipes, hoe, "farmersdelight:rich_soil", "farmersdelight:rich_soil_farmland");
        } catch (Exception e) {
            LogUtils.getLogger().error("[ATE JEI] Failed to generate farmland recipes: {}", e.getMessage());
        }
        LogUtils.getLogger().info("[ATE JEI] Generated {} farmland recipes", recipes.size());
        return recipes;
    }

    private void addTilling(List<FarmlandRecipe> recipes, Ingredient hoe, Item input, Item result) {
        recipes.add(new FarmlandRecipe(Ingredient.of(input), hoe, new ItemStack(result)));
    }

    private void addTillingModded(List<FarmlandRecipe> recipes, Ingredient hoe, String inputId, String resultId) {
        try {
            var inputOpt = BuiltInRegistries.ITEM.get(Identifier.parse(inputId));
            var resultOpt = BuiltInRegistries.ITEM.get(Identifier.parse(resultId));
            if (inputOpt.isEmpty() || inputOpt.get().value() == Items.AIR) return;
            if (resultOpt.isEmpty() || resultOpt.get().value() == Items.AIR) return;
            addTilling(recipes, hoe, inputOpt.get().value(), resultOpt.get().value());
        } catch (Exception e) {
            LogUtils.getLogger().error("[ATE JEI] Failed modded tilling {} -> {}: {}", inputId, resultId, e.getMessage());
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(BasicPlanterScreen.class, new IGuiContainerHandler<>() {
            @Override
            public Collection<IGuiClickableArea> getGuiClickableAreas(BasicPlanterScreen screen, double mouseX, double mouseY) {
                return List.of(recipeArea(40, 18, 7, 54, PlanterRecipeCategory.PLANTER_RECIPE_TYPE));
            }
        });
        registration.addGuiContainerHandler(AdvancedPlanterScreen.class, new IGuiContainerHandler<>() {
            @Override
            public Collection<IGuiClickableArea> getGuiClickableAreas(AdvancedPlanterScreen screen, double mouseX, double mouseY) {
                return List.of(recipeArea(31, 18, 7, 55, PlanterRecipeCategory.PLANTER_RECIPE_TYPE));
            }
        });
        registration.addGuiContainerHandler(ComposterScreen.class, new IGuiContainerHandler<>() {
            @Override
            public Collection<IGuiClickableArea> getGuiClickableAreas(ComposterScreen screen, double mouseX, double mouseY) {
                return List.of(recipeArea(85, 18, 7, 55, CompostRecipeCategory.COMPOST_RECIPE_TYPE));
            }
        });
    }

    private static IGuiClickableArea recipeArea(int x, int y, int width, int height, IRecipeType<?> recipeType) {
        Rect2i area = new Rect2i(x, y, width, height);
        return new IGuiClickableArea() {
            @Override
            public Rect2i getArea() {
                return area;
            }

            @Override
            public boolean isTooltipEnabled() {
                return false;
            }

            @Override
            public void onClick(IFocusFactory focusFactory, IRecipesGui recipesGui) {
                recipesGui.showTypes(List.of(recipeType));
            }
        };
    }
}
