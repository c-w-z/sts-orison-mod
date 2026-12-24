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
        JsonConfigData balanced = new JsonConfigData();
        for (AbstractOrison orison : OrisonLib.allOrisons) {
            classic.orisonDataMap.put(orison.id, orison.settings.defaults(false));
            balanced.orisonDataMap.put(orison.id, orison.settings.balancedDefaults(false));
            if (orison.hasAdv) {
                classic.advOrisonDataMap.put(orison.id, orison.settings.defaults(true));
                balanced.advOrisonDataMap.put(orison.id, orison.settings.balancedDefaults(true));
            }
        }
        store = new SettingsStore(Paths.get(SpireConfig.makeFilePath(modID, "settings", "json")), classic, balanced);
    }

    // Gameplay reads this snapshot; mutations must go through edit().
    public static JsonConfigData getConfig() {
        return store.active();
    }

    public static void edit(Consumer<JsonConfigData> change) {
        store.edit(change);
    }

    public static void editOrison(AbstractOrison orison, boolean adv, Consumer<OrisonData> change) {
        edit(config -> change.accept((adv ? config.advOrisonDataMap : config.orisonDataMap)
                .computeIfAbsent(orison.id, id -> orison.settings.defaults(adv))));
    }

    public static Preset activePreset() {
        return store.activePreset();
    }

    public static PresetMenu presetMenu() {
        return new PresetMenu(store);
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
