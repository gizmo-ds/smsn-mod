package dev.aika.smsn.patch;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static dev.aika.smsn.patch.Patch.Requirement.*;
import static dev.aika.smsn.patch.PatchTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

class PatchSelectionTest {
    @Test
    void descriptorAndExactCallsSelectOnlyOneVariant() throws Exception {
        var rule = variants("worker", """
                {"match":{"method":"init","desc":"(Ljava/lang/Thread;)V"},"action":"RETURN_VOID"},
                {"match":{"method":"init","contains":[%2$s]},"action":"RETURN_VOID"},
                {"match":{"method":"init","absent":[%1$s]},"action":"RETURN_VOID"},
                {"match":{"method":"init"},"at":%2$s,"action":"RETURN_VOID"},
                {"match":{"method":"init","desc":"(Ljava/lang/Thread;Ljava/util/List;)V",
                          "contains":[%1$s],"absent":[%2$s]},"at":%1$s,"action":"RETURN_VOID"}
                """.formatted(START, INTERRUPT));
        assertEquals(List.of("setup"), runWorker("init", rule));
    }

    @Test
    void optionalPatchSelectsTheImplementationWithEveryDeclaredMember() throws Exception {
        var rule = variants("worker", """
                {"classMatch":{"fields":[{"name":"cached"},{"name":"inherited"}]},"match":{"method":"init"},"action":"RETURN_VOID"},
                {"classMatch":{"fields":[{"name":"shared","static":false}]},"match":{"method":"init"},"action":"RETURN_VOID"},
                {"classMatch":{"fields":[{"name":"cached","desc":"Ljava/util/Map;"}]},"match":{"method":"init"},"action":"RETURN_VOID"},
                {"classMatch":{"methods":[{"name":"run"},{"name":"number","desc":"(J)I"}]},"match":{"method":"init"},"action":"RETURN_VOID"},
                {"classMatch":{"methods":[{"name":"run","static":false}]},"match":{"method":"init"},"action":"RETURN_VOID"},
                {"classMatch":{"fields":[{"name":"shared","static":true},{"name":"cached","desc":"Ljava/util/List;"}],
                               "methods":[{"name":"run"},{"name":"number","desc":"(I)I","static":false}]},
                 "match":{"method":"init"},"at":%s,"action":"RETURN_VOID"}
                """.formatted(START));
        assertEquals(List.of("setup"), runWorker("init", new Patch(rule.id(), rule.variants(), OPTIONAL)));
    }

    @Test
    void verificationAllowsMissingNamesButNotIncompatibleCandidates() throws IOException {
        var missing = patch("missing", "()V", null);
        var incompatible = variants("incompatible", """
                {"match":{"method":"missing"},"action":"RETURN_VOID"},
                {"match":{"method":"run","desc":"(I)V"},"action":"RETURN_VOID"}
                """);
        var wrongClass = variants("wrong_class", """
                {"classMatch":{"fields":[{"name":"missing"}]},"match":{"method":"run"},"action":"RETURN_VOID"}
                """);
        List<String> mismatches = new ArrayList<>();
        PatchEngine.applyChecked(readTarget(0), List.of(missing,
                new Patch("absent", missing.variants(), OPTIONAL),
                new Patch("candidate", missing.variants(), CANDIDATE),
                new Patch("candidateSignature", incompatible.variants(), CANDIDATE),
                new Patch("signature", incompatible.variants(), OPTIONAL),
                new Patch("class", wrongClass.variants(), OPTIONAL)), (patch, match) -> {
            if (match == null) mismatches.add(patch.id());
        });
        assertEquals(List.of("missing", "candidateSignature", "signature", "class"), mismatches);
    }

    @Test
    void optionalDoesNotPermitAmbiguousOverloads() throws IOException {
        var optional = new Patch("ambiguous", patch("number", null, "0").variants(), OPTIONAL);
        var target = readTarget(0);
        var failure = assertThrows(IllegalArgumentException.class,
                () -> PatchEngine.applyChecked(target, List.of(optional),
                        (patch, match) -> fail("Ambiguous selection")));
        assertTrue(failure.getMessage().contains("Ambiguous"));
    }

    @Test
    void unknownStructureLeavesOriginalBodyIntact() throws Exception {
        var rule = variants("worker", """
                {"match":{"method":"init","contains":[%1$s,%2$s]},"action":"RETURN_VOID"},
                {"match":{"method":"init","absent":[%2$s,%1$s]},"action":"RETURN_VOID"}
                """.formatted(START, INTERRUPT));
        assertEquals(List.of("setup", "start", "after"), runWorker("init", rule));
    }

    @Test
    void matchesAcrossMethodsAreAmbiguousForOneLogicalPatch() throws Exception {
        var rule = variants("worker", """
                {"match":{"method":"init"},"at":%s,"action":"RETURN_VOID"},
                {"match":{"method":"guarded"},"action":"RETURN_VOID"}
                """.formatted(START));
        assertEquals(List.of("setup", "start", "after"), runWorker("init", rule));
        assertEquals(List.of("start", "cleanup"), runWorker("guarded", rule));
    }

    @Test
    void ambiguousOrProtectedInvokeDoesNotFallBackToHead() throws Exception {
        for (String method : List.of("init", "twice", "guarded")) {
            var rule = variants("worker", """
                    {"match":{"method":"%1$s"},"at":%2$s,"action":"RETURN_VOID"},
                    {"match":{"method":"%1$s"},"action":"RETURN_VOID"}
                    """.formatted(method, START));
            var original = switch (method) {
                case "init" -> List.of("setup", "start", "after");
                case "twice" -> List.of("start", "start");
                default -> List.of("start", "cleanup");
            };
            assertEquals(original, runWorker(method, rule), method);
        }
    }
}
