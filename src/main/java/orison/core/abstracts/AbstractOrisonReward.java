package orison.core.abstracts;

import static orison.core.OrisonMod.makeID;

import java.util.ArrayList;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.badlogic.gdx.graphics.Texture;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.random.Random;

import basemod.Pair;
import basemod.abstracts.CustomReward;
import orison.core.libs.OrisonGiver;
import orison.core.libs.OrisonOffer;
import orison.utils.OrisonHelper;

public abstract class AbstractOrisonReward extends CustomReward {

    private static final Logger logger = LogManager.getLogger(AbstractOrison.class);
    public static final String[] TEXT = CardCrawlGame.languagePack
            .getUIString(makeID(AbstractOrisonReward.class.getSimpleName())).TEXT;

    /** The options of the reward. A subclass adds them in its constructor. */
    public final List<OrisonOffer> offers = new ArrayList<>();
    // The previews of the offers, in the same order.
    private ArrayList<AbstractCard> cardsToDisplay;

    public AbstractOrisonReward(Texture icon, RewardType type) {
        super(icon, TEXT[0], type);
    }

    public boolean canAddToRewards() {
        return !offers.isEmpty();
    }

    @Override
    public boolean claimReward() {
        initializeCardsToDisplay();
        if (AbstractDungeon.screen == AbstractDungeon.CurrentScreen.COMBAT_REWARD) {
            AbstractDungeon.cardRewardScreen.customCombatOpen(cardsToDisplay, TEXT[0], true);
            AbstractDungeon.cardRewardScreen.rItem = this;
            AbstractDungeon.previousScreen = AbstractDungeon.CurrentScreen.COMBAT_REWARD;
        }
        return false;
    }

    public void takeReward() {
        int i = cardsToDisplay.indexOf(AbstractDungeon.cardRewardScreen.discoveryCard);
        if (i < 0) {
            logger.error("discoveryCard NOT found in Orison Reward cards");
            return;
        }
        offers.get(i).take(Settings.WIDTH / 2F, Settings.HEIGHT / 2F);
    }

    private void initializeCardsToDisplay() {
        cardsToDisplay = new ArrayList<>();
        for (OrisonOffer offer : offers)
            cardsToDisplay.add(offer.preview());
    }

    /**
     * @param adv the pool that replaces the Orisons of the with-orison cards. A card that can get no other Orison
     *            from it is not in the result
     * @return Pair of no-orison card list and with-orison card list
     */
    protected static Pair<List<AbstractCard>, List<AbstractCard>> getCardsWithoutOrisonFirst(
            List<AbstractCard> cards, int amount, boolean adv, Random random) {
        List<AbstractCard> orisonCards = new ArrayList<>();
        List<AbstractCard> noOrisonCards = new ArrayList<>();
        for (AbstractCard c : cards) {
            if (!AbstractOrison.canAttachOrison(c))
                continue;
            if (OrisonHelper.hasOrisons(c))
                orisonCards.add(c);
            else
                noOrisonCards.add(c);
        }
        List<AbstractCard> first = new ArrayList<>();
        while (first.size() < amount && !noOrisonCards.isEmpty()) {
            AbstractCard c = noOrisonCards.get(random.random(noOrisonCards.size() - 1));
            first.add(c);
            noOrisonCards.remove(c);
            logger.info("Rolled no-orison card: " + c.cardID);
        }
        List<AbstractCard> second = new ArrayList<>();
        while (first.size() + second.size() < amount && !orisonCards.isEmpty()) {
            AbstractCard c = orisonCards.get(random.random(orisonCards.size() - 1));
            orisonCards.remove(c);
            if (!OrisonGiver.hasReplacement(adv, OrisonHelper.getOrisons(c)))
                continue;
            second.add(c);
            logger.info("Rolled with-orison card: " + c.cardID);
        }
        return new Pair<>(first, second);
    }
}
