package orison.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

import com.megacrit.cardcrawl.cards.AbstractCard;

import orison.core.abstracts.AbstractOrison;
import orison.core.abstracts.AbstractOrison.UseType;

/**
 * One gameplay test. GameTest gives each scenario its own combat with the deck of the scenario. It runs each step
 * when the game gets to the {@link Wait} of the step, for example when the player can act. It reads the actual
 * result when the game gets to {@link #resultWait()} after the last step. A screen that stays open makes the
 * scenario an error.
 */
public final class Scenario {

    /** The state of the game that a step waits for. */
    public enum Wait {
        /** The player can play a card. */
        PLAYER("the player"),
        /** A card selection screen in a grid is open, for example the screen of Forging. */
        GRID("a card selection screen"),
        /** The player won the combat. */
        COMBAT_WON("the end of the combat"),
        /** The player can choose an option at a rest site. */
        CAMPFIRE("the options of a rest site"),
        /** The option that the player chose at a rest site is done. */
        REST_DONE("the end of the rest site"),
        /** The player can choose an option of an event. */
        EVENT("the options of an event"),
        /** The player can choose a card of a reward. */
        CARD_REWARD("the cards of a reward"),
        /** The combat rewards show after the player won the combat. The game saves when it shows them. */
        REWARDS("the combat rewards");

        /** The state, for an error result. */
        public final String text;

        Wait(String text) {
            this.text = text;
        }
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
    private String setup;
    public final String expected;
    // The custom settings of the normal form and of the advanced form that the scenario saves before its deck.
    private final FormSettings normalSettings = new FormSettings();
    private final FormSettings advancedSettings = new FormSettings();

    private Function<Scenario, List<AbstractCard>> deck = s -> Scenarios.defaultDeck();
    private List<String> relics = Collections.emptyList();
    private final List<Consumer<Scenario>> steps = new ArrayList<>();
    private final List<Wait> waits = new ArrayList<>();
    private Wait resultWait = Wait.PLAYER;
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

    /** The setup, with the custom settings first. */
    public String setup() {
        return setup;
    }

    /**
     * Custom values of both forms of the Orison, in the order of the settings screen. The scenario saves them before
     * its deck, through the method that the settings screen calls.
     */
    Scenario values(List<Integer> normal, List<Integer> advanced) {
        normalSettings.values = normal;
        advancedSettings.values = advanced;
        setup = "Values: normal " + normal + ", advanced " + advanced + ". " + setup;
        return this;
    }

    /** Custom use types and use limits of both forms. The scenario saves them as {@link #values} does. */
    Scenario useLimits(UseType normalType, int normalLimit, UseType advancedType, int advancedLimit) {
        normalSettings.useType = normalType;
        normalSettings.useLimit = normalLimit;
        advancedSettings.useType = advancedType;
        advancedSettings.useLimit = advancedLimit;
        setup = "Use limits: normal " + normalType + " " + normalLimit + ", advanced " + advancedType + " "
                + advancedLimit + ". " + setup;
        return this;
    }

    /** The master deck for the combat of the scenario. Without it, the deck is {@link Scenarios#defaultDeck()}. */
    Scenario deck(Function<Scenario, List<AbstractCard>> deck) {
        this.deck = deck;
        return this;
    }

    /**
     * The IDs of the relics that the player gets after the deck is made, before the combat. GameTest takes them
     * away before the next scenario makes its deck.
     */
    Scenario relics(String... ids) {
        this.relics = Arrays.asList(ids);
        return this;
    }

    public List<String> relics() {
        return relics;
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

    /** A step that runs when the player won the combat. Without it, the end of the combat makes an error. */
    Scenario afterCombat(Consumer<Scenario> step) {
        steps.add(step);
        waits.add(Wait.COMBAT_WON);
        return this;
    }

    /** A step that runs when the player can choose an option at a rest site. */
    Scenario atCampfire(Consumer<Scenario> step) {
        steps.add(step);
        waits.add(Wait.CAMPFIRE);
        return this;
    }

    /** A step that runs when the combat rewards show. */
    Scenario atRewards(Consumer<Scenario> step) {
        steps.add(step);
        waits.add(Wait.REWARDS);
        return this;
    }

    /** A step that runs when the player can choose a card of a reward. */
    Scenario onCardReward(Consumer<Scenario> step) {
        steps.add(step);
        waits.add(Wait.CARD_REWARD);
        return this;
    }

    /** A step that runs when the player can choose an option of an event. */
    Scenario atEvent(Consumer<Scenario> step) {
        steps.add(step);
        waits.add(Wait.EVENT);
        return this;
    }

    /** The actual result, read when the player can act after the last step. */
    Scenario actual(Function<Scenario, String> actual) {
        this.actual = actual;
        return this;
    }

    /** The actual result, read when the option that the player chose at a rest site is done. */
    Scenario actualAfterRest(Function<Scenario, String> actual) {
        this.actual = actual;
        this.resultWait = Wait.REST_DONE;
        return this;
    }

    /** The actual result, read when the player can choose an option of an event. */
    Scenario actualAtEvent(Function<Scenario, String> actual) {
        this.actual = actual;
        this.resultWait = Wait.EVENT;
        return this;
    }

    /** The actual result, read when the combat rewards show, after the game saved. */
    Scenario actualAtRewards(Function<Scenario, String> actual) {
        this.actual = actual;
        this.resultWait = Wait.REWARDS;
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
     * A new instance of the Orison in the form of the scenario. The class is found by name, so the test mod also
     * runs against builds that do not have every Orison.
     */
    public AbstractOrison newOrison() {
        return newOrison(adv);
    }

    private AbstractOrison newOrison(boolean advanced) {
        try {
            return (AbstractOrison) Class.forName(orisonClass, true, Scenario.class.getClassLoader())
                    .getConstructor(boolean.class).newInstance(advanced);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot create " + orisonClass, e);
        }
    }

    /**
     * Saves the custom settings, then makes the deck. An Orison reads some values when a card gets it. The
     * scenario saves the settings of the other form last. If both forms share a setting, the scenario then reads the
     * value of the other form and fails.
     */
    public List<AbstractCard> deck() {
        saved.clear();
        observed.clear();
        save(adv);
        save(!adv);
        return deck.apply(this);
    }

    private void save(boolean advanced) {
        FormSettings form = advanced ? advancedSettings : normalSettings;
        if (form.values == null && form.useType == null)
            return;
        AbstractOrison orison = newOrison(advanced);
        if (form.values != null) {
            int count = orison.settings.values.size();
            if (count != form.values.size())
                throw new IllegalStateException(
                        "The Orison has " + count + " values, the scenario sets " + form.values.size());
            for (int i = 0; i < form.values.size(); i++)
                orison.saveValue(i, form.values.get(i));
        }
        if (form.useType != null) {
            orison.saveUseType(form.useType);
            orison.saveUseLimit(form.useLimit);
        }
    }

    /** The custom settings of one form. Null when the scenario keeps the setting. */
    private static final class FormSettings {
        List<Integer> values;
        UseType useType;
        int useLimit;
    }

    public int stepCount() {
        return steps.size();
    }

    public Wait waitOf(int index) {
        return waits.get(index);
    }

    /** The state that the actual result waits for. */
    public Wait resultWait() {
        return resultWait;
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
        result.put("setup", setup());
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
