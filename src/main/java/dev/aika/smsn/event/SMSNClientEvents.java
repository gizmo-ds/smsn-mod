package dev.aika.smsn.event;

import dev.aika.smsn.SMSN;
//? if >=1.20.1 {
import dev.aika.smsn.SMSNPlatform;
import dev.aika.smsn.client.gui.screen.VersionCheckWarningScreen;
//?}
import dev.aika.smsn.client.gui.screen.MixinMigrationWarningScreen;
import dev.aika.smsn.client.gui.screen.WarningScreen;
import net.minecraft.client.gui.screens.Screen;

public final class SMSNClientEvents {
    private static boolean migrationChecked;
    //? if >=1.20.1 {
    private static boolean versionWarningShown;
    //?}

    public static void onTitleInit(final Screen titleScreen) {
        // Chain parents so closing the migration warning doesn't rely on another title init.
        Screen next = titleScreen;
        //? if >=1.20.1 {
        if (!versionWarningShown && SMSN.CONFIG.isVersionCheckWarn() && SMSNPlatform.isModVersionCheckEnabled()) {
            versionWarningShown = true;
            next = new VersionCheckWarningScreen(titleScreen);
        }
        //?}
        if (!migrationChecked) {
            migrationChecked = true;
            if (SMSN.CONFIG.isMixinMigrationRequired()) {
                next = new MixinMigrationWarningScreen(next);
            }
        }
        if (next != titleScreen) WarningScreen.show(next);
    }
}
