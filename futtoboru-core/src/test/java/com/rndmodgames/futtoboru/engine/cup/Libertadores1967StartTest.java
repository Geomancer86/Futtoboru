package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * NAC67-03: the Argentina 1967 start opens (3 March) after the Libertadores 1967's first placeholder week (9 Feb): the
 * edition is still made for a career that begins inside it, with Racing (the 1966 champion) among the entrants and its
 * group matches on the calendar from the start date on.
 */
@Tag("slow")
class Libertadores1967StartTest extends BaseTest {

    private static final long SEED = 1967L;

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static SaveGame career(Futtoboru app) {
        app.prepareNewGame(SEED, "1967");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(argentina);
        List<Country> selected = new ArrayList<>();
        selected.add(argentina);
        return new NewCareerBuilder(app).start(new NewCareerChoices().season(db.getSeasonByDataId("1967"))
                .manager(owner).countries(selected).startingCountry(argentina)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("racing-club-avellaneda"))
                .seed(SEED));
    }

    @Test
    void theNacionalIsListedWithItsStartDateAndWhyBeforeItBegins() {
        Futtoboru app = new Futtoboru(SEED);
        SaveGame game = career(app);
        LocalDate aug7 = LocalDate.of(1967, 8, 7);
        game.setGameDate(aug7.atTime(9, 0));
        List<com.rndmodgames.futtoboru.tables.competitions.CompetitionUpcoming.Row> rows =
                com.rndmodgames.futtoboru.tables.competitions.CompetitionUpcoming.rows(game,
                        game.getMainAuthority().getLeagues(), aug7);
        assertEquals(1, rows.size(), "the Nacional is the one competition to come: " + rows);
        assertEquals("argentine-nacional", rows.get(0).dataId());
        assertEquals(LocalDate.of(1967, 9, 10), rows.get(0).opens(), "its first Sunday on or after 8 September");
        assertTrue(rows.get(0).why().contains("Metropolitano"), rows.get(0).why());
        assertTrue(com.rndmodgames.futtoboru.tables.competitions.CompetitionUpcoming.rows(game,
                game.getMainAuthority().getLeagues(), LocalDate.of(1967, 9, 11)).isEmpty(), "none once it has begun");
    }

    @Test
    void racingSquadIsAmongTheStrongestOfThePrimera() {
        // NAC67-11: the real 1966 champions and 1967 finalists must not start as a bottom-half squad (all hand-rated men)
        SaveGame game = career(new Futtoboru(SEED));
        com.rndmodgames.futtoboru.data.League primera = com.rndmodgames.futtoboru.engine.season.Leagues.byDataId(game,
                "argentine-primera-division");
        java.util.Map<String, Double> top11 = new java.util.HashMap<>();
        for (Club c : primera.getLeagueClubs()) {
            List<Double> ab = new ArrayList<>();
            for (com.rndmodgames.futtoboru.data.Player p : c.getPlayers()) {
                ab.add(com.rndmodgames.futtoboru.engine.contracts.ContractTerms.ability(p));
            }
            ab.sort(java.util.Comparator.reverseOrder());
            top11.put(c.getDataId(), ab.stream().limit(11).mapToDouble(d -> d).average().orElse(0));
        }
        double racing = top11.get("racing-club-avellaneda");
        long stronger = top11.values().stream().filter(v -> v > racing).count();
        assertTrue(stronger <= 3, "Racing's best eleven ranks " + (stronger + 1) + " of " + top11.size());
    }

    @Test
    void racingPlaysTheLibertadores1967FromTheStartDate() {
        Futtoboru app = new Futtoboru(SEED);
        SaveGame game = career(app);
        LocalDate today = game.getGameDate().toLocalDate();
        ContinentalCups.daily(game, today, Futtoboru.randomOf(app));

        CompetitionEdition lib = ContinentalCups.edition(game, "copa-libertadores", "1967");
        assertNotNull(lib, "the Libertadores 1967 is made for a start inside its season (" + today + ")");
        Club racing = null;
        for (Club c : game.getAllClubs()) {
            if (c != null && "racing-club-avellaneda".equals(c.getDataId())) {
                racing = c;
            }
        }
        assertNotNull(racing);
        assertTrue(lib.getParticipantClubsIds().contains(racing.getId()), "Racing, the 1966 champion, is an entrant");
        boolean fixture = false;
        for (Match m : racing.getScheduledMatches()) {
            if (ContinentalCups.isContinentalTie(game, m) && lib.getId().equals(m.getCompetitionEditionId())) {
                fixture = true;
                assertTrue(!m.getMatchDateTime().toLocalDate().isBefore(today), "no match in the past: " + m);
            }
        }
        assertTrue(fixture, "Racing has a Libertadores fixture in 1967");
    }
}
