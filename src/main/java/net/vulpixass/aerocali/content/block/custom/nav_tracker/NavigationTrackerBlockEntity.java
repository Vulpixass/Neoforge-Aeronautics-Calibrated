package net.vulpixass.aerocali.content.block.custom.nav_tracker;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.simulated_team.simulated.content.blocks.nav_table.NavTableBlockEntity;
import dev.simulated_team.simulated.content.blocks.nav_table.navigation_target.NavigationTarget;
import dev.simulated_team.simulated.util.SimMathUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.vulpixass.aerocali.util.TrackerMode;
import net.vulpixass.aerocali.util.config.AerocaliAllConfigs;
import net.vulpixass.aerocali.content.AerocaliBlockEntities;
import net.vulpixass.aerocali.content.item.custom.NavigationElementItem;
import net.vulpixass.aerocali.content.item.data.NavTargetData;
import net.vulpixass.aerocali.data.AerocaliDataComponents;
import net.vulpixass.aerocali.util.config.AerocaliConfigCommon;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3d;

import java.util.EnumMap;
import java.util.List;

public class NavigationTrackerBlockEntity extends KineticBlockEntity {
    private final EnumMap<Direction, Integer> sideSignals = new EnumMap<>(Direction.class);

    private int tick = 220;
    private String targetId = "";
    private NavTargetData cachedTarget;
    private int redstoneLevel = 0;
    ScrollOptionBehaviour<TrackerMode> modeSelector;

    public NavigationTrackerBlockEntity(BlockPos pos, BlockState state) {
        super(AerocaliBlockEntities.TRACKER.get(), pos, state);
    }

    public final ItemStackHandler inventory = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (level != null)
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getItem() instanceof NavigationElementItem;
        }
    };

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);

        modeSelector = new ScrollOptionBehaviour<>(TrackerMode.class, Component.translatable("aerocali.tracker.mode"), this, new TrackerModeSlot());
        behaviours.add(modeSelector);
    }

    @Override
    public void tick() {
        super.tick();
        float speed = Math.abs(getSpeed());
        if (level.isClientSide || speed < 30f) {
            if (this.redstoneLevel != 0) {
                updateRedstone(0);
                for (Direction d : Direction.values())
                    setSideSignal(d, 0);
            }
            return;
        }

        TrackerMode mode = modeSelector.get();
        switch (mode) {
            case STANDARD -> standardMode();
            case NEAREST_SUBLEVEL -> nearestMode();
            case SPECIFIC_ID -> nearestWithIdMode();
            case NEAREST_EXCLUDING_ID -> nearestWithoutIdMode();
            case SPECIFIC_PLAYER -> playerTrackingMode();
        }

        tick++;
    }

    public void nearestMode() {
        SubLevel nearest = getNearestSubLevel(level, worldPosition);

        if (nearest == null) {
            for (Direction d : Direction.Plane.HORIZONTAL)
                setSideSignal(d, 0);
            updateRedstone(0);
            return;
        }

        Vec3 trackerPos = Vec3.atCenterOf(worldPosition);
        Vector3d subPos = nearest.logicalPose().position();

        double dx = subPos.x - trackerPos.x;
        double dz = subPos.z - trackerPos.z;

        double dist = Math.sqrt(dx*dx + dz*dz);
        if (dist < 0.001) dist = 0.001;

        double nx = dx / dist;
        double nz = dz / dist;

        int west  = (int)(Math.max(0, nx) * 15);
        int east  = (int)(Math.max(0, -nx) * 15);
        int north = (int)(Math.max(0, nz) * 15);
        int south = (int)(Math.max(0, -nz) * 15);

        int maxRange = AerocaliAllConfigs.common.trackerRange.get();
        double scale = dist > maxRange ? 0 : (dist / maxRange);

        east  *= scale;
        west  *= scale;
        south *= scale;
        north *= scale;

        setSideSignal(Direction.EAST,  east);
        setSideSignal(Direction.WEST,  west);
        setSideSignal(Direction.SOUTH, south);
        setSideSignal(Direction.NORTH, north);

        updateRedstone(Math.max(Math.max(east, west), Math.max(south, north)));
    }

    public void nearestWithIdMode() {
        SubLevel nearest = getNearestSubLevel(level, worldPosition);

        if (nearest == null) {
            for (Direction d : Direction.Plane.HORIZONTAL)
                setSideSignal(d, 0);
            updateRedstone(0);
            return;
        }

        String name = nearest.getName();
        if (name == null || !name.equals(targetId)) {
            for (Direction d : Direction.Plane.HORIZONTAL)
                setSideSignal(d, 0);
            updateRedstone(0);
            return;
        }

        Vec3 trackerPos = Vec3.atCenterOf(worldPosition);
        Vector3d subPos = nearest.logicalPose().position();

        double dx = subPos.x - trackerPos.x;
        double dz = subPos.z - trackerPos.z;

        double dist = Math.sqrt(dx*dx + dz*dz);
        if (dist < 0.001) dist = 0.001;

        double nx = dx / dist;
        double nz = dz / dist;

        int west  = (int)(Math.max(0, nx) * 15);
        int east  = (int)(Math.max(0, -nx) * 15);
        int north = (int)(Math.max(0, nz) * 15);
        int south = (int)(Math.max(0, -nz) * 15);

        double invScale = getInverseDistanceScale(dist);

        east  = (int)(east  * invScale);
        west  = (int)(west  * invScale);
        south = (int)(south * invScale);
        north = (int)(north * invScale);

        setSideSignal(Direction.EAST,  east);
        setSideSignal(Direction.WEST,  west);
        setSideSignal(Direction.SOUTH, south);
        setSideSignal(Direction.NORTH, north);

        updateRedstone(Math.max(Math.max(east, west), Math.max(south, north)));
    }

    public void nearestWithoutIdMode() {
        SubLevel nearest = getNearestSubLevel(level, worldPosition);

        if (nearest == null) {
            for (Direction d : Direction.Plane.HORIZONTAL)
                setSideSignal(d, 0);
            updateRedstone(0);
            return;
        }

        String name = nearest.getName();
        if (name != null && name.equals(targetId)) {
            // Ignore matching ID
            for (Direction d : Direction.Plane.HORIZONTAL)
                setSideSignal(d, 0);
            updateRedstone(0);
            return;
        }

        Vec3 trackerPos = Vec3.atCenterOf(worldPosition);
        Vector3d subPos = nearest.logicalPose().position();

        double dx = subPos.x - trackerPos.x;
        double dz = subPos.z - trackerPos.z;

        double dist = Math.sqrt(dx*dx + dz*dz);
        if (dist < 0.001) dist = 0.001;

        double nx = dx / dist;
        double nz = dz / dist;

        int west  = (int)(Math.max(0, nx) * 15);
        int east  = (int)(Math.max(0, -nx) * 15);
        int north = (int)(Math.max(0, nz) * 15);
        int south = (int)(Math.max(0, -nz) * 15);

        double invScale = getInverseDistanceScale(dist);

        east  = (int)(east  * invScale);
        west  = (int)(west  * invScale);
        south = (int)(south * invScale);
        north = (int)(north * invScale);

        setSideSignal(Direction.EAST,  east);
        setSideSignal(Direction.WEST,  west);
        setSideSignal(Direction.SOUTH, south);
        setSideSignal(Direction.NORTH, north);

        updateRedstone(Math.max(Math.max(east, west), Math.max(south, north)));
    }
    public void playerTrackingMode() {
        if (targetId == null || targetId.isEmpty()) {
            clearSignals();
            return;
        }

        // Find the player
        ServerPlayer player = level.getServer().getPlayerList().getPlayerByName(targetId);
        if (player == null) {
            clearSignals();
            return;
        }

        Vec3 trackerPos = Vec3.atCenterOf(worldPosition);
        Vec3 playerPos  = player.position();

        double dx = playerPos.x - trackerPos.x;
        double dz = playerPos.z - trackerPos.z;

        double dist = Math.sqrt(dx*dx + dz*dz);
        if (dist < 0.001) dist = 0.001;

        double nx = dx / dist;
        double nz = dz / dist;

        // SAME DIRECTION MATH YOU ALREADY USE
        int west  = (int)(Math.max(0, nx) * 15);
        int east  = (int)(Math.max(0, -nx) * 15);
        int north = (int)(Math.max(0, nz) * 15);
        int south = (int)(Math.max(0, -nz) * 15);

        double invScale = getInverseDistanceScale(dist);

        east  = (int)(east  * invScale);
        west  = (int)(west  * invScale);
        south = (int)(south * invScale);
        north = (int)(north * invScale);

        setSideSignal(Direction.EAST,  east);
        setSideSignal(Direction.WEST,  west);
        setSideSignal(Direction.SOUTH, south);
        setSideSignal(Direction.NORTH, north);

        updateRedstone(Math.max(Math.max(east, west), Math.max(south, north)));
    }


    public void standardMode() {
        // Check if the inventory has a compass
        ItemStack compass = inventory.getStackInSlot(0);
        if (!compass.isEmpty()) {
            // Read the data
            NavTargetData data = compass.get(AerocaliDataComponents.NAV_TARGET.get());
            if (data != null) {
                this.cachedTarget = data;
                BlockEntity below = level.getBlockEntity(worldPosition.below());
                if (below instanceof NavTableBlockEntity navTable) {
                    ItemStack heldInTable = navTable.getHeldItem();

                    // Push the Navigation Compass to the Navigation Table if it is empty
                    if (heldInTable.isEmpty() && !inventory.getStackInSlot(0).isEmpty()) {
                        ItemStack toPush = inventory.extractItem(0, 1, false);
                        navTable.setHeldItem(toPush);
                    }
                }
            }
        }
        // Calculate the Outputted Redstone Signal
        if (this.cachedTarget != null) {
            Vec3 currentPos;

            BlockEntity below = level.getBlockEntity(worldPosition.below());
            if (below instanceof NavTableBlockEntity navTable) {
                currentPos = navTable.getProjectedSelfPos();
            } else {
                currentPos = new Vec3(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
            }

            if (currentPos == null) {
                currentPos = new Vec3(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
            }

            double dx = currentPos.x - cachedTarget.x();
            double dz = currentPos.z - cachedTarget.z();
            double distance = Math.sqrt(dx * dx + dz * dz);
            int maxRange = AerocaliAllConfigs.common.trackerRange.get();

            int power;
            if (distance <= 2) {
                power = 15;
            } else if (distance > maxRange) {
                power = 0;
            } else {
                power = (int) (15 - (distance / maxRange * 14));
                power = Math.max(1, power);
            }
            updateRedstone(power);
        }
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    public int getRedstoneLevel() {
        return redstoneLevel;
    }

    private void updateRedstone(int newLevel) {
        if (this.redstoneLevel != newLevel) {
            this.redstoneLevel = newLevel;
            // Trigger a block update so neighbors (redstone dust/wires) react
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
            setChanged();
        }
    }

    public boolean isShaftAbove() {
        BlockPos above = this.getBlockPos().above();
        return level.getBlockState(above).getBlock() instanceof ShaftBlock;
    }

    // Saves Position of the Target
    @Override
    protected void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(compound, registries, clientPacket);
        compound.put("Inventory", inventory.serializeNBT(registries));
        compound.putInt("Mode", modeSelector.get().ordinal());
        compound.putString("TargetID", targetId);
        if (cachedTarget != null) {
            compound.putDouble("TargetX", cachedTarget.x());
            compound.putDouble("TargetY", cachedTarget.y());
            compound.putDouble("TargetZ", cachedTarget.z());
        }
    }

    // Lets the Saved Position of the Target be read and it's dimension
    @Override
    protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(compound, registries, clientPacket);
        if (compound.contains("Inventory")) {
            inventory.deserializeNBT(registries, compound.getCompound("Inventory"));
        }
        if (compound.contains("TargetID")) {
            targetId = compound.getString("TargetID");
        }
        if (compound.contains("Mode"))
            modeSelector.setValue(TrackerMode.values()[compound.getInt("Mode")].ordinal());
        if (compound.contains("TargetX")) {
            this.cachedTarget = new NavTargetData(compound.getInt("TargetX"), compound.getInt("TargetY"), compound.getInt("TargetZ"),
                    compound.getString("Dimension"));
        }
    }
    private double getInverseDistanceScale(double dist) {
        int maxRange = AerocaliAllConfigs.common.trackerRange.get();
        double halfRange = maxRange / 2.0;

        if (dist >= halfRange)
            return 1.0;

        double scale = dist / halfRange;
        return Math.min(1.0, scale);
    }

    public @Nullable SubLevel getNearestSubLevel(Level level, BlockPos pos) {
        // Create a "tiny" bounding box around the tracker
        int range = AerocaliAllConfigs.common.trackerRange.get();
        double minX = pos.getX() - range;
        double minY = pos.getY() - range;
        double minZ = pos.getZ() - range;

        double maxX = pos.getX() + range;
        double maxY = pos.getY() + range;
        double maxZ = pos.getZ() + range;

        BoundingBox3d box = new BoundingBox3d(minX, minY, minZ, maxX, maxY, maxZ);

        Iterable<? extends SubLevelAccess> intersecting = SableCompanion.INSTANCE.getAllIntersecting(level, box);

        SubLevelAccess nearest = null;
        double bestDist = Double.MAX_VALUE;

        Vector3d trackerPos = new Vector3d(pos.getX(), pos.getY(), pos.getZ());

        for (SubLevelAccess sub : intersecting) {
            double dist = SableCompanion.INSTANCE.distanceSquaredWithSubLevels(level, trackerPos, sub.logicalPose().position());

            if (dist < bestDist) {
                bestDist = dist;
                nearest = sub;
            }
        }

        return (SubLevel) nearest;
    }


    public void setTargetId(String id) {
        this.targetId = id;
        setChanged();
    }

    public int getSideSignal(Direction side) {
        return sideSignals.getOrDefault(side, 0);
    }

    private void setSideSignal(Direction side, int value) {
        int old = sideSignals.getOrDefault(side, 0);
        if (old != value) {
            sideSignals.put(side, value);
            level.updateNeighborsAt(worldPosition.relative(side), getBlockState().getBlock());
            setChanged();
        }
    }

    private void clearSignals() {
        for (Direction d : Direction.Plane.HORIZONTAL)
            setSideSignal(d, 0);
        updateRedstone(0);
    }
}
