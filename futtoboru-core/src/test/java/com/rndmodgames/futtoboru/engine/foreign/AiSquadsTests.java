package com.rndmodgames.futtoboru.engine.foreign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.AiSquad;
import com.rndmodgames.futtoboru.data.AiSquadMan;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** W65-10: an AI-only club's squad, built around its sourced stars, seeded, saved once, strength from the men. */
class AiSquadsTests {

    private static final AiSquads.Names NAMES = new AiSquads.Names(
            List.of("Juan", "Pedro", "Luis", "Carlos", "Jorge", "Hector", "Walter", "Omar"),
            List.of("Rocha", "Goncalvez", "Caetano", "Forlan", "Cortes", "Lezcano", "Abbadie", "Silva"));

    private static final List<AiSquads.Star> STARS = List.of(
            new AiSquads.Star("alberto-spencer-1937", "Alberto", "Spencer", "1937-12-06", Position.CENTRE_FORWARD, null),
            new AiSquads.Star("pedro-rocha-1942", "Pedro", "Rocha", "1942-12-03", null, 0.9));

    private static AiSquad make(long seed) {
        return AiSquads.generate(RandomSource.seeded(seed), "uruguayan-primera-division", "1965", "penarol", STARS,
                NAMES);
    }

    @Test
    void theForkIsTheLeagueDetailStepName() {
        assertEquals("detail:uruguayan-primera-division:1965:squads",
                AiSquads.forkName("uruguayan-primera-division", "1965"));
    }

    @Test
    void sameSeedSameSquadAnotherSeedAnother() {
        assertEquals(make(1965).toString(), make(1965).toString());
        assertNotEquals(make(1965).toString(), make(1966).toString());
        // another club of the same league and season draws its own men
        AiSquad nacional = AiSquads.generate(RandomSource.seeded(1965), "uruguayan-primera-division", "1965",
                "nacional", List.of(), NAMES);
        assertNotEquals(make(1965).getMen().get(5).toString(), nacional.getMen().get(5).toString());
    }

    @Test
    void theSquadDoesNotDependOnWhatTheRootDrewBefore() {
        RandomSource used = RandomSource.seeded(1965);
        for (int i = 0; i < 50; i++) {
            used.nextDouble();
        }
        AiSquad after = AiSquads.generate(used, "uruguayan-primera-division", "1965", "penarol", STARS, NAMES);
        assertEquals(make(1965).toString(), after.toString());
    }

    @Test
    void sourcedStarsArePresentAndTheRestGeneratedToTheTemplate() {
        AiSquad squad = make(7);
        assertEquals(AiSquads.SQUAD_SIZE, squad.getMen().size());
        AiSquadMan spencer = squad.getMen().get(0);
        assertEquals("alberto-spencer-1937", spencer.getPersonId());
        assertEquals(Position.CENTRE_FORWARD, spencer.getPosition(), "a star keeps his own position");
        assertFalse(spencer.isGenerated());
        assertTrue(spencer.getR() >= AiSquads.STAR_LOW, "a star with no rating is drawn in the star band");
        AiSquadMan rocha = squad.getMen().get(1);
        assertEquals("pedro-rocha-1942", rocha.getPersonId());
        assertEquals(0.9, rocha.getR(), 1e-9, "a star's own rating is kept");
        assertNotNull(rocha.getPosition(), "a star with no position takes an open place");
        Map<Position, Integer> counts = new EnumMap<>(Position.class);
        int generated = 0;
        for (AiSquadMan m : squad.getMen()) {
            counts.merge(m.getPosition(), 1, Integer::sum);
            if (m.isGenerated()) {
                generated++;
                assertTrue(m.getPersonId() == null);
                assertTrue(NAMES.first().contains(m.getFirstName()) && NAMES.last().contains(m.getLastName()));
                int age = 1965 - Integer.parseInt(m.getBorn().substring(0, 4));
                assertTrue(age >= AiSquads.AGE_MIN && age <= AiSquads.AGE_MAX, m.toString());
                assertTrue(m.getR() >= 0 && m.getR() < 1, m.toString());
            }
        }
        assertEquals(AiSquads.SQUAD_SIZE - STARS.size(), generated);
        assertEquals(2, counts.get(Position.GOALKEEPER));
        assertEquals(2, counts.get(Position.CENTRE_FORWARD));
        assertEquals(6, counts.get(Position.HALF_BACK));
    }

    @Test
    void savedOnceAndIdenticalAfterSaveAndLoad() {
        SaveGame game = new SaveGame();
        AiSquad first = AiSquads.ensure(game, RandomSource.seeded(1965), "uruguayan-primera-division", "1965",
                "penarol", STARS, NAMES);
        // a second call, even on another seed or season, keeps the men already made
        AiSquad again = AiSquads.ensure(game, RandomSource.seeded(99), "uruguayan-primera-division", "1966",
                "penarol", List.of(), NAMES);
        assertSame(first, again);
        assertEquals(1, game.getAiSquads().size());

        String text = SaveCodec.encode(game, "AI squads", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult back = SaveCodec.decode(text);
        assertNotNull(back.getGame(), String.valueOf(back.getMessage()));
        SaveGame loaded = back.getGame();
        assertEquals(1, loaded.getAiSquads().size());
        AiSquad reloaded = AiSquads.find(loaded, "penarol");
        assertEquals(first.toString(), reloaded.toString());
        assertEquals(AiSquads.strength(first), AiSquads.strength(reloaded), 1e-12);
        // a loaded squad is never made again: ensure on the loaded game hands back the saved men
        assertSame(reloaded, AiSquads.ensure(loaded, RandomSource.seeded(1), "uruguayan-primera-division", "1965",
                "penarol", STARS, NAMES));
        // and the save text is stable through a second round trip
        assertEquals(text, SaveCodec.encode(loaded, "AI squads", LocalDateTime.of(2000, 1, 1, 0, 0)));
    }

    @Test
    void strengthFollowsTheSquad() {
        AiSquad squad = make(3);
        double before = AiSquads.strength(squad);
        assertTrue(before > 0 && before < 1);
        // the best eleven: raising a man in it raises the strength, a third keeper on the bench does not count
        AiSquadMan best = squad.getMen().get(0);
        best.setR(Math.min(0.999, best.getR() + 0.05));
        assertTrue(AiSquads.strength(squad) > before);
        double raised = AiSquads.strength(squad);
        squad.getMen().add(new AiSquadMan(null, "X", "Y", "1940-01-01", Position.GOALKEEPER, 0.0, true));
        assertEquals(raised, AiSquads.strength(squad), 1e-12);
        // a squad of stronger men is a stronger club
        AiSquad weak = AiSquads.generate(RandomSource.seeded(3), "l", "1965", "weak", List.of(), NAMES);
        for (AiSquadMan m : weak.getMen()) {
            m.setR(m.getR() * 0.5);
        }
        assertTrue(AiSquads.strength(weak) < AiSquads.strength(
                AiSquads.generate(RandomSource.seeded(3), "l", "1965", "weak", List.of(), NAMES)));
        assertEquals(0.0, AiSquads.strength(new AiSquad("none", "l", "1965")));
    }
}
