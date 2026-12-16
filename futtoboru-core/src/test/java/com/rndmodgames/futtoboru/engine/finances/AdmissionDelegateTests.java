package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DelegationPolicy;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.finances.AdmissionDelegate.Goal;
import com.rndmodgames.futtoboru.engine.inbox.InboxDelegate;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * PRICE-AI: the committee runs home admission on a standing policy. With the policy set the coming home matches are
 * priced by rule (deterministically); without it the secretary sets prices by hand. The policy is an ordinary
 * {@link DelegationPolicy} and the goal rides the club's choice, so both survive a save round-trip. A new 1888-89
 * game, seed 1888, the manager at Preston.
 */
@Tag("slow") // D111: 27 s, over the 2 s of a per-merge test
class AdmissionDelegateTests extends BaseTest {

    private SaveGame game;
    private Club preston;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        preston = game.getCurrentClub();
    }

    private int leaguePence() {
        return (int) Math.round(GatePrice.pence(preston,
                ClubEconomies.of(game, preston, game.getGameDate().toLocalDate()), Match.LEAGUE_MATCH));
    }

    @Test
    void withoutThePolicyTheSecretaryPricesAndNothingIsAutoSet() {
        assertFalse(AdmissionDelegate.isDelegated(game, preston), "admission is the secretary's by default");
        AdmissionDelegate.daily(game, game.getGameDate().toLocalDate());
        assertFalse(AdmissionDelegate.isDelegated(game, preston), "the day step touches nothing while he holds it");
    }

    /** a coming home League match for {@code club} (fixtures are not yet drawn at a game's start). */
    private static void scheduleHomeLeagueMatch(SaveGame g, Club club) {
        Long away = null;
        for (Club c : g.getAllClubs()) {
            if (c != null && c.getId() != null && !c.getId().equals(club.getId())) {
                away = c.getId();
                break;
            }
        }
        Match m = new Match();
        m.setId(987654L);
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setHomeClubId(club.getId());
        m.setAwayClubId(away);
        m.setMatchDateTime(g.getGameDate().plusDays(21));
        m.setIsPlayed(false);
        club.getScheduledMatches().add(m);
    }

    @Test
    void switchingTheCommitteeOnSetsAPriceForTheComingHomeMatch() {
        scheduleHomeLeagueMatch(game, preston);
        assertNotNull(AdmissionDelegate.nextHome(preston, Match.LEAGUE_MATCH, game.getGameDate().toLocalDate()),
                "Preston has a coming home League match to price");

        AdmissionDelegate.delegate(game, preston, Goal.BEST_GATE, game.getGameDate());
        assertTrue(AdmissionDelegate.isDelegated(game, preston), "the committee now holds the gate");
        assertEquals(Goal.BEST_GATE, AdmissionDelegate.goalOf(preston));

        assertNotNull(preston.getAdmissionChoice(), "a choice was written");
        assertNotNull(preston.getAdmissionChoice().get(Match.LEAGUE_MATCH), "the League gate was priced at once");
        assertEquals(AdmissionDelegate.WHY_BEST, preston.getAdmissionChoice().getWhy(Match.LEAGUE_MATCH),
                "with the committee's reason");
    }

    @Test
    void theGoalChangesThePriceAndIsDeterministicForTheSameSeed() {
        scheduleHomeLeagueMatch(game, preston);
        AdmissionDelegate.delegate(game, preston, Goal.FILL_GROUND, game.getGameDate());
        int fill = leaguePence();
        AdmissionDelegate.delegate(game, preston, Goal.BEST_GATE, game.getGameDate());
        int best = leaguePence();
        assertTrue(fill <= best, "fill the ground never charges more than the best gate (fill " + fill + "d, best "
                + best + "d)");

        // the same seed, a fresh game with the same fixture: the committee charges the same
        application.setSeed(1888L);
        SaveGame twin = NewGameFixture.newGame(application);
        Club other = twin.getCurrentClub();
        scheduleHomeLeagueMatch(twin, other);
        AdmissionDelegate.delegate(twin, other, Goal.BEST_GATE, twin.getGameDate());
        int twinBest = (int) Math.round(GatePrice.pence(other,
                ClubEconomies.of(twin, other, twin.getGameDate().toLocalDate()), Match.LEAGUE_MATCH));
        assertEquals(best, twinBest, "the same seed prices the same");
    }

    @Test
    void takingItBackRestoresManualPricing() {
        AdmissionDelegate.delegate(game, preston, Goal.BEST_GATE, game.getGameDate());
        assertTrue(AdmissionDelegate.isDelegated(game, preston));
        AdmissionDelegate.takeBack(game, preston);
        assertFalse(AdmissionDelegate.isDelegated(game, preston), "the secretary prices by hand again");
    }

    @Test
    void thePolicyAndGoalSurviveASaveRoundTrip() {
        AdmissionDelegate.delegate(game, preston, Goal.FILL_GROUND, game.getGameDate());
        assertNotNull(InboxDelegate.policyFor(game, preston, AdmissionDelegate.SCOPE, AdmissionDelegate.KEY),
                "the toggle wrote an admission policy");

        String text = SaveCodec.encode(game, "PRICE-AI", game.getGameDate());
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());

        List<DelegationPolicy> loaded = result.getGame().getDelegationPolicies();
        DelegationPolicy found = null;
        for (DelegationPolicy p : loaded) {
            if (AdmissionDelegate.SCOPE.equals(p.getScope()) && AdmissionDelegate.KEY.equals(p.getKey())) {
                found = p;
            }
        }
        assertNotNull(found, "the admission policy is on the loaded save");
        assertEquals(DelegationPolicy.ROLE_COMMITTEE, found.getRole());
        Club reloaded = result.getGame().getCurrentClub();
        assertTrue(AdmissionDelegate.isDelegated(result.getGame(), reloaded), "it still governs the loaded club");
        assertEquals(Goal.FILL_GROUND, AdmissionDelegate.goalOf(reloaded), "and the goal rode the save");
    }
}
