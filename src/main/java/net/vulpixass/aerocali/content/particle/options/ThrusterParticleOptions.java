package net.vulpixass.aerocali.content.particle.options;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.vulpixass.aerocali.content.particle.AerocaliParticles;
import org.joml.Vector3f;

public class ThrusterParticleOptions implements ParticleOptions {
    private final Vector3f color;
    private final ParticleType<?> type;

    public ThrusterParticleOptions(Vector3f color) {
        this.color = color;
        this.type = getType();
    }

    public ThrusterParticleOptions(Vector3f color, ParticleType<?> type) {
        this.color = color;
        this.type = type;
    }

    public Vector3f getColor() {return this.color;}

    @Override
    public ParticleType<?> getType() {
        return type;
    }

    public static MapCodec<ThrusterParticleOptions> codec(ParticleType<ThrusterParticleOptions> type) {
        return RecordCodecBuilder.mapCodec(instance -> instance.group(
                ExtraCodecs.VECTOR3F.fieldOf("color").forGetter(ThrusterParticleOptions::getColor)
        ).apply(instance, ThrusterParticleOptions::new));
    }
    public static StreamCodec<RegistryFriendlyByteBuf, ThrusterParticleOptions> streamCodec(ParticleType<ThrusterParticleOptions> type) {
        return StreamCodec.composite(ByteBufCodecs.VECTOR3F, ThrusterParticleOptions::getColor, ThrusterParticleOptions::new);
    }
}