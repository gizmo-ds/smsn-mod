package dev.aika.smsn.patch;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.aika.smsn.api.ModPlatform;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class PatchRegistry {
    public static final String COSMETICS_TARGET = "com.stereowalker.unionlib.supporter.Cosmetics";
    public static final String TRAM_ADDITIONS_TARGET = "hu.qliqs.TramAdditions";
    public static final String ILLAGER_REVOLUTION_TARGET = "net.BKTeam.illagerrevolutionmod.IllagerRevolutionMod";

    // The settings screen includes disabled patches and mods that are not installed.
    private final Map<String, List<String>> entries = new TreeMap<>();
    private final Map<String, Set<String>> modsByConfig = new HashMap<>();
    // Only active classes reach Mixin. Handwritten mixins need no ASM actions in preApply.
    private final Map<String, List<Patch>> activeMixins = new LinkedHashMap<>();
    // Target classes may load on other threads after the settings screen has opened.
    private final Map<String, Map<String, PatchStatus>> results = new ConcurrentHashMap<>();
    private final Map<String, PatchStatus> inactive = new HashMap<>();
    private final Set<String> optionalIds = new HashSet<>();
    private final Map<String, Map<String, String>> targetsById = new HashMap<>();

    PatchRegistry() {
    }

    public static PatchRegistry load(Set<String> disabled) {
        PatchRegistry registry = new PatchRegistry();
        registry.loadRules(disabled);
        registry.registerMixins(disabled);
        registry.entries.replaceAll((modId, ids) -> List.copyOf(ids));
        registry.modsByConfig.replaceAll((field, mods) -> Set.copyOf(mods));
        return registry;
    }

    private void loadRules(Set<String> disabled) {
        JsonArray index;
        var stream = PatchRegistry.class.getResourceAsStream("/META-INF/smsn/patches.json");
        if (stream == null) throw new IllegalStateException("Missing SMSN patch index");
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            index = JsonParser.parseReader(reader).getAsJsonArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        boolean client = ModPlatform.isClient();
        Map<String, List<Variant>> byTarget = new LinkedHashMap<>();
        for (JsonElement entry : index) {
            JsonObject json = entry.getAsJsonObject();
            String modId = json.get("modId").getAsString();
            String id = modId + ":" + json.get("id").getAsString();
            // A loader can expose the same mod under several IDs. Register it only once.
            String loaded = loadedMod(json, modId);
            String entryMod = loaded == null ? modId : loaded;
            addEntry(entryMod, id);
            boolean active = loaded != null && !disabled.contains(id);
            boolean optional = json.has("optional") && json.get("optional").getAsBoolean();

            // Only variants for the same logical patch and the same target compete in preApply.
            byTarget.clear();
            for (var candidate : json.getAsJsonArray("variants")) {
                var spec = candidate.getAsJsonObject();
                var when = spec.getAsJsonObject("when");
                if (when != null && when.has("config")) addConfigMod(when.get("config").getAsString(), entryMod);
                if (!active) continue;
                if (!client && "CLIENT".equals(spec.get("side").getAsString())) continue;
                Variant variant = Variant.parse(spec);
                for (var target : spec.getAsJsonObject("targets").entrySet()) {
                    String stub = target.getValue().getAsString();
                    targetsById.computeIfAbsent(id, key -> new LinkedHashMap<>()).put(stub, target.getKey());
                    byTarget.computeIfAbsent(stub, key -> new ArrayList<>(1)).add(variant);
                }
            }
            if (loaded == null) inactive.put(id, PatchStatus.NOT_LOADED);
            else if (!active) inactive.put(id, PatchStatus.DISABLED);
            else if (byTarget.isEmpty()) inactive.put(id, optional ? PatchStatus.NOT_APPLICABLE : PatchStatus.SKIPPED);
            else if (optional) optionalIds.add(id);
            var requirement = Patch.Requirement.forTargets(optional, byTarget.size());
            byTarget.forEach((stub, variants) -> activeMixins
                    .computeIfAbsent(stub, key -> new ArrayList<>(1))
                    .add(new Patch(id, variants, requirement)));
        }
    }

    private void registerMixins(Set<String> disabled) {
        //? if >=1.20.1 <=1.21.1 {
        /*registerMixin(disabled, "unionlib", "unionlib.CosmeticCacheMixin", COSMETICS_TARGET,
                "unionLibCosmeticsFeature");
        *///?}
        //? if 1.20.1 {
        /*registerMixin(disabled, "tram_additions", "create_tram_additions.TramAdditionsMixin", TRAM_ADDITIONS_TARGET,
                "createTramAdditionsTTS");
        *///?}
        //? if 1.20.1 && forge {
        /*registerMixin(disabled, "illagerrevolutionmod", "illagerrevolution.IllagerRevolutionModMixin",
                ILLAGER_REVOLUTION_TARGET, "illagerRevolutionPatreon");
        *///?}
    }

    @SuppressWarnings("unused")
    private void registerMixin(Set<String> disabled, String modId, String name, String target, String fieldName) {
        String className = "dev.aika.smsn.mixin." + name;
        addEntry(modId, className);
        addConfigMod(fieldName, modId);
        if (!ModPlatform.isModLoaded(modId)) inactive.put(className, PatchStatus.NOT_LOADED);
        else if (disabled.contains(className)) inactive.put(className, PatchStatus.DISABLED);
        else activateMixin(className, target);
    }

    void activateMixin(String className, String target) {
        activeMixins.put(className, List.of());
        targetsById.put(className, Map.of(className, target));
    }

    private void addConfigMod(String fieldName, String modId) {
        modsByConfig.computeIfAbsent(fieldName, key -> new HashSet<>(1)).add(modId);
    }

    private void addEntry(String modId, String id) {
        entries.computeIfAbsent(modId, key -> new ArrayList<>(1)).add(id);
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

    public Map<String, List<String>> entries() {
        return Collections.unmodifiableMap(entries);
    }

    public Set<String> configMods(String fieldName) {
        return modsByConfig.getOrDefault(fieldName, Set.of());
    }

    public Set<String> mixinClasses() {
        return Collections.unmodifiableSet(activeMixins.keySet());
    }

    public void apply(String mixinClassName, ClassNode target) {
        List<Patch> patches = activeMixins.get(mixinClassName);
        if (patches != null && !patches.isEmpty()) results.put(mixinClassName, PatchEngine.apply(target, patches));
    }

    public void mixinApplied(String mixinClassName) {
        var patches = activeMixins.get(mixinClassName);
        if (patches != null && patches.isEmpty()) results.put(mixinClassName, Map.of(mixinClassName, PatchStatus.APPLIED));
    }

    public PatchStatus status(String id) {
        var filtered = inactive.get(id);
        if (filtered != null) return filtered;
        var targets = targetsById.get(id);
        if (targets == null) return PatchStatus.PENDING;
        return statusForTargets(id, targets, results, optionalIds.contains(id));
    }

    static PatchStatus statusForTargets(String id, Map<String, String> targets,
                                        Map<String, Map<String, PatchStatus>> results, boolean optional) {
        // APPLIED > SKIPPED > PENDING > UNMATCHED > absent class or optional method.
        // Probe resource visibility only; opening the menu must not trigger a transformation.
        PatchStatus absent = optional ? PatchStatus.NOT_APPLICABLE : PatchStatus.MISSING_TARGET;
        PatchStatus status = absent;
        for (var candidate : targets.entrySet()) {
            var outcomes = results.get(candidate.getKey());
            if (outcomes == null) {
                if (status == PatchStatus.SKIPPED || status == PatchStatus.PENDING) continue;
                String path = candidate.getValue().replace('.', '/') + ".class";
                if (PatchRegistry.class.getClassLoader().getResource(path) != null) status = PatchStatus.PENDING;
                continue;
            }
            var outcome = outcomes.get(id);
            if (outcome == PatchStatus.APPLIED) return outcome;
            if (outcome == PatchStatus.SKIPPED || status == absent) status = outcome;
        }
        return status;
    }
}
