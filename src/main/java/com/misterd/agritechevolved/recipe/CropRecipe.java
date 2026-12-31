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

public class CropRecipe implements Recipe<SingleRecipeInput> {

    private final @Nullable Ingredient seed;
    private final List<Ingredient> soils;
    private final List<DropEntry> drops;

    public CropRecipe(@Nullable Ingredient seed, List<Ingredient> soils, List<DropEntry> drops) {
        this.seed = seed;
        this.soils = soils;
        this.drops = drops;
    }

    public static CropRecipe disabled() {
        return new CropRecipe(null, List.of(), List.of());
    }

    private static CropRecipe fromNetwork(Optional<Ingredient> seed, List<Ingredient> soils, List<DropEntry> drops) {
        return new CropRecipe(seed.orElse(null), soils, drops);
    }

    public boolean isDisabled() {
        return seed == null;
    }

    public @Nullable Ingredient getSeed() { return seed; }
    public List<Ingredient> getSoils() { return soils; }
    public List<DropEntry> getDrops() { return drops; }

    private Optional<Ingredient> getOptionalSeed() {
        return Optional.ofNullable(seed);
    }

    public boolean matchesSeed(ItemStack stack) {
        return seed != null && seed.test(stack);
    }

    public boolean matchesSoil(ItemStack stack) {
        for (Ingredient soil : soils) {
            if (soil.test(stack)) return true;
        }
        return false;
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return matchesSeed(input.item());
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
        return seed == null ? PlacementInfo.NOT_PLACEABLE : PlacementInfo.create(seed);
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return ATERecipeTypes.CROP_RECIPE_BOOK_CATEGORY;
    }

    @Override
    public RecipeSerializer<CropRecipe> getSerializer() {
        return ATERecipeTypes.CROP_SERIALIZER.get();
    }

    @Override
    public RecipeType<CropRecipe> getType() {
        return ATERecipeTypes.CROP_TYPE.get();
    }

    public static final MapCodec<CropRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC.fieldOf("seed").forGetter(CropRecipe::getSeed),
            Ingredient.CODEC.listOf().fieldOf("soils").forGetter(CropRecipe::getSoils),
            DropEntry.CODEC.listOf().fieldOf("drops").forGetter(CropRecipe::getDrops)
    ).apply(instance, CropRecipe::new));

    public static final MapCodec<CropRecipe> LENIENT_CODEC = LenientRecipeCodec.wrap(CODEC, CropRecipe::disabled);

    public static final StreamCodec<RegistryFriendlyByteBuf, CropRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.OPTIONAL_CONTENTS_STREAM_CODEC, CropRecipe::getOptionalSeed,
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), CropRecipe::getSoils,
            DropEntry.STREAM_CODEC.apply(ByteBufCodecs.list()), CropRecipe::getDrops,
            CropRecipe::fromNetwork
    );
}
