package com.rndmodgames.futtoboru.system.generators;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerAttributeSnapshot;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.save.SaveMigrations;

/**
 * FUT-03 IQ-01 / IQ-02: the Football sense attribute ({@code footballIq}, MATCH_AI_HYBRID.md section 10): derivation
 * without dice, the generator and the rating profile set it, the snapshot keeps it (older snapshots read it back as
 * derived) and the v3 -> v4 save step fills it.
 */
class FootballIqTests {

    private static final LocalDateTime DAY = LocalDateTime.of(1888, 9, 8, 0, 0);

    @Test
    void derivationWeightsAndBandEdges() {
        assertEquals(10f, PlayerAttributeGenerator.deriveFootballIq(10f, 10f, 10f, 10f));
        assertEquals(10f, PlayerAttributeGenerator.deriveFootballIq(null, null, null, null), "missing counts as 10");
        assertEquals(3f, PlayerAttributeGenerator.deriveFootballIq(3f, 3f, 3f, 3f));
        assertEquals(23f, PlayerAttributeGenerator.deriveFootballIq(23f, 23f, 23f, 23f));
        // perception weighs most: 35*20 + 25*10 + 20*10 + 20*10 = 1350 -> 14 (rounded half up)
        assertEquals(14f, PlayerAttributeGenerator.deriveFootballIq(20f, 10f, 10f, 10f));
        // positioning 25 %: 35*10 + 25*20 + 400 = 1250 -> 13 (half up)
        assertEquals(13f, PlayerAttributeGenerator.deriveFootballIq(10f, 20f, 10f, 10f));
        // teamwork and concentration 20 % each: 1200 -> 12
        assertEquals(12f, PlayerAttributeGenerator.deriveFootballIq(10f, 10f, 20f, 10f));
        assertEquals(12f, PlayerAttributeGenerator.deriveFootballIq(10f, 10f, 10f, 20f));
        // clamped to the scale
        assertEquals(23f, PlayerAttributeGenerator.deriveFootballIq(30f, 30f, 30f, 30f));
        assertEquals(3f, PlayerAttributeGenerator.deriveFootballIq(0f, 0f, 0f, 0f));
    }

    @Test
    void generatedPlayersCarryTheDerivedValue() {
        Futtoboru game = new Futtoboru(1888L);
        PlayerGenerator generator = new PlayerGenerator(game);
        List<Float> values = new ArrayList<>();
        for (long id = 1; id <= 40; id++) {
            Player p = generator.generateRandomPlayer(person(id));
            assertNotNull(p.getFootballIq());
            assertEquals(PlayerAttributeGenerator.deriveFootballIq(p.getPerception(), p.getPositioning(),
                    p.getTeamwork(), p.getConcentration()), p.getFootballIq(), "no dice: the derivation");
            values.add(p.getFootballIq());
        }
        assertTrue(values.stream().distinct().count() > 1, "not everyone the same: " + values);

        // same seed, same men (the derivation adds no draw, so every other attribute is as before)
        PlayerGenerator again = new PlayerGenerator(new Futtoboru(1888L));
        for (long id = 1; id <= 40; id++) {
            assertEquals(values.get((int) id - 1), again.generateRandomPlayer(person(id)).getFootballIq());
        }
    }

    @Test
    void theRatingProfileReDerivesItAfterTheRoles() {
        Player plain = new Player();
        Player clever = new Player();
        RatingProfile.apply(plain, Position.HALF_BACK, 3, Collections.emptyList(), RandomSource.seeded(7L));
        RatingProfile.apply(clever, Position.HALF_BACK, 3, List.of("clever-passer", "captain-leader"),
                RandomSource.seeded(7L));
        for (Player p : new Player[] { plain, clever }) {
            assertEquals(PlayerAttributeGenerator.deriveFootballIq(p.getPerception(), p.getPositioning(),
                    p.getTeamwork(), p.getConcentration()), p.getFootballIq());
        }
        assertTrue(clever.getFootballIq() >= plain.getFootballIq(),
                "the roles lift it: " + clever.getFootballIq() + " vs " + plain.getFootballIq());
    }

    @Test
    void theSnapshotKeepsItAndOlderSnapshotsDeriveIt() {
        Player player = new Player();
        Person person = new Person();
        person.setId(5L);
        person.setBirthDate(DAY.minusYears(24));
        player.setPerson(person);
        player.setPerception(18f);
        player.setPositioning(14f);
        player.setTeamwork(12f);
        player.setConcentration(9f);
        player.setFootballIq(19f);
        PlayerAttributeSnapshot snapshot = PlayerAttributeSnapshot.fromPlayer(player, DAY, "WEEKLY");
        assertEquals(19f, snapshot.getFootballIq());
        assertEquals(19f, snapshot.getAttributeValue("footballIq"));

        snapshot.setFootballIq(null); // a snapshot from a save before FUT-03
        assertEquals(PlayerAttributeGenerator.deriveFootballIq(18f, 14f, 12f, 9f),
                snapshot.getAttributeValue("footballIq"));
    }

    @Test
    void theSaveStepDerivesAMissingValueAndKeepsAPresentOne() {
        JsonValue root = new JsonReader().parse("{\"saveVersion\":3,\"players\":["
                + "{\"id\":1,\"perception\":20,\"positioning\":10,\"teamwork\":10,\"concentration\":10},"
                + "{\"id\":2},"
                + "{\"id\":3,\"perception\":5,\"footballIq\":21}]}");
        SaveMigrations.addFootballIq(root, null);
        JsonValue p = root.get("players").child;
        assertEquals(14, p.getInt("footballIq"));
        assertEquals(10, p.next.getInt("footballIq"), "no attributes saved: the mean");
        assertEquals(21, p.next.next.getInt("footballIq"), "an existing value stays");
        assertTrue(SaveMigrations.steps().containsKey(3), "the v3 -> v4 step is registered");
    }

    private static Person person(long id) {
        Person person = new Person();
        person.setId(id);
        person.setName("Gen");
        person.setLastname("Player" + id);
        person.setBirthDate(DAY.minusYears(18 + id % 15));
        return person;
    }
}
