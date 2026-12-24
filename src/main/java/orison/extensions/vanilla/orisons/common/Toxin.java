package orison.extensions.vanilla.orisons.common;

import static orison.core.OrisonMod.makeID;

import com.evacipated.cardcrawl.mod.stslib.actions.common.AllEnemyApplyPowerAction;
import com.megacrit.cardcrawl.actions.utility.UseCardAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.core.AbstractCreature;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.localization.UIStrings;
import com.megacrit.cardcrawl.powers.PoisonPower;

import basemod.abstracts.AbstractCardModifier.SaveIgnore;
import orison.actions.TriggerAllEnemiesPoisonAction;
import orison.core.abstracts.AbstractOrison;
import orison.core.configs.OrisonSettings;
import orison.core.configs.OrisonSettings.Uses;
import orison.core.configs.OrisonSettings.Value;

// 毒素
@SaveIgnore
public class Toxin extends AbstractOrison {

    public static final class Config {
        public static final OrisonSettings SETTINGS = OrisonSettings.common(1F, Uses.EDITABLE,
                new Value(3, 6, 0, 20), new Value(15, 30, 0, 100).balanced(0, 0));
    }

    public static final String ID = makeID(Toxin.class.getSimpleName());
    private static final UIStrings uiStrings = CardCrawlGame.languagePack.getUIString(ID);

    public Toxin() {
        this(false);
    }

    public Toxin(boolean adv) {
        super(ID, Config.SETTINGS, true, false, adv);
    }

    @Override
    protected void takeEffectOnUse(AbstractCard card, AbstractCreature target, UseCardAction action) {
        int val = getModifiedValue(0);
        addToBot(new AllEnemyApplyPowerAction(AbstractDungeon.player, val,
                m -> new PoisonPower(m, AbstractDungeon.player, val)));
        int percent = getModifiedValue(1);
        if (percent > 0)
            addToBot(new TriggerAllEnemiesPoisonAction(AbstractDungeon.player, percent));
    }

    @Override
    public AbstractOrison newInstance(boolean adv) {
        return new Toxin(adv);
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
