package net.vulpixass.aerocali.content.icon;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.foundation.gui.AllIcons;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

import static net.vulpixass.aerocali.AeronauticsCalibrated.MOD_ID;

public class AerocaliIcons extends AllIcons {
    public static final ResourceLocation AEROCALI_ATLAS = ResourceLocation.tryBuild(MOD_ID, "textures/gui/icons.png");

    private static int x = 0;
    private static int y = -1;

    private final int localIconX;
    private final int localIconY;

    public static final AerocaliIcons I_TRACKER_STANDARD = newRow();
    public static final AerocaliIcons I_TRACKER_NEAREST = next();
    public static final AerocaliIcons I_TRACKER_SPECIFIC_ID = next();
    public static final AerocaliIcons I_TRACKER_NEAREST_EXCLUDING_ID = next();
    public static final AerocaliIcons I_HEAD = next();

    private AerocaliIcons(int x, int y) {
        super(x, y);
        this.localIconX = x * 16;
        this.localIconY = y * 16;
    }

    private static AerocaliIcons next() {
        return new AerocaliIcons(++x, y);
    }

    private static AerocaliIcons newRow() {
        x = 0;
        return new AerocaliIcons(0, ++y);
    }

    @Override
    public void render(GuiGraphics graphics, int x, int y) {
        RenderSystem.setShaderTexture(0, AEROCALI_ATLAS);
        graphics.blit(AEROCALI_ATLAS, x, y, 0, (float) localIconX, (float) localIconY, 16, 16, 256, 256);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void render(PoseStack ms, MultiBufferSource buffer, int color) {
        VertexConsumer builder = buffer.getBuffer(RenderType.text(AEROCALI_ATLAS));
        Matrix4f matrix = ms.last().pose();

        float u1 = localIconX / 256f;
        float u2 = (localIconX + 16) / 256f;
        float v1 = localIconY / 256f;
        float v2 = (localIconY + 16) / 256f;

        int light = 15728880;

        builder.addVertex(matrix, 0, 0, 0).setColor(255, 255, 255, 255).setUv(u1, v1).setLight(light);
        builder.addVertex(matrix, 0, 1, 0).setColor(255, 255, 255, 255).setUv(u1, v2).setLight(light);
        builder.addVertex(matrix, 1, 1, 0).setColor(255, 255, 255, 255).setUv(u2, v2).setLight(light);
        builder.addVertex(matrix, 1, 0, 0).setColor(255, 255, 255, 255).setUv(u2, v1).setLight(light);
    }

}
