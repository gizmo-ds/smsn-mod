package dev.aika.smsn.config;

import com.google.gson.annotations.SerializedName;
import dev.aika.smsn.annotation.*;
import lombok.Getter;
import lombok.SneakyThrows;

import java.nio.file.Files;
import java.util.*;

@Getter
@SuppressWarnings("unused")
public class SMSNConfig extends ModConfig {
    // Fields without @Category appear in the general category.
    public boolean irisUpdateCheck = false;
    public boolean ipnUpdateCheckAndUserTracking = false;
    public boolean mruApi = false;
    public boolean xaeroMapVersionCheck = /*? if <=1.20.1 {*//*false*//*?} else {*/true/*?}*/;
    public boolean xaeroMapPatreonCheck = false;
    public boolean kiwiTier = false;
    public boolean kubeJSUpdateCheck = false;
    public boolean supplementariesCreditsCheck = false;
    public boolean placeboTrails = false;
    public boolean placeboWings = false;
    public boolean titaniumReward = false;
    public boolean aetherMoaSkinsFeature = true;
    public boolean immersiveEngineeringSpecialRevolvers = true;
    public boolean quarkContributorCheck = false;
    public boolean petrolparkBadgeCheck = false;
    public boolean bagusLibSupportersCheck = false;
    public boolean exposureGoldenCameraSkin = false;
    public boolean mortaarSupporterCheck = false;
    public boolean ribbitsSupporterHat = false;
    public boolean projecteUUIDCheck = false;
    public boolean hexereiSupporter = false;
    public boolean voidscapeDonator = false;
    public boolean arsnouveauRewards = false;
    public boolean immersiveportalsModInfoChecking = false;
    public boolean unionLibCosmeticsFeature = true;
    public boolean unionLibSupporterCheck = false;
    public boolean ironsLibPatreon = false;
    public boolean XxRexRaptorxXModsSupporterCheck = false;
    public boolean botaniaContributorCheck = false;
    public boolean adAstraStation = false;
    public boolean createTramAdditionsTTS = true;
    public boolean majruszModsVersionCheck = false;
    public boolean obscureModsCheck = false;
    public boolean enigmaticLegacyFetchDevotedBelievers = false;
    public boolean mpgUpdateChecker = false;
    public boolean actuallyAdditionsSpecialPeopleStuff = false;
    public boolean aquamiraeKeepsakeCheck = false;

    public boolean tenshilibPatreon = false;
    public boolean alexModsContributorCheck = false;
    public boolean createSnrDevCape = false;
    public boolean enigmaticLegacyUpdateCheck = false;
    //? if 1.20.1 && forge {
    /*public boolean illagerRevolutionPatreon = false;
    *///?}

    //? if >=1.20.1 {
    @Category("qol")
    @Components.Switch(checked = "enabled", unchecked = "disabled")
    public boolean versionCheckWarn = true;
    //?}
    @Category("qol")
    @RequiresRestart
    public QuarkCelebration quarkCelebration = QuarkCelebration.HideLGBTQIA;
    @Category("qol")
    public boolean citadelAprilFoolsContent = false;
    @Category("qol")
    public boolean immersiveCavesDiscordMessage = false;
    @Category("qol")
    public boolean ribbitsNoMorePrideMonth = false;
    @Category("qol")
    @SerializedName(value = "zetaSpamLogs", alternate = "vazkiiModsSpamLogs")
    public boolean zetaSpamLogs = false;
    @Category("qol")
    public boolean stopModRepostsMessages = true;

    public Set<String> disabledPatches = new HashSet<>();

    @SneakyThrows
    public static SMSNConfig load() {
        if (!CONFIG_FILE.exists() && OLD_CONFIG_FILE.exists())
            Files.move(OLD_CONFIG_FILE.toPath(), CONFIG_FILE.toPath());
        if (CONFIG_FILE.exists()) {
            //? if 1.19.2 && forge {
            /*var json = ModConfig.load(com.google.gson.JsonObject.class);
            // The old switch enabled blocking, whereas the shared switch allows the request.
            if (json != null && json.has("additionalStructuresSupporterCheck") && !json.has("XxRexRaptorxXModsSupporterCheck")) {
                json.addProperty("XxRexRaptorxXModsSupporterCheck", !json.get("additionalStructuresSupporterCheck").getAsBoolean());
            }
            final var config = GSON.fromJson(json, SMSNConfig.class);
            *///?} else {
            final var config = SMSNConfig.load(SMSNConfig.class);
            //?}
            if (config != null) {
                if (config.disabledPatches == null) config.disabledPatches = new HashSet<>();
                config.migratePatch("nitrogen:user_request", "nitrogen_internals:user_request");
                config.migratePatch("immersive_portals_core:mod_info", "imm_ptl_core:mod_info");
                config.migratePatch(
                        "dev.aika.smsn.mixin.aquamirae.KeepsakeManagerMixin_726",
                        "aquamirae:keepsake_source");
                config.migratePatch("fancytoasts:read_online_credits", "fancytoasts:read_credits");
                config.migratePatch("dev.aika.smsn.mixin.fancytoasts.CreditsManagerMixin", "fancytoasts:read_credits");
                config.migratePatch(
                        "dev.aika.smsn.mixin.fancytoasts.CreditsManagerMixin_147",
                        "fancytoasts:read_credits");
                return config;
            }
        }
        final var defaultConfig = new SMSNConfig();
        defaultConfig.save();
        return defaultConfig;
    }

    private void migratePatch(String oldId, String newId) {
        if (disabledPatches.remove(oldId)) disabledPatches.add(newId);
    }

    public enum QuarkCelebration implements java.util.function.Predicate<String> {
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

        @Override
        public boolean test(String name) {
            if (CELEBRATIONS.size() == 1 && CELEBRATIONS.get(0).equals("all")) return true;
            return CELEBRATIONS.contains(name);
        }
    }
}
