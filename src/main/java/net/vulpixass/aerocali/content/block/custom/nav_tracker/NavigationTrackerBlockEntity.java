package net.vulpixass.aerocali.content.block.custom.nav_tracker;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.simulated_team.simulated.content.blocks.nav_table.NavTableBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.vulpixass.aerocali.content.AerocaliBlockEntities;
import net.vulpixass.aerocali.content.item.custom.NavigationElementItem;
import net.vulpixass.aerocali.content.item.data.NavTargetData;
import net.vulpixass.aerocali.data.AerocaliDataComponents;
import net.vulpixass.aerocali.util.config.AerocaliAllConfigs;
import net.vulpixass.aerocali.util.enums.TrackerMode;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

import java.util.List;

public class NavigationTrackerBlockEntity extends KineticBlockEntity {

    private int tick = 0;
    private String targetId = "";
    public Vec3 forcedTarget = null;
    private NavTargetData cachedTarget;
    private int redstoneLevel = 0;

    public ScrollOptionBehaviour<TrackerMode> modeSelector;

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

        if (level.isClientSide || speed < 30f)
            return;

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

    @Nullable
    private NavTableBlockEntity getNavTableBelow() {
        BlockEntity be = level.getBlockEntity(worldPosition.below());
        return be instanceof NavTableBlockEntity nav ? nav : null;
    }

    public void nearestMode() {
        SubLevel nearest = getNearestSubLevel(level, worldPosition);
        if (nearest == null) {
            forcedTarget = null;
            updateRedstone(0);
            return;
        }

        forcedTarget = getSublevelCenter(nearest);
        computeDistanceSignal(forcedTarget);
    }

    public void nearestWithIdMode() {
        SubLevel nearest = getNearestSubLevel(level, worldPosition);
        if (nearest == null) {
            forcedTarget = null;
            updateRedstone(0);
            return;
        }

        String name = nearest.getName();
        if (name == null || !name.equals(targetId)) {
            forcedTarget = null;
            updateRedstone(0);
            return;
        }

        forcedTarget = getSublevelCenter(nearest);
        computeDistanceSignal(forcedTarget);
    }

    public void nearestWithoutIdMode() {
        SubLevel nearest = getNearestSubLevel(level, worldPosition);
        if (nearest == null) {
            forcedTarget = null;
            updateRedstone(0);
            return;
        }

        String name = nearest.getName();
        if (name != null && name.equals(targetId)) {
            forcedTarget = null;
            updateRedstone(0);
            return;
        }

        forcedTarget = getSublevelCenter(nearest);
        computeDistanceSignal(forcedTarget);
    }

    public void playerTrackingMode() {
        if (targetId == null || targetId.isEmpty()) {
            forcedTarget = null;
            updateRedstone(0);
            return;
        }

        ServerPlayer player = level.getServer().getPlayerList().getPlayerByName(targetId);
        if (player == null) {
            forcedTarget = null;
            updateRedstone(0);
            return;
        }

        forcedTarget = player.position();
        computeDistanceSignal(forcedTarget);
    }

    public void standardMode() {
        ItemStack compass = inventory.getStackInSlot(0);
        if (!compass.isEmpty()) cachedTarget = AerocaliDataComponents.NAV_TARGET_DATA.get(compass);

        NavTableBlockEntity navTable = getNavTableBelow();
        if (navTable == null) return;
        ItemStack held = navTable.getHeldItem();

        if (held.isEmpty()) {
            navTable.setHeldItem(inventory.extractItem(0, 1, false));
        }
        if (cachedTarget != null) {
            Vec3 targetPos = new Vec3(cachedTarget.x(), cachedTarget.y(), cachedTarget.z());
            computeDistanceSignal(targetPos);
        }
    }

    private void computeDistanceSignal(Vec3 targetPos) {
        Vec3 trackerPos = getTrackerWorldPos();

        double dx = trackerPos.x - targetPos.x;
        double dz = trackerPos.z - targetPos.z;
        double distance = Math.sqrt(dx * dx + dz * dz);

        int detectionRange = AerocaliAllConfigs.common.trackerDetectionRange.get();

        int power;
        if (distance <= 2) {
            power = 15;
        } else if (distance > detectionRange) {
            power = 0;
        } else {
            power = (int) (15 - (distance / detectionRange * 14));
            power = Math.max(1, power);
        }

        updateRedstone(power);
    }

    private void updateRedstone(int newLevel) {
        if (this.redstoneLevel != newLevel) {
            this.redstoneLevel = newLevel;
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
            setChanged();
        }
    }

    public int getRedstoneLevel() {
        return redstoneLevel;
    }

    private Vec3 getSublevelCenter(SubLevel sub) {
        BlockPos centerLocal = sub.getPlot().getCenterBlock();
        Vec3 pos = new Vec3(centerLocal.getX() + 0.5, centerLocal.getY(), centerLocal.getZ() + 0.5);
        return sub.logicalPose().transformPosition(pos);
    }

    public @Nullable SubLevel getNearestSubLevel(Level level, BlockPos pos) {
        Vec3 trackerWorld = getTrackerWorldPos();
        SubLevelAccess trackerSub = SableCompanion.INSTANCE.getContaining(level, worldPosition);

        Vector3d trackerSable = new Vector3d(trackerWorld.x, trackerWorld.y, trackerWorld.z);
        SableCompanion.INSTANCE.projectOutOfSubLevel(level, trackerSable);

        int range = AerocaliAllConfigs.common.trackerRange.get();

        BoundingBox3d box = new BoundingBox3d(trackerSable.x - range, trackerSable.y - range, trackerSable.z - range,
                trackerSable.x + range, trackerSable.y + range, trackerSable.z + range);

        Iterable<? extends SubLevelAccess> intersecting =
                SableCompanion.INSTANCE.getAllIntersecting(level, box);

        SubLevelAccess nearest = null;
        double bestDist = Double.MAX_VALUE;

        for (SubLevelAccess sub : intersecting) {
            if (sub == trackerSub) continue;

            double dist = SableCompanion.INSTANCE.distanceSquaredWithSubLevels(level, trackerSable, sub.logicalPose().position());

            if (dist < bestDist) {
                bestDist = dist;
                nearest = sub;
            }
        }

        return (SubLevel) nearest;
    }

    public Vec3 getTrackerWorldPos() {
        Vec3 local = Vec3.atCenterOf(worldPosition);
        SubLevelAccess trackerSub = SableCompanion.INSTANCE.getContaining(level, worldPosition);
        return trackerSub != null ? trackerSub.logicalPose().transformPosition(local) : local;
    }

    @Override
    protected void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(compound, registries, clientPacket);
        compound.put("Inventory", inventory.serializeNBT(registries));
        compound.putInt("Mode", modeSelector.get().ordinal());
        compound.putString("TargetID", targetId);

        if (cachedTarget != null) {
            compound.putInt("CachedX", cachedTarget.x());
            compound.putInt("CachedY", cachedTarget.y());
            compound.putInt("CachedZ", cachedTarget.z());
            compound.putString("Dimension", cachedTarget.dimension());
        }
    }

    @Override
    protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(compound, registries, clientPacket);
        if (compound.contains("Inventory")) inventory.deserializeNBT(registries, compound.getCompound("Inventory"));

        if (compound.contains("TargetID")) targetId = compound.getString("TargetID");

        if (compound.contains("Mode")) modeSelector.setValue(TrackerMode.values()[compound.getInt("Mode")].ordinal());

        if (compound.contains("CachedX")) {
            cachedTarget = new NavTargetData(compound.getInt("CachedX"), compound.getInt("CachedY"), compound.getInt("CachedZ"),
                    compound.getString("Dimension"));
        }
    }

    public void setTargetId(String id) {
        this.targetId = id;
        setChanged();
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    public boolean isShaftAbove() {
        BlockPos above = this.getBlockPos().above();
        return level.getBlockState(above).getBlock() instanceof ShaftBlock;
    }
}
