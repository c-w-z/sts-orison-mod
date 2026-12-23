package orison.core.abstracts;

import orison.core.abstracts.AbstractOrison.UseType;

/**
 * Counts the uses of one Orison in a combat, and decides if it can trigger again. It does not read the game state, so
 * JUnit can test it.
 */
final class OrisonUses {

    private int thisTurn = 0;
    private int thisBattle = 0;

    void startBattle() {
        thisTurn = 0;
        thisBattle = 0;
    }

    void startTurn() {
        thisTurn = 0;
    }

    void add() {
        thisTurn++;
        thisBattle++;
    }

    /** @return the uses that the limit leaves, or the limit itself for INFINITE. April Tribute does not change it. */
    int remaining(UseType type, int limit) {
        switch (type) {
            case FINITE_TURN:
                return limit - thisTurn;
            case FINITE_BATTLE:
                return limit - thisBattle;
            case INFINITE:
                return limit;
            default:
                throw new AssertionError(type);
        }
    }

    /** With April Tribute, an Orison triggers at most once per turn, also if its limit leaves more uses. */
    boolean isDisabled(UseType type, int limit, boolean hasAprilTribute) {
        return (hasAprilTribute && thisTurn >= 1) || remaining(type, limit) <= 0;
    }
}
