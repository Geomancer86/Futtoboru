package com.rndmodgames.futtoboru.engine.discipline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.FaCase;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;

/** ARGD-11: an Argentine suspension letter names the Tribunal de Penas and quotes the printed formula; England is unchanged. */
class ArgentineTribunalLetterTests extends BaseTest {

    private static FaCase caseOf(int year) {
        FaCase c = new FaCase();
        c.setKind(FaCommissions.VIOLENT);
        c.setMatches(15);
        c.setOffenceDate(LocalDateTime.of(year, 5, 1, 0, 0));
        c.setHearingDate(LocalDateTime.of(year, 6, 10, 0, 0));
        c.setBanUntil(LocalDateTime.of(year, 9, 20, 0, 0));
        return c;
    }

    @Test
    void argentineLetterNamesTheTribunalAndQuotesTheFormula() {
        DisciplineBodies body = DisciplineBodies.forCountry("argentina");
        assertTrue(body.appliesIn(1969));
        assertFalse(body.appliesIn(1888));
        Message m = FaCommissions.findingLetter(caseOf(1969), new Player(), LocalDateTime.of(1969, 6, 10, 0, 0), body);
        assertTrue(m.getTitle().contains("Tribunal de Penas de la AFA"), m.getTitle());
        assertTrue(m.getPlainTextMessage().contains("el tribunal de disciplina le aplico 15 fechas de suspension a"),
                m.getPlainTextMessage());
        assertFalse(m.getPlainTextMessage().contains("commission"));
    }

    @Test
    void argentineComplaintGoesToTheTribunalNotTheFa() {
        DisciplineBodies body = DisciplineBodies.forCountry("argentina");
        FaCase c = caseOf(1969);
        c.setOffenceDate(LocalDateTime.of(1969, 5, 1, 0, 0));
        Message m = FaCommissions.complaintLetter(new com.rndmodgames.futtoboru.system.SaveGame(), c, new Player(),
                LocalDateTime.of(1969, 5, 1, 0, 0), body);
        assertTrue(m.getTitle().contains("Tribunal de Penas de la AFA"), m.getTitle());
        assertTrue(m.getPlainTextMessage().contains("Tribunal de Penas de la AFA"), m.getPlainTextMessage());
        assertFalse(m.getPlainTextMessage().contains("Football Association"));
        assertFalse(m.getPlainTextMessage().contains("commission"));
        Message eng = FaCommissions.complaintLetter(new com.rndmodgames.futtoboru.system.SaveGame(), caseOf(1889),
                new Player(), LocalDateTime.of(1889, 1, 1, 0, 0), DisciplineBodies.forCountry("england"));
        assertTrue(eng.getPlainTextMessage().contains("Football Association"));
    }

    @Test
    void englandKeepsTheFaCommission() {
        DisciplineBodies none = DisciplineBodies.forCountry("england");
        assertFalse(none.appliesIn(1888));
        assertNull(none.formula("player-suspension"));
        Message m = FaCommissions.findingLetter(caseOf(1889), new Player(), LocalDateTime.of(1889, 1, 10, 0, 0), none);
        assertTrue(m.getPlainTextMessage().contains("commission"), m.getPlainTextMessage());
        assertFalse(m.getPlainTextMessage().contains("Tribunal"));
        assertEquals("Tribunal de Penas de la AFA", DisciplineBodies.forCountry("argentina").name());
    }
}
