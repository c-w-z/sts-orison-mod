package orison.core.configs;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import orison.core.abstracts.AbstractOrison.UseType;

public class JsonConfigData {

    @GlobalSetting.Definition(order = 10)
    public boolean CAN_ATTACH_ON_UNPLAYABLE_CARD = false;
    @GlobalSetting.Definition(order = 20)
    public boolean CAN_ATTACH_ON_STATUS = false;
    @GlobalSetting.Definition(order = 30)
    public boolean CAN_ATTACH_ON_CURSE = false;
    @GlobalSetting.Definition(order = 40)
    public boolean CAN_ATTACH_ON_COLORLESS = true;

    @GlobalSetting.Definition(order = 50, balanced = 0.15F)
    public float MONSTER_DROP_ORISON_CHANCE = 0.25F;
    @GlobalSetting.Definition(order = 60)
    public float MONSTER_DROP_ORISON_ADV_CHANCE = 0F;
    @GlobalSetting.Definition(order = 70)
    public boolean MONSTER_DROP_ORISON_LINKED = true;

    @GlobalSetting.Definition(order = 80, balanced = 0.75F)
    public float ELITE_DROP_ORISON_CHANCE = 1F;
    @GlobalSetting.Definition(order = 90, balanced = 0.25F)
    public float ELITE_DROP_ORISON_ADV_CHANCE = 0.5F;
    @GlobalSetting.Definition(order = 100)
    public boolean ELITE_DROP_ORISON_LINKED = true;

    @GlobalSetting.Definition(order = 110)
    public float BOSS_DROP_ORISON_CHANCE = 1F;
    @GlobalSetting.Definition(order = 120, balanced = 0.50F)
    public float BOSS_DROP_ORISON_ADV_CHANCE = 1F;
    @GlobalSetting.Definition(order = 130)
    public boolean BOSS_DROP_ORISON_LINKED = false;

    @GlobalSetting.Definition(order = 140, balanced = 0.75F)
    public float TREASURE_DROP_ORISON_CHANCE = 1F;
    @GlobalSetting.Definition(order = 150, balanced = 0.15F)
    public float TREASURE_DROP_ORISON_ADV_CHANCE = 0.25F;

    public Map<String, Boolean> eventEnabledMap = new HashMap<>();

    public Map<String, OrisonData> orisonDataMap = new HashMap<>();
    public Map<String, OrisonData> advOrisonDataMap = new HashMap<>();

    public OrisonData getOrisonData(String id, boolean adv) {
        return adv ? advOrisonDataMap.get(id) : orisonDataMap.get(id);
    }

    public static class OrisonData {
        public List<Integer> values;
        public UseType useType;
        public Integer useLimit;
        public Float rarity;

        public OrisonData(List<Integer> values, UseType useType, Integer useLimit, Float rarity) {
            this.values = values;
            this.useType = useType;
            this.useLimit = useLimit;
            this.rarity = rarity;
        }

        private OrisonData copy() {
            return new OrisonData(values == null ? null : new ArrayList<>(values), useType, useLimit, rarity);
        }
    }

    public JsonConfigData copy() {
        JsonConfigData newConfig = new JsonConfigData();
        for (GlobalSetting setting : GlobalSetting.all())
            setting.copy(this, newConfig);

        newConfig.eventEnabledMap = new HashMap<>(this.eventEnabledMap);

        newConfig.orisonDataMap = copy(this.orisonDataMap);
        newConfig.advOrisonDataMap = copy(this.advOrisonDataMap);

        return newConfig;
    }

    private static Map<String, OrisonData> copy(Map<String, OrisonData> original) {
        Map<String, OrisonData> copy = new HashMap<>();
        original.forEach((id, data) -> copy.put(id, data.copy()));
        return copy;
    }

    void normalizeEvents() {
        if (eventEnabledMap == null)
            eventEnabledMap = new HashMap<>();
        else
            eventEnabledMap.values().removeIf(value -> !Boolean.FALSE.equals(value));
    }

    void fillDefaults(JsonConfigData defaults) {
        orisonDataMap = fillDefaults(orisonDataMap, defaults.orisonDataMap);
        advOrisonDataMap = fillDefaults(advOrisonDataMap, defaults.advOrisonDataMap);
        normalizeEvents();

        for (GlobalSetting setting : GlobalSetting.all())
            setting.normalize(this, defaults);
    }

    private static Map<String, OrisonData> fillDefaults(Map<String, OrisonData> values, Map<String, OrisonData> defaults) {
        Map<String, OrisonData> result = values == null ? new HashMap<>() : values;
        result.values().removeIf(value -> value == null);
        defaults.forEach((id, base) -> {
            OrisonData data = result.get(id);
            if (data == null) {
                result.put(id, base.copy());
                return;
            }
            if (data.values == null || data.values.size() != base.values.size() || data.values.contains(null))
                data.values = new ArrayList<>(base.values);
            if (data.useType == null)
                data.useType = base.useType;
            if (data.useLimit == null || data.useLimit < 0)
                data.useLimit = base.useLimit;
            if (data.rarity == null || !Float.isFinite(data.rarity) || data.rarity < 0)
                data.rarity = base.rarity;
        });
        return result;
    }
}
