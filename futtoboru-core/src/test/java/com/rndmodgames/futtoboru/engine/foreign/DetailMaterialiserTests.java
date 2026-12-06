package com.rndmodgames.futtoboru.engine.foreign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.AiSquad;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Detail;

/** LD-07: Scores to Squads materialisation, one generator path for a league's rise and a club's cup entry. */
class DetailMaterialiserTests {

    private static final AiSquads.Names NAMES = new AiSquads.Names(List.of("Juan", "Pedro", "Luis", "Carlos"),
            List.of("Rocha", "Silva", "Cortes", "Lezcano"));
    private static final String LEAGUE = "test-t3-primera";
    private static final List<String> CLUBS = List.of("alpha", "beta", "gamma");

    private static List<AiSquad> raise(SaveGame game, long seed) {
        return DetailMaterialiser.raiseLeague(game, RandomSource.seeded(seed), null, LEAGUE, "1965", Detail.SCORES,
                Detail.SQUADS, CLUBS, c -> NAMES);
    }

    @Test
    void crossingUpIsFromBelowSquadsToSquadsOrMore() {
        assertTrue(DetailMaterialiser.crossesUp(Detail.SCORES, Detail.SQUADS));
        assertTrue(DetailMaterialiser.crossesUp(Detail.NAMES, Detail.FULL));
        assertFalse(DetailMaterialiser.crossesUp(Detail.SQUADS, Detail.QUICK));
        assertFalse(DetailMaterialiser.crossesUp(Detail.SQUADS, Detail.SCORES));
        assertFalse(DetailMaterialiser.crossesUp(null, Detail.SQUADS));
    }

    @Test
    void sameSeedSameSquadsSavedOnce() {
        SaveGame a = new SaveGame();
        SaveGame b = new SaveGame();
        List<AiSquad> first = raise(a, 1965);
        assertEquals(CLUBS.size(), first.size());
        assertEquals(first.toString(), raise(b, 1965).toString(), "same seed, same squads");
        assertEquals(CLUBS.size(), a.getAiSquads().size());
        List<AiSquad> again = raise(a, 999);
        assertSame(first.get(0), again.get(0), "a club already materialised keeps its men");
        assertEquals(CLUBS.size(), a.getAiSquads().size(), "saved once");
    }

    @Test
    void aMoveThatDoesNotCrossIntoSquadsMakesNothing() {
        SaveGame game = new SaveGame();
        assertTrue(DetailMaterialiser.raiseLeague(game, RandomSource.seeded(1), null, LEAGUE, "1965", Detail.NAMES,
                Detail.SCORES, CLUBS, c -> NAMES).isEmpty());
        assertTrue(DetailMaterialiser.raiseLeague(game, RandomSource.seeded(1), null, LEAGUE, "1965", Detail.SCORES,
                Detail.FULL, CLUBS, c -> NAMES).isEmpty(), "Full clubs are real records, built by the database");
        assertTrue(game.getAiSquads().isEmpty());
    }

    @Test
    void aT3ClubEnteringAEuropeanCupGetsTheSameSquadAsItsLeaguesRise() {
        SaveGame cup = new SaveGame();
        AiSquad entered = DetailMaterialiser.onEntry(cup, RandomSource.seeded(1965), null, Detail.SQUADS, LEAGUE,
                Detail.SCORES, "1965", "beta", NAMES);
        assertNotNull(entered);
        assertEquals(AiSquads.SQUAD_SIZE, entered.getMen().size());
        assertEquals(LEAGUE, entered.getLeague(), "forked by the club's own league, not the cup");
        assertEquals(1, cup.getAiSquads().size());

        SaveGame rise = new SaveGame();
        assertEquals(raise(rise, 1965).get(1).toString(), entered.toString(), "one generator path");

        // the league rises later: the entered club keeps its men, the others are made
        List<AiSquad> later = raise(cup, 1965);
        assertSame(entered, later.get(1));
        assertEquals(CLUBS.size(), cup.getAiSquads().size());
    }

    @Test
    void entryMakesNothingForACompetitionWithoutSquadsOrAFullClub() {
        SaveGame game = new SaveGame();
        assertNull(DetailMaterialiser.onEntry(game, RandomSource.seeded(1), null, Detail.SCORES, LEAGUE, Detail.SCORES,
                "1965", "alpha", NAMES));
        assertNull(DetailMaterialiser.onEntry(game, RandomSource.seeded(1), null, Detail.FULL, "english-fl",
                Detail.FULL, "1965", "everton", NAMES));
        assertTrue(game.getAiSquads().isEmpty());
    }
}
