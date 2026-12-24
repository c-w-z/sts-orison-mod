package orison.extensions.vanilla.events;

import static orison.core.OrisonMod.makeEventPath;
import static orison.core.OrisonMod.makeID;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.events.AbstractImageEvent;
import com.megacrit.cardcrawl.localization.EventStrings;

import orison.core.abstracts.AbstractOrison;
import orison.core.libs.OrisonOffer;
import orison.core.libs.OrisonOfferScreen;
import orison.extensions.vanilla.orisons.event.LexGenis;
import orison.extensions.vanilla.orisons.event.LexVolis;
import orison.utils.GeneralUtils;

/** The player pays Max HP for one of the Lex Orisons, or much Max HP for all of them on different cards. */
public class LexEvent extends AbstractImageEvent {

    public static final String ID = makeID(LexEvent.class.getSimpleName());
    private static final EventStrings eventStrings = CardCrawlGame.languagePack.getEventString(ID);
    private static final String[] DESCRIPTIONS = eventStrings.DESCRIPTIONS;
    private static final String[] OPTIONS = eventStrings.OPTIONS;

    /**
     * The Orisons of the event. Each one has two strings of OPTIONS from {@link #FIRST_ORISON_TEXT}, its option and its
     * prompt, and one string of DESCRIPTIONS from {@link #FIRST_ORISON_RESULT}.
     */
    private static final List<Supplier<AbstractOrison>> ORISONS = Arrays.asList(LexGenis::new, LexVolis::new);

    // The indexes of OPTIONS.
    private static final int TAKE_ALL = 0;
    private static final int LEAVE = 1;
    private static final int CONTINUE = 2;
    private static final int LOCKED = 3;
    private static final int FIRST_ORISON_TEXT = 4;

    // An index of DESCRIPTIONS.
    private static final int FIRST_ORISON_RESULT = 1;

    private static final int ONE_MAX_HP_PERCENT = 10;
    private static final int ALL_MAX_HP_PERCENT = 50;

    private enum CurScreen {
        INTRO, SELECT, RESULT
    }

    // The options show these losses, so a potion that changes the Max HP during the event does not change them.
    private final int oneMaxHpLoss = maxHpLoss(ONE_MAX_HP_PERCENT);
    private final int allMaxHpLoss = maxHpLoss(ALL_MAX_HP_PERCENT);

    private CurScreen screen = CurScreen.INTRO;
    private final OrisonOfferScreen offerScreen = new OrisonOfferScreen();
    /** The indexes in ORISONS that the player chooses a card for. */
    private final List<Integer> toChoose = new ArrayList<>();
    private final List<OrisonOffer> choices = new ArrayList<>();

    public LexEvent() {
        super(eventStrings.NAME, DESCRIPTIONS[0], makeEventPath(GeneralUtils.removePrefix(ID) + ".png"));
        int cards = OrisonOfferScreen.cards().size();
        for (int i = 0; i < ORISONS.size(); i++)
            setOrisonOption(OPTIONS[FIRST_ORISON_TEXT + 2 * i], oneMaxHpLoss, 1, cards);
        // A card can have only one Orison.
        setOrisonOption(OPTIONS[TAKE_ALL], allMaxHpLoss, ORISONS.size(), cards);
        imageEventText.setDialogOption(OPTIONS[LEAVE]);
    }

    private void setOrisonOption(String text, int maxHpLoss, int cardsNeeded, int cards) {
        if (cards >= cardsNeeded)
            imageEventText.setDialogOption(String.format(text, maxHpLoss));
        else
            imageEventText.setDialogOption(String.format(OPTIONS[LOCKED], cardsNeeded), true);
    }

    /** Rounds up, but leaves 1 Max HP, as Ghosts and Vampires of the game do. */
    private static int maxHpLoss(int percent) {
        int maxHealth = AbstractDungeon.player.maxHealth;
        return Math.min((maxHealth * percent + 99) / 100, maxHealth - 1);
    }

    @Override
    protected void buttonEffect(int buttonPressed) {
        if (screen == CurScreen.RESULT) {
            openMap();
        } else if (screen == CurScreen.INTRO) {
            if (buttonPressed < ORISONS.size()) {
                toChoose.add(buttonPressed);
                pay(oneMaxHpLoss, "Lex " + buttonPressed);
            } else if (buttonPressed == ORISONS.size()) {
                for (int i = 0; i < ORISONS.size(); i++)
                    toChoose.add(i);
                pay(allMaxHpLoss, "All");
            } else {
                logMetricIgnored(ID);
                openMap();
            }
        }
    }

    private void pay(int maxHpLoss, String choice) {
        AbstractDungeon.player.decreaseMaxHealth(maxHpLoss);
        logMetricMaxHPLoss(ID, choice, maxHpLoss);
        imageEventText.updateBodyText(toChoose.stream().map(i -> DESCRIPTIONS[FIRST_ORISON_RESULT + i])
                .collect(Collectors.joining(" NL ")));
        imageEventText.clearAllDialogs();
        screen = CurScreen.SELECT;
        openNextScreen();
    }

    private void openNextScreen() {
        int orison = toChoose.get(choices.size());
        List<AbstractCard> cards = OrisonOfferScreen.cards();
        for (OrisonOffer choice : choices)
            cards.remove(choice.card);
        offerScreen.open(cards, ORISONS.get(orison), OPTIONS[FIRST_ORISON_TEXT + 2 * orison + 1]);
    }

    @Override
    public void update() {
        super.update();
        OrisonOffer choice = offerScreen.choice();
        if (choice == null)
            return;
        choices.add(choice);
        if (choices.size() < toChoose.size()) {
            openNextScreen();
            return;
        }
        for (int i = 0; i < choices.size(); i++)
            choices.get(i).take(Settings.WIDTH * (i + 1F) / (choices.size() + 1), Settings.HEIGHT / 2F);
        imageEventText.setDialogOption(OPTIONS[CONTINUE]);
        screen = CurScreen.RESULT;
    }
}
