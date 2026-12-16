package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.generators.RatingProfile;

/**
 * RAT-E5 (D62, docs/design/RATINGS_FROM_EVIDENCE.md 3.2 and 3.4): in a squad with evidence-scored entries (R) a man
 * without a row gets the c = 0 prior; a tier-only squad keeps the RAT-02 coin. Fixed seeds.
 */
@Tag("slow") // D111: 19 s, over the 2 s of a per-merge test
class RatingPriorTests {

    private static final String SQUADS = "core/seasons/1888-89/squads.json";

    @Test
    void priorIsClubPositionMeanLessStepWithAFloorAndAFlatStatusPriorForThinLines() {
        assertEquals(0.55, RatingProfile.priorR(List.of(0.6, 0.7, 0.8), false), 1e-9, "mean 0.7 less 0.15");
        assertEquals(0.15, RatingProfile.priorR(List.of(0.2, 0.25, 0.3), false), 1e-9, "floored at 0.15");
        assertEquals(0.35, RatingProfile.priorR(List.of(0.9, 0.9), false), 1e-9, "two men: the professional flat prior");
        assertEquals(0.25, RatingProfile.priorR(List.of(0.9, 0.9), true), 1e-9, "two men: the amateur flat prior");
        assertEquals(0.35, RatingProfile.priorR(null, false), 1e-9);
        assertEquals(0.25, RatingProfile.priorR(Collections.emptyList(), true), 1e-9);
        // status matters only on a thin line: three men or more speak for the club whatever its status
        assertEquals(RatingProfile.priorR(List.of(0.6, 0.7, 0.8), false), RatingProfile.priorR(List.of(0.6, 0.7, 0.8), true));
    }

    @Test
    void anEvidencePackGivesTheUnratedManTheC0PriorAndLeavesOtherClubsAlone() {
        List<String> before = fingerprints(GameData.loadDefault());
        GameData data = GameData.load(withSquads(evidenceSquads()));
        List<String> after = fingerprints(data);
        // jack-edwards (left wing, no row now): the prior of a professional club's thin line, R 0.35 through applyContinuous
        Player jack = player(data, "preston-north-end", "jack-edwards-1867");
        Player expected = new Player();
        RatingProfile.applyContinuous(expected, jack.getPosition(), RatingProfile.PRIOR_PRO,
                RatingProfile.ageOn(data.get(GameData.PERSON, "jack-edwards-1867").str("born"), 1888), Collections.emptyList(),
                RandomSource.seeded(1888).fork("player:" + jack.getId()).fork("rating"));
        assertEquals(expected.getSpeed(), jack.getSpeed(), 0.001);
        assertEquals(expected.getKicking(), jack.getKicking(), 0.001);
        assertEquals(expected.getDribbling(), jack.getDribbling(), 0.001);
        // every other club is a tier-only squad: its men are exactly as in the shipped pack
        for (int i = 0; i < before.size(); i++) {
            if (!before.get(i).startsWith("preston-north-end|")) {
                assertEquals(before.get(i), after.get(i), "club " + i);
            }
        }
    }

    @Test
    void aTierOnlyPackKeepsTheCoinAndTheFlagTurnsRatingsOff() {
        // the rated man with a tier: the coin pack is the shipped one, and a second load is identical
        assertEquals(fingerprints(GameData.loadDefault()), fingerprints(GameData.loadDefault()));
        GameData data = GameData.load(withSquads(evidenceSquads()));
        String on = fingerprints(data).stream().filter(s -> s.startsWith("preston-north-end|")).findFirst().get();
        System.setProperty("futtoboru.ratings", "off");
        try {
            String off = fingerprints(data).stream().filter(s -> s.startsWith("preston-north-end|")).findFirst().get();
            assertNotEquals(on, off, "off: no ratings, no prior, the generated men");
        } finally {
            System.clearProperty("futtoboru.ratings");
        }
    }

    // ------------------------------------------------------------------------------------------------ helpers

    /** The shipped Preston squad with George Drummond scored from evidence (R) and Jack Edwards without a row. */
    private static String evidenceSquads() {
        return new GameData.ClasspathSource("gamedata").read(SQUADS)
                .replace("\"george-drummond-1865\": { \"tier\": 2,", "\"george-drummond-1865\": { \"R\": 0.62, \"confidence\": 0.8,")
                .replaceAll("(?m)^\\s*\"jack-edwards-1867\": \\{ \"tier\": 1,.*\\R", "");
    }

    private static Player player(GameData data, String club, String personId) {
        assertEquals("", data.getReport().errorsText());
        DatabaseLoader.load(data, RandomSource.seeded(1888));
        Club c = DatabaseLoader.getInstance().getClubByDataId(club);
        assertNotNull(c);
        for (Player p : c.getPlayers()) {
            if (personId.equals(p.getPerson().getDataId())) {
                return p;
            }
        }
        throw new AssertionError(personId + " not in " + club);
    }

    private static List<String> fingerprints(GameData data) {
        DatabaseLoader.load(data, RandomSource.seeded(1888));
        List<String> out = new ArrayList<>();
        for (Club club : DatabaseLoader.getInstance().getClubs()) {
            StringBuilder sb = new StringBuilder(club.getDataId()).append('|');
            for (Player p : club.getPlayers()) {
                sb.append(p.getPerson().getDataId()).append(':').append(p.getSpeed()).append('/').append(p.getKicking())
                        .append('/').append(p.getTackling()).append('/').append(p.getShotStopping()).append('/')
                        .append(p.getDribbling()).append(';');
            }
            out.add(sb.toString());
        }
        return out;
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
