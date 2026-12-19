package orison.ui.components.panels;

import static orison.core.OrisonMod.makeID;

import java.util.Map;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.helpers.FontHelper;
import com.megacrit.cardcrawl.helpers.Hitbox;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.helpers.MathHelper;
import com.megacrit.cardcrawl.helpers.controller.CInputActionSet;
import com.megacrit.cardcrawl.helpers.input.InputHelper;

import orison.core.configs.JsonConfig;
import orison.core.configs.JsonConfig.Preset;
import orison.core.configs.PresetMenu;
import orison.core.configs.PresetMenu.Action;
import orison.core.configs.PresetMenu.Column;
import orison.core.configs.PresetMenu.Detail;
import orison.core.interfaces.ConfigUIElement;
import orison.ui.components.TextConfig;
import orison.ui.components.TextLabel;
import orison.ui.screens.OrisonConfigScreen;

public class ConfigSlotPanel implements ConfigUIElement {
    private static final Map<String, String> TEXT = CardCrawlGame.languagePack
            .getUIString(makeID(ConfigSlotPanel.class.getSimpleName())).TEXT_DICT;
    private static final Preset[] PRESETS = Preset.values();
    private static final float ROW_HEIGHT = 66F * Settings.scale;
    private static final float BUTTON_WIDTH = 148F * Settings.scale;
    private static final float BUTTON_HEIGHT = 38F * Settings.scale;
    private static final float PADDING = 14F * Settings.scale;
    private static final float ROW_BACKGROUND_HEIGHT = ROW_HEIGHT - 4 * TextConfig.PADDING_Y;
    private static final Color BUTTON = new Color(0.20F, 0.27F, 0.36F, 1F);
    private static final Color HOVER = new Color(0.30F, 0.40F, 0.53F, 1F);

    private final Runnable onApply;
    private final TextLabel title;
    private final float header;
    private final float left;
    private final float right;
    private final PresetMenu menu = JsonConfig.presetMenu();
    private final Hitbox[] main = new Hitbox[PRESETS.length];
    private final Hitbox[] side = new Hitbox[PRESETS.length];
    private float y;
    private float targetY;

    public ConfigSlotPanel(float left, float right, float top, Runnable onApply) {
        this.left = left;
        this.right = right;
        this.onApply = onApply;
        title = new TextLabel(left, top, TEXT.get("TITLE"));
        // The first row background starts one ELEMENT_GAP below the title, like the content below other section titles.
        header = title.getHeight() + OrisonConfigScreen.ELEMENT_GAP - (ROW_HEIGHT - ROW_BACKGROUND_HEIGHT) / 2;
        for (int i = 0; i < PRESETS.length; i++) {
            main[i] = new Hitbox(BUTTON_WIDTH, BUTTON_HEIGHT);
            side[i] = new Hitbox(BUTTON_WIDTH, BUTTON_HEIGHT);
        }
        y = targetY = top;
        moveHitboxes();
    }

    @Override
    public void open() {
        cancelConfirmation();
    }

    public boolean isConfirming() {
        return menu.isConfirming();
    }

    public boolean cancelConfirmation() {
        if (!menu.cancel())
            return false;
        for (int i = 0; i < PRESETS.length; i++) {
            clear(main[i]);
            clear(side[i]);
        }
        return true;
    }

    @Override
    public void setTargetY(float top) {
        targetY = top;
        title.setTargetY(top);
    }

    private void moveHitboxes() {
        for (int i = 0; i < PRESETS.length; i++) {
            main[i].move(right - PADDING - BUTTON_WIDTH / 2, rowCenter(i));
            side[i].move(main[i].cX - BUTTON_WIDTH - PADDING, rowCenter(i));
        }
    }

    private float rowCenter(int row) {
        return y - header - (row + 0.5F) * ROW_HEIGHT;
    }

    @Override
    public void update() {
        title.update();
        if (y != targetY) {
            y = MathHelper.cardLerpSnap(y, targetY);
            moveHitboxes();
        }
        for (int i = 0; i < PRESETS.length; i++) {
            Preset preset = PRESETS[i];
            if (!menu.isEnabled(preset))
                continue;
            for (Column column : Column.values()) {
                if (menu.action(preset, column) != null && clicked(hitbox(i, column))) {
                    if (menu.click(preset, column))
                        onApply.run();
                    return;
                }
            }
        }
    }

    private Hitbox hitbox(int row, Column column) {
        return (column == Column.MAIN ? main : side)[row];
    }

    private static boolean clicked(Hitbox hitbox) {
        hitbox.update();
        if (hitbox.hovered && InputHelper.justClickedLeft)
            hitbox.clickStarted = true;
        if (!hitbox.clicked && !(Settings.isControllerMode && hitbox.hovered && CInputActionSet.select.isJustPressed()))
            return false;
        clear(hitbox);
        CardCrawlGame.sound.play("UI_CLICK_1");
        return true;
    }

    private static void clear(Hitbox hitbox) {
        hitbox.clickStarted = false;
        hitbox.clicked = false;
    }

    @Override
    public void render(SpriteBatch sb) {
        title.render(sb);
        Preset active = JsonConfig.activePreset();
        FontHelper.renderFontLeft(sb, FontHelper.tipBodyFont,
                TEXT.get("CURRENT") + TEXT.get(active == null ? "EDITED" : active.name()),
                left, (title.getTextBottom() + rowCenter(0) + ROW_BACKGROUND_HEIGHT / 2) / 2,
                Settings.CREAM_COLOR);

        for (int i = 0; i < PRESETS.length; i++) {
            float cy = rowCenter(i);
            TextConfig.renderBackground(sb, left, cy - ROW_BACKGROUND_HEIGHT / 2, right - left, ROW_BACKGROUND_HEIGHT);
            sb.setColor(Color.WHITE);
            Preset preset = PRESETS[i];
            FontHelper.renderFontLeft(sb, FontHelper.tipHeaderFont, TEXT.get(preset.name()),
                    left + PADDING, cy + 11F * Settings.scale, Settings.CREAM_COLOR);
            Detail detail = menu.detail(preset);
            FontHelper.renderFontLeft(sb, FontHelper.tipBodyFont,
                    TEXT.get(detail == Detail.BUILT_IN ? preset.name() + "_DETAIL" : detail.name()),
                    left + PADDING, cy - 14F * Settings.scale, Settings.CREAM_COLOR);

            boolean enabled = menu.isEnabled(preset);
            Action side = menu.action(preset, Column.SIDE);
            if (side != null)
                button(sb, this.side[i], side.name(), enabled);
            Action main = menu.action(preset, Column.MAIN);
            if (main != null)
                button(sb, this.main[i], main.name(), enabled);
            else
                FontHelper.renderFontCentered(sb, FontHelper.tipBodyFont, TEXT.get("IN_USE"),
                        this.main[i].cX, this.main[i].cY, Settings.GOLD_COLOR);
        }
    }

    public static void renderSettingsError(SpriteBatch sb) {
        String file = JsonConfig.unreadableFile();
        String message = file == null ? TEXT.get("SAVE_ERROR") : String.format(TEXT.get("READ_ERROR"), file);
        FontHelper.renderFontCentered(sb, FontHelper.tipBodyFont, message,
                Settings.WIDTH / 2F, Settings.HEIGHT - 26F * Settings.scale, Settings.RED_TEXT_COLOR);
    }

    private static void button(SpriteBatch sb, Hitbox hitbox, String label, boolean enabled) {
        fill(sb, enabled && hitbox.hovered ? HOVER : BUTTON, hitbox.x, hitbox.y, hitbox.width, hitbox.height);
        sb.setColor(Color.WHITE);
        FontHelper.renderFontCentered(sb, FontHelper.tipHeaderFont, TEXT.get(label), hitbox.cX, hitbox.cY,
                enabled ? Settings.CREAM_COLOR : Color.LIGHT_GRAY);
    }

    private static void fill(SpriteBatch sb, Color color, float x, float y, float w, float h) {
        sb.setColor(color);
        sb.draw(ImageMaster.WHITE_SQUARE_IMG, x, y, w, h);
    }

    @Override
    public float getHeight() {
        return header + PRESETS.length * ROW_HEIGHT;
    }

    @Override
    public float getY() {
        return y;
    }
}
