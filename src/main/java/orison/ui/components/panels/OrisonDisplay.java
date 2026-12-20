package orison.ui.components.panels;

import static orison.core.OrisonMod.makeID;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.core.GameCursor;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.helpers.FontHelper;
import com.megacrit.cardcrawl.helpers.Hitbox;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.helpers.controller.CInputActionSet;
import com.megacrit.cardcrawl.helpers.controller.CInputHelper;
import com.megacrit.cardcrawl.helpers.input.InputHelper;

import orison.core.abstracts.AbstractOrison;
import orison.core.interfaces.ConfigUIElement;
import orison.ui.components.OrisonUIElement;
import orison.ui.screens.OrisonPopup;

public class OrisonDisplay implements ConfigUIElement {

    public static final String[] TEXT = CardCrawlGame.languagePack
            .getUIString(makeID(OrisonDisplay.class.getSimpleName())).TEXT;

    public static final int ORISONS_PER_LINE = 6;
    public static final float ORISON_GAP = 50 * Settings.scale;
    public static final float PAD = OrisonUIElement.SIZE + ORISON_GAP;
    public static final float WIDTH = ORISONS_PER_LINE * PAD - ORISON_GAP;

    private List<AbstractOrison> orisons;

    private float drawStartX;
    private float top;

    private List<OrisonUIElement> orisonUIs;

    private OrisonUIElement controllerOrison = null;
    private OrisonUIElement hoveredOrison = null;
    private OrisonUIElement clickStartedOrison = null;

    public static final float ADV_TOGGLE_CENTER_X = 150 * Settings.scale;
    public static final float ADV_TOGGLE_CENTER_Y = 300 * Settings.scale;
    private static Hitbox upgradeHb = new Hitbox(250.0F * Settings.scale, 80.0F * Settings.scale);

    private boolean first = false;

    public OrisonDisplay(float centerX, List<AbstractOrison> orisons, boolean first) {
        orisonUIs = new ArrayList<OrisonUIElement>();

        this.orisons = orisons;
        this.drawStartX = centerX - WIDTH / 2;
        this.first = first;

        for (int i = 0; i < orisons.size(); i++) {
            int xIndex = i % ORISONS_PER_LINE;
            float x = drawStartX + OrisonUIElement.SIZE / 2 + xIndex * PAD;
            orisonUIs.add(new OrisonUIElement(orisons.get(i), x));
        }

        if (first)
            upgradeHb.move(ADV_TOGGLE_CENTER_X, ADV_TOGGLE_CENTER_Y);
    }

    @Override
    public void update() {
        hoveredOrison = null;
        for (OrisonUIElement icon : orisonUIs) {
            icon.update();
            if (icon.hb.hovered)
                hoveredOrison = icon;
        }
        if (openClickedOrison())
            return;

        if (first)
            updateUpgradePreview();

        if (Settings.isControllerMode && controllerOrison != null)
            CInputHelper.setCursor(controllerOrison.hb);
    }

    /** Returns true when a click opened the popup. */
    private boolean openClickedOrison() {
        if (hoveredOrison == null) {
            clickStartedOrison = null;
            return false;
        }
        CardCrawlGame.cursor.changeType(GameCursor.CursorType.INSPECT);
        if (InputHelper.justClickedLeft)
            clickStartedOrison = hoveredOrison;
        boolean selected = CInputActionSet.select.isJustPressed();
        if (!selected && !(InputHelper.justReleasedClickLeft && clickStartedOrison != null))
            return false;
        InputHelper.justReleasedClickLeft = false;
        OrisonPopup.instance.open((selected ? hoveredOrison : clickStartedOrison).orison, orisons);
        clickStartedOrison = null;
        return true;
    }

    protected void updateUpgradePreview() {
        upgradeHb.update();
        if (upgradeHb.hovered && InputHelper.justClickedLeft)
            upgradeHb.clickStarted = true;
        if (upgradeHb.clicked || CInputActionSet.proceed.isJustPressed()) {
            CInputActionSet.proceed.unpress();
            upgradeHb.clicked = false;
            OrisonPopup.isViewingUpgrade = !OrisonPopup.isViewingUpgrade;
        }
    }

    @Override
    public void render(SpriteBatch sb) {
        for (OrisonUIElement orisonUI : orisonUIs)
            orisonUI.render(sb);

        if (first)
            renderUpgradeViewToggle(sb);

        if (Settings.isDebug || Settings.isInfo) {
            sb.setColor(Color.RED);
            sb.draw(ImageMaster.DEBUG_HITBOX_IMG, drawStartX, top - getHeight(),
                    WIDTH, getHeight());
        }
    }

    protected void renderUpgradeViewToggle(SpriteBatch sb) {
        sb.setColor(Color.WHITE);
        sb.draw(ImageMaster.CHECKBOX, upgradeHb.cX - 80.0F * Settings.scale - 32.0F, upgradeHb.cY - 32.0F,
                32.0F, 32.0F, 64.0F, 64.0F, Settings.scale, Settings.scale, 0.0F, 0, 0, 64, 64, false, false);

        Color upgradeToggleColor = upgradeHb.hovered ? Settings.BLUE_TEXT_COLOR : Settings.GOLD_COLOR;
        FontHelper.renderFont(sb, FontHelper.cardTitleFont, TEXT[0], upgradeHb.cX - 45.0F * Settings.scale,
                upgradeHb.cY + 10.0F * Settings.scale, upgradeToggleColor);

        if (OrisonPopup.isViewingUpgrade) {
            sb.setColor(Color.WHITE);
            sb.draw(ImageMaster.TICK, upgradeHb.cX - 80.0F * Settings.scale - 32.0F, upgradeHb.cY - 32.0F,
                    32.0F, 32.0F, 64.0F, 64.0F, Settings.scale, Settings.scale, 0.0F, 0, 0, 64, 64, false, false);
        }
        upgradeHb.render(sb);

        if (Settings.isControllerMode)
            sb.draw(CInputActionSet.proceed
                    .getKeyImg(), upgradeHb.cX - 132.0F * Settings.scale - 32.0F,
                    -32.0F + 67.0F * Settings.scale, 32.0F, 32.0F, 64.0F, 64.0F, Settings.scale, Settings.scale,
                    0.0F, 0, 0, 64, 64, false, false);
    }

    @Override
    public void setY(float top) {
        this.top = top;
        for (int i = 0; i < orisonUIs.size(); i++) {
            int row = i / ORISONS_PER_LINE;
            orisonUIs.get(i).setY(top - OrisonUIElement.SIZE / 2 - row * PAD);
        }
    }

    @Override
    public float getHeight() {
        return MathUtils.ceil((float) orisonUIs.size() / ORISONS_PER_LINE) * PAD - ORISON_GAP;
    }
}
