package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeChange;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamRatings;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * D36-8a: committee night. The committee never changes a place in the first month of a post or when confident, at
 * most one place, the same seed gives the same change; every club goes through the same rule at kick-off.
 */
@Tag("slow") // D111: 29 s, over the 2 s of a per-merge test
class CommitteeNightTests extends BaseTest {

    private static final LocalDateTime DAY = LocalDateTime.of(1888, 11, 3, 15, 0);

    private SaveGame game;
    private Club club;
    private TeamSheet sheet;
    private Map<String, Double> sure;

    @BeforeEach
    void setUp() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        club = game.getCurrentClub();
        ClubCommittee committee = new ClubCommittee();
        committee.setConfidence(20);
        committee.setSecretarySince(DAY.minusDays(90));
        club.setCommittee(committee);
        // the committee's best eleven, with the weakest fit man off the sheet put in place 1: a clear preference
        sheet = TeamSheets.bestSuggestion(club);
        Player weakest = TeamSheets.available(club).stream().filter(p -> !sheet.isSelected(p.getId()))
                .min(Comparator.comparingDouble(p -> TeamRatings.inSlot(p, sheet.position(1)))).orElseThrow();
        sheet.setPlayerId(1, weakest.getId());
        // every draw succeeds: the rule's gates are what is tested
        sure = new HashMap<>(CommitteeNight.defaults());
        sure.put(CommitteeNight.RATE_BASE, 1.0);
        sure.put(CommitteeNight.RATE_MAX, 1.0);
    }

    private CommitteeChange evaluate(Map<String, Double> rules, long seed) {
        return CommitteeNight.evaluate(rules, club, sheet, DAY, RandomSource.seeded(seed), "m1");
    }

    @Test
    void anUneasyCommitteeChangesOnePlaceAndNothingElse() {
        TeamSheet before = sheet.copy();
        CommitteeChange change = evaluate(sure, 1L);
        assertNotNull(change);
        assertEquals(before.getPlayerId(change.getSlot()), change.getOutPlayerId());
        CommitteeNight.apply(sheet, change);
        int differing = 0;
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            if (!Objects.equals(before.getPlayerId(s), sheet.getPlayerId(s))) {
                differing++;
            }
        }
        assertEquals(1, differing, "one place at most");
        assertEquals(change.getInPlayerId(), sheet.getPlayerId(change.getSlot()));
        assertEquals(before.getCaptainId(), sheet.getCaptainId(), "the captain stays");
    }

    @Test
    void neverWhenConfident() {
        club.getCommittee().setConfidence(40); // at the threshold
        assertNull(evaluate(sure, 1L));
        club.getCommittee().setConfidence(80);
        assertNull(evaluate(sure, 1L));
    }

    @Test
    void neverInTheFirstMonthOfAPost() {
        club.getCommittee().setSecretarySince(DAY.minusDays(10));
        assertNull(evaluate(sure, 1L));
        club.getCommittee().setSecretarySince(DAY.minusDays(31));
        assertNotNull(evaluate(sure, 1L));
    }

    @Test
    void neverWithoutACommittee() {
        club.setCommittee(null);
        assertNull(evaluate(sure, 1L));
    }

    @Test
    void neverWhenNobodyIsClearlyBetter() {
        Map<String, Double> strict = new HashMap<>(sure);
        strict.put(CommitteeNight.MIN_GAIN, 100.0);
        assertNull(evaluate(strict, 1L));
    }

    @Test
    void theRateRisesAsConfidenceFalls() {
        Map<String, Double> rules = CommitteeNight.defaults(); // base 0.15, 0.01 a point, max 0.5
        int uneasy = 0;
        int furious = 0;
        for (long seed = 0; seed < 300; seed++) {
            club.getCommittee().setConfidence(39);
            uneasy += evaluate(rules, seed) != null ? 1 : 0;
            club.getCommittee().setConfidence(5);
            furious += evaluate(rules, seed) != null ? 1 : 0;
        }
        assertTrue(uneasy > 10 && uneasy < 100, "about 16% of 300: " + uneasy);
        assertTrue(furious > uneasy, "a furious committee acts more: " + furious + " > " + uneasy);
    }

    @Test
    void sameSeedSameChange() {
        for (long seed = 0; seed < 20; seed++) {
            CommitteeChange a = evaluate(CommitteeNight.defaults(), seed);
            CommitteeChange b = evaluate(CommitteeNight.defaults(), seed);
            assertEquals(a == null, b == null);
        }
        CommitteeChange x = evaluate(sure, 7L);
        CommitteeChange y = evaluate(sure, 7L);
        assertEquals(x.getSlot(), y.getSlot());
        assertEquals(x.getInPlayerId(), y.getInPlayerId());
        assertEquals(x.getReason(), y.getReason());
    }

    @Test
    void kickOffKeepsTheChangeOnTheMatchPerSide() {
        Club other = game.getAllClubs().stream().filter(c -> c != null && !c.getId().equals(club.getId())).findFirst()
                .orElseThrow();
        other.setCommittee(null); // an AI club without a committee is ratified as it picked
        club.setTeamSheet(sheet);
        club.getCommittee().setConfidence(0);
        int changed = 0;
        for (long id = 1; id <= 60; id++) {
            Match m = new Match();
            m.setId(id);
            m.setMatchType(Match.FRIENDLY_MATCH);
            m.setHomeClubId(club.getId());
            m.setAwayClubId(other.getId());
            m.setMatchDateTime(DAY);
            TeamSheet frozen = TeamSheets.kickOff(m, club, true, game, application.random());
            TeamSheets.kickOff(m, other, false, game, application.random());
            CommitteeChange c = m.getHomeCommitteeChange();
            if (c != null) {
                changed++;
                assertEquals(c.getInPlayerId(), frozen.getPlayerId(c.getSlot()), "the sheet carries the change");
            }
            assertNull(m.getAwayCommitteeChange());
        }
        assertTrue(changed > 0, "a furious committee changed a place in some of 60 matches");
    }
}
