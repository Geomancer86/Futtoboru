package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.cup.CupBracketManager;
import com.rndmodgames.futtoboru.engine.messages.WeeklyPaper;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * FA-QUAL65 (D78): a 1965-66 career (Liverpool) runs the FA Cup's qualifying rounds Q1-Q4 in the background on their
 * sourced days (C2-18R: 4 Sep, 18 Sep, 2 Oct, 16 Oct 1965), 32 ties each, from the pack's generated non-League field and
 * its staged non-League clubs (at Q4); the 32 who come through join the 48 Third and Fourth Division clubs in round 1
 * proper (13 Nov), the 44 First and Second Division clubs enter at round 3 (22 Jan). The paper prints a line per round.
 * Day by day through the scripts and the authority's own cup checks; every result is given here (home side by one), never
 * read from the real results (D17).
 */
@Tag("slow") // a 1965-66 career day by day from 1 April to January (~10 s)
class FaCupQualifying1965Tests extends BaseTest {

    private static final long SEED = 1965L;
    private static final List<LocalDate> QUALIFYING = List.of(LocalDate.of(1965, 9, 4), LocalDate.of(1965, 9, 18),
            LocalDate.of(1965, 10, 2), LocalDate.of(1965, 10, 16));

    static SaveGame game;
    static Competition fa;
    static CompetitionEdition edition;
    static final Map<Integer, List<Match>> byRound = new TreeMap<>();
    static final Map<Integer, Set<LocalDate>> daysByRound = new TreeMap<>();
    static LocalDate opened;

    @BeforeAll
    static void play() {
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, "1965-66");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId("1965-66");
        Country england = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(england);
        List<Country> selected = new ArrayList<>(List.of(england, db.getCountryByDataId("scotland")));
        game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(england)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("liverpool"))
                .seed(SEED));
        ScriptsManager scripts = new ScriptsManager(app);
        AuthorityManager authority = new AuthorityManager(app);
        app.setScriptsManager(scripts);
        app.setGameEngine(new FuttoboruGameEngine(app, scripts, authority));
        MatchResultRecorder recorder = new MatchResultRecorder(app, app.getGameEngine().getMessageManager());
        for (Competition c : game.getAllCups()) {
            if ("fa-cup".equals(c.getDataId())) {
                fa = c;
            }
        }
        assertNotNull(fa);
        for (LocalDate day = game.getGameDate().toLocalDate(); !day.isAfter(LocalDate.of(1966, 1, 22));
                day = day.plusDays(1)) {
            game.setGameDate(day.atTime(9, 0));
            scripts.checkGameScripts();
            authority.checkAndScheduleCupDraws();
            authority.checkCupOpenDraws();
            if (edition == null) {
                for (CompetitionEdition e : fa.getEditions()) {
                    if (e.getStartDate() != null && e.getName() != null && e.getName().contains("1965-66")) {
                        edition = e;
                        opened = day;
                    }
                }
            }
            if (edition == null) {
                continue;
            }
            for (Match m : today(day)) {
                EngineTestWorld.score(m, 2, 1); // the home side by one: a given result, not the real one (D17)
                recorder.record(m);
                daysByRound.computeIfAbsent(m.getRound(), k -> new TreeSet<>()).add(day);
                if (!CupBracketManager.isFollowUp(m)) {
                    byRound.computeIfAbsent(m.getRound(), k -> new ArrayList<>()).add(m);
                }
            }
        }
    }

    private static List<Match> today(LocalDate day) {
        Map<Long, Match> out = new LinkedHashMap<>();
        for (Club c : game.getAllClubs()) {
            for (Match m : new ArrayList<>(c.getScheduledMatches())) {
                if (m != null && edition.getId().equals(m.getCompetitionEditionId()) && m.getHomeClubId() != null
                        && m.getAwayClubId() != null && !Boolean.TRUE.equals(m.getIsPlayed())
                        && m.getMatchDateTime() != null && !m.getMatchDateTime().toLocalDate().isAfter(day)) {
                    out.putIfAbsent(m.getId(), m);
                }
            }
        }
        return new ArrayList<>(out.values());
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static Set<Long> clubsOf(int round) {
        Set<Long> out = new HashSet<>();
        for (Match m : byRound.getOrDefault(round, List.of())) {
            out.add(m.getHomeClubId());
            out.add(m.getAwayClubId());
        }
        return out;
    }

    private static Set<Long> levelClubs(int... levels) {
        Set<Long> out = new HashSet<>();
        for (League l : Leagues.all(game)) {
            Integer lv = Leagues.levelOf(game, l);
            if (lv == null || !"england-fl".equals(Leagues.pyramidOf(game, l))) {
                continue;
            }
            for (int want : levels) {
                if (lv == want) {
                    l.getLeagueClubs().forEach(c -> out.add(c.getId()));
                }
            }
        }
        return out;
    }

    @Test
    void theQualifyingRoundsArePlayedOnTheirSourcedDays() {
        assertNotNull(edition, "the FA Cup 1965-66 opened");
        assertEquals(LocalDate.of(1965, 8, 21), opened, "it opens two weeks before the first qualifying round");
        assertEquals(4, edition.getQualifyingRounds());
        for (int r = 1; r <= 4; r++) {
            assertEquals(32, byRound.get(r).size(), "Q" + r + " ties");
            assertEquals(QUALIFYING.get(r - 1), daysByRound.get(r).iterator().next(), "Q" + r + " day");
            assertEquals(Set.of(QUALIFYING.get(r - 1)), daysByRound.get(r), "Q" + r + " no replay at 2-1");
        }
    }

    @Test
    void roundOneHasTheLowerDivisionsAndThirtyTwoQualifiers() {
        Set<Long> r1 = clubsOf(5);
        assertEquals(80, r1.size(), "80 clubs in round 1 proper (40 ties)");
        assertEquals(LocalDate.of(1965, 11, 13), daysByRound.get(5).iterator().next());
        Set<Long> lower = levelClubs(3, 4);
        assertEquals(48, lower.size());
        assertTrue(r1.containsAll(lower), "every Third and Fourth Division club enters at round 1");
        Set<Long> qualifiers = new HashSet<>(r1);
        qualifiers.removeAll(lower);
        assertEquals(32, qualifiers.size(), "the 32 who came through the fourth qualifying round");
        Set<Long> q4Winners = new HashSet<>();
        for (Match m : byRound.get(4)) {
            q4Winners.add(m.getHomeClubId()); // the home side won every tie by one
        }
        assertEquals(q4Winners, qualifiers);
        Set<Long> league = levelClubs(1, 2, 3, 4);
        for (int r = 1; r <= 4; r++) {
            for (Long id : clubsOf(r)) {
                assertFalse(league.contains(id), "no League club in the qualifying rounds: " + id);
            }
        }
        boolean generated = qualifiers.stream().anyMatch(id -> game.getClubById(id).getDataId().startsWith("nl65-"));
        assertTrue(generated, "a generated club came through: the round-1 field is played for, not the real list");
        assertTrue(edition.getExemptClubsIds().containsAll(league), "the 92 League clubs are exempt");
        assertEquals(92, edition.getExemptClubsIds().size());
    }

    @Test
    void theFirstAndSecondDivisionsEnterAtRoundThree() {
        Set<Long> top = levelClubs(1, 2);
        assertEquals(44, top.size());
        Set<Long> r3 = clubsOf(7);
        assertEquals(64, r3.size(), "64 clubs in round 3 proper");
        assertTrue(r3.containsAll(top));
        for (int r = 1; r <= 6; r++) {
            for (Long id : clubsOf(r)) {
                assertFalse(top.contains(id), "a First or Second Division club before round 3: R" + r);
            }
        }
        assertTrue(r3.contains(game.getCurrentClub().getId()), "the player's club enters at round 3 like any other");
    }

    @Test
    void thePaperPrintsALinePerQualifyingRound() {
        Message q1 = WeeklyPaper.build(game, LocalDate.of(1965, 9, 6));
        assertNotNull(q1);
        assertTrue(q1.getPlainTextMessage().contains("The first qualifying round sends "), q1.getPlainTextMessage());
        assertTrue(q1.getPlainTextMessage().contains(" others into the second qualifying round."),
                q1.getPlainTextMessage());
        Message q4 = WeeklyPaper.build(game, LocalDate.of(1965, 10, 18));
        assertNotNull(q4);
        String text = q4.getPlainTextMessage();
        assertTrue(text.contains("The fourth qualifying round sends "), text);
        assertTrue(text.contains(" into the first round proper."), text);
        for (Match m : byRound.get(4)) {
            assertTrue(text.contains(game.getClubById(m.getHomeClubId()).getName()),
                    "every qualifier is named: " + game.getClubById(m.getHomeClubId()).getName());
        }
    }
}
