package dev.aika.smsn.mixin;

import dev.aika.smsn.SMSN;

public final class MixinPlatform {
    private MixinPlatform() {
    }

    public static void register() {
        //? if <=1.21.1 {
        /*SMSN.MixinManager.addRuleConfig("tenshilibPatreon", "tenshilib");
        SMSN.MixinManager.addInfo(
                new ModMixinInfo("tenshilib",
                        "dev.aika.smsn.mixin.tenshilib.PatreonDataManagerMixin"
                ),
                new ModMixinInfo("unionlib",
                        "dev.aika.smsn.mixin.unionlib.CosmeticCacheMixin"
                )
        );
        *///?}
        //? if =1.20.1 {
        /*SMSN.MixinManager.addRuleConfig("createSnrDevCape", "railways");
        SMSN.MixinManager.addInfo(
                new ModMixinInfo("railways", "dev.aika.smsn.mixin.create_snr.DevCapeUtilsMixin"),
                new ModMixinInfo("tram_additions", "dev.aika.smsn.mixin.create_tram_additions.TramAdditionsMixin")
        );
        *///?}
        //? if <=1.21.1 && !fabric {
        /*SMSN.MixinManager.addRuleConfig("alexModsContributorCheck", "alexscaves");
        SMSN.MixinManager.addRuleConfig("alexModsContributorCheck", "citadel");
        SMSN.MixinManager.addInfo(
                new ModMixinInfo("alexscaves", "dev.aika.smsn.mixin.alex.AlexsCavesWebHelperMixin"),
                new ModMixinInfo("citadel", "dev.aika.smsn.mixin.alex.CitadelWebHelperMixin")
        );
        *///?}
        //? if forge {
        /*SMSN.MixinManager.addRuleConfig("enigmaticLegacyUpdateCheck", "enigmaticlegacy");
        SMSN.MixinManager.addRuleConfig("illagerRevolutionPatreon", "illagerrevolutionmod");
        SMSN.MixinManager.addInfo(
                new ModMixinInfo("enigmaticlegacy", "dev.aika.smsn.mixin.enigmatic_legacy.EnigmaticUpdateHandlerMixin"),
                new ModMixinInfo("illagerrevolutionmod", "dev.aika.smsn.mixin.illagerrevolution.IllagerRevolutionModMixin")
        );
        *///?}
    }
}
