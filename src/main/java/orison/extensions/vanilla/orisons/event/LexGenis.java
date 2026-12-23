package orison.extensions.vanilla.orisons.event;

import com.megacrit.cardcrawl.actions.common.MakeTempCardInHandAction;
import com.megacrit.cardcrawl.actions.utility.UseCardAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.core.AbstractCreature;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.localization.UIStrings;

import basemod.BaseMod;
import basemod.abstracts.AbstractCardModifier.SaveIgnore;
import basemod.helpers.CardModifierManager;
import static orison.core.OrisonMod.makeID;

import orison.cardmodifiers.ChangeCostUntilUseModifier;
import orison.cardmodifiers.EtherealModifier;
import orison.cardmodifiers.ExhaustModifier;
import orison.core.abstracts.AbstractOrison;
import orison.core.configs.OrisonSettings;
import orison.core.configs.OrisonSettings.Uses;
import orison.core.configs.OrisonSettings.Value;
import orison.extensions.vanilla.events.LexEvent;
import static orison.utils.Wiz.actB;

// 繁育
@SaveIgnore
public class LexGenis extends AbstractOrison {

    public static final class Config {
        public static final OrisonSettings SETTINGS = OrisonSettings.event(() -> LexEvent.ID, Uses.PER_BATTLE,
                new Value(0, 1));
    }

    public static final String ID = makeID(LexGenis.class.getSimpleName());
    private static final UIStrings uiStrings = CardCrawlGame.languagePack.getUIString(ID);

    public LexGenis() {
        this(false);
    }

    public LexGenis(boolean adv) {
        super(ID, Config.SETTINGS, true, false, adv);
    }

    @Override
    protected void takeEffectOnUse(AbstractCard card, AbstractCreature target, UseCardAction action) {
        AbstractCard copy = card.makeStatEquivalentCopy();
        CardModifierManager.removeAllModifiers(copy, false);
        CardModifierManager.addModifier(copy, new ExhaustModifier());
        CardModifierManager.addModifier(copy, new EtherealModifier());
        CardModifierManager.addModifier(copy, new ChangeCostUntilUseModifier(-getModifiedValue(0)));
        actB(() -> {
            addToTop(new MakeTempCardInHandAction(copy, BaseMod.MAX_HAND_SIZE - AbstractDungeon.player.hand.size()));
        });
    }

    @Override
    public AbstractOrison newInstance(boolean adv) {
        return new LexGenis(adv);
    }

    @Override
    public String getTitle() {
        return uiStrings.TEXT[adv ? 1 : 0];
    }

    @Override
    public String getDescription() {
        if (getModifiedValue(0) <= 0)
            return String.format(uiStrings.TEXT[2]);
        return String.format(uiStrings.TEXT[3], getModifiedValue(0));
    }
}
