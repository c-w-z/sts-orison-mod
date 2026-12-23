package orison.core.libs;

import static orison.core.OrisonMod.orisonExtensions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import orison.core.abstracts.AbstractOrison;
import orison.core.interfaces.OrisonExtension;
import orison.misc.ErrorOrison;

public class OrisonLib {

    private static final Logger logger = LogManager.getLogger(OrisonLib.class);

    public static List<AbstractOrison> allOrisons = new ArrayList<>();
    public static HashMap<String, AbstractOrison> id2Orison = new HashMap<>();

    public static void initialize() {
        for (OrisonExtension extensions : orisonExtensions) {
            List<AbstractOrison> orisons = extensions.getAllOrisons();
            if (orisons != null)
                allOrisons.addAll(orisons);
        }
        for (AbstractOrison orison : allOrisons) {
            id2Orison.put(orison.id, orison);
            logger.info("Orison " + orison.id + " Registered!");
        }
    }

    public static AbstractOrison getOrison(String ID, boolean adv) {
        return id2Orison.getOrDefault(ID, getErrorOrison()).newInstance(adv);
    }

    public static void addSpecificOrisonsToPool(List<AbstractOrison> pool, List<AbstractOrison> orisons, boolean adv) {
        for (AbstractOrison o : orisons)
            pool.add(o.newInstance(adv));
    }

    public static AbstractOrison getErrorOrison() {
        return new ErrorOrison();
    }
}
