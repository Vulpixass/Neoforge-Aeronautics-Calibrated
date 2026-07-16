package net.vulpixass.aerocali.util;

import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.INamedIconOptions;
import com.simibubi.create.foundation.gui.AllIcons;
import net.minecraft.network.chat.Component;

public enum TrackerMode implements INamedIconOptions {
    STANDARD(AllIcons.I_TUNNEL_PREFER_NEAREST, "tracker.mode.standard"),
    NEAREST_SUBLEVEL(AllIcons.I_TUNNEL_RANDOMIZE, "tracker.mode.nearest_sublevel"),
    SPECIFIC_ID(AllIcons.I_TUNNEL_SPLIT, "tracker.mode.specific_id"),
    NEAREST_EXCLUDING_ID(AllIcons.I_TUNNEL_FORCED_SPLIT, "tracker.mode.nearest_excluding_id"),
    SPECIFIC_PLAYER(AllIcons.I_TUNNEL_SYNCHRONIZE , "tracker.mode.specific_player");

    private final AllIcons icon;
    private final String key;

    TrackerMode(AllIcons icon, String key) {
        this.icon = icon;
        this.key = key;
    }

    @Override
    public AllIcons getIcon() {
        return icon;
    }

    @Override
    public String getTranslationKey() {
        return key;
    }
}
