package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.era.EraTestOverride;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-06 (D73): the transfer deadline. With no deadline in force (the shipped era of 1888-89) nothing is barred; with
 * a test deadline (17 March, Football League only) a man signed after it may not play League matches that season, but
 * may play a cup tie, a friendly and next season's League; a man signed before it, a start-squad man and an amateur
 * turning professional are never barred; the kick-off sheet drops a barred man (any club, D31); AI clubs stop buying.
 */
@org.junit.jupiter.api.Tag("slow")
class TransferDeadlineTests extends BaseTest {

    private SaveGame game;
    private Club club;
    private Player man;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        // the Football League, formed by hand (the new game starts before its founding day): every club of the world
        com.rndmodgames.futtoboru.data.League fl = new com.rndmodgames.futtoboru.data.League();
        fl.setId(game.getIdAllocator().nextId());
        fl.setName("Football League");
        fl.setDataId(Leagues.FOOTBALL_LEAGUE);
        fl.setLevel(1);
        fl.setLeagueClubs(new java.util.ArrayList<>());
        game.getMainAuthority().getLeagues().add(fl);
        if (game.getAllLeagues() == null) {
            game.setAllLeagues(new java.util.ArrayList<>());
        }
        Competition record = new Competition();
        record.setId(game.getIdAllocator().nextId());
        record.setName("Football League");
        record.setDataId(Leagues.FOOTBALL_LEAGUE);
        game.getAllLeagues().add(record);
        for (Club c : ContractManager.uniqueClubs(game)) {
            fl.getLeagueClubs().add(c);
        }
        club = game.getCurrentClub();
        man = club.getPlayers().get(0);
    }

    @AfterEach
    void shippedEra() {
        EraTestOverride.clear();
    }

    private String league() {
        return TransferDeadline.leagueOf(game, club);
    }

    private Match leagueMatch(LocalDate day) {
        Match m = new Match();
        m.setCompetitionId(Leagues.competitionIdOf(game, Leagues.of(game, club)));
        m.setHomeClubId(club.getId());
        m.setMatchDateTime(day.atTime(15, 0));
        return m;
    }

    private Match cupMatch(LocalDate day) {
        Match m = new Match();
        for (Competition c : game.getAllCups()) {
            if (m.getCompetitionId() == null && c != null && c.getId() != null) {
                m.setCompetitionId(c.getId());
            }
        }
        m.setHomeClubId(club.getId());
        m.setMatchDateTime(day.atTime(15, 0));
        return m;
    }

    private Registration signs(Player p, LocalDate day) {
        Registration r = new Registration(p.getId(), club.getId(), 1888, day.atTime(10, 0));
        r.setStatus(Registration.APPROVED);
        game.getRegistrations().add(r);
        return r;
    }

    @Test
    void noDeadlineBeforeItsEvent() {
        assertNotNull(league(), "the club plays in the League");
        assertNull(TransferDeadline.deadline(league(), LocalDate.of(1889, 4, 1)));
        signs(man, LocalDate.of(1889, 3, 20));
        assertTrue(TransferDeadline.barredIds(game, club, leagueMatch(LocalDate.of(1889, 4, 6))).isEmpty());
        assertFalse(TransferDeadline.passed(game, club, LocalDate.of(1889, 4, 6)));
        assertNull(TransferDeadline.stripLine(game, club, LocalDate.of(1889, 4, 6)), "no strip line");
    }

    @Test
    void theDeadlineFallsInTheSeasonsSpring() {
        EraTestOverride.transferDeadline("03-17", "1888-09-09");
        assertEquals(LocalDate.of(1889, 3, 17), TransferDeadline.deadline(league(), LocalDate.of(1888, 10, 6)));
        assertEquals(LocalDate.of(1889, 3, 17), TransferDeadline.deadline(league(), LocalDate.of(1889, 4, 20)));
        assertEquals(LocalDate.of(1890, 3, 17), TransferDeadline.deadline(league(), LocalDate.of(1889, 9, 7)));
        assertNull(TransferDeadline.deadline(null, LocalDate.of(1889, 4, 1)), "a friendly has none");
        assertNull(TransferDeadline.deadline(league(), LocalDate.of(1888, 7, 1)), "before the event");
    }

    @Test
    void aManSignedAfterTheDeadlineMissesTheLeagueOnly() {
        EraTestOverride.transferDeadline("03-17", "1888-09-09");
        signs(man, LocalDate.of(1889, 3, 20));
        LocalDate april = LocalDate.of(1889, 4, 6);
        assertTrue(TransferDeadline.barred(game, club, man, leagueMatch(april)), "League match this season");
        assertFalse(TransferDeadline.barred(game, club, man, cupMatch(april)), "a cup tie follows its own rules");
        Match friendly = new Match();
        friendly.setMatchDateTime(april.atTime(15, 0));
        assertFalse(TransferDeadline.barred(game, club, man, friendly), "a friendly");
        assertFalse(TransferDeadline.barred(game, club, man, leagueMatch(LocalDate.of(1889, 9, 7))),
                "next season's League");
        assertEquals(java.util.Set.of(man.getId()), TransferDeadline.barredIds(game, club, leagueMatch(april)));
        String why = TransferDeadline.whyLine(man, LocalDate.of(1889, 3, 17));
        assertTrue(why.contains(TeamSheets.nameOf(man)), why);
        assertFalse(why.startsWith("trf06"), "the key is in a bundle: " + why);
    }

    @Test
    void aManSignedBeforeTheDeadlineOrSettledPlays() {
        EraTestOverride.transferDeadline("03-17", "1888-09-09");
        LocalDate april = LocalDate.of(1889, 4, 6);
        signs(man, LocalDate.of(1889, 3, 17));
        assertFalse(TransferDeadline.barred(game, club, man, leagueMatch(april)), "signed on the deadline day");
        Player amateur = club.getPlayers().get(1);
        signs(amateur, LocalDate.of(1889, 3, 25)).setSettled(true);
        assertFalse(TransferDeadline.barred(game, club, amateur, leagueMatch(april)), "an amateur turning pro");
        Player refused = club.getPlayers().get(2);
        signs(refused, LocalDate.of(1889, 3, 25)).setStatus(Registration.REFUSED);
        assertFalse(TransferDeadline.barred(game, club, refused, leagueMatch(april)), "a refused registration");
        assertFalse(TransferDeadline.barred(game, club, club.getPlayers().get(3), leagueMatch(april)),
                "a start-squad man");
    }

    @Test
    void kickOffDropsTheBarredManAndTheEditorNamesHim() {
        EraTestOverride.transferDeadline("03-17", "1888-09-09");
        LocalDate april = LocalDate.of(1889, 4, 6);
        Match match = leagueMatch(april);
        TeamSheet sheet = TeamSheets.standing(club).copy();
        Long picked = sheet.getPlayerId(0);
        Player p = TeamSheets.squadById(club).get(picked);
        signs(p, LocalDate.of(1889, 3, 20));

        TeamSheets.Check check = TeamSheets.check(sheet, club, game, match);
        assertTrue(check.unavailable().stream()
                .anyMatch(u -> u.player() == p && u.reason() == Availability.Reason.DEADLINE), "named with why");
        assertTrue(TeamSheets.check(sheet, club).unavailable().isEmpty(), "no match: no deadline read");

        TransferDeadline.enforce(sheet, match, club, game);
        assertFalse(sheet.isSelected(picked), "he leaves the eleven");
        assertNotNull(sheet.getPlayerId(0), "another man takes his place");
        assertEquals(Math.min(11, TransferDeadline.eligible(game, club, match).size()), sheet.selectedCount());

        // a cup tie: he plays
        TeamSheet cup = TeamSheets.standing(club).copy();
        TransferDeadline.enforce(cup, cupMatch(april), club, game);
        assertTrue(cup.isSelected(picked), "the cup keeps him");
    }

    @Test
    void anAiClubsKickOffSheetLeavesHimOutToo() {
        EraTestOverride.transferDeadline("03-17", "1888-09-09");
        Club ai = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (ai == null && c.getId() != null && !c.getId().equals(club.getId())
                    && Leagues.lists(Leagues.topOf(game, Leagues.ENGLAND_FL), c)) {
                ai = c;
            }
        }
        assertNotNull(ai);
        Match m = new Match();
        m.setCompetitionId(Leagues.competitionIdOf(game, Leagues.of(game, ai)));
        m.setHomeClubId(ai.getId());
        m.setAwayClubId(club.getId());
        m.setMatchDateTime(LocalDateTime.of(1889, 4, 6, 15, 0));
        TeamSheet before = TeamSheets.standing(ai).copy();
        Long star = before.getPlayerId(5);
        Registration r = new Registration(star, ai.getId(), 1888, LocalDateTime.of(1889, 3, 30, 10, 0));
        r.setStatus(Registration.APPROVED);
        game.getRegistrations().add(r);
        TeamSheet frozen = TeamSheets.kickOff(m, ai, true, game, application.random());
        assertFalse(frozen.isSelected(star), "the AI's man signed after the deadline is left out");
    }

    @Test
    void aiClubsStopBuyingAfterTheDeadline() {
        EraTestOverride.transferDeadline("03-17", "1888-09-09");
        assertFalse(TransferDeadline.passed(game, club, LocalDate.of(1889, 3, 17)), "on the day");
        assertTrue(TransferDeadline.passed(game, club, LocalDate.of(1889, 3, 18)), "the day after");
        assertFalse(TransferDeadline.passed(game, club, LocalDate.of(1889, 5, 6)), "a new season");
        String strip = TransferDeadline.stripLine(game, club, LocalDate.of(1889, 3, 18));
        assertNotNull(strip);
        assertTrue(strip.contains("1889"), strip);
        assertNotNull(TransferDeadline.stripLine(game, club, LocalDate.of(1889, 1, 5)), "before: the days to it");

        LocalDateTime after = LocalDateTime.of(1889, 3, 25, 9, 0);
        game.setGameDate(after);
        int offers = game.getOffers().size();
        Signings.aiOffers(game, after, application.random());
        Poaching.approachesBetweenClubs(game, after.with(java.time.DayOfWeek.MONDAY), application.random());
        long aiLeagueOffers = game.getOffers().stream().skip(offers)
                .filter(o -> Leagues.lists(Leagues.topOf(game, Leagues.ENGLAND_FL), game.getClubById(o.getClub()))).count();
        assertEquals(0, aiLeagueOffers, "no League club makes an offer past the deadline");
        for (var a : game.getApproaches()) {
            assertFalse(a.getMade() != null && !a.getMade().isBefore(after.minusDays(7))
                    && Leagues.lists(Leagues.topOf(game, Leagues.ENGLAND_FL), game.getClubById(a.getClub())), "no approach past it");
        }
        assertFalse(LanguageModLoader.getValue("availability_deadline").startsWith("availability"));
    }
}
