package orison.core.libs;

import static orison.core.OrisonMod.orisonExtensions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.random.Random;

import basemod.helpers.CardModifierManager;
import orison.cardmodifiers.ShowOrisonChangeModifier;
import orison.core.abstracts.AbstractOrison;
import orison.core.interfaces.OrisonExtension;
import orison.core.relics.DeusExMachina;
import orison.core.savables.OrisonRng;
import orison.utils.OrisonHelper;

/**
 * Gives the player new Orisons: rolls them from the pool, and makes them Advanced if the player has Deus Ex Machina.
 *
 * The player can get Deus Ex Machina between the roll and the Orison, so a roll does not apply the relic.
 * {@link #attach}, {@link #attachRandom} and {@link #show} apply it. A copy or a loaded save of a card does not use
 * them, so the relic does not change the Orisons that the player had before it.
 *
 * The package-private methods hold the rules. They do not read the game state, so JUnit can test them.
 */
public final class OrisonGiver {

    private static final Logger logger = LogManager.getLogger(OrisonGiver.class);

    private OrisonGiver() {}

    /**
     * Rolls Orisons from the pool by rarity. An Orison repeats only if fewer Orisons than the amount have a rarity
     * above 0.
     *
     * @return a new list, with fewer Orisons than the amount only if no Orison in the pool has a rarity above 0
     */
    public static List<AbstractOrison> roll(boolean adv, int amount) {
        List<AbstractOrison> orisons = rollFromPool(adv, amount, false, o -> false);
        if (orisons.size() < amount)
            orisons.addAll(rollFromPool(adv, amount - orisons.size(), true, o -> false));
        return orisons;
    }

    /**
     * Rolls an Orison to replace the old ones of a card.
     *
     * @return an Orison that differs from each old one when the player gets it, or null if the pool has none
     */
    public static AbstractOrison rollReplacement(boolean adv, List<AbstractOrison> oldOrisons) {
        List<AbstractOrison> orisons = rollFromPool(adv, 1, false, o -> !isReplacement(o, oldOrisons));
        return orisons.isEmpty() ? null : orisons.get(0);
    }

    /**
     * True if the pool has an Orison with a rarity above 0 that can replace the old ones of a card. Then
     * {@link #rollReplacement} does not return null. This method uses no random number.
     */
    public static boolean hasReplacement(boolean adv, List<AbstractOrison> oldOrisons) {
        for (AbstractOrison o : pool(adv))
            if (o.getRarity() > 0 && isReplacement(o, oldOrisons))
                return true;
        return false;
    }

    private static boolean isReplacement(AbstractOrison orison, List<AbstractOrison> oldOrisons) {
        for (AbstractOrison old : oldOrisons)
            if (!isChange(old.id, old.adv, orison.id, advWhenObtained(orison)))
                return false;
        return true;
    }

    /** Attaches a new Orison to a card. The caller checks {@link AbstractOrison#canAttachOrison}. */
    public static void attach(AbstractCard card, AbstractOrison orison) {
        obtain(orison);
        CardModifierManager.addModifier(card, orison);
    }

    /**
     * Attaches a random normal Orison to a card that can have an Orison and has none.
     *
     * @return the Orison, or null if the card gets none
     */
    public static AbstractOrison attachRandom(AbstractCard card) {
        if (!AbstractOrison.canAttachOrison(card) || OrisonHelper.hasOrisons(card))
            return null;
        List<AbstractOrison> orisons = roll(false, 1);
        if (orisons.isEmpty())
            return null;
        attach(card, orisons.get(0));
        return orisons.get(0);
    }

    /** Shows a new Orison on a copy of a card, next to the old Orison if the card has one. */
    static void show(AbstractCard copy, AbstractOrison orison) {
        List<AbstractOrison> oldOrisons = OrisonHelper.getOrisons(copy);
        if (oldOrisons.isEmpty()) {
            attach(copy, orison);
            return;
        }
        obtain(orison);
        CardModifierManager.addModifier(copy, new ShowOrisonChangeModifier(oldOrisons.get(0), orison));
    }

    /**
     * Applies Deus Ex Machina to a new Orison that is already on the card that the player gets. For other new Orisons,
     * use {@link #attach}.
     */
    public static void obtain(AbstractOrison orison) {
        if (!orison.adv && advWhenObtained(orison)) {
            logger.info("relic DeusExMachina take effect");
            orison.adv = true;
        }
    }

    private static boolean advWhenObtained(AbstractOrison orison) {
        return advWhenObtained(orison.adv, orison.hasAdv,
                AbstractDungeon.player != null && AbstractDungeon.player.hasRelic(DeusExMachina.ID));
    }

    private static List<AbstractOrison> rollFromPool(boolean adv, int amount, boolean allowDup,
            Predicate<AbstractOrison> except) {
        List<AbstractOrison> pool = pool(adv);
        pool.removeIf(except);

        List<AbstractOrison> orisons = pickByWeight(pool, AbstractOrison::getRarity, amount, allowDup,
                OrisonRng.get());
        orisons.forEach(o -> logger.debug("rolled: " + o.id));
        return orisons;
    }

    private static List<AbstractOrison> pool(boolean adv) {
        List<AbstractOrison> pool = new ArrayList<>();
        for (OrisonExtension extension : orisonExtensions)
            extension.addCommonOrisonsToPool(pool, adv);
        pool.removeIf(Objects::isNull);
        return pool;
    }

    /** True if a new Orison is Advanced when the player gets it. The relic can only make a normal form Advanced. */
    static boolean advWhenObtained(boolean adv, boolean hasAdv, boolean hasDeusExMachina) {
        return adv || (hasAdv && hasDeusExMachina);
    }

    /**
     * True if the new Orison is a change for a card with the old one. With the same ID, only an Advanced Orison in
     * place of a normal one is a change.
     */
    static boolean isChange(String oldId, boolean oldAdv, String newId, boolean newAdv) {
        return !oldId.equals(newId) || (newAdv && !oldAdv);
    }

    /**
     * Picks n items at random by weight.
     *
     * @return a new list. Without allowDup, it has all items in a random order if n is not less than their number. It
     *         has fewer than n items if no item with a weight above 0 is left.
     */
    static <T> List<T> pickByWeight(List<T> items, ToDoubleFunction<T> weight, int n, boolean allowDup,
            Random random) {
        List<T> pool = new ArrayList<>(items);
        if (!allowDup && n >= pool.size()) {
            Collections.shuffle(pool, random.random);
            return pool;
        }

        List<T> picked = new ArrayList<>();
        while (picked.size() < n) {
            int i = pickIndex(pool, weight, random);
            if (i < 0)
                break;
            picked.add(allowDup ? pool.get(i) : pool.remove(i));
        }
        return picked;
    }

    /** @return the index of an item, or -1 if no item has a weight above 0. */
    private static <T> int pickIndex(List<T> pool, ToDoubleFunction<T> weight, Random random) {
        float total = 0;
        for (T item : pool)
            total += (float) weight.applyAsDouble(item);
        if (total <= 0)
            return -1;

        float r = random.random(total);
        float cumulative = 0;
        for (int i = 0; i < pool.size(); i++) {
            cumulative += (float) weight.applyAsDouble(pool.get(i));
            if (r < cumulative)
                return i;
        }
        return pool.size() - 1; // r can be equal to the total
    }
}
