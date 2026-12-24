package orison.core.configs;

import static org.junit.Assert.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.google.gson.JsonObject;

import orison.core.abstracts.AbstractOrison.UseType;
import orison.core.configs.JsonConfig.Preset;
import orison.core.configs.JsonConfigData.OrisonData;
import orison.core.configs.OrisonSettings.Uses;
import orison.core.configs.OrisonSettings.Value;

public class SettingsStoreTest {
    private static final String ID = "orison:Test";
    private static final String EVENT = "orison:Event";

    @Rule public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void everyGlobalSettingSurvivesCopySaveRestartAndPresetRestore() {
        Path file = path("settings.json");
        JsonConfigData classic = defaults();
        JsonObject expected = SettingsStore.GSON.toJsonTree(classic).getAsJsonObject();
        Set<String> keys = new HashSet<>();
        expected.entrySet().forEach(entry -> {
            if (entry.getValue().isJsonPrimitive())
                keys.add(entry.getKey());
        });
        SettingsStore store = new SettingsStore(file, classic, classic);
        store.edit(data -> {
            for (GlobalSetting setting : GlobalSetting.all()) {
                String key = setting.key();
                assertTrue(key, keys.remove(key));
                if (setting.isChance()) {
                    float value = expected.get(key).getAsFloat() == 0.37F ? 0.63F : 0.37F;
                    expected.addProperty(key, value);
                    setting.set(data, value);
                } else {
                    boolean value = !expected.get(key).getAsBoolean();
                    expected.addProperty(key, value);
                    setting.set(data, value);
                }
            }
        });
        assertTrue("Missing settings: " + keys, keys.isEmpty());
        assertEquals(expected, SettingsStore.GSON.toJsonTree(store.active().copy()));
        assertTrue(store.savePreset(Preset.CUSTOM_1));
        SettingsStore loaded = new SettingsStore(file, classic, classic);
        assertEquals(expected, SettingsStore.GSON.toJsonTree(loaded.active()));
        assertTrue(loaded.apply(Preset.CLASSIC));
        assertTrue(loaded.apply(Preset.CUSTOM_1));
        assertEquals(expected, SettingsStore.GSON.toJsonTree(loaded.active()));
    }

    @Test
    public void loadingClampsEveryChanceInActiveAndSavedSettings() {
        Path file = path("settings.json");
        JsonConfigData classic = defaults();
        SettingsStore store = new SettingsStore(file, classic, classic);
        store.edit(data -> setChances(data, -0.25F));
        assertTrue(store.savePreset(Preset.CUSTOM_1));
        store.edit(data -> setChances(data, 1.25F));
        SettingsStore loaded = new SettingsStore(file, classic, classic);
        assertChances(loaded.active(), 1F);
        assertTrue(loaded.apply(Preset.CUSTOM_1));
        assertChances(loaded.active(), 0F);

        JsonConfigData invalid = classic.copy();
        setChances(invalid, Float.NaN);
        invalid.fillDefaults(classic);
        assertEquals(SettingsStore.GSON.toJsonTree(classic), SettingsStore.GSON.toJsonTree(invalid));
    }

    private static void setChances(JsonConfigData data, float value) {
        for (GlobalSetting setting : GlobalSetting.all())
            if (setting.isChance())
                setting.set(data, value);
    }

    private static void assertChances(JsonConfigData data, float expected) {
        for (GlobalSetting setting : GlobalSetting.all())
            if (setting.isChance())
                assertEquals(setting.key(), expected, setting.chance(data), 0F);
    }

    @Test
    public void appliesCopiesAndKeepsPreferencesSeparateAcrossRestarts() throws IOException {
        Path file = path("settings.json");
        SettingsStore store = new SettingsStore(file, defaults(), defaults());
        assertFalse(store.hasError());
        assertEquals(Preset.CLASSIC, store.activePreset());
        assertEquals(1F, store.active().ELITE_DROP_ORISON_CHANCE, 0F);
        assertFalse(store.apply(Preset.CUSTOM_1));
        assertFalse(Files.exists(file));

        assertTrue(store.setBackground(3));
        assertTrue(store.apply(Preset.BALANCED));
        assertEquals(0.75F, store.active().ELITE_DROP_ORISON_CHANCE, 0F);
        store.edit(s -> {
            s.getOrisonData(ID, true).values.set(0, 42);
            s.eventEnabledMap.put(EVENT, false);
        });
        assertNull(store.activePreset());
        assertTrue(store.hasUnsavedPresetChanges());
        assertTrue(store.savePreset(Preset.CUSTOM_1));
        assertEquals(Preset.CUSTOM_1, store.activePreset());
        assertFalse(store.hasUnsavedPresetChanges());
        store.edit(s -> s.getOrisonData(ID, true).values.set(0, 19));
        assertTrue(store.hasUnsavedPresetChanges());
        assertTrue(store.apply(Preset.CUSTOM_1));
        assertEquals(Integer.valueOf(42), store.active().getOrisonData(ID, true).values.get(0));
        assertEquals(Boolean.FALSE, store.active().eventEnabledMap.get(EVENT));
        assertEquals(3, store.background());

        SettingsStore reopened = new SettingsStore(file, defaults(), defaults());
        assertEquals(Preset.CUSTOM_1, reopened.activePreset());
        assertEquals(3, reopened.background());
        assertEquals(Integer.valueOf(42), reopened.active().getOrisonData(ID, true).values.get(0));
        assertTrue(reopened.apply(Preset.BALANCED));
        assertEquals(Integer.valueOf(10), reopened.active().getOrisonData(ID, true).values.get(0));
        assertTrue(reopened.active().eventEnabledMap.getOrDefault(EVENT, true));
        assertTrue(reopened.apply(Preset.CUSTOM_1));
        assertEquals(Integer.valueOf(42), reopened.active().getOrisonData(ID, true).values.get(0));

        assertTrue(reopened.apply(Preset.BALANCED));
        assertTrue(reopened.savePreset(Preset.CUSTOM_1));
        assertEquals(Preset.CUSTOM_1, reopened.activePreset());
        SettingsStore afterOverwrite = new SettingsStore(file, defaults(), defaults());
        assertEquals(Preset.CUSTOM_1, afterOverwrite.activePreset());
        assertEquals(Integer.valueOf(10), afterOverwrite.active().getOrisonData(ID, true).values.get(0));
        assertTrue(afterOverwrite.apply(Preset.CUSTOM_1));
        assertEquals(Integer.valueOf(10), afterOverwrite.active().getOrisonData(ID, true).values.get(0));
    }

    @Test
    public void balancedOrisonValuesSurviveRestartAndANewOrisonGetsThem() {
        Path file = path("settings.json");
        OrisonSettings settings = OrisonSettings.common(1F, Uses.EDITABLE.balanced(UseType.FINITE_BATTLE, 2),
                new Value(5, 10).balanced(0, 3));
        JsonConfigData classic = defaults();
        JsonConfigData balanced = defaults();
        putNew(classic, balanced, "orison:First", settings);
        SettingsStore store = new SettingsStore(file, classic, balanced);
        assertOrison(store.active(), "orison:First", UseType.INFINITE, 5, 10);
        assertTrue(store.apply(Preset.BALANCED));
        assertOrison(store.active(), "orison:First", UseType.FINITE_BATTLE, 0, 3);

        // The player installs a mod that adds an Orison.
        putNew(classic, balanced, "orison:Second", settings);
        SettingsStore reopened = new SettingsStore(file, classic, balanced);
        assertEquals(Preset.BALANCED, reopened.activePreset());
        for (String id : Arrays.asList("orison:First", "orison:Second"))
            assertOrison(reopened.active(), id, UseType.FINITE_BATTLE, 0, 3);
        assertTrue(reopened.apply(Preset.CLASSIC));
        for (String id : Arrays.asList("orison:First", "orison:Second"))
            assertOrison(reopened.active(), id, UseType.INFINITE, 5, 10);
    }

    private static void putNew(JsonConfigData classic, JsonConfigData balanced, String id, OrisonSettings settings) {
        classic.orisonDataMap.put(id, settings.defaults(false));
        classic.advOrisonDataMap.put(id, settings.defaults(true));
        balanced.orisonDataMap.put(id, settings.balancedDefaults(false));
        balanced.advOrisonDataMap.put(id, settings.balancedDefaults(true));
    }

    private static void assertOrison(JsonConfigData config, String id, UseType type, int normal, int advanced) {
        for (boolean adv : new boolean[] { false, true }) {
            assertEquals(type, config.getOrisonData(id, adv).useType);
            assertEquals(type == UseType.INFINITE ? 1 : 2, (int) config.getOrisonData(id, adv).useLimit);
            assertEquals(Arrays.asList(adv ? advanced : normal), config.getOrisonData(id, adv).values);
        }
    }

    @Test
    public void restoringAnEventToItsDefaultDoesNotRequireConfirmation() throws IOException {
        Path file = path("settings.json");
        write("config.json", "{\"eventEnabledMap\":{\"orison:Event\":true}}");
        SettingsStore store = new SettingsStore(file, defaults(), defaults());
        assertFalse(store.hasError());
        assertFalse(store.hasUnsavedPresetChanges());
        for (Preset preset : Arrays.asList(Preset.CLASSIC, Preset.BALANCED)) {
            assertTrue(store.apply(preset));
            store.edit(s -> s.eventEnabledMap.put(EVENT, false));
            assertTrue(store.hasUnsavedPresetChanges());
            store.edit(s -> s.eventEnabledMap.put(EVENT, true));
            assertTrue(store.active().eventEnabledMap.getOrDefault(EVENT, true));
            assertFalse(store.hasUnsavedPresetChanges());
            assertFalse(new SettingsStore(file, defaults(), defaults()).hasUnsavedPresetChanges());
        }
    }

    @Test
    public void changedBuiltInPresetsKeepTheOldValuesAsCustomSettings() throws IOException {
        Path file = path("settings.json");
        for (Preset preset : Arrays.asList(Preset.CLASSIC, Preset.BALANCED)) {
            SettingsStore original = new SettingsStore(file, defaults(), defaults());
            assertTrue(original.apply(preset));
            assertEquals(preset, new SettingsStore(file, defaults(), defaults()).activePreset());

            JsonConfigData updated = defaults();
            updated.getOrisonData(ID, false).values.set(0, 8);
            SettingsStore reopened = new SettingsStore(file, updated, updated);
            assertNull(reopened.activePreset());
            assertTrue(reopened.hasUnsavedPresetChanges());
            assertEquals(Integer.valueOf(5), reopened.active().getOrisonData(ID, false).values.get(0));
            assertTrue(reopened.apply(preset));
            assertEquals(Integer.valueOf(8), reopened.active().getOrisonData(ID, false).values.get(0));
            assertEquals(preset, reopened.activePreset());
        }
    }

    @Test
    public void customSlotKeepsNondefaultRulesWhenEditingAnOrison() throws IOException {
        Path file = path("settings.json");
        JsonConfigData legacy = defaults();
        legacy.eventEnabledMap.put(EVENT, false);
        legacy.getOrisonData(ID, false).rarity = 0.6F;
        JsonObject expected = SettingsStore.GSON.toJsonTree(legacy).getAsJsonObject();
        expected.entrySet().forEach(entry -> {
            if (!entry.getValue().isJsonPrimitive())
                return;
            if (entry.getValue().getAsJsonPrimitive().isBoolean())
                expected.addProperty(entry.getKey(), !entry.getValue().getAsBoolean());
            else
                expected.addProperty(entry.getKey(), 0.37F);
        });
        write("config.json", expected.toString());
        SettingsStore store = new SettingsStore(file, defaults(), defaults());
        expected.getAsJsonObject("advOrisonDataMap").getAsJsonObject(ID).addProperty("useLimit", 3);
        store.edit(s -> s.getOrisonData(ID, true).useLimit = 3);
        assertTrue(store.savePreset(Preset.CUSTOM_2));
        assertTrue(store.apply(Preset.CLASSIC));

        SettingsStore reopened = new SettingsStore(file, defaults(), defaults());
        assertTrue(reopened.apply(Preset.CUSTOM_2));
        assertEquals(expected, SettingsStore.GSON.toJsonTree(reopened.active()));
    }

    @Test
    public void migratesTheOldUiValuesWithoutRewritingAnyLegacyFiles() throws IOException {
        String reward = "ELITE_DROP_ORISON_CHANCE=0.4\n";
        String values = "orison\\:Test_adv=12\n";
        String oldJson = "{\"CONFIG_SCREEN_BG\":2,\"ELITE_DROP_ORISON_CHANCE\":1,"
                + "\"advOrisonDataMap\":{\"orison:Test\":{\"values\":[10],\"useLimit\":4}}}";
        write("Reward.properties", reward);
        write("OrisonValues.properties", values);
        write("EventEnable.properties", "orison\\:Event=false\n");
        write("OrisonUseLimit.properties", "orison\\:Test_adv=2\n");
        write("config.json", oldJson);
        write("customConfig1.json", "{\"BOSS_DROP_ORISON_ADV_CHANCE\":0.1}");

        SettingsStore store = new SettingsStore(path("settings.json"), defaults(), defaults());
        assertFalse(store.hasError());
        assertEquals(0.4F, store.active().ELITE_DROP_ORISON_CHANCE, 0F);
        assertEquals(Integer.valueOf(12), store.active().getOrisonData(ID, true).values.get(0));
        assertEquals(Integer.valueOf(4), store.active().getOrisonData(ID, true).useLimit);
        assertEquals(Integer.valueOf(5), store.active().getOrisonData(ID, false).values.get(0));
        assertEquals(Boolean.FALSE, store.active().eventEnabledMap.get(EVENT));
        assertEquals(2, store.background());
        assertArrayEquals(reward.getBytes(StandardCharsets.UTF_8), Files.readAllBytes(path("Reward.properties")));
        assertArrayEquals(values.getBytes(StandardCharsets.UTF_8), Files.readAllBytes(path("OrisonValues.properties")));
        assertArrayEquals(oldJson.getBytes(StandardCharsets.UTF_8), Files.readAllBytes(path("config.json")));

        SettingsStore reopened = new SettingsStore(path("settings.json"), defaults(), defaults());
        assertEquals(0.4F, reopened.active().ELITE_DROP_ORISON_CHANCE, 0F);
        assertTrue(reopened.apply(Preset.CUSTOM_2));
        assertEquals(0.1F, reopened.active().BOSS_DROP_ORISON_ADV_CHANCE, 0F);
    }

    @Test
    public void upgradesPropertiesOnlyAndFillsNewOrisonDefaults() throws IOException {
        write("Orison.properties", "CAN_ATTACH_ON_STATUS=true\n");
        write("OrisonUseType.properties", "orison\\:Test=FINITE_TURN\n");
        write("OrisonRarity.properties", "orison\\:Test=0.6\n");
        write("Preference.properties", "CONFIG_SCREEN_BG=4\n");

        Path file = path("settings.json");
        SettingsStore store = new SettingsStore(file, defaults(), defaults());
        assertFalse(store.hasError());
        assertTrue(store.active().CAN_ATTACH_ON_STATUS);
        assertEquals(UseType.FINITE_TURN, store.active().getOrisonData(ID, false).useType);
        assertEquals(0.6F, store.active().getOrisonData(ID, true).rarity, 0F);
        assertEquals(4, store.background());
        assertTrue(store.savePreset(Preset.CUSTOM_1));

        JsonConfigData expanded = defaults();
        expanded.orisonDataMap.put("orison:New", new OrisonData(Arrays.asList(7), UseType.INFINITE, 1, 1F));
        SettingsStore reopened = new SettingsStore(file, expanded, expanded);
        assertTrue(reopened.apply(Preset.CUSTOM_1));
        assertEquals(Integer.valueOf(7), reopened.active().getOrisonData("orison:New", false).values.get(0));
        assertEquals(UseType.FINITE_TURN, reopened.active().getOrisonData(ID, false).useType);
    }

    @Test
    public void doesNotOverwriteMalformedOrNewerSettings() throws IOException {
        for (String text : Arrays.asList("{", "{\"schemaVersion\":99,\"active\":{}}")) {
            write("settings.json", text);
            SettingsStore store = new SettingsStore(path("settings.json"), defaults(), defaults());
            assertTrue(store.hasError());
            assertEquals("settings.json", store.unreadableFile());
            assertFalse(store.apply(Preset.BALANCED));
            assertEquals(Preset.CLASSIC, store.activePreset());
            assertArrayEquals(text.getBytes(StandardCharsets.UTF_8), Files.readAllBytes(path("settings.json")));
        }
    }

    @Test
    public void namesTheUnreadableLegacyFileAndDoesNotCommitAPartialImport() throws IOException {
        for (String name : Arrays.asList("config.json", "customConfig1.json", "Reward.properties", "OrisonUseLimit.properties")) {
            String bad = name.endsWith(".json") ? "{" : name.equals("Reward.properties")
                    ? "ELITE_DROP_ORISON_CHANCE=bad" : "orison\\:Test=bad";
            write(name, bad);
            SettingsStore store = new SettingsStore(path("settings.json"), defaults(), defaults());
            assertEquals(name, store.unreadableFile());
            assertFalse(store.savePreset(Preset.CUSTOM_1));
            assertFalse(Files.exists(path("settings.json")));
            assertArrayEquals(bad.getBytes(StandardCharsets.UTF_8), Files.readAllBytes(path(name)));
            write(name, name.endsWith(".json") ? "{}" : "");
        }
    }

    @Test
    public void failedSaveLeavesBothActiveAndPersistedSettingsUnchanged() throws IOException {
        Path file = path("settings.json");
        SettingsStore store = new SettingsStore(file, defaults(), defaults());
        assertTrue(store.apply(Preset.BALANCED));
        byte[] previous = Files.readAllBytes(file);
        Files.createDirectory(path("settings.json.tmp"));

        assertFalse(store.apply(Preset.CLASSIC));
        assertTrue(store.hasError());
        assertNull(store.unreadableFile());
        assertEquals(Preset.BALANCED, store.activePreset());
        assertFalse(store.savePreset(Preset.CUSTOM_1));
        assertEquals(Preset.BALANCED, store.activePreset());
        assertFalse(store.hasPreset(Preset.CUSTOM_1));
        assertArrayEquals(previous, Files.readAllBytes(file));
    }

    private Path path(String name) {
        return folder.getRoot().toPath().resolve(name);
    }

    private void write(String name, String content) throws IOException {
        Files.write(path(name), content.getBytes(StandardCharsets.UTF_8));
    }

    private static JsonConfigData defaults() {
        JsonConfigData first = new JsonConfigData();
        first.orisonDataMap.put(ID, new OrisonData(new ArrayList<>(Arrays.asList(5)), UseType.INFINITE, 1, 1F));
        first.advOrisonDataMap.put(ID, new OrisonData(new ArrayList<>(Arrays.asList(10)), UseType.INFINITE, 1, 1F));
        return first;
    }
}
