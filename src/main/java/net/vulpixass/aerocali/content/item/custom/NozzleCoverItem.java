package net.vulpixass.aerocali.content.item.custom;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.DyedItemColor;

import java.util.List;

public class NozzleCoverItem extends Item {
    public NozzleCoverItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        if (stack.has(DataComponents.DYED_COLOR)) {
            DyedItemColor dyedColor = stack.get(DataComponents.DYED_COLOR);
            if (dyedColor != null) {
                int rgbInt = dyedColor.rgb();

                int r = (rgbInt >> 16 & 255);
                int g = (rgbInt >> 8 & 255);
                int b = (rgbInt & 255);

                tooltip.add(Component.literal("Thruster Color Details:").withStyle(ChatFormatting.GRAY));
                tooltip.add(Component.literal(" » R: " + r).withStyle(ChatFormatting.RED));
                tooltip.add(Component.literal(" » G: " + g).withStyle(ChatFormatting.GREEN));
                tooltip.add(Component.literal(" » B: " + b).withStyle(ChatFormatting.BLUE));
            }
        }
    }
}