package net.vulpixass.aerocali.compat;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.fml.ModList;

import java.util.HashSet;
import java.util.Set;

public class ExtraFuels {
    public static final Set<Fluid> EXTRA_FUELS = new HashSet<>();

    public static void init(RegistryAccess access) {

        var fluids = access.registryOrThrow(Registries.FLUID);

        if (ModList.get().isLoaded("tfmg")) {
            EXTRA_FUELS.add(fluids.get(ResourceLocation.tryBuild("tfmg","kerosene")));
        }
        if (ModList.get().isLoaded("createpropulsion")) {
            EXTRA_FUELS.add(fluids.get(ResourceLocation.tryBuild("createpropulsion","turpentine")));
            EXTRA_FUELS.add(fluids.get(ResourceLocation.tryBuild("createpropulsion","oxidizer")));
        }
    }

}
