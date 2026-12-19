package orison.core.configs;

import orison.core.configs.JsonConfig.Preset;

/**
 * Decides which buttons each preset row offers and what a click on them does. A click that replaces unsaved settings
 * or overwrites a custom slot asks for confirmation first, in the row of that preset.
 */
public final class PresetMenu {
    /** The two button positions in a preset row. */
    public enum Column {
        MAIN, SIDE
    }

    public enum Action {
        APPLY, SAVE, OVERWRITE, CONFIRM, CANCEL
    }

    public enum Detail {
        BUILT_IN, EMPTY, OCCUPIED, CONFIRM_REPLACE, CONFIRM_OVERWRITE
    }

    private final SettingsStore store;
    private Preset pending;
    private boolean overwrite;

    PresetMenu(SettingsStore store) {
        this.store = store;
    }

    /**
     * Returns the button at the column of the row, or null if the row has no button there. The main column is null
     * only when the preset is in use.
     */
    public Action action(Preset preset, Column column) {
        if (pending == preset)
            return column == Column.MAIN ? Action.CONFIRM : Action.CANCEL;
        boolean occupied = store.hasPreset(preset);
        if (column == Column.SIDE)
            return preset.slot >= 0 && occupied ? Action.OVERWRITE : null;
        if (!occupied)
            return Action.SAVE;
        return store.activePreset() == preset ? null : Action.APPLY;
    }

    /** Returns false for the rows that wait while a different row asks for confirmation. */
    public boolean isEnabled(Preset preset) {
        return pending == null || pending == preset;
    }

    public Detail detail(Preset preset) {
        if (pending == preset)
            return overwrite ? Detail.CONFIRM_OVERWRITE : Detail.CONFIRM_REPLACE;
        if (preset.slot < 0)
            return Detail.BUILT_IN;
        return store.hasPreset(preset) ? Detail.OCCUPIED : Detail.EMPTY;
    }

    /**
     * Does the action of the button at the column of the row. Does nothing if the row has no enabled button there.
     *
     * @return true if the active settings changed to a preset
     */
    public boolean click(Preset preset, Column column) {
        Action action = isEnabled(preset) ? action(preset, column) : null;
        if (action == null)
            return false;
        switch (action) {
            case APPLY:
                if (!store.hasUnsavedPresetChanges())
                    return store.apply(preset);
                ask(preset, false);
                return false;
            case SAVE:
                store.savePreset(preset);
                return false;
            case OVERWRITE:
                ask(preset, true);
                return false;
            case CONFIRM:
                boolean save = overwrite;
                cancel();
                if (!save)
                    return store.apply(preset);
                store.savePreset(preset);
                return false;
            case CANCEL:
                cancel();
                return false;
            default:
                throw new AssertionError(action);
        }
    }

    public boolean isConfirming() {
        return pending != null;
    }

    /** Closes the confirmation without changes. Returns false if no confirmation was open. */
    public boolean cancel() {
        if (pending == null)
            return false;
        pending = null;
        return true;
    }

    private void ask(Preset preset, boolean overwrite) {
        pending = preset;
        this.overwrite = overwrite;
    }
}
