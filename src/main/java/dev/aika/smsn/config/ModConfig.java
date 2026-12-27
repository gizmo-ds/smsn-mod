package dev.aika.smsn.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSyntaxException;
import dev.aika.smsn.SMSN;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.Marker;
import org.slf4j.MarkerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Supplier;

public class ModConfig {
    static final Logger log = LoggerFactory.getLogger(SMSN.MOD_NAME);
    static final Marker marker = MarkerFactory.getMarker("ModConfig");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    // Only bind a save target after a successful load or confirmed first run.
    transient Path configFile;

    @FunctionalInterface
    interface Migration<T> {
        // Return false to keep the loaded options without moving or overwriting the source.
        boolean migrate(T config, JsonObject json, Path source);
    }

    static <T extends ModConfig> T load(Path directory, Class<T> type, Supplier<T> defaults, Migration<T> migration) {
        var file = directory.toAbsolutePath().resolve(SMSN.MOD_ID + ".json");
        var source = file;
        if (Files.notExists(file, LinkOption.NOFOLLOW_LINKS)) {
            source = file.resolveSibling(SMSN.MOD_ID + ".json5");
            if (Files.notExists(source, LinkOption.NOFOLLOW_LINKS)) {
                var config = defaults.get();
                config.configFile = file;
                config.save();
                return config;
            }
        }

        JsonObject json;
        T config;
        try {
            json = read(source);
            config = GSON.fromJson(json, type);
            if (!migration.migrate(config, json, source)) return config;
        } catch (IOException | JsonParseException | IllegalStateException e) {
            log.error(marker, "Failed to load {}; using defaults without saving", source, e);
            return defaults.get();
        }

        try {
            if (!source.equals(file)) Files.move(source, file);
            config.configFile = file;
        } catch (IOException e) {
            log.error(marker, "Failed to migrate {}; saving disabled", source, e);
            return config;
        }

        if (config.shouldSyncOnLoad() && hasMissingKeys(json, config)) {
            syncWithBackup(config, file);
        }
        return config;
    }

    private static boolean hasMissingKeys(JsonObject loaded, ModConfig config) {
        var serialized = GSON.toJsonTree(config);
        return serialized.isJsonObject() && !loaded.keySet().containsAll(serialized.getAsJsonObject().keySet());
    }

    private static void syncWithBackup(ModConfig config, Path file) {
        var backup = file.resolveSibling(file.getFileName() + ".bak");
        try {
            var temp = Files.createTempFile(file.getParent(), backup.getFileName().toString(), ".tmp");
            try {
                Files.copy(file, temp, StandardCopyOption.REPLACE_EXISTING);
                Files.move(temp, backup, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException e) {
            log.warn(marker, "Failed to back up {} before writing new defaults; keeping existing file", file, e);
            return;
        }
        if (config.writeFile()) {
            log.info(marker, "Backed up {} to {} and added missing default options", file, backup);
        }
    }

    boolean shouldSyncOnLoad() {
        return true;
    }

    private static JsonObject read(Path file) throws IOException {
        try (var reader = Files.newBufferedReader(file)) {
            var json = GSON.fromJson(reader, JsonElement.class);
            if (json == null || !json.isJsonObject()) throw new JsonSyntaxException("Expected a config object");
            return json.getAsJsonObject();
        }
    }

    void onSaved() {
    }

    public void save() {
        writeFile();
    }

    private boolean writeFile() {
        if (configFile == null) {
            log.warn(marker, "Skipping save of a config without a writable target");
            return false;
        }
        try {
            var temp = Files.createTempFile(configFile.getParent(), configFile.getFileName().toString(), ".tmp");
            try {
                Files.writeString(temp, GSON.toJson(this));
                Files.move(temp, configFile, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                onSaved();
                return true;
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException | JsonParseException e) {
            log.error(marker, "Failed to write config file {}", configFile, e);
            return false;
        }
    }
}
