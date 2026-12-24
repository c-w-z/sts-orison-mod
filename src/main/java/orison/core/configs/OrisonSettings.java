package orison.core.configs;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

import orison.core.abstracts.AbstractOrison.UseType;
import orison.core.configs.JsonConfigData.OrisonData;

/** Keep each description in a nested class so reading it does not load the game's text or images. */
public final class OrisonSettings {
    public static final float MIN_RARITY = 0F, MAX_RARITY = 2F;
    public static final int MIN_LIMIT = 1, MAX_LIMIT = 10;

    public static final class Uses {
        public static final Uses EDITABLE = new Uses(UseType.INFINITE, 1);
        public static final Uses PER_BATTLE = new Uses(UseType.FINITE_BATTLE, 1);
        public static final Uses FIXED_INFINITE = new Uses(UseType.INFINITE, 1, true);

        private final UseType initial, balancedInitial;
        private final int limit, balancedLimit;
        private final boolean fixed;

        public Uses(UseType initial, int limit) {
            this(initial, checked(limit), false);
        }

        private Uses(UseType initial, int limit, boolean fixed) {
            this(initial, limit, initial, limit, fixed);
        }

        private Uses(UseType initial, int limit, UseType balancedInitial, int balancedLimit, boolean fixed) {
            this.initial = initial;
            this.limit = limit;
            this.balancedInitial = balancedInitial;
            this.balancedLimit = balancedLimit;
            this.fixed = fixed;
        }

        /** Returns the same uses with a different use type and use limit in the Balanced preset. */
        public Uses balanced(UseType type, int limit) {
            if (fixed)
                throw new IllegalStateException("The use type of the Orison is fixed");
            return new Uses(initial, this.limit, type, checked(limit), false);
        }

        private static int checked(int limit) {
            if (limit < MIN_LIMIT || limit > MAX_LIMIT)
                throw new IllegalArgumentException("Orison use limit outside the slider range");
            return limit;
        }
    }

    public static final class Value {
        public final int normal, advanced, min, max;
        private final int balancedNormal, balancedAdvanced;

        public Value(int normal, int advanced) {
            this(normal, advanced, 0, 10);
        }

        public Value(int normal, int advanced, int min, int max) {
            this(normal, advanced, min, max, normal, advanced);
        }

        private Value(int normal, int advanced, int min, int max, int balancedNormal, int balancedAdvanced) {
            for (int value : new int[] { normal, advanced, balancedNormal, balancedAdvanced })
                if (value < min || value > max)
                    throw new IllegalArgumentException("Orison default outside the slider range");
            this.normal = normal;
            this.advanced = advanced;
            this.min = min;
            this.max = max;
            this.balancedNormal = balancedNormal;
            this.balancedAdvanced = balancedAdvanced;
        }

        /** Returns the same value with different defaults in the Balanced preset. */
        public Value balanced(int normal, int advanced) {
            return new Value(this.normal, this.advanced, min, max, normal, advanced);
        }

        private int initial(boolean adv) {
            return adv ? advanced : normal;
        }

        private int balancedInitial(boolean adv) {
            return adv ? balancedAdvanced : balancedNormal;
        }
    }

    private enum Kind { COMMON, EVENT, UNAVAILABLE }

    public final List<Value> values;
    private final float rarity;
    private final Kind kind;
    private final Supplier<String> event;
    private final Uses uses;

    private OrisonSettings(Kind kind, float rarity, Supplier<String> event, Uses uses, Value[] values) {
        if (!(rarity >= MIN_RARITY && rarity <= MAX_RARITY))
            throw new IllegalArgumentException("Orison rarity outside the slider range");
        this.rarity = rarity;
        this.kind = kind;
        this.event = event;
        this.uses = uses;
        this.values = Collections.unmodifiableList(Arrays.asList(values.clone()));
    }

    public static OrisonSettings common(float rarity, Uses uses, Value... values) {
        return new OrisonSettings(Kind.COMMON, rarity, null, uses, values);
    }

    public static OrisonSettings event(Supplier<String> event, Uses uses, Value... values) {
        return new OrisonSettings(Kind.EVENT, 0F, event, uses, values);
    }

    public static OrisonSettings unavailable() {
        return new OrisonSettings(Kind.UNAVAILABLE, 0F, null, new Uses(UseType.INFINITE, -1, true), new Value[0]);
    }

    public String eventID() {
        return event == null ? null : event.get();
    }

    public boolean showRarity(boolean adv) {
        return kind == Kind.COMMON && !adv;
    }

    public boolean showEvent(boolean adv) {
        return event != null && !adv;
    }

    public boolean showUseType() {
        return !uses.fixed;
    }

    public boolean showUseSummary() {
        return !uses.fixed || kind == Kind.UNAVAILABLE;
    }

    public boolean showUseLimit(UseType type) {
        return showUseType() && type != UseType.INFINITE;
    }

    public OrisonData defaults(boolean adv) {
        List<Integer> initial = new ArrayList<>(values.size());
        for (Value value : values)
            initial.add(value.initial(adv));
        return new OrisonData(initial, uses.initial, uses.limit, rarity);
    }

    /** The defaults of the Balanced preset. */
    public OrisonData balancedDefaults(boolean adv) {
        List<Integer> initial = new ArrayList<>(values.size());
        for (Value value : values)
            initial.add(value.balancedInitial(adv));
        return new OrisonData(initial, uses.balancedInitial, uses.balancedLimit, rarity);
    }

    public float rarity(JsonConfigData config, String id) {
        OrisonData normal = config.getOrisonData(id, false);
        return normal == null || kind == Kind.UNAVAILABLE ? rarity : normal.rarity;
    }

    public UseType useType(JsonConfigData config, String id, boolean adv) {
        if (uses.fixed)
            return uses.initial;
        OrisonData data = config.getOrisonData(id, adv);
        return data == null ? uses.initial : data.useType;
    }

    public int useLimit(JsonConfigData config, String id, boolean adv) {
        OrisonData data = config.getOrisonData(id, adv);
        return data == null || kind == Kind.UNAVAILABLE ? uses.limit : data.useLimit;
    }

    public int value(JsonConfigData config, String id, boolean adv, int index) {
        OrisonData data = config.getOrisonData(id, adv);
        return data == null ? values.get(index).initial(adv) : data.values.get(index);
    }
}
