package dev.aika.smsn.patch;

import dev.aika.smsn.SMSN;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

/** Only public static boolean queries in this class are callable from rules. */
public final class RulePredicates {
    private RulePredicates() {
    }

    private static final AtomicBoolean blueprintWarningLogged = new AtomicBoolean();
    private static volatile Supplier<?> slabfishEnabled;

    public static boolean tramSocketEnabled() {
        // Enabling TTS in the menu cannot connect an already constructed, offline client.
        return SMSN.CONFIG.isTramSocketEnabledAtStartup() && SMSN.CONFIG.isCreateTramAdditionsTTS();
    }

    public static boolean blueprintSlabfishEnabled() {
        try {
            // Both config specs expose a final Supplier. Cache it, not its current value.
            Supplier<?> setting = slabfishEnabled;
            if (setting == null) {
                Class<?> config = Class.forName("com.teamabnormals.blueprint.core.BlueprintConfig");
                Object client = config.getField("CLIENT").get(null);
                Object settings = client.getClass().getField("slabfishSettings").get(client);
                setting = (Supplier<?>) settings.getClass().getField("enabled").get(settings);
                slabfishEnabled = setting;
            }
            return (Boolean) setting.get();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError | AssertionError e) {
            if (blueprintWarningLogged.compareAndSet(false, true)) {
                LoggerFactory.getLogger(RulePredicates.class).warn(
                        "Cannot read Blueprint's Slabfish setting; leaving reward setup enabled", e);
            }
            return true;
        }
    }
}
