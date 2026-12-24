package orison.core.configs;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Consumer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import orison.core.configs.JsonConfig.Preset;

final class SettingsStore {
    static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Logger logger = LogManager.getLogger(SettingsStore.class);
    private static final int SCHEMA_VERSION = 1;

    private final Path file;
    private final JsonConfigData classic;
    private final JsonConfigData balanced;
    private Snapshot state;
    private String unreadableFile;
    private boolean saveFailed;
    private int revision;

    /** @param balanced the Balanced values of the Orisons. This constructor sets its Balanced global settings. */
    SettingsStore(Path file, JsonConfigData classic, JsonConfigData balanced) {
        this.file = file;
        this.classic = classic;
        this.balanced = balanced.copy();
        for (GlobalSetting setting : GlobalSetting.all())
            setting.applyBalanced(this.balanced);
        state = new Snapshot(classic.copy(), Preset.CLASSIC, new JsonConfigData[2], 0);

        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            Snapshot loaded = GSON.fromJson(reader, Snapshot.class);
            if (loaded == null || loaded.schemaVersion != SCHEMA_VERSION || loaded.active == null)
                throw new JsonParseException("Missing settings or unsupported schema version");
            fillDefaults(loaded);
            Preset preset = loaded.activePreset;
            if ((preset == Preset.CLASSIC || preset == Preset.BALANCED)
                    && !GSON.toJsonTree(loaded.active).equals(GSON.toJsonTree(getPreset(preset))))
                loaded.activePreset = null;
            state = loaded;
        } catch (NoSuchFileException e) {
            LegacySettings legacy = new LegacySettings(file.getParent());
            try {
                Snapshot migrated = legacy.read(classic);
                if (migrated != null) {
                    fillDefaults(migrated);
                    state = migrated;
                    save(migrated);
                }
            } catch (IOException | JsonParseException | IllegalArgumentException ex) {
                failRead(legacy.source(), ex);
            }
        } catch (IOException | JsonParseException e) {
            failRead(file, e);
        }
    }

    private void failRead(Path source, Exception error) {
        unreadableFile = source.getFileName().toString();
        logger.error("Cannot read Orison settings from " + source, error);
    }

    private void fillDefaults(Snapshot snapshot) {
        // An Orison that the file does not have, for example from a new mod, gets the values of the preset in use.
        snapshot.active.fillDefaults(snapshot.activePreset == Preset.BALANCED ? balanced : classic);
        if (snapshot.customSlots == null)
            snapshot.customSlots = new JsonConfigData[2];
        else if (snapshot.customSlots.length != 2)
            throw new JsonParseException("Expected two custom preset slots");
        for (JsonConfigData slot : snapshot.customSlots)
            if (slot != null)
                slot.fillDefaults(classic);
    }

    JsonConfigData active() {
        return state.active;
    }

    Preset activePreset() {
        return state.activePreset;
    }

    int background() {
        return state.background;
    }

    int revision() {
        return revision;
    }

    boolean hasError() {
        return unreadableFile != null || saveFailed;
    }

    String unreadableFile() {
        return unreadableFile;
    }

    boolean hasPreset(Preset preset) {
        return getPreset(preset) != null;
    }

    boolean hasUnsavedPresetChanges() {
        if (state.activePreset != null)
            return false;
        Object active = GSON.toJsonTree(state.active);
        for (Preset preset : Preset.values()) {
            JsonConfigData saved = getPreset(preset);
            if (saved != null && active.equals(GSON.toJsonTree(saved)))
                return false;
        }
        return true;
    }

    private JsonConfigData getPreset(Preset preset) {
        switch (preset) {
            case CLASSIC:
                return classic;
            case BALANCED:
                return balanced;
            default:
                return state.customSlots[preset.slot];
        }
    }

    void edit(Consumer<JsonConfigData> change) {
        JsonConfigData next = state.active.copy();
        change.accept(next);
        next.normalizeEvents();
        save(new Snapshot(next, null, state.customSlots, state.background));
    }

    boolean apply(Preset preset) {
        JsonConfigData value = getPreset(preset);
        return value != null && save(new Snapshot(value.copy(), preset, state.customSlots, state.background));
    }

    boolean savePreset(Preset preset) {
        JsonConfigData[] slots = state.customSlots.clone();
        slots[preset.slot] = state.active.copy();
        return save(new Snapshot(state.active, preset, slots, state.background));
    }

    boolean setBackground(int background) {
        return background == state.background || save(new Snapshot(state.active, state.activePreset, state.customSlots, background));
    }

    private boolean save(Snapshot next) {
        revision++;
        if (unreadableFile != null)
            return false;
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                GSON.toJson(next, writer);
            }
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            state = next;
            saveFailed = false;
            return true;
        } catch (IOException | JsonParseException e) {
            logger.error("Cannot save Orison settings; the previous settings are unchanged", e);
            saveFailed = true;
            return false;
        }
    }

    static final class Snapshot {
        private final int schemaVersion;
        private final JsonConfigData active;
        private Preset activePreset;
        private JsonConfigData[] customSlots;
        private final int background;

        Snapshot(JsonConfigData active, Preset activePreset, JsonConfigData[] customSlots, int background) {
            this.schemaVersion = SCHEMA_VERSION;
            this.active = active;
            this.activePreset = activePreset;
            this.customSlots = customSlots;
            this.background = background;
        }
    }
}
