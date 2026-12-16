package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.RatingBasis;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.data.GameData;

/** RAT-E8 (D46/D62): the loader keeps where each rating came from: hand, evidence (with its counted facts) or prior. */
@Tag("slow") // D111: 11 s, over the 2 s of a per-merge test
class RatingBasisLoaderTests {

    private static final String SQUADS = "core/seasons/1888-89/squads.json";

    @Test
    void shippedHandRatedMenKeepAHandBasisAndUnratedOnesNone() {
        GameData data = GameData.loadDefault();
        assertEquals("", data.getReport().errorsText());
        DatabaseLoader.load(data, RandomSource.seeded(1888));
        Player dewhurst = player("preston-north-end", "fred-dewhurst-1863");
        assertNotNull(dewhurst.getRatingBasis(), "a hand-rated man says so");
        assertEquals(RatingBasis.Kind.HAND, dewhurst.getRatingBasis().kind());
        int hand = 0;
        for (Club c : DatabaseLoader.getInstance().getClubs()) {
            for (Player p : c.getPlayers()) {
                if (p.getRatingBasis() != null) {
                    assertEquals(RatingBasis.Kind.HAND, p.getRatingBasis().kind(), "shipped data is all hand-rated");
                    hand++;
                }
            }
        }
        assertTrue(hand > 100, "hand men: " + hand);
    }

    @Test
    void anEvidencePackKeepsTheCountedFactsAndGivesTheUnratedManThePrior() {
        GameData data = GameData.load(withSquads(evidenceSquads()));
        assertEquals("", data.getReport().errorsText());
        DatabaseLoader.load(data, RandomSource.seeded(1888));
        RatingBasis drummond = player("preston-north-end", "george-drummond-1865").getRatingBasis();
        assertEquals(RatingBasis.Kind.EVIDENCE, drummond.kind());
        assertEquals(0.62, drummond.r(), 1e-9);
        assertEquals(0.8, drummond.confidence(), 1e-9);
        assertEquals(12, drummond.leagueApps());
        assertEquals(4, drummond.cupApps());
        assertEquals(0, drummond.leagueGoals());
        assertEquals(3, drummond.caps());
        assertTrue(drummond.captain());
        RatingBasis jack = player("preston-north-end", "jack-edwards-1867").getRatingBasis();
        assertEquals(RatingBasis.Kind.PRIOR, jack.kind());
        assertEquals(0.0, jack.confidence(), 1e-9, "the prior is c = 0");
        assertFalse(jack.hasFacts());
        assertEquals(RatingBasis.Kind.HAND, player("preston-north-end", "fred-dewhurst-1863").getRatingBasis().kind());
        assertNull(player("preston-north-end", "no-such-man").getRatingBasis());
    }

    @Test
    void anEntryWithoutAnEvidenceObjectLoadsAsBefore() {
        GameData data = GameData.load(withSquads(evidenceSquads().replace("\"evidence\": { \"leagueApps\": 12, \"cupApps\": 4,"
                + " \"leagueGoals\": 0, \"caps\": 3, \"captain\": true },", "")));
        assertEquals("", data.getReport().errorsText());
        DatabaseLoader.load(data, RandomSource.seeded(1888));
        RatingBasis b = player("preston-north-end", "george-drummond-1865").getRatingBasis();
        assertEquals(RatingBasis.Kind.EVIDENCE, b.kind());
        assertFalse(b.hasFacts());
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static String evidenceSquads() {
        return new GameData.ClasspathSource("gamedata").read(SQUADS)
                .replace("\"george-drummond-1865\": { \"tier\": 2,", "\"george-drummond-1865\": { \"R\": 0.62, \"confidence\": 0.8,"
                        + " \"evidence\": { \"leagueApps\": 12, \"cupApps\": 4, \"leagueGoals\": 0, \"caps\": 3, \"captain\": true },")
                .replaceAll("(?m)^\\s*\"jack-edwards-1867\": \\{ \"tier\": 1,.*\\R", "");
    }

    /** @return the man of that club, or a fresh man with no basis when the id is not in the squad (the last test line) */
    private static Player player(String club, String personId) {
        Club c = DatabaseLoader.getInstance().getClubByDataId(club);
        assertNotNull(c, club);
        for (Player p : c.getPlayers()) {
            if (personId.equals(p.getPerson().getDataId())) {
                return p;
            }
        }
        if (personId.startsWith("no-such")) {
            return new Player();
        }
        throw new AssertionError(personId + " not in " + club);
    }

    private static GameData.Source withSquads(String squads) {
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        return new GameData.Source() {
            @Override
            public String read(String path) {
                return path.equals(SQUADS) ? squads : base.read(path);
            }

            @Override
            public List<String> listJson(String folder) {
                return base.listJson(folder);
            }

            @Override
            public List<String> listFolders() {
                return base.listFolders();
            }
        };
    }
}
