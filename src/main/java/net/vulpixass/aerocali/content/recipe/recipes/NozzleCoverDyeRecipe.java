package net.vulpixass.aerocali.content.recipe.recipes;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.vulpixass.aerocali.content.item.AerocaliItems;
import net.vulpixass.aerocali.content.recipe.AerocaliRecipes;

import java.util.ArrayList;
import java.util.List;

public class NozzleCoverDyeRecipe extends CustomRecipe {
    public NozzleCoverDyeRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput craftingInput, Level level) {
        ItemStack cover = ItemStack.EMPTY;
        List<ItemStack> dyes = new ArrayList<>();

        for (int i = 0; i < craftingInput.size(); ++i) {
            ItemStack stack = craftingInput.getItem(i);
            if (!stack.isEmpty()) {
                if (stack.is(AerocaliItems.NOZZLE_COVER.get())) {
                    if (!cover.isEmpty()) return false;
                    cover = stack;
                } else if (stack.getItem() instanceof DyeItem) {
                    dyes.add(stack);
                } else return false;
            }
        }
        return !cover.isEmpty() && !dyes.isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput craftingInput, HolderLookup.Provider provider) {
        ItemStack cover = ItemStack.EMPTY;
        List<DyeItem> dyes = new ArrayList<>();

        for (int i = 0; i < craftingInput.size(); ++i) {
            ItemStack stack = craftingInput.getItem(i);
            if (!stack.isEmpty()) {
                if (stack.is(AerocaliItems.NOZZLE_COVER.get())) {
                    cover = stack.copy();
                } else if (stack.getItem() instanceof DyeItem dyeItem) {
                    dyes.add(dyeItem);
                }
            }
        }

        if (cover.isEmpty() || dyes.isEmpty()) return ItemStack.EMPTY;

        int[] rgbSum = new int[3];
        int maxComponentTotal = 0;
        int dyeCount = 0;

        if (cover.has(DataComponents.DYED_COLOR)) {
            DyedItemColor currentDyedColor = cover.get(DataComponents.DYED_COLOR);
            if (currentDyedColor != null) {
                int currentColor = currentDyedColor.rgb();
                rgbSum[0] += (currentColor >> 16 & 255);
                rgbSum[1] += (currentColor >> 8 & 255);
                rgbSum[2] += (currentColor & 255);
                maxComponentTotal += Math.max(rgbSum[0], Math.max(rgbSum[1], rgbSum[2]));
                dyeCount++;
            }
        }

        for (DyeItem dye : dyes) {
            int dyeColorInt = dye.getDyeColor().getTextureDiffuseColor();
            int r = (dyeColorInt >> 16 & 255);
            int g = (dyeColorInt >> 8 & 255);
            int b = (dyeColorInt & 255);

            maxComponentTotal += Math.max(r, Math.max(g, b));
            rgbSum[0] += r;
            rgbSum[1] += g;
            rgbSum[2] += b;
            dyeCount++;
        }

        int averageR = rgbSum[0] / dyeCount;
        int averageG = rgbSum[1] / dyeCount;
        int averageB = rgbSum[2] / dyeCount;

        float averageMax = (float) maxComponentTotal / (float) dyeCount;
        float finalScale = (float) Math.max(averageR, Math.max(averageG, averageB));

        int finalR = (int) ((float) averageR * averageMax / finalScale);
        int finalG = (int) ((float) averageG * averageMax / finalScale);
        int finalB = (int) ((float) averageB * averageMax / finalScale);

        int finalColorInt = (finalR << 16) | (finalG << 8) | finalB;

        cover.set(DataComponents.DYED_COLOR, new DyedItemColor(finalColorInt, true));
        return cover;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return AerocaliRecipes.NOZZLE_COVER_DYE_SERIALIZER.get();
    }
}