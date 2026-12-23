package orison.core.libs;

import static org.junit.Assert.*;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

import org.junit.Before;
import org.junit.Test;

import orison.core.configs.JsonConfigData;
import orison.core.libs.OrisonDrop.Relic;
import orison.core.libs.OrisonDrop.RoomType;

public class OrisonDropTest {

    private static final Set<Relic> NO_RELICS = Collections.emptySet();

    private final JsonConfigData settings = new JsonConfigData();

    /** Each chance differs, so a room that uses the setting of another room fails. */
    @Before
    public void setChances() {
        settings.MONSTER_DROP_ORISON_CHANCE = 0.1F;
        settings.MONSTER_DROP_ORISON_ADV_CHANCE = 0.2F;
        settings.ELITE_DROP_ORISON_CHANCE = 0.3F;
        settings.ELITE_DROP_ORISON_ADV_CHANCE = 0.4F;
        settings.BOSS_DROP_ORISON_CHANCE = 0.5F;
        settings.BOSS_DROP_ORISON_ADV_CHANCE = 0.6F;
        settings.TREASURE_DROP_ORISON_CHANCE = 0.7F;
        settings.TREASURE_DROP_ORISON_ADV_CHANCE = 0.8F;
    }

    @Test
    public void usesTheChancesOfTheRoom() {
        assertChances(RoomType.MONSTER, NO_RELICS, 0.1F, 0.2F);
        assertChances(RoomType.ELITE, NO_RELICS, 0.3F, 0.4F);
        assertChances(RoomType.BOSS, NO_RELICS, 0.5F, 0.6F);
        assertChances(RoomType.TREASURE, NO_RELICS, 0.7F, 0.8F);
        assertChances(RoomType.OTHER, NO_RELICS, 0F, 0F);
    }

    @Test
    public void usesTheLinkOfTheRoom() {
        for (RoomType linked : RoomType.values()) {
            settings.MONSTER_DROP_ORISON_LINKED = linked == RoomType.MONSTER;
            settings.ELITE_DROP_ORISON_LINKED = linked == RoomType.ELITE;
            settings.BOSS_DROP_ORISON_LINKED = linked == RoomType.BOSS;
            boolean hasSetting = linked != RoomType.TREASURE && linked != RoomType.OTHER;
            for (RoomType room : RoomType.values())
                assertEquals(room + " with the link of " + linked, hasSetting && room == linked,
                        OrisonDrop.of(room, NO_RELICS, settings).linked);
        }
    }

    @Test
    public void burialGroundsSighsAlwaysDropsAfterCombats() {
        Set<Relic> relics = EnumSet.of(Relic.BURIAL_GROUNDS_SIGHS);
        assertChances(RoomType.MONSTER, relics, 1F, 0.2F);
        assertChances(RoomType.ELITE, relics, 1F, 0.4F);
        assertChances(RoomType.BOSS, relics, 1F, 0.6F);
        assertChances(RoomType.TREASURE, relics, 0.7F, 0.8F);
        assertChances(RoomType.OTHER, relics, 0F, 0F);
    }

    @Test
    public void twistedTwinsChangeTheAmountInEachRoom() {
        for (RoomType room : RoomType.values()) {
            assertEquals(3, OrisonDrop.of(room, NO_RELICS, settings).amount);
            assertEquals(4, OrisonDrop.of(room, EnumSet.of(Relic.TWISTED_TWINS_WHITE), settings).amount);
            assertEquals(1, OrisonDrop.of(room, EnumSet.of(Relic.TWISTED_TWINS_BLACK), settings).amount);
            assertEquals(2, OrisonDrop.of(room, EnumSet.of(Relic.TWISTED_TWINS_WHITE, Relic.TWISTED_TWINS_BLACK),
                    settings).amount);
        }
    }

    @Test
    public void reEvolutionAddsARewardOnlyAfterElites() {
        for (RoomType room : RoomType.values()) {
            assertEquals(room.name(), room == RoomType.ELITE,
                    OrisonDrop.of(room, EnumSet.of(Relic.RE_EVOLUTION), settings).extraAdvReward);
            assertFalse(room.name(),
                    OrisonDrop.of(room, EnumSet.complementOf(EnumSet.of(Relic.RE_EVOLUTION)), settings).extraAdvReward);
        }
    }

    private void assertChances(RoomType room, Set<Relic> relics, float chance, float advChance) {
        OrisonDrop drop = OrisonDrop.of(room, relics, settings);
        assertEquals(room.name(), chance, drop.chance, 0F);
        assertEquals(room.name(), advChance, drop.advChance, 0F);
    }
}
