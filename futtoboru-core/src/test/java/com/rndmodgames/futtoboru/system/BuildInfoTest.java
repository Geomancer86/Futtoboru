package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** PT-B03: the window title shows build and commit only when known. */
class BuildInfoTest {

    @Test
    void unknownPartsAreLeftOut() {
        assertEquals("Futtoboru 0.6.0", BuildInfo.format("0.6.0", "0", "unknown", "unknown"));
    }

    @Test
    void knownPartsAreShown() {
        assertEquals("Futtoboru 0.6.0 | Build #12 | Commit: abc1234 | 2026-11-28",
                BuildInfo.format("0.6.0", "12", "abc1234", "2026-11-28"));
        assertEquals("Futtoboru 0.6.0 | Commit: abc1234", BuildInfo.format("0.6.0", "0", "abc1234", "unknown"));
    }
}
