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
    private final Hitbox[] apply = new Hitbox[PRESETS.length];
    private final Hitbox[] save = new Hitbox[PRESETS.length];
    private final Hitbox confirm = new Hitbox(BUTTON_WIDTH, BUTTON_HEIGHT);
    private final Hitbox cancel = new Hitbox(BUTTON_WIDTH, BUTTON_HEIGHT);
    private float y;
    private float targetY;
    private Preset pending;
    private boolean overwrite;

    public ConfigSlotPanel(float left, float right, float top, Runnable onApply) {
        this.left = left;
        this.right = right;
        this.onApply = onApply;
        title = new TextLabel(left, top, TEXT.get("TITLE"));
        // The first row background starts one ELEMENT_GAP below the title, like the content below other section titles.
        header = title.getHeight() + OrisonConfigScreen.ELEMENT_GAP - (ROW_HEIGHT - ROW_BACKGROUND_HEIGHT) / 2;
        for (int i = 0; i < PRESETS.length; i++) {
            apply[i] = new Hitbox(BUTTON_WIDTH, BUTTON_HEIGHT);
            if (i >= Preset.CUSTOM_1.ordinal())
                save[i] = new Hitbox(BUTTON_WIDTH, BUTTON_HEIGHT);
        }
        y = targetY = top;
        moveHitboxes();
    }

    @Override
    public void open() {
        cancelConfirmation();
    }

    public boolean isConfirming() {
        return pending != null;
    }

    public boolean cancelConfirmation() {
        if (pending == null)
            return false;
        pending = null;
        clear(confirm);
        clear(cancel);
        return true;
    }

    @Override
    public void setTargetY(float top) {
        targetY = top;
        title.setTargetY(top);
    }

    private void moveHitboxes() {
        for (int i = 0; i < PRESETS.length; i++) {
            apply[i].move(right - PADDING - BUTTON_WIDTH / 2, rowCenter(i));
            if (save[i] != null)
                save[i].move(apply[i].cX - BUTTON_WIDTH - PADDING, rowCenter(i));
        }
        if (pending != null)
            positionConfirmation();
    }

    private float rowCenter(int row) {
        return y - header - (row + 0.5F) * ROW_HEIGHT;
    }

    private void positionConfirmation() {
        float center = rowCenter(pending.ordinal());
        confirm.move(right - PADDING - BUTTON_WIDTH / 2, center);
        cancel.move(confirm.cX - BUTTON_WIDTH - PADDING, center);
    }

    @Override
    public void update() {
        title.update();
        if (y != targetY) {
            y = MathHelper.cardLerpSnap(y, targetY);
            moveHitboxes();
        }
        if (pending != null) {
            if (clicked(cancel)) {
                cancelConfirmation();
            } else if (clicked(confirm)) {
                Preset preset = pending;
                cancelConfirmation();
                if (overwrite)
                    JsonConfig.savePreset(preset);
                else
                    apply(preset);
            }
            return;
        }
        for (int i = 0; i < PRESETS.length; i++) {
            Preset preset = PRESETS[i];
            boolean occupied = JsonConfig.hasPreset(preset);
            if (occupied && JsonConfig.activePreset() != preset && clicked(apply[i])) {
                if (JsonConfig.hasUnsavedPresetChanges())
                    confirm(preset, false);
                else
                    apply(preset);
                return;
            }
            if (save[i] != null && clicked(occupied ? save[i] : apply[i])) {
                if (occupied)
                    confirm(preset, true);
                else
                    JsonConfig.savePreset(preset);
                return;
            }
        }
    }

    private void apply(Preset preset) {
        if (JsonConfig.applyPreset(preset))
            onApply.run();
    }

    private void confirm(Preset preset, boolean overwrite) {
        pending = preset;
        this.overwrite = overwrite;
        positionConfirmation();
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
                left, (y - FontHelper.SCP_cardTitleFont_small.getCapHeight() / 2
                        + rowCenter(0) + ROW_BACKGROUND_HEIGHT / 2) / 2,
                Settings.CREAM_COLOR);

        for (int i = 0; i < PRESETS.length; i++) {
            float cy = rowCenter(i);
            TextConfig.renderBackground(sb, left, cy - ROW_BACKGROUND_HEIGHT / 2, right - left, ROW_BACKGROUND_HEIGHT);
            sb.setColor(Color.WHITE);
            Preset preset = PRESETS[i];
            boolean occupied = JsonConfig.hasPreset(preset);
            FontHelper.renderFontLeft(sb, FontHelper.tipHeaderFont, TEXT.get(preset.name()),
                    left + PADDING, cy + 11F * Settings.scale, Settings.CREAM_COLOR);
            String detail = pending == preset ? (overwrite ? "CONFIRM_OVERWRITE" : "CONFIRM_REPLACE")
                    : save[i] == null ? preset.name() + "_DETAIL" : occupied ? "OCCUPIED" : "EMPTY";
            FontHelper.renderFontLeft(sb, FontHelper.tipBodyFont, TEXT.get(detail),
                    left + PADDING, cy - 14F * Settings.scale, Settings.CREAM_COLOR);

            if (pending == preset) {
                button(sb, cancel, "CANCEL", true);
                button(sb, confirm, "CONFIRM", true);
            } else {
                if (save[i] != null) {
                    Hitbox target = occupied ? save[i] : apply[i];
                    button(sb, target, occupied ? "OVERWRITE" : "SAVE", pending == null);
                }
                if (active == preset) {
                    FontHelper.renderFontCentered(sb, FontHelper.tipBodyFont, TEXT.get("IN_USE"),
                            apply[i].cX, apply[i].cY, Settings.GOLD_COLOR);
                } else if (occupied) {
                    button(sb, apply[i], "APPLY", pending == null);
                }
            }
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
