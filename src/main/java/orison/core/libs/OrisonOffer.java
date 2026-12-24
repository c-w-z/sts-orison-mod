package orison.core.libs;

import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.vfx.UpgradeShineEffect;
import com.megacrit.cardcrawl.vfx.cardManip.ShowCardBrieflyEffect;

import orison.core.abstracts.AbstractOrison;

/** A new Orison for a card of the deck that the player can choose, for example in a reward or an event. */
public final class OrisonOffer {

    public final AbstractCard card;
    public final AbstractOrison orison;

    /** @param card a card of the deck for which {@link AbstractOrison#canAttachOrison} is true */
    public OrisonOffer(AbstractCard card, AbstractOrison orison) {
        this.card = card;
        this.orison = orison;
    }

    /** @return a new copy of the card for a selection screen. It shows the new Orison, next to the old one. */
    public AbstractCard preview() {
        AbstractCard copy = card.makeStatEquivalentCopy();
        OrisonGiver.show(copy, orison);
        return copy;
    }

    /** Attaches the Orison to the card, and shows the card at the position on the screen. */
    public void take(float x, float y) {
        OrisonGiver.attach(card, orison);
        // 不知道為啥在AbstractDungeon.effectList加ShowCardBrieflyEffect沒有任何反應，要加在topLevelEffects
        // 明明那些升級卡牌的事件是加在effectList的，很奇怪
        // 也有可能是effectList會被CombatRewardScreen擋住？
        AbstractDungeon.topLevelEffects.add(new ShowCardBrieflyEffect(card.makeStatEquivalentCopy(), x, y));
        AbstractDungeon.topLevelEffects.add(new UpgradeShineEffect(x, y));
    }
}
