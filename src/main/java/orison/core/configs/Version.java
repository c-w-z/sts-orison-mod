package orison.core.configs;

import static orison.core.OrisonMod.info;
import static orison.core.OrisonMod.modID;

import java.io.IOException;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.evacipated.cardcrawl.modthespire.lib.SpireConfig;

public class Version {
    private static final Logger logger = LogManager.getLogger(Version.class);
    private static final String ID_MOD_VERSION = "MOD_VERSION";
    private static final String ID_HAS_NOTICE = "HAS_NOTICE";
    private static SpireConfig config;
    public static boolean HAS_NOTICE = true;

    public static void checkUpdate() {
        try {
            config = new SpireConfig(modID, Version.class.getSimpleName());
            String current = info.ModVersion.toString();
            if (!current.equals(config.getString(ID_MOD_VERSION))) {
                config.setString(ID_MOD_VERSION, current);
                config.setBool(ID_HAS_NOTICE, true);
                config.save();
            }
            HAS_NOTICE = !config.has(ID_HAS_NOTICE) || config.getBool(ID_HAS_NOTICE);
        } catch (IOException e) {
            logger.error("Cannot load the Orison update notice", e);
        }
    }

    public static void cancelNotice() {
        if (!HAS_NOTICE)
            return;
        HAS_NOTICE = false;
        if (config != null) {
            try {
                config.setBool(ID_HAS_NOTICE, false);
                config.save();
            } catch (IOException e) {
                logger.error("Cannot save the Orison update notice", e);
            }
        }
    }
}
