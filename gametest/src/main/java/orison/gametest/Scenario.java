package orison.gametest;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One gameplay test. GameTest calls start() when the player can act in combat, and actual() after the game
 * resolves all actions that start() queued.
 */
public abstract class Scenario {

    /** The simple class name of the Orison, for example "Bastion". */
    public final String orison;
    public final boolean adv;
    public final String setup;
    public final String expected;

    protected Scenario(String orison, boolean adv, String setup, String expected) {
        this.orison = orison;
        this.adv = adv;
        this.setup = setup;
        this.expected = expected;
    }

    /** Sets up the state and triggers the Orison through normal gameplay. */
    public abstract void start();

    /** Reads the result in the same form as expected. */
    public abstract String actual();

    public Map<String, Object> result() {
        String actual = actual();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("orison", orison);
        result.put("variant", adv ? "advanced" : "normal");
        result.put("setup", setup);
        result.put("expected", expected);
        result.put("actual", actual);
        result.put("pass", expected.equals(actual));
        return result;
    }
}
