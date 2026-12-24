package orison.extensions.vanilla.events;

import java.util.ArrayList;
import java.util.List;

import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.CardGroup;
import com.megacrit.cardcrawl.cards.CardGroup.CardGroupType;
import com.megacrit.cardcrawl.cards.curses.Clumsy;
import com.megacrit.cardcrawl.cards.curses.Decay;
import com.megacrit.cardcrawl.cards.curses.Doubt;
import com.megacrit.cardcrawl.cards.curses.Injury;
import com.megacrit.cardcrawl.cards.curses.Parasite;
import com.megacrit.cardcrawl.cards.curses.Shame;
import com.megacrit.cardcrawl.cards.curses.Writhe;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.events.AbstractEvent;
import com.megacrit.cardcrawl.events.AbstractImageEvent;
import com.megacrit.cardcrawl.events.GenericEventDialog;
import com.megacrit.cardcrawl.localization.EventStrings;
import com.megacrit.cardcrawl.vfx.cardManip.ShowCardAndObtainEffect;

import static orison.core.OrisonMod.makeEventPath;
import static orison.core.OrisonMod.makeID;
import orison.core.abstracts.AbstractOrison;
import orison.core.libs.OrisonOffer;
import orison.extensions.vanilla.orisons.event.Birth;
import orison.utils.GeneralUtils;

public class NourishingMother extends AbstractImageEvent {

    public static final String ID = makeID(NourishingMother.class.getSimpleName());
    private static final EventStrings eventStrings = CardCrawlGame.languagePack.getEventString(ID);
    private static final String[] DESCRIPTIONS = eventStrings.DESCRIPTIONS;
    private static final String[] OPTIONS = eventStrings.OPTIONS;
    private static final String TITLE = eventStrings.NAME;

    private enum CurScreen {
        INTRO, RESULT;
    }

    private CurScreen screen;

    private boolean orisonResult = false;
    // The offers and their previews in the selection screen, in the same order.
    private final List<OrisonOffer> offers = new ArrayList<>();
    private final CardGroup cardsToSelect = new CardGroup(CardGroupType.UNSPECIFIED);
    private boolean adv = false;

    private static final int CARD_TO_ATTACH_BIRTH = 1;
    private static final int N_CURSE_MORE = 2;
    private static final int N_CURSE_LESS = 1;

    public NourishingMother() {
        super(TITLE, DESCRIPTIONS[0], makeEventPath(GeneralUtils.removePrefix(ID) + ".png"));
        screen = CurScreen.INTRO;
        // The player cannot close a selection screen that has no cards.
        if (AbstractDungeon.player.masterDeck.group.stream().anyMatch(AbstractOrison::canAttachOrison)) {
            this.imageEventText.setDialogOption(String.format(OPTIONS[0], CARD_TO_ATTACH_BIRTH, N_CURSE_MORE));
            this.imageEventText.setDialogOption(String.format(OPTIONS[1], CARD_TO_ATTACH_BIRTH, N_CURSE_LESS));
        } else {
            this.imageEventText.setDialogOption(OPTIONS[4], true);
            this.imageEventText.setDialogOption(OPTIONS[4], true);
        }
        this.imageEventText.setDialogOption(String.format(OPTIONS[2]));
    }

    @Override
    protected void buttonEffect(int buttonPressed) {
        switch (this.screen) {
            case INTRO:
                switch (buttonPressed) {
                    case 0:
                        offerBirth(true, "Select a card to attach Adv. Birth");
                        break;
                    case 1:
                        offerBirth(false, "Select a card to attach Birth");
                        break;
                    case 2:
                        this.openMap();
                        logMetricIgnored(TITLE);
                        break;
                    default:
                        logMetricIgnored(TITLE);
                        break;
                }
                break;
            default:
                this.openMap();
                break;
        }
    }

    @Override
    public void update() {
        super.update();
        attachLogic();
        if (this.waitForInput)
            buttonEffect(GenericEventDialog.getSelectedOption());
    }

    /** Opens the selection screen with each card of the deck that can get Birth. */
    private void offerBirth(boolean adv, String prompt) {
        this.adv = adv;
        for (AbstractCard c : AbstractDungeon.player.masterDeck.group)
            if (AbstractOrison.canAttachOrison(c)) {
                OrisonOffer offer = new OrisonOffer(c, new Birth(adv));
                offers.add(offer);
                cardsToSelect.group.add(offer.preview());
            }
        AbstractDungeon.gridSelectScreen.open(cardsToSelect, 1, prompt, false, false, false, false);
        this.orisonResult = true;

        this.imageEventText.updateBodyText(DESCRIPTIONS[1]);
        this.imageEventText.clearAllDialogs();
        this.imageEventText.setDialogOption(OPTIONS[3]);
        this.screen = CurScreen.RESULT;
    }

    private void attachLogic() {
        if (this.orisonResult && !AbstractDungeon.isScreenUp
                && !AbstractDungeon.gridSelectScreen.selectedCards.isEmpty()) {
            AbstractCard selected = AbstractDungeon.gridSelectScreen.selectedCards.get(0);
            offers.get(cardsToSelect.group.indexOf(selected)).take(Settings.WIDTH / 4F, Settings.HEIGHT / 2F);
            AbstractDungeon.gridSelectScreen.selectedCards.clear();
            this.orisonResult = false;

            List<String> obtainCurses = new ArrayList<>();
            for (int i = 0; i < (adv ? N_CURSE_MORE : N_CURSE_LESS); i++) {
                AbstractCard curse = getCurse();
                obtainCurses.add(curse.cardID);
                AbstractDungeon.effectList.add(
                        new ShowCardAndObtainEffect(curse, Settings.WIDTH * 3 / 4F, Settings.HEIGHT / 2F));
            }
            AbstractEvent.logMetricObtainCards(TITLE, adv ? "Bottoms Up" : "Take a Sip", obtainCurses);
        }
    }

    private AbstractCard getCurse() {
        switch (AbstractDungeon.cardRng.random(0, AbstractDungeon.ascensionLevel >= 15 ? 6 : 3)) {
            default:
            case 0:
                return new Clumsy();
            case 1:
                return new Injury();
            case 2:
                return new Parasite();
            case 3:
                return new Decay();
            case 4:
                return new Doubt();
            case 5:
                return new Shame();
            case 6:
                return new Writhe();
        }
    }
}
