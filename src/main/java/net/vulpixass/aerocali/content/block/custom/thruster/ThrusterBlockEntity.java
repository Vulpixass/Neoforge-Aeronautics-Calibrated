package net.vulpixass.aerocali.content.block.custom.thruster;

import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.eriksonn.aeronautics.content.blocks.propeller.small.BasePropellerBlock;
import dev.eriksonn.aeronautics.content.blocks.propeller.small.BasePropellerBlockEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.block.propeller.BlockEntityPropeller;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.vulpixass.aerocali.compat.ExtraFuels;
import net.vulpixass.aerocali.content.AerocaliBlockEntities;
import net.vulpixass.aerocali.content.item.AerocaliItems;
import net.vulpixass.aerocali.content.particle.AerocaliParticles;
import net.vulpixass.aerocali.content.particle.options.ThrusterParticleOptions;
import net.vulpixass.aerocali.content.sound.AerocaliSounds;
import net.vulpixass.aerocali.content.tags.AerocaliTags;
import net.vulpixass.aerocali.util.classes.JOMLConversion;
import net.vulpixass.aerocali.util.config.AerocaliAllConfigs;
import org.joml.Vector3f;

import java.util.List;

public class ThrusterBlockEntity extends BasePropellerBlockEntity implements BlockEntityPropeller {
    private final FluidTank fuelTank = new FluidTank(1000, fluid -> fluid.is(AerocaliTags.Fluids.THRUSTER_FUEL)
            || ExtraFuels.EXTRA_FUELS.contains(fluid.getFluid()));
    private final ThrusterEnergy energy = new ThrusterEnergy(5000, 5000, 5000);
    private ItemStack nozzleCoverItem = ItemStack.EMPTY;

    private int soundCooldown = 0;
    private float power = 0;
    private boolean active = false;
    public float thrust = 0;
    private float airflow = 0;
    private int startupTicks = 0;
    private int stallTicks = 0;
    private int smeltTicks = 0;
    public boolean ion = getBlockState().getValue(ThrusterBlock.ION_MODE);

    public IEnergyStorage getEnergyStorage() {
        return energy;
    }

    public ThrusterBlockEntity(BlockPos pos, BlockState state) {
        super(AerocaliBlockEntities.THRUSTER.get(), pos, state);
    }

    public void installNozzleCover(ItemStack stack) {
        this.nozzleCoverItem = stack.copy();
        this.setChanged();

        if (this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        }
    }

    public ItemStack getNozzleCoverItem() {
        return this.nozzleCoverItem;
    }

    @Override
    public void onActiveTick() {
        if (getBlockState().getValue(ThrusterBlock.COSMETIC)) spawnFlameParticles();
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);

        if (this.prop == null) return;

        this.prop.setThrustDirection(JOMLConversion.toJOML(new Vec3(getBlockDirection().getStepX(),
                getBlockDirection().getStepY(), getBlockDirection().getStepZ()).normalize()));

        this.prop.getLayers().clear();
        this.prop.addSimpleLayer(0, getRadius());
        this.prop.setParticleAmountUpdater(() -> 0.0);
    }

    @Override
    public double getConfigThrust() {
        return AerocaliAllConfigs.common.maxThrust.get();
    }

    @Override
    public double getConfigAirflow() {
        return 400;
    }

    @Override
    public double getCurrentAirPressure() {
        double y = worldPosition.getY();
        double max = 700;

        double p = 1.0 - (y / max);
        return Math.max(p, 0.0);
    }

    @Override
    public double getAirflowScaling() {
        return 1.0;
    }

    @Override
    public void tick() {
        super.tick();

        // Update ion mode
        boolean newIon = getBlockState().getValue(ThrusterBlock.ION_MODE);
        if (newIon != ion) {
            ion = newIon;

            // Switching modes wipes the other storage
            if (ion) {
                fuelTank.setFluid(FluidStack.EMPTY);
            } else {
                energy.setEnergy(0);
            }

            setChanged();
            sendData();
        }

        int rs = getRedstonePower();
        boolean underwater = level.getFluidState(worldPosition).is(FluidTags.WATER);

        // Resource costs
        int FEperTick = ion ? 200 : 0;
        int mBperTick = ion ? 0 : 5;

        // Resource availability
        boolean hasEnergy = ion && energy.getEnergyStored() >= FEperTick;
        boolean hasFuel = !ion && fuelTank.getFluidAmount() >= mBperTick;

        boolean canRun = rs > 0 && (!underwater || ion) && (ion ? hasEnergy : hasFuel);

        // Stall handling
        if (stallTicks > 0) {
            stallTicks--;
            thrust = 0;
            airflow = 0;
            rotationSpeed = 0;
            active = false;

            if (!level.isClientSide) {
                BlockState state = getBlockState();
                if (state.getValue(ThrusterBlock.POWERED))
                    level.setBlock(worldPosition, state.setValue(ThrusterBlock.POWERED, false), 3);
                setChanged();
                sendData();
            }
            return;
        }

        // Server-side powered state + sounds
        if (!level.isClientSide) {
            BlockState state = getBlockState();
            boolean powered = ion ? hasEnergy : hasFuel;

            if (state.getValue(ThrusterBlock.POWERED) != powered) {
                level.setBlock(worldPosition, state.setValue(ThrusterBlock.POWERED, powered), 3);
            }

            if (powered && canRun && !active && getBlockState().getValue(ThrusterBlock.COSMETIC)) {
                level.playSound(null, worldPosition, AerocaliSounds.THRUSTER_START.get(),
                        SoundSource.BLOCKS, 0.25f, 0.5f);
                startupTicks = 2;
            } else if ((!powered || !canRun) && active && getBlockState().getValue(ThrusterBlock.COSMETIC)) {
                level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH,
                        SoundSource.BLOCKS, 0.25f, 1f);
            }
        }

        // Thrust logic
        power = applyThrust(canRun, FEperTick, mBperTick, rs);

        // Propeller rotation (pretending to)
        rotationSpeed = thrust > 0 ? power + 20 : 0;

        if (!level.isClientSide) {
            setChanged();
            sendData();
        }

        // Damage + fire
        thrusterEffects();

        // Smelts Items placed under/infront the Thruster
        smeltItems();

        // Thruster Sound
        if (getBlockState().getValue(ThrusterBlock.COSMETIC)) thrusterSoundLoop();
    }

    // Smelts Items (duh) that are infront/below/above the Thruster
    public void smeltItems() {
        BlockPos startPos = getBlockPos().relative(getBlockDirection());
        BlockPos endPos = getBlockPos().relative(getBlockDirection(), 2);

        AABB detectionArea = new AABB(startPos).minmax(new AABB(endPos));

        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, detectionArea);
        boolean hasSmeltable = false;
        for (ItemEntity itemEntity : items) {
            if (itemEntity.getItem().is(AerocaliItems.THERMAL_MECHANISM) && thrust > 433f) {
                hasSmeltable = true;
                if (smeltTicks % 10 == 0) {
                    level.addParticle(ParticleTypes.LAVA, itemEntity.getBlockX(), itemEntity.getBlockY(), itemEntity.getBlockZ(), 0, 0, 0);
                }
                if (smeltTicks >= 200) {
                    smeltTicks = 0;
                    level.playSound(null, itemEntity.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS);
                    int oldCount = itemEntity.getItem().getCount();
                    itemEntity.setItem(AerocaliItems.IONIZED_THERMAL_MECHANISM.toStack());
                    itemEntity.getItem().setCount(oldCount);
                } else smeltTicks++;
                break;
            }
        }
        if (!hasSmeltable) smeltTicks = 0;
    }

    public float applyThrust(boolean canRun, int FEperTick, int mBperTick, int rs) {
        if (canRun) {
            // Consume resource
            if (ion) energy.extractEnergy(FEperTick, false);
            else fuelTank.drain(mBperTick, IFluidHandler.FluidAction.EXECUTE);

            power = rs / 15f;
            thrust = (float) (power * getConfigThrust());

            // Ion mode = ×2 thrust
            if (ion) thrust *= 2;

            airflow = thrust * 0.8f;
            active = true;

        } else {
            if (!ion && rs > 0) stallTicks = 80;
            thrust = 0;
            airflow = 0;
            rotationSpeed = 0;
            active = false;
            return 0;
        }
        return power;
    }

    public void thrusterEffects() {
        if (!level.isClientSide && thrust > 0) {
            Direction out = getBlockDirection();
            Vec3 dir = new Vec3(out.getStepX(), out.getStepY(), out.getStepZ()).normalize();

            double length = 5;

            Vec3 localStart = Vec3.atCenterOf(worldPosition).add(dir.scale(0.6));
            Vec3 localEnd = localStart.add(dir.scale(length));

            Vec3 physStart = Sable.HELPER.projectOutOfSubLevel(level, localStart);
            Vec3 physEnd = Sable.HELPER.projectOutOfSubLevel(level, localEnd);

            AABB box = new AABB(physStart, physEnd);
            List<Entity> entities = level.getEntities(null, box);

            for (Entity e : entities) {
                if (e instanceof LivingEntity living) {
                    Vec3 toEntity = living.position().subtract(physStart);
                    double dist = toEntity.length();
                    Vec3 norm = toEntity.normalize();
                    if (norm.dot(dir) > 0.82 && dist <= length) {
                        living.hurt(level.damageSources().inFire(), 2.0f);
                        Block fireType = ion ? Blocks.SOUL_FIRE : Blocks.FIRE;
                        BlockPos pos = living.blockPosition();
                        if (level.getBlockState(pos).isAir()) level.setBlock(pos, fireType.defaultBlockState(), 3);
                    }
                }
            }
        }
    }

    public void thrusterSoundLoop() {
        if (thrust > 0) {
            if (startupTicks > 0) {
                startupTicks--;
                return;
            }

            if (soundCooldown <= 0) {
                if (ion) {
                    level.playSound(null, worldPosition, AerocaliSounds.THRUSTER_ION.get(),
                            SoundSource.BLOCKS, 0.0625f, 1f);
                } else {
                    level.playSound(null, worldPosition, AerocaliSounds.THRUSTER.get(),
                            SoundSource.BLOCKS, 0.0625f, 1f);
                }
                soundCooldown = 15;
            } else soundCooldown--;
        }
    }

    // Spawn the Particles of the Thruster
    public void spawnFlameParticles() {
        if (level == null || !level.isClientSide) return;
        if (thrust <= 0) return;

        Vec3 localDir = new Vec3(getBlockDirection().getStepX(), getBlockDirection().getStepY(), getBlockDirection().getStepZ()).normalize();
        Vec3 localNozzle = Vec3.atCenterOf(worldPosition).add(localDir.scale(1.0));

        Vec3 worldNozzle = Sable.HELPER.projectOutOfSubLevel(level, localNozzle);
        Vec3 worldAhead = Sable.HELPER.projectOutOfSubLevel(level, localNozzle.add(localDir));

        Vec3 worldDir = worldAhead.subtract(worldNozzle);
        if (worldDir.lengthSqr() < 1e-6) worldDir = localDir;
        worldDir = worldDir.normalize();

        float red = 1.0F;
        float green = 1.0F;
        float blue = 1.0F;

        if (!this.nozzleCoverItem.isEmpty() && this.nozzleCoverItem.has(DataComponents.DYED_COLOR)) {
            DyedItemColor dyedColor = this.nozzleCoverItem.get(DataComponents.DYED_COLOR);
            if (dyedColor != null) {
                int rgbInt = dyedColor.rgb();
                red = (float) (rgbInt >> 16 & 255) / 255.0F;
                green = (float) (rgbInt >> 8 & 255) / 255.0F;
                blue = (float) (rgbInt & 255) / 255.0F;
            }
        }

        ParticleType<?> type = ion ? AerocaliParticles.ION_THRUST_PARTICLES.get() : AerocaliParticles.THRUST_PARTICLES.get();
        ParticleOptions particle = new ThrusterParticleOptions(new Vector3f(red, green, blue), type);

        Vec3 velocity = worldDir.scale(0.1 + thrust * 0.02);

        double spread = 0.1;
        double ox = (level.random.nextDouble() - 0.5) * spread;
        double oy = (level.random.nextDouble() - 0.5) * spread;
        double oz = (level.random.nextDouble() - 0.5) * spread;
        level.addParticle(particle, worldNozzle.x + ox, worldNozzle.y + oy, worldNozzle.z + oz, velocity.x, velocity.y, velocity.z);

        ox = (level.random.nextDouble() - 0.5) * spread;
        oy = (level.random.nextDouble() - 0.5) * spread;
        oz = (level.random.nextDouble() - 0.5) * spread;
        level.addParticle(particle, worldNozzle.x + ox, worldNozzle.y + oy, worldNozzle.z + oz, velocity.x, velocity.y, velocity.z);

        ox = (level.random.nextDouble() - 0.5) * spread;
        oy = (level.random.nextDouble() - 0.5) * spread;
        oz = (level.random.nextDouble() - 0.5) * spread;
        level.addParticle(particle, worldNozzle.x + ox, worldNozzle.y + oy, worldNozzle.z + oz, velocity.x, velocity.y, velocity.z);
    }

    @Override
    protected float getDirectionIndependentSpeed() {
        float base = this.getBlockDirection().getAxisDirection().getStep() * this.rotationSpeed * (10f / 3)
                * (this.getBlockState().getValue(BasePropellerBlock.REVERSED) ? -1 : 1);

        return base;
    }

    @Override
    public double getAirflow() {
        return airflow;
    }

    @Override
    public double getThrust() {
        return thrust;
    }

    @Override
    public boolean isActive() {
        return thrust > 0.01f && getRedstonePower() > 0;
    }

    @Override
    public Direction getBlockDirection() {
        return getBlockState().getValue(ThrusterBlock.FACING);
    }

    public float getRadius() {
        return 1.5f;
    }

    // Saves important info about the Thruster
    @Override
    public void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putFloat("Thrust", thrust);
        tag.putFloat("Airflow", airflow);
        tag.putInt("Energy", energy.getEnergyStored());
        if (!fuelTank.getFluid().isEmpty()) tag.put("Fuel", fuelTank.getFluid().save(registries));
        if (!this.nozzleCoverItem.isEmpty()) {
            tag.put("NozzleCover", this.nozzleCoverItem.save(registries));
        }
    }

    // Lets the Thruster Read the saved info
    @Override
    public void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (tag.contains("Thrust")) thrust = tag.getFloat("Thrust");
        if (tag.contains("Airflow")) airflow = tag.getFloat("Airflow");
        if (tag.contains("Energy")) energy.setEnergy(tag.getInt("Energy"));
        if (tag.contains("Fuel")) FluidStack.parse(registries, tag.getCompound("Fuel")).ifPresent(fuelTank::setFluid);

        if (tag.contains("NozzleCover"))
            this.nozzleCoverItem = ItemStack.parse(registries, tag.getCompound("NozzleCover")).orElse(ItemStack.EMPTY);
        else this.nozzleCoverItem = ItemStack.EMPTY;
    }


    private int getRedstonePower() {
        return level != null ? level.getBestNeighborSignal(worldPosition) : 0;
    }

    public FluidTank getFuelTank() {
        return fuelTank;
    }

    private static class ThrusterEnergy extends EnergyStorage {
        public ThrusterEnergy(int capacity, int maxReceive, int maxExtract) {
            super(capacity, maxReceive, maxExtract);
        }

        public void setEnergy(int amount) {
            this.energy = Math.min(capacity, Math.max(0, amount));
        }
    }

    // adds the Goggle Tooltips... thats it...
    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        tooltip.add(Component.literal("    Thruster Stats:").withStyle(ChatFormatting.WHITE));

        if (ion) {
            tooltip.add(Component.literal("     » FE: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(energy.getEnergyStored() + " / " + energy.getMaxEnergyStored() + " FE").withStyle(ChatFormatting.GOLD)));
        } else {
            tooltip.add(Component.literal("     » Fuel: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(fuelTank.getFluidAmount() + " / " + fuelTank.getCapacity() + "mb").withStyle(ChatFormatting.AQUA)));
        }
        return true;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        this.saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        this.loadAdditional(tag, registries);
    }
}