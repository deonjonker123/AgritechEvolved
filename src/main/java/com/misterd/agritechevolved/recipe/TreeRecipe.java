package com.misterd.agritechevolved.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public class TreeRecipe implements Recipe<SingleRecipeInput> {

    private final @Nullable Ingredient sapling;
    private final List<Ingredient> soils;
    private final List<DropEntry> drops;

    public TreeRecipe(@Nullable Ingredient sapling, List<Ingredient> soils, List<DropEntry> drops) {
        this.sapling = sapling;
        this.soils = soils;
        this.drops = drops;
    }

    public static TreeRecipe disabled() {
        return new TreeRecipe(null, List.of(), List.of());
    }

    private static TreeRecipe fromNetwork(Optional<Ingredient> sapling, List<Ingredient> soils, List<DropEntry> drops) {
        return new TreeRecipe(sapling.orElse(null), soils, drops);
    }

    public boolean isDisabled() {
        return sapling == null;
    }

    public @Nullable Ingredient getSapling() { return sapling; }
    public List<Ingredient> getSoils() { return soils; }
    public List<DropEntry> getDrops() { return drops; }

    private Optional<Ingredient> getOptionalSapling() {
        return Optional.ofNullable(sapling);
    }

    public boolean matchesSapling(ItemStack stack) {
        return sapling != null && sapling.test(stack);
    }

    public boolean matchesSoil(ItemStack stack) {
        for (Ingredient soil : soils) {
            if (soil.test(stack)) return true;
        }
        return false;
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return matchesSapling(input.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public PlacementInfo placementInfo() {
        return sapling == null ? PlacementInfo.NOT_PLACEABLE : PlacementInfo.create(sapling);
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return ATERecipeTypes.TREE_RECIPE_BOOK_CATEGORY;
    }

    @Override
    public RecipeSerializer<TreeRecipe> getSerializer() {
        return ATERecipeTypes.TREE_SERIALIZER.get();
    }

    @Override
    public RecipeType<TreeRecipe> getType() {
        return ATERecipeTypes.TREE_TYPE.get();
    }

    public static final MapCodec<TreeRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC.fieldOf("sapling").forGetter(TreeRecipe::getSapling),
            Ingredient.CODEC.listOf().fieldOf("soils").forGetter(TreeRecipe::getSoils),
            DropEntry.CODEC.listOf().fieldOf("drops").forGetter(TreeRecipe::getDrops)
    ).apply(instance, TreeRecipe::new));

    public static final MapCodec<TreeRecipe> LENIENT_CODEC = LenientRecipeCodec.wrap(CODEC, TreeRecipe::disabled);

    public static final StreamCodec<RegistryFriendlyByteBuf, TreeRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.OPTIONAL_CONTENTS_STREAM_CODEC, TreeRecipe::getOptionalSapling,
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), TreeRecipe::getSoils,
            DropEntry.STREAM_CODEC.apply(ByteBufCodecs.list()), TreeRecipe::getDrops,
            TreeRecipe::fromNetwork
    );
}
