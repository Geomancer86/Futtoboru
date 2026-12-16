package com.rndmodgames.futtoboru.engine.fans;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeMover;
import com.rndmodgames.futtoboru.data.ExpectedGate;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.finances.GateBook;
import com.rndmodgames.futtoboru.engine.finances.LeagueGate;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/** FAN-02: the supporters' mood reaches the gate (a modest band) and the committee's judgement, for every club. */
@Tag("slow") // D111: 17 s, over the 2 s of a per-merge test
class SupportersReachTests extends BaseTest {

    private SaveGame game;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
    }

    private static void mood(Club club, int mood) {
        Supporters.of(club).setMood(mood);
    }

    private double crowd(Club club) {
        Match m = new Match();
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(club.getId());
        return LeagueGate.crowdFactor(game, m);
    }

    @Test
    void theBandIsModestAndEvenAtAnEvenMood() {
        assertEquals(1.0, Supporters.crowdFactor(50), 1e-9);
        assertEquals(1.0 + Supporters.CROWD_BAND, Supporters.crowdFactor(100), 1e-9);
        assertEquals(1.0 - Supporters.CROWD_BAND, Supporters.crowdFactor(0), 1e-9);
        assertTrue(Supporters.crowdFactor(70) > Supporters.crowdFactor(55));
        assertTrue(Supporters.crowdFactor(20) < Supporters.crowdFactor(45));
        assertEquals(1.0, Supporters.crowdFactor((Club) null));
    }

    @Test
    void aHappyCrowdRaisesTheGateAndAnAngryOneLowersItWithinTheBand() {
        Club club = game.getCurrentClub();
        mood(club, 50);
        double even = crowd(club);
        mood(club, 90);
        double happy = crowd(club);
        mood(club, 10);
        double angry = crowd(club);
        assertTrue(happy > even && even > angry, happy + " " + even + " " + angry);
        assertTrue(happy <= 1.0 + Supporters.CROWD_BAND + 1e-9 && angry >= 1.0 - Supporters.CROWD_BAND - 1e-9);
    }

    @Test
    void theForecastOfTheGateFollowsTheMoodToo() {
        Club club = game.getCurrentClub();
        mood(club, 50);
        ExpectedGate even = GateBook.forecastKind(game, club, Match.LEAGUE_MATCH);
        mood(club, 5);
        ExpectedGate angry = GateBook.forecastKind(game, club, Match.LEAGUE_MATCH);
        mood(club, 95);
        ExpectedGate happy = GateBook.forecastKind(game, club, Match.LEAGUE_MATCH);
        assertTrue(angry.getLow().compareTo(even.getLow()) < 0, "an angry crowd stays away");
        assertTrue(happy.getLow().compareTo(even.getLow()) > 0, "a happy crowd comes");
    }

    @Test
    void anAiClubHasTheSameRule() {
        Club ai = null;
        for (Club c : game.getAllClubs()) {
            if (!c.getId().equals(game.getCurrentClub().getId())) {
                ai = c;
                break;
            }
        }
        mood(ai, 100);
        assertEquals(1.0 + Supporters.CROWD_BAND, crowd(ai), 1e-9);
        mood(ai, 0);
        assertEquals(1.0 - Supporters.CROWD_BAND, crowd(ai), 1e-9);
        assertEquals(Supporters.crowdFactor(ai), crowd(ai), 1e-9);
    }

    @Test
    void theSecretaryReadsTheCrowdAsWordsAndStarsAndTheMoversHaveWords() {
        Club club = game.getCurrentClub();
        mood(club, 15);
        String low = Supporters.gateLine(club);
        assertTrue(low.contains(LanguageModLoader.getValue("supporters_mood_0")), low);
        assertTrue(low.contains("%"), low);
        mood(club, 90);
        assertTrue(Supporters.gateLine(club).contains(LanguageModLoader.getValue("supporters_mood_4")));
        mood(club, 50);
        assertFalse(Supporters.gateLine(club).contains("%"), "an even crowd moves nothing");
        for (String cause : new String[] { CommitteeMover.SUPPORTERS_WARM, CommitteeMover.SUPPORTERS_CROSS }) {
            String key = "committee_mover_" + cause;
            assertFalse(LanguageModLoader.getValue(key).isBlank());
            assertFalse(LanguageModLoader.getValue(key).equals(key), key);
        }
    }
}
