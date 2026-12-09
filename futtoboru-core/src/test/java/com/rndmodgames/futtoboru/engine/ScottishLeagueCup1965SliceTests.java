package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.cup.CupGroupStage;
import com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * SLC-65 (C2-12b): a 1965-66 career with a Scottish club plays the Scottish League Cup from the section draw to the
 * final, day by day through the authority's own cup checks and the one result path (results given, no simulator):
 * nine sections on the group days, the section winners into the supplementary round and the two-legged quarter-finals,
 * one-match semi-finals and the final on 23 October. The player's club is in the draw like any other.
 */
@Tag("slow") // ~6 s: a 1965-66 career; the fast equivalent is CupGroupStageTests.theSectionWinnersPlayTheKnockoutToAWinner
class ScottishLeagueCup1965SliceTests extends BaseTest {

    private static final long SEED = 1965L;

    static SaveGame game;
    static Competition slc;
    static CompetitionEdition edition;
    static final Map<String, List<Match>> byKind = new LinkedHashMap<>();
    static final TreeSet<LocalDate> sectionDays = new TreeSet<>();

    @BeforeAll
    static void playTheCup() {
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, "1965-66");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId("1965-66");
        Country scotland = db.getCountryByDataId("scotland");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(scotland);
        List<Country> selected = new ArrayList<>();
        selected.add(db.getCountryByDataId("england"));
        selected.add(scotland);
        Club pick = db.getClubByDataId("aberdeen");
        assertNotNull(pick, "a Scottish League club");
        game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(scotland)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(pick).seed(SEED));
        ScriptsManager scripts = new ScriptsManager(app);
        AuthorityManager authority = new AuthorityManager(app);
        app.setScriptsManager(scripts);
        app.setGameEngine(new FuttoboruGameEngine(app, scripts, authority));
        MatchResultRecorder recorder = new MatchResultRecorder(app, app.getGameEngine().getMessageManager());
        for (Competition c : game.getAllCups()) {
            if ("scottish-league-cup".equals(c.getDataId())) {
                slc = c;
            }
        }
        assertNotNull(slc);

        for (LocalDate day = LocalDate.of(1965, 7, 20); !day.isAfter(LocalDate.of(1965, 11, 30)); day = day.plusDays(1)) {
            game.setGameDate(day.atTime(9, 0));
            authority.checkAndScheduleCupDraws();
            authority.checkCupOpenDraws();
            if (edition == null) {
                for (CompetitionEdition e : slc.getEditions()) {
                    if (e.getStartDate() != null && e.getName() != null && e.getName().contains("1965-66")) {
                        edition = e;
                    }
                }
            }
            if (edition == null) {
                continue;
            }
            for (Match m : today(day)) {
                // the home side wins by one, except every third tie level (a section draw, a replay, extra time)
                long h = m.getHomeClubId();
                long a = m.getAwayClubId();
                boolean level = (h + a + day.getDayOfYear()) % 3 == 0 && !m.getBracketPath().endsWith("R");
                EngineTestWorld.score(m, level ? 1 : 2, 1);
                recorder.record(m);
                String kind = CupGroupStage.isSectionMatch(m) ? "G" : String.valueOf(m.getRound());
                byKind.computeIfAbsent(kind, k -> new ArrayList<>()).add(m);
                if (CupGroupStage.isSectionMatch(m)) {
                    sectionDays.add(day);
                }
            }
            if (edition.getChampionsId() != null) {
                break;
            }
        }
    }

    /** The edition's ties of the day with both clubs known, unplayed, each once. */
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

    @Test
    void nineSectionsPlayOnTheGroupDays() {
        assertNotNull(edition, "the 1965-66 edition opened");
        assertEquals(9, edition.getSections().size());
        assertEquals(8 * 12 + 10, byKind.get("G").size(), "every section match played");
        assertEquals(List.of(LocalDate.of(1965, 8, 14), LocalDate.of(1965, 8, 18), LocalDate.of(1965, 8, 21),
                LocalDate.of(1965, 8, 28), LocalDate.of(1965, 9, 1), LocalDate.of(1965, 9, 4)),
                new ArrayList<>(sectionDays), "the section days");
        assertTrue(CupGroupStage.complete(edition));
        Long player = game.getCurrentClub().getId();
        assertNotNull(CupGroupStage.sectionOf(edition, player), "the player's club is drawn in a section");
    }

    @Test
    void theSectionWinnersPlayTheKnockoutToAWinnerOnTheDatedRounds() {
        assertNotNull(edition.getChampionsId(), "the cup has a winner");
        List<Long> winners = new ArrayList<>();
        for (CupSection s : edition.getSections()) {
            winners.add(s.getRows().get(0).getClubId());
        }
        assertTrue(winners.contains(edition.getChampionsId()), "the winner came out of a section");
        // supplementary round: one tie, two legs (6 and 8 September)
        List<Match> r1 = byKind.get("1");
        assertNotNull(r1);
        assertEquals(LocalDate.of(1965, 9, 6), r1.get(0).getMatchDateTime().toLocalDate());
        assertTrue(r1.stream().anyMatch(m -> m.getMatchDateTime().toLocalDate().equals(LocalDate.of(1965, 9, 8))),
                "the second leg on the 8th");
        // quarter-finals: four ties of eight clubs, all section winners
        TreeSet<Long> qf = new TreeSet<>();
        for (Match m : byKind.get("2")) {
            qf.add(m.getHomeClubId());
            qf.add(m.getAwayClubId());
        }
        assertEquals(8, qf.size());
        assertTrue(winners.containsAll(qf));
        assertTrue(byKind.get("2").stream().anyMatch(m -> m.getMatchDateTime().toLocalDate().equals(LocalDate.of(1965, 9, 15))));
        Match fin = byKind.get("4").get(0);
        assertEquals(LocalDate.of(1965, 10, 23), fin.getMatchDateTime().toLocalDate(), "the final on 23 October");
        assertFalse(byKind.containsKey("5"), "four knockout rounds");
    }
}
