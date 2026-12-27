package dev.aika.smsn.patch;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.InsnList;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** Runs against the selected build's real config and patch engine, without starting Minecraft. */
public final class RuleTool {
    private RuleTool() {
    }

    public static void main(String[] args) throws IOException {
        String platform = args[0];
        boolean verify = args.length > 2;
        boolean client = !verify || switch (args[4]) {
            case "CLIENT" -> true;
            case "SERVER" -> false;
            default -> throw new IllegalArgumentException("Expected -Pside=CLIENT or SERVER");
        };
        JsonArray index;
        try (var input = Files.newBufferedReader(Path.of(args[1]))) {
            index = JsonParser.parseReader(input).getAsJsonArray();
        }
        Map<String, List<Patch>> byTarget = new LinkedHashMap<>();
        Set<String> required = new LinkedHashSet<>();
        int count = 0;
        for (var entry : index) {
            JsonObject rule = entry.getAsJsonObject();
            String modId = rule.get("modId").getAsString();
            if (verify && !modId.equals(args[3]) && !hasAlias(rule, args[3])) continue;
            boolean optional = rule.has("optional") && rule.get("optional").getAsBoolean();
            String id = modId + ":" + rule.get("id").getAsString();
            var variants = rule.getAsJsonArray("variants");
            Map<String, List<Variant>> grouped = new LinkedHashMap<>();
            for (int i = 0; i < variants.size(); i++) {
                JsonObject spec = variants.get(i).getAsJsonObject();
                try {
                    if (!client && spec.get("side").getAsString().equals("CLIENT")) continue;
                    Variant variant = Variant.parse(spec);
                    validate(variant);
                    count++;
                    if (!verify) continue;
                    for (String target : spec.getAsJsonObject("targets").keySet()) {
                        grouped.computeIfAbsent(target, key -> new ArrayList<>()).add(variant);
                    }
                } catch (IllegalArgumentException e) {
                    throw new IllegalArgumentException(
                            platform + " " + id + " variant " + (i + 1) + ": " + e.getMessage(), e);
                }
            }
            if (!optional && !grouped.isEmpty()) required.add(id);
            // A method can move while its old class survives. Require the ID across the JAR, not on every class.
            var requirement = Patch.Requirement.forTargets(optional, grouped.size());
            grouped.forEach((target, choices) -> byTarget
                    .computeIfAbsent(target, key -> new ArrayList<>())
                    .add(new Patch(id, choices, requirement)));
        }
        if (!verify) {
            System.out.printf("%s: validated %d patches (%d variants)%n", platform, index.size(), count);
            return;
        }
        if (byTarget.isEmpty()) {
            throw new IllegalArgumentException("No applicable rules for " + args[3] + " on "
                    + platform + " (" + args[4] + "). Check -Pplatform, -PmodId and -Pside.");
        }
        int verified = RuleVerifier.verify(Path.of(args[2]), byTarget, required);
        System.out.printf("%s: verified %d patches for %s (%s)%n", platform, verified, args[3], args[4]);
    }

    private static boolean hasAlias(JsonObject rule, String modId) {
        if (!rule.has("modAliases")) return false;
        for (var alias : rule.getAsJsonArray("modAliases")) {
            if (modId.equals(alias.getAsString())) return true;
        }
        return false;
    }

    private static void validate(Variant variant) {
        String desc = variant.desc();
        if (variant.action() == Variant.Action.RETURN_VALUE && !ResourceReader.matches(variant.value())) {
            if (desc == null && variant.returns() == null) {
                throw new IllegalArgumentException("RETURN_VALUE requires match.desc or match.returns");
            }
            Type result = desc == null ? Type.getType(variant.returns()) : Type.getReturnType(desc);
            // Method-dependent presets were validated by Variant and need real instructions to emit.
            if (!ReturnValue.requiresMethod(variant.value())) {
                ReturnValue.push(new InsnList(), result, variant.value(), 0);
            }
        }
        Integer index = variant.condition().argument();
        if (index != null) {
            if (desc == null) throw new IllegalArgumentException("when.testArgument requires match.desc");
            Type[] args = Type.getArgumentTypes(desc);
            if (index < 0 || index >= args.length || !Type.getType(String.class).equals(args[index])) {
                throw new IllegalArgumentException("Expected String argument at index " + index);
            }
        }
        for (InvokePoint excluded : variant.absent()) {
            InvokePoint at = variant.invoke();
            if (variant.contains().contains(excluded) || (at != null && excluded.owner().equals(at.owner())
                    && excluded.name().equals(at.name()) && excluded.desc().equals(at.desc()))) {
                throw new IllegalArgumentException(
                        "Required invocation excluded by match.absent: " + excluded);
            }
        }
    }
}
