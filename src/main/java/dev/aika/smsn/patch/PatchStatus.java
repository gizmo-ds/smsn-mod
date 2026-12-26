package dev.aika.smsn.patch;

/** Application state for this launch, independent of pending settings changes. */
public enum PatchStatus {
    NOT_LOADED, DISABLED, NOT_APPLICABLE, MISSING_TARGET, PENDING, UNMATCHED, SKIPPED, APPLIED
}
