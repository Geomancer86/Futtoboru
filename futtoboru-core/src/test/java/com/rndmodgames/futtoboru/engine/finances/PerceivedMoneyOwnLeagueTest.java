package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.club.ClubStature;
import com.rndmodgames.futtoboru.engine.season.Leagues;

/**
 * UXP-08 (RIVAL-MONEY follow-up): in a real 1965 career a club of the player's own league is read through the own-league
 * doubt (20 per cent, less for a known club), not the country's or a foreign one. The 1888 test world had no league for
 * its clubs, so only a real career can show that {@link Leagues#of} finds the league of a real club.
 */
@Tag("slow")
class PerceivedMoneyOwnLeagueTest extends BaseTest {

    static Career1965 run;

    @BeforeAll
    static void start() {
        run = Career1965.start();
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void aClubOfMyOwnLeagueIsReadWithTheOwnLeagueSpread() {
        Club mine = run.game.getCurrentClub();
        League league = Leagues.of(run.game, mine);
        assertNotNull(league, "the player's club plays in a league");
        List<Club> mates = league.getLeagueClubs().stream().filter(c -> c != null && !c.getId().equals(mine.getId()))
                .toList();
        assertTrue(mates.size() >= 10, "a real league has its clubs: " + mates.size());
        for (Club mate : mates) {
            assertSame(league, Leagues.of(run.game, mate), mate.getName() + " plays in the same league object");
            Double stature = ClubStature.pointsOrNull(mate);
            double known = stature == null ? 0 : Math.max(0, Math.min(100, stature)) / 100.0;
            double expected = PerceivedMoney.SPREAD_LEAGUE * (1 - PerceivedMoney.KNOWN_RELIEF * known);
            assertEquals(expected, PerceivedMoney.spread(run.game, mine, mate), 1e-9,
                    mate.getName() + ": the own-league spread");
        }
    }

    @Test
    void aClubOfAnotherLeagueOfMyCountryIsReadWiderThanOneOfMyLeague() {
        Club mine = run.game.getCurrentClub();
        League own = Leagues.of(run.game, mine);
        Club other = null;
        for (League l : Leagues.all(run.game)) {
            if (l != own && l.getLeagueClubs() != null && !l.getLeagueClubs().isEmpty()
                    && l.getLeagueClubs().get(0).getCountry() != null
                    && mine.getCountry() != null
                    && mine.getCountry().getId().equals(l.getLeagueClubs().get(0).getCountry().getId())) {
                other = l.getLeagueClubs().get(0);
                break;
            }
        }
        assertNotNull(other, "a second league of England");
        Club mate = own.getLeagueClubs().stream().filter(c -> !c.getId().equals(mine.getId())).findFirst().orElseThrow();
        Double a = ClubStature.pointsOrNull(mate);
        Double b = ClubStature.pointsOrNull(other);
        double sameStature = (a == null ? 0 : a) == (b == null ? 0 : b) ? 1 : 0;
        double inLeague = PerceivedMoney.spread(run.game, mine, mate);
        double inCountry = PerceivedMoney.spread(run.game, mine, other);
        if (sameStature == 1) {
            assertTrue(inCountry > inLeague, "another league of the country is read wider");
        }
        assertTrue(inCountry <= PerceivedMoney.SPREAD_COUNTRY + 1e-9);
    }
}
