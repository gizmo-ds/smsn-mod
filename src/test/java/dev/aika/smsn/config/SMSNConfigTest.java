package dev.aika.smsn.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static dev.aika.smsn.config.SMSNConfig.QuarkCelebration.*;
import static org.junit.jupiter.api.Assertions.*;

class SMSNConfigTest {
    @TempDir Path directory;

    @Test
    void firstRunAndReplacementRoundTrip() throws IOException {
        var file = directory.resolve("smsn.json");
        var config = SMSNConfig.load(directory, false);
        assertTrue(Files.isRegularFile(file));
        config.quarkCelebration = ShowAll;
        config.disabledPatches.add("example:patch");
        config.save();

        var reloaded = SMSNConfig.load(directory, false);
        assertEquals(ShowAll, reloaded.quarkCelebration);
        assertEquals(Set.of("example:patch"), reloaded.disabledPatches);
        assertFalse(Files.readString(file).contains("configFile"));
        assertOnlyFile(file);
    }

    @Test
    void warnsAboutLegacyMixinsWithoutApplyingOrOverwritingThemOnLoad() throws IOException {
        var file = directory.resolve("smsn.json");
        var text = """
                {"disabledMixins":[null,"dev.aika.smsn.mixin.create_tram_additions.TramAdditionsMixin","other.Mixin"],
                 "disabledPatches":["example:patch"]}
                """;
        Files.writeString(file, text);
        var config = SMSNConfig.load(directory, false);
        assertTrue(config.isMixinMigrationRequired());
        assertEquals(Set.of("example:patch"), config.disabledPatches);
        assertEquals(text, Files.readString(file));

        config.save();
        assertFalse(config.isMixinMigrationRequired());
        assertFalse(Files.readString(file).contains("mixinMigrationRequired"));
        assertFalse(Files.readString(file).contains("disabledMixins"));
        assertFalse(SMSNConfig.load(directory, false).isMixinMigrationRequired());
    }

    @Test
    void ignoresMissingEmptyAndMalformedLegacyMixins() throws IOException {
        assertFalse(SMSNConfig.load(directory, false).isMixinMigrationRequired());
        var file = directory.resolve("smsn.json");
        for (var value : new String[]{"null", "[]", "[null,\"  \"]", "{}", "false", "\"bad\"", "[{},false,1]"}) {
            Files.writeString(file, "{\"disabledMixins\":" + value + ",\"irisUpdateCheck\":true}");
            var config = SMSNConfig.load(directory, false);
            assertFalse(config.isMixinMigrationRequired(), value);
            assertTrue(config.irisUpdateCheck);
        }
    }

    @Test
    void tramSocketStaysOfflineUntilRestart() throws IOException {
        var file = directory.resolve("smsn.json");
        Files.writeString(file, "{\"createTramAdditionsTTS\":false}");
        var config = SMSNConfig.load(directory, false);
        config.createTramAdditionsTTS = true;
        config.save();
        assertFalse(config.isTramSocketEnabledAtStartup());
        assertFalse(Files.readString(file).contains("tramSocketEnabledAtStartup"));
        assertTrue(SMSNConfig.load(directory, false).isTramSocketEnabledAtStartup());
    }

    @Test
    void restoresNullAndUnknownValuesWithoutResettingOtherFields() throws IOException {
        for (var value : new String[]{"null", "\"unknown\""}) {
            Files.writeString(directory.resolve("smsn.json"), "{\"quarkCelebration\":" + value
                    + ",\"disabledPatches\":null,\"irisUpdateCheck\":true}");
            var config = SMSNConfig.load(directory, false);
            assertEquals(HideLGBTQIA, config.quarkCelebration);
            assertTrue(config.irisUpdateCheck);
            assertTrue(config.disabledPatches.isEmpty());
            assertTrue(config.disabledPatches.add("example:patch"));
        }
    }

    @Test
    void invalidFilesSurviveLoadAndSettingsSave() throws IOException {
        var file = directory.resolve("smsn.json");
        for (var text : new String[]{"", "null", "[]", "{\"irisUpdateCheck\":true", "{} {}",
                "{\"irisUpdateCheck\":{}}", "{\"disabledPatches\":false}", "{\"quarkCelebration\":[]}"}) {
            Files.writeString(file, text);
            var config = SMSNConfig.load(directory, false);
            assertEquals(HideLGBTQIA, config.quarkCelebration);
            assertTrue(config.disabledPatches.isEmpty());
            config.irisUpdateCheck = true;
            config.save();
            assertEquals(text, Files.readString(file));
        }
        assertOnlyFile(file);
    }

    @Test
    void onlyMovesValidLegacyFiles() throws IOException {
        var old = directory.resolve("smsn.json5");
        Files.writeString(old, "{");
        SMSNConfig.load(directory, false).save();
        assertOnlyFile(old);
        assertEquals("{", Files.readString(old));

        Files.writeString(old, "{\"vazkiiModsSpamLogs\":true}");
        var config = SMSNConfig.load(directory, false);
        assertTrue(config.zetaSpamLogs);
        var current = directory.resolve("smsn.json");
        var backup = directory.resolve("smsn.json.bak");
        assertTrue(Files.isRegularFile(current));
        assertTrue(Files.isRegularFile(backup));
        assertEquals("{\"vazkiiModsSpamLogs\":true}", Files.readString(backup));
        assertTrue(Files.readString(current).contains("\"zetaSpamLogs\": true"));
        assertFiles(current, backup);
    }

    @Test
    void backsUpAndWritesMissingDefaultsOnceOnLoad() throws IOException {
        var file = directory.resolve("smsn.json");
        var backup = directory.resolve("smsn.json.bak");
        var original = "{\"irisUpdateCheck\":true}";
        Files.writeString(file, original);

        var config = SMSNConfig.load(directory, false);
        assertTrue(config.irisUpdateCheck);
        assertTrue(config.epicFightCosmetics);
        assertEquals(original, Files.readString(backup));
        var synced = Files.readString(file);
        assertTrue(synced.contains("\"epicFightCosmetics\": true"));
        assertTrue(synced.contains("\"irisUpdateCheck\": true"));

        Files.writeString(backup, "keep-backup");
        var reloaded = SMSNConfig.load(directory, false);
        assertTrue(reloaded.irisUpdateCheck);
        assertEquals("keep-backup", Files.readString(backup));
        assertEquals(synced, Files.readString(file));
    }

    @Test
    void preservesFileWhenOnlyExtraKeysExist() throws IOException {
        var file = directory.resolve("smsn.json");
        SMSNConfig.load(directory, false);
        var withFutureKey = Files.readString(file).replaceFirst("\\{\\s*", "{\n  \"futureOption\": true,\n");
        Files.writeString(file, withFutureKey);

        SMSNConfig.load(directory, false);
        assertOnlyFile(file);
        assertEquals(withFutureKey, Files.readString(file));
    }

    @Test
    void skipsAutoSyncWhenBackupCannotBeWritten() throws IOException {
        var file = directory.resolve("smsn.json");
        var backup = directory.resolve("smsn.json.bak");
        var original = "{\"irisUpdateCheck\":true}";
        Files.writeString(file, original);
        Files.createDirectory(backup);
        Files.writeString(backup.resolve("keep"), "original");

        var config = SMSNConfig.load(directory, false);
        assertTrue(config.irisUpdateCheck);
        assertTrue(config.epicFightCosmetics);
        assertEquals(original, Files.readString(file));
        assertEquals("original", Files.readString(backup.resolve("keep")));
        assertFiles(file, backup);
    }

    @Test
    void dropsNullEntriesWithoutRewritingDisabledPatchIds() throws IOException {
        Files.writeString(directory.resolve("smsn.json"), """
                {"disabledPatches":[null,"nitrogen:user_request","example:patch"]}
                """);
        var ids = Set.of("nitrogen:user_request", "example:patch");
        var config = SMSNConfig.load(directory, false);
        assertEquals(ids, config.disabledPatches);
        config.save();
        assertEquals(ids, SMSNConfig.load(directory, false).disabledPatches);
    }

    @Test
    void preservesTheUnionLibCacheExclusionUntilExplicitlyReenabled() throws IOException {
        var file = directory.resolve("smsn.json");
        Files.writeString(file, """
                {"disabledPatches":["dev.aika.smsn.mixin.unionlib.CosmeticCacheMixin","unionlib:obtain_cosmetics"]}
                """);
        var config = SMSNConfig.load(directory, false);
        var ids = Set.of("unionlib:obtain_all_cosmetics", "unionlib:obtain_cosmetics");
        assertEquals(ids, config.disabledPatches);
        assertFalse(config.isMixinMigrationRequired());
        config.save();
        assertFalse(Files.readString(file).contains("CosmeticCacheMixin"));
        var reloaded = SMSNConfig.load(directory, false);
        assertEquals(ids, reloaded.disabledPatches);
        reloaded.disabledPatches.remove("unionlib:obtain_all_cosmetics");
        reloaded.save();
        assertEquals(Set.of("unionlib:obtain_cosmetics"), SMSNConfig.load(directory, false).disabledPatches);
    }

    @Test
    void currentFileTakesPrecedenceWithoutChangingLegacyFile() throws IOException {
        var file = directory.resolve("smsn.json");
        var old = directory.resolve("smsn.json5");
        var legacy = "{\"disabledMixins\":[\"legacy.Mixin\"]}";
        Files.writeString(old, legacy);
        Files.writeString(file, "{\"irisUpdateCheck\":true}");

        var config = SMSNConfig.load(directory, false);
        assertTrue(config.irisUpdateCheck);
        assertFalse(config.isMixinMigrationRequired());
        config.irisUpdateCheck = false;
        config.save();
        assertFalse(SMSNConfig.load(directory, false).irisUpdateCheck);
        assertEquals(legacy, Files.readString(old));
    }

    @Test
    void failedMigrationKeepsLegacyFileAndWarning() throws IOException {
        var old = directory.resolve("smsn.json5");
        var text = """
                {"irisUpdateCheck":true,"additionalStructuresSupporterCheck":"false","disabledMixins":["legacy.Mixin"]}
                """;
        Files.writeString(old, text);

        var config = SMSNConfig.load(directory, true);
        assertTrue(config.irisUpdateCheck);
        assertTrue(config.isMixinMigrationRequired());
        config.save();
        assertTrue(config.isMixinMigrationRequired());
        assertOnlyFile(old);
        assertEquals(text, Files.readString(old));
    }

    @Test
    void forge1192InvertsOnlyLegacyBooleansAndPrefersCurrentKey() throws IOException {
        var file = directory.resolve("smsn.json");
        for (var value : new boolean[]{true, false}) {
            var legacy = "{\"additionalStructuresSupporterCheck\":" + value + "}";
            Files.writeString(file, legacy);
            assertEquals(!value, SMSNConfig.load(directory, true).XxRexRaptorxXModsSupporterCheck);
            Files.writeString(file, legacy);
            assertFalse(SMSNConfig.load(directory, false).XxRexRaptorxXModsSupporterCheck);
        }
        Files.writeString(file, """
                {"additionalStructuresSupporterCheck":true,"XxRexRaptorxXModsSupporterCheck":true}
                """);
        assertTrue(SMSNConfig.load(directory, true).XxRexRaptorxXModsSupporterCheck);
    }

    @Test
    void malformedLegacySwitchDoesNotEnableRequestsOrOverwriteFile() throws IOException {
        var file = directory.resolve("smsn.json");
        for (var value : new String[]{"null", "{}", "[false]", "0", "\"false\""}) {
            var text = "{\"irisUpdateCheck\":true,\"additionalStructuresSupporterCheck\":" + value + "}";
            Files.writeString(file, text);
            var config = SMSNConfig.load(directory, true);
            assertFalse(config.XxRexRaptorxXModsSupporterCheck);
            assertTrue(config.irisUpdateCheck);
            config.save();
            assertEquals(text, Files.readString(file));
        }
    }

    @Test
    void failedReplacementCleansUpTempFile() throws IOException {
        Files.writeString(directory.resolve("smsn.json5"), "{\"disabledMixins\":[\"legacy.Mixin\"]}");
        var config = SMSNConfig.load(directory, false);
        assertTrue(config.isMixinMigrationRequired());
        assertTrue(config.disabledPatches.isEmpty());
        var file = directory.resolve("smsn.json");
        Files.delete(file);
        Files.createDirectory(file);
        Files.writeString(file.resolve("keep"), "original");
        config.save();
        assertTrue(config.isMixinMigrationRequired());
        assertEquals("original", Files.readString(file.resolve("keep")));
        assertOnlyFile(file);
    }

    private void assertOnlyFile(Path expected) throws IOException {
        assertFiles(expected);
    }

    private void assertFiles(Path... expected) throws IOException {
        try (var files = Files.list(directory)) {
            assertEquals(Set.of(expected), Set.copyOf(files.toList()));
        }
    }
}
