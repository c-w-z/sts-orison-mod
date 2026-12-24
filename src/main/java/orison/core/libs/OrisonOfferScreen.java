package orison.core.libs;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.CardGroup;
import com.megacrit.cardcrawl.cards.CardGroup.CardGroupType;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

import orison.core.abstracts.AbstractOrison;

/**
 * Lets the player choose the card of the deck that gets a new Orison, in the card selection screen of the game. Open
 * it, then call {@link #choice} in each update until it returns the choice.
 */
public final class OrisonOfferScreen {

    private final List<OrisonOffer> offers = new ArrayList<>();
    // The previews of the offers, in the same order.
    private final CardGroup previews = new CardGroup(CardGroupType.UNSPECIFIED);

    /** @return a new list of the cards of the deck that can get a new Orison */
    public static List<AbstractCard> cards() {
        List<AbstractCard> cards = new ArrayList<>();
        for (AbstractCard c : AbstractDungeon.player.masterDeck.group)
            if (AbstractOrison.canAttachOrison(c))
                cards.add(c);
        return cards;
    }

    /** @param cards cards from {@link #cards}. Not empty, because the player cannot close the screen without a choice */
    public void open(List<AbstractCard> cards, Supplier<AbstractOrison> newOrison, String prompt) {
        offers.clear();
        previews.clear();
        for (AbstractCard c : cards) {
            OrisonOffer offer = new OrisonOffer(c, newOrison.get());
            offers.add(offer);
            previews.group.add(offer.preview());
        }
        AbstractDungeon.gridSelectScreen.open(previews, 1, prompt, false, false, false, false);
    }

    /** @return the offer that the player chose, one time for each {@link #open}. Null when there is no new choice */
    public OrisonOffer choice() {
        List<AbstractCard> selected = AbstractDungeon.gridSelectScreen.selectedCards;
        if (offers.isEmpty() || AbstractDungeon.isScreenUp || selected.isEmpty())
            return null;
        OrisonOffer choice = offers.get(previews.group.indexOf(selected.get(0)));
        selected.clear();
        offers.clear();
        return choice;
    }
}
