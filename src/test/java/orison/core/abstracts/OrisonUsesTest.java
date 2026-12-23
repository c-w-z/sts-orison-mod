package orison.core.abstracts;

import static org.junit.Assert.*;

import org.junit.Test;

import orison.core.abstracts.AbstractOrison.UseType;

public class OrisonUsesTest {

    private final OrisonUses uses = new OrisonUses();

    @Test
    public void turnLimitResetsEachTurn() {
        assertUses(UseType.FINITE_TURN, 2, 2, false);
        uses.add();
        assertUses(UseType.FINITE_TURN, 2, 1, false);
        uses.add();
        assertUses(UseType.FINITE_TURN, 2, 0, true);
        uses.startTurn();
        assertUses(UseType.FINITE_TURN, 2, 2, false);
    }

    @Test
    public void battleLimitStaysAcrossTurnsAndResetsEachBattle() {
        uses.add();
        uses.startTurn();
        assertUses(UseType.FINITE_BATTLE, 2, 1, false);
        uses.add();
        uses.startTurn();
        assertUses(UseType.FINITE_BATTLE, 2, 0, true);
        uses.startBattle();
        assertUses(UseType.FINITE_BATTLE, 2, 2, false);
    }

    @Test
    public void battleStartAlsoResetsTheTurnLimit() {
        uses.add();
        uses.startBattle();
        assertUses(UseType.FINITE_TURN, 1, 1, false);
        assertFalse(uses.isDisabled(UseType.INFINITE, 1, true));
    }

    /** The Error Orison has no limit above 0, so it is always disabled. */
    @Test
    public void infiniteIsDisabledOnlyWithoutALimitAboveZero() {
        for (int i = 0; i < 20; i++)
            uses.add();
        assertUses(UseType.INFINITE, 1, 1, false);
        assertUses(UseType.INFINITE, 0, 0, true);
        assertUses(UseType.INFINITE, -1, -1, true);
    }

    /** The settings can lower the limit in a combat, after the Orison triggers. */
    @Test
    public void limitBelowTheUsesDisables() {
        uses.add();
        uses.add();
        uses.add();
        assertUses(UseType.FINITE_TURN, 1, -2, true);
        assertUses(UseType.FINITE_BATTLE, 1, -2, true);
    }

    @Test
    public void aprilTributeAllowsOneUsePerTurn() {
        for (UseType type : UseType.values()) {
            uses.startBattle();
            assertFalse(type.name(), uses.isDisabled(type, 5, true));
            uses.add();
            assertTrue(type.name(), uses.isDisabled(type, 5, true));
            assertFalse(type.name(), uses.isDisabled(type, 5, false));
            uses.startTurn();
            assertFalse(type.name(), uses.isDisabled(type, 5, true));
        }
    }

    @Test
    public void aprilTributeKeepsTheBattleLimit() {
        uses.add();
        uses.startTurn();
        assertTrue(uses.isDisabled(UseType.FINITE_BATTLE, 1, true));
    }

    private void assertUses(UseType type, int limit, int remaining, boolean disabled) {
        assertEquals(remaining, uses.remaining(type, limit));
        assertEquals(disabled, uses.isDisabled(type, limit, false));
    }
}
