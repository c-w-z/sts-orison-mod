package orison.extensions.vanilla.orisons.common;

import static orison.core.OrisonMod.makeID;

import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.actions.utility.UseCardAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.core.AbstractCreature;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.localization.UIStrings;
import com.megacrit.cardcrawl.powers.ThornsPower;

import basemod.abstracts.AbstractCardModifier.SaveIgnore;
import orison.actions.InvokeSpikeToAllEnemiesAction;
import orison.core.abstracts.AbstractOrison;
import orison.core.configs.OrisonSettings;
import orison.core.configs.OrisonSettings.Uses;
import orison.core.configs.OrisonSettings.Value;

// 尖刺
@SaveIgnore
public class Spike extends AbstractOrison {

    public static final class Config {
        public static final OrisonSettings SETTINGS = OrisonSettings.common(1F,
                Uses.EDITABLE.balanced(UseType.FINITE_BATTLE, 2),
                new Value(3, 6, 0, 20), new Value(25, 50, 0, 100).balanced(0, 0));
    }

    public static final String ID = makeID(Spike.class.getSimpleName());
    private static final UIStrings uiStrings = CardCrawlGame.languagePack.getUIString(ID);

    public Spike() {
        this(false);
    }

    public Spike(boolean adv) {
        super(ID, Config.SETTINGS, true, false, adv);
    }

    @Override
    protected void takeEffectOnUse(AbstractCard card, AbstractCreature target, UseCardAction action) {
        addToBot(new ApplyPowerAction(AbstractDungeon.player, AbstractDungeon.player,
                new ThornsPower(AbstractDungeon.player, getModifiedValue(0))));
        int percent = getModifiedValue(1);
        if (percent > 0)
            addToBot(new InvokeSpikeToAllEnemiesAction(AbstractDungeon.player, percent));
    }

    @Override
    public AbstractOrison newInstance(boolean adv) {
        return new Spike(adv);
    }

    @Override
    public String getTitle() {
        return uiStrings.TEXT[adv ? 1 : 0];
    }

    @Override
    public String getDescription() {
        int percent = getModifiedValue(1);
        if (percent <= 0)
            return String.format(uiStrings.TEXT[2], getModifiedValue(0));
        return String.format(uiStrings.TEXT[3], getModifiedValue(0), percent);
    }
}
