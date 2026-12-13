package orison.core.configs;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import orison.core.abstracts.AbstractOrison.UseType;
import orison.core.configs.JsonConfigData.OrisonData;
import orison.core.configs.SettingsStore.Snapshot;
import orison.utils.GeneralUtils;

final class OrisonConfig {
    private OrisonConfig() {}

    static Snapshot readLegacy(Path file, JsonConfigData classic) throws IOException {
        JsonObject oldJson = readJson(file, "config");
        JsonObject activeJson = oldJson == null ? new JsonObject() : oldJson;
        Properties attachment = readProperties(file, "Orison");
        Properties reward = readProperties(file, "Reward");
        Properties events = readProperties(file, "EventEnable");
        Properties values = readProperties(file, "OrisonValues");
        Properties types = readProperties(file, "OrisonUseType");
        Properties limits = readProperties(file, "OrisonUseLimit");
        Properties rarity = readProperties(file, "OrisonRarity");
        Properties preferences = readProperties(file, "Preference");
        JsonObject defaults = SettingsStore.GSON.toJsonTree(new JsonConfigData()).getAsJsonObject();
        defaults.entrySet().forEach(entry -> {
            JsonElement model = entry.getValue();
            if (!model.isJsonPrimitive())
                return;
            String key = entry.getKey();
            String raw = (key.startsWith("CAN_ATTACH_") ? attachment : reward).getProperty(key);
            if (raw != null) {
                if (model.getAsJsonPrimitive().isBoolean())
                    activeJson.addProperty(key, parseBoolean(raw));
                else
                    activeJson.addProperty(key, Float.parseFloat(raw));
            }
        });

        JsonConfigData active = SettingsStore.GSON.fromJson(activeJson, JsonConfigData.class);
        if (active.eventEnabledMap == null)
            active.eventEnabledMap = new HashMap<>();
        if (active.orisonDataMap == null)
            active.orisonDataMap = new HashMap<>();
        if (active.advOrisonDataMap == null)
            active.advOrisonDataMap = new HashMap<>();
        events.stringPropertyNames().forEach(id -> active.eventEnabledMap.put(id, parseBoolean(events.getProperty(id))));
        values.stringPropertyNames().forEach(id -> legacyOrison(active, id).values = GeneralUtils.stringToIntList(values.getProperty(id)));
        types.stringPropertyNames().forEach(id -> {
            OrisonData data = legacyOrison(active, id);
            if (data.useType == null)
                data.useType = UseType.valueOf(types.getProperty(id));
        });
        limits.stringPropertyNames().forEach(id -> {
            OrisonData data = legacyOrison(active, id);
            if (data.useLimit == null)
                data.useLimit = Integer.valueOf(limits.getProperty(id));
        });
        rarity.stringPropertyNames().forEach(id -> {
            OrisonData data = legacyOrison(active, id);
            if (data.rarity == null)
                data.rarity = Float.parseFloat(rarity.getProperty(id));
            if (classic.advOrisonDataMap.containsKey(id)) {
                OrisonData advanced = legacyOrison(active, id + "_adv");
                if (advanced.rarity == null)
                    advanced.rarity = data.rarity;
            }
        });

        JsonConfigData[] slots = new JsonConfigData[2];
        for (int i = 0; i < slots.length; i++) {
            JsonObject saved = readJson(file, "customConfig" + i);
            if (saved != null)
                slots[i] = SettingsStore.GSON.fromJson(saved, JsonConfigData.class);
        }
        JsonElement legacyBackground = activeJson.get("CONFIG_SCREEN_BG");
        int background = legacyBackground != null && legacyBackground.isJsonPrimitive()
                ? legacyBackground.getAsInt()
                : Integer.parseInt(preferences.getProperty("CONFIG_SCREEN_BG", "0"));
        if (activeJson.entrySet().isEmpty() && events.isEmpty() && values.isEmpty() && types.isEmpty()
                && limits.isEmpty() && rarity.isEmpty() && slots[0] == null && slots[1] == null && background == 0)
            return null;
        return new Snapshot(active, null, slots, background);
    }

    private static OrisonData legacyOrison(JsonConfigData config, String legacyId) {
        boolean advanced = legacyId.endsWith("_adv");
        String id = advanced ? legacyId.substring(0, legacyId.length() - 4) : legacyId;
        Map<String, OrisonData> orisons = advanced ? config.advOrisonDataMap : config.orisonDataMap;
        return orisons.computeIfAbsent(id, key -> new OrisonData(null, null, null, null));
    }

    private static boolean parseBoolean(String raw) {
        if ("true".equalsIgnoreCase(raw))
            return true;
        if ("false".equalsIgnoreCase(raw))
            return false;
        throw new IllegalArgumentException("Invalid legacy boolean setting");
    }

    private static Properties readProperties(Path file, String name) throws IOException {
        Properties values = new Properties();
        try (InputStream input = Files.newInputStream(file.resolveSibling(name + ".properties"))) {
            values.load(input);
        } catch (NoSuchFileException ignored) {
            // This settings group was never saved.
        }
        return values;
    }

    private static JsonObject readJson(Path file, String name) throws IOException {
        try (Reader reader = Files.newBufferedReader(file.resolveSibling(name + ".json"), StandardCharsets.UTF_8)) {
            return SettingsStore.GSON.fromJson(reader, JsonObject.class);
        } catch (NoSuchFileException ignored) {
            return null;
        }
    }
}
