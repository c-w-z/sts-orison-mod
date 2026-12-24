package orison.core.configs;

import static org.junit.Assert.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import orison.core.abstracts.AbstractOrison.UseType;
import orison.core.configs.JsonConfig.Preset;
import orison.core.configs.JsonConfigData.OrisonData;
import orison.core.configs.PresetMenu.Action;
import orison.core.configs.PresetMenu.Column;
import orison.core.configs.PresetMenu.Detail;

public class PresetMenuTest {
    private static final String ID = "orison:Test";

    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private Path file;
    private JsonConfigData classic;
    private SettingsStore store;
    private PresetMenu menu;

    @Before
    public void setUp() {
        file = folder.getRoot().toPath().resolve("settings.json");
        classic = new JsonConfigData();
        classic.orisonDataMap.put(ID, new OrisonData(new ArrayList<>(Arrays.asList(5)), UseType.INFINITE, 1, 1F));
        store = new SettingsStore(file, classic, classic);
        menu = new PresetMenu(store);
    }

    @Test
    public void builtInPresetsCannotBeOverwritten() {
        for (Preset preset : Arrays.asList(Preset.CLASSIC, Preset.BALANCED)) {
            assertNull(menu.action(preset, Column.SIDE));
            assertEquals(Detail.BUILT_IN, menu.detail(preset));
        }
    }

    @Test
    public void anEmptyCustomSlotSavesWithoutConfirmation() {
        edit(42);
        assertEquals(Detail.EMPTY, menu.detail(Preset.CUSTOM_1));
        assertEquals(Action.SAVE, menu.action(Preset.CUSTOM_1, Column.MAIN));
        assertNull(menu.action(Preset.CUSTOM_1, Column.SIDE));

        assertFalse(menu.click(Preset.CUSTOM_1, Column.MAIN));
        assertFalse(menu.isConfirming());
        assertEquals(Preset.CUSTOM_1, store.activePreset());
        assertEquals(Detail.OCCUPIED, menu.detail(Preset.CUSTOM_1));
        assertNull(menu.action(Preset.CUSTOM_1, Column.MAIN));
        assertEquals(Action.OVERWRITE, menu.action(Preset.CUSTOM_1, Column.SIDE));
    }

    @Test
    public void overwritingAnOccupiedSlotRequiresConfirmation() throws IOException {
        edit(42);
        menu.click(Preset.CUSTOM_1, Column.MAIN);
        edit(19);

        menu.click(Preset.CUSTOM_1, Column.SIDE);
        assertTrue(menu.isConfirming());
        assertEquals(Detail.CONFIRM_OVERWRITE, menu.detail(Preset.CUSTOM_1));
        assertEquals(Action.CONFIRM, menu.action(Preset.CUSTOM_1, Column.MAIN));
        assertEquals(Action.CANCEL, menu.action(Preset.CUSTOM_1, Column.SIDE));
        assertFalse(menu.isEnabled(Preset.CLASSIC));
        assertEquals(Integer.valueOf(42), savedValue());

        assertFalse(menu.click(Preset.CUSTOM_1, Column.MAIN));
        assertFalse(menu.isConfirming());
        assertEquals(Integer.valueOf(19), savedValue());
        assertEquals(Preset.CUSTOM_1, store.activePreset());
    }

    @Test
    public void theActivePresetDoesNotOfferApply() {
        assertEquals(Preset.CLASSIC, store.activePreset());
        assertNull(menu.action(Preset.CLASSIC, Column.MAIN));
        assertFalse(menu.click(Preset.CLASSIC, Column.MAIN));
        assertEquals(Action.APPLY, menu.action(Preset.BALANCED, Column.MAIN));
    }

    @Test
    public void applyingAsksForConfirmationOnlyWithUnsavedChanges() {
        assertTrue(menu.click(Preset.BALANCED, Column.MAIN));
        assertFalse(menu.isConfirming());
        assertEquals(Preset.BALANCED, store.activePreset());

        edit(42);
        assertFalse(menu.click(Preset.CLASSIC, Column.MAIN));
        assertTrue(menu.isConfirming());
        assertEquals(Detail.CONFIRM_REPLACE, menu.detail(Preset.CLASSIC));
        assertNull(store.activePreset());

        assertTrue(menu.click(Preset.CLASSIC, Column.MAIN));
        assertFalse(menu.isConfirming());
        assertEquals(Preset.CLASSIC, store.activePreset());
        assertEquals(Integer.valueOf(5), store.active().getOrisonData(ID, false).values.get(0));
    }

    @Test
    public void cancellingLeavesTheSettingsAndSlotsUnchanged() throws IOException {
        edit(42);
        menu.click(Preset.CUSTOM_1, Column.MAIN);
        edit(19);
        byte[] saved = Files.readAllBytes(file);

        menu.click(Preset.CUSTOM_1, Column.SIDE);
        assertFalse(menu.click(Preset.CUSTOM_1, Column.SIDE));
        menu.click(Preset.CLASSIC, Column.MAIN);
        assertTrue(menu.cancel());
        assertFalse(menu.cancel());

        assertFalse(menu.isConfirming());
        assertNull(store.activePreset());
        assertEquals(Integer.valueOf(19), store.active().getOrisonData(ID, false).values.get(0));
        assertEquals(Integer.valueOf(42), savedValue());
        assertArrayEquals(saved, Files.readAllBytes(file));
    }

    private void edit(int value) {
        store.edit(s -> s.getOrisonData(ID, false).values.set(0, value));
    }

    /** Reads the value in CUSTOM_1 from a copy of the settings file, so the store under test does not change. */
    private Integer savedValue() throws IOException {
        Path copy = Files.copy(file, file.resolveSibling("copy.json"), StandardCopyOption.REPLACE_EXISTING);
        SettingsStore reader = new SettingsStore(copy, classic, classic);
        assertTrue(reader.apply(Preset.CUSTOM_1));
        return reader.active().getOrisonData(ID, false).values.get(0);
    }
}
