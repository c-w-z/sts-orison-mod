package orison.core.configs;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeMap;

/** Other mods can read the public fields of {@link JsonConfigData} directly. Gson uses the field names as keys. */
public final class GlobalSetting {
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface Definition {
        int order();
        float balanced() default Float.NaN;
    }

    private static final List<GlobalSetting> ALL = orderedSettings();

    public static List<GlobalSetting> all() {
        return ALL;
    }

    private static List<GlobalSetting> orderedSettings() {
        TreeMap<Integer, GlobalSetting> settings = new TreeMap<>();
        for (Field field : JsonConfigData.class.getFields()) {
            Definition definition = field.getAnnotation(Definition.class);
            if (definition != null && settings.put(definition.order(), new GlobalSetting(field, definition)) != null)
                throw new IllegalStateException("Duplicate global setting position: " + definition.order());
        }
        return Collections.unmodifiableList(new ArrayList<>(settings.values()));
    }

    private final Field field;
    private final float balanced;

    private GlobalSetting(Field field, Definition definition) {
        this.field = field;
        this.balanced = definition.balanced();
    }

    public String key() {
        return field.getName();
    }

    public boolean isChance() {
        return field.getType() == float.class;
    }

    public boolean toggle(JsonConfigData data) {
        try {
            return field.getBoolean(data);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    public float chance(JsonConfigData data) {
        try {
            return field.getFloat(data);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    public void set(JsonConfigData data, boolean value) {
        try {
            field.setBoolean(data, value);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    public void set(JsonConfigData data, float value) {
        try {
            field.setFloat(data, value);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    void copy(JsonConfigData source, JsonConfigData target) {
        if (isChance())
            set(target, chance(source));
        else
            set(target, toggle(source));
    }

    void applyBalanced(JsonConfigData data) {
        if (!Float.isNaN(balanced))
            set(data, balanced);
    }

    void normalize(JsonConfigData data, JsonConfigData defaults) {
        if (!isChance())
            return;
        float value = chance(data);
        if (!Float.isFinite(value))
            set(data, chance(defaults));
        else if (value < 0F || value > 1F)
            set(data, Math.max(0F, Math.min(1F, value)));
    }
}
