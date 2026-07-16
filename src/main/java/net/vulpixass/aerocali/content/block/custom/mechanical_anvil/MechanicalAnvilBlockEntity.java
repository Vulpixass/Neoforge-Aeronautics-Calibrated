package net.vulpixass.aerocali.content.block.custom.mechanical_anvil;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.simulated_team.simulated.index.SimSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.vulpixass.aerocali.content.AerocaliBlockEntities;
import net.vulpixass.aerocali.content.block.AerocaliBlocks;

public class MechanicalAnvilBlockEntity extends KineticBlockEntity {

    public float clientHeight = 0;
    private double lastRPM = 0;
    private int wait = 0;

    public MechanicalAnvilBlockEntity(BlockPos pos, BlockState state) {
        super(AerocaliBlockEntities.MECHANICAL_ANVIL.get(), pos, state);

        if (level != null && level.isClientSide) {
            float rpm = Math.abs(getSpeed());
            clientHeight = Mth.clamp(rpm / 255f, 0f, 1f) * 0.35f;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) return;

        double rpm = Math.abs(getSpeed());
        int index = (int) Mth.clamp(rpm, 0, 255); // clamp to 0–255

        BlockState current = getBlockState();

        // Prevent rapid flickering
        if (wait > 0) {
            wait--;
            lastRPM = rpm;
            return;
        }

        // If the block is not the correct variant → swap it
        if (!current.is(AerocaliBlocks.MECHANICAL_ANVILS[index].get())) {

            BlockState newState = AerocaliBlocks.MECHANICAL_ANVILS[index]
                    .get()
                    .defaultBlockState();

            level.setBlock(worldPosition, newState, 3);

            // Play sound on RPM change
            if (lastRPM != rpm) {
                level.playSound(null, worldPosition,
                        SimSoundEvents.DOCKING_CONNECTOR_EXTENDS.event(),
                        SoundSource.BLOCKS);
            }

            wait = 5; // small cooldown
        }

        lastRPM = rpm;
    }

    @Override
    public void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (clientPacket) {
            tag.putFloat("ClientHeight", clientHeight);
        }
    }

    @Override
    public void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (clientPacket && tag.contains("ClientHeight")) {
            clientHeight = tag.getFloat("ClientHeight");
        }
    }
}
