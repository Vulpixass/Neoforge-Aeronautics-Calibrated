package net.vulpixass.aerocali.content.block.custom.nav_tracker;

import com.simibubi.create.foundation.blockEntity.behaviour.CenteredSideValueBoxTransform;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class TrackerModeSlot extends CenteredSideValueBoxTransform {

    public TrackerModeSlot() {
        super((state, side) -> true);
    }

    @Override
    protected Vec3 getSouthLocation() {
        return VecHelper.voxelSpace(8, 8, 15.5);
    }

    @Override
    public boolean isSideActive(BlockState state, Direction side) {
        return true;
    }
}


