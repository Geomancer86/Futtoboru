package com.rndmodgames.futtoboru.engine.foreign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.AiSquad;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/** W65-10: the Java loader accepts {@code aiOnly} and {@code stars} on a club record, and the stars reach the squad. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class AiSquadsDataTests {

    private static GameData withAiClub(String stars) {
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        return GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                String text = base.read(path);
                if (path.equals("core/clubs.json")) {
                    return text.replaceFirst("\"id\": \"preston-north-end\",",
                            "\"id\": \"preston-north-end\", \"aiOnly\": true, \"stars\": " + stars + ",");
                }
                return text;
            }

            @Override
            public List<String> listJson(String folder) {
                return base.listJson(folder);
            }

            @Override
            public List<String> listFolders() {
                return base.listFolders();
            }
        });
    }

    @Test
    void anAiOnlyClubWithStarsLoadsAndItsSquadIsBuiltAroundThem() {
        GameData data = withAiClub("[\"fred-dewhurst-1863\"]");
        assertEquals("", data.getReport().errorsText());
        List<AiSquads.Star> stars = AiSquads.starsOf(data, "preston-north-end");
        assertEquals(1, stars.size());
        assertEquals("fred-dewhurst-1863", stars.get(0).personId());
        assertEquals("Dewhurst", stars.get(0).lastName());
        assertTrue(AiSquads.starsOf(data, "everton").isEmpty(), "a played club has no AI stars");

        SaveGame game = new SaveGame();
        AiSquads.Names names = new AiSquads.Names(List.of("Fred", "Jack", "Bob"), List.of("Ross", "Gordon", "Ward"));
        AiSquad squad = AiSquads.ensure(game, RandomSource.seeded(1888), data, "football-league", "1888-89",
                "preston-north-end", names);
        assertEquals("fred-dewhurst-1863", squad.getMen().get(0).getPersonId());
        assertFalse(squad.getMen().get(0).isGenerated());
        assertEquals(AiSquads.SQUAD_SIZE, squad.getMen().size());
    }
}
