package orison.core.configs;

import static orison.core.OrisonMod.modID;

import java.nio.file.Paths;
import java.util.function.Consumer;

import com.evacipated.cardcrawl.modthespire.lib.SpireConfig;

import orison.core.abstracts.AbstractOrison;
import orison.core.configs.JsonConfigData.OrisonData;
import orison.core.libs.OrisonLib;

public final class JsonConfig {
    public enum Preset {
        CLASSIC(-1), BALANCED(-1), CUSTOM_1(0), CUSTOM_2(1);

        final int slot;

        Preset(int slot) {
            this.slot = slot;
        }
    }

    private static SettingsStore store;

    private JsonConfig() {}

    public static void initialize() {
        JsonConfigData classic = new JsonConfigData();
        for (AbstractOrison orison : OrisonLib.allOrisons) {
            classic.orisonDataMap.put(orison.id, orison.getDefaultSettings());
            if (orison.hasAdv)
                classic.advOrisonDataMap.put(orison.id, orison.newInstance(true).getDefaultSettings());
        }
        store = new SettingsStore(Paths.get(SpireConfig.makeFilePath(modID, "settings", "json")), classic);
    }

    // Gameplay reads this snapshot; mutations must go through edit().
    public static JsonConfigData getConfig() {
        return store.active();
    }

    public static OrisonData getOrisonData(AbstractOrison orison) {
        OrisonData data = getConfig().getOrisonData(orison.id, orison.adv);
        return data == null ? orison.getDefaultSettings() : data;
    }

    public static void edit(Consumer<JsonConfigData> change) {
        store.edit(change);
    }

    public static void editOrison(AbstractOrison orison, Consumer<OrisonData> change) {
        edit(config -> change.accept((orison.adv ? config.advOrisonDataMap : config.orisonDataMap)
                .computeIfAbsent(orison.id, id -> orison.getDefaultSettings())));
    }

    public static Preset activePreset() {
        return store.activePreset();
    }

    public static boolean hasPreset(Preset preset) {
        return store.hasPreset(preset);
    }

    public static boolean hasUnsavedPresetChanges() {
        return store.hasUnsavedPresetChanges();
    }

    public static boolean applyPreset(Preset preset) {
        return store.apply(preset);
    }

    public static boolean savePreset(Preset preset) {
        return store.savePreset(preset);
    }

    public static int background() {
        return store.background();
    }

    public static boolean setBackground(int background) {
        return store.setBackground(background);
    }

    public static int revision() {
        return store.revision();
    }

    public static boolean hasError() {
        return store.hasError();
    }

    public static String unreadableFile() {
        return store.unreadableFile();
    }
}
