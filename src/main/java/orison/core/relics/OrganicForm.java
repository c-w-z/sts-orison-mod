package orison.core.relics;

import static orison.core.OrisonMod.makeID;

import com.evacipated.cardcrawl.mod.stslib.patches.bothInterfaces.OnCreateCardInterface;
import com.megacrit.cardcrawl.cards.AbstractCard;

import orison.core.abstracts.AbstractOrisonRelic;
import orison.core.libs.OrisonGiver;
import orison.core.patches.InitializeDeckPatch;

public class OrganicForm extends AbstractOrisonRelic implements OnCreateCardInterface {

    public static final String ID = makeID(OrganicForm.class.getSimpleName());

    public OrganicForm() {
        super(ID, RelicTier.RARE, LandingSound.FLAT);
    }

    /** @see InitializeDeckPatch */
    @Override
    public void onCreateCard(AbstractCard c) {
        if (OrisonGiver.attachRandom(c) != null)
            InitializeDeckPatch.onDeckInit(c);
    }
}
