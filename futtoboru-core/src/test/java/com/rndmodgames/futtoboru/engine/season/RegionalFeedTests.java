package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.rndmodgames.futtoboru.engine.cup.Qualification;

/**
 * ARG67-20: a Torneo Regional group is fed by a regional league's place ({@code LEAGUE_PLACE} with a group stage and
 * the season it reads) beside the named invitations: the league's winner enters its group, the runner-up does not,
 * and an invitation edge places its clubs as before.
 */
class RegionalFeedTests {

    /** the league "lg": 1966 table 7, 8, 9; 1967 table 8, 7, 9 (top first); clubs "club-<n>" */
    private static final class World implements Qualification.Outcomes {
        @Override
        public Long holder(String competition, LocalDate by) {
            return null;
        }

        @Override
        public List<Long> finalists(String competition, LocalDate by) {
            return List.of();
        }

        @Override
        public List<Long> table(String competition, LocalDate by) {
            return List.of();
        }

        @Override
        public List<Long> table(String pyramid, int level, LocalDate by) {
            return List.of();
        }

        @Override
        public List<Long> seasonTable(String competition, String pyramid, int level, int seasonYear) {
            if (!"lg".equals(competition)) {
                return List.of();
            }
            return seasonYear == 1966 ? List.of(7L, 8L, 9L) : List.of(8L, 7L, 9L);
        }

        @Override
        public List<Long> reached(String competition, String stage, LocalDate by) {
            return List.of();
        }

        @Override
        public Set<Long> entrants(String competition) {
            return Set.of();
        }

        @Override
        public Long club(String dataId) {
            return dataId.matches("club-\\d+") ? Long.parseLong(dataId.substring(5)) : null;
        }

        @Override
        public String town(Long club) {
            return null;
        }
    }

    private static Qualification.Rule rule(String season) {
        return Qualification.parse(new JsonReader().parse("{\"to\": \"reg\", \"from\": \"1967\", \"until\": \"1967\","
                + " \"edges\": [ {\"source\": \"INVITATION\", \"stage\": \"GA\", \"clubs\": [\"club-1\", \"club-2\"]},"
                + " {\"source\": \"LEAGUE_PLACE\", \"stage\": \"GB\", \"competition\": \"lg\", \"places\": [1],"
                + " \"season\": \"" + season + "\"},"
                + " {\"source\": \"INVITATION\", \"stage\": \"GB\", \"clubs\": [\"club-3\", \"club-none\"]} ]}"));
    }

    @Test
    void theLeagueWinnerOfTheSeasonReadEntersItsGroupAndTheRunnerUpDoesNot() {
        World w = new World();
        Map<Long, Qualification.Edge> picks = new LinkedHashMap<>();
        Map<String, List<Long>> groups = SplitYear.regionalGroups(rule("previous"), 1967, w::club, w, picks);
        assertEquals(List.of(3L, 7L), groups.get("GB"), "the invitee, then the 1966 champion of the league");
        assertFalse(picks.containsKey(8L), "the 1966 runner-up is not in the draw");
        assertEquals(Qualification.LEAGUE_PLACE, picks.get(7L).source(), "the champion's place is the league edge's");

        Map<Long, Qualification.Edge> current = new LinkedHashMap<>();
        Map<String, List<Long>> now = SplitYear.regionalGroups(rule("current"), 1967, w::club, w, current);
        assertEquals(List.of(3L, 8L), now.get("GB"), "season current reads the 1967 table: its winner enters");
        assertFalse(current.containsKey(7L), "the 1967 runner-up does not");
    }

    @Test
    void anInvitationEdgePlacesItsNamedClubsAsBefore() {
        World w = new World();
        Map<Long, Qualification.Edge> picks = new LinkedHashMap<>();
        Qualification.Rule r = rule("previous");
        Map<String, List<Long>> groups = SplitYear.regionalGroups(r, 1967, w::club, w, picks);
        assertEquals(List.of(1L, 2L), groups.get("GA"), "group A is the invitation's two clubs, in order");
        assertSame(r.edges().get(0), picks.get(1L), "an invitee's pick is its invitation edge");
        assertEquals(List.of("GA", "GB"), List.copyOf(groups.keySet()), "groups in letter order; a club not in the world is left out");
    }
}
