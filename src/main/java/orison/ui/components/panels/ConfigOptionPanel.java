package orison.ui.components.panels;

import com.megacrit.cardcrawl.core.Settings;

import orison.core.configs.JsonConfig;
import orison.core.interfaces.ConfigUIElement;
import orison.ui.components.SettingsList;
import orison.ui.components.TextConfig;

public abstract class ConfigOptionPanel extends SettingsList {
    private final float x;
    protected final float rightX;

    protected ConfigOptionPanel(float x, float rightX) {
        super((Settings.BIG_TEXT_MODE ? 40F : 32F) * Settings.scale);
        this.x = x;
        this.rightX = rightX;
    }

    protected TextConfig addOption(String label, ConfigUIElement control) {
        TextConfig row = new TextConfig(x, rightX, label, control);
        add(row);
        return row;
    }

    protected abstract void buildRows();

    public final void refresh() {
        clear();
        buildRows();
    }

    @Override
    public final void update() {
        int revision = JsonConfig.revision();
        super.update();
        if (revision != JsonConfig.revision() && JsonConfig.hasError())
            refresh();
    }
}
