package orison.core.libs;

import basemod.BaseMod;
import basemod.eventUtil.AddEventParams;
import basemod.eventUtil.EventUtils.EventType;
import com.megacrit.cardcrawl.events.AbstractEvent;
import orison.core.configs.JsonConfig;
import orison.extensions.vanilla.events.LexEvent;
import orison.extensions.vanilla.events.NourishingMother;

public class EventLib {

    public static void initialize() {
        addEvent(NourishingMother.ID, NourishingMother.class);
        addEvent(LexEvent.ID, LexEvent.class);
    }

    private static void addEvent(String id, Class<? extends AbstractEvent> eventClass) {
        BaseMod.addEvent(new AddEventParams.Builder(id, eventClass)
                .eventType(EventType.NORMAL)
                .bonusCondition(() -> getEnable(id))
                .create());
    }

    public static boolean getEnable(String eventID) {
        return JsonConfig.getConfig().eventEnabledMap.getOrDefault(eventID, true);
    }

    public static void saveEnable(String eventID, boolean newVal) {
        JsonConfig.edit(config -> config.eventEnabledMap.put(eventID, newVal));
    }
}
