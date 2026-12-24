package orison.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.actions.common.DiscardSpecificCardAction;
import com.megacrit.cardcrawl.actions.common.InstantKillAction;
import com.megacrit.cardcrawl.actions.utility.NewQueueCardAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.AbstractCard.CardType;
import com.megacrit.cardcrawl.cards.CardGroup;
import com.megacrit.cardcrawl.cards.colorless.BandageUp;
import com.megacrit.cardcrawl.cards.red.Anger;
import com.megacrit.cardcrawl.cards.red.Bash;
import com.megacrit.cardcrawl.cards.red.Cleave;
import com.megacrit.cardcrawl.cards.red.Defend_Red;
import com.megacrit.cardcrawl.cards.red.IronWave;
import com.megacrit.cardcrawl.cards.red.Strike_Red;
import com.megacrit.cardcrawl.cards.status.Wound;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.AbstractCreature;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.events.AbstractEvent;
import com.megacrit.cardcrawl.events.exordium.Mushrooms;
import com.megacrit.cardcrawl.helpers.CardLibrary;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.neow.NeowRoom;
import com.megacrit.cardcrawl.powers.AbstractPower;
import com.megacrit.cardcrawl.powers.ArtifactPower;
import com.megacrit.cardcrawl.powers.DuplicationPower;
import com.megacrit.cardcrawl.powers.PoisonPower;
import com.megacrit.cardcrawl.powers.StrengthPower;
import com.megacrit.cardcrawl.powers.ThornsPower;
import com.megacrit.cardcrawl.powers.VulnerablePower;
import com.megacrit.cardcrawl.powers.WeakPower;
import com.megacrit.cardcrawl.relics.AbstractRelic;
import com.megacrit.cardcrawl.rewards.RewardItem;
import com.megacrit.cardcrawl.rooms.AbstractRoom;
import com.megacrit.cardcrawl.rooms.CampfireUI;
import com.megacrit.cardcrawl.rooms.EventRoom;
import com.megacrit.cardcrawl.rooms.MonsterRoom;
import com.megacrit.cardcrawl.rooms.MonsterRoomBoss;
import com.megacrit.cardcrawl.rooms.MonsterRoomElite;
import com.megacrit.cardcrawl.rooms.RestRoom;
import com.megacrit.cardcrawl.rooms.ShopRoom;
import com.megacrit.cardcrawl.rooms.TreasureRoom;
import com.megacrit.cardcrawl.saveAndContinue.SaveFile;
import com.megacrit.cardcrawl.ui.buttons.LargeDialogOptionButton;
import com.megacrit.cardcrawl.ui.campfire.AbstractCampfireOption;
import com.megacrit.cardcrawl.ui.campfire.SmithOption;
import com.megacrit.cardcrawl.ui.panels.EnergyPanel;

import basemod.ReflectionHacks;
import basemod.abstracts.AbstractCardModifier;
import basemod.helpers.CardModifierManager;
import orison.core.OrisonMod;
import orison.core.abstracts.AbstractOrison;
import orison.core.abstracts.AbstractOrison.UseType;
import orison.core.configs.JsonConfig;
import orison.core.configs.JsonConfig.Preset;
import orison.core.configs.JsonConfigData;
import orison.core.configs.PresetMenu;
import orison.core.configs.PresetMenu.Column;
import orison.core.interfaces.OrisonExtension;
import orison.core.libs.OrisonGiver;
import orison.core.libs.OrisonLib;
import orison.core.libs.OrisonOffer;
import orison.core.rewards.RandomAdvOrisonReward;
import orison.core.rewards.RandomOrisonReward;
import orison.extensions.vanilla.events.LexEvent;
import orison.extensions.vanilla.events.NourishingMother;
import orison.utils.OrisonHelper;

/**
 * The scenarios that GameTest plays, in order. The classic suite expects the default values of v3.4.0, which the
 * Classic preset keeps. The custom suite expects the values that its scenarios save, or the values of the Balanced
 * preset. Each scenario checks each effect in the English description of its Orison.
 */
public final class Scenarios {

    private Scenarios() {
    }

    /** The scenarios of a suite of the run script: "classic" or "custom". */
    public static List<Scenario> suite(String name) {
        switch (name) {
            case "classic":
                return classic();
            case "custom":
                return custom();
            default:
                throw new IllegalArgumentException("No suite " + name);
        }
    }

    /** The scenarios with the default settings of the build. */
    private static List<Scenario> classic() {
        List<Scenario> all = new ArrayList<>();
        for (boolean adv : new boolean[] { false, true }) {
            int x = adv ? 2 : 1;
            all.add(bastion(adv, 5 * x));
            all.add(burst(adv, 2 * x));
            all.add(computation(adv, x));
            all.add(drain(adv, x));
            all.add(echo(adv, x, 5 * x));
            all.add(finesse(adv, x));
            all.addAll(forging(adv));
            all.add(healing(adv, x));
            all.add(insight(adv, x));
            all.add(might(adv, x));
            all.add(mirror(adv, x));
            all.add(prepare(adv, x));
            all.add(resistance(adv, x));
            all.add(spike(adv, 3 * x, adv ? 3 : 1));
            all.add(toxin(adv, 3 * x, adv ? 2 : 0));
            all.add(vulnerable(adv, x));
            all.add(weakness(adv, x));
            all.add(birth(adv, 1, adv ? 1 : 0));
            all.add(lexGenis(adv, adv ? 1 : 0));
            all.add(lexVolis(adv, adv ? 1 : 0));
        }
        all.add(deusExMachinaOldOrison());
        all.add(deusExMachinaNewOrison());
        all.add(deusExMachinaPreviewOrison());
        all.add(deusExMachinaReplacement());
        all.add(advancedRewardRarity());
        all.add(rewardWithoutReplacement());
        all.add(rewardsOfRooms());
        all.add(rewardsWithRelics());
        all.add(rewardOfCombat());
        all.add(settingKeepsOldOrison());
        all.add(nourishingMother(false, 1));
        all.add(nourishingMother(true, 2));
        all.add(nourishingMotherWithoutCard());
        all.add(lexEvent("LexGenis", 0, "[Bash: LexGenis]", 80, 0, 8, "Bash"));
        all.add(lexEvent("LexVolis", 1, "[Bash: LexVolis]", 80, 0, 8, "Bash"));
        all.add(lexEvent("LexGenis", 2, "[Bash: LexGenis, Strike: LexVolis]", 80, 0, 40, "Bash", "Strike"));
        // The player pays the loss that the option shows, not 10% of the new Max HP.
        all.add(lexEvent("LexGenis", 0, "[Bash: LexGenis]", 80, 5, 8, "Bash"));
        // The player keeps 1 Max HP.
        all.add(lexEvent("LexGenis", 0, "[Bash: LexGenis]", 1, 0, 0, "Bash"));
        all.add(lexEventLocked(1, "[enabled, enabled, disabled, enabled]"));
        all.add(lexEventLocked(0, "[disabled, disabled, disabled, enabled]"));
        return all;
    }

    /* ========== Events ========== */

    /** The event shows each card that can have an Orison, and attaches Birth to the card that the player clicks. */
    private static Scenario nourishingMother(boolean adv, int curses) {
        String option = adv ? "Bottoms Up" : "Take a Sip";
        String setup = "Deck: Wound, Strike, Bash, Anger with Birth, Cleave. Win the combat. In the event Nourishing"
                + " Mother, click " + option + ", then the Cleave";
        String expected = "Options [enabled, enabled, enabled], choices [Anger, Bash, Cleave, Strike], cards with an"
                + " Orison [Anger: Birth (advanced: " + yesNo(adv) + "), Cleave: Birth (advanced: " + yesNo(adv)
                + ")], Curses +" + curses;
        return new Scenario("event", "Birth", adv, setup, expected)
                .deck(s -> new ArrayList<>(Arrays.asList(new Wound(), new Strike_Red(), new Bash(),
                        withOrison(s, new Anger()), new Cleave())))
                .step(s -> winCombat())
                .afterCombat(s -> GameTest.enterRoom(new TestEventRoom(NourishingMother::new)))
                .atEvent(s -> {
                    s.observe("options", eventOptions());
                    clickEventOption(adv ? 0 : 1);
                })
                .onGrid(s -> {
                    List<AbstractCard> grid = AbstractDungeon.gridSelectScreen.targetGroup.group;
                    s.observe("choices", sorted(grid.stream().map(c -> c.originalName).collect(Collectors.toList())));
                    Mouse.click(choice(grid, "Cleave"));
                })
                .actualAtEvent(s -> {
                    CardGroup deck = player().masterDeck;
                    return "Options " + s.get("options") + ", choices " + s.get("choices") + ", cards with an Orison "
                            + sorted(deck.group.stream().filter(Scenarios::hasOrison)
                                    .map(c -> c.originalName + ": " + orisonOf(c).id.replaceFirst("^.*:", "")
                                            + " (advanced: " + yesNo(orisonOf(c).adv) + ")")
                                    .collect(Collectors.toList()))
                            + ", Curses " + signed(count(deck, c -> c.type == CardType.CURSE));
                });
    }

    /** With no card that can have an Orison, the options that attach one do nothing, and the player can leave. */
    private static Scenario nourishingMotherWithoutCard() {
        String setup = "Deck: 5 Wound. Win the combat. In the event Nourishing Mother, click the first and the second"
                + " option";
        return new Scenario("event", "Birth", false, setup,
                "Options [disabled, disabled, enabled], Curses +0")
                .deck(s -> {
                    List<AbstractCard> deck = new ArrayList<>();
                    for (int i = 0; i < 5; i++)
                        deck.add(new Wound());
                    return deck;
                })
                .step(s -> winCombat())
                .afterCombat(s -> GameTest.enterRoom(new TestEventRoom(NourishingMother::new)))
                .atEvent(s -> {
                    s.observe("options", eventOptions());
                    clickEventOption(0);
                    clickEventOption(1);
                })
                .actualAtEvent(s -> "Options " + eventOptions() + ", Curses "
                        + signed(count(player().masterDeck, c -> c.type == CardType.CURSE)));
    }

    /**
     * The first options of the event attach one Orison each, and the next option attaches all of them.
     *
     * @param maxHp the Max HP when the player goes into the event
     * @param maxHpGain the Max HP that the player gains in the event before the click
     * @param picks the card to click in each selection screen. A card that got an Orison is no choice in the next one
     */
    private static Scenario lexEvent(String orison, int option, String orisons, int maxHp, int maxHpGain,
            int maxHpLoss, String... picks) {
        String setup = "Deck: Wound, Strike, Bash with Bastion, Anger. Win the combat. Go into the Lex event with "
                + maxHp + " Max HP" + (maxHpGain > 0 ? ", gain " + maxHpGain + " Max HP" : "") + ", click option "
                + (option + 1) + ", then " + String.join(", then ", picks);
        String expected = "Options [enabled, enabled, enabled, enabled], choices "
                + (picks.length == 1 ? "[[Anger, Bash, Strike]]" : "[[Anger, Bash, Strike], [Anger, Strike]]")
                + ", Orisons " + orisons + ", shown Max HP loss " + maxHpLoss + ", real Max HP loss " + maxHpLoss;
        Scenario scenario = new Scenario("event", orison, false, setup, expected)
                .deck(s -> {
                    AbstractCard bash = new Bash();
                    CardModifierManager.addModifier(bash, OrisonLib.getOrison(OrisonMod.makeID("Bastion"), false));
                    return new ArrayList<>(Arrays.asList(new Wound(), new Strike_Red(), bash, new Anger()));
                })
                .step(s -> winCombat())
                .afterCombat(s -> {
                    player().maxHealth = maxHp;
                    player().currentHealth = maxHp;
                    GameTest.enterRoom(new TestEventRoom(LexEvent::new));
                })
                .atEvent(s -> {
                    s.observe("options", eventOptions());
                    s.save("choices", new ArrayList<String>());
                    // The loss is the only number in the text of the option. The text also holds color codes.
                    s.save("shown", eventOption(option).msg.replaceAll("\\[#[^\\]]*\\]", "").replaceAll("\\D", ""));
                    if (maxHpGain > 0)
                        player().increaseMaxHp(maxHpGain, false);
                    s.save("max HP", player().maxHealth);
                    clickEventOption(option);
                });
        for (String pick : picks)
            scenario.onGrid(s -> {
                List<AbstractCard> grid = AbstractDungeon.gridSelectScreen.targetGroup.group;
                s.<List<String>>get("choices")
                        .add(sorted(grid.stream().map(c -> c.originalName).collect(Collectors.toList())));
                Mouse.click(choice(grid, pick));
            });
        return scenario.actualAtEvent(s -> "Options " + s.get("options") + ", choices " + s.get("choices")
                + ", Orisons " + sorted(player().masterDeck.group.stream().filter(Scenarios::hasOrison)
                        .map(c -> c.originalName + ": " + orisonOf(c).id.replaceFirst("^.*:", ""))
                        .collect(Collectors.toList()))
                + ", shown Max HP loss " + s.get("shown") + ", real Max HP loss "
                + (s.getInt("max HP") - player().maxHealth));
    }

    /** An option is locked when the deck has fewer cards that can have an Orison than the option attaches Orisons. */
    private static Scenario lexEventLocked(int strikes, String options) {
        String setup = "Deck: 5 Wound, " + strikes + " Strike. Win the combat. Go into the Lex event";
        return new Scenario("event", "LexGenis", false, setup, "Options " + options)
                .deck(s -> {
                    List<AbstractCard> deck = new ArrayList<>();
                    for (int i = 0; i < 5; i++)
                        deck.add(new Wound());
                    for (int i = 0; i < strikes; i++)
                        deck.add(new Strike_Red());
                    return deck;
                })
                .step(s -> winCombat())
                .afterCombat(s -> GameTest.enterRoom(new TestEventRoom(LexEvent::new)))
                .actualAtEvent(s -> "Options " + eventOptions());
    }

    private static String eventOptions() {
        return AbstractDungeon.getCurrRoom().event.imageEventText.optionList.stream()
                .map(o -> o.isDisabled ? "disabled" : "enabled").collect(Collectors.toList()).toString();
    }

    private static LargeDialogOptionButton eventOption(int index) {
        return AbstractDungeon.getCurrRoom().event.imageEventText.optionList.get(index);
    }

    private static void clickEventOption(int index) {
        Mouse.click(eventOption(index).hb);
    }

    /**
     * A room with the event that the scenario gives. It does what an event without a combat needs from EventRoom. The
     * game replaces an EventRoom that the player enters with a room that it rolls, so this class does not extend
     * EventRoom.
     */
    private static final class TestEventRoom extends AbstractRoom {
        private final Supplier<AbstractEvent> newEvent;

        TestEventRoom(Supplier<AbstractEvent> newEvent) {
            this.newEvent = newEvent;
            phase = RoomPhase.EVENT;
            mapSymbol = "?";
            mapImg = ImageMaster.MAP_NODE_EVENT;
            mapImgOutline = ImageMaster.MAP_NODE_EVENT_OUTLINE;
        }

        @Override
        public void onPlayerEntry() {
            AbstractDungeon.overlayMenu.proceedButton.hide();
            event = newEvent.get();
            event.onEnterRoom();
        }

        @Override
        public void update() {
            super.update();
            if (!AbstractDungeon.isScreenUp)
                event.update();
        }

        @Override
        public void render(SpriteBatch sb) {
            if (event != null)
                event.render(sb);
            super.render(sb);
            // The game draws the dialog itself only in an EventRoom, a NeowRoom and a VictoryRoom.
            renderEventTexts(sb);
        }
    }

    /* ========== Settings ========== */

    /**
     * The settings for the cards that an Orison can be attached to limit only new Orisons. A save takes the Orisons
     * from the deck and adds them again in the same way as a load.
     */
    private static Scenario settingKeepsOldOrison() {
        String setup = "Deck: Bandage Up with the Orison and 4 Defend. Do not allow Orisons on Colorless cards. Copy"
                + " the Bandage Up, make a save, and give a random Orison to a new Bandage Up";
        String expected = "Orison on the copy: yes, in the deck after the save: yes, on the new card: no";
        return new Scenario("common", "Bastion", false, setup, expected)
                .deck(s -> deck(withOrison(s, new BandageUp()), 4))
                .step(s -> {
                    AbstractCard card = find(player().masterDeck, Scenarios::hasOrison);
                    boolean old = JsonConfig.getConfig().CAN_ATTACH_ON_COLORLESS;
                    try {
                        JsonConfig.edit(c -> c.CAN_ATTACH_ON_COLORLESS = false);
                        String copy = yesNo(hasOrison(card.makeStatEquivalentCopy()));
                        new SaveFile(SaveFile.SaveType.ENTER_ROOM);
                        AbstractCard newCard = new BandageUp();
                        OrisonGiver.attachRandom(newCard);
                        s.save("result", "Orison on the copy: " + copy + ", in the deck after the save: "
                                + yesNo(hasOrison(card)) + ", on the new card: " + yesNo(hasOrison(newCard)));
                    } finally {
                        JsonConfig.edit(c -> c.CAN_ATTACH_ON_COLORLESS = old);
                    }
                })
                .actual(s -> s.get("result"));
    }

    /* ========== Relics ========== */

    // The suite is made when the mod loads, before the game can load a relic class, so the IDs do not come from the
    // relic classes.
    private static final String APRIL_TRIBUTE = OrisonMod.makeID("AprilTribute");
    private static final String BURIAL_GROUNDS_SIGHS = OrisonMod.makeID("BurialGroundsSighs");
    private static final String DEUS_EX_MACHINA = OrisonMod.makeID("DeusExMachina");
    private static final String RE_EVOLUTION = OrisonMod.makeID("ReEvolution");
    private static final String TWISTED_TWINS_BLACK = OrisonMod.makeID("TwistedTwinsBlack");
    private static final String TWISTED_TWINS_WHITE = OrisonMod.makeID("TwistedTwinsWhite");
    private static final String UNSTAINED_CHRONICLE = OrisonMod.makeID("UnstainedChronicle");

    /**
     * Deus Ex Machina makes each Orison that the player gets Advanced. An Orison that the player had before the
     * relic keeps its form: in the combat, where the game plays copies of the deck, and in the deck after the game
     * saves.
     */
    private static Scenario deusExMachinaOldOrison() {
        String setup = "Deck: Strike with the Orison and 4 Defend. Then get Deus Ex Machina. Play the Strike. Win the"
                + " combat, so that the game saves";
        String expected = "Advanced in the combat: no, Block +5, advanced in the deck after the save: no";
        return new Scenario("common", "Bastion", false, setup, expected)
                .deck(s -> deck(withOrison(s, new Strike_Red()), 4))
                .relics(DEUS_EX_MACHINA)
                .step(s -> {
                    AbstractCard card = find(player().hand, Scenarios::hasOrison);
                    s.observe("combat", yesNo(orisonOf(card).adv));
                    s.save("block", player().currentBlock);
                    queue(card);
                })
                .step(s -> {
                    s.observe("block", signed(player().currentBlock - s.getInt("block")));
                    for (AbstractMonster m : AbstractDungeon.getMonsters().monsters)
                        AbstractDungeon.actionManager.addToBottom(new InstantKillAction(m));
                })
                .actualAtRewards(s -> "Advanced in the combat: " + s.get("combat") + ", Block " + s.get("block")
                        + ", advanced in the deck after the save: "
                        + yesNo(orisonOf(find(player().masterDeck, Scenarios::hasOrison)).adv));
    }

    /**
     * An Orison that the player gets with Deus Ex Machina is Advanced. Unstained Chronicle gives a random Orison to
     * each card that the player gets.
     */
    private static Scenario deusExMachinaNewOrison() {
        String setup = "Get Unstained Chronicle, then Deus Ex Machina. Get an Anger";
        return new Scenario("common", "Bastion", false, setup, "Anger has an Orison: yes, advanced: yes")
                .relics(UNSTAINED_CHRONICLE, DEUS_EX_MACHINA)
                .step(s -> {
                    AbstractCard card = newCard("Anger");
                    obtainCard(card);
                    s.save("card", card);
                })
                .actual(s -> {
                    AbstractCard card = s.get("card");
                    if (!player().masterDeck.group.contains(card))
                        return "Anger is not in the deck";
                    AbstractOrison orison = hasOrison(card) ? orisonOf(card) : null;
                    return "Anger has an Orison: " + yesNo(orison != null) + ", advanced: "
                            + yesNo(orison != null && orison.adv);
                });
    }

    /**
     * Unstained Chronicle adds an Orison to each card of a card reward, before the player takes one. The player can
     * get Deus Ex Machina from the same reward screen before the card, so the Orison of the card that the player
     * takes is Advanced. An Orison that the card had before the preview keeps its form.
     */
    private static Scenario deusExMachinaPreviewOrison() {
        String setup = "Get Unstained Chronicle. A card reward shows an Anger and a Cleave with the Orison. Get Deus"
                + " Ex Machina. Get the Anger and the Cleave";
        String expected = "Anger: advanced in the reward no, in the deck yes. Cleave: advanced in the deck no";
        return new Scenario("common", "Bastion", false, setup, expected)
                .relics(UNSTAINED_CHRONICLE)
                .step(s -> {
                    AbstractCard anger = newCard("Anger");
                    AbstractCard cleave = withOrison(s, newCard("Cleave"));
                    // What AbstractDungeon.getRewardCards() does for each card of the reward.
                    for (AbstractCard c : Arrays.asList(anger, cleave))
                        for (AbstractRelic r : player().relics)
                            r.onPreviewObtainCard(c);
                    if (!hasOrison(anger))
                        throw new IllegalStateException("Unstained Chronicle added no Orison to the Anger");
                    s.observe("reward", yesNo(orisonOf(anger).adv));
                    GameTest.obtainRelic(DEUS_EX_MACHINA);
                    obtainCard(anger);
                    obtainCard(cleave);
                    s.save("anger", anger);
                    s.save("cleave", cleave);
                })
                .actual(s -> "Anger: advanced in the reward " + s.get("reward") + ", in the deck "
                        + yesNo(orisonOf(s.get("anger")).adv) + ". Cleave: advanced in the deck "
                        + yesNo(orisonOf(s.get("cleave")).adv));
    }

    /**
     * An Orison reward can replace the Orison of a card when the deck has too few cards without one. With Deus Ex
     * Machina, each new Orison is Advanced, so a new Orison with the ID of an Advanced old one changes nothing.
     */
    private static Scenario deusExMachinaReplacement() {
        int cards = 60;
        String setup = "Get Deus Ex Machina. Deck: " + cards + " Strike with the Orison. Roll an Orison reward for "
                + cards + " cards and claim it";
        String expected = "New Orisons " + cards + ", Advanced " + cards + ", with the ID of the old Orison 0";
        return new Scenario("common", "Bastion", true, setup, expected)
                .deck(s -> {
                    List<AbstractCard> deck = new ArrayList<>();
                    for (int i = 0; i < cards; i++)
                        deck.add(withOrison(s, new Strike_Red()));
                    return deck;
                })
                .relics(DEUS_EX_MACHINA)
                .step(s -> {
                    RandomOrisonReward reward = new RandomOrisonReward(cards, 0F);
                    reward.claimReward();
                    int advanced = 0;
                    int sameId = 0;
                    for (OrisonOffer offer : reward.offers) {
                        if (offer.orison.adv)
                            advanced++;
                        if (offer.orison.id.equals(orisonOf(offer.card).id))
                            sameId++;
                    }
                    s.save("result", "New Orisons " + reward.offers.size() + ", Advanced " + advanced
                            + ", with the ID of the old Orison " + sameId);
                })
                .actual(s -> s.get("result"));
    }

    /**
     * The Orison reward that ReEvolution adds after an Elite fight draws from the Advanced pool. It uses the rarity
     * that the settings screen sets, which is the rarity of the normal form. An Advanced Orison can replace the normal
     * form of the same Orison. The scenario puts the rarities back.
     */
    private static Scenario advancedRewardRarity() {
        int cards = 5;
        int normalBastions = 2;
        String setup = "Rarity: Bastion 1, each other common Orison 0. Deck: " + cards + " Strike, " + normalBastions
                + " of them with a normal Bastion. Roll an Advanced Orison reward for " + cards + " cards";
        String expected = "New Orisons " + cards + ", Bastion " + cards + ", Advanced " + cards;
        return new Scenario("common", "Bastion", true, setup, expected)
                .deck(s -> {
                    List<AbstractCard> deck = new ArrayList<>();
                    for (int i = 0; i < cards; i++) {
                        AbstractCard strike = new Strike_Red();
                        if (i < normalBastions)
                            CardModifierManager.addModifier(strike, OrisonLib.getOrison(s.newOrison().id, false));
                        deck.add(strike);
                    }
                    return deck;
                })
                .step(s -> {
                    String bastion = s.newOrison().id;
                    withOnlyRarity(bastion, () -> {
                        List<OrisonOffer> offers = new RandomAdvOrisonReward(cards).offers;
                        int bastions = 0;
                        int advanced = 0;
                        for (OrisonOffer offer : offers) {
                            if (offer.orison.id.equals(bastion))
                                bastions++;
                            if (offer.orison.adv)
                                advanced++;
                        }
                        s.save("result", "New Orisons " + offers.size() + ", Bastion " + bastions + ", Advanced "
                                + advanced);
                    });
                })
                .actual(s -> s.get("result"));
    }

    /**
     * A card whose Orison no other Orison can replace takes no place in an Orison reward. The other cards of the deck
     * still make a reward.
     */
    private static Scenario rewardWithoutReplacement() {
        String setup = "Rarity: Bastion 1, each other common Orison 0. Deck: Strike, 8 Defend with Bastion, Cleave with"
                + " Burst. Roll an Orison reward for 3 cards. Then take the Strike and the Cleave out of the deck and"
                + " roll a reward again";
        String expected = "In the rewards: yes, options [Cleave: Bastion, Strike: Bastion]; without the Strike and the"
                + " Cleave: no";
        return new Scenario("common", "Bastion", false, setup, expected)
                .deck(s -> {
                    List<AbstractCard> deck = new ArrayList<>();
                    deck.add(new Strike_Red());
                    for (int i = 0; i < 8; i++)
                        deck.add(withOrison(s, new Defend_Red()));
                    AbstractCard cleave = new Cleave();
                    CardModifierManager.addModifier(cleave, OrisonLib.getOrison(OrisonMod.makeID("Burst"), false));
                    deck.add(cleave);
                    return deck;
                })
                .step(s -> withOnlyRarity(s.newOrison().id, () -> {
                    RandomOrisonReward reward = new RandomOrisonReward(3, 0F);
                    s.observe("in the rewards", yesNo(reward.canAddToRewards()));
                    List<String> options = new ArrayList<>();
                    for (OrisonOffer offer : reward.offers)
                        options.add(offer.card.originalName + ": " + offer.orison.id.replaceFirst("^.*:", ""));
                    s.save("options", sorted(options));
                    player().masterDeck.group.removeIf(c -> !c.cardID.equals(Defend_Red.ID));
                    s.save("again", yesNo(new RandomOrisonReward(3, 0F).canAddToRewards()));
                }))
                .actual(s -> "In the rewards: " + s.get("in the rewards") + ", options " + s.get("options")
                        + "; without the Strike and the Cleave: " + s.get("again"));
    }

    /** Runs the action with the rarity 1 for one common Orison and 0 for the others. Then it puts the rarities back. */
    private static void withOnlyRarity(String id, Runnable action) {
        List<AbstractOrison> commons = new ArrayList<>();
        for (OrisonExtension e : OrisonMod.orisonExtensions)
            e.addCommonOrisonsToPool(commons, false);
        Map<AbstractOrison, Float> rarities = new HashMap<>();
        for (AbstractOrison o : commons)
            rarities.put(o, o.getRarity());
        try {
            for (AbstractOrison o : commons)
                o.saveRarity(o.id.equals(id) ? 1F : 0F);
            action.run();
        } finally {
            rarities.forEach(AbstractOrison::saveRarity);
        }
    }

    /**
     * Makes the combat rewards in each type of room. The advanced chances differ between the types, so a room with the
     * settings of another type fails.
     */
    private static Scenario rewardsOfRooms() {
        String setup = "Get ReEvolution. Drop chance 1. Advanced chance: monster 1, elite 0, boss 1, treasure 0. Make"
                + " the combat rewards in each type of room. Then set the drop chances of an elite and a boss to 0 and"
                + " make their rewards";
        String expected = "Monster: 3 (3 Advanced); elite: 3 (0 Advanced), 3 (3 Advanced); boss: 3 (3 Advanced);"
                + " treasure: 3 (0 Advanced); combat in an event: 3 (3 Advanced); combat in an event without card"
                + " rewards: none; combat in a room of another mod: 3 (3 Advanced); room of another mod: none;"
                + " Neow: none; rest site: none; shop: none; elite with drop chance 0: 3 (3 Advanced); boss with drop"
                + " chance 0: none";
        return new Scenario("common", "Bastion", false, setup, expected)
                .relics(RE_EVOLUTION)
                .step(s -> withDrops(c -> setDrops(c, 1F, 1F, 1F, 0F, 1F, 1F, 1F, 0F),
                        () -> s.save("rooms", "Monster: " + rewardsAfterCombatIn(new MonsterRoom())
                                + "; elite: " + rewardsAfterCombatIn(new MonsterRoomElite())
                                + "; boss: " + rewardsAfterCombatIn(new MonsterRoomBoss())
                                + "; treasure: " + rewardsIn(new TreasureRoom())
                                + "; combat in an event: " + rewardsAfterCombatIn(eventRoom(false))
                                + "; combat in an event without card rewards: " + rewardsAfterCombatIn(eventRoom(true))
                                + "; combat in a room of another mod: " + rewardsAfterCombatIn(new OtherModRoom())
                                + "; room of another mod: " + rewardsIn(new OtherModRoom())
                                + "; Neow: " + rewardsIn(new NeowRoom(true))
                                + "; rest site: " + rewardsIn(new RestRoom())
                                + "; shop: " + rewardsIn(new ShopRoom()))))
                // With the settings of the first step, a boss gives the same rewards as a monster.
                .step(s -> withDrops(c -> setDrops(c, 1F, 1F, 0F, 0F, 0F, 1F, 1F, 0F),
                        () -> s.save("chance 0", "elite with drop chance 0: "
                                + rewardsAfterCombatIn(new MonsterRoomElite())
                                + "; boss with drop chance 0: " + rewardsAfterCombatIn(new MonsterRoomBoss()))))
                .actual(s -> s.get("rooms") + "; " + s.get("chance 0"));
    }

    /** Gets the relics one after the other. Each relic changes the reward in a different way. */
    private static Scenario rewardsWithRelics() {
        String setup = "Drop chance 0. Make the combat rewards in a monster room with no relic, then get Burial Ground's"
                + " Sighs, Twisted Twins: White and Twisted Twins: Black, and make the rewards after each relic";
        String expected = "No relic: none; Sighs: 3 (0 Advanced), treasure: none; White: 4 (0 Advanced);"
                + " Black: 2 (0 Advanced)";
        return new Scenario("common", "Bastion", false, setup, expected)
                .step(s -> withDrops(c -> setDrops(c, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F), () -> {
                    String result = "No relic: " + rewardsAfterCombatIn(new MonsterRoom());
                    GameTest.obtainRelic(BURIAL_GROUNDS_SIGHS);
                    result += "; Sighs: " + rewardsAfterCombatIn(new MonsterRoom()) + ", treasure: "
                            + rewardsIn(new TreasureRoom());
                    GameTest.obtainRelic(TWISTED_TWINS_WHITE);
                    result += "; White: " + rewardsAfterCombatIn(new MonsterRoom());
                    GameTest.obtainRelic(TWISTED_TWINS_BLACK);
                    result += "; Black: " + rewardsAfterCombatIn(new MonsterRoom());
                    s.save("result", result);
                }))
                .actual(s -> s.get("result"));
    }

    /**
     * Wins a real combat, so the game itself marks the end of the combat and opens the reward screen. Then the player
     * clicks a card of the Orison reward.
     */
    private static Scenario rewardOfCombat() {
        return new Scenario("common", "Bastion", false,
                "Get Burial Ground's Sighs. Win the combat. In the Orison reward, click the second card",
                "Orison rewards: 3 (0 Advanced), after the click: none, options on their cards: [no, yes, no]")
                .relics(BURIAL_GROUNDS_SIGHS)
                .step(s -> winCombat())
                .atRewards(s -> {
                    s.observe("rewards", orisonRewards());
                    RandomOrisonReward reward = (RandomOrisonReward) AbstractDungeon.combatRewardScreen.rewards.stream()
                            .filter(r -> r instanceof RandomOrisonReward).findFirst()
                            .orElseThrow(() -> new IllegalStateException("No Orison reward"));
                    s.save("offers", reward.offers);
                    // What the game does when the player clicks the reward.
                    reward.claimReward();
                })
                .onCardReward(s -> Mouse.click(AbstractDungeon.cardRewardScreen.rewardGroup.get(1)))
                .actualAtRewards(s -> "Orison rewards: " + s.get("rewards") + ", after the click: " + orisonRewards()
                        + ", options on their cards: " + s.<List<OrisonOffer>>get("offers").stream()
                                .map(offer -> yesNo(OrisonHelper.getOrisons(offer.card).contains(offer.orison)))
                                .collect(Collectors.toList()));
    }

    /** Runs the action with changed drop settings. Then it puts the settings, the room and the reward screen back. */
    private static void withDrops(Consumer<JsonConfigData> change, Runnable action) {
        JsonConfigData old = JsonConfig.getConfig().copy();
        AbstractRoom oldRoom = AbstractDungeon.currMapNode.room;
        try {
            JsonConfig.edit(change);
            action.run();
        } finally {
            AbstractDungeon.currMapNode.room = oldRoom;
            AbstractDungeon.combatRewardScreen.rewards.clear();
            AbstractDungeon.overlayMenu.proceedButton.hide();
            JsonConfig.edit(c -> setDrops(c,
                    old.MONSTER_DROP_ORISON_CHANCE, old.MONSTER_DROP_ORISON_ADV_CHANCE,
                    old.ELITE_DROP_ORISON_CHANCE, old.ELITE_DROP_ORISON_ADV_CHANCE,
                    old.BOSS_DROP_ORISON_CHANCE, old.BOSS_DROP_ORISON_ADV_CHANCE,
                    old.TREASURE_DROP_ORISON_CHANCE, old.TREASURE_DROP_ORISON_ADV_CHANCE));
        }
    }

    private static void setDrops(JsonConfigData config, float monster, float monsterAdv, float elite, float eliteAdv,
            float boss, float bossAdv, float treasure, float treasureAdv) {
        config.MONSTER_DROP_ORISON_CHANCE = monster;
        config.MONSTER_DROP_ORISON_ADV_CHANCE = monsterAdv;
        config.ELITE_DROP_ORISON_CHANCE = elite;
        config.ELITE_DROP_ORISON_ADV_CHANCE = eliteAdv;
        config.BOSS_DROP_ORISON_CHANCE = boss;
        config.BOSS_DROP_ORISON_ADV_CHANCE = bossAdv;
        config.TREASURE_DROP_ORISON_CHANCE = treasure;
        config.TREASURE_DROP_ORISON_ADV_CHANCE = treasureAdv;
    }

    /** The room of an event that can start a combat. The room stays an EventRoom in the combat. */
    private static AbstractRoom eventRoom(boolean noCardsInRewards) {
        EventRoom room = new EventRoom();
        room.event = new Mushrooms();
        room.event.noCardsInRewards = noCardsInRewards;
        return room;
    }

    /** A room class that Orison does not know. */
    private static final class OtherModRoom extends AbstractRoom {
        @Override
        public void onPlayerEntry() {}
    }

    private static String rewardsAfterCombatIn(AbstractRoom room) {
        room.isBattleOver = true;
        return rewardsIn(room);
    }

    private static String rewardsIn(AbstractRoom room) {
        AbstractDungeon.currMapNode.room = room;
        AbstractDungeon.combatRewardScreen.setupItemReward();
        return orisonRewards();
    }

    /** The number of Orisons in each Orison reward of the combat reward screen. */
    private static String orisonRewards() {
        List<String> rewards = new ArrayList<>();
        for (RewardItem reward : AbstractDungeon.combatRewardScreen.rewards) {
            if (!(reward instanceof RandomOrisonReward))
                continue;
            List<OrisonOffer> offers = ((RandomOrisonReward) reward).offers;
            rewards.add(offers.size() + " (" + offers.stream().filter(o -> o.orison.adv).count() + " Advanced)");
        }
        return rewards.isEmpty() ? "none" : String.join(", ", rewards);
    }

    /** What ShowCardAndObtainEffect and FastCardObtainEffect do when their card gets to the deck. */
    private static void obtainCard(AbstractCard card) {
        for (AbstractRelic r : player().relics)
            r.onObtainCard(card);
        AbstractDungeon.getCurrRoom().souls.obtain(card, true);
        for (AbstractRelic r : player().relics)
            r.onMasterDeckChange();
    }

    /**
     * The scenarios with custom settings. Each scenario saves the custom settings of both forms of its Orison, then
     * plays as in classic(). Each value differs from the defaults of both forms where its range allows it, so a value
     * that the game does not read fails. The custom values of the two forms differ, so a form that reads a setting of
     * the other form fails (see {@link Scenario#deck()}).
     */
    private static List<Scenario> custom() {
        List<Scenario> normal = new ArrayList<>();
        List<Scenario> advanced = new ArrayList<>();
        addForms(normal, advanced, bastion(false, 7), bastion(true, 13), ints(7), ints(13));
        addForms(normal, advanced, burst(false, 3), burst(true, 5), ints(3), ints(5));
        addForms(normal, advanced, computation(false, 3), computation(true, 4), ints(3), ints(4));
        addForms(normal, advanced, drain(false, 3), drain(true, 4), ints(3), ints(4));
        addForms(normal, advanced, forgingCustom(false), forgingCustom(true), ints(3), ints(4));
        addForms(normal, advanced, echo(false, 3, 7), echo(true, 4, 12), ints(3, 7), ints(4, 12));
        addForms(normal, advanced, finesse(false, 3), finesse(true, 4), ints(3), ints(4));
        addForms(normal, advanced, healing(false, 3), healing(true, 4), ints(3), ints(4));
        addForms(normal, advanced, insight(false, 3), insight(true, 4), ints(3), ints(4));
        addForms(normal, advanced, might(false, 3), might(true, 4), ints(3), ints(4));
        addForms(normal, advanced, mirror(false, 3), mirror(true, 4), ints(3), ints(4));
        // Bash costs 2, so a reduction of 3 or more shows as 2. The forms swap their defaults.
        addForms(normal, advanced, prepare(false, 2), prepare(true, 1), ints(2), ints(1));
        addForms(normal, advanced, resistance(false, 3), resistance(true, 4), ints(3), ints(4));
        // Spike deals the percent of the Thorns, rounded: 50 % of 4 and 75 % of 8.
        addForms(normal, advanced, spike(false, 4, 2), spike(true, 8, 6), ints(4, 50), ints(8, 75));
        // Toxin deals the percent of the Poison, rounded: 50 % of 4 and 30 % of 10.
        addForms(normal, advanced, toxin(false, 4, 2), toxin(true, 10, 3), ints(4, 50), ints(10, 30));
        addForms(normal, advanced, vulnerable(false, 3), vulnerable(true, 4), ints(3), ints(4));
        addForms(normal, advanced, weakness(false, 3), weakness(true, 4), ints(3), ints(4));
        // Strike costs 1, so the reductions of Birth, Lex Genis and Lex Volis can only be 0 or 1. The forms swap
        // their defaults.
        addForms(normal, advanced, birth(false, 2, 1), birth(true, 3, 0), ints(2, 1), ints(3, 0));
        addForms(normal, advanced, lexGenis(false, 1), lexGenis(true, 0), ints(1), ints(0));
        addForms(normal, advanced, lexVolis(false, 1), lexVolis(true, 0), ints(1), ints(0));
        List<Scenario> all = new ArrayList<>(normal);
        all.addAll(advanced);
        all.add(useLimitPerTurn());
        all.add(useLimitPerCombat());
        all.add(useLimitZero());
        all.add(useLimitAprilTribute());
        all.add(useLimitPerCombatAprilTribute());
        all.add(forgingZero(false));
        all.add(forgingZero(true));
        // These scenarios change the settings of all Orisons, so they come last.
        all.add(balancedSpike(false, 3));
        all.add(balancedSpike(true, 6));
        all.add(balancedToxin(false, 3));
        all.add(balancedToxin(true, 6));
        return all;
    }

    /** In the Balanced preset, Spike deals no damage and triggers 2 times per combat. */
    private static Scenario balancedSpike(boolean adv, int thorns) {
        String change = "[" + signed(thorns) + "]";
        return balanced("Spike", adv, "Thorns", change + ", " + change + ", [+0]",
                () -> ints(amount(player(), ThornsPower.POWER_ID)), () -> useText("FINITE_BATTLE", 2, 0));
    }

    /** In the Balanced preset, Toxin does not trigger the Poison and has no use limit. */
    private static Scenario balancedToxin(boolean adv, int poison) {
        String change = onEachEnemy(poison);
        return balanced("Toxin", adv, "Enemy Poison", change + ", " + change + ", " + change,
                () -> eachEnemy(m -> amount(m, PoisonPower.POWER_ID)), () -> useText("INFINITE"));
    }

    /**
     * Applies the Balanced preset with the buttons of the settings screen, then plays the same Defend 3 times.
     *
     * @param power the name of the power in the result
     * @param expectedChanges the change of the amounts after each play, in the form of {@link #changes}
     * @param amounts the amount of the power on each creature that gets it
     */
    private static Scenario balanced(String orison, boolean adv, String power, String expectedChanges,
            Supplier<List<Integer>> amounts, Supplier<String> usesText) {
        Scenario scenario = new Scenario("common", orison, adv,
                "Apply the Balanced preset. Play Defend with the Orison 3 times, return it to the hand after each play"
                        + " and check that the tooltip gives no percent",
                power + " " + expectedChanges + ", enemy HP " + onEachEnemy(0))
                .deck(s -> {
                    applyBalanced();
                    return defaultDeck();
                })
                .step(s -> {
                    s.save("changes", new ArrayList<String>());
                    s.save("amounts", amounts.get());
                    s.save("hp", eachEnemy(m -> m.currentHealth));
                    play(withOrison(s, new Defend_Red()));
                });
        for (int i = 1; i < 3; i++)
            scenario.step(s -> {
                s.<List<String>>get("changes").add(changes(s.get("amounts"), amounts.get()));
                s.save("amounts", amounts.get());
                play(takeOriginalFromDiscardPile());
            });
        return scenario.actual(s -> {
            List<String> changes = s.get("changes");
            changes.add(changes(s.get("amounts"), amounts.get()));
            AbstractCard card = takeOriginalFromDiscardPile();
            player().discardPile.addToTop(card);
            String tooltip = orisonOf(card).additionalTooltips(card).get(0).description;
            return power + " " + String.join(", ", changes) + ", enemy HP "
                    + changes(s.get("hp"), eachEnemy(m -> m.currentHealth)) + tooltipError(card, usesText.get())
                    + (tooltip.contains("%") ? "; the tooltip gives a percent: " + tooltip : "");
        });
    }

    private static void applyBalanced() {
        if (JsonConfig.activePreset() == Preset.BALANCED)
            return;
        PresetMenu menu = JsonConfig.presetMenu();
        // The scenarios before leave settings that no preset holds, so the first click asks for confirmation.
        if (!menu.click(Preset.BALANCED, Column.MAIN) && !menu.click(Preset.BALANCED, Column.MAIN))
            throw new IllegalStateException("Cannot apply the Balanced preset");
    }

    /**
     * Forging with the value 0 upgrades no card, and the selection screen does not open. The other form has a value
     * that opens the screen, so a value of the wrong form fails.
     */
    private static Scenario forgingZero(boolean adv) {
        Scenario scenario = forging(adv, "Strike+, Bash, Anger, Cleave, Iron Wave", "Wound", picks(), null, sorted());
        return adv ? scenario.values(ints(3), ints(0)) : scenario.values(ints(0), ints(4));
    }

    /** Adds the scenario of each form. Both scenarios save the custom values of both forms. */
    private static void addForms(List<Scenario> normal, List<Scenario> advanced, Scenario normalScenario,
            Scenario advancedScenario, List<Integer> normalValues, List<Integer> advancedValues) {
        normal.add(normalScenario.values(normalValues, advancedValues));
        advanced.add(advancedScenario.values(normalValues, advancedValues));
    }

    private static List<Integer> ints(Integer... values) {
        return Arrays.asList(values);
    }

    /**
     * Forging with 4 cards to upgrade in the draw pile: more than the normal form upgrades with the value 3, as many
     * as the advanced form upgrades with the value 4.
     */
    private static Scenario forgingCustom(boolean adv) {
        String draw = "Strike+, Bash, Anger, Cleave, Iron Wave";
        String all = sorted("Bash (draw)", "Anger (draw)", "Cleave (draw)", "Iron Wave (draw)");
        if (adv)
            return forging(true, draw, "Wound", picks(), null, all);
        return forging(false, draw, "Wound", picks("Anger", "Cleave", "Iron Wave"), all,
                sorted("Anger (draw)", "Cleave (draw)", "Iron Wave (draw)"));
    }

    /* ========== Card use ========== */

    private static Scenario bastion(boolean adv, int block) {
        return onUse("Bastion", adv, "Strike", "Block " + signed(block))
                .step(s -> {
                    s.save("block", player().currentBlock);
                    play(withOrison(s, new Strike_Red()));
                })
                .actual(s -> "Block " + signed(player().currentBlock - s.getInt("block")));
    }

    private static Scenario burst(boolean adv, int strength) {
        return onUse("Burst", adv, "Defend", ", then end the turn",
                "Strength " + signed(strength) + ", after turn end +0")
                .step(s -> {
                    s.save("strength", amount(player(), StrengthPower.POWER_ID));
                    play(withOrison(s, new Defend_Red()));
                })
                .step(s -> {
                    s.save("played", amount(player(), StrengthPower.POWER_ID));
                    endTurn();
                })
                .actual(s -> "Strength " + signed(s.getInt("played") - s.getInt("strength"))
                        + ", after turn end " + signed(amount(player(), StrengthPower.POWER_ID) - s.getInt("strength")));
    }

    private static Scenario computation(boolean adv, int energy) {
        return onUse("Computation", adv, "Strike", "Energy " + signed(energy) + " after the cost")
                .step(s -> {
                    AbstractCard card = withOrison(s, new Strike_Red());
                    s.save("energy", EnergyPanel.totalCount - card.costForTurn);
                    play(card);
                })
                .actual(s -> "Energy " + signed(EnergyPanel.totalCount - s.getInt("energy")) + " after the cost");
    }

    private static Scenario drain(boolean adv, int strength) {
        return onUse("Drain", adv, "Defend", ", then end the turn",
                "Enemy Strength " + onEachEnemy(-strength) + ", after turn end " + onEachEnemy(0))
                .step(s -> {
                    s.save("strength", eachEnemy(m -> amount(m, StrengthPower.POWER_ID)));
                    play(withOrison(s, new Defend_Red()));
                })
                .step(s -> {
                    s.save("played", eachEnemy(m -> amount(m, StrengthPower.POWER_ID)));
                    endTurn();
                })
                .actual(s -> "Enemy Strength " + changes(s.get("strength"), s.get("played"))
                        + ", after turn end "
                        + changes(s.get("strength"), eachEnemy(m -> amount(m, StrengthPower.POWER_ID))));
    }

    private static Scenario finesse(boolean adv, int cards) {
        return onUse("Finesse", adv, "Defend", "Draw pile " + signed(-cards))
                .step(s -> {
                    s.save("draw", player().drawPile.size());
                    play(withOrison(s, new Defend_Red()));
                })
                .actual(s -> "Draw pile " + signed(player().drawPile.size() - s.getInt("draw")));
    }

    /**
     * Forging upgrades cards of the draw pile and the discard pile. When more cards can be upgraded than the Orison
     * upgrades, the player chooses them in a card selection screen. The scenarios click the cards there. Strike+ and
     * Wound cannot be upgraded.
     */
    private static List<Scenario> forging(boolean adv) {
        List<Scenario> scenarios = new ArrayList<>();
        scenarios.add(forging(adv, "Strike+", "Wound", picks(), null, sorted()));
        // Normal: as many cards as it upgrades. Advanced: fewer cards than it upgrades.
        scenarios.add(forging(adv, "Strike+", "Wound, Bash", picks(), null, sorted("Bash (discard)")));
        if (adv)
            scenarios.add(forging(adv, "Strike+, Bash", "Wound, Anger", picks(), null,
                    sorted("Bash (draw)", "Anger (discard)")));
        scenarios.add(forging(adv, "Strike+, Bash, Anger, Cleave, Iron Wave", "Wound",
                adv ? picks("Anger", "Cleave") : picks("Anger"),
                sorted("Bash (draw)", "Anger (draw)", "Cleave (draw)", "Iron Wave (draw)"),
                adv ? sorted("Anger (draw)", "Cleave (draw)") : sorted("Anger (draw)")));
        scenarios.add(forging(adv, "Strike+, Bash, Anger", "Wound, Cleave, Iron Wave",
                adv ? picks("Anger", "Iron Wave") : picks("Iron Wave"),
                sorted("Bash (draw)", "Anger (draw)", "Cleave (discard)", "Iron Wave (discard)"),
                adv ? sorted("Anger (draw)", "Iron Wave (discard)") : sorted("Iron Wave (discard)")));
        scenarios.add(forgingScroll(adv));
        scenarios.add(forgingTwice(adv));
        scenarios.add(forgingThenSmith(adv));
        return scenarios;
    }

    /**
     * Forging with 24 cards to upgrade, more than the screen shows. The last card of the discard pile shows only
     * after a scroll down. The game takes a click outside the screen, which the player cannot do, so the scenario
     * checks that the card was below the screen before the click scrolled to it.
     */
    private static Scenario forgingScroll(boolean adv) {
        String draw = String.join(", ", Collections.nCopies(12, "Anger"));
        String discard = String.join(", ", Collections.nCopies(11, "Cleave")) + ", Iron Wave";
        List<String> picks = adv ? picks("Iron Wave", "Anger") : picks("Iron Wave");
        List<String> choices = new ArrayList<>(Collections.nCopies(12, "Anger (draw)"));
        choices.addAll(Collections.nCopies(11, "Cleave (discard)"));
        choices.add("Iron Wave (discard)");
        String upgraded = adv ? sorted("Anger (draw)", "Iron Wave (discard)") : sorted("Iron Wave (discard)");
        String setup = "Defend+ with the Orison and 4 Defend in the hand. Draw pile: " + draw + ". Discard pile: "
                + discard + ". Play the Defend+. In the selection screen, click " + String.join(", then ", picks);
        return new Scenario("common", "Forging", adv, setup,
                "Choices " + sorted(choices) + ", Iron Wave below the screen: yes, upgraded " + upgraded)
                .deck(s -> deck(withOrison(s, upgraded(new Defend_Red())), 4))
                .step(s -> {
                    AbstractCard card = find(player().hand, Scenarios::hasOrison);
                    for (String name : draw.split(", "))
                        player().drawPile.addToTop(newCard(name));
                    for (String name : discard.split(", "))
                        player().discardPile.addToTop(newCard(name));
                    s.save("upgrades", upgrades());
                    queue(card);
                })
                .onGrid(s -> {
                    AbstractCard ironWave = choice(AbstractDungeon.gridSelectScreen.targetGroup.group, "Iron Wave");
                    s.observe("below", yesNo(ironWave.hb.cY + ironWave.hb.height / 2 < 0));
                    choose(s, "choices", picks);
                })
                .actual(s -> "Choices " + s.get("choices") + ", Iron Wave below the screen: " + s.get("below")
                        + ", upgraded " + upgradedInCombat(s));
    }

    /**
     * Forging on a card that Duplication plays twice. The second selection screen opens after the first one closes,
     * without the cards that the first one upgraded.
     */
    private static Scenario forgingTwice(boolean adv) {
        List<String> first = adv ? picks("Anger", "Cleave") : picks("Anger");
        List<String> second = adv ? picks("Bash", "Iron Wave") : picks("Bash");
        String draw = "Bash, Anger, Cleave, Iron Wave, Strike";
        String setup = "Defend+ with the Orison and 4 Defend in the hand, Duplication 1. Draw pile: " + draw
                + ". Play the Defend+. In the first selection screen, click " + String.join(", then ", first)
                + ". In the second, click " + String.join(", then ", second);
        String firstChoices = sorted("Bash (draw)", "Anger (draw)", "Cleave (draw)", "Iron Wave (draw)",
                "Strike (draw)");
        String secondChoices = adv ? sorted("Bash (draw)", "Iron Wave (draw)", "Strike (draw)")
                : sorted("Bash (draw)", "Cleave (draw)", "Iron Wave (draw)", "Strike (draw)");
        String upgraded = adv ? sorted("Anger (draw)", "Bash (draw)", "Cleave (draw)", "Iron Wave (draw)")
                : sorted("Anger (draw)", "Bash (draw)");
        String expected = "First choices " + firstChoices + ", second choices " + secondChoices + ", upgraded "
                + upgraded;
        return new Scenario("common", "Forging", adv, setup, expected)
                .deck(s -> deck(withOrison(s, upgraded(new Defend_Red())), 4))
                .step(s -> {
                    AbstractCard card = find(player().hand, Scenarios::hasOrison);
                    for (String name : draw.split(", "))
                        player().drawPile.addToTop(newCard(name));
                    s.save("upgrades", upgrades());
                    AbstractDungeon.actionManager.addToBottom(
                            new ApplyPowerAction(player(), player(), new DuplicationPower(player(), 1), 1));
                    queue(card);
                })
                .onGrid(s -> choose(s, "first choices", first))
                .onGrid(s -> choose(s, "second choices", second))
                .actual(s -> "First choices " + s.get("first choices") + ", second choices "
                        + s.get("second choices") + ", upgraded " + upgradedInCombat(s));
    }

    /**
     * Forging in a combat, then the Smith option of a rest site after the player wins the combat. Forging upgrades
     * cards of the combat only. Smith shows each card of the deck that can be upgraded, and upgrades the card that
     * the player clicks. The scenario clicks the last Defend, so an upgrade of the first choice or of another
     * Defend fails.
     */
    private static Scenario forgingThenSmith(boolean adv) {
        List<String> picks = adv ? picks("Anger", "Cleave") : picks("Anger");
        String draw = "Bash, Anger, Cleave, Iron Wave";
        String setup = "Deck: Defend+ with the Orison and 4 Defend. Draw pile: " + draw
                + ". Play the Defend+. In the selection screen, click " + String.join(", then ", picks)
                + ". Win the combat. At a rest site, click Smith, then the last Defend, then Confirm";
        String forged = adv ? sorted("Anger (draw)", "Cleave (draw)") : sorted("Anger (draw)");
        String expected = "Forging upgraded " + forged + ", Smith choices "
                + sorted("Defend", "Defend", "Defend", "Defend") + ", deck upgraded [the clicked Defend]";
        return new Scenario("common", "Forging", adv, setup, expected)
                .deck(s -> deck(withOrison(s, upgraded(new Defend_Red())), 4))
                .step(s -> {
                    AbstractCard card = find(player().hand, Scenarios::hasOrison);
                    for (String name : draw.split(", "))
                        player().drawPile.addToTop(newCard(name));
                    s.save("upgrades", upgrades());
                    queue(card);
                })
                .onGrid(s -> choose(s, "choices", picks))
                .step(s -> {
                    s.observe("Forging upgraded", upgradedInCombat(s));
                    for (AbstractMonster m : AbstractDungeon.getMonsters().monsters)
                        AbstractDungeon.actionManager.addToBottom(new InstantKillAction(m));
                })
                .afterCombat(s -> {
                    s.save("deck", upgrades(player().masterDeck));
                    GameTest.enterRoom(new RestRoom());
                })
                .atCampfire(s -> {
                    CampfireUI campfire = ((RestRoom) AbstractDungeon.getCurrRoom()).campfireUI;
                    List<AbstractCampfireOption> options = ReflectionHacks.getPrivate(campfire, CampfireUI.class,
                            "buttons");
                    AbstractCampfireOption smith = options.stream().filter(o -> o instanceof SmithOption).findFirst()
                            .orElseThrow(() -> new IllegalStateException("No Smith option"));
                    if (!smith.usable)
                        throw new IllegalStateException("The Smith option cannot be used");
                    Mouse.click(smith.hb);
                })
                .onGrid(s -> {
                    List<AbstractCard> grid = AbstractDungeon.gridSelectScreen.targetGroup.group;
                    s.observe("Smith choices", sorted(grid.stream().map(c -> c.name).collect(Collectors.toList())));
                    AbstractCard clicked = grid.get(grid.size() - 1);
                    if (!clicked.originalName.equals("Defend"))
                        throw new IllegalStateException("The last choice is " + clicked.originalName);
                    s.save("clicked", clicked.uuid);
                    Mouse.click(clicked);
                })
                // Smith shows the upgraded card and waits for Confirm.
                .onGrid(s -> Mouse.click(AbstractDungeon.gridSelectScreen.confirmButton.hb))
                .actualAfterRest(s -> {
                    Map<UUID, Integer> before = s.get("deck");
                    UUID clicked = s.get("clicked");
                    List<String> changed = new ArrayList<>();
                    for (AbstractCard c : player().masterDeck.group)
                        if (c.timesUpgraded > before.getOrDefault(c.uuid, 0))
                            changed.add(c.uuid.equals(clicked) ? "the clicked " + c.originalName
                                    : "another " + c.originalName);
                    return "Forging upgraded " + s.get("Forging upgraded") + ", Smith choices "
                            + s.get("Smith choices") + ", deck upgraded " + sorted(changed);
                });
    }

    /**
     * Saves the cards of the open selection screen with their piles under the label, then clicks the picks. The
     * cards are saved before the clicks, so that an error for a missing choice or a screen that stays open shows
     * them.
     */
    private static void choose(Scenario s, String label, List<String> picks) {
        List<AbstractCard> grid = AbstractDungeon.gridSelectScreen.targetGroup.group;
        s.observe(label, sorted(grid.stream().map(Scenarios::nameAndPile).collect(Collectors.toList())));
        for (String pick : picks)
            Mouse.click(choice(grid, pick));
    }

    /** The first card of the screen with the name, before an upgrade. */
    private static AbstractCard choice(List<AbstractCard> grid, String name) {
        return grid.stream().filter(c -> c.originalName.equals(name)).findFirst()
                .orElseThrow(() -> new IllegalStateException(name + " is not a choice"));
    }

    /** The cards of the combat that were upgraded after the step saved "upgrades", from {@link #sorted}. */
    private static String upgradedInCombat(Scenario s) {
        Map<UUID, Integer> before = s.get("upgrades");
        List<String> changed = new ArrayList<>();
        for (CardGroup group : combatGroups())
            for (AbstractCard c : group.group)
                if (c.timesUpgraded > before.getOrDefault(c.uuid, 0))
                    changed.add(nameAndPile(c));
        return sorted(changed);
    }

    /**
     * The cards in alphabetical order, for example "[Anger (draw), Bash (discard)]". The description of Forging does
     * not give an order of the cards, so the scenarios compare the cards and not their order.
     */
    private static String sorted(String... cards) {
        return sorted(Arrays.asList(cards));
    }

    private static String sorted(List<String> cards) {
        List<String> sorted = new ArrayList<>(cards);
        Collections.sort(sorted);
        return sorted.toString();
    }

    /**
     * @param draw the cards that the step puts into the draw pile, for example "Strike+, Bash"
     * @param picks the cards to click in the selection screen. Empty when the screen must not open
     * @param choices the expected cards of the selection screen with their piles, from {@link #sorted}. Null when
     *            picks is empty
     * @param upgraded the expected upgraded cards with their piles, from {@link #sorted}
     */
    private static Scenario forging(boolean adv, String draw, String discard, List<String> picks, String choices,
            String upgraded) {
        // Defend+ cannot be upgraded, so the played card is never a choice. Defend in the hand can be upgraded, so
        // a choice from the hand shows.
        String setup = "Defend+ with the Orison and 4 Defend in the hand. Draw pile: " + draw + ". Discard pile: "
                + discard + ". Play the Defend+"
                + (picks.isEmpty() ? "" : ". In the selection screen, click " + String.join(", then ", picks));
        String expected = (picks.isEmpty() ? "" : "Choices " + choices + ", ") + "upgraded " + upgraded;
        Scenario scenario = new Scenario("common", "Forging", adv, setup, expected)
                .deck(s -> deck(withOrison(s, upgraded(new Defend_Red())), 4))
                .step(s -> {
                    AbstractCard card = find(player().hand, Scenarios::hasOrison);
                    for (String name : draw.split(", "))
                        player().drawPile.addToTop(newCard(name));
                    for (String name : discard.split(", "))
                        player().discardPile.addToTop(newCard(name));
                    s.save("upgrades", upgrades());
                    queue(card);
                });
        if (!picks.isEmpty())
            scenario.onGrid(s -> choose(s, "choices", picks));
        return scenario.actual(s -> (picks.isEmpty() ? "" : "Choices " + s.get("choices") + ", ") + "upgraded "
                + upgradedInCombat(s));
    }

    private static AbstractCard newCard(String name) {
        switch (name) {
            case "Strike":
                return new Strike_Red();
            case "Strike+":
                return upgraded(new Strike_Red());
            case "Wound":
                return new Wound();
            case "Bash":
                return new Bash();
            case "Anger":
                return new Anger();
            case "Cleave":
                return new Cleave();
            case "Iron Wave":
                return new IronWave();
            default:
                throw new IllegalArgumentException("No card " + name);
        }
    }

    private static List<String> picks(String... names) {
        return Arrays.asList(names);
    }

    private static AbstractCard upgraded(AbstractCard card) {
        card.upgrade();
        return card;
    }

    /** For example "Bash (draw)". The name is the name before an upgrade. */
    private static String nameAndPile(AbstractCard card) {
        AbstractPlayer p = player();
        String pile = p.drawPile.contains(card) ? "draw"
                : p.discardPile.contains(card) ? "discard" : p.hand.contains(card) ? "hand" : "other";
        return card.originalName + " (" + pile + ")";
    }

    /** The number of upgrades of each card in combat. */
    private static Map<UUID, Integer> upgrades() {
        Map<UUID, Integer> upgrades = new HashMap<>();
        for (CardGroup group : combatGroups())
            upgrades.putAll(upgrades(group));
        return upgrades;
    }

    private static Map<UUID, Integer> upgrades(CardGroup group) {
        Map<UUID, Integer> upgrades = new HashMap<>();
        for (AbstractCard c : group.group)
            upgrades.put(c.uuid, c.timesUpgraded);
        return upgrades;
    }

    private static Scenario healing(boolean adv, int hp) {
        return onUse("Healing", adv, "Defend at 20 HP below the maximum", "HP " + signed(hp))
                .step(s -> {
                    player().currentHealth = player().maxHealth - 20;
                    s.save("hp", player().currentHealth);
                    play(withOrison(s, new Defend_Red()));
                })
                .actual(s -> "HP " + signed(player().currentHealth - s.getInt("hp")));
    }

    private static Scenario insight(boolean adv, int cards) {
        Predicate<AbstractCard> isInsight = c -> c.cardID.equals(
                com.megacrit.cardcrawl.cards.tempCards.Insight.ID);
        return onUse("Insight", adv, "Defend", "Insight in the draw pile " + signed(cards))
                .step(s -> {
                    s.save("insight", count(player().drawPile, isInsight));
                    play(withOrison(s, new Defend_Red()));
                })
                .actual(s -> "Insight in the draw pile " + signed(count(player().drawPile, isInsight) - s.getInt("insight")));
    }

    private static Scenario might(boolean adv, int strength) {
        return onUse("Might", adv, "Defend", ", then end the turn",
                "Strength " + signed(strength) + ", after turn end " + signed(strength))
                .step(s -> {
                    s.save("strength", amount(player(), StrengthPower.POWER_ID));
                    play(withOrison(s, new Defend_Red()));
                })
                .step(s -> {
                    s.save("played", amount(player(), StrengthPower.POWER_ID));
                    endTurn();
                })
                .actual(s -> "Strength " + signed(s.getInt("played") - s.getInt("strength"))
                        + ", after turn end " + signed(amount(player(), StrengthPower.POWER_ID) - s.getInt("strength")));
    }

    private static Scenario resistance(boolean adv, int artifact) {
        return onUse("Resistance", adv, "Defend", "Artifact " + signed(artifact))
                .step(s -> {
                    s.save("artifact", amount(player(), ArtifactPower.POWER_ID));
                    play(withOrison(s, new Defend_Red()));
                })
                .actual(s -> "Artifact " + signed(amount(player(), ArtifactPower.POWER_ID) - s.getInt("artifact")));
    }

    private static Scenario spike(boolean adv, int thorns, int damage) {
        return onUse("Spike", adv, "Defend", "Thorns " + signed(thorns) + ", enemy HP " + onEachEnemy(-damage))
                .step(s -> {
                    s.save("thorns", amount(player(), ThornsPower.POWER_ID));
                    s.save("hp", eachEnemy(m -> m.currentHealth));
                    play(withOrison(s, new Defend_Red()));
                })
                .actual(s -> "Thorns " + signed(amount(player(), ThornsPower.POWER_ID) - s.getInt("thorns"))
                        + ", enemy HP " + changes(s.get("hp"), eachEnemy(m -> m.currentHealth)));
    }

    private static Scenario toxin(boolean adv, int poison, int damage) {
        return onUse("Toxin", adv, "Defend",
                "Enemy Poison " + onEachEnemy(poison) + ", enemy HP " + onEachEnemy(-damage))
                .step(s -> {
                    s.save("poison", eachEnemy(m -> amount(m, PoisonPower.POWER_ID)));
                    s.save("hp", eachEnemy(m -> m.currentHealth));
                    play(withOrison(s, new Defend_Red()));
                })
                .actual(s -> "Enemy Poison " + changes(s.get("poison"), eachEnemy(m -> amount(m, PoisonPower.POWER_ID)))
                        + ", enemy HP " + changes(s.get("hp"), eachEnemy(m -> m.currentHealth)));
    }

    private static Scenario vulnerable(boolean adv, int turns) {
        return enemyPower("Vulnerable", adv, VulnerablePower.POWER_ID, turns);
    }

    private static Scenario weakness(boolean adv, int turns) {
        return enemyPower("Weakness", adv, WeakPower.POWER_ID, turns);
    }

    private static Scenario enemyPower(String orison, boolean adv, String power, int amount) {
        return onUse(orison, adv, "Defend", "Enemy " + power + " " + onEachEnemy(amount))
                .step(s -> {
                    s.save("power", eachEnemy(m -> amount(m, power)));
                    play(withOrison(s, new Defend_Red()));
                })
                .actual(s -> "Enemy " + power + " " + changes(s.get("power"), eachEnemy(m -> amount(m, power))));
    }

    /* ========== Combat start and turn end ========== */

    private static Scenario echo(boolean adv, int replays, int gold) {
        // Each play of Strike deals 6 damage. The Cultist has no Block.
        return new Scenario("common", "Echo", adv,
                "Strike with the Orison and 9 Defend in the deck. Play the Strike",
                "In the opening hand: yes, enemy HP " + signed(-6 * (1 + replays)) + ", gold " + signed(gold)
                        + ", exhausted: yes")
                .deck(s -> deck(withOrison(s, new Strike_Red()), 9))
                .step(s -> {
                    AbstractCard card = find(player().hand, Scenarios::hasOrison);
                    s.save("inHand", card != null);
                    s.save("hp", enemy().currentHealth);
                    s.save("gold", player().gold);
                    if (card != null)
                        queue(card);
                })
                .actual(s -> "In the opening hand: " + yesNo(s.get("inHand"))
                        + ", enemy HP " + signed(enemy().currentHealth - s.getInt("hp"))
                        + ", gold " + signed(player().gold - s.getInt("gold"))
                        + ", exhausted: " + yesNo(find(player().exhaustPile, Scenarios::hasOrison) != null));
    }

    private static Scenario mirror(boolean adv, int copies) {
        return new Scenario("common", "Mirror", adv,
                "Strike with the Orison and 9 Defend in the deck. Look at the cards at combat start",
                "Strike copies " + signed(copies) + " without the Orison, in the draw pile or the hand " + copies
                        + ", Retain on the original: yes, Retain on each copy: yes")
                .deck(s -> deck(withOrison(s, new Strike_Red()), 9))
                .step(s -> {
                })
                .actual(s -> {
                    Predicate<AbstractCard> isStrike = c -> c.cardID.equals(Strike_Red.ID);
                    List<AbstractCard> strikes = new ArrayList<>();
                    for (CardGroup group : combatGroups())
                        for (AbstractCard c : group.group)
                            if (isStrike.test(c))
                                strikes.add(c);
                    AbstractCard original = strikes.stream().filter(Scenarios::hasOrison).findFirst().orElse(null);
                    List<AbstractCard> copyCards = strikes.stream().filter(c -> c != original)
                            .collect(Collectors.toList());
                    boolean copyHasOrison = copyCards.stream().anyMatch(Scenarios::hasOrison);
                    // Mirror shuffles the copies into the draw pile. The opening hand can draw some of them.
                    long drawPileOrHand = copyCards.stream()
                            .filter(c -> player().drawPile.contains(c) || player().hand.contains(c)).count();
                    return "Strike copies " + signed(copyCards.size())
                            + (copyHasOrison ? " with the Orison" : " without the Orison")
                            + ", in the draw pile or the hand " + drawPileOrHand
                            + ", Retain on the original: " + yesNo(original != null && original.selfRetain)
                            + ", Retain on each copy: "
                            + yesNo(!copyCards.isEmpty() && copyCards.stream().allMatch(c -> c.selfRetain));
                });
    }

    private static Scenario prepare(boolean adv, int reduction) {
        // A deck of 5 cards puts all cards into the opening hand.
        return new Scenario("common", "Prepare", adv,
                "Bash with the Orison and 4 Defend in the deck. End the turn without playing a card. Play the Bash."
                        + " Then return it to the hand and discard it",
                "After turn end: Bash retained: yes, cost 2 -> " + (2 - reduction) + "; after the play: cost 2;"
                        + " after the discard: cost " + (2 - reduction))
                .deck(s -> deck(withOrison(s, new Bash()), 4))
                .step(s -> {
                    AbstractCard card = find(player().hand, Scenarios::hasOrison);
                    s.save("cost", cost(card));
                    endTurn();
                })
                .step(s -> {
                    AbstractCard card = find(player().hand, Scenarios::hasOrison);
                    s.save("turnEnd", "Bash retained: " + yesNo(card != null) + ", cost " + s.get("cost") + " -> "
                            + cost(card));
                    if (card != null)
                        queue(card);
                })
                .step(s -> {
                    // The cost change lasts until the card is played.
                    AbstractCard card = find(player().discardPile, Scenarios::hasOrison);
                    s.save("played", cost(card));
                    if (card != null) {
                        player().discardPile.removeCard(card);
                        player().hand.addToTop(card);
                        AbstractDungeon.actionManager.addToBottom(new DiscardSpecificCardAction(card));
                    }
                })
                .actual(s -> "After turn end: " + s.get("turnEnd") + "; after the play: cost " + s.get("played")
                        + "; after the discard: cost " + cost(find(player().discardPile, Scenarios::hasOrison)));
    }

    private static Scenario birth(boolean adv, int copyCount, int prepare) {
        // Turn 2 shows the Retain and the Prepare of the first copy from turn 1.
        return new Scenario("event", "Birth", adv,
                "Strike with the Orison and 9 Defend in the deck. End 2 turns without playing a card",
                "In the opening hand: yes; after turn 1 end: original in hand: yes, original cost " + (1 - prepare)
                        + ", copies " + copyCount + ", copy cost 1, Exhaust on the copy: yes; after turn 2 end: copy in"
                        + " hand: yes, copy cost " + (1 - prepare))
                .deck(s -> deck(withOrison(s, new Strike_Red()), 9))
                .step(s -> {
                    s.save("inHand", find(player().hand, Scenarios::hasOrison) != null);
                    endTurn();
                })
                .step(s -> {
                    AbstractCard original = find(player().hand, Scenarios::hasOrison);
                    // Birth makes the copy without the Orison.
                    List<AbstractCard> copies = player().hand.group.stream()
                            .filter(c -> c.cardID.equals(Strike_Red.ID) && !hasOrison(c)).collect(Collectors.toList());
                    AbstractCard copy = copies.isEmpty() ? null : copies.get(0);
                    s.save("copy", copy == null ? null : copy.uuid);
                    s.save("turn1", "original in hand: " + yesNo(original != null) + ", original cost " + cost(original)
                            + ", copies " + copies.size() + ", copy cost " + cost(copy)
                            + ", Exhaust on the copy: " + yesNo(copy != null && copy.exhaust));
                    endTurn();
                })
                .actual(s -> {
                    UUID id = s.get("copy");
                    AbstractCard copy = id == null ? null : find(player().hand, c -> c.uuid.equals(id));
                    return "In the opening hand: " + yesNo(s.get("inHand")) + "; after turn 1 end: " + s.get("turn1")
                            + "; after turn 2 end: copy in hand: " + yesNo(copy != null) + ", copy cost " + cost(copy);
                });
    }

    /* ========== Custom use type and use limit ========== */

    /*
     * The settings of the other form give another result for the tested form, so a use type or a use limit that
     * both forms share fails.
     */

    /**
     * The normal form of Bastion with use type FINITE_TURN and use limit 2. Strike costs 1, so the 3 energy of a turn
     * play it 3 times. The use count belongs to the Orison of the card, so the scenario plays the same card each time.
     */
    private static Scenario useLimitPerTurn() {
        return useLimit(false, UseType.FINITE_TURN, 2, UseType.INFINITE, 5, 3,
                "Block +7, +7, +0; next turn: Block +7",
                () -> useText("FINITE_TURN", 2, 0), () -> useText("FINITE_TURN", 2, 2));
    }

    /** The advanced form of Bastion with use type FINITE_BATTLE and use limit 1. */
    private static Scenario useLimitPerCombat() {
        return useLimit(true, UseType.FINITE_TURN, 3, UseType.FINITE_BATTLE, 1, 2,
                "Block +13, +0; next turn: Block +0",
                () -> useText("FINITE_BATTLE", 1, 0), () -> useText("FINITE_BATTLE", 1, 0));
    }

    /** The normal form of Bastion with use limit 0, which disables the Orison. */
    private static Scenario useLimitZero() {
        return useLimit(false, UseType.INFINITE, 0, UseType.INFINITE, 2, 1,
                "Block +0; next turn: Block +0", () -> useText("DISABLED"), () -> useText("DISABLED"));
    }

    /** AprilTribute doubles Bastion's Block from 7 to 14 but lets it trigger only once per turn. */
    private static Scenario useLimitAprilTribute() {
        return useLimit(false, UseType.INFINITE, 1, UseType.INFINITE, 1, 2,
                "Block +14, +0; next turn: Block +14", () -> useText("DISABLED"), () -> useText("INFINITE"))
                .relics(APRIL_TRIBUTE);
    }

    /** With AprilTribute, a use limit of 2 per combat leaves one use, but only from the next turn. */
    private static Scenario useLimitPerCombatAprilTribute() {
        return useLimit(false, UseType.FINITE_BATTLE, 2, UseType.INFINITE, 1, 2,
                "Block +14, +0; next turn: Block +14",
                () -> useText("FINITE_BATTLE", 2, 1) + useText("DISABLED"), () -> useText("FINITE_BATTLE", 2, 1))
                .relics(APRIL_TRIBUTE);
    }

    private static String useText(String key, Object... values) {
        return String.format(AbstractOrison.uiStrings.TEXT_DICT.get(key), values);
    }

    /**
     * Plays Strike with Bastion a number of times, ends the turn and plays it once more. The custom values of Bastion
     * are 7 for the normal form and 13 for the advanced form. The tooltip must end with the first text after the plays
     * of the first turn, and with the second text when the next turn starts.
     */
    private static Scenario useLimit(boolean adv, UseType normalType, int normalLimit, UseType advancedType,
            int advancedLimit, int plays, String expected, Supplier<String> sameTurnText, Supplier<String> nextTurnText) {
        Scenario scenario = new Scenario("common", "Bastion", adv,
                "Play Strike with the Orison " + plays + (plays == 1 ? " time" : " times")
                        + ", return it to the hand after each play, check the tooltip, end the turn, check the tooltip"
                        + " and play it once more",
                expected)
                .step(s -> {
                    s.save("blocks", new ArrayList<String>());
                    s.save("block", player().currentBlock);
                    play(withOrison(s, new Strike_Red()));
                });
        for (int i = 1; i < plays; i++)
            scenario.step(s -> {
                addBlock(s);
                s.save("block", player().currentBlock);
                play(takeOriginalFromDiscardPile());
            });
        return scenario
                .step(s -> {
                    addBlock(s);
                    AbstractCard card = takeOriginalFromDiscardPile();
                    player().discardPile.addToTop(card);
                    s.save("sameTurnError", tooltipError(card, sameTurnText.get()));
                    endTurn();
                })
                .step(s -> {
                    AbstractCard card = takeOriginalFromDiscardPile();
                    player().hand.addToTop(card);
                    s.save("nextTurnError", tooltipError(card, nextTurnText.get()));
                    s.save("block", player().currentBlock);
                    queue(card);
                })
                .actual(s -> "Block " + String.join(", ", s.<List<String>>get("blocks")) + "; next turn: Block "
                        + signed(player().currentBlock - s.getInt("block")) + s.get("sameTurnError")
                        + s.get("nextTurnError"))
                .values(ints(7), ints(13))
                .useLimits(normalType, normalLimit, advancedType, advancedLimit);
    }

    /** Only a tooltip that must end with the text for unlimited uses can contain that text. */
    private static String tooltipError(AbstractCard card, String suffix) {
        String tooltip = orisonOf(card).additionalTooltips(card).get(0).description;
        String unlimited = useText("INFINITE");
        boolean matches = tooltip.endsWith(suffix) && (suffix.equals(unlimited) || !tooltip.contains(unlimited));
        return matches ? "" : "; unexpected tooltip: " + tooltip;
    }

    /** Adds the Block that the last play gave to the list "blocks". */
    private static void addBlock(Scenario s) {
        s.<List<String>>get("blocks").add(signed(player().currentBlock - s.getInt("block")));
    }

    /* ========== Use limit: once per combat ========== */

    private static Scenario lexGenis(boolean adv, int reduction) {
        // The opening hand has 5 Defend. After the play, 5 copies fill the hand to the limit of 10 cards.
        return new Scenario("event", "LexGenis", adv,
                "Play Strike with the Orison. Then remove the copies, return the Strike to the hand and play it again",
                "First play: copies +5, all Strike: yes, costs [" + (1 - reduction) + "], Exhaust: yes, Ethereal: yes;"
                        + " second play: copies +0")
                .step(s -> {
                    s.save("hand", uuids(player().hand));
                    play(withOrison(s, new Strike_Red()));
                })
                .step(s -> {
                    List<AbstractCard> copies = added(player().hand, s.get("hand"));
                    s.save("first", "copies " + signed(copies.size())
                            + ", all Strike: " + yesNo(!copies.isEmpty()
                                    && copies.stream().allMatch(c -> c.cardID.equals(Strike_Red.ID)))
                            + ", costs " + new TreeSet<>(copies.stream().map(c -> c.costForTurn).collect(Collectors.toList()))
                            + ", Exhaust: " + yesNo(!copies.isEmpty() && copies.stream().allMatch(c -> c.exhaust))
                            + ", Ethereal: " + yesNo(!copies.isEmpty() && copies.stream().allMatch(c -> c.isEthereal)));
                    for (AbstractCard copy : copies)
                        player().hand.removeCard(copy);
                    AbstractCard original = takeOriginalFromDiscardPile();
                    s.save("hand", uuids(player().hand));
                    play(original);
                })
                .actual(s -> "First play: " + s.get("first") + "; second play: copies "
                        + signed(added(player().hand, s.get("hand")).size()));
    }

    private static Scenario lexVolis(boolean adv, int reduction) {
        // The opening hand has 5 Defend.
        return new Scenario("event", "LexVolis", adv,
                "Play Strike with the Orison. Then return the Strike to the hand and play it again",
                "First play: discarded 5, added 5, different cards: yes, each cost -" + reduction + " down to 0;"
                        + " second play: discarded 0, added 0")
                .step(s -> {
                    s.save("hand", uuids(player().hand));
                    play(withOrison(s, new Strike_Red()));
                })
                .step(s -> {
                    s.save("first", lexVolisPlay(s.get("hand"), reduction));
                    AbstractCard original = takeOriginalFromDiscardPile();
                    s.save("hand", uuids(player().hand));
                    play(original);
                })
                .actual(s -> "First play: " + s.get("first") + "; second play: " + lexVolisPlay(s.get("hand"), -1));
    }

    /** Describes the cards that left the hand for the discard pile and the cards that came into the hand. */
    private static String lexVolisPlay(Set<UUID> handBefore, int reduction) {
        long discarded = player().discardPile.group.stream().filter(c -> handBefore.contains(c.uuid)).count();
        List<AbstractCard> added = added(player().hand, handBefore);
        String result = "discarded " + discarded + ", added " + added.size();
        if (reduction < 0)
            return result;
        // The cards are random. More than one card ID shows that they are not copies of one card.
        long cardIds = added.stream().map(c -> c.cardID).distinct().count();
        result += ", different cards: " + yesNo(cardIds > 1);
        boolean costsMatch = added.stream().allMatch(c -> {
            int base = CardLibrary.getCopy(c.cardID).cost;
            return c.costForTurn == (base > 0 ? base - Math.min(reduction, base) : base);
        });
        return result + (costsMatch ? ", each cost -" + reduction + " down to 0" : ", costs differ");
    }

    /* ========== Helpers ========== */

    /** A scenario that plays a card with the Orison from the hand. */
    private static Scenario onUse(String orison, boolean adv, String card, String expected) {
        return onUse(orison, adv, card, "", expected);
    }

    private static Scenario onUse(String orison, boolean adv, String card, String then, String expected) {
        return new Scenario("common", orison, adv, "Play " + card + " with the Orison" + then, expected);
    }

    /** The deck when the scenario gives no deck: 10 Defend, so the opening hand has 5 Defend. */
    static List<AbstractCard> defaultDeck() {
        return deck(null, 10);
    }

    private static List<AbstractCard> deck(AbstractCard card, int defends) {
        List<AbstractCard> deck = new ArrayList<>();
        if (card != null)
            deck.add(card);
        for (int i = 0; i < defends; i++)
            deck.add(new Defend_Red());
        return deck;
    }

    private static AbstractCard withOrison(Scenario s, AbstractCard card) {
        // An Orison constructor loads textures and strings, so the game must be running when it is called.
        CardModifierManager.addModifier(card, s.newOrison());
        return card;
    }

    private static boolean hasOrison(AbstractCard card) {
        for (AbstractCardModifier m : CardModifierManager.modifiers(card))
            if (m instanceof AbstractOrison)
                return true;
        return false;
    }

    private static AbstractOrison orisonOf(AbstractCard card) {
        for (AbstractCardModifier m : CardModifierManager.modifiers(card))
            if (m instanceof AbstractOrison)
                return (AbstractOrison) m;
        throw new IllegalStateException(card.cardID + " has no Orison");
    }

    /** Kills each enemy. */
    private static void winCombat() {
        for (AbstractMonster m : AbstractDungeon.getMonsters().monsters)
            AbstractDungeon.actionManager.addToBottom(new InstantKillAction(m));
    }

    /** Puts the card into the hand and plays it. */
    private static void play(AbstractCard card) {
        player().hand.addToTop(card);
        queue(card);
    }

    /** Plays a card in the hand on the first enemy, as the player does. */
    private static void queue(AbstractCard card) {
        AbstractDungeon.actionManager.addToBottom(new NewQueueCardAction(card, enemy()));
    }

    /** Does what the End Turn button does. */
    private static void endTurn() {
        AbstractDungeon.overlayMenu.endTurnButton.disable(true);
    }

    private static AbstractCard takeOriginalFromDiscardPile() {
        AbstractCard original = find(player().discardPile, Scenarios::hasOrison);
        if (original == null)
            throw new IllegalStateException("The card with the Orison is not in the discard pile");
        player().discardPile.removeCard(original);
        return original;
    }

    private static AbstractPlayer player() {
        return AbstractDungeon.player;
    }

    private static AbstractMonster enemy() {
        return AbstractDungeon.getMonsters().monsters.get(0);
    }

    /** The value of each enemy, in the order of the encounter. */
    private static List<Integer> eachEnemy(ToIntFunction<AbstractMonster> value) {
        return AbstractDungeon.getMonsters().monsters.stream().map(value::applyAsInt).collect(Collectors.toList());
    }

    /** The change of each enemy, for example [-2, -2, -2]. */
    private static String changes(List<Integer> before, List<Integer> after) {
        List<String> result = new ArrayList<>();
        for (int i = 0; i < after.size(); i++)
            result.add(signed(after.get(i) - before.get(i)));
        return result.toString();
    }

    /** The same change on each enemy of the encounter, in the form of {@link #changes}. */
    private static String onEachEnemy(int change) {
        return Collections.nCopies(GameTest.ENEMY_COUNT, signed(change)).toString();
    }

    private static int amount(AbstractCreature creature, String powerId) {
        AbstractPower power = creature.getPower(powerId);
        return power == null ? 0 : power.amount;
    }

    private static List<CardGroup> combatGroups() {
        AbstractPlayer p = player();
        return Arrays.asList(p.hand, p.drawPile, p.discardPile, p.exhaustPile);
    }

    private static AbstractCard find(CardGroup group, Predicate<AbstractCard> predicate) {
        return group.group.stream().filter(predicate).findFirst().orElse(null);
    }

    private static int count(CardGroup group, Predicate<AbstractCard> predicate) {
        return (int) group.group.stream().filter(predicate).count();
    }

    private static Set<UUID> uuids(CardGroup group) {
        return group.group.stream().map(c -> c.uuid).collect(Collectors.toCollection(HashSet::new));
    }

    private static List<AbstractCard> added(CardGroup group, Set<UUID> before) {
        return group.group.stream().filter(c -> !before.contains(c.uuid)).collect(Collectors.toList());
    }

    private static String cost(AbstractCard card) {
        return card == null ? "none" : String.valueOf(card.costForTurn);
    }

    private static String signed(int value) {
        return value < 0 ? String.valueOf(value) : "+" + value;
    }

    private static String yesNo(Object value) {
        return Boolean.TRUE.equals(value) ? "yes" : "no";
    }
}
