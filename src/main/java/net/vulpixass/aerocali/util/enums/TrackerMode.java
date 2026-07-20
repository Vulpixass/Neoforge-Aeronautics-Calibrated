package net.vulpixass.aerocali.util.enums;

import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.INamedIconOptions;
import com.simibubi.create.foundation.gui.AllIcons;
import net.vulpixass.aerocali.content.icon.AerocaliIcons;

public enum TrackerMode implements INamedIconOptions {
    STANDARD(AerocaliIcons.I_TRACKER_STANDARD, "tracker.mode.standard"),
    NEAREST_SUBLEVEL(AerocaliIcons.I_TRACKER_NEAREST, "tracker.mode.nearest_sublevel"),
    SPECIFIC_ID(AerocaliIcons.I_TRACKER_SPECIFIC_ID, "tracker.mode.specific_id"),
    NEAREST_EXCLUDING_ID(AerocaliIcons.I_TRACKER_NEAREST_EXCLUDING_ID, "tracker.mode.nearest_excluding_id"),
    SPECIFIC_PLAYER(AerocaliIcons.I_HEAD, "tracker.mode.specific_player");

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