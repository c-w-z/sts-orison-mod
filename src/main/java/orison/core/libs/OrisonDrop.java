package orison.core.libs;

import java.util.EnumSet;
import java.util.Set;

import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.neow.NeowRoom;
import com.megacrit.cardcrawl.rooms.AbstractRoom;
import com.megacrit.cardcrawl.rooms.MonsterRoomBoss;
import com.megacrit.cardcrawl.rooms.MonsterRoomElite;
import com.megacrit.cardcrawl.rooms.RestRoom;
import com.megacrit.cardcrawl.rooms.ShopRoom;
import com.megacrit.cardcrawl.rooms.TreasureRoom;
import com.megacrit.cardcrawl.rooms.TreasureRoomBoss;

import orison.core.configs.JsonConfig;
import orison.core.configs.JsonConfigData;
import orison.core.relics.BurialGroundsSighs;
import orison.core.relics.ReEvolution;
import orison.core.relics.TwistedTwinsBlack;
import orison.core.relics.TwistedTwinsWhite;

/**
 * The Orison rewards that a room drops, from the type of the room, the relics of the player and the settings.
 *
 * {@link #of} holds the rules. It does not read the game state, so JUnit can test it.
 */
public final class OrisonDrop {

    enum RoomType {
        /** A normal combat, also in an event. */
        MONSTER,
        ELITE,
        BOSS,
        TREASURE,
        /** A room that drops no Orison. */
        OTHER
    }

    /** The relics that change the drop. */
    enum Relic {
        BURIAL_GROUNDS_SIGHS,
        RE_EVOLUTION,
        TWISTED_TWINS_BLACK,
        TWISTED_TWINS_WHITE
    }

    /** The chance that the room drops Orison rewards. */
    public final float chance;
    /** The chance of each normal Orison in the reward to become Advanced. */
    public final float advChance;
    /** True if the player can take only one of the Orison reward and the card reward. */
    public final boolean linked;
    /** The number of Orisons in each reward. */
    public final int amount;
    /** True if the drop has a second reward, with only Advanced Orisons. */
    public final boolean extraAdvReward;

    private OrisonDrop(float chance, float advChance, boolean linked, int amount, boolean extraAdvReward) {
        this.chance = chance;
        this.advChance = advChance;
        this.linked = linked;
        this.amount = amount;
        this.extraAdvReward = extraAdvReward;
    }

    public static OrisonDrop inCurrentRoom() {
        Set<Relic> relics = EnumSet.noneOf(Relic.class);
        if (AbstractDungeon.player.hasRelic(BurialGroundsSighs.ID))
            relics.add(Relic.BURIAL_GROUNDS_SIGHS);
        if (AbstractDungeon.player.hasRelic(ReEvolution.ID))
            relics.add(Relic.RE_EVOLUTION);
        if (AbstractDungeon.player.hasRelic(TwistedTwinsBlack.ID))
            relics.add(Relic.TWISTED_TWINS_BLACK);
        if (AbstractDungeon.player.hasRelic(TwistedTwinsWhite.ID))
            relics.add(Relic.TWISTED_TWINS_WHITE);
        return of(typeOf(AbstractDungeon.getCurrRoom()), relics, JsonConfig.getConfig());
    }

    private static RoomType typeOf(AbstractRoom room) {
        if (room instanceof TreasureRoom)
            return RoomType.TREASURE;
        if (room instanceof MonsterRoomBoss)
            return RoomType.BOSS;
        if (room instanceof MonsterRoomElite)
            return RoomType.ELITE;
        // The potion reward of Neow opens the combat reward screen, but there was no combat.
        if (room == null || room instanceof NeowRoom || room instanceof TreasureRoomBoss || room instanceof RestRoom
                || room instanceof ShopRoom)
            return RoomType.OTHER;
        // The room of a combat in an event is not a MonsterRoom.
        return room.event == null || !room.event.noCardsInRewards ? RoomType.MONSTER : RoomType.OTHER;
    }

    static OrisonDrop of(RoomType room, Set<Relic> relics, JsonConfigData settings) {
        float chance;
        float advChance;
        boolean linked;
        switch (room) {
            case MONSTER:
                chance = settings.MONSTER_DROP_ORISON_CHANCE;
                advChance = settings.MONSTER_DROP_ORISON_ADV_CHANCE;
                linked = settings.MONSTER_DROP_ORISON_LINKED;
                break;
            case ELITE:
                chance = settings.ELITE_DROP_ORISON_CHANCE;
                advChance = settings.ELITE_DROP_ORISON_ADV_CHANCE;
                linked = settings.ELITE_DROP_ORISON_LINKED;
                break;
            case BOSS:
                chance = settings.BOSS_DROP_ORISON_CHANCE;
                advChance = settings.BOSS_DROP_ORISON_ADV_CHANCE;
                linked = settings.BOSS_DROP_ORISON_LINKED;
                break;
            case TREASURE:
                chance = settings.TREASURE_DROP_ORISON_CHANCE;
                advChance = settings.TREASURE_DROP_ORISON_ADV_CHANCE;
                linked = false;
                break;
            case OTHER:
                chance = 0F;
                advChance = 0F;
                linked = false;
                break;
            default:
                throw new AssertionError(room);
        }

        boolean combat = room == RoomType.MONSTER || room == RoomType.ELITE || room == RoomType.BOSS;
        if (combat && relics.contains(Relic.BURIAL_GROUNDS_SIGHS))
            chance = 1F;

        int amount = 3;
        if (relics.contains(Relic.TWISTED_TWINS_WHITE))
            amount += 1;
        if (relics.contains(Relic.TWISTED_TWINS_BLACK))
            amount -= 2;

        return new OrisonDrop(chance, advChance, linked, amount,
                room == RoomType.ELITE && relics.contains(Relic.RE_EVOLUTION));
    }
}
