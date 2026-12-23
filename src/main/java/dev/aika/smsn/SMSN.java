package dev.aika.smsn;

import dev.aika.smsn.config.SMSNConfig;
import dev.aika.smsn.patch.PatchRegistry;
import dev.aika.smsn.patch.PatchStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.Set;

public final class SMSN {
    public static final String MOD_ID = "smsn";
    public static final String MOD_NAME = "SaveMyShitNetwork";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    public static SMSNConfig CONFIG = new SMSNConfig();
    private static PatchRegistry patches;

    public static void init() {
    }

    public static PatchRegistry preInit() {
        CONFIG = SMSNConfig.load();
        patches = PatchRegistry.load(CONFIG.disabledPatches);
        return patches;
    }

    public static Map<String, List<String>> patchEntries() {
        return patches.entries();
    }

    public static PatchStatus patchStatus(String id) {
        return patches.status(id);
    }

    public static Set<String> configMods(String fieldName) {
        return patches.configMods(fieldName);
    }
}
