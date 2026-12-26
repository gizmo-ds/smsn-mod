package dev.aika.smsn.patch;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static dev.aika.smsn.patch.PatchStatus.*;
import static dev.aika.smsn.patch.PatchTestSupport.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class PatchRegistryTest {
    @Test
    void handwrittenMixinsProbeTargetsUntilApplied() {
        var registry = new PatchRegistry();
        registry.activateMixin("old.Mixin", "absent.RenamedTarget");
        registry.activateMixin("current.Mixin", PatchRegistry.class.getName());
        assertEquals(MISSING_TARGET, registry.status("old.Mixin"));
        assertEquals(PENDING, registry.status("current.Mixin"));

        registry.mixinApplied("current.Mixin");
        assertEquals(APPLIED, registry.status("current.Mixin"));
        assertEquals(MISSING_TARGET, registry.status("old.Mixin"));
    }

    @Test
    void pendingTargetDoesNotHideRewriteFailure() {
        assertEquals(SKIPPED, status(PENDING, SKIPPED, UNMATCHED));
        assertEquals(SKIPPED, status(SKIPPED, PENDING, UNMATCHED));
        assertEquals(APPLIED, status(SKIPPED, PENDING, UNMATCHED, APPLIED));
        assertEquals(APPLIED, status(PENDING, SKIPPED, UNMATCHED, APPLIED));
        assertEquals(PENDING, status(PENDING, UNMATCHED));
    }

    @Test
    void optionalAbsenceDoesNotHideOtherTargets() {
        assertEquals(MISSING_TARGET, status(MISSING_TARGET, MISSING_TARGET));
        assertEquals(NOT_APPLICABLE, status(true, MISSING_TARGET, MISSING_TARGET));
        assertEquals(NOT_APPLICABLE, status(true, MISSING_TARGET, NOT_APPLICABLE));
        for (var outcome : List.of(PENDING, UNMATCHED, SKIPPED, APPLIED)) {
            assertEquals(outcome, status(true, NOT_APPLICABLE, outcome, MISSING_TARGET));
            assertEquals(outcome, status(true, MISSING_TARGET, outcome, NOT_APPLICABLE));
        }
    }

    @Test
    void onlyMissingOptionalMethodNamesAreInapplicable() throws IOException {
        var missing = patch("removed", "()I", "1");
        var optional = new Patch("optional", missing.variants(), Patch.Requirement.OPTIONAL);
        var signature = new Patch("signature", patch("number", "()J", "1").variants(), Patch.Requirement.OPTIONAL);
        var structure = new Patch("structure", variants("run", """
                {"match":{"method":"run","desc":"()V"},"classMatch":{"fields":[{"name":"missingField"}]},
                 "action":"RETURN_VOID"}
                """).variants(), Patch.Requirement.OPTIONAL);
        var invalid = new Patch("invalid", patch("number", "()I", "null").variants(), Patch.Requirement.OPTIONAL);
        var current = patch("number", "()I", "1");
        var results = PatchEngine.apply(readTarget(0), List.of(missing, optional, signature, structure, invalid, current));
        assertEquals(Map.of("removed", UNMATCHED, "optional", NOT_APPLICABLE, "signature", UNMATCHED,
                "structure", UNMATCHED, "invalid", SKIPPED, "number", APPLIED), results);
    }

    private static PatchStatus status(PatchStatus... outcomes) {
        return status(false, outcomes);
    }

    private static PatchStatus status(boolean optional, PatchStatus... outcomes) {
        var targets = new LinkedHashMap<String, String>();
        var results = new LinkedHashMap<String, Map<String, PatchStatus>>();
        for (var outcome : outcomes) {
            String stub = "stub" + targets.size();
            targets.put(stub, outcome == MISSING_TARGET ? "absent.Target" : PatchRegistry.class.getName());
            if (outcome != PENDING && outcome != MISSING_TARGET) results.put(stub, Map.of("id", outcome));
        }
        return PatchRegistry.statusForTargets("id", targets, results, optional);
    }
}
