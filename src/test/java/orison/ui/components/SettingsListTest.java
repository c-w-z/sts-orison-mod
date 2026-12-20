package orison.ui.components;

import static org.junit.Assert.*;

import org.junit.Test;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import orison.core.interfaces.ConfigUIElement;

public class SettingsListTest {
    private static final class Row implements ConfigUIElement {
        final float height;
        float y;
        int updates;
        Runnable click;

        Row(float height) {
            this.height = height;
        }

        @Override
        public float getHeight() {
            return height;
        }

        @Override
        public void setY(float y) {
            this.y = y;
        }

        @Override
        public void update() {
            updates++;
            if (click != null)
                click.run();
        }

        @Override
        public void render(SpriteBatch sb) {
            throw new AssertionError("Layout and input must not render the row");
        }
    }

    private final SettingsList screen = new SettingsList(10);
    private final Row presets = new Row(60);
    private final Row icons = new Row(40);
    private final Row global = new Row(30);
    private boolean popupOpen;
    private boolean confirming;
    private int scrolls;
    private int backgrounds;
    private final SettingsList.Input input = new SettingsList.Input(screen, presets, () -> confirming,
            () -> popupOpen, () -> scrolls++, () -> backgrounds++);

    @Test
    public void nestedRowsKeepTheirSpacingAfterScrollingAndRebuilding() {
        SettingsList panel = new SettingsList(3);
        panel.add(icons);
        panel.add(global);
        screen.add(presets);
        screen.add(panel);
        screen.setY(200);
        assertEquals(143F, screen.getHeight(), 0F);
        assertEquals(43F, screen.scrollLimit(100, 20), 0F);
        assertEquals(20F, screen.scrollLimit(143, 20), 0F);
        assertEquals(130F, icons.y, 0F);
        assertEquals(87F, global.y, 0F);

        screen.setY(243);
        assertEquals(243F, presets.y, 0F);
        assertEquals(173F, icons.y, 0F);
        assertEquals(130F, global.y, 0F);
        panel.clear();
        Row replacement = new Row(30);
        panel.add(icons);
        panel.add(replacement);
        assertEquals(130F, replacement.y, 0F);
        screen.update();
        assertEquals(0, global.updates);
        assertEquals(1, replacement.updates);
    }

    @Test
    public void openingPopupStopsTheClickAndBlocksScrollingUntilClose() {
        screen.add(presets);
        screen.add(icons);
        screen.add(global);
        icons.click = () -> popupOpen = true;
        assertFalse(input.update());
        assertFalse(input.update());
        assertEquals(1, scrolls);
        assertEquals(1, backgrounds);
        assertEquals(1, presets.updates);
        assertEquals(1, icons.updates);
        assertEquals(0, global.updates);

        popupOpen = false;
        icons.click = null;
        assertTrue(input.update());
        assertEquals(2, scrolls);
        assertEquals(1, global.updates);
    }

    @Test
    public void confirmationAllowsScrollingButDoesNotPassTheConfirmClickToOtherRows() {
        screen.add(presets);
        screen.add(icons);
        screen.add(global);
        presets.click = () -> confirming = true;
        assertTrue(input.update());
        presets.click = () -> confirming = false;
        assertTrue(input.update());
        assertEquals(2, presets.updates);
        assertEquals(2, scrolls);
        assertEquals(1, backgrounds);
        assertEquals(0, icons.updates);
        assertEquals(0, global.updates);
        presets.click = null;
        assertTrue(input.update());
        assertEquals(1, icons.updates);
        assertEquals(1, global.updates);
    }
}
