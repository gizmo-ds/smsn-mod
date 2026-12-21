package dev.aika.smsn.config;

import dev.aika.smsn.annotation.*;
import dev.aika.smsn.api.LoaderType;
import lombok.Getter;
import lombok.SneakyThrows;

import java.nio.file.Files;
import java.util.*;

@Getter
@SuppressWarnings("unused")
public class SMSNConfig extends ModConfig {
    //NOTE: Not adding the @LoaderSpecific annotation means the field applies to all Mod Loaders.
    //NOTE: Not adding the @Category annotation means using the "general" category.

    //? if =1.20.1
    //@LoaderSpecific(LoaderType.FABRIC)
    public boolean irisUpdateCheck = false;
    public boolean ipnUpdateCheckAndUserTracking = false;
    public boolean mruApi = false;
    public boolean xaeroMapVersionCheck = /*? if =1.20.1 {*//*false*//*?} else {*/true/*?}*/;
    public boolean xaeroMapPatreonCheck = false;
    public boolean kiwiTier = false;
    public boolean supplementariesCreditsCheck = false;
    @LoaderSpecific({LoaderType.FORGE, LoaderType.NEOFORGE})
    public boolean placeboTrails = false;
    @LoaderSpecific({LoaderType.FORGE, LoaderType.NEOFORGE})
    public boolean placeboWings = false;
    @LoaderSpecific({LoaderType.FORGE, LoaderType.NEOFORGE})
    public boolean titaniumReward = false;

    //? if <=1.21.1 {
    /*public boolean aetherMoaSkinsFeature = true;
    @LoaderSpecific({LoaderType.FORGE, LoaderType.NEOFORGE})
    public boolean immersiveEngineeringSpecialRevolvers = true;
    @LoaderSpecific({LoaderType.FORGE, LoaderType.NEOFORGE})
    public boolean quarkContributorCheck = false;
    @LoaderSpecific({LoaderType.FORGE, LoaderType.NEOFORGE})
    public boolean alexModsContributorCheck = false;
    @LoaderSpecific({LoaderType.FORGE, LoaderType.NEOFORGE})
    public boolean petrolparkBadgeCheck = false;
    @LoaderSpecific({LoaderType.FORGE, LoaderType.NEOFORGE})
    public boolean bagusLibSupportersCheck = false;
    public boolean exposureGoldenCameraSkin = false;
    public boolean ribbitsSupporterHat = false;
    @LoaderSpecific({LoaderType.FORGE, LoaderType.NEOFORGE})
    public boolean projecteUUIDCheck = false;
    @LoaderSpecific({LoaderType.FORGE, LoaderType.NEOFORGE})
    public boolean hexereiSupporter = false;
    @LoaderSpecific({LoaderType.FORGE, LoaderType.NEOFORGE})
    public boolean voidscapeDonator = false;
    public boolean tenshilibPatreon = false;
    @LoaderSpecific({LoaderType.FORGE, LoaderType.NEOFORGE})
    public boolean arsnouveauRewards = false;
    public boolean immersiveportalsModInfoChecking = false;
    public boolean unionLibCosmeticsFeature = true;
    public boolean unionLibSupporterCheck = false;
    @LoaderSpecific({LoaderType.FORGE, LoaderType.NEOFORGE})
    public boolean ironsLibPatreon = false;
    public boolean XxRexRaptorxXModsSupporterCheck = false;
    *///?}

    //? if =1.20.1 {
    /*public boolean botaniaContributorCheck = false;
    public boolean adAstraStation = false;
    public boolean createTramAdditionsTTS = true;
    public boolean majruszModsVersionCheck = false;
    public boolean createSnrDevCape = false;
    @LoaderSpecific(LoaderType.FORGE)
    public boolean obscureModsCheck = false;
    @LoaderSpecific(LoaderType.FORGE)
    public boolean enigmaticLegacyUpdateCheck = false;
    @LoaderSpecific(LoaderType.FORGE)
    public boolean enigmaticLegacyFetchDevotedBelievers = false;
    @LoaderSpecific(LoaderType.FORGE)
    public boolean illagerRevolutionPatreon = false;
    @LoaderSpecific(LoaderType.FORGE)
    public boolean mpgUpdateChecker = false;
    *///?}

    //? if =1.21.1 {
    /*@LoaderSpecific(LoaderType.NEOFORGE)
    public boolean actuallyAdditionsSpecialPeopleStuff = false;
    @LoaderSpecific(LoaderType.NEOFORGE)
    public boolean aquamiraeKeepsakeCheck = false;
    *///?}

    @Category("qol")
    @Components.Switch(checked = "enable", unchecked = "disabled")
    public boolean versionCheckWarn = true;

    //? if <=1.21.1 {
    /*@Category("qol")
    @RequiresRestart
    @LoaderSpecific({LoaderType.FORGE, LoaderType.NEOFORGE})
    public QuarkCelebration quarkCelebration = QuarkCelebration.HideLGBTQIA;
    @Category("qol")
    @LoaderSpecific({LoaderType.FORGE, LoaderType.NEOFORGE})
    public boolean citadelAprilFoolsContent = false;
    @Category("qol")
    @LoaderSpecific({LoaderType.FORGE, LoaderType.NEOFORGE})
    public boolean immersiveCavesDiscordMessage = false;
    @Category("qol")
    public boolean ribbitsNoMorePrideMonth = false;
    *///?}

    //? if =1.20.1 {
    /*@Category("qol")
    @LoaderSpecific(LoaderType.FORGE)
    public boolean vazkiiModsSpamLogs = false;
    *///?}

    //? if =1.21.1 {
    /*@Category("qol")
    @LoaderSpecific(LoaderType.NEOFORGE)
    public boolean zetaSpamLogs = false;
    @Category("qol")
    public boolean stopModRepostsMessages = true;
    *///?}

    @MixinList(value = @Category("mixins"), prefix = "dev.aika.smsn.mixin.")
    public Set<String> disabledMixins = new HashSet<>();

    @SneakyThrows
    public static SMSNConfig load() {
        if (!CONFIG_FILE.exists() && OLD_CONFIG_FILE.exists())
            Files.move(OLD_CONFIG_FILE.toPath(), CONFIG_FILE.toPath());
        if (CONFIG_FILE.exists()) {
            final var config = SMSNConfig.load(SMSNConfig.class);
            if (config != null) {
                config.normalizeDisabledMixins();
                return config;
            }
        }
        final var defaultConfig = new SMSNConfig();
        defaultConfig.save();
        return defaultConfig;
    }

    private void normalizeDisabledMixins() {
        if (disabledMixins == null) {
            disabledMixins = new HashSet<>();
            return;
        }
        final Set<String> normalized = new HashSet<>(disabledMixins.size());
        for (String name : disabledMixins) {
            normalized.add(name.replaceFirst("^dev\\.aika\\.smsn\\.(fabric|forge|neoforge)\\.mixin\\.", "dev.aika.smsn.mixin."));
        }
        disabledMixins = normalized;
    }

    //? if <=1.21.1 {
    /*public enum QuarkCelebration {
        ShowAll(),
        HideAll("all"),
        HideLGBTQIA(
                "iad", "iad2", "idr", "ld", "lvd", "ncod", "nbpd", "ppad", "tdr", "tdv", "zdd",
                "pm", "baw", "taw"
        );

        private final List<String> CELEBRATIONS = new ArrayList<>();

        QuarkCelebration(String... celebrations) {
            CELEBRATIONS.addAll(Arrays.asList(celebrations));
        }

        public boolean isHide(String name) {
            if (CELEBRATIONS.size() == 1 && CELEBRATIONS.get(0).equals("all")) return true;
            return CELEBRATIONS.contains(name);
        }
    }
    *///?}
}
