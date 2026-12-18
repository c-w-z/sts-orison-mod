package orison.gametest;

import java.util.ArrayDeque;
import java.util.Deque;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.helpers.input.InputHelper;

/**
 * The left mouse button and the mouse position in the game while GameTest runs. The game reads them in place of
 * the real mouse, so the scenarios click cards as the player does, and the real mouse does not change a result.
 */
public final class Mouse {

    // The game uses this position when no mouse position applies.
    private static final int AWAY = -9999;

    private enum Button {
        UP, PRESS, RELEASE
    }

    private static final class Frame {
        final int x;
        final int y;
        final Button button;

        Frame(int x, int y, Button button) {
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

    /** Moves the mouse onto the card, presses the left button and releases it, one game frame for each. */
    static void click(AbstractCard card) {
        int x = (int) card.hb.cX;
        int y = (int) card.hb.cY;
        frames.add(new Frame(x, y, Button.UP));
        frames.add(new Frame(x, y, Button.PRESS));
        frames.add(new Frame(x, y, Button.RELEASE));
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
            Frame frame = frames.poll();
            InputHelper.mX = frame == null ? AWAY : frame.x;
            InputHelper.mY = frame == null ? AWAY : frame.y;
            Button button = frame == null ? Button.UP : frame.button;
            InputHelper.isMouseDown = button == Button.PRESS;
            InputHelper.justClickedLeft = button == Button.PRESS;
            InputHelper.justReleasedClickLeft = button == Button.RELEASE;
            InputHelper.isMouseDown_R = false;
            InputHelper.justClickedRight = false;
            InputHelper.justReleasedClickRight = false;
            InputHelper.scrolledUp = false;
            InputHelper.scrolledDown = false;
        }
    }
}
