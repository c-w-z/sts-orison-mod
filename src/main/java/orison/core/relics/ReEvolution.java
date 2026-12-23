package orison.core.relics;

import static orison.core.OrisonMod.makeID;

import orison.core.abstracts.AbstractOrisonRelic;
import orison.core.libs.OrisonDrop;

/** @see OrisonDrop */
public class ReEvolution extends AbstractOrisonRelic {

    public static final String ID = makeID(ReEvolution.class.getSimpleName());

    public ReEvolution() {
        super(ID, RelicTier.BOSS, LandingSound.FLAT);
    }
}
