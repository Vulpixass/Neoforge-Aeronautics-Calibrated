package net.vulpixass.aerocali.content.particle;

import com.mojang.serialization.MapCodec;
import foundry.veil.platform.registry.RegistryObject;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.vulpixass.aerocali.AeronauticsCalibrated;
import net.vulpixass.aerocali.content.particle.options.ThrusterParticleOptions;

public class AerocaliParticles {
    // Registers/Defines the unused custom particles
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(BuiltInRegistries.PARTICLE_TYPE, AeronauticsCalibrated.MOD_ID);

    public static final DeferredHolder<ParticleType<?>, ParticleType<ThrusterParticleOptions>> THRUST_PARTICLES =
            PARTICLE_TYPES.register("thrust_particles", () -> new ParticleType<ThrusterParticleOptions>(false) {
                @Override
                public MapCodec<ThrusterParticleOptions> codec() {
                    return ThrusterParticleOptions.codec(this);
                }
                @Override
                public StreamCodec<? super RegistryFriendlyByteBuf, ThrusterParticleOptions> streamCodec() {
                    return ThrusterParticleOptions.streamCodec(this);
                }
            });

    public static final DeferredHolder<ParticleType<?>, ParticleType<ThrusterParticleOptions>> ION_THRUST_PARTICLES =
            PARTICLE_TYPES.register("ion_thrust_particles", () -> new ParticleType<ThrusterParticleOptions>(false) {
                @Override
                public MapCodec<ThrusterParticleOptions> codec() {
                    return ThrusterParticleOptions.codec(this);
                }

                @Override
                public StreamCodec<RegistryFriendlyByteBuf, ThrusterParticleOptions> streamCodec() {
                    return ThrusterParticleOptions.streamCodec(this);
                }
            });

    public static void register(IEventBus eventBus) {
        PARTICLE_TYPES.register(eventBus);
    }
}
