package orison.ui.components.panels;

import static orison.core.OrisonMod.makeID;

import java.util.Map;

import com.badlogic.gdx.math.MathUtils;
import com.megacrit.cardcrawl.core.CardCrawlGame;

import orison.core.abstracts.AbstractOrison;
import orison.core.configs.OrisonSettings;
import orison.core.libs.EventLib;
import orison.ui.components.CheckBox;
import orison.ui.components.CustomRangeSlider;
import orison.ui.components.OrisonUseTypeConfigOption;

public class OrisonConfigOptionPanel extends ConfigOptionPanel {
    private static final Map<String, String> TEXT = CardCrawlGame.languagePack
            .getUIString(makeID(OrisonConfigOptionPanel.class.getSimpleName())).TEXT_DICT;

    private final AbstractOrison orison;

    public OrisonConfigOptionPanel(float x, float rightX, AbstractOrison orison) {
        super(x, rightX);
        this.orison = orison;
        buildRows();
    }

    @Override
    protected void buildRows() {
        OrisonSettings settings = orison.settings;
        String eventID = settings.eventID();
        if (eventID != null) {
            addOption(TEXT.get("EventEnable"), new CheckBox(rightX, EventLib.getEnable(eventID),
                    v -> EventLib.saveEnable(eventID, v)))
                    .setBg(false).setShowOption(() -> settings.showEvent(orison.adv));
        } else {
            addOption(TEXT.get("OrisonRarity"), new CustomRangeSlider(rightX, orison.getRarity(),
                    OrisonSettings.MIN_RARITY, OrisonSettings.MAX_RARITY, 1, false, orison::saveRarity))
                    .setBg(false).setShowOption(() -> settings.showRarity(orison.adv));
        }
        addOption(TEXT.get("OrisonUseType"), new OrisonUseTypeConfigOption(rightX,
                orison.getUseType(), orison::saveUseType))
                .setBg(false).setShowOption(settings::showUseType);
        addOption(TEXT.get("OrisonUseLimit"), new CustomRangeSlider(rightX, orison.getUseLimit(),
                OrisonSettings.MIN_LIMIT, OrisonSettings.MAX_LIMIT, 0, false,
                v -> orison.saveUseLimit(MathUtils.round(v))))
                .setBg(false).setShowOption(() -> settings.showUseLimit(orison.getUseType()));
        for (int i = 0; i < settings.values.size(); i++) {
            final int index = i;
            OrisonSettings.Value value = settings.values.get(i);
            addOption(String.format(TEXT.get("OrisonValues"), index + 1), new CustomRangeSlider(rightX,
                    orison.getValue(index), value.min, value.max, 0, false,
                    v -> orison.saveValue(index, MathUtils.round(v)))).setBg(false);
        }
    }
}
