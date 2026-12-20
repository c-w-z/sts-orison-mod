package orison.extensions.vanilla.orisons.common;

import static orison.core.OrisonMod.makeID;

import java.util.Arrays;
import java.util.List;

import com.megacrit.cardcrawl.actions.utility.UseCardAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.core.AbstractCreature;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.localization.UIStrings;

import basemod.abstracts.AbstractCardModifier;
import basemod.abstracts.AbstractCardModifier.SaveIgnore;
import orison.cardmodifiers.PrepareModifier;
import orison.cardmodifiers.RetainModifier;
import orison.core.abstracts.AbstractOrison;
import orison.core.configs.OrisonSettings;
import orison.core.configs.OrisonSettings.Uses;
import orison.core.configs.OrisonSettings.Value;
import orison.core.interfaces.OnInitializeDeck;

// 預備
@SaveIgnore
public class Prepare extends AbstractOrison implements OnInitializeDeck {

    public static final class Config {
        public static final OrisonSettings SETTINGS = OrisonSettings.common(0.5F, Uses.FIXED_INFINITE,
                new Value(1, 2));
    }

    public static final String ID = makeID(Prepare.class.getSimpleName());
    private static final UIStrings uiStrings = CardCrawlGame.languagePack.getUIString(ID);

    public Prepare() {
        this(false);
    }

    public Prepare(boolean adv) {
        super(ID, Config.SETTINGS, true, false, adv);
    }

    @Override
    public List<AbstractCardModifier> onInitDeckToAddModifiers() {
        return Arrays.asList(new RetainModifier(), new PrepareModifier(getModifiedValue(0)));
    }

    @Override
    protected void takeEffectOnUse(AbstractCard card, AbstractCreature target, UseCardAction action) {}

    @Override
    public AbstractOrison newInstance(boolean adv) {
        return new Prepare(adv);
    }

    @Override
    public String getTitle() {
        return uiStrings.TEXT[adv ? 1 : 0];
    }

    @Override
    public String getDescription() {
        return String.format(uiStrings.TEXT[2], getModifiedValue(0));
    }
}
