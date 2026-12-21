package dev.aika.smsn.mixin;

import dev.aika.smsn.SMSN;

public final class MixinPlatform {
    private MixinPlatform() {
    }

    public static void register() {
        //? if >=1.21.11 {
        SMSN.MixinManager.addInfo(
                new ModMixinInfo("fancytoasts",
                        "dev.aika.smsn.mixin.fancytoasts.CreditsManagerMixin"
                ).clientOnly(),
                new ModMixinInfo("mru",
                        "dev.aika.smsn.mixin.imb11.mru.APIMixin"
                ).versionRange(/*? if fabric {*/"<1.0.30"/*?} else {*//*"(,1.0.30)"*//*?}*/),
                new ModMixinInfo("inventoryprofilesnext",
                        "dev.aika.smsn.mixin.ipn.IPNInfoManagerMixin"
                ).clientOnly(),
                new ModMixinInfo("iris",
                        "dev.aika.smsn.mixin.iris.UpdateCheckerMixin"
                ).clientOnly(),
                new ModMixinInfo("kiwi",
                        "dev.aika.smsn.mixin.kiwi.JsonTierProviderMixin"
                ),
                //? if neoforge {
                /*new ModMixinInfo("placebo",
                        "dev.aika.smsn.mixin.placebo.TrailsManagerMixin",
                        "dev.aika.smsn.mixin.placebo.WingsManagerMixin"
                ).clientOnly(),
                *///?}
                new ModMixinInfo("supplementaries",
                        "dev.aika.smsn.mixin.supplementaries.CreditsMixin"
                ),
                //? if neoforge {
                /*new ModMixinInfo("titanium",
                        "dev.aika.smsn.mixin.titanium.RewardMixin"
                ),
                *///?}
                new ModMixinInfo("xaerolib",
                        "dev.aika.smsn.mixin.xaero.lib.PatreonMixin"
                ),
                new ModMixinInfo("xaerominimap",
                        "dev.aika.smsn.mixin.xaero.minimap.InternetMixin"
                ),
                new ModMixinInfo("xaeroworldmap",
                        "dev.aika.smsn.mixin.xaero.world_map.InternetMixin"
                )
        );
        //?} elif =1.20.1 && fabric {
        /*SMSN.MixinManager.addInfo(
                new ModMixinInfo("ad_astra",
                        "dev.aika.smsn.mixin.ad_astra.StationLoaderMixin"
                ),
                new ModMixinInfo("nitrogen",
                        "dev.aika.smsn.mixin.aetherteam.UserData$ServerMixin"
                ),
                new ModMixinInfo("railways",
                        "dev.aika.smsn.mixin.create_snr.DevCapeUtilsMixin"
                ),
                new ModMixinInfo("botania",
                        "dev.aika.smsn.mixin.vazkii.botania.ContributorListMixin"
                ),
                new ModMixinInfo("tram_additions",
                        "dev.aika.smsn.mixin.create_tram_additions.WorldTickMixin",
                        "dev.aika.smsn.mixin.create_tram_additions.TramAdditionsMixin"
                ),
                new ModMixinInfo("exposure",
                        "dev.aika.smsn.mixin.exposure.GildedMixin",
                        "dev.aika.smsn.mixin.exposure.PatreonMixin"
                ),
                new ModMixinInfo("fancytoasts",
                        "dev.aika.smsn.mixin.fancytoasts.CreditsManagerMixin"
                ).versionRange(">=1.4.5.1 <1.4.7"),
                new ModMixinInfo("fancytoasts",
                        "dev.aika.smsn.mixin.fancytoasts.CreditsManagerMixin_147"
                ).versionRange(">=1.4.7"),
                new ModMixinInfo("mru",
                        "dev.aika.smsn.mixin.imb11.mru.APIMixin"
                ),
                new ModMixinInfo("imm_ptl_core",
                        "dev.aika.smsn.mixin.immersiveportals.IPModInfoCheckingMixin"
                ),
                new ModMixinInfo("inventoryprofilesnext",
                        "dev.aika.smsn.mixin.ipn.IPNInfoManager$doCheckVersion$$inlined$timer$default$1Mixin",
                        "dev.aika.smsn.mixin.ipn.IPNInfoManager$doSessionKeepAlive$$inlined$timer$default$1Mixin"
                ),
                new ModMixinInfo("iris",
                        "dev.aika.smsn.mixin.iris.UpdateCheckerMixin"
                ).clientOnly(),
                new ModMixinInfo("kiwi",
                        "dev.aika.smsn.mixin.kiwi.KiwiTierProviderMixin",
                        "dev.aika.smsn.mixin.kiwi.JsonTierProviderMixin"
                ),
                new ModMixinInfo("majruszlibrary",
                        "dev.aika.smsn.mixin.majrusz.VersionCheckerMixin"
                ),
                new ModMixinInfo("ribbits",
                        "dev.aika.smsn.mixin.ribbits.RibbitEntityMixin",
                        "dev.aika.smsn.mixin.ribbits.SupportersJSONMixin"
                ),
                new ModMixinInfo("supplementaries",
                        "dev.aika.smsn.mixin.supplementaries.CreditsMixin"
                ),
                new ModMixinInfo("tenshilib",
                        "dev.aika.smsn.mixin.tenshilib.PatreonDataManagerMixin"
                ),
                new ModMixinInfo("unionlib",
                        "dev.aika.smsn.mixin.unionlib.CosmeticsMixin",
                        "dev.aika.smsn.mixin.unionlib.SupportersMixin"
                ),
                new ModMixinInfo("xaerominimap",
                        "dev.aika.smsn.mixin.xaero.minimap.InternetMixin",
                        "dev.aika.smsn.mixin.xaero.minimap.PatreonMixin"
                ),
                new ModMixinInfo("xaeroworldmap",
                        "dev.aika.smsn.mixin.xaero.world_map.InternetMixin",
                        "dev.aika.smsn.mixin.xaero.world_map.PatreonMixin"
                )
        );
        *///?} elif =1.20.1 && forge {
        /*SMSN.MixinManager.addInfo(
                new ModMixinInfo("ad_astra",
                        "dev.aika.smsn.mixin.ad_astra.StationLoaderMixin"
                ),
                new ModMixinInfo("nitrogen",
                        "dev.aika.smsn.mixin.aetherteam.UserData$ServerMixin"
                ),
                new ModMixinInfo("alexscaves",
                        "dev.aika.smsn.mixin.alex.AlexsCavesWebHelperMixin"
                ),
                new ModMixinInfo("citadel",
                        "dev.aika.smsn.mixin.alex.CitadelConstantsMixin",
                        "dev.aika.smsn.mixin.alex.CitadelWebHelperMixin"
                ),
                new ModMixinInfo("ars_nouveau",
                        "dev.aika.smsn.mixin.arsnouveau.RewardsMixin"
                ),
                new ModMixinInfo("bagus_lib",
                        "dev.aika.smsn.mixin.bagus_lib.TierHelperMixin"
                ),
                new ModMixinInfo("blueprint",
                        "dev.aika.smsn.mixin.blueprint.RewardHandlerMixin"
                ).clientOnly(),
                new ModMixinInfo("railways",
                        "dev.aika.smsn.mixin.create_snr.DevCapeUtilsMixin"
                ),
                new ModMixinInfo("tram_additions",
                        "dev.aika.smsn.mixin.create_tram_additions.WorldTickMixin",
                        "dev.aika.smsn.mixin.create_tram_additions.TramAdditionsMixin"
                ),
                new ModMixinInfo("enigmaticlegacy",
                        "dev.aika.smsn.mixin.enigmatic_legacy.DevotedBelieversHandlerMixin",
                        "dev.aika.smsn.mixin.enigmatic_legacy.EnigmaticUpdateHandlerMixin"
                ),
                new ModMixinInfo("exposure",
                        "dev.aika.smsn.mixin.exposure.GildedMixin",
                        "dev.aika.smsn.mixin.exposure.PatreonMixin"
                ),
                new ModMixinInfo("fancytoasts",
                        "dev.aika.smsn.mixin.fancytoasts.CreditsManagerMixin"
                ).versionRange("[1.4.5.1,1.4.7)"),
                new ModMixinInfo("fancytoasts",
                        "dev.aika.smsn.mixin.fancytoasts.CreditsManagerMixin_147"
                ).versionRange("[1.4.7,)"),
                new ModMixinInfo("hexerei",
                        "dev.aika.smsn.mixin.hexerei.HexereiSupporterBenefitsMixin"
                ),
                new ModMixinInfo("illagerrevolutionmod",
                        "dev.aika.smsn.mixin.illagerrevolution.IllagerRevolutionModMixin"
                ),
                new ModMixinInfo("mru",
                        "dev.aika.smsn.mixin.imb11.mru.APIMixin"
                ),
                new ModMixinInfo("immersiveengineering",
                        "dev.aika.smsn.mixin.immersive_engineering.ImmersiveEngineeringMixin"
                ),
                new ModMixinInfo("immersivecaves",
                        "dev.aika.smsn.mixin.immersivecaves.DiscordInviteOnJoinProcedureMixin"
                ),
                new ModMixinInfo("imm_ptl_core",
                        "dev.aika.smsn.mixin.immersiveportals.IPModInfoCheckingMixin"
                ),
                new ModMixinInfo("inventoryprofilesnext",
                        "dev.aika.smsn.mixin.ipn.IPNInfoManagerMixin"
                ),
                new ModMixinInfo("irons_lib",
                        "dev.aika.smsn.mixin.ironslib.PatreonHandlerMixin"
                ),
                new ModMixinInfo("kiwi",
                        "dev.aika.smsn.mixin.kiwi.KiwiTierProviderMixin",
                        "dev.aika.smsn.mixin.kiwi.JsonTierProviderMixin"
                ),
                new ModMixinInfo("majruszlibrary",
                        "dev.aika.smsn.mixin.majrusz.VersionCheckerMixin"
                ),
                new ModMixinInfo("manaita_plus_general",
                        "dev.aika.smsn.mixin.manaitaplusgeneral.MPG$MPGUpdateCheckerMixin"
                ),
                new ModMixinInfo("obscure_api",
                        "dev.aika.smsn.mixin.obscure.ObscuriaCollectionMixin",
                        "dev.aika.smsn.mixin.obscure.ObscuriaCollectionMixin$Mod"
                ).clientOnly(),
                new ModMixinInfo("petrolpark",
                        "dev.aika.smsn.mixin.petrolpark.BadgeHandlerMixin"
                ),
                new ModMixinInfo("placebo",
                        "dev.aika.smsn.mixin.placebo.TrailsManagerMixin",
                        "dev.aika.smsn.mixin.placebo.WingsManagerMixin"
                ),
                new ModMixinInfo("projecte",
                        "dev.aika.smsn.mixin.projecte.ThreadCheckUUIDMixin"
                ),
                new ModMixinInfo("quark",
                        "dev.aika.smsn.mixin.vazkii.quark.ModelHandlerMixin",
                        "dev.aika.smsn.mixin.vazkii.quark.ThreadContributorListLoaderMixin",
                        "dev.aika.smsn.mixin.vazkii.quark.QButtonMixin"
                ).clientOnly("dev.aika.smsn.mixin.vazkii.quark.QButtonMixin"),
                new ModMixinInfo("zeta",
                        "dev.aika.smsn.mixin.vazkii.zeta.ZetaModuleManagerMixin"
                ),
                new ModMixinInfo("botania",
                        "dev.aika.smsn.mixin.vazkii.botania.ContributorListMixin"
                ),
                new ModMixinInfo("ribbits",
                        "dev.aika.smsn.mixin.ribbits.RibbitEntityMixin",
                        "dev.aika.smsn.mixin.ribbits.SupportersJSONMixin"
                ),
                new ModMixinInfo("supplementaries",
                        "dev.aika.smsn.mixin.supplementaries.CreditsMixin"
                ),
                new ModMixinInfo("tenshilib",
                        "dev.aika.smsn.mixin.tenshilib.PatreonDataManagerMixin"
                ),
                new ModMixinInfo("titanium",
                        "dev.aika.smsn.mixin.titanium.RewardMixin"
                ),
                new ModMixinInfo("unionlib",
                        "dev.aika.smsn.mixin.unionlib.CosmeticsMixin",
                        "dev.aika.smsn.mixin.unionlib.SupportersMixin"
                ),
                new ModMixinInfo("voidscape",
                        "dev.aika.smsn.mixin.voidscape.DonatorHandlerMixin"
                ),
                new ModMixinInfo("xaerominimap",
                        "dev.aika.smsn.mixin.xaero.minimap.InternetMixin",
                        "dev.aika.smsn.mixin.xaero.minimap.PatreonMixin"
                ),
                new ModMixinInfo("xaeroworldmap",
                        "dev.aika.smsn.mixin.xaero.world_map.InternetMixin",
                        "dev.aika.smsn.mixin.xaero.world_map.PatreonMixin"
                ),
                new ModMixinInfo("additionalstructures",
                        "dev.aika.smsn.mixin.xxrexraptorxx.additionalstructures.EventsMixin"
                ),
                new ModMixinInfo("allthecompatibility",
                        "dev.aika.smsn.mixin.xxrexraptorxx.allthecompatibility.EventsMixin"
                )
        );
        *///?} elif =1.21.1 && fabric {
        /*SMSN.MixinManager.addInfo(
                new ModMixinInfo("nitrogen",
                        "dev.aika.smsn.mixin.aetherteam.UserData$ServerMixin"
                ),
                new ModMixinInfo("exposure",
                        "dev.aika.smsn.mixin.exposure.GildedMixin",
                        "dev.aika.smsn.mixin.exposure.PatreonMixin"
                ),
                new ModMixinInfo("fancytoasts",
                        "dev.aika.smsn.mixin.fancytoasts.CreditsManagerMixin"
                ).versionRange(">=1.4.5.1 <1.4.7"),
                new ModMixinInfo("fancytoasts",
                        "dev.aika.smsn.mixin.fancytoasts.CreditsManagerMixin_147"
                ).versionRange(">=1.4.7"),
                new ModMixinInfo("mru",
                        "dev.aika.smsn.mixin.imb11.mru.APIMixin"
                ),
                new ModMixinInfo("imm_ptl_core",
                        "dev.aika.smsn.mixin.immersiveportals.IPModInfoCheckingMixin"
                ),
                new ModMixinInfo("inventoryprofilesnext",
                        "dev.aika.smsn.mixin.ipn.IPNInfoManager$doCheckVersion$$inlined$timer$default$1Mixin",
                        "dev.aika.smsn.mixin.ipn.IPNInfoManager$doSessionKeepAlive$$inlined$timer$default$1Mixin"
                ),
                new ModMixinInfo("iris",
                        "dev.aika.smsn.mixin.iris.UpdateCheckerMixin"
                ).clientOnly(),
                new ModMixinInfo("kiwi",
                        "dev.aika.smsn.mixin.kiwi.KiwiTierProviderMixin",
                        "dev.aika.smsn.mixin.kiwi.JsonTierProviderMixin"
                ),
                new ModMixinInfo("ribbits",
                        "dev.aika.smsn.mixin.ribbits.RibbitEntityMixin",
                        "dev.aika.smsn.mixin.ribbits.SupportersJSONMixin"
                ),
                new ModMixinInfo("supplementaries",
                        "dev.aika.smsn.mixin.supplementaries.CreditsMixin"
                ),
                new ModMixinInfo("tenshilib",
                        "dev.aika.smsn.mixin.tenshilib.PatreonDataManagerMixin"
                ),
                new ModMixinInfo("unionlib",
                        "dev.aika.smsn.mixin.unionlib.CosmeticsMixin",
                        "dev.aika.smsn.mixin.unionlib.SupportersMixin"
                ),
                new ModMixinInfo("xaerominimap",
                        "dev.aika.smsn.mixin.xaero.minimap.InternetMixin",
                        "dev.aika.smsn.mixin.xaero.minimap.PatreonMixin"
                ),
                new ModMixinInfo("xaeroworldmap",
                        "dev.aika.smsn.mixin.xaero.world_map.InternetMixin",
                        "dev.aika.smsn.mixin.xaero.world_map.PatreonMixin"
                ),
                new ModMixinInfo("additionalstructures",
                        "dev.aika.smsn.mixin.xxrexraptorxx.additionalstructures.EventsMixin"
                )
        );
        *///?} else {
        /*SMSN.MixinManager.addInfo(
                new ModMixinInfo("actuallyadditions",
                        "dev.aika.smsn.mixin.actuallyadditions.ThreadSpecialFetcherMixin"
                ),
                new ModMixinInfo("alexscaves",
                        "dev.aika.smsn.mixin.alex.AlexsCavesWebHelperMixin"
                ),
                new ModMixinInfo("citadel",
                        "dev.aika.smsn.mixin.alex.CitadelConstantsMixin",
                        "dev.aika.smsn.mixin.alex.CitadelWebHelperMixin"
                ),
                new ModMixinInfo("aquamirae",
                        "dev.aika.smsn.mixin.aquamirae.KeepsakeManagerMixin"
                ).versionRange("[,7.2.6]"),
                new ModMixinInfo("aquamirae",
                        "dev.aika.smsn.mixin.aquamirae.KeepsakeManagerMixin_726"
                ).versionRange("[7.2.6,)"),
                new ModMixinInfo("nitrogen",
                        "dev.aika.smsn.mixin.aetherteam.UserData$ServerMixin"
                ),
                new ModMixinInfo("ars_nouveau",
                        "dev.aika.smsn.mixin.arsnouveau.RewardsMixin"
                ),
                new ModMixinInfo("bagus_lib",
                        "dev.aika.smsn.mixin.bagus_lib.TierHelperMixin"
                ),
                new ModMixinInfo("blueprint",
                        "dev.aika.smsn.mixin.blueprint.RewardHandlerMixin"
                ).clientOnly(),
                new ModMixinInfo("exposure",
                        "dev.aika.smsn.mixin.exposure.GildedMixin",
                        "dev.aika.smsn.mixin.exposure.PatreonMixin"
                ),
                new ModMixinInfo("fancytoasts",
                        "dev.aika.smsn.mixin.fancytoasts.CreditsManagerMixin"
                ).versionRange("[1.4.5.1,1.4.7)"),
                new ModMixinInfo("fancytoasts",
                        "dev.aika.smsn.mixin.fancytoasts.CreditsManagerMixin_147"
                ).versionRange("[1.4.7,)"),
                new ModMixinInfo("hexerei",
                        "dev.aika.smsn.mixin.hexerei.HexereiSupporterBenefitsMixin"
                ),
                new ModMixinInfo("mru",
                        "dev.aika.smsn.mixin.imb11.mru.APIMixin"
                ),
                new ModMixinInfo("immersiveengineering",
                        "dev.aika.smsn.mixin.immersive_engineering.ImmersiveEngineeringMixin"
                ),
                new ModMixinInfo("immersivecaves",
                        "dev.aika.smsn.mixin.immersivecaves.DiscordInviteOnJoinProcedureMixin"
                ),
                new ModMixinInfo("immersive_portals_core",
                        "dev.aika.smsn.mixin.immersiveportals.IPModInfoCheckingMixin"
                ),
                new ModMixinInfo("inventoryprofilesnext",
                        "dev.aika.smsn.mixin.ipn.IPNInfoManagerMixin"
                ),
                new ModMixinInfo("iris",
                        "dev.aika.smsn.mixin.iris.UpdateCheckerMixin"
                ).clientOnly(),
                new ModMixinInfo("irons_lib",
                        "dev.aika.smsn.mixin.ironslib.PatreonHandlerMixin"
                ),
                new ModMixinInfo("kiwi",
                        "dev.aika.smsn.mixin.kiwi.KiwiTierProviderMixin",
                        "dev.aika.smsn.mixin.kiwi.JsonTierProviderMixin"
                ),
                new ModMixinInfo("petrolpark",
                        "dev.aika.smsn.mixin.petrolpark.BadgeHandlerMixin"
                ),
                new ModMixinInfo("placebo",
                        "dev.aika.smsn.mixin.placebo.TrailsManagerMixin",
                        "dev.aika.smsn.mixin.placebo.WingsManagerMixin"
                ),
                new ModMixinInfo("projecte",
                        "dev.aika.smsn.mixin.projecte.ThreadCheckUUIDMixin"
                ),
                new ModMixinInfo("quark",
                        "dev.aika.smsn.mixin.violetmoon.quark.QButtonMixin",
                        "dev.aika.smsn.mixin.violetmoon.quark.ThreadContributorListLoaderMixin"
                ).clientOnly("dev.aika.smsn.mixin.violetmoon.quark.QButtonMixin"),
                new ModMixinInfo("zeta",
                        "dev.aika.smsn.mixin.violetmoon.zeta.ZetaModuleManagerMixin",
                        "dev.aika.smsn.mixin.violetmoon.zeta.ModelHandlerMixin"
                ),
                new ModMixinInfo("ribbits",
                        "dev.aika.smsn.mixin.ribbits.RibbitEntityMixin",
                        "dev.aika.smsn.mixin.ribbits.SupportersJSONMixin"
                ),
                new ModMixinInfo("supplementaries",
                        "dev.aika.smsn.mixin.supplementaries.CreditsMixin"
                ),
                new ModMixinInfo("tenshilib",
                        "dev.aika.smsn.mixin.tenshilib.PatreonDataManagerMixin"
                ),
                new ModMixinInfo("titanium",
                        "dev.aika.smsn.mixin.titanium.RewardMixin"
                ),
                new ModMixinInfo("unionlib",
                        "dev.aika.smsn.mixin.unionlib.CosmeticsMixin",
                        "dev.aika.smsn.mixin.unionlib.SupportersMixin"
                ),
                new ModMixinInfo("voidscape",
                        "dev.aika.smsn.mixin.voidscape.DonatorHandlerMixin"
                ),
                new ModMixinInfo("xaerominimap",
                        "dev.aika.smsn.mixin.xaero.minimap.InternetMixin",
                        "dev.aika.smsn.mixin.xaero.minimap.PatreonMixin"
                ),
                new ModMixinInfo("xaeroworldmap",
                        "dev.aika.smsn.mixin.xaero.world_map.InternetMixin",
                        "dev.aika.smsn.mixin.xaero.world_map.PatreonMixin"
                ),
                new ModMixinInfo("additionalstructures",
                        "dev.aika.smsn.mixin.xxrexraptorxx.additionalstructures.EventsMixin"
                ),
                new ModMixinInfo("allthecompatibility",
                        "dev.aika.smsn.mixin.xxrexraptorxx.allthecompatibility.EventsMixin"
                )
        );
        *///?}
    }
}
