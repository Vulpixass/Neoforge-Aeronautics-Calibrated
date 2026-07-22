package net.vulpixass.aerocali.mixin.common;

import dev.simulated_team.simulated.content.blocks.nav_table.NavTableBlockEntity;
import dev.simulated_team.simulated.content.blocks.nav_table.navigation_target.NavigationTarget;
import dev.simulated_team.simulated.index.SimDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.vulpixass.aerocali.AeronauticsCalibrated;
import net.vulpixass.aerocali.content.block.custom.nav_tracker.NavigationTrackerBlockEntity;
import net.vulpixass.aerocali.content.item.AerocaliItems;
import net.vulpixass.aerocali.content.item.data.NavTargetData;
import net.vulpixass.aerocali.data.AerocaliDataComponents;
import net.vulpixass.aerocali.util.enums.TrackerMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NavTableBlockEntity.class)
public abstract class NavTableBlockEntityMixin {
    private ItemStack fake = new ItemStack(AerocaliItems.NAVIGATION_ELEMENT.get());

    @Inject(method = "getRedstoneStrength", at = @At("HEAD"), cancellable = true)
    private void aerocali$injectFakeNavigationTarget(Direction direction, CallbackInfoReturnable<Integer> cir) {
        NavTableBlockEntity self = (NavTableBlockEntity) (Object) this;
        // Check for tracker above
        BlockPos above = self.getBlockPos().above();
        if (!(self.getLevel().getBlockEntity(above) instanceof NavigationTrackerBlockEntity tracker)) return;

        // Only for non-standard modes
        if (tracker.modeSelector.get() == TrackerMode.STANDARD) return;
        if (self.getHeldItem() != ItemStack.EMPTY) return;

        Vec3 target = tracker.forcedTarget;
        self.currentTarget = target;
        if (target == null) return;
        fake.set(SimDataComponents.TARGET, AeronauticsCalibrated.AEROCALI_NAV_BRIDGE);
        fake.set(AerocaliDataComponents.NAV_TARGET.get(), new NavTargetData((int) target.x, (int) target.y, (int) target.z,
                self.getLevel().dimension().location().toString()));

        NavigationTarget nti = NavigationTarget.ofStack(fake);

        int power = nti.getRedstoneStrength(self, direction, fake);
        cir.setReturnValue(power);
        cir.cancel();
    }
}
