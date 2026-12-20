package orison.ui.components.panels;

import java.util.Map;

import com.badlogic.gdx.math.MathUtils;
import com.megacrit.cardcrawl.core.CardCrawlGame;

import static orison.core.OrisonMod.makeID;
import orison.core.abstracts.AbstractOrison;
import orison.core.configs.OrisonSettings;
import orison.core.libs.EventLib;
import orison.ui.components.TextConfig;

public class OrisonConfigOptionPanel extends ConfigOptionPanel {

    public static Map<String, String> configTextDict = CardCrawlGame.languagePack
            .getUIString(makeID(OrisonConfigOptionPanel.class.getSimpleName())).TEXT_DICT;

    public OrisonConfigOptionPanel(float x, float rightX, float y, AbstractOrison orison) {
        super(x, rightX, y);

        OrisonSettings settings = orison.settings;
        String eventID = settings.eventID();
        if (eventID != null) {
            addOption(new TextConfig(x, rightX, nextYPos,
                configTextDict.get("EventEnable"),
                EventLib.getEnable(eventID),
                v -> EventLib.saveEnable(eventID, v))
                .setBg(false).setShowOption(() -> settings.showEvent(orison.adv)));
        } else {
            addOption(new TextConfig(x, rightX, nextYPos,
                configTextDict.get("OrisonRarity"),
                orison.getRarity(),
                OrisonSettings.MIN_RARITY, OrisonSettings.MAX_RARITY, 1, false,
                orison::saveRarity)
                .setBg(false).setShowOption(() -> settings.showRarity(orison.adv)));
        }

        addOption(new TextConfig(x, rightX, nextYPos,
                configTextDict.get("OrisonUseType"),
                orison.getUseType(), orison::saveUseType).setBg(false).setShowOption(settings::showUseType));

        addOption(new TextConfig(x, rightX, nextYPos,
                configTextDict.get("OrisonUseLimit"),
                orison.getUseLimit(),
                OrisonSettings.MIN_LIMIT, OrisonSettings.MAX_LIMIT, 0, false,
                v -> orison.saveUseLimit(MathUtils.round(v)))
                .setBg(false)
                .setShowOption(() -> settings.showUseLimit(orison.getUseType())));

        for (int i = 0; i < settings.values.size(); i++) {
            final int index = i;
            OrisonSettings.Value value = settings.values.get(i);
            addOption(new TextConfig(x, rightX, nextYPos,
                    String.format(configTextDict.get("OrisonValues"), index + 1),
                    orison.getValue(index),
                    value.min, value.max,
                    0, false,
                    v -> orison.saveValue(index, MathUtils.round(v)))
                    .setBg(false));
        }
    }
}
