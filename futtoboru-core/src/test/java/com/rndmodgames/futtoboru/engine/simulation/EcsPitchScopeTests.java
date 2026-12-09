package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;

/**
 * ENG-PITCH65: the ECS pitch (nets, markings) reads the scoped laws of every competition, not only the League, the FA
 * Cup and the Scottish ones.
 */
class EcsPitchScopeTests {

    private static final LocalDate BEFORE = LocalDate.of(1891, 8, 31);
    private static final LocalDate AFTER = LocalDate.of(1891, 9, 5);

    private static boolean nets(LocalDate day, String competition, String homeCountry) {
        return PitchParams.forEra(EcsMatchEngineAdapter.scopedEra(day, competition, homeCountry), 110, 70).nets();
    }

    @Test
    void everyKnownCompetitionHasNetsFrom1891() {
        for (String id : new String[] { "irish-league", "football-league-second",
                "football-league-third", "football-league-cup", "fa-charity-shield", "football-league-test-matches",
                "southern-league", "scottish-league-second", "scottish-league-cup",
                "argentine-first-league", "european-cup", "cup-winners-cup", "fairs-cup", "mitropa-cup",
                "copa-libertadores" }) {
            assertFalse(nets(BEFORE, id, null), "no nets before 1891-92: " + id);
            assertTrue(nets(AFTER, id, null), "nets from 1891-92: " + id);
        }
    }

    /** The Alliance has no record in the data: its league (made in play) gives the English country. */
    @Test
    void theAllianceInPlayTakesItsLeaguesCountry() {
        com.rndmodgames.futtoboru.data.Country england = new com.rndmodgames.futtoboru.data.Country();
        england.setDataId("england");
        com.rndmodgames.futtoboru.data.League alliance = new com.rndmodgames.futtoboru.data.League();
        alliance.setDataId("football-alliance");
        alliance.setCountry(england);
        com.rndmodgames.futtoboru.data.Authority body = new com.rndmodgames.futtoboru.data.Authority();
        body.setLeagues(new java.util.ArrayList<>(java.util.List.of(alliance)));
        com.rndmodgames.futtoboru.system.SaveGame save = new com.rndmodgames.futtoboru.system.SaveGame();
        save.addBody(body);
        com.rndmodgames.futtoboru.engine.era.EraRules.useGame(save);
        try {
            assertEquals("england", com.rndmodgames.futtoboru.engine.era.EraRules
                    .competitionScope("football-alliance")[0]);
            assertFalse(nets(BEFORE, "football-alliance", null), "no nets before 1891-92");
            assertTrue(nets(AFTER, "football-alliance", null), "an Alliance match of 1891-92");
        } finally {
            com.rndmodgames.futtoboru.engine.era.EraRules.useGame(null);
        }
    }

    @Test
    void aLeagueCupTieOf1965ReadsItsOwnScope() {
        LocalDate day = LocalDate.of(1965, 10, 20);
        assertTrue(nets(day, "football-league-cup", "england"));
        assertFalse(PitchParams.forEra(EcsMatchEngineAdapter.scopedEra(day, "football-league-cup", "england"), 110, 70)
                .markings().isEmpty(), "penalty area and spot");
    }

    @Test
    void aFriendlyReadsTheHomeCountryDefault() {
        assertTrue(nets(AFTER, null, "england"), "England friendly");
        assertTrue(nets(AFTER, null, "scotland"), "Scotland friendly");
        assertTrue(nets(AFTER, null, "ireland"), "Ireland friendly");
        assertFalse(nets(BEFORE, null, "england"), "none before 1891-92");
        assertFalse(nets(AFTER, null, "italy"), "no source for Italy yet: the era default");
        assertEquals(nets(AFTER, null, null), nets(AFTER, null, "italy"));
    }
}
