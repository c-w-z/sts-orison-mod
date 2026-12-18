package orison.core.configs;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import orison.core.abstracts.AbstractOrison.UseType;

public class JsonConfigData {

    public boolean CAN_ATTACH_ON_UNPLAYABLE_CARD = false;
    public boolean CAN_ATTACH_ON_STATUS = false;
    public boolean CAN_ATTACH_ON_CURSE = false;
    public boolean CAN_ATTACH_ON_COLORLESS = true;

    public float MONSTER_DROP_ORISON_CHANCE = 0.25F;
    public float MONSTER_DROP_ORISON_ADV_CHANCE = 0F;
    public boolean MONSTER_DROP_ORISON_LINKED = true;

    public float ELITE_DROP_ORISON_CHANCE = 1F;
    public float ELITE_DROP_ORISON_ADV_CHANCE = 0.5F;
    public boolean ELITE_DROP_ORISON_LINKED = true;

    public float BOSS_DROP_ORISON_CHANCE = 1F;
    public float BOSS_DROP_ORISON_ADV_CHANCE = 1F;
    public boolean BOSS_DROP_ORISON_LINKED = false;

    public float TREASURE_DROP_ORISON_CHANCE = 1F;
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
        newConfig.CAN_ATTACH_ON_UNPLAYABLE_CARD = CAN_ATTACH_ON_UNPLAYABLE_CARD;
        newConfig.CAN_ATTACH_ON_STATUS = CAN_ATTACH_ON_STATUS;
        newConfig.CAN_ATTACH_ON_CURSE = CAN_ATTACH_ON_CURSE;
        newConfig.CAN_ATTACH_ON_COLORLESS = CAN_ATTACH_ON_COLORLESS;

        newConfig.MONSTER_DROP_ORISON_CHANCE = MONSTER_DROP_ORISON_CHANCE;
        newConfig.MONSTER_DROP_ORISON_ADV_CHANCE = MONSTER_DROP_ORISON_ADV_CHANCE;
        newConfig.MONSTER_DROP_ORISON_LINKED = MONSTER_DROP_ORISON_LINKED;

        newConfig.ELITE_DROP_ORISON_CHANCE = ELITE_DROP_ORISON_CHANCE;
        newConfig.ELITE_DROP_ORISON_ADV_CHANCE = ELITE_DROP_ORISON_ADV_CHANCE;
        newConfig.ELITE_DROP_ORISON_LINKED = ELITE_DROP_ORISON_LINKED;

        newConfig.BOSS_DROP_ORISON_CHANCE = BOSS_DROP_ORISON_CHANCE;
        newConfig.BOSS_DROP_ORISON_ADV_CHANCE = BOSS_DROP_ORISON_ADV_CHANCE;
        newConfig.BOSS_DROP_ORISON_LINKED = BOSS_DROP_ORISON_LINKED;

        newConfig.TREASURE_DROP_ORISON_CHANCE = TREASURE_DROP_ORISON_CHANCE;
        newConfig.TREASURE_DROP_ORISON_ADV_CHANCE = TREASURE_DROP_ORISON_ADV_CHANCE;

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

        MONSTER_DROP_ORISON_CHANCE = chance(MONSTER_DROP_ORISON_CHANCE, defaults.MONSTER_DROP_ORISON_CHANCE);
        MONSTER_DROP_ORISON_ADV_CHANCE = chance(MONSTER_DROP_ORISON_ADV_CHANCE, defaults.MONSTER_DROP_ORISON_ADV_CHANCE);
        ELITE_DROP_ORISON_CHANCE = chance(ELITE_DROP_ORISON_CHANCE, defaults.ELITE_DROP_ORISON_CHANCE);
        ELITE_DROP_ORISON_ADV_CHANCE = chance(ELITE_DROP_ORISON_ADV_CHANCE, defaults.ELITE_DROP_ORISON_ADV_CHANCE);
        BOSS_DROP_ORISON_CHANCE = chance(BOSS_DROP_ORISON_CHANCE, defaults.BOSS_DROP_ORISON_CHANCE);
        BOSS_DROP_ORISON_ADV_CHANCE = chance(BOSS_DROP_ORISON_ADV_CHANCE, defaults.BOSS_DROP_ORISON_ADV_CHANCE);
        TREASURE_DROP_ORISON_CHANCE = chance(TREASURE_DROP_ORISON_CHANCE, defaults.TREASURE_DROP_ORISON_CHANCE);
        TREASURE_DROP_ORISON_ADV_CHANCE = chance(TREASURE_DROP_ORISON_ADV_CHANCE, defaults.TREASURE_DROP_ORISON_ADV_CHANCE);
    }

    private static float chance(float value, float fallback) {
        return Float.isFinite(value) ? Math.max(0F, Math.min(1F, value)) : fallback;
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
