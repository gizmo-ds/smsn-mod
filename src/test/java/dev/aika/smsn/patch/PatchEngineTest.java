package dev.aika.smsn.patch;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.InsnList;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static dev.aika.smsn.patch.PatchTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

class PatchEngineTest {
    private static Patch numberPatch(String id, String value) {
        return new Patch(id, patch("number", "()I", value).variants());
    }

    @Test
    void nonStringPredicateArgumentLeavesOriginalBodyIntact() throws Exception {
        var condition = new PatchCondition("quarkCelebration",
                "Ldev/aika/smsn/config/SMSNConfig$QuarkCelebration;", true, 0);
        var invalid = new Patch("wrong_arg", List.of(new Variant("number", "(I)I", null, false, List.of(), List.of(),
                null, condition, Variant.Action.RETURN_VALUE, JsonParser.parseString("0"), null, null, null)));
        Object target = transform(0, invalid);
        assertEquals(9, target.getClass().getMethod("number", int.class).invoke(target, 9));
    }

    @Test
    void invalidPatchesLeaveTheirTargetsIntactAndIndependentPatchesApply() throws Exception {
        for (Patch invalid : List.of(patch("number", null, "0"), patch("number", "()I", "null"),
                patch("number", "()I", "2147483648"), patch("number", "()I", "false"),
                patch("wide", "()V", null), patch("wide", null, null), atStart("locked"))) {
            Object target = transform(0, patch("text", null, "\"changed\""), invalid,
                    patch("items", null, "{\"preset\":\"EMPTY_LIST\"}"));
            var type = target.getClass();
            assertEquals("changed", type.getMethod("text").invoke(target));
            assertEquals(List.of(), type.getMethod("items").invoke(target));
            assertEquals(42, type.getMethod("number").invoke(target));
            assertEquals(9, type.getMethod("number", int.class).invoke(target, 9));
            assertEquals(-1L, type.getMethod("wide").invoke(target));
            assertEquals(List.of("start", "after"), runWorker("locked", type));
        }
    }

    @Test
    void obsoleteOptionalMethodIsNotReportedAsAppliedWithItsSibling() throws IOException {
        var old = new Patch("old", patch("removedMethod", "()I", "1").variants(), Patch.Requirement.OPTIONAL);
        var results = PatchEngine.apply(readTarget(0), List.of(old, numberPatch("current", "1")));
        assertEquals(Map.of("old", PatchStatus.UNMATCHED, "current", PatchStatus.APPLIED), results);
    }

    @Test
    void renamedMethodLeavesCandidateUnmatchedWithoutBlockingAnotherTarget() throws IOException {
        var requirement = Patch.Requirement.forTargets(false, 2);
        var candidate = new Patch("moved", patch("removedMethod", "()I", "1").variants(), requirement);
        assertEquals(PatchStatus.UNMATCHED, PatchEngine.apply(readTarget(0), List.of(candidate)).get("moved"));
        var current = new Patch("moved", patch("number", "()I", "1").variants(), requirement);
        assertEquals(PatchStatus.APPLIED, PatchEngine.apply(readTarget(0), List.of(current)).get("moved"));
    }

    @Test
    void invalidPlanDoesNotConflictWithAValidPlanForTheSameMethod() throws Exception {
        var valid = numberPatch("valid", "1");
        var invalid = numberPatch("invalid", "null");
        for (Patch[] order : List.of(new Patch[]{valid, invalid}, new Patch[]{invalid, valid})) {
            Object target = transform(0, order);
            assertEquals(1, target.getClass().getMethod("number").invoke(target));
        }
    }

    @Test
    void allConflictingPlansAreSkippedButOtherMethodsIncludingOverloadsApply() throws Exception {
        var first = numberPatch("first", "1");
        var second = numberPatch("second", "2");
        var third = numberPatch("third", "3");
        var before = patch("text", null, "\"changed\"");
        var after = patch("number", "(I)I", "0");
        for (Patch[] patches : List.of(new Patch[]{before, first, second, after},
                new Patch[]{before, first, second, third, after})) {
            var node = readTarget(0);
            var results = PatchEngine.apply(node, List.of(patches));
            assertEquals(PatchStatus.APPLIED, results.get(before.id()));
            assertEquals(PatchStatus.APPLIED, results.get(after.id()));
            for (var patch : patches) {
                if (patch != before && patch != after) assertEquals(PatchStatus.SKIPPED, results.get(patch.id()));
            }
            Object target = instantiate(node);
            var type = target.getClass();
            assertEquals("changed", type.getMethod("text").invoke(target));
            assertEquals(42, type.getMethod("number").invoke(target));
            assertEquals(0, type.getMethod("number", int.class).invoke(target, 9));
        }
    }

    @Test
    void checkedApplicationStopsAtFirstErrorOrConflictWithoutCommitting() throws Exception {
        var before = patch("text", null, "\"changed\"");
        var first = numberPatch("first", "1");
        var after = patch("wide", null, "0");
        for (Patch failure : List.of(patch("number", null, "0"), patch("items", null, "false"),
                atStart("locked"), numberPatch("second", "2"))) {
            var node = readTarget(0);
            var error = assertThrows(IllegalArgumentException.class,
                    () -> PatchEngine.applyChecked(node, List.of(before, first, failure, after),
                            (patch, match) -> assertNotSame(after, patch)));
            assertTrue(error.getMessage().contains(failure.id()), error::getMessage);
            Object target = instantiate(node);
            var type = target.getClass();
            assertEquals("original", type.getMethod("text").invoke(target));
            assertEquals(42, type.getMethod("number").invoke(target));
            assertEquals(-1L, type.getMethod("wide").invoke(target));
        }
    }

    @Test
    void generatedRulesResolveConfigFieldsAndReturnTypes() throws IOException {
        JsonArray index;
        try (var input = new InputStreamReader(getClass().getResourceAsStream("/META-INF/smsn/patches.json"),
                StandardCharsets.UTF_8)) {
            index = JsonParser.parseReader(input).getAsJsonArray();
        }
        for (JsonElement entry : index) {
            var json = entry.getAsJsonObject();
            for (JsonElement element : json.getAsJsonArray("variants")) {
                Variant variant = Variant.parse(element.getAsJsonObject());
                if (variant.value() == null || (variant.desc() == null && variant.returns() == null)) continue;
                var type = variant.desc() == null
                        ? Type.getType(variant.returns())
                        : Type.getReturnType(variant.desc());
                if (ResourceReader.matches(variant.value())) {
                    assertEquals(Type.getType(BufferedReader.class), type);
                    continue;
                }
                var instructions = new InsnList();
                ReturnValue.emit(instructions, type, variant.value());
                assertEquals(type.getOpcode(Opcodes.IRETURN), instructions.getLast().getOpcode(),
                        json.get("id").getAsString());
            }
        }
    }
}
