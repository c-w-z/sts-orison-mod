package orison.core.rewards;

import static orison.core.OrisonMod.makeRewardPath;

import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.badlogic.gdx.graphics.Texture;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

import basemod.Pair;
import orison.core.abstracts.AbstractOrison;
import orison.core.abstracts.AbstractOrisonReward;
import orison.core.libs.OrisonGiver;
import orison.core.libs.OrisonOffer;
import orison.core.patches.RewardTypePatch;
import orison.core.savables.OrisonRng;
import orison.utils.OrisonHelper;
import orison.utils.TexLoader;

public class RandomOrisonReward extends AbstractOrisonReward {

    private static final Logger logger = LogManager.getLogger(RandomOrisonReward.class);

    public static final RewardType TYPE = RewardTypePatch.RandomOrisonReward;
    private static final Texture ICON = TexLoader.getTexture(makeRewardPath(TYPE.name() + ".png"));

    public boolean adv;
    public int amount;

    /** @param advChance the chance of each Orison to become Advanced after the roll */
    public RandomOrisonReward(int amount, float advChance) {
        this(ICON, TYPE, amount, false, advChance);
    }

    protected RandomOrisonReward(Texture icon, RewardType type, int amount, boolean adv, float advChance) {
        super(icon, type);
        this.amount = amount;
        this.adv = adv;

        Pair<List<AbstractCard>, List<AbstractCard>> cardsRolled = getCardsWithoutOrisonFirst(
                AbstractDungeon.player.masterDeck.group, amount, adv, OrisonRng.get());
        List<AbstractCard> noOrisonCards = cardsRolled.getKey();
        List<AbstractCard> withOrisonCards = cardsRolled.getValue();

        // The roll has no Orison if no Orison in the pool has a rarity above 0.
        List<AbstractOrison> newOrisons = OrisonGiver.roll(adv, noOrisonCards.size());
        for (int i = 0; i < newOrisons.size(); i++)
            addOffer(noOrisonCards.get(i), newOrisons.get(i));

        for (AbstractCard c : withOrisonCards) {
            List<AbstractOrison> oldOrisons = OrisonHelper.getOrisons(c);
            oldOrisons.forEach(o -> logger.info("card " + c.cardID + " has orison: " + o.identifier(c)));
            // The advanced chance below can only make the form go up, so the Orison stays a change.
            addOffer(c, OrisonGiver.rollReplacement(adv, oldOrisons));
        }

        for (OrisonOffer offer : offers) {
            if (!offer.orison.adv)
                offer.orison.adv = OrisonRng.get().randomBoolean(advChance);
        }
    }

    private void addOffer(AbstractCard card, AbstractOrison orison) {
        logger.info("Rolled orison: " + orison.id + " on card: " + card.cardID);
        offers.add(new OrisonOffer(card, orison));
    }
}
