package orison.gametest;

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

import com.megacrit.cardcrawl.actions.utility.NewQueueCardAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.red.Strike_Red;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

import basemod.helpers.CardModifierManager;
import orison.core.abstracts.AbstractOrison;
import orison.extensions.vanilla.orisons.common.Bastion;

/** The scenarios that GameTest plays, in order. */
public final class Scenarios {

    private Scenarios() {
    }

    public static List<Scenario> all() {
        // The values are the defaults of v3.4.0, which the Classic preset keeps.
        return Arrays.asList(
                onUseBlock("Bastion", false, Bastion::new, 5),
                onUseBlock("Bastion", true, Bastion::new, 10));
    }

    /**
     * Plays a Strike with the Orison. Strike gives no Block, so all Block that the player gains comes from the
     * Orison.
     */
    private static Scenario onUseBlock(String name, boolean adv, Function<Boolean, AbstractOrison> newOrison,
            int block) {
        return new Scenario(name, adv, "Play Strike with the Orison on the first enemy", "Block +" + block) {
            private int blockBefore;

            @Override
            public void start() {
                AbstractPlayer player = AbstractDungeon.player;
                blockBefore = player.currentBlock;
                playFromHand(new Strike_Red(), newOrison.apply(adv));
            }

            @Override
            public String actual() {
                return "Block +" + (AbstractDungeon.player.currentBlock - blockBefore);
            }
        };
    }

    /** Puts the card into the hand and queues it as if the player played it on the first enemy. */
    private static void playFromHand(AbstractCard card, AbstractOrison orison) {
        // An Orison constructor loads textures and strings, so the game must be running when it is called.
        CardModifierManager.addModifier(card, orison);
        AbstractDungeon.player.hand.addToTop(card);
        AbstractDungeon.actionManager.addToBottom(
                new NewQueueCardAction(card, AbstractDungeon.getMonsters().monsters.get(0)));
    }
}
