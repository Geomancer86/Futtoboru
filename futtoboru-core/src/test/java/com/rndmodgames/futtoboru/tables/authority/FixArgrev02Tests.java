package com.rndmodgames.futtoboru.tables.authority;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.era.RulesOfGame;
import com.rndmodgames.futtoboru.history.HistoryEntry;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.tables.history.HistoryScreenTable;

/** FIX-ARGREV-02: an Argentine career's rule book, body text and History default (D85). */
@Tag("slow")
class FixArgrev02Tests extends BaseTest {

    private static final Set<String> ENGLISH = Set.of("press-1874-widdowson-shin-pads", "press-1889-brodie-goal-nets",
            "league-1892-second-division", "league-1891-fourteen-clubs");

    @Test
    void theArgentineRuleBookHoldsNoEnglishFaOrLeagueEvents() {
        int seen = 0;
        for (EraProfile.Event e : EraRules.profile().events()) {
            if (ENGLISH.contains(e.id())) {
                seen++;
                assertFalse(RulesOfGame.appliesTo(e, "argentina"), e.id());
                assertTrue(RulesOfGame.appliesTo(e, "england"), e.id());
            }
            if (e.id().equals("ifab-1891-penalty-kick")) {
                assertTrue(RulesOfGame.appliesTo(e, "argentina"), "the Board's laws are global");
            }
        }
        assertTrue(seen == ENGLISH.size(), "all four English events found");
    }

    @Test
    void theArgentineBodyIsNotAnAmateurLeagueIn1965() {
        String role1893 = AuthorityScreenTable.bodyText(AuthorityScreenTable.ROLE_KEY, "aafl", LocalDate.of(1893, 6, 1));
        String role1965 = AuthorityScreenTable.bodyText(AuthorityScreenTable.ROLE_KEY, "aafl", LocalDate.of(1965, 3, 1));
        assertTrue(role1893.contains("strictly amateur"), role1893);
        assertFalse(role1965.contains("amateur"), role1965);
        String name1965 = AuthorityScreenTable.bodyText(AuthorityScreenTable.BODY_KEY, "aafl", LocalDate.of(1965, 3, 1));
        assertTrue(name1965.startsWith("Asociaci"), name1965);
    }

    @Test
    void historyOpensOnTheCareerCountrysSeasonOrNothing() {
        HistoryEntry eng = entry("1925-26", 1925, "england");
        HistoryEntry arg = entry("1964", 1964, "argentina");
        assertSame(arg, HistoryScreenTable.defaultSelection(List.of(eng, arg), "argentina"));
        assertNull(HistoryScreenTable.defaultSelection(List.of(eng), "argentina"));
        assertSame(eng, HistoryScreenTable.defaultSelection(List.of(eng, arg), null));
    }

    private static HistoryEntry entry(String season, int year, String country) {
        List<HistoryEntry.TableRow> table = List.of(new HistoryEntry.TableRow(1, "X", 1, 1, 0, 0, 1, 0, 2));
        return new HistoryEntry(season, year, "League", false, HistoryEntry.Source.PLAYED, "X", "Y", table, List.of(),
                country, country, 1);
    }
}
