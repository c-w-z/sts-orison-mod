package orison.core.libs;

import basemod.BaseMod;
import basemod.eventUtil.AddEventParams;
import basemod.eventUtil.EventUtils.EventType;
import orison.core.configs.JsonConfig;
import orison.extensions.vanilla.events.NourishingMother;

public class EventLib {

    public static void initialize() {
        BaseMod.addEvent(new AddEventParams.Builder(NourishingMother.ID, NourishingMother.class)
                .eventType(EventType.NORMAL)
                .bonusCondition(() -> getEnable(NourishingMother.ID))
                .create());
    }

    public static boolean getEnable(String eventID) {
        return JsonConfig.getConfig().eventEnabledMap.getOrDefault(eventID, true);
    }

    public static void saveEnable(String eventID, boolean newVal) {
        JsonConfig.edit(config -> config.eventEnabledMap.put(eventID, newVal));
    }
}
