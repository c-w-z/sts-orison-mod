package orison.core.relics;

import static orison.core.OrisonMod.makeID;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.rewards.RewardItem;

import orison.core.abstracts.AbstractOrison;
import orison.core.abstracts.AbstractOrisonRelic;
import orison.core.libs.OrisonGiver;
import orison.core.patches.fix.RewardFixingPatch;
import orison.utils.OrisonHelper;

/** @see RewardFixingPatch.GetRewardCardsPatch */
public class UnstainedChronicle extends AbstractOrisonRelic {

    public static final String ID = makeID(UnstainedChronicle.class.getSimpleName());

    // The Orisons that this relic added to cards that the player can get, for example the cards of a card reward.
    // The player can get Deus Ex Machina before the card, so the Orison of the card is obtained with the card.
    // AbstractOrison does not override equals(), so the set compares instances.
    private final Set<AbstractOrison> previewOrisons = Collections.newSetFromMap(new WeakHashMap<>());

    public UnstainedChronicle() {
        super(ID, RelicTier.RARE, LandingSound.FLAT);
    }

    @Override
    public void onEquip() {
        for (RewardItem reward : AbstractDungeon.combatRewardScreen.rewards)
            if (reward.cards != null)
                for (AbstractCard c : reward.cards)
                    onPreviewObtainCard(c);
    }

    @Override
    public void onPreviewObtainCard(AbstractCard c) {
        AbstractOrison orison = OrisonGiver.attachRandom(c);
        if (orison != null)
            previewOrisons.add(orison);
    }

    @Override
    public void onObtainCard(AbstractCard c) {
        for (AbstractOrison orison : OrisonHelper.getOrisons(c))
            if (previewOrisons.remove(orison))
                OrisonGiver.obtain(orison);
        OrisonGiver.attachRandom(c);
    }
}
