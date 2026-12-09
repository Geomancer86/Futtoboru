package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;

/**
 * CONT-11: the whole 1965-66 European Cup and Cup Winners' Cup run for every club: the field filled to its first round
 * by placeholder country entrants, ties between two foreign entrants settled in the background by the seeded result
 * model, ties with a British club left to the instant result (played here as the day loop's recorder would hand them
 * to {@link ContinentalCups#afterMatch}), and the paper's "Abroad" lines.
 */
class ContinentalBackgroundTests {

    static final LocalDate END = LocalDate.of(1966, 7, 1);

    /** The en_uk wording of the keys the lines use. */
    static final Function<String, String> TEXT = Map.of("paper_abroad_cont_row", "- {0}, {1}: {2} {3}-{4} {5}",
            "paper_abroad_cont_champions", "- {0} win the {1}.", "cont_round_final", "final",
            "cont_round_semi-final", "semi-final")::get;

    private ContinentalCompetitions data;

    @BeforeEach
    void setUp() throws Exception {
        data = ContinentalCupsTests.fullData();
        Qualification.testRules(ContinentalCupsTests.resource("/gamedata/core/qualification.json"));
    }

    @AfterEach
    void clear() {
        Qualification.testRules(null);
    }

    // --- the model ------------------------------------------------------------------------------------------------

    @Test
    void theSeededResultModelIsDeterministicAndFavoursTheStronger() {
        for (long seed = 0; seed < 20; seed++) {
            int[] a = ContinentalBackground.score(1650, 1450, false, RandomSource.seeded(seed).fork("cont:ai:1"));
            int[] b = ContinentalBackground.score(1650, 1450, false, RandomSource.seeded(seed).fork("cont:ai:1"));
            assertEquals(a[0], b[0]);
            assertEquals(a[1], b[1]);
        }
        int strong = 0;
        int weak = 0;
        for (long seed = 0; seed < 400; seed++) {
            int[] g = ContinentalBackground.score(1650, 1450, true, RandomSource.seeded(seed));
            strong += g[0];
            weak += g[1];
        }
        assertTrue(strong > weak * 1.5, "the stronger side scores more: " + strong + " v " + weak);
    }

    @Test
    void theFieldFillsToRoundOneWithPlaceholderEntrantsWithoutSquads() {
        SaveGame game = ContinentalCupsTests.world(new SaveGame(), ContinentalCupsTests.OPENS);
        ContinentalCups.daily(game, ContinentalCupsTests.OPENS, RandomSource.seeded(4), data, null);
        ContinentalCompetitions.Competition c = data.get("european-cup");
        CompetitionEdition ec = ContinentalCups.edition(game, "european-cup", "1965-66");
        int slots = c.field(1965).slots().size();
        assertEquals(3 + slots, ec.getParticipantClubsIds().size(), "the graph's three, then one entrant per slot");
        assertEquals(1, ec.getDrawnRounds(), "31 entrants: the edition starts in its first (preliminary) round");
        assertEquals(32 - ec.getParticipantClubsIds().size(), ec.getExemptClubsIds().size(), "the byes fill 32");
        Club spain = ContinentalCupsTests.club(game, ContinentalCups.slotId("european-cup", "spain"));
        assertNotNull(spain);
        assertEquals("Champions of Spain", spain.getName());
        assertEquals(1680.0, ContinentalBackground.rating(c, "1965-66", spain), 1e-6, "the slot's rating");
        assertFalse(ContinentalBackground.held(game, spain));
        assertTrue(ContinentalBackground.held(game, ContinentalCupsTests.club(game, "kilmarnock")));
        CompetitionEdition cwc = ContinentalCups.edition(game, "cup-winners-cup", "1965-66");
        assertEquals("Cup winners of Spain",
                game.getClubById(cwc.getParticipantClubsIds().get(3)).getName(), "the CWC's own placeholders");
        for (Match m : ContinentalCups.matches(game, ec)) {
            Club home = game.getClubById(m.getHomeClubId());
            Club away = game.getClubById(m.getAwayClubId());
            boolean withWorld = ContinentalBackground.held(game, home) || ContinentalBackground.held(game, away);
            assertEquals(withWorld, !home.getPlayers().isEmpty() && !away.getPlayers().isEmpty(),
                    m.getBracketPath() + ": squads only where the instant result plays");
        }
    }

    // --- the whole bracket ----------------------------------------------------------------------------------------

    @Test
    void theWholeBracketCompletesToAWinnerWithBritishTiesLeftToTheInstantResult() {
        Season s = season(21);
        for (String id : List.of("european-cup", "cup-winners-cup")) {
            CompetitionEdition e = ContinentalCups.edition(s.game, id, "1965-66");
            assertNotNull(e.getChampionsId(), id + " won");
            assertNotNull(e.getRunnersUpId(), id + " runner-up");
            for (Match m : ContinentalCups.matches(s.game, e)) {
                assertTrue(Boolean.TRUE.equals(m.getIsPlayed()), id + " " + m.getBracketPath() + " played");
            }
        }
        assertTrue(s.byInstant > 0, "British ties played by the instant result path");
        assertTrue(s.background > 30, "foreign ties settled in the background: " + s.background);
        assertTrue(s.heldDueUnplayed, "no British tie was ever settled in the background");
    }

    @Test
    void theSameSeedRunsTheSameBracket() {
        Season a = season(33);
        Season b = season(33);
        assertEquals(a.results, b.results);
        for (String id : List.of("european-cup", "cup-winners-cup")) {
            assertEquals(nameOf(a.game, ContinentalCups.edition(a.game, id, "1965-66").getChampionsId()),
                    nameOf(b.game, ContinentalCups.edition(b.game, id, "1965-66").getChampionsId()));
        }
    }

    @Test
    void notableForeignResultsReachTheAbroadColumn() {
        Season s = season(21);
        List<String> lines = new ArrayList<>();
        for (LocalDate monday = ContinentalCupsTests.OPENS; monday.isBefore(END); monday = monday.plusWeeks(1)) {
            lines.addAll(ContinentalBackground.weekLines(s.game, monday, monday.plusWeeks(1), TEXT, data));
        }
        assertFalse(lines.isEmpty(), "a season of foreign ties prints something abroad");
        for (String line : lines) {
            assertTrue(line.startsWith("- "), line);
            assertFalse(line.contains("{"), "filled: " + line);
            assertTrue(line.contains("European Champion Clubs' Cup") || line.contains("Cup Winners' Cup"), line);
        }
        assertTrue(ContinentalBackground.weekLines(s.game, LocalDate.of(1965, 7, 1), LocalDate.of(1965, 7, 8), TEXT,
                data).isEmpty(), "nothing played in the first week of July");
        assertTrue(ContinentalBackground.weekLines(new SaveGame(), ContinentalCupsTests.OPENS, END, TEXT).isEmpty(),
                "no continental cup in the save: nothing, no database read");
    }

    // --- helpers --------------------------------------------------------------------------------------------------

    /** One season run day by day as the day loop does it. */
    static final class Season {
        SaveGame game;
        int byInstant;
        int background;
        boolean heldDueUnplayed = true;
        List<String> results = new ArrayList<>();
    }

    private Season season(long seed) {
        Season s = new Season();
        s.game = ContinentalCupsTests.world(new SaveGame(), ContinentalCupsTests.OPENS);
        RandomSource random = RandomSource.seeded(seed);
        Set<Long> seen = new HashSet<>();
        for (LocalDate day = ContinentalCupsTests.OPENS; day.isBefore(END); day = day.plusDays(1)) {
            s.game.setGameDate(day.atTime(12, 0));
            ContinentalCups.daily(s.game, day, random, data, null);
            for (String id : List.of("european-cup", "cup-winners-cup")) {
                CompetitionEdition e = ContinentalCups.edition(s.game, id, "1965-66");
                for (Match m : ContinentalCups.matches(s.game, e)) {
                    if (Boolean.TRUE.equals(m.getIsPlayed()) && seen.add(m.getId())) {
                        s.heldDueUnplayed &= ContinentalBackground.background(s.game, m); // settled: foreign only
                        s.background++;
                        s.results.add(m.getBracketPath() + " " + m.getHomeGoals() + "-" + m.getAwayGoals());
                    }
                }
                // the day's British ties are still to play: the instant result's turn (here a seeded stand-in)
                for (Match m : ContinentalCups.matches(s.game, e)) {
                    if (!Boolean.TRUE.equals(m.getIsPlayed()) && m.getMatchDateTime() != null
                            && !m.getMatchDateTime().toLocalDate().isAfter(day)) {
                        if (ContinentalBackground.background(s.game, m)) {
                            s.heldDueUnplayed = false; // a due foreign tie the settle step missed
                            continue;
                        }
                        RandomSource r = random.fork("test-instant:" + m.getId());
                        m.setHomeGoals(r.nextInt(4));
                        m.setAwayGoals(r.nextInt(4));
                        m.setIsPlayed(true);
                        seen.add(m.getId());
                        s.byInstant++;
                        s.results.add(m.getBracketPath() + " " + m.getHomeGoals() + "-" + m.getAwayGoals() + " (world)");
                        ContinentalCups.afterMatch(s.game, m, random, data);
                    }
                }
            }
        }
        return s;
    }

    private static String nameOf(SaveGame game, Long id) {
        return game.getClubById(id).getName();
    }
}
