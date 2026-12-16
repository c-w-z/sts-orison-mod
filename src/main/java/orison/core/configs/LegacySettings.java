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

final class LegacySettings {
    private final Path directory;
    private Path source;

    LegacySettings(Path directory) {
        this.directory = directory;
    }

    Path source() {
        return source;
    }

    // Prefer the file that the legacy controls wrote: JSON for use type, limit, rarity and background, properties for other settings.
    Snapshot read(JsonConfigData classic) throws IOException {
        JsonObject activeJson = readJson("config");
        if (activeJson == null)
            activeJson = new JsonObject();
        JsonElement legacyBackground = activeJson.get("CONFIG_SCREEN_BG");
        int background = legacyBackground != null && legacyBackground.isJsonPrimitive()
                ? legacyBackground.getAsInt()
                : Integer.parseInt(readProperties("Preference").getProperty("CONFIG_SCREEN_BG", "0"));

        JsonObject defaults = SettingsStore.GSON.toJsonTree(new JsonConfigData()).getAsJsonObject();
        readRules("Orison", defaults, activeJson);
        readRules("Reward", defaults, activeJson);
        source = directory.resolve("config.json");
        JsonConfigData active = SettingsStore.GSON.fromJson(activeJson, JsonConfigData.class);
        if (active.eventEnabledMap == null)
            active.eventEnabledMap = new HashMap<>();
        if (active.orisonDataMap == null)
            active.orisonDataMap = new HashMap<>();
        if (active.advOrisonDataMap == null)
            active.advOrisonDataMap = new HashMap<>();
        Properties events = readProperties("EventEnable");
        events.stringPropertyNames().forEach(id -> active.eventEnabledMap.put(id, parseBoolean(events.getProperty(id))));
        Properties values = readProperties("OrisonValues");
        values.stringPropertyNames().forEach(id -> legacyOrison(active, id).values = GeneralUtils.stringToIntList(values.getProperty(id)));
        Properties types = readProperties("OrisonUseType");
        types.stringPropertyNames().forEach(id -> {
            OrisonData data = legacyOrison(active, id);
            if (data.useType == null)
                data.useType = UseType.valueOf(types.getProperty(id));
        });
        Properties limits = readProperties("OrisonUseLimit");
        limits.stringPropertyNames().forEach(id -> {
            OrisonData data = legacyOrison(active, id);
            if (data.useLimit == null)
                data.useLimit = Integer.valueOf(limits.getProperty(id));
        });
        Properties rarity = readProperties("OrisonRarity");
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
            JsonObject saved = readJson("customConfig" + i);
            if (saved != null)
                slots[i] = SettingsStore.GSON.fromJson(saved, JsonConfigData.class);
        }
        if (activeJson.entrySet().isEmpty() && events.isEmpty() && values.isEmpty() && types.isEmpty()
                && limits.isEmpty() && rarity.isEmpty() && slots[0] == null && slots[1] == null && background == 0)
            return null;
        return new Snapshot(active, null, slots, background);
    }

    private void readRules(String group, JsonObject defaults, JsonObject active) throws IOException {
        Properties rules = readProperties(group);
        for (String key : rules.stringPropertyNames()) {
            JsonElement model = defaults.get(key);
            if (model == null || !model.isJsonPrimitive() || key.startsWith("CAN_ATTACH_") != group.equals("Orison"))
                continue;
            String raw = rules.getProperty(key);
            if (model.getAsJsonPrimitive().isBoolean())
                active.addProperty(key, parseBoolean(raw));
            else
                active.addProperty(key, Float.parseFloat(raw));
        }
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

    private Properties readProperties(String name) throws IOException {
        source = directory.resolve(name + ".properties");
        Properties values = new Properties();
        try (InputStream input = Files.newInputStream(source)) {
            values.load(input);
        } catch (NoSuchFileException ignored) {
            // This settings group was never saved.
        }
        return values;
    }

    private JsonObject readJson(String name) throws IOException {
        source = directory.resolve(name + ".json");
        try (Reader reader = Files.newBufferedReader(source, StandardCharsets.UTF_8)) {
            return SettingsStore.GSON.fromJson(reader, JsonObject.class);
        } catch (NoSuchFileException ignored) {
            return null;
        }
    }
}
