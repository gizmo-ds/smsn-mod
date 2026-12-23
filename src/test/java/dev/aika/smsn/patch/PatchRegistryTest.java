package dev.aika.smsn.patch;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static dev.aika.smsn.patch.PatchStatus.*;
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

    private static PatchStatus status(PatchStatus... outcomes) {
        var targets = new LinkedHashMap<String, String>();
        var results = new LinkedHashMap<String, Map<String, PatchStatus>>();
        for (var outcome : outcomes) {
            targets.put(outcome.name(), PatchRegistry.class.getName());
            if (outcome != PENDING) results.put(outcome.name(), Map.of("id", outcome));
        }
        return PatchRegistry.statusForTargets("id", targets, results);
    }
}
