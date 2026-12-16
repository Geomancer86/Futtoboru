package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.cup.CupGroupStage;
import com.rndmodgames.futtoboru.engine.cup.CupStructure;
import com.rndmodgames.futtoboru.engine.cup.TieRules;
import com.rndmodgames.futtoboru.engine.random.SplittableRandomSource;
import com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder;

/**
 * SLC-65 (C2-12b): a cup's groups stage in a career, on the 1965-66 Scottish League Cup's structure (37 clubs): the
 * sections drawn the same for the same seed, every section match a fixture of both clubs on a group day, a recorded
 * match moving its section's table (a draw is never replayed), the section winners going on.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class CupGroupStageTests extends BaseTest {

    static final List<LocalDate> DAYS = List.of(LocalDate.of(1965, 8, 14), LocalDate.of(1965, 8, 18),
            LocalDate.of(1965, 8, 21), LocalDate.of(1965, 8, 28), LocalDate.of(1965, 9, 1), LocalDate.of(1965, 9, 4));

    /** A world of 37 clubs with an SLC edition opened in July 1965 on the dated tie rules. */
    static final class Slc {
        final EngineTestWorld world;
        final Competition cup = new Competition();
        final CompetitionEdition edition = new CompetitionEdition();
        final CupStructure.Stage stage;
        final List<Match> matches;

        Slc(long seed) {
            world = new EngineTestWorld(application, 37);
            world.game.setTieRules(TieRules.DATED);
            world.game.setGameDate(LocalDateTime.of(1965, 8, 2, 12, 0));
            cup.setId(world.game.getIdAllocator().nextId());
            cup.setDataId("scottish-league-cup");
            cup.setName("Scottish League Cup");
            cup.setCompetitionType(Competition.COMPETITION_CUP);
            edition.setId(world.game.getIdAllocator().nextId());
            edition.setName("1965-66 Scottish League Cup");
            edition.setStartDate(LocalDateTime.of(1965, 7, 26, 12, 0));
            edition.setEndDate(LocalDateTime.of(1966, 6, 30, 12, 0)); // the 1888 database has no 1965 Scottish calendar: rounds on the default one
            for (Club c : world.clubs) {
                edition.getParticipantClubsIds().add(c.getId());
            }
            cup.getEditions().add(edition);
            world.game.getAllCups().add(cup);
            stage = CupGroupStage.stageOf(world.game, cup, edition);
            matches = CupGroupStage.drawSections(world.game, cup, edition, stage, DAYS,
                    new SplittableRandomSource(seed));
        }

        /** Club index (0..36) of a club id: the world's ids differ between worlds, the indexes do not. */
        int index(Long id) {
            for (int i = 0; i < world.clubs.size(); i++) {
                if (world.clubs.get(i).getId().equals(id)) {
                    return i;
                }
            }
            return -1;
        }

        List<List<Integer>> sectionsByIndex() {
            List<List<Integer>> out = new ArrayList<>();
            for (CupSection s : edition.getSections()) {
                List<Integer> l = new ArrayList<>();
                for (Long id : s.getClubIds()) {
                    l.add(index(id));
                }
                out.add(l);
            }
            return out;
        }
    }

    @Test
    void theStageIsReadForTheDataEditionAndALegacySaveHasNone() {
        Slc slc = new Slc(7L);
        assertTrue(slc.stage != null && slc.stage.groups());
        assertEquals("QF", slc.stage.then());
        slc.world.game.setTieRules(null);
        assertNull(CupGroupStage.stageOf(slc.world.game, slc.cup, slc.edition), "a legacy save plays no groups");
    }

    @Test
    void theSectionsAreDrawnTheSameForTheSameSeed() {
        Slc a = new Slc(1965L);
        Slc b = new Slc(1965L);
        assertEquals(9, a.edition.getSections().size());
        assertEquals(a.sectionsByIndex(), b.sectionsByIndex());
        int fives = 0;
        for (CupSection s : a.edition.getSections()) {
            fives += s.getClubIds().size() == 5 ? 1 : 0;
            assertEquals(s.getClubIds().size() == 5 ? 1 : 2, s.getLegs());
        }
        assertEquals(1, fives, "eight sections of four and one of five");
        assertEquals(8 * 12 + 10, a.matches.size(), "four-club sections home and away, the five-club one once");
        // drawing again changes nothing
        assertTrue(CupGroupStage.drawSections(a.world.game, a.cup, a.edition, a.stage, DAYS,
                new SplittableRandomSource(2L)).isEmpty());
    }

    @Test
    void everySectionMatchIsAFixtureOfBothClubsOnAGroupDay() {
        Slc slc = new Slc(11L);
        for (Match m : slc.matches) {
            assertTrue(CupGroupStage.isSectionMatch(m), m.getBracketPath());
            assertTrue(DAYS.contains(m.getMatchDateTime().toLocalDate()), "on a group day: " + m.getMatchDateTime());
            assertTrue(slc.world.game.getClubById(m.getHomeClubId()).getScheduledMatches().contains(m));
            assertTrue(slc.world.game.getClubById(m.getAwayClubId()).getScheduledMatches().contains(m));
        }
        // no club plays twice on a day
        for (Club c : slc.world.clubs) {
            List<LocalDate> days = new ArrayList<>();
            for (Match m : c.getScheduledMatches()) {
                LocalDate d = m.getMatchDateTime().toLocalDate();
                assertFalse(days.contains(d), c.getName() + " twice on " + d);
                days.add(d);
            }
        }
    }

    @Test
    void recordedMatchesRankTheTablesAndTheWinnersGoOn() {
        Slc slc = new Slc(23L);
        MatchResultRecorder recorder = new MatchResultRecorder(application, slc.world.engine.getMessageManager());
        assertFalse(CupGroupStage.complete(slc.edition));
        // the club drawn first in each section wins every match; the others draw 1-1 (never replayed)
        List<Long> firsts = new ArrayList<>();
        for (CupSection s : slc.edition.getSections()) {
            firsts.add(s.getClubIds().get(0));
        }
        int scheduledBefore = 0;
        for (Club c : slc.world.clubs) {
            scheduledBefore += c.getScheduledMatches().size();
        }
        for (Match m : slc.matches) {
            if (firsts.contains(m.getHomeClubId())) {
                EngineTestWorld.score(m, 3, 0);
            } else if (firsts.contains(m.getAwayClubId())) {
                EngineTestWorld.score(m, 0, 2);
            } else {
                EngineTestWorld.score(m, 1, 1);
            }
            recorder.record(m);
        }
        int left = 0;
        int played = 0;
        for (Club c : slc.world.clubs) {
            left += c.getScheduledMatches().size();
            played += c.getPlayedMatches().size();
        }
        assertEquals(0, left, "no replay or bracket tie came out of a section match");
        assertEquals(scheduledBefore, played);
        assertTrue(CupGroupStage.complete(slc.edition));
        for (CupSection s : slc.edition.getSections()) {
            assertEquals(s.getClubIds().get(0), s.getRows().get(0).getClubId(), "the winner tops section " + s.getNumber());
            int games = s.getLegs() * (s.getClubIds().size() - 1);
            assertEquals(games, s.getRows().get(0).getPlayed().intValue());
            assertEquals(2 * games, s.getRows().get(0).getPoints().intValue(), "two points a win");
        }
        assertEquals(firsts, CupGroupStage.qualifiers(slc.edition), "the nine winners, section order");
        assertNull(slc.edition.getChampionsId());
    }

    @Test
    void theSectionWinnersPlayTheKnockoutToAWinner() {
        Slc slc = new Slc(31L);
        MatchResultRecorder recorder = new MatchResultRecorder(application, slc.world.engine.getMessageManager());
        for (Match m : slc.matches) {
            EngineTestWorld.score(m, 2, 1);
            recorder.record(m);
        }
        List<Long> winners = CupGroupStage.qualifiers(slc.edition);
        assertEquals(9, winners.size());
        slc.world.game.setGameDate(LocalDateTime.of(1965, 9, 5, 9, 0));
        slc.world.authorityManager.checkAndScheduleCupDraws();
        List<Match> knockout = new ArrayList<>();
        for (int guard = 0; guard < 2000 && slc.edition.getChampionsId() == null; guard++) {
            Match next = null;
            for (Club c : slc.world.clubs) {
                for (Match m : c.getScheduledMatches()) {
                    if (slc.edition.getId().equals(m.getCompetitionEditionId()) && m.getHomeClubId() != null
                            && m.getAwayClubId() != null && !Boolean.TRUE.equals(m.getIsPlayed())
                            && !m.getMatchDateTime().isAfter(slc.world.game.getGameDate().plusDays(1))
                            && (next == null || m.getMatchDateTime().isBefore(next.getMatchDateTime()))) {
                        next = m;
                    }
                }
            }
            if (next == null) {
                slc.world.game.setGameDate(slc.world.game.getGameDate().plusDays(1));
                slc.world.authorityManager.checkAndScheduleCupDraws();
                slc.world.authorityManager.checkCupOpenDraws();
                continue;
            }
            assertFalse(CupGroupStage.isSectionMatch(next), "the sections are over");
            assertTrue(winners.contains(next.getHomeClubId()) && winners.contains(next.getAwayClubId()),
                    "only section winners in the knockout: " + next.getBracketPath());
            EngineTestWorld.score(next, next.getBracketPath().endsWith("L2") ? 1 : 2, 1); // the first leg decides
            recorder.record(next);
            knockout.add(next);
        }
        assertTrue(winners.contains(slc.edition.getChampionsId()), "the cup has a winner from the sections");
        int firstRound = 0;
        int maxRound = 0;
        for (Match m : knockout) {
            firstRound += m.getRound() != null && m.getRound() == 1 ? 1 : 0;
            maxRound = Math.max(maxRound, m.getRound() != null ? m.getRound() : 0);
        }
        assertEquals(4, maxRound, "supplementary round, quarter-finals, semi-finals, final");
        assertEquals(2, firstRound, "one supplementary tie over two legs");
    }

    @Test
    void recordingAMatchTwiceCountsItOnce() {
        Slc slc = new Slc(5L);
        Match m = slc.matches.get(0);
        EngineTestWorld.score(m, 2, 1);
        CupGroupStage.record(slc.world.game, slc.cup, slc.edition, m);
        CupGroupStage.record(slc.world.game, slc.cup, slc.edition, m);
        CupSection s = CupGroupStage.sectionOf(slc.edition, m.getHomeClubId());
        assertEquals(m.getHomeClubId(), s.getRows().get(0).getClubId());
        assertEquals(1, s.getRows().get(0).getPlayed().intValue());
        assertEquals(2, s.getRows().get(0).getPoints().intValue());
    }
}
