package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.PersonBar;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/** TRF-03: bars on a man: in force by date, the old flag's migration, the why line, the SFA checks reading the bars. */
class BarsTests extends BaseTest {

    private static Player man() {
        Player p = new Player();
        p.setPerson(new Person());
        return p;
    }

    @Test
    void aBarStandsFromItsDayUntilItIsLifted() {
        PersonBar b = new PersonBar(PersonBar.KIND_PROFESSIONAL, PersonBar.BODY_SFA, LocalDate.of(1890, 3, 3), null,
                PersonBar.REASON_WENT_SOUTH);
        assertFalse(b.inForce(LocalDate.of(1890, 3, 2)), "not before it was laid");
        assertTrue(b.inForce(LocalDate.of(1890, 3, 3)));
        assertTrue(b.inForce(null), "open: standing");
        b.setUntil(LocalDate.of(1891, 1, 1));
        assertTrue(b.inForce(LocalDate.of(1890, 12, 31)));
        assertFalse(b.inForce(LocalDate.of(1891, 1, 1)), "lifted on its until day");
        assertFalse(b.inForce(null), "lifted: not standing");
        assertTrue(PersonBar.sfa(null).inForce(LocalDate.of(1800, 1, 1)), "an unknown day stands from the start");
    }

    @Test
    void theSfaBarIsReadByDateAndTheRuleOfTheDay() {
        Player p = man();
        assertFalse(Bars.sfaBarred(p));
        Bars.barBySfa(p, LocalDate.of(1890, 3, 3));
        Bars.barBySfa(p, LocalDate.of(1891, 3, 3));
        assertEquals(1, p.getPerson().getBars().size(), "barred once");
        assertTrue(Bars.sfaBarred(p));
        assertFalse(Bars.sfaBarred(p, LocalDate.of(1890, 1, 1)), "not before he went south");
        assertTrue(Bars.sfaBarred(p, LocalDate.of(1890, 6, 1)));
        assertEquals(1, Bars.inForce(p, LocalDate.of(1890, 6, 1)).size());
        assertTrue(Bars.inForce(p, LocalDate.of(1893, 6, 1)).isEmpty(), "the SFA allows professionals from 1893");
        assertTrue(Bars.whyLines(p, LocalDate.of(1893, 6, 1)).isEmpty());
    }

    @Test
    void anOldFlagMigratesToOneSfaBarAndReadsTheSame() {
        Player p = man();
        p.setLegacySfaBanned(true);
        assertTrue(Bars.sfaBarred(p), "the flag counts before the migration");
        assertTrue(Bars.migrate(p));
        assertFalse(p.legacySfaBanned(), "the flag is cleared");
        List<PersonBar> bars = p.getPerson().getBars();
        assertEquals(1, bars.size());
        PersonBar b = bars.get(0);
        assertTrue(b.is(PersonBar.KIND_PROFESSIONAL, PersonBar.BODY_SFA));
        assertNull(b.getFrom(), "an old save never said when");
        assertTrue(Bars.sfaBarred(p) && Bars.sfaBarred(p, LocalDate.of(1889, 1, 1)));
        assertFalse(Bars.migrate(p), "idempotent");
        assertEquals(1, p.getPerson().getBars().size());
        Player clean = man();
        assertFalse(Bars.migrate(clean));
        assertFalse(clean.getPerson().hasBars(), "a man never barred gets no list");
    }

    @Test
    void theWhyLineNamesTheBodyTheDayAndTheReason() {
        LocalDate day = LocalDate.of(1890, 3, 3);
        String since = Bars.whyLine(PersonBar.sfa(day));
        assertTrue(since.contains(LanguageModLoader.getValue("trf03_body_sfa")), since);
        assertTrue(since.contains(GameFormat.longDate(day)), since);
        assertTrue(since.contains(LanguageModLoader.getValue("trf03_reason_went_south")), since);
        assertTrue(since.contains(LanguageModLoader.getValue("trf03_kind_professional_sfa")), since);
        assertFalse(since.contains("trf03_") || since.contains("{"), since);
        String undated = Bars.whyLine(PersonBar.sfa(null));
        assertFalse(undated.contains(GameFormat.longDate(day)) || undated.contains("trf03_"), undated);
        Player p = man();
        p.setLegacySfaBanned(true);
        assertEquals(List.of(undated), Bars.whyLines(p, LocalDate.of(1890, 6, 1)), "an unmigrated flag shows too");
    }

    @Test
    void scottishClubsMayNotEngageABarredMan() {
        Player p = man();
        Bars.barBySfa(p, LocalDate.of(1890, 3, 3));
        assertTrue(Bars.sfaBarred(p, LocalDate.of(1891, 1, 1)) && Registrations.scottishBan(LocalDate.of(1891, 1, 1)));
        assertFalse(Bars.sfaBarred(null));
        Player noPerson = new Player();
        Bars.barBySfa(noPerson, LocalDate.of(1890, 3, 3));
        assertTrue(Bars.sfaBarred(noPerson), "a man without a person keeps the flag's answer");
    }
}
