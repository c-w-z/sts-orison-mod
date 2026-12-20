package orison.ui.components.panels;

import static orison.core.OrisonMod.makeID;

import java.util.Map;

import com.megacrit.cardcrawl.core.CardCrawlGame;

import orison.core.configs.GlobalSetting;
import orison.core.configs.JsonConfig;
import orison.core.configs.JsonConfigData;
import orison.ui.components.CheckBox;
import orison.ui.components.HundredPercentSlider;

public class GlobalConfigOptionPanel extends ConfigOptionPanel {
    private static final Map<String, String> TEXT = CardCrawlGame.languagePack
            .getUIString(makeID(GlobalConfigOptionPanel.class.getSimpleName())).TEXT_DICT;

    public GlobalConfigOptionPanel(float x, float rightX) {
        super(x, rightX);
        buildRows();
    }

    @Override
    protected void buildRows() {
        JsonConfigData current = JsonConfig.getConfig();
        for (GlobalSetting setting : GlobalSetting.all()) {
            String label = TEXT.get(setting.key());
            if (setting.isChance()) {
                addOption(label, new HundredPercentSlider(rightX, setting.chance(current),
                        value -> JsonConfig.edit(data -> setting.set(data, value))));
            } else {
                addOption(label, new CheckBox(rightX, setting.toggle(current),
                        value -> JsonConfig.edit(data -> setting.set(data, value))));
            }
        }
    }
}
