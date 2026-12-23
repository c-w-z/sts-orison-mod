package orison.gametest;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.badlogic.gdx.Gdx;
import com.evacipated.cardcrawl.modthespire.Loader;
import com.evacipated.cardcrawl.modthespire.ModInfo;
import com.evacipated.cardcrawl.modthespire.lib.SpireInitializer;
import com.google.gson.GsonBuilder;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.GameActionManager;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.characters.AbstractPlayer.PlayerClass;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.core.CardCrawlGame.GameMode;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.events.AbstractEvent;
import com.megacrit.cardcrawl.events.GenericEventDialog;
import com.megacrit.cardcrawl.helpers.ModHelper;
import com.megacrit.cardcrawl.helpers.RelicLibrary;
import com.megacrit.cardcrawl.helpers.TipTracker;
import com.megacrit.cardcrawl.map.MapEdge;
import com.megacrit.cardcrawl.map.MapRoomNode;
import com.megacrit.cardcrawl.relics.AbstractRelic;
import com.megacrit.cardcrawl.rooms.AbstractRoom;
import com.megacrit.cardcrawl.rooms.CampfireUI;
import com.megacrit.cardcrawl.rooms.MonsterRoom;
import com.megacrit.cardcrawl.rooms.RestRoom;
import com.megacrit.cardcrawl.ui.buttons.LargeDialogOptionButton;
import com.megacrit.cardcrawl.vfx.campfire.CampfireSmithEffect;
import com.megacrit.cardcrawl.vfx.cardManip.ShowCardAndObtainEffect;

import basemod.BaseMod;
import basemod.ReflectionHacks;
import basemod.interfaces.PostInitializeSubscriber;
import basemod.interfaces.PostUpdateSubscriber;

/**
 * Starts a run, plays each scenario of {@link Scenarios} in its own combat and writes a JSON report. Then it closes
 * the game. tools/gametest/run.mjs starts the game with this mod.
 */
@SpireInitializer
public class GameTest implements PostInitializeSubscriber, PostUpdateSubscriber {

    private static final Logger logger = LogManager.getLogger(GameTest.class);

    /** The path of the JSON report. Without it, the mod does nothing, so a normal game is not taken over. */
    public static final String REPORT_ENV = "ORISON_GAMETEST_REPORT";
    /** The suite of {@link Scenarios#suite}. Default: classic. */
    public static final String SUITE_ENV = "ORISON_GAMETEST_SUITE";
    /** The simple class name of an Orison. The mod plays only the scenarios of this Orison. Default: all. */
    public static final String ONLY_ENV = "ORISON_GAMETEST_ONLY";

    // A fixed seed and character give each build the same run.
    private static final long SEED = 1234567890L;
    private static final PlayerClass CHARACTER = PlayerClass.IRONCLAD;
    // A Cultist only buffs itself on its first turn, so it does not change the state of the player. More than one
    // enemy shows if an effect on all enemies reaches each enemy.
    private static final String ENCOUNTER = "3 Cultists";
    /** The number of enemies in ENCOUNTER. */
    static final int ENEMY_COUNT = 3;
    private static final String STATUS_ERROR = "error";

    // The game can show a state for one frame between two actions. A state counts only when it stays.
    private static final int STABLE_FRAMES = 30;
    private static final long TIME_LIMIT_NANOS = TimeUnit.MINUTES.toNanos(15);
    // A step waits at most this long for its state, for example when a screen does not close.
    private static final long STEP_LIMIT_NANOS = TimeUnit.SECONDS.toNanos(30);

    private enum Step {
        START_RUN, WAIT_DUNGEON, NEXT_SCENARIO, RUN_STEP, DONE
    }

    private final Path reportPath;
    private final String suite;
    // Null when the mod plays all scenarios of the suite.
    private final String only;
    private final List<Scenario> scenarios;
    private final List<Map<String, Object>> results = new ArrayList<>();
    private final long deadline = System.nanoTime() + TIME_LIMIT_NANOS;
    private Step step = Step.START_RUN;
    private int stableFrames = 0;
    private int scenarioIndex = 0;
    private int stepIndex = 0;
    private long stepDeadline;
    // The room before the combat of the current scenario. The steps wait until the game leaves it. A step can move
    // the player on, for example to a rest site.
    private AbstractRoom previousRoom;
    // The maximum HP at the start of the run. A scenario can change it.
    private int maxHealth;
    // The relics that the current scenario gave the player.
    private static final List<String> scenarioRelics = new ArrayList<>();

    private GameTest(Path reportPath, String suite, String only) {
        this.reportPath = reportPath;
        this.suite = suite;
        this.only = only;
        this.scenarios = new ArrayList<>();
        for (Scenario scenario : Scenarios.suite(suite))
            if (only == null || only.equals(scenario.orison))
                scenarios.add(scenario);
    }

    public static void initialize() {
        String report = System.getenv(REPORT_ENV);
        if (report == null || report.isEmpty()) {
            logger.warn(REPORT_ENV + " is not set. The gameplay tests do not run.");
            return;
        }
        String suite = System.getenv(SUITE_ENV);
        String only = System.getenv(ONLY_ENV);
        BaseMod.subscribe(new GameTest(Paths.get(report), suite == null || suite.isEmpty() ? "classic" : suite,
                only == null || only.isEmpty() ? null : only));
        Mouse.enable();
    }

    @Override
    public void receivePostInitialize() {
        // The tips of a new profile open screens that stop the combat until the player closes them.
        TipTracker.disableAllFtues();
        // Fast mode shortens animations and fades. It does not change the results of actions.
        Settings.FAST_MODE = true;
    }

    @Override
    public void receivePostUpdate() {
        if (step == Step.DONE)
            return;
        try {
            if (System.nanoTime() > deadline) {
                finish("timeout", "The scenarios did not finish in time. Step: " + step);
                return;
            }
            update();
        } catch (Throwable t) {
            // Without a report, the run script can only wait for its time limit.
            logger.error("The gameplay tests failed", t);
            finish(STATUS_ERROR, t.toString());
        }
    }

    private void update() {
        switch (step) {
            case START_RUN:
                if (scenarios.isEmpty()) {
                    finish(STATUS_ERROR, "The suite " + suite + " has no scenario of the Orison " + only
                            + ". Give the simple class name of the Orison, for example Bastion.");
                } else if (stable(CardCrawlGame.mode == GameMode.CHAR_SELECT
                        && CardCrawlGame.mainMenuScreen != null)) {
                    startRun();
                    goTo(Step.WAIT_DUNGEON);
                }
                break;
            case WAIT_DUNGEON:
                if (stable(inDungeon())) {
                    maxHealth = AbstractDungeon.player.maxHealth;
                    goTo(Step.NEXT_SCENARIO);
                }
                break;
            case NEXT_SCENARIO:
                if (scenarioIndex == scenarios.size()) {
                    finish("done", null);
                } else if (!scenarios.get(scenarioIndex).available()) {
                    Scenario scenario = scenarios.get(scenarioIndex);
                    addResult(scenario.result(Scenario.Outcome.ABSENT, "The build has no class for the Orison"));
                } else if (stable(inDungeon())) {
                    Scenario scenario = scenarios.get(scenarioIndex);
                    logger.info("Scenario " + scenario.orison + (scenario.adv ? " (advanced)" : "") + ": "
                            + scenario.setup());
                    try {
                        // A relic of the scenario before can change the Orisons of the deck.
                        loseScenarioRelics();
                        enterCombat(scenario.deck());
                        scenario.relics().forEach(GameTest::obtainRelic);
                        stepIndex = 0;
                        goTo(Step.RUN_STEP);
                    } catch (RuntimeException | LinkageError e) {
                        recordError(scenario, e);
                    }
                }
                break;
            case RUN_STEP: {
                Scenario scenario = scenarios.get(scenarioIndex);
                boolean last = stepIndex == scenario.stepCount();
                // The result waits for a state without an open screen, so a screen that stays open is not a result.
                Scenario.Wait wait = last ? scenario.resultWait() : scenario.waitOf(stepIndex);
                boolean entered = AbstractDungeon.getCurrRoom() != previousRoom;
                // An end of the combat that no step waits for stops the scenario.
                boolean ended = entered && wait != Scenario.Wait.COMBAT_WON && wait != Scenario.Wait.REWARDS
                        && wait != Scenario.Wait.CARD_REWARD && combatEnded();
                boolean ready = entered && Mouse.idle() && reached(wait);
                // stable() counts frames for one condition, so each frame calls it once.
                if (!stable(ended || ready)) {
                    if (System.nanoTime() > stepDeadline)
                        stopStuckScenario(scenario, last, wait);
                    break;
                }
                try {
                    if (ended && !last) {
                        // A wrong result can kill the enemy. The player cannot act after that.
                        addResult(scenario.result(Scenario.Outcome.ERROR,
                                "The combat ended before step " + (stepIndex + 1) + " of " + scenario.stepCount()));
                        goTo(Step.NEXT_SCENARIO);
                    } else if (!last) {
                        scenario.runStep(stepIndex);
                        stepIndex++;
                        stepDeadline = System.nanoTime() + STEP_LIMIT_NANOS;
                    } else {
                        addResult(scenario.result());
                        goTo(Step.NEXT_SCENARIO);
                    }
                } catch (RuntimeException | LinkageError e) {
                    recordError(scenario, e);
                    leaveScenario();
                }
                break;
            }
            default:
                break;
        }
    }

    /** Records an error for a scenario whose next state did not come, and closes the open screen for the next one. */
    private void stopStuckScenario(Scenario scenario, boolean last, Scenario.Wait wait) {
        String what = last ? "the result" : "step " + (stepIndex + 1) + " of " + scenario.stepCount();
        AbstractGameAction action = AbstractDungeon.actionManager.currentAction;
        // The report compares results between builds, so the text has no object addresses.
        addResult(scenario.result(Scenario.Outcome.ERROR, "The game did not get to " + what + " in "
                + TimeUnit.NANOSECONDS.toSeconds(STEP_LIMIT_NANOS) + " s: it waited for " + wait.text
                + ". Open screen: " + AbstractDungeon.screen + ", current action: "
                + (action == null ? "none" : action.getClass().getSimpleName())));
        leaveScenario();
    }

    /**
     * Closes the open screen and drops the clicks that the game did not read, after an error in a step. Else the
     * next scenario starts with the screen open, and the clicks can click a card of the next scenario.
     */
    private void leaveScenario() {
        Mouse.clear();
        if (AbstractDungeon.isScreenUp)
            AbstractDungeon.closeCurrentScreen();
        goTo(Step.NEXT_SCENARIO);
    }

    private void addResult(Map<String, Object> result) {
        logger.info("Result: " + result);
        results.add(result);
        scenarioIndex++;
    }

    private void recordError(Scenario scenario, Throwable t) {
        logger.error("Scenario " + scenario.orison + " failed", t);
        addResult(scenario.result(Scenario.Outcome.ERROR, t.toString()));
    }

    private void goTo(Step next) {
        // The log shows the last step when a run stops.
        logger.info("Step " + step + " -> " + next);
        step = next;
        stableFrames = 0;
        stepDeadline = System.nanoTime() + STEP_LIMIT_NANOS;
    }

    private boolean stable(boolean condition) {
        stableFrames = condition ? stableFrames + 1 : 0;
        if (stableFrames < STABLE_FRAMES)
            return false;
        stableFrames = 0;
        return true;
    }

    /** Does what the Embark button of the character select screen does, with a fixed seed. */
    private static void startRun() {
        CardCrawlGame.chosenCharacter = CHARACTER;
        Settings.seed = SEED;
        Settings.seedSet = true;
        Settings.isDailyRun = false;
        Settings.isTrial = false;
        ModHelper.setModsFalse();
        AbstractDungeon.generateSeeds();
        AbstractDungeon.isAscensionMode = false;
        AbstractDungeon.ascensionLevel = 0;
        CardCrawlGame.mainMenuScreen.isFadingOut = true;
        CardCrawlGame.mainMenuScreen.fadeOutMusic();
    }

    /**
     * True in a room after the dungeon is set up. AbstractDungeon.fadeOut() does nothing while a fade runs, so a
     * room change that starts during a fade never ends.
     */
    private static boolean inDungeon() {
        return CardCrawlGame.mode == GameMode.GAMEPLAY
                && CardCrawlGame.dungeonTransitionScreen == null
                && !AbstractDungeon.isFadingIn
                && !AbstractDungeon.isFadingOut
                && AbstractDungeon.player != null
                && AbstractDungeon.currMapNode != null
                && AbstractDungeon.getCurrRoom() != null;
    }

    /**
     * Gives the player the deck and full HP, then enters a combat as the fight command of the BaseMod console does.
     * The game resets the hand, the piles and the powers when the player enters the combat.
     */
    private void enterCombat(List<AbstractCard> deck) {
        AbstractPlayer player = AbstractDungeon.player;
        player.masterDeck.clear();
        for (AbstractCard card : deck)
            player.masterDeck.addToTop(card);
        player.maxHealth = maxHealth;
        player.currentHealth = maxHealth;
        // The game seeds the random numbers of a room with the floor number. The same floor gives each scenario
        // the same enemy HP and the same shuffle, whatever scenarios come before it.
        AbstractDungeon.floorNum = 0;
        previousRoom = AbstractDungeon.getCurrRoom();
        // When the player leaves a combat, the game removes the first encounter of the list.
        AbstractDungeon.monsterList.add(previousRoom instanceof MonsterRoom ? 1 : 0, ENCOUNTER);
        enterRoom(new MonsterRoom());
    }

    /**
     * Gives the player the relic as the relic command of the BaseMod console does. The relic is taken away before
     * the next scenario makes its deck.
     */
    static void obtainRelic(String id) {
        AbstractPlayer player = AbstractDungeon.player;
        AbstractRelic relic = RelicLibrary.getRelic(id);
        if (!relic.relicId.equals(id))
            throw new IllegalStateException("No relic " + id);
        relic.makeCopy().instantObtain(player, player.relics.size(), true);
        scenarioRelics.add(id);
    }

    private static void loseScenarioRelics() {
        for (String id : scenarioRelics)
            AbstractDungeon.player.loseRelic(id);
        scenarioRelics.clear();
    }

    /** Moves the player into a new room on the map, as a click on a room of the map does. */
    static void enterRoom(AbstractRoom room) {
        MapRoomNode current = AbstractDungeon.currMapNode;
        MapRoomNode node = new MapRoomNode(current.x, current.y);
        node.room = room;
        for (MapEdge edge : current.getEdges())
            node.addEdge(edge);
        AbstractDungeon.nextRoom = node;
        AbstractDungeon.nextRoomTransitionStart();
    }

    private static boolean reached(Scenario.Wait wait) {
        switch (wait) {
            case PLAYER:
                return playerCanAct();
            case GRID:
                return gridOpen();
            case COMBAT_WON:
                return combatEnded();
            case CAMPFIRE:
                return campfireOpen();
            case REST_DONE:
                return restDone();
            case EVENT:
                return eventOpen();
            case CARD_REWARD:
                return cardRewardOpen();
            case REWARDS:
                return rewardsShown();
            default:
                throw new IllegalArgumentException("No wait " + wait);
        }
    }

    /** True when the game waits for the player to play a card in combat. */
    private static boolean playerCanAct() {
        if (!inDungeon())
            return false;
        AbstractRoom room = AbstractDungeon.getCurrRoom();
        GameActionManager actions = AbstractDungeon.actionManager;
        // The game ends the combat some frames after the last enemy dies, and takes no input in those frames.
        return room instanceof MonsterRoom
                && room.phase == AbstractRoom.RoomPhase.COMBAT
                && !room.isBattleEnding()
                && !AbstractDungeon.isScreenUp
                && actions.phase == GameActionManager.Phase.WAITING_ON_USER
                && actions.actions.isEmpty()
                && actions.cardQueue.isEmpty()
                && !actions.turnHasEnded;
    }

    /** True when a card selection screen in a grid is open, for example the screen of Forging. */
    private static boolean gridOpen() {
        return inDungeon()
                && AbstractDungeon.isScreenUp
                && AbstractDungeon.screen == AbstractDungeon.CurrentScreen.GRID;
    }

    /** True when the player can choose an option at a rest site. */
    private static boolean campfireOpen() {
        if (!inDungeon() || !(AbstractDungeon.getCurrRoom() instanceof RestRoom))
            return false;
        CampfireUI campfire = ((RestRoom) AbstractDungeon.getCurrRoom()).campfireUI;
        return campfire != null
                && !CampfireUI.hidden
                && !campfire.somethingSelected
                && !AbstractDungeon.isScreenUp;
    }

    /** True when the player can choose an option of an event, and each card that the event gave is in the deck. */
    private static boolean eventOpen() {
        if (!inDungeon() || AbstractDungeon.isScreenUp)
            return false;
        AbstractEvent event = AbstractDungeon.getCurrRoom().event;
        // An option takes no click until it is shown.
        return event != null
                && event.waitTimer <= 0
                && GenericEventDialog.waitForInput
                && !event.imageEventText.optionList.isEmpty()
                && event.imageEventText.optionList.stream().allMatch(o ->
                        ReflectionHacks.<Float>getPrivate(o, LargeDialogOptionButton.class, "animTimer") <= 0)
                && AbstractDungeon.effectList.stream().noneMatch(e -> e instanceof ShowCardAndObtainEffect);
    }

    /** True when the cards of a reward are at their places. They start on top of each other. */
    private static boolean cardRewardOpen() {
        return inDungeon()
                && AbstractDungeon.isScreenUp
                && AbstractDungeon.screen == AbstractDungeon.CurrentScreen.CARD_REWARD
                && AbstractDungeon.cardRewardScreen.rewardGroup.stream()
                        .allMatch(c -> c.current_x == c.target_x && c.current_y == c.target_y);
    }

    /** True when the combat rewards show after the player won the combat. */
    private static boolean rewardsShown() {
        return inDungeon()
                && AbstractDungeon.getCurrRoom() instanceof MonsterRoom
                && AbstractDungeon.getCurrRoom().isBattleOver
                && AbstractDungeon.screen == AbstractDungeon.CurrentScreen.COMBAT_REWARD;
    }

    /** True when the option that the player chose at a rest site is done, and the player can leave. */
    private static boolean restDone() {
        return inDungeon()
                && AbstractDungeon.getCurrRoom() instanceof RestRoom
                && AbstractDungeon.getCurrRoom().phase == AbstractRoom.RoomPhase.COMPLETE
                && !AbstractDungeon.isScreenUp
                && AbstractDungeon.effectList.stream().noneMatch(e -> e instanceof CampfireSmithEffect);
    }

    /** True when the enemies of the combat died and the game resolved the remaining actions. */
    private static boolean combatEnded() {
        if (!inDungeon())
            return false;
        AbstractRoom room = AbstractDungeon.getCurrRoom();
        GameActionManager actions = AbstractDungeon.actionManager;
        return room instanceof MonsterRoom
                && room.isBattleOver
                && actions.actions.isEmpty()
                && actions.cardQueue.isEmpty();
    }

    private void finish(String status, String error) {
        goTo(Step.DONE);
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("status", status);
        if (error != null)
            report.put("error", error);
        ModInfo orison = findMod("orison");
        // The run script checks that the game loaded the Orison mod that it was given.
        report.put("orisonJar", orison == null || orison.jarURL == null ? null : orison.jarURL.toString());
        report.put("orisonVersion", orison == null || orison.ModVersion == null ? null : orison.ModVersion.toString());
        report.put("suite", suite);
        report.put("only", only);
        report.put("character", CHARACTER.name());
        report.put("seed", SEED);
        report.put("encounter", ENCOUNTER);
        report.put("results", results);
        try (Writer writer = Files.newBufferedWriter(reportPath, StandardCharsets.UTF_8)) {
            new GsonBuilder().setPrettyPrinting().serializeNulls().create().toJson(report, writer);
        } catch (IOException e) {
            logger.error("Cannot write the report to " + reportPath, e);
        }
        Gdx.app.exit();
    }

    private static ModInfo findMod(String id) {
        for (ModInfo info : Loader.MODINFOS)
            if (id.equals(info.ID))
                return info;
        return null;
    }
}
