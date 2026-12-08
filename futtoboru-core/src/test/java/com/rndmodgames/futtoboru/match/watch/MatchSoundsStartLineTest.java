package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** FIX-POSTMATCH-SND-KITS: the start log must not claim "on" when the player's sound is off. */
class MatchSoundsStartLineTest {

    @Test
    void mutedMixerIsLoggedAsMuted() {
        assertTrue(MatchSounds.startLine(true, 1965, "sixties").startsWith("match sound muted"));
        assertTrue(MatchSounds.startLine(false, 1965, "sixties").startsWith("match sound on"));
    }
}
