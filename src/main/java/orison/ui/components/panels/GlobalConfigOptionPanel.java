package orison.ui.components.panels;

import static orison.core.OrisonMod.makeID;

import java.util.Map;
import java.util.function.BiConsumer;

import com.megacrit.cardcrawl.core.CardCrawlGame;

import orison.core.configs.JsonConfig;
import orison.core.configs.JsonConfigData;
import orison.ui.components.TextConfig;

public class GlobalConfigOptionPanel extends ConfigOptionPanel {
    private static final Map<String, String> TEXT = CardCrawlGame.languagePack
            .getUIString(makeID(GlobalConfigOptionPanel.class.getSimpleName())).TEXT_DICT;

    public GlobalConfigOptionPanel(float x, float rightX, float y) {
        super(x, rightX, y);
        refresh(y);
    }

    public void refresh(float top) {
        scrollables.clear();
        realHeight = 0;
        nextYPos = top;
        JsonConfigData d = JsonConfig.getConfig();
        addToggle("CAN_ATTACH_ON_UNPLAYABLE_CARD", d.CAN_ATTACH_ON_UNPLAYABLE_CARD, (s, v) -> s.CAN_ATTACH_ON_UNPLAYABLE_CARD = v);
        addToggle("CAN_ATTACH_ON_STATUS", d.CAN_ATTACH_ON_STATUS, (s, v) -> s.CAN_ATTACH_ON_STATUS = v);
        addToggle("CAN_ATTACH_ON_CURSE", d.CAN_ATTACH_ON_CURSE, (s, v) -> s.CAN_ATTACH_ON_CURSE = v);
        addToggle("CAN_ATTACH_ON_COLORLESS", d.CAN_ATTACH_ON_COLORLESS, (s, v) -> s.CAN_ATTACH_ON_COLORLESS = v);

        addChance("MONSTER_DROP_ORISON_CHANCE", d.MONSTER_DROP_ORISON_CHANCE, (s, v) -> s.MONSTER_DROP_ORISON_CHANCE = v);
        addChance("MONSTER_DROP_ORISON_ADV_CHANCE", d.MONSTER_DROP_ORISON_ADV_CHANCE, (s, v) -> s.MONSTER_DROP_ORISON_ADV_CHANCE = v);
        addToggle("MONSTER_DROP_ORISON_LINKED", d.MONSTER_DROP_ORISON_LINKED, (s, v) -> s.MONSTER_DROP_ORISON_LINKED = v);
        addChance("ELITE_DROP_ORISON_CHANCE", d.ELITE_DROP_ORISON_CHANCE, (s, v) -> s.ELITE_DROP_ORISON_CHANCE = v);
        addChance("ELITE_DROP_ORISON_ADV_CHANCE", d.ELITE_DROP_ORISON_ADV_CHANCE, (s, v) -> s.ELITE_DROP_ORISON_ADV_CHANCE = v);
        addToggle("ELITE_DROP_ORISON_LINKED", d.ELITE_DROP_ORISON_LINKED, (s, v) -> s.ELITE_DROP_ORISON_LINKED = v);
        addChance("BOSS_DROP_ORISON_CHANCE", d.BOSS_DROP_ORISON_CHANCE, (s, v) -> s.BOSS_DROP_ORISON_CHANCE = v);
        addChance("BOSS_DROP_ORISON_ADV_CHANCE", d.BOSS_DROP_ORISON_ADV_CHANCE, (s, v) -> s.BOSS_DROP_ORISON_ADV_CHANCE = v);
        addToggle("BOSS_DROP_ORISON_LINKED", d.BOSS_DROP_ORISON_LINKED, (s, v) -> s.BOSS_DROP_ORISON_LINKED = v);
        addChance("TREASURE_DROP_ORISON_CHANCE", d.TREASURE_DROP_ORISON_CHANCE, (s, v) -> s.TREASURE_DROP_ORISON_CHANCE = v);
        addChance("TREASURE_DROP_ORISON_ADV_CHANCE", d.TREASURE_DROP_ORISON_ADV_CHANCE, (s, v) -> s.TREASURE_DROP_ORISON_ADV_CHANCE = v);
        setTargetY(top);
    }

    private void addToggle(String key, boolean current, BiConsumer<JsonConfigData, Boolean> set) {
        addOption(new TextConfig(x, rightX, nextYPos, TEXT.get(key), current, v -> JsonConfig.edit(s -> set.accept(s, v))));
    }

    private void addChance(String key, float current, BiConsumer<JsonConfigData, Float> set) {
        addOption(new TextConfig(x, rightX, nextYPos, TEXT.get(key), current, v -> JsonConfig.edit(s -> set.accept(s, v))));
    }
}
