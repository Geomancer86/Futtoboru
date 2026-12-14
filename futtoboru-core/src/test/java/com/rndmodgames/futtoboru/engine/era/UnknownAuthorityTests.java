package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/** DC-AUTH-UNKNOWN: an era event whose owner is unresearched loads, applies, and its news names no body. */
class UnknownAuthorityTests extends BaseTest {

    private static EraProfile.Event event(EraProfile era, String id) {
        return era.events().stream().filter(e -> id.equals(e.id())).findFirst().orElseThrow();
    }

    @Test
    void unknownAuthorityEventLoadsAppliesAndSendsANeutralLine() {
        EraProfile era = EraProfile.loadDefault();
        EraProfile.Event gate = event(era, "trial-1889-gate");
        assertEquals("unknown", gate.authority());
        assertEquals("unknown", event(era, "fee-1946-instalments").authority());
        // R88B: these two carry developer notes as their text, so they are never sent as news
        assertTrue(gate.silent());
        assertTrue(event(era, "fee-1946-instalments").silent());
        assertFalse(era.at(LocalDate.of(1888, 9, 1)).getBoolean("league.trialGate"));
        assertTrue(era.at(LocalDate.of(1889, 9, 1)).getBoolean("league.trialGate"));

        Message m = EraEventScheduler.build(gate, LocalDate.of(1889, 1, 1));
        assertEquals(MessageCategory.AUTHORITY, m.getCategory());
        assertNull(m.getSender(), "no body is named as the sender");
        assertNotNull(m.getTitle());
        assertFalse(m.getPlainTextMessage().toLowerCase().contains("the fa announces"));
    }
}
