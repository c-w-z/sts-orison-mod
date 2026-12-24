package orison.actions;

import static orison.core.OrisonMod.makeID;

import com.evacipated.cardcrawl.mod.stslib.actions.common.MultiGroupSelectAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.CardGroup.CardGroupType;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.vfx.UpgradeShineEffect;
import com.megacrit.cardcrawl.vfx.cardManip.ShowCardBrieflyEffect;

public class ForgingAction extends MultiGroupSelectAction {

    private static final String[] TEXT = CardCrawlGame.languagePack
            .getUIString(makeID(ForgingAction.class.getSimpleName())).TEXT;

    public ForgingAction(int amount) {
        super(String.format(TEXT[amount > 1 ? 1 : 0], amount), (cards, card2Group) -> {
            for (AbstractCard c : cards) {
                c.upgrade();
                AbstractCard tmpCard = c.makeStatEquivalentCopy();
                AbstractDungeon.effectList.add(0, new ShowCardBrieflyEffect(tmpCard));
                AbstractDungeon.topLevelEffects.add(new UpgradeShineEffect(tmpCard.target_x, tmpCard.target_y));
            }
        }, amount, c -> c.canUpgrade(), CardGroupType.DRAW_PILE, CardGroupType.DISCARD_PILE);
    }
}
