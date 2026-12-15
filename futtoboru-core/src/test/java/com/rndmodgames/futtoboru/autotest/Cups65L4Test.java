package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;

/**
 * FIX-L4-CUPS (REV-ENG65-L4): a 1965-66 career at a Fourth Division club (Lincoln City, seed 1965, instant result, AI
 * background) played to the FA Cup's second round proper (4 December 1965): every FA Cup and League Cup tie dated by
 * then is played (none left without its clubs), no club drops out of a draw, Lincoln plays a League Cup tie, and the
 * Charity Shield's letter goes to its two clubs only. {@code -Dl4.ecs=true} plays it on the ECS engine, as the review
 * did (a qualifying tie in its third replay on 19 October left the first round proper undrawn on its day). ~15 min.
 */
@Tag("long")
class Cups65L4Test extends BaseTest {

    static final LocalDate LAST = LocalDate.of(1965, 12, 6);
    static Career1965 run;

    @BeforeAll
    static void play() {
        run = Career1965.start("1965-66", "england", "lincoln-city", List.of("england", "scotland"),
                Boolean.getBoolean("l4.ecs"));
        run.playTo(LAST);
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    private static Map<Long, Match> cupMatches(String competitionDataId) {
        List<Long> editions = new ArrayList<>();
        for (Competition c : run.game.getAllCups()) {
            if (competitionDataId.equals(c.getDataId())) {
                for (CompetitionEdition e : c.getEditions()) {
                    editions.add(e.getId());
                }
            }
        }
        Map<Long, Match> out = new LinkedHashMap<>();
        for (Club c : run.game.getAllClubs()) {
            for (List<Match> list : List.of(c.getScheduledMatches(), c.getPlayedMatches())) {
                for (Match m : list) {
                    if (m != null && m.getCompetitionEditionId() != null && editions.contains(m.getCompetitionEditionId())) {
                        out.put(m.getId(), m);
                    }
                }
            }
        }
        return out;
    }

    private static String describe(Match m) {
        return m.getBracketPath() + " R" + m.getRound() + " " + m.getMatchDateTime() + " " + m.getHomeClubId() + "-"
                + m.getAwayClubId() + " played " + m.getIsPlayed();
    }

    @Test
    void theRunHasNoProblem() {
        assertTrue(run.problems.isEmpty(), run.problems.toString());
    }

    /**
     * True when {@code m} waits for the winner of a tie of the round before that is still being replayed (drawn as "the
     * winner of" it: the round went ahead on its day; its replay is ahead, so nothing is lost).
     */
    private static boolean waitsOnAReplay(Map<Long, Match> cup, Match m) {
        for (Long parent : new Long[] { m.getHomeClubId() == null ? m.getParentMatch1Id() : null,
                m.getAwayClubId() == null ? m.getParentMatch2Id() : null }) {
            Match tie = parent != null ? cup.get(parent) : null;
            if (tie == null || tie.getBracketPath() == null) {
                continue;
            }
            for (Match r : cup.values()) {
                if (r.getBracketPath() != null && r.getBracketPath().startsWith(tie.getBracketPath() + "R")
                        && !Boolean.TRUE.equals(r.getIsPlayed()) && r.getMatchDateTime() != null
                        && !r.getMatchDateTime().toLocalDate().isBefore(run.today())) {
                    return true;
                }
            }
        }
        return false;
    }

    @Test
    void everyCupTieDatedByTheSecondRoundIsPlayed() {
        List<String> open = new ArrayList<>();
        for (String cup : List.of("fa-cup", "football-league-cup")) {
            Map<Long, Match> matches = cupMatches(cup);
            for (Match m : matches.values()) {
                if (m.getMatchDateTime() != null && m.getMatchDateTime().toLocalDate().isBefore(LAST)
                        && !Boolean.TRUE.equals(m.getIsPlayed()) && !waitsOnAReplay(matches, m)) {
                    open.add(cup + " " + describe(m));
                }
            }
        }
        assertEquals(List.of(), open);
    }

    @Test
    void noClubIsLostFromTheFaCupDraws() {
        Map<Integer, Integer> played = new java.util.TreeMap<>();
        Map<Long, Match> faCup = cupMatches("fa-cup");
        for (Match m : faCup.values()) {
            if (m.getRound() != null && !com.rndmodgames.futtoboru.engine.cup.CupBracketManager.isFollowUp(m)
                    && m.getRound() <= 6 && (Boolean.TRUE.equals(m.getIsPlayed()) || waitsOnAReplay(faCup, m))) {
                played.merge(m.getRound(), 1, Integer::sum);
            }
        }
        // 64 in Q1, 32 come in at Q2, Q3 and Q4; 80 clubs in round 1 proper, 40 in round 2 proper (played, or
        // waiting for a replay of the round before still to come)
        assertEquals(Map.of(1, 32, 2, 32, 3, 32, 4, 32, 5, 40, 6, 20), played);
    }

    @Test
    void lincolnPlaysTheLeagueCupAndTheFaCupFirstRound() {
        Club lincoln = run.game.getCurrentClub();
        int lc = 0;
        int fa = 0;
        Map<Long, Match> leagueCup = cupMatches("football-league-cup");
        Map<Long, Match> faCup = cupMatches("fa-cup");
        for (Match m : lincoln.getPlayedMatches()) {
            lc += leagueCup.containsKey(m.getId()) ? 1 : 0;
            fa += faCup.containsKey(m.getId()) && m.getRound() != null ? 1 : 0;
        }
        assertTrue(lc >= 1, "Lincoln City played no League Cup tie");
        assertTrue(fa >= 1, "Lincoln City played no FA Cup tie");
    }

    @Test
    void theCharityShieldLetterGoesOnlyToItsClubs() {
        for (Message m : run.game.getAllMessages()) {
            if (m != null && m.getTitle() != null && m.getTitle().contains("Charity Shield")) {
                assertTrue(!m.getTitle().startsWith("Cup entry"), "a Fourth Division club got: " + m.getTitle());
            }
        }
    }
}
