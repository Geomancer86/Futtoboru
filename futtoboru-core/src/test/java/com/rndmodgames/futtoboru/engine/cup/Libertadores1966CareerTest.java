package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * CONT-16a (headless): an Argentine 1965 career as Boca Juniors, jumped to January 1966 with the 1965 Primera's final
 * table as it ended (Boca champions, River second): the day loop's continental step makes the Libertadores 1966 from
 * the qualification graph (Boca, River, the holders Independiente) and the staged entrants, and Boca's first group
 * match is on its calendar in February 1966.
 */
@Tag("slow")
class Libertadores1966CareerTest extends BaseTest {

    private static final long SEED = 1966L;

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void bocaPlaysItsFirstLibertadoresMatchInFebruary1966() {
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, "1965");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId("1965");
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(argentina);
        List<Country> selected = new ArrayList<>();
        selected.add(argentina);
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(argentina)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("boca-juniors"))
                .seed(SEED));

        // the jump: the 1965 Primera ends as history printed it (Boca champions, River second, D17 kept: test code)
        // the founding scripts of the four divisions run (a month before the Primera opens on 18 April)
        game.setGameDate(LocalDateTime.of(1965, 4, 17, 20, 0));
        app.getScriptsManager().checkGameScripts();
        League primera = Leagues.byDataId(game, "argentine-primera-division");
        assertNotNull(primera, "the Argentine Primera is in the save");
        CompetitionEdition e1965 = primera.getEditions().get(primera.getEditions().size() - 1);
        assertEquals(1965, e1965.getStartDate().getYear(), "the 1965 edition");
        Club boca = club(game, "boca-juniors");
        Club river = club(game, "river-plate-buenos-aires");
        Club independiente = club(game, "club-atletico-independiente");
        List<LeagueStandingRow> table = new ArrayList<>();
        table.add(LeagueStandingRow.of(1, boca.getId(), 34, 0, 0, 0, 0, 0, 0));
        table.add(LeagueStandingRow.of(2, river.getId(), 34, 0, 0, 0, 0, 0, 0));
        int position = 3;
        for (Club c : primera.getLeagueClubs()) {
            if (c != boca && c != river) {
                table.add(LeagueStandingRow.of(position++, c.getId(), 34, 0, 0, 0, 0, 0, 0));
            }
        }
        e1965.setFinalStandings(table);

        LocalDate jump = LocalDate.of(1966, 1, 10);
        game.setGameDate(jump.atTime(12, 0));
        ContinentalCups.daily(game, jump, Futtoboru.randomOf(app));

        CompetitionEdition lib = ContinentalCups.edition(game, "copa-libertadores", "1966");
        assertNotNull(lib, "the Libertadores 1966 is made in January");
        assertTrue(lib.getParticipantClubsIds().containsAll(List.of(boca.getId(), river.getId(), independiente.getId())),
                "Argentina's champions and runners-up and the holders");
        assertEquals(17, lib.getParticipantClubsIds().size(), "with the 14 staged entrants");
        assertTrue(lib.getExemptClubsIds().contains(independiente.getId()), "the holders wait for the semi-finals");
        assertEquals(3, lib.getSections().size());

        Match first = null;
        for (Match m : boca.getScheduledMatches()) {
            if (ContinentalCups.isContinentalTie(game, m) && lib.getId().equals(m.getCompetitionEditionId())
                    && (first == null || m.getMatchDateTime().isBefore(first.getMatchDateTime()))) {
                first = m;
            }
        }
        assertNotNull(first, "Boca's Libertadores fixtures are on its calendar");
        assertEquals(1966, first.getMatchDateTime().getYear());
        assertEquals(2, first.getMatchDateTime().getMonthValue(), "the first group match is in February: " + first
                .getMatchDateTime());
        Club opponent = game.getClubById(first.getHomeClubId().equals(boca.getId()) ? first.getAwayClubId()
                : first.getHomeClubId());
        assertNotNull(opponent);
        assertFalse(opponent.getPlayers().isEmpty(), "a foreign side Boca meets has men for the instant result");
        boolean river1 = false;
        for (com.rndmodgames.futtoboru.data.CupSection s : lib.getSections()) {
            river1 |= s.getClubIds().contains(boca.getId()) && s.getClubIds().contains(river.getId());
        }
        assertTrue(river1, "Boca and River in one group, as in 1966");
    }

    private static Club club(SaveGame game, String dataId) {
        for (Club c : game.getAllClubs()) {
            if (c != null && dataId.equals(c.getDataId())) {
                return c;
            }
        }
        throw new AssertionError("no club " + dataId);
    }
}
