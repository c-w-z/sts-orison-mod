package orison.core.libs;

import static org.junit.Assert.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import com.megacrit.cardcrawl.random.Random;

public class OrisonGiverTest {

    private static final List<String> ITEMS = Arrays.asList("a", "b", "c", "d");

    private final Random random = new Random(1L);

    @Test
    public void picksInProportionToTheWeights() {
        Map<String, Double> weights = new HashMap<>();
        weights.put("a", 0D);
        weights.put("b", 0.5);
        weights.put("c", 1.5);
        weights.put("d", 2D);
        int n = 40000;
        List<String> picked = OrisonGiver.pickByWeight(ITEMS, weights::get, n, true, random);
        assertEquals(n, picked.size());
        for (String item : ITEMS)
            assertEquals(item, weights.get(item) / 4, Collections.frequency(picked, item) / (double) n, 0.02);
    }

    @Test
    public void repeatsNoItemWithoutDuplicates() {
        for (int i = 0; i < 200; i++) {
            List<String> picked = OrisonGiver.pickByWeight(ITEMS, item -> 1, 3, false, random);
            assertEquals(3, picked.size());
            assertEquals(3, new HashSet<>(picked).size());
        }
        assertEquals("The input list stays the same", Arrays.asList("a", "b", "c", "d"), ITEMS);
    }

    @Test
    public void givesEachItemOnceWhenTheAmountIsTooLarge() {
        for (int n : new int[] { 4, 9 }) {
            List<String> picked = OrisonGiver.pickByWeight(ITEMS, item -> 1, n, false, random);
            assertEquals(4, picked.size());
            assertEquals(new HashSet<>(ITEMS), new HashSet<>(picked));
        }
    }

    @Test
    public void stopsWhenNoItemHasAWeight() {
        assertEquals(Collections.singletonList("b"),
                OrisonGiver.pickByWeight(ITEMS, item -> item.equals("b") ? 1 : 0, 3, false, random));
        assertTrue(OrisonGiver.pickByWeight(ITEMS, item -> 0, 3, true, random).isEmpty());
        assertTrue(OrisonGiver.pickByWeight(Collections.<String>emptyList(), item -> 1, 3, true, random).isEmpty());
        assertTrue(OrisonGiver.pickByWeight(ITEMS, item -> 1, 0, false, random).isEmpty());
    }

    /** A seed gives the same rewards only if the order of the picks stays the same. */
    @Test
    public void givesTheSameItemsForASeed() {
        List<String> weighted = OrisonGiver.pickByWeight(ITEMS, item -> item.charAt(0) - 'a' + 1, 10, true, random);
        assertEquals("bcdcddcbbb", String.join("", weighted));
        List<String> shuffled = OrisonGiver.pickByWeight(Arrays.asList("a", "b", "c", "d", "e", "f", "g", "h"),
                item -> 1, 8, false, random);
        assertEquals("hdbagfec", String.join("", shuffled));
    }

    /** A seed gives the same rewards only if each pick uses the random number generator once. */
    @Test
    public void usesOneRandomNumberForEachPick() {
        OrisonGiver.pickByWeight(ITEMS, item -> 1, 3, false, random);
        assertEquals(3, random.counter);
        OrisonGiver.pickByWeight(ITEMS, item -> 0, 3, true, random);
        assertEquals(3, random.counter);
    }

    @Test
    public void deusExMachinaMakesOnlyAFormThatExistsAdvanced() {
        assertFalse(OrisonGiver.advWhenObtained(false, true, false));
        assertTrue(OrisonGiver.advWhenObtained(false, true, true));
        assertFalse(OrisonGiver.advWhenObtained(false, false, true));
        assertTrue(OrisonGiver.advWhenObtained(true, true, false));
    }

    @Test
    public void sameOrisonIsAChangeOnlyFromNormalToAdvanced() {
        assertTrue(OrisonGiver.isChange("Bastion", false, "Bastion", true));
        assertFalse(OrisonGiver.isChange("Bastion", false, "Bastion", false));
        assertFalse(OrisonGiver.isChange("Bastion", true, "Bastion", true));
        assertFalse(OrisonGiver.isChange("Bastion", true, "Bastion", false));
        assertTrue(OrisonGiver.isChange("Bastion", true, "Burst", false));
    }
}
