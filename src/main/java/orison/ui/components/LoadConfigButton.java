package orison.ui.components;

import static orison.core.OrisonMod.makeUIPath;

import com.badlogic.gdx.graphics.Texture;
import orison.core.configs.JsonConfig;
import orison.core.configs.JsonConfig.Preset;
import orison.ui.screens.OrisonConfigScreen;
import orison.utils.TexLoader;

public class LoadConfigButton extends ConfigButton {

    public static final Texture ICON = TexLoader.getTexture(makeUIPath("download.png"));

    public LoadConfigButton(float cX, float cY, int slotIndex) {
        super(cX, cY, ICON);
        onClick = () -> {
            if (JsonConfig.applyPreset(Preset.values()[slotIndex]))
                OrisonConfigScreen.instance.refreshSettings();
            return null;
        };
    }
}
