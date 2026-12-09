package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.SelectionMode;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-QUOTA (TRF-12): the team-sheet editor's Auto-pick, selection mode and Best fill within the foreigners-per-sheet
 * limit of the next match, even when the foreigners are the best men; with no match or no rule they pick as before.
 */
class SheetQuotaFillTests extends BaseTest {

    private static final LocalDate OCT_1965 = LocalDate.of(1965, 10, 2);
    private static final Position[] LINE = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK,
            Position.HALF_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
            Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING };

    private final SaveGame game = new SaveGame();

    private static Country country(String id) {
        Country c = new Country();
        c.setDataId(id);
        return c;
    }

    private Club club(String name, String countryId) {
        Club c = new Club();
        c.setId(game.getIdAllocator().nextId());
        c.setDataId(name);
        c.setName(name);
        c.setCountry(country(countryId));
        c.setClubBalance(new BigDecimal("100000"));
        game.getAllClubs().add(c);
        return c;
    }

    private Player man(Club at, String nationality, Position position, float level) {
        Player p = new Player();
        p.setId(game.getIdAllocator().nextId());
        Person person = new Person();
        person.setId(p.getId());
        person.setName("Man");
        person.setLastname(nationality + p.getId());
        person.setBirthDate(LocalDateTime.of(1940, 1, 1, 0, 0));
        person.setCountry(country(nationality));
        p.setPerson(person);
        p.setPosition(position);
        p.setSpeed(level);
        p.setAcceleration(level);
        p.setStamina(level);
        p.setStrength(level);
        p.setKicking(level);
        p.setPassing(level);
        p.setDribbling(level);
        p.setShotStopping(level);
        at.getPlayers().add(p);
        PlayerContract c = new PlayerContract();
        c.setId(game.getIdAllocator().nextId());
        c.setPlayerId(p.getId());
        c.setClubId(at.getId());
        c.setContractType(ContractType.PROFESSIONAL);
        c.setWeeklyWage(BigDecimal.valueOf(20));
        c.setSummerWage(BigDecimal.ZERO);
        c.setIsActive(true);
        at.addPlayerContract(c);
        return p;
    }

    private Match leagueMatch(Club club, String dataId, LocalDate day) {
        if (game.getAllLeagues() == null) {
            game.setAllLeagues(new ArrayList<>());
        }
        Competition comp = new Competition();
        comp.setId(game.getIdAllocator().nextId());
        comp.setName(dataId);
        comp.setDataId(dataId);
        game.getAllLeagues().add(comp);
        Match m = new Match();
        m.setCompetitionId(comp.getId());
        m.setHomeClubId(club.getId());
        m.setMatchDateTime(day.atTime(15, 0));
        return m;
    }

    /** Inter with four strong Brazilians (one in each line) and two Italians for every place, weaker. */
    private Club inter() {
        Club inter = club("Inter", "italy");
        man(inter, "brazil", Position.GOALKEEPER, 18f);
        man(inter, "brazil", Position.FULL_BACK, 18f);
        man(inter, "brazil", Position.HALF_BACK, 18f);
        man(inter, "brazil", Position.CENTRE_FORWARD, 18f);
        for (Position p : LINE) {
            man(inter, "italy", p, 10f);
            man(inter, "italy", p, 9f);
        }
        return inter;
    }

    private static int foreigners(TeamSheet sheet, Club club) {
        int n = 0;
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Long id = sheet.getPlayerId(s);
            assertNotNull(id, "every place filled");
            n += ForeignSheet.foreigner(TeamSheets.squadById(club).get(id), club, OCT_1965) ? 1 : 0;
        }
        return n;
    }

    @Test
    void autoPickAndModesNeverExceedTheLimit() {
        Club inter = inter();
        Match match = leagueMatch(inter, "serie-a", OCT_1965);
        assertEquals(2, ForeignSheet.limit(game, inter, match));

        TeamSheets.autoPick(inter);
        assertTrue(foreigners(TeamSheets.standing(inter), inter) > 2, "without the match the best men are all named");

        TeamSheets.autoPick(inter, game, match);
        assertEquals(2, foreigners(TeamSheets.standing(inter), inter), "Auto-pick keeps two foreigners");
        assertTrue(ForeignSheet.overQuota(TeamSheets.standing(inter), inter, game, match).isEmpty());

        for (SelectionMode mode : SelectionMode.values()) {
            TeamSheets.applyMode(inter, mode, game, match);
            assertTrue(foreigners(TeamSheets.standing(inter), inter) <= 2, mode + " keeps within the limit");
        }
    }

    @Test
    void bestNeverExceedsTheLimit() {
        Club inter = inter();
        Match match = leagueMatch(inter, "serie-a", OCT_1965);
        assertTrue(foreigners(TeamSheets.bestSuggestion(inter), inter) > 2, "the committee's raw pick");
        TeamSheet best = TeamSheets.bestSuggestion(inter, game, match);
        assertEquals(2, foreigners(best, inter), "Best keeps two foreigners");
        assertTrue(TeamSheets.change(TeamSheets.standing(inter), best, inter) != null);
    }

    @Test
    void noRuleChangesNothing() {
        Club inter = inter();
        Match friendly = new Match();
        friendly.setHomeClubId(inter.getId());
        friendly.setMatchDateTime(OCT_1965.atTime(15, 0));
        TeamSheet raw = TeamSheets.bestSuggestion(inter);
        TeamSheet viaFriendly = TeamSheets.bestSuggestion(inter, game, friendly);
        TeamSheet noMatch = TeamSheets.bestSuggestion(inter, game, null);
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            assertEquals(raw.getPlayerId(s), viaFriendly.getPlayerId(s));
            assertEquals(raw.getPlayerId(s), noMatch.getPlayerId(s));
        }
    }
}
