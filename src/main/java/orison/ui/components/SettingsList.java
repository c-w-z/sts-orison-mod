package orison.ui.components;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import orison.core.interfaces.ConfigUIElement;

/** Rows have a fixed height until the list is rebuilt. Only the list moves them. */
public class SettingsList implements ConfigUIElement {
    private static final class Row {
        final ConfigUIElement element;
        final float offset;

        Row(ConfigUIElement element, float offset) {
            this.element = element;
            this.offset = offset;
        }
    }

    private final List<Row> rows = new ArrayList<>();
    private final float gap;
    private float top;
    private float height;

    public SettingsList(float gap) {
        this.gap = gap;
    }

    public void add(ConfigUIElement row) {
        if (!rows.isEmpty())
            height += gap;
        row.setY(top - height);
        rows.add(new Row(row, height));
        height += row.getHeight();
    }

    protected void clear() {
        rows.clear();
        height = 0;
    }

    @Override
    public float getHeight() {
        return height;
    }

    public float scrollLimit(float viewport, float defaultLimit) {
        return height > viewport ? height - viewport : defaultLimit;
    }

    @Override
    public void setY(float y) {
        if (top == y)
            return;
        top = y;
        for (Row row : rows)
            row.element.setY(top - row.offset);
    }

    @Override
    public void update() {
        for (Row row : rows)
            row.element.update();
    }

    @Override
    public void render(SpriteBatch sb) {
        for (Row row : rows)
            row.element.render(sb);
    }

    public static final class Input {
        private final SettingsList list;
        private final ConfigUIElement presets;
        private final BooleanSupplier confirming;
        private final BooleanSupplier popupOpen;
        private final Runnable scroll;
        private final Runnable background;

        public Input(SettingsList list, ConfigUIElement presets, BooleanSupplier confirming,
                BooleanSupplier popupOpen, Runnable scroll, Runnable background) {
            this.list = list;
            this.presets = presets;
            this.confirming = confirming;
            this.popupOpen = popupOpen;
            this.scroll = scroll;
            this.background = background;
        }

        /** Returns false when the popup owns the back button and Escape. */
        public boolean update() {
            if (popupOpen.getAsBoolean())
                return false;
            scroll.run();
            if (confirming.getAsBoolean()) {
                presets.update();
                return true;
            }
            background.run();
            for (Row row : list.rows) {
                row.element.update();
                if (popupOpen.getAsBoolean())
                    return false;
                if (confirming.getAsBoolean())
                    break;
            }
            return true;
        }
    }
}
