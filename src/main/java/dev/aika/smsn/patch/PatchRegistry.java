package dev.aika.smsn.patch;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.aika.smsn.SMSN;
import dev.aika.smsn.api.ModPlatform;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class PatchRegistry {
    private final Map<String, List<Patch>> byStub = new LinkedHashMap<>();

    public static PatchRegistry load() {
        JsonArray index;
        var stream = PatchRegistry.class.getResourceAsStream("/smsn/patches.json");
        if (stream == null) throw new IllegalStateException("Missing SMSN patch index");
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            index = JsonParser.parseReader(reader).getAsJsonArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        Set<String> disabled = SMSN.CONFIG.disabledPatches;
        PatchRegistry registry = new PatchRegistry();
        boolean client = ModPlatform.isClient();
        Map<String, List<Variant>> byTarget = new LinkedHashMap<>();
        for (JsonElement entry : index) {
            JsonObject json = entry.getAsJsonObject();
            String modId = json.get("modId").getAsString();
            String id = modId + ":" + json.get("id").getAsString();
            // A loader can expose the same mod under several IDs. Register it only once.
            String loaded = loadedMod(json, modId);
            String owner = loaded == null ? modId : loaded;
            boolean optional = json.has("optional") && json.get("optional").getAsBoolean();
            boolean enabled = loaded != null && !disabled.contains(id);
            if (loaded != null) SMSN.MixinManager.addPatch(loaded, id);

            // Only variants for the same logical patch and the same target compete in preApply.
            byTarget.clear();
            for (var candidate : json.getAsJsonArray("variants")) {
                var spec = candidate.getAsJsonObject();
                var condition = spec.getAsJsonObject("when");
                if (condition != null && condition.has("config")) {
                    SMSN.MixinManager.addRuleConfig(condition.get("config").getAsString(), owner);
                }
                if (!enabled || !client && "CLIENT".equals(spec.get("side").getAsString())) continue;
                if (spec.has("versionRanges")
                        && !matchesVersion(loaded, spec.getAsJsonArray("versionRanges"))) continue;
                Variant variant = Variant.parse(spec);
                for (var target : spec.getAsJsonObject("targets").entrySet()) {
                    String stub = target.getValue().getAsString();
                    byTarget.computeIfAbsent(stub, key -> new ArrayList<>(1)).add(variant);
                }
            }
            byTarget.forEach((stub, variants) -> registry.byStub
                    .computeIfAbsent(stub, key -> new ArrayList<>(1))
                    .add(new Patch(id, variants, optional)));
        }
        return registry;
    }

    private static String loadedMod(JsonObject rule, String modId) {
        if (ModPlatform.isModLoaded(modId)) return modId;
        if (rule.has("modAliases")) {
            for (var alias : rule.getAsJsonArray("modAliases")) {
                if (ModPlatform.isModLoaded(alias.getAsString())) return alias.getAsString();
            }
        }
        return null;
    }

    private static boolean matchesVersion(String modId, JsonArray ranges) {
        var mod = ModPlatform.getModInfo(modId);
        if (mod == null) return false;
        for (var range : ranges) {
            if (!ModPlatform.containsVersion(mod.version(), range.getAsString())) return false;
        }
        return true;
    }

    public Set<String> stubs() {
        return byStub.keySet();
    }

    public void apply(String mixinClassName, ClassNode target) {
        List<Patch> patches = byStub.get(mixinClassName);
        if (patches != null) PatchEngine.apply(target, patches);
    }
}
