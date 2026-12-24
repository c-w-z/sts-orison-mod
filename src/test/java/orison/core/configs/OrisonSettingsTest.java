package orison.core.configs;

import static org.junit.Assert.*;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import orison.core.abstracts.AbstractOrison.UseType;
import orison.core.configs.JsonConfigData.OrisonData;
import orison.extensions.vanilla.orisons.common.*;
import orison.extensions.vanilla.orisons.event.Birth;
import orison.extensions.vanilla.orisons.event.LexGenis;
import orison.extensions.vanilla.orisons.event.LexVolis;
import orison.misc.ErrorOrison;

public class OrisonSettingsTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final List<OrisonSettings> ALL = Arrays.asList(
            Bastion.Config.SETTINGS, Burst.Config.SETTINGS, Computation.Config.SETTINGS, Drain.Config.SETTINGS,
            Echo.Config.SETTINGS, Finesse.Config.SETTINGS, Forging.Config.SETTINGS, Healing.Config.SETTINGS,
            Insight.Config.SETTINGS, Might.Config.SETTINGS, Mirror.Config.SETTINGS, Prepare.Config.SETTINGS,
            Resistance.Config.SETTINGS, Spike.Config.SETTINGS, Toxin.Config.SETTINGS, Vulnerable.Config.SETTINGS,
            Weakness.Config.SETTINGS, Birth.Config.SETTINGS, LexGenis.Config.SETTINGS, LexVolis.Config.SETTINGS);

    @Test
    public void readsEachFormFromDefaultsAndAfterRestart() {
        Path file = folder.getRoot().toPath().resolve("settings.json");
        JsonConfigData classic = new JsonConfigData();
        for (int i = 0; i < ALL.size(); i++) {
            String id = "orison:" + i;
            OrisonSettings settings = ALL.get(i);
            classic.orisonDataMap.put(id, settings.defaults(false));
            classic.advOrisonDataMap.put(id, settings.defaults(true));
            checkDefaults(settings, id, classic, false);
            checkDefaults(settings, id, classic, true);
        }
        SettingsStore store = new SettingsStore(file, classic, classic);
        store.edit(config -> {
            for (int i = 0; i < ALL.size(); i++) {
                String id = "orison:" + i;
                change(config.getOrisonData(id, false), false);
                change(config.getOrisonData(id, true), true);
            }
        });
        assertFalse(store.hasError());
        JsonConfigData saved = new SettingsStore(file, classic, classic).active();
        for (int i = 0; i < ALL.size(); i++) {
            String id = "orison:" + i;
            OrisonSettings settings = ALL.get(i);
            assertEquals(0.3F, settings.rarity(saved, id), 0F);
            checkSaved(settings, id, saved, false);
            checkSaved(settings, id, saved, true);
        }
    }

    private static void checkDefaults(OrisonSettings settings, String id, JsonConfigData classic, boolean adv) {
        OrisonData defaults = classic.getOrisonData(id, adv);
        JsonConfigData missing = new JsonConfigData();
        for (JsonConfigData config : Arrays.asList(missing, classic)) {
            assertEquals(defaults.rarity, settings.rarity(config, id), 0F);
            assertEquals(defaults.useType, settings.useType(config, id, adv));
            assertEquals((int) defaults.useLimit, settings.useLimit(config, id, adv));
            for (int i = 0; i < settings.values.size(); i++) {
                OrisonSettings.Value value = settings.values.get(i);
                assertEquals(adv ? value.advanced : value.normal, settings.value(config, id, adv, i));
            }
        }
    }

    private static void change(OrisonData data, boolean adv) {
        data.rarity = adv ? 1.7F : 0.3F;
        data.useType = adv ? UseType.FINITE_BATTLE : UseType.FINITE_TURN;
        data.useLimit = adv ? 4 : 3;
        for (int i = 0; i < data.values.size(); i++)
            data.values.set(i, (adv ? 8 : 6) + i);
    }

    private static void checkSaved(OrisonSettings settings, String id, JsonConfigData config, boolean adv) {
        UseType stored = adv ? UseType.FINITE_BATTLE : UseType.FINITE_TURN;
        UseType actual = settings.useType(config, id, adv);
        assertEquals(settings.showUseType() ? stored : UseType.INFINITE, actual);
        assertEquals(settings.showUseType(), settings.showUseLimit(actual));
        assertEquals(adv ? 4 : 3, settings.useLimit(config, id, adv));
        for (int i = 0; i < settings.values.size(); i++)
            assertEquals((adv ? 8 : 6) + i, settings.value(config, id, adv, i));
    }

    @Test
    public void popupKeepsNonDefaultSliderRanges() {
        assertRange(Bastion.Config.SETTINGS.values.get(0), 0, 100);
        assertRange(Echo.Config.SETTINGS.values.get(1), 0, 100);
        assertRange(Forging.Config.SETTINGS.values.get(0), 0, 20);
        assertRange(Healing.Config.SETTINGS.values.get(0), 0, 20);
        assertRange(Spike.Config.SETTINGS.values.get(0), 0, 20);
        assertRange(Spike.Config.SETTINGS.values.get(1), 0, 100);
        assertRange(Toxin.Config.SETTINGS.values.get(0), 0, 20);
        assertRange(Toxin.Config.SETTINGS.values.get(1), 0, 100);
    }

    private static void assertRange(OrisonSettings.Value value, int min, int max) {
        assertEquals(min, value.min);
        assertEquals(max, value.max);
    }

    @Test
    public void popupUsesTheSameRestrictionsAsGameplay() {
        for (OrisonSettings settings : Arrays.asList(Echo.Config.SETTINGS, Mirror.Config.SETTINGS,
                Prepare.Config.SETTINGS, Birth.Config.SETTINGS)) {
            assertFalse(settings.showUseType());
            assertFalse(settings.showUseSummary());
            assertFalse(settings.showUseLimit(UseType.FINITE_TURN));
        }
        assertTrue(Birth.Config.SETTINGS.showEvent(false));
        assertFalse(Birth.Config.SETTINGS.showEvent(true));
        assertFalse(Birth.Config.SETTINGS.showRarity(false));
        assertTrue(Echo.Config.SETTINGS.showRarity(false));
        assertFalse(Echo.Config.SETTINGS.showRarity(true));
        for (OrisonSettings settings : Arrays.asList(LexGenis.Config.SETTINGS, LexVolis.Config.SETTINGS)) {
            assertFalse(settings.showRarity(false));
            assertTrue(settings.showEvent(false));
            assertFalse(settings.showEvent(true));
            assertTrue(settings.showUseType());
            assertTrue(settings.showUseLimit(UseType.FINITE_BATTLE));
            assertFalse(settings.showUseLimit(UseType.INFINITE));
        }
    }

    @Test
    public void errorOrisonStaysDisabledEvenWithStoredSettings() {
        OrisonSettings error = ErrorOrison.Config.SETTINGS;
        JsonConfigData config = new JsonConfigData();
        config.orisonDataMap.put("error", Might.Config.SETTINGS.defaults(false));
        assertEquals(0F, error.rarity(config, "error"), 0F);
        assertEquals(-1, error.useLimit(config, "error", false));
        assertTrue(error.showUseSummary());
        assertEquals(UseType.INFINITE, error.useType(config, "error", false));
    }
}
