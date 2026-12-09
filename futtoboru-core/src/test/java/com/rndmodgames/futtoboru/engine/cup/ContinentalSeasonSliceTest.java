package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder;
import com.rndmodgames.futtoboru.engine.simulation.MatchSimulator;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;

/**
 * CONT-09 season slice (headless): a 1965 game from 1 July 1965 to the end of May 1966, a day at a time as the day loop
 * does it: the {@code continental.cups} step, then every match of the day played by the instant result and recorded
 * ({@link MatchResultRecorder}, whose cup path hands continental ties to {@link ContinentalCups}). Round one of both
 * UEFA cups (the semi-finals, three entrants each) is played over two legs, the final is drawn into its reserved
 * Wednesday and won (a level European Cup tie goes to a May play-off first). Slow for the headless application's
 * start; the fast unit equivalent is {@link ContinentalCupsTests}.
 */
@Tag("slow")
class ContinentalSeasonSliceTest extends BaseTest {

    private EngineTestWorld world;
    private ContinentalCompetitions data;

    @BeforeEach
    void setUp() throws Exception {
        world = new EngineTestWorld(application, 0);
        ContinentalCupsTests.world(world.game, ContinentalCupsTests.OPENS);
        data = ContinentalCupsTests.data();
        ContinentalCups.testData = data;
        Qualification.testRules(ContinentalCupsTests.resource("/gamedata/core/qualification.json"));
    }

    @AfterEach
    void clear() {
        ContinentalCups.testData = null;
        Qualification.testRules(null);
    }

    @Test
    void aSeasonPlaysRoundOneOverTwoLegsAndThenTheFinal() {
        SaveGame game = world.game;
        MatchResultRecorder recorder = new MatchResultRecorder(application, world.engine.getMessageManager());
        MatchSimulator simulator = new MatchSimulator(application, RandomSource.seeded(1965),
                MatchEngines.instantFor(game));
        int played = 0;
        Map<String, Integer> legsByApril = new LinkedHashMap<>();
        for (LocalDate day = ContinentalCupsTests.OPENS; !day.isAfter(LocalDate.of(1966, 5, 31)); day = day.plusDays(1)) {
            game.setGameDate(day.atTime(12, 0));
            ContinentalCups.daily(game, day, Futtoboru.randomOf(application));
            for (Match m : today(game, day)) {
                assertTrue(recorder.play(m, simulator), "played: " + m.getBracketPath());
                played++;
            }
            if (day.equals(LocalDate.of(1966, 4, 27))) { // the European Cup's second-leg Wednesday
                for (String id : List.of("european-cup", "cup-winners-cup")) {
                    CompetitionEdition e = ContinentalCups.edition(game, id, "1965-66");
                    legsByApril.put(id, (int) ContinentalCups.matches(game, e).stream()
                            .filter(m -> m.getRound() == 4 && Boolean.TRUE.equals(m.getIsPlayed())).count());
                }
            }
        }
        for (String id : List.of("european-cup", "cup-winners-cup")) {
            CompetitionEdition e = ContinentalCups.edition(game, id, "1965-66");
            assertNotNull(e, id + " made at season start");
            List<Match> matches = ContinentalCups.matches(game, e);
            List<Match> roundOne = new ArrayList<>();
            for (Match m : matches) {
                assertTrue(Boolean.TRUE.equals(m.getIsPlayed()), id + " " + m.getBracketPath() + " played");
                if (m.getRound() == 4) {
                    roundOne.add(m);
                }
            }
            assertTrue(roundOne.size() >= 2, id + ": two legs (and a play-off if level)");
            assertEquals(2, legsByApril.get(id), id + ": both legs of round one played in their April weeks");
            Match fin = matches.stream().filter(m -> m.getRound() == 5 && !CupBracketManager.isFollowUp(m))
                    .findFirst().orElse(null);
            assertNotNull(fin, id + ": the final");
            assertTrue(fin.getMatchDateTime().toLocalDate().isAfter(LocalDate.of(1966, 5, 1)), "a May final");
            assertNotNull(e.getChampionsId(), id + " won");
            assertTrue(e.getParticipantClubsIds().contains(e.getChampionsId()));
            Club champion = game.getClubById(e.getChampionsId());
            assertTrue(champion.getPlayedMatches().contains(fin) || champion.getPlayedMatches().stream()
                    .anyMatch(m -> m.getRound() == 5), "the champion played the final");
        }
        assertTrue(played >= 6, "two-legged semi-finals and two finals: " + played);
    }

    /** The day's unplayed matches, every club's, once each. */
    private static List<Match> today(SaveGame game, LocalDate day) {
        Map<Long, Match> out = new LinkedHashMap<>();
        for (Club c : game.getAllClubs()) {
            for (Match m : new ArrayList<>(c.getScheduledMatches())) {
                if (m != null && !Boolean.TRUE.equals(m.getIsPlayed()) && m.getMatchDateTime() != null
                        && m.getMatchDateTime().toLocalDate().equals(day)) {
                    out.putIfAbsent(m.getId(), m);
                }
            }
        }
        return new ArrayList<>(out.values());
    }
}
