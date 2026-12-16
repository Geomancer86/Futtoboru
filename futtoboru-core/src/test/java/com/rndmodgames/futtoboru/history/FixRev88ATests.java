package com.rndmodgames.futtoboru.history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.training.AwayVenues;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.tables.main.HomeDashboard;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewData;

/** FIX-REV88-A: club history, training-trip examples and the pre-season place line follow the game date. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class FixRev88ATests {

    private static GameData DATA = GameData.loadDefault();

    @Test
    void historyOfPrestonShowsNoFutureInApril1888() {
        HistoryFacts facts = new HistoryFacts(DATA, "en");
        HistoryFacts.ClubHistory april = facts.club("preston-north-end", LocalDate.of(1888, 4, 20));
        String all = String.join(" ", april.history);
        assertFalse(all.contains("did not lose a match"), all);
        assertFalse(april.history.isEmpty());
        assertTrue(april.seasons.isEmpty());
        assertTrue(april.nicknames.stream().noneMatch(n -> n.getName().equals("The Invincibles")));
        HistoryFacts.ClubHistory later = facts.club("preston-north-end", LocalDate.of(1889, 7, 1));
        assertTrue(String.join(" ", later.history).contains("did not lose a match"));
        assertTrue(later.seasons.containsKey("1888-89"));
        assertTrue(later.nicknames.stream().anyMatch(n -> n.getName().equals("The Invincibles")));
        assertEquals(LocalDate.of(1889, 6, 30), HistoryFacts.seasonEnd("1888-89"));
    }

    @Test
    void everyCoreClubParagraphHasADate() {
        for (String id : new String[] { "preston-north-end", "everton", "accrington", "stoke", "burnley" }) {
            var club = DATA.get(GameData.CLUB, id);
            var t = DATA.historyText(GameData.CLUB, club.id(), "en");
            if (t == null) {
                continue;
            }
            for (int i = 0; i < t.getHistory().size(); i++) {
                assertTrue(t.historyFrom(i) != null, club.id() + " paragraph " + i + " has no date");
            }
            assertTrue(new HistoryFacts(DATA, "en").club(club.id(), LocalDate.of(1888, 4, 20)).history.size()
                    <= t.getHistory().size());
        }
    }

    @Test
    void trainingExampleCitesOnlyPrecedentsBeforeTheGameYear() {
        TrainingRules.Week seaside = new TrainingRules.Week("seaside", "Liverpool at St Anne's, 1899", 6, List.of(),
                "normal", 0, 0, 0);
        assertEquals("k_plain", AwayVenues.exampleKey(seaside, 1888, "k"));
        assertEquals("k", AwayVenues.exampleKey(seaside, 1899, "k"));
        assertEquals("k", AwayVenues.exampleKey(seaside, 1965, "k"));
    }

    @Test
    void preSeasonPlaceIsNotATableRank() {
        assertEquals("preview_place_unplayed",
                MatchPreviewData.placeKey(new HomeDashboard.LeaguePosition("Football League", 9, 12, 0, 0)));
        assertEquals("preview_place",
                MatchPreviewData.placeKey(new HomeDashboard.LeaguePosition("Football League", 9, 12, 3, 2)));
        assertEquals("preview_place_none", MatchPreviewData.placeKey(null));
    }
}
