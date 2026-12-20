package orison.ui.components;

import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.helpers.MathHelper;
import com.megacrit.cardcrawl.helpers.input.InputHelper;
import com.megacrit.cardcrawl.screens.mainMenu.ScrollBar;
import com.megacrit.cardcrawl.screens.mainMenu.ScrollBarListener;

public final class SettingsScroll implements ScrollBarListener {
    private final SettingsList rows;
    private final float top;
    private static final float SCROLL_LOWER_BOUND = -Settings.DEFAULT_SCROLL_LIMIT;
    private final float scrollUpperBound;
    private float scrollY;
    private float displayedY;
    private boolean grabbedScreen;
    private float grabStartY;
    public final ScrollBar scrollbar = new ScrollBar(this);

    public SettingsScroll(SettingsList rows, float top, float bottom) {
        this.rows = rows;
        this.top = top;
        scrollUpperBound = rows.scrollLimit(top - bottom, Settings.DEFAULT_SCROLL_LIMIT);
    }

    public void reset() {
        grabbedScreen = false;
        scrollY = displayedY = SCROLL_LOWER_BOUND;
        rows.setY(top + displayedY);
        updateBarPosition();
    }

    public void update() {
        if (!scrollbar.update())
            updateScrolling();
        displayedY = MathHelper.cardLerpSnap(displayedY, scrollY);
        rows.setY(top + displayedY);
    }

    private void updateScrolling() {
        int y = InputHelper.mY;
        if (!grabbedScreen) {
            if (InputHelper.scrolledDown)
                scrollY += Settings.SCROLL_SPEED;
            else if (InputHelper.scrolledUp)
                scrollY -= Settings.SCROLL_SPEED;
            if (InputHelper.justClickedLeft) {
                grabbedScreen = true;
                grabStartY = y - scrollY;
            }
        } else if (InputHelper.isMouseDown) {
            scrollY = y - grabStartY;
        } else {
            grabbedScreen = false;
        }
        resetScrolling();
        updateBarPosition();
    }

    private void resetScrolling() {
        if (scrollY < SCROLL_LOWER_BOUND)
            scrollY = MathHelper.scrollSnapLerpSpeed(scrollY, SCROLL_LOWER_BOUND);
        else if (scrollY > scrollUpperBound)
            scrollY = MathHelper.scrollSnapLerpSpeed(scrollY, scrollUpperBound);
    }

    @Override
    public void scrolledUsingBar(float newPercent) {
        scrollY = MathHelper.valueFromPercentBetween(SCROLL_LOWER_BOUND, scrollUpperBound, newPercent);
        updateBarPosition();
    }

    private void updateBarPosition() {
        float percent = MathHelper.percentFromValueBetween(SCROLL_LOWER_BOUND, scrollUpperBound, scrollY);
        scrollbar.parentScrolledToPercent(percent);
    }
}
