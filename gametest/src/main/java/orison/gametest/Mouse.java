package orison.gametest;

import java.util.ArrayDeque;
import java.util.Deque;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.helpers.Hitbox;
import com.megacrit.cardcrawl.helpers.input.InputHelper;

/**
 * The left mouse button, the mouse wheel and the mouse position in the game while GameTest runs. The game reads them
 * in place of the real mouse, so the scenarios click as the player does, and the real mouse does not change a result.
 */
public final class Mouse {

    // The game uses this position when no mouse position applies.
    private static final int AWAY = -9999;
    // The top panel covers the top of the screen.
    private static final float TOP_PANEL_HEIGHT = 128.0F * Settings.scale;

    private enum Button {
        UP, PRESS, RELEASE
    }

    /** One frame of input, or a target that waits until it can be clicked. */
    private static final class Frame {
        // The hitbox to click, and the card that owns it. Null for a frame of a click that has its position.
        final Hitbox target;
        final AbstractCard card;
        final int x;
        final int y;
        final Button button;
        // The position of the target in the frame before, to see when it stops moving.
        float lastX = Float.NaN;
        float lastY = Float.NaN;

        Frame(Hitbox target, AbstractCard card) {
            this.target = target;
            this.card = card;
            this.x = AWAY;
            this.y = AWAY;
            this.button = Button.UP;
        }

        Frame(int x, int y, Button button) {
            this.target = null;
            this.card = null;
            this.x = x;
            this.y = y;
            this.button = button;
        }
    }

    private static boolean enabled;
    // One frame of input for each game frame, in order.
    private static final Deque<Frame> frames = new ArrayDeque<>();

    private Mouse() {
    }

    static void enable() {
        enabled = true;
    }

    /**
     * Clicks the card as the player does. First the mouse wheel scrolls until the whole card shows. Then the click
     * waits until the card stops moving, as {@link #click(Hitbox)} does.
     */
    static void click(AbstractCard card) {
        frames.add(new Frame(card.hb, card));
    }

    /**
     * Clicks the hitbox as the player does, for example a button. When the hitbox stops moving, the mouse moves onto
     * it, presses the left button and releases it, one game frame for each.
     */
    static void click(Hitbox hitbox) {
        frames.add(new Frame(hitbox, null));
    }

    /** Drops the clicks that the game did not read. */
    static void clear() {
        frames.clear();
    }

    /** True when the game read each queued click. */
    static boolean idle() {
        return frames.isEmpty();
    }

    @SpirePatch(clz = InputHelper.class, method = "updateFirst")
    public static class UpdateFirst {
        @SpirePostfixPatch
        public static void replaceRealMouse() {
            if (!enabled)
                return;
            InputHelper.isMouseDown_R = false;
            InputHelper.justClickedRight = false;
            InputHelper.justReleasedClickRight = false;
            InputHelper.scrolledUp = false;
            InputHelper.scrolledDown = false;
            Frame frame = frames.peek();
            if (frame != null && frame.target != null) {
                if (!aim(frame)) {
                    set(AWAY, AWAY, Button.UP);
                    return;
                }
                frames.poll();
                int x = (int) frame.target.cX;
                int y = (int) frame.target.cY;
                frames.addFirst(new Frame(x, y, Button.RELEASE));
                frames.addFirst(new Frame(x, y, Button.PRESS));
                frames.addFirst(new Frame(x, y, Button.UP));
            }
            frame = frames.poll();
            if (frame == null)
                set(AWAY, AWAY, Button.UP);
            else
                set(frame.x, frame.y, frame.button);
        }

        private static void set(int x, int y, Button button) {
            InputHelper.mX = x;
            InputHelper.mY = y;
            InputHelper.isMouseDown = button == Button.PRESS;
            InputHelper.justClickedLeft = button == Button.PRESS;
            InputHelper.justReleasedClickLeft = button == Button.RELEASE;
        }

        /**
         * True when the target shows and did not move since the frame before. For a card off the screen, it scrolls
         * the mouse wheel toward the card in this frame. A scroll past the end of the screen does not show the card,
         * so the step stops at its time limit.
         */
        private static boolean aim(Frame frame) {
            Hitbox hb = frame.target;
            if (frame.card != null) {
                float half = hb.height / 2;
                if (hb.cY - half < 0) {
                    InputHelper.scrolledDown = true;
                    return false;
                }
                if (hb.cY + half > Settings.HEIGHT - TOP_PANEL_HEIGHT) {
                    InputHelper.scrolledUp = true;
                    return false;
                }
            }
            boolean still = hb.cX == frame.lastX && hb.cY == frame.lastY;
            frame.lastX = hb.cX;
            frame.lastY = hb.cY;
            return still;
        }
    }
}
