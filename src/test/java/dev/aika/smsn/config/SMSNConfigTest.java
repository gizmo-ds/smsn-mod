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
        assertOnlyFile(directory.resolve("smsn.json"));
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
    void currentFileTakesPrecedenceWithoutChangingLegacyFile() throws IOException {
        var file = directory.resolve("smsn.json");
        var old = directory.resolve("smsn.json5");
        var legacy = "{\"disabledMixins\":[\"legacy.Mixin\"]}";
        Files.writeString(old, legacy);
        Files.writeString(file, "{\"irisUpdateCheck\":true}");

        var config = SMSNConfig.load(directory, false);
        assertTrue(config.irisUpdateCheck);
        config.irisUpdateCheck = false;
        config.save();
        assertFalse(SMSNConfig.load(directory, false).irisUpdateCheck);
        assertEquals(legacy, Files.readString(old));
    }

    @Test
    void forge1192InvertsOnlyLegacyBooleansAndPrefersCurrentKey() throws IOException {
        var file = directory.resolve("smsn.json");
        for (var value : new boolean[]{true, false}) {
            Files.writeString(file, "{\"additionalStructuresSupporterCheck\":" + value + "}");
            assertEquals(!value, SMSNConfig.load(directory, true).XxRexRaptorxXModsSupporterCheck);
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
        assertTrue(config.disabledPatches.isEmpty());
        var file = directory.resolve("smsn.json");
        Files.delete(file);
        Files.createDirectory(file);
        Files.writeString(file.resolve("keep"), "original");
        config.save();
        assertEquals("original", Files.readString(file.resolve("keep")));
        assertOnlyFile(file);
    }

    private void assertOnlyFile(Path expected) throws IOException {
        try (var files = Files.list(directory)) {
            assertEquals(java.util.List.of(expected), files.toList());
        }
    }
}
