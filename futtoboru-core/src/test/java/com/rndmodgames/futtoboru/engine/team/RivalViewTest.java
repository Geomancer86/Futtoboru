package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.matchday.OppositionWatchTrip;
import com.rndmodgames.futtoboru.engine.era.Adaptations;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.recruitment.RivalDoubt;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/** AI-DOUBT-B (D31): an AI club reads a rival's fit list, usual tactic and balance as the player's own screens would. */
@Tag("slow")
class RivalViewTest extends ScreenHarness {

    private SaveGame save;
    private Club mine;
    private Club rival;

    private void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        rival = save.getAllClubs().stream().filter(c -> c != mine && c.getId() != null && c.getPlayers() != null
                && c.getPlayers().size() > 12).findFirst().orElseThrow();
    }

    private Match ourMatch(LocalDateTime when) {
        Match m = new Match();
        m.setId(987654L);
        m.setMatchDateTime(when);
        mine.getScheduledMatches().add(m);
        return m;
    }

    private static void hurt(Player p, int days, Long matchId) {
        p.setInjury(new PlayerInjury(InjuryKind.KNOCK, LocalDateTime.of(1888, 9, 1, 0, 0), days, matchId));
    }

    @Test
    void aRivalsFitListIsWhatIsPublicUntilAManHasWatchedThem() {
        world();
        List<Player> men = rival.getPlayers().stream().filter(p -> TeamSheets.isAvailable(p)).limit(3).toList();
        Player training = men.get(0);
        Player inMatch = men.get(1);
        Player longTerm = men.get(2);
        hurt(training, 3, null); // a short knock on the training ground: the rival's own business
        hurt(inMatch, 3, 77L); // hurt in a match: the paper says so
        hurt(longTerm, 40, null); // a long layoff gets about
        LocalDateTime when = save.getGameDate();

        List<Player> seen = RivalView.available(save, mine, rival, when);
        assertTrue(seen.contains(training), "a short training knock is not known");
        assertFalse(seen.contains(inMatch), "an injury in a match is public");
        assertFalse(seen.contains(longTerm), "a long injury is public");
        assertFalse(TeamSheets.available(rival).contains(training), "the truth has him out");
        // the club's own list is exact
        assertEquals(TeamSheets.available(rival), RivalView.available(save, rival, rival, when));

        // once a man has watched them, as the player's trip does, the read is exact
        Match ours = ourMatch(when);
        OppositionWatchTrip trip = new OppositionWatchTrip(mine.getId(), rival.getId(), ours.getId(), null, "k", "trainer",
                "x", when, 0);
        trip.setSeen(true);
        trip.setDone(true);
        save.getOppositionWatches().add(trip);
        assertTrue(RivalView.scouted(save, mine, rival, ours.getMatchDateTime()));
        assertEquals(TeamSheets.available(rival), RivalView.available(save, mine, rival, ours.getMatchDateTime()));
    }

    @Test
    void theUsualTacticIsTheEraOrIdentityDefaultUntilWatched() {
        world();
        Tactic inForce = Familiarity.inForce(rival);
        LocalDateTime when = save.getGameDate();
        Tactic unseen = AiTactics.usualTactic(save, mine, rival, when);
        assertNotNull(unseen);
        assertEquals("usual", unseen.getId(), "a public read, not the tactic in force");
        assertEquals(unseen.getShape() != null, true);
        assertTrue(unseen.getSettings().keySet().stream().allMatch(k -> k.equals(Tactic.PASSING)),
                "no steps beyond the passing game are public: " + unseen.getSettings());
        // own club: exact
        assertEquals(AiTactics.usualTactic(save, rival), AiTactics.usualTactic(save, rival, rival, when));
        // watched: the exact one, as the player who watched
        Match ours = ourMatch(when);
        OppositionWatchTrip trip = new OppositionWatchTrip(mine.getId(), rival.getId(), ours.getId(), null, "k", "trainer",
                "x", when, 0);
        trip.setSeen(true);
        save.getOppositionWatches().add(trip);
        assertEquals(AiTactics.usualTactic(save, rival), AiTactics.usualTactic(save, mine, rival, ours.getMatchDateTime()));
        assertNotNull(inForce);
    }

    @Test
    void wealthRanksRivalsByTheirBalanceAsReadThroughDoubt() {
        world();
        double w = Adaptations.wealth(save, mine);
        assertEquals(w, Adaptations.wealth(save, mine), 0, "stable for the seed");
        int below = 0;
        int n = 0;
        double me = BookMoney.balancePounds(mine).doubleValue();
        java.util.Set<Long> seen = new java.util.HashSet<>();
        for (Club c : save.getAllClubs()) {
            if (c == null || c.getId() == null || !seen.add(c.getId())) {
                continue;
            }
            n++;
            if (RivalDoubt.money(save, mine, c, "balance", BookMoney.balancePounds(c)).doubleValue() < me) {
                below++;
            }
        }
        assertEquals((double) below / (n - 1), w, 1e-12, "the rank the player's band gives, not the books");
    }
}
