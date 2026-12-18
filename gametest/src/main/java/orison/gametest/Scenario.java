package orison.gametest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

import com.megacrit.cardcrawl.cards.AbstractCard;

import orison.core.abstracts.AbstractOrison;

/**
 * One gameplay test. GameTest gives each scenario its own combat with the deck of the scenario. It runs each step
 * when the player can act, or when a card selection screen is open for a step of {@link #onGrid}. It reads the
 * actual result when the player can act after the last step. A screen that stays open makes the scenario an error.
 */
public final class Scenario {

    /** The state of the game that a step waits for. */
    public enum Wait {
        /** The player can play a card. */
        PLAYER,
        /** A card selection screen in a grid is open, for example the screen of Forging. */
        GRID
    }

    /** The values in a report that are not a comparison of results. */
    public enum Outcome {
        PASS, FAIL,
        /** The tested build has no class for the Orison. */
        ABSENT,
        /** The scenario threw an exception, or the game did not get to its next step. */
        ERROR
    }

    /** The simple class name of the Orison, for example "Bastion". */
    public final String orison;
    private final String orisonClass;
    public final boolean adv;
    public final String setup;
    public final String expected;

    private Function<Scenario, List<AbstractCard>> deck = s -> Scenarios.defaultDeck();
    private final List<Consumer<Scenario>> steps = new ArrayList<>();
    private final List<Wait> waits = new ArrayList<>();
    private Function<Scenario, String> actual;
    private final Map<String, Object> saved = new HashMap<>();
    // The values that an error result shows, in the order of observe().
    private final Map<String, String> observed = new LinkedHashMap<>();

    /** @param pkg the package of the Orison under orison.extensions.vanilla.orisons, for example "common". */
    Scenario(String pkg, String orison, boolean adv, String setup, String expected) {
        this.orison = orison;
        this.orisonClass = "orison.extensions.vanilla.orisons." + pkg + "." + orison;
        this.adv = adv;
        this.setup = setup;
        this.expected = expected;
    }

    /** The master deck for the combat of the scenario. Without it, the deck is {@link Scenarios#defaultDeck()}. */
    Scenario deck(Function<Scenario, List<AbstractCard>> deck) {
        this.deck = deck;
        return this;
    }

    Scenario step(Consumer<Scenario> step) {
        steps.add(step);
        waits.add(Wait.PLAYER);
        return this;
    }

    /** A step that runs when a card selection screen in a grid is open. */
    Scenario onGrid(Consumer<Scenario> step) {
        steps.add(step);
        waits.add(Wait.GRID);
        return this;
    }

    Scenario actual(Function<Scenario, String> actual) {
        this.actual = actual;
        return this;
    }

    public boolean available() {
        try {
            Class.forName(orisonClass, false, Scenario.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    /**
     * A new instance of the Orison. The class is found by name, so the test mod also runs against builds that do
     * not have every Orison.
     */
    public AbstractOrison newOrison() {
        try {
            return (AbstractOrison) Class.forName(orisonClass, true, Scenario.class.getClassLoader())
                    .getConstructor(boolean.class).newInstance(adv);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot create " + orisonClass, e);
        }
    }

    public List<AbstractCard> deck() {
        saved.clear();
        observed.clear();
        return deck.apply(this);
    }

    public int stepCount() {
        return steps.size();
    }

    public Wait waitOf(int index) {
        return waits.get(index);
    }

    public void runStep(int index) {
        steps.get(index).accept(this);
    }

    void save(String key, Object value) {
        saved.put(key, value);
    }

    /** Saves a value that the actual result shows. An error result also shows it, for example the choices of a screen. */
    void observe(String label, String value) {
        saved.put(label, value);
        observed.put(label, value);
    }

    @SuppressWarnings("unchecked")
    <T> T get(String key) {
        if (!saved.containsKey(key))
            throw new IllegalStateException("No saved value " + key);
        return (T) saved.get(key);
    }

    int getInt(String key) {
        return this.<Integer>get(key);
    }

    public Map<String, Object> result() {
        String value = actual.apply(this);
        return result(expected.equals(value) ? Outcome.PASS : Outcome.FAIL, value);
    }

    public Map<String, Object> result(Outcome outcome, String actualValue) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("orison", orison);
        result.put("variant", adv ? "advanced" : "normal");
        result.put("setup", setup);
        result.put("expected", expected);
        StringBuilder actualText = new StringBuilder(actualValue);
        if (outcome == Outcome.ERROR)
            observed.forEach((label, value) -> actualText.append(". Observed ").append(label).append(' ').append(value));
        result.put("actual", actualText.toString());
        // The run script reads the outcome. The default locale can change the letters, for example I in Turkish.
        result.put("outcome", outcome.name().toLowerCase(Locale.ROOT));
        return result;
    }
}
