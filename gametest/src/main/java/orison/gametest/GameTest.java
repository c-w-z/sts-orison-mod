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
import com.megacrit.cardcrawl.actions.GameActionManager;
import com.megacrit.cardcrawl.characters.AbstractPlayer.PlayerClass;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.core.CardCrawlGame.GameMode;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.ModHelper;
import com.megacrit.cardcrawl.helpers.TipTracker;
import com.megacrit.cardcrawl.map.MapEdge;
import com.megacrit.cardcrawl.map.MapRoomNode;
import com.megacrit.cardcrawl.rooms.AbstractRoom;
import com.megacrit.cardcrawl.rooms.MonsterRoom;

import basemod.BaseMod;
import basemod.interfaces.PostInitializeSubscriber;
import basemod.interfaces.PostUpdateSubscriber;

/**
 * Starts a run, enters a combat, plays each scenario of {@link Scenarios} and writes a JSON report. Then it
 * closes the game. tools/gametest/run.mjs starts the game with this mod.
 */
@SpireInitializer
public class GameTest implements PostInitializeSubscriber, PostUpdateSubscriber {

    private static final Logger logger = LogManager.getLogger(GameTest.class);

    /** The path of the JSON report. Without it, the mod does nothing, so a normal game is not taken over. */
    public static final String REPORT_ENV = "ORISON_GAMETEST_REPORT";

    // A fixed seed and character give each build the same run.
    private static final long SEED = 1234567890L;
    private static final PlayerClass CHARACTER = PlayerClass.IRONCLAD;
    // The Cultist only buffs itself on its first turn, so it does not change the state of the player.
    private static final String ENCOUNTER = "Cultist";

    // The game can show a state for one frame between two actions. A state counts only when it stays.
    private static final int STABLE_FRAMES = 30;
    private static final long TIME_LIMIT_NANOS = TimeUnit.MINUTES.toNanos(3);

    private enum Step {
        START_RUN, ENTER_COMBAT, START_SCENARIO, FINISH_SCENARIO, DONE
    }

    private final Path reportPath;
    private final List<Scenario> scenarios = Scenarios.all();
    private final List<Map<String, Object>> results = new ArrayList<>();
    private final long deadline = System.nanoTime() + TIME_LIMIT_NANOS;
    private Step step = Step.START_RUN;
    private int stableFrames = 0;
    private int scenarioIndex = 0;

    private GameTest(Path reportPath) {
        this.reportPath = reportPath;
    }

    public static void initialize() {
        String report = System.getenv(REPORT_ENV);
        if (report == null || report.isEmpty()) {
            logger.warn(REPORT_ENV + " is not set. The gameplay tests do not run.");
            return;
        }
        BaseMod.subscribe(new GameTest(Paths.get(report)));
    }

    @Override
    public void receivePostInitialize() {
        // The tips of a new profile open screens that stop the combat until the player closes them.
        TipTracker.disableAllFtues();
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
            finish("error", t.toString());
        }
    }

    private void update() {
        switch (step) {
            case START_RUN:
                if (stable(CardCrawlGame.mode == GameMode.CHAR_SELECT && CardCrawlGame.mainMenuScreen != null)) {
                    startRun();
                    goTo(Step.ENTER_COMBAT);
                }
                break;
            case ENTER_COMBAT:
                if (stable(inDungeon() && !(AbstractDungeon.getCurrRoom() instanceof MonsterRoom))) {
                    enterCombat();
                    goTo(Step.START_SCENARIO);
                }
                break;
            case START_SCENARIO:
                if (stable(playerCanAct())) {
                    Scenario scenario = scenarios.get(scenarioIndex);
                    logger.info("Scenario " + scenario.orison + (scenario.adv ? " (advanced)" : "") + ": " + scenario.setup);
                    scenario.start();
                    goTo(Step.FINISH_SCENARIO);
                }
                break;
            case FINISH_SCENARIO:
                if (stable(playerCanAct())) {
                    Map<String, Object> result = scenarios.get(scenarioIndex).result();
                    logger.info("Result: " + result);
                    results.add(result);
                    scenarioIndex++;
                    if (scenarioIndex < scenarios.size())
                        goTo(Step.START_SCENARIO);
                    else
                        finish("done", null);
                }
                break;
            default:
                break;
        }
    }

    private void goTo(Step next) {
        // The log shows the last step when a run stops.
        logger.info("Step " + step + " -> " + next);
        step = next;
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

    /** Does what the fight command of the BaseMod console does. */
    private static void enterCombat() {
        AbstractDungeon.monsterList.add(0, ENCOUNTER);
        MapRoomNode current = AbstractDungeon.currMapNode;
        MapRoomNode node = new MapRoomNode(current.x, current.y);
        node.room = new MonsterRoom();
        for (MapEdge edge : current.getEdges())
            node.addEdge(edge);
        AbstractDungeon.nextRoom = node;
        AbstractDungeon.nextRoomTransitionStart();
    }

    /** True when the game waits for the player to play a card in combat. */
    private static boolean playerCanAct() {
        if (!inDungeon())
            return false;
        AbstractRoom room = AbstractDungeon.getCurrRoom();
        GameActionManager actions = AbstractDungeon.actionManager;
        return room instanceof MonsterRoom
                && room.phase == AbstractRoom.RoomPhase.COMBAT
                && !room.isBattleOver
                && !AbstractDungeon.isScreenUp
                && actions.phase == GameActionManager.Phase.WAITING_ON_USER
                && actions.actions.isEmpty()
                && actions.cardQueue.isEmpty()
                && !actions.turnHasEnded;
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
