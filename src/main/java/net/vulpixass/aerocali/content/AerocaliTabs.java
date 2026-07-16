package net.vulpixass.aerocali.content;

import dev.simulated_team.simulated.client.sections.SimulatedSection;
import dev.simulated_team.simulated.registrate.SimulatedRegistrate;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.vulpixass.aerocali.AeronauticsCalibrated;
import net.vulpixass.aerocali.content.block.AerocaliBlocks;
import net.vulpixass.aerocali.content.item.AerocaliItems;

import java.util.Arrays;
import java.util.function.Supplier;

public class AerocaliTabs {
    private static final ResourceLocation AEROCALI_SECTION = ResourceLocation.fromNamespaceAndPath(AeronauticsCalibrated.MOD_ID, "aerocali");
    private static boolean initialized = false;

    // Register the Tab Section "Calibrated" in The Aeronautics Tab
    public static synchronized void registerAerocaliTab() {
        if (initialized) {
            return;
        }
        registerTabItem("thruster", () -> AerocaliBlocks.THRUSTER.get().asItem());
        registerTabItem("cable", () -> AerocaliBlocks.CABLE.get().asItem());
        registerTabItem("generator", () -> AerocaliBlocks.GENERATOR.get().asItem());
        registerTabItem("industrial_generator", () -> AerocaliBlocks.INDUSTRIAL_GENERATOR.get().asItem());
        registerTabItem("creative_generator", () -> AerocaliBlocks.CREATIVE_GENERATOR.get().asItem());
        registerTabItem(AerocaliBlocks.MECHANICAL_ANVIL_ITEM.getId().getPath(), () -> AerocaliBlocks.MECHANICAL_ANVIL_ITEM.get().asItem());
        registerTabItem("tracker", () -> AerocaliBlocks.TRACKER.get().asItem());

        registerTabItem("navigation_element", AerocaliItems.NAVIGATION_ELEMENT);
        registerTabItem("thermal_mechanism", AerocaliItems.THERMAL_MECHANISM);
        registerTabItem("ionized_thermal_mechanism", AerocaliItems.IONIZED_THERMAL_MECHANISM);
        registerTabItem("nozzle_cover", AerocaliItems.NOZZLE_COVER);
        registerTabItem("traverse_board", AerocaliItems.TRAVERSE_BOARD);
        registerTabItem("survival_physics_staff", AerocaliItems.SURVIVAL_PHYSICS_STAFF);

        initialized = true;
    }

    // Helper Method for Registering every Item
    private static void registerTabItem(String path, Supplier<Item> item) {
        SimulatedRegistrate.TAB_ITEMS.add(item);
        SimulatedRegistrate.ITEM_TO_SECTION.put(ResourceLocation.tryBuild(AeronauticsCalibrated.MOD_ID, path), AEROCALI_SECTION);
    }
}
