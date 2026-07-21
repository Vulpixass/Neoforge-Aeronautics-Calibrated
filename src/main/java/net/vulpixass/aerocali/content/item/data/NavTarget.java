package net.vulpixass.aerocali.content.item.data;

import dev.simulated_team.simulated.content.blocks.nav_table.NavTableBlockEntity;
import dev.simulated_team.simulated.content.blocks.nav_table.navigation_target.NavigationTarget;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.vulpixass.aerocali.data.AerocaliDataComponents;
import org.jetbrains.annotations.Nullable;

public final class NavTarget implements NavigationTarget {

    public NavTarget() {}

    @Override
    public Vec3 getTarget(NavTableBlockEntity navBE, ItemStack stack) {
        NavTargetData data = AerocaliDataComponents.NAV_TARGET_DATA.get(stack);
        if (data == null) return null;

        return new Vec3(data.x() + 0.5, data.y() + 0.5, data.z() + 0.5);
    }

    @Override
    public float getMaxRange() {
        return 0;
    }

    // REQUIRED for DataComponent values
    @Override
    public boolean equals(Object obj) {
        return obj instanceof NavTarget;
    }

    @Override
    public int hashCode() {
        return 0; // stateless component → constant hash is fine
    }

    @Override
    public void onExtract(ItemStack stack, NavTableBlockEntity nav, @Nullable Player player) {
        if (Boolean.TRUE.equals(stack.get(AerocaliDataComponents.TRACKER_OWNED.get()))) stack.setCount(0);
    }

}

