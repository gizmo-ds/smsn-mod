package dev.aika.smsn.config;

import com.google.gson.JsonObject;
import com.google.gson.annotations.SerializedName;
import dev.aika.smsn.SMSNPlatform;
import dev.aika.smsn.annotation.*;
import lombok.Getter;

import java.nio.file.Path;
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
    public boolean epicFightCosmetics = true;
    @RequiresRestart
    public boolean hammerLibOnlineChecks = false;
    public boolean hammerLibEmissiveSkins = false;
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
    @RequiresRestart
    public volatile boolean createTramAdditionsTTS = true;
    private transient boolean tramSocketEnabledAtStartup = createTramAdditionsTTS;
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
    private transient boolean mixinMigrationRequired;

    public static SMSNConfig load() {
        return load(SMSNPlatform.getConfigDir(), /*? if 1.19.2 && forge {*//*true*//*?} else {*/false/*?}*/);
    }

    static SMSNConfig load(Path directory, boolean forge1192) {
        return ModConfig.load(directory, SMSNConfig.class, SMSNConfig::new,
                (config, json, source) -> config.onLoaded(json, source, forge1192));
    }

    @Override
    boolean shouldSyncOnLoad() {
        return !mixinMigrationRequired;
    }

    @Override
    void onSaved() {
        mixinMigrationRequired = false;
    }

    private boolean onLoaded(JsonObject json, Path source, boolean forge1192) {
        normalize();
        tramSocketEnabledAtStartup = createTramAdditionsTTS;
        warnAboutLegacyMixins(json, source);
        return !forge1192 || migrateAdditionalStructures(json, source);
    }

    private void normalize() {
        if (quarkCelebration == null) quarkCelebration = QuarkCelebration.HideLGBTQIA;
        if (disabledPatches == null) disabledPatches = new HashSet<>();
        disabledPatches.remove(null);
        if (disabledPatches.remove("dev.aika.smsn.mixin.unionlib.CosmeticCacheMixin")) {
            disabledPatches.add("unionlib:obtain_all_cosmetics");
        }
    }

    private boolean migrateAdditionalStructures(JsonObject json, Path source) {
        var old = json.get("additionalStructuresSupporterCheck");
        if (old == null || json.has("XxRexRaptorxXModsSupporterCheck")) return true;
        if (!old.isJsonPrimitive() || !old.getAsJsonPrimitive().isBoolean()) {
            log.warn(marker, "Invalid additionalStructuresSupporterCheck in {}; saving disabled", source);
            return false;
        }
        // The old switch enabled blocking, whereas the shared switch allows the request.
        XxRexRaptorxXModsSupporterCheck = !old.getAsBoolean();
        return true;
    }

    private void warnAboutLegacyMixins(JsonObject json, Path source) {
        var legacy = json.get("disabledMixins");
        if (legacy == null || !legacy.isJsonArray()) return;
        for (var entry : legacy.getAsJsonArray()) {
            if (!entry.isJsonPrimitive() || !entry.getAsJsonPrimitive().isString() || entry.getAsString().isBlank()) continue;
            mixinMigrationRequired = true;
            log.warn(marker, "The disabledMixins list in {} no longer applies and will be removed on save. "
                    + "Manually migrate your exclusions to disabledPatches in Advanced · Patches, then restart.", source);
            return;
        }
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
