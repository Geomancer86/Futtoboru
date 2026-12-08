package com.rndmodgames.futtoboru.engine.matchday;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.data.matchday.ScoutOrder;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.ClubJudges;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * GP-03a: the chief scout's orders: a man report narrows the club's spread, an opponent report fills the preview's
 * card, and the AI clubs give the same order.
 */
@Tag("slow")
class ScoutOrdersTests extends BaseTest {

    private SaveGame game;
    private Club mine;
    private LocalDateTime now;

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @BeforeEach
    void newGame() {
        application.setSeed(1965L);
        game = NewGameFixture.newGame(application);
        mine = game.getCurrentClub();
        now = game.getGameDate();
        StaffRoles.ensure(game, now, application.random());
    }

    /** a chief scout put straight into the club's post */
    private Person scout(Club club) {
        Profession p = DatabaseLoader.getInstance().getProfessionByDataId(Profession.CHIEF_SCOUT);
        Person man = StaffRoles.generate(game, club, p, now, application.random(), "test:scout:" + club.getId());
        man.setJudgement(new StaffJudgement(14, 14, 14, 14, null, Collections.emptyList()));
        man.setCurrentClubId(club.getId());
        club.setStaffId(p.getId(), man.getId());
        return man;
    }

    private Match fixture(Club home, Club away, int days) {
        Match m = new Match();
        m.setId(game.getIdAllocator().nextId());
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(now.toLocalDate().plusDays(days).atTime(15, 30));
        for (Club c : List.of(home, away)) {
            if (c.getScheduledMatches() == null) {
                c.setScheduledMatches(new ArrayList<>());
            }
            c.getScheduledMatches().add(m);
        }
        return m;
    }

    private List<Club> others(int n) {
        List<Club> out = new ArrayList<>();
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != mine && !Shortlists.isHuman(game, c) && c.getPlayers().size() >= 11 && out.size() < n) {
                out.add(c);
            }
        }
        assertEquals(n, out.size());
        return out;
    }

    @Test
    void noScoutNoOrderAndTheScoutIsAnObserver() {
        Club opp = others(1).get(0);
        Match ours = fixture(mine, opp, 14);
        RandomSource root = application.random();
        assertNull(ScoutOrders.orderOpponent(game, mine, ours, now, root), "no chief scout in the post");
        Person man = scout(mine);
        assertTrue(Observers.of(game, mine, root).stream().anyMatch(o -> Observers.SCOUT.equals(o.role())));
        assertNotNull(ScoutOrders.orderOpponent(game, mine, ours, now, root));
        assertNull(ScoutOrders.orderOpponent(game, mine, ours, now, root), "one errand at a time");
        assertEquals(Observers.personKey(man), ScoutOrders.openOrder(game, mine.getId()).getScout());
    }

    @Test
    void aManReportNarrowsTheSpreadAndWritesALetter() {
        RandomSource root = application.random();
        scout(mine);
        Club other = others(1).get(0);
        Player man = other.getPlayers().get(0);
        game.getFreeAgents().add(man); // a man on the shortlist is a candidate or a free agent
        float before = ClubJudges.of(game, mine, root).quality(man).width();
        ScoutOrder order = ScoutOrders.orderMan(game, mine, man, now, root);
        assertNotNull(order);
        int letters = game.getAllMessages().size();
        ScoutOrders.daily(game, now.plusDays(ScoutOrders.REPORT_DAYS), root);
        assertEquals(1, order.getReports());
        assertEquals(letters + 1, game.getAllMessages().size(), "the report is a letter");
        float after = ClubJudges.of(game, mine, root).quality(man).width();
        assertTrue(after < before, "narrower: " + before + " -> " + after);
        LocalDateTime day = now.plusDays(ScoutOrders.REPORT_DAYS);
        for (int i = 2; i <= ScoutOrders.MAX_MAN_REPORTS; i++) {
            day = day.plusDays(ScoutOrders.REPORT_DAYS);
            ScoutOrders.daily(game, day, root);
        }
        assertTrue(order.isDone(), "the errand ends after the last report");
        assertNull(ScoutOrders.orderMan(game, mine, mine.getPlayers().get(0), day, root), "never his own man");
    }

    @Test
    void anOpponentReportHasShapeFormAndDangerMenBeforeTheMatch() {
        RandomSource root = application.random();
        scout(mine);
        Club opp = others(1).get(0);
        Match ours = fixture(mine, opp, 10);
        ScoutOrder order = ScoutOrders.orderOpponent(game, mine, ours, now, root);
        assertNotNull(order);
        assertEquals(ScoutOrders.forMatch(game, mine.getId(), ours.getId()), order);
        ScoutOrders.daily(game, now.plusDays(ScoutOrders.REPORT_DAYS), root);
        ScoutOrder.Report r = order.latest();
        assertNotNull(r, "the first report is filed");
        assertFalse(r.getDangerIds().isEmpty(), "the men he fears");
        assertNotNull(r.getForm());
        assertFalse(order.isDone(), "one more before the match");
        ScoutOrders.daily(game, now.plusDays(9), root);
        assertEquals(2, order.getReports());
        assertTrue(order.isDone(), "the last comes the day before the match");
    }

    @Test
    void anAiClubWithAScoutOrdersHimToWatchItsNextOpponent() {
        List<Club> three = others(3);
        Club ai = three.get(0);
        scout(ai);
        fixture(ai, three.get(1), 5);
        ScoutOrder found = null;
        for (long seed = 0; seed < 200 && found == null; seed++) {
            if (ScoutOrders.aiOrders(game, now, RandomSource.seeded(seed)) > 0) {
                found = ScoutOrders.openOrder(game, ai.getId());
            }
        }
        assertNotNull(found, "some draw gives the order");
        assertEquals(ScoutOrder.OPPONENT, found.getKind());
        assertNull(ScoutOrders.openOrder(game, mine.getId()), "never for the player's club");
        ScoutOrders.daily(game, now.plusDays(4), application.random());
        assertEquals(1, found.getReports(), "his scout narrows his own perception too");
    }
}
