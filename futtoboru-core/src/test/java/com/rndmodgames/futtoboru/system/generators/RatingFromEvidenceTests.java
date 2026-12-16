package com.rndmodgames.futtoboru.system.generators;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * RAT-E4 (D62, docs/design/RATINGS_FROM_EVIDENCE.md 3.3 and 3.5): a squad rating may carry a continuous R (and its
 * confidence) instead of a tier. Fixed seeds throughout.
 */
@Tag("slow") // D111: 11 s, over the 2 s of a per-merge test
class RatingFromEvidenceTests {

    private static final List<String> ATTRS = Arrays.asList("acceleration", "speed", "stamina", "strength",
            "endurance", "jumping", "dexterity", "concentration", "courage", "determination", "leadership",
            "perception", "positioning", "teamwork", "passing", "kicking", "longShots", "trickShots", "heading",
            "oneTwos", "freeKicks", "cornerKicks", "penaltyKicks", "throwIns", "marking", "tackling", "shotStopping",
            "areaControl", "punching", "handToHand", "rushingOut", "areaPositioning", "dribbling", "footballIq");

    @Test
    void rSetsKeyCentreNinePlusTenRAndOthersThreeAndAHalfLower() {
        double keySum = 0;
        for (int seed = 0; seed < 300; seed++) {
            Player p = new Player();
            RatingProfile.applyContinuous(p, Position.HALF_BACK, 0.5, 25, Collections.emptyList(),
                    RandomSource.seeded(seed));
            // key centre 14, drawn +-2: 12..16; other centre 10.5: 9..13 after rounding
            assertTrue(p.getTackling() >= 12 && p.getTackling() <= 16, "tackling " + p.getTackling());
            assertTrue(p.getKicking() >= 9 && p.getKicking() <= 13, "kicking " + p.getKicking());
            keySum += p.getTackling();
        }
        assertEquals(14.0, keySum / 300, 0.3, "the key attributes centre on 9 + 10R");
        // the ends of the scale: R 0 is a key centre of 9, R 1 of 19
        Player low = new Player();
        RatingProfile.applyContinuous(low, Position.GOALKEEPER, 0, null, Collections.emptyList(), RandomSource.seeded(1));
        assertTrue(low.getShotStopping() >= 7 && low.getShotStopping() <= 11, "R 0 " + low.getShotStopping());
        Player top = new Player();
        RatingProfile.applyContinuous(top, Position.GOALKEEPER, 1, null, Collections.emptyList(), RandomSource.seeded(1));
        assertTrue(top.getShotStopping() >= 17 && top.getShotStopping() <= 21, "R 1 " + top.getShotStopping());
    }

    @Test
    void sameSeedSameManAnotherSeedAnotherMan() {
        Player a = continuous(0.72, 27, 11);
        Player b = continuous(0.72, 27, 11);
        assertEquals(fingerprint(a), fingerprint(b));
        assertNotEquals(fingerprint(a), fingerprint(continuous(0.72, 27, 12)));
    }

    @Test
    void ageStepMovesPhysicalAndMentalKeyAttributesOnly() {
        // forward: speed and acceleration are physical key attributes, kicking is technical
        Player young = continuous(0.6, 25, 5);
        Player old = continuous(0.6, 33, 5);
        assertEquals(young.getSpeed() - 2, old.getSpeed(), 0.001, "32-34: physical -2");
        assertEquals(young.getAcceleration() - 2, old.getAcceleration(), 0.001);
        assertEquals(young.getKicking(), old.getKicking(), 0.001, "technical: no step");
        assertEquals(young.getStamina(), old.getStamina(), 0.001, "not a key attribute of a forward: no step");
        // half back: positioning and teamwork are mental key attributes (+1 at 32-34), stamina physical (-2)
        Player h25 = new Player();
        Player h33 = new Player();
        RatingProfile.applyContinuous(h25, Position.HALF_BACK, 0.6, 25, Collections.emptyList(), RandomSource.seeded(5));
        RatingProfile.applyContinuous(h33, Position.HALF_BACK, 0.6, 33, Collections.emptyList(), RandomSource.seeded(5));
        assertEquals(h25.getPositioning() + 1, h33.getPositioning(), 0.001);
        assertEquals(h25.getStamina() - 2, h33.getStamina(), 0.001);
        // an unknown age takes no step (the 22-28 man)
        assertEquals(fingerprint(young), fingerprint(continuous(0.6, null, 5)));
        assertArrayEquals(new double[] { -1.5, -1.5 }, RatingProfile.ageStep(18));
        assertArrayEquals(new double[] { -0.5, -1.0 }, RatingProfile.ageStep(21));
        assertArrayEquals(new double[] { -1.0, 0.5 }, RatingProfile.ageStep(30));
        assertArrayEquals(new double[] { -3.0, 1.0 }, RatingProfile.ageStep(40));
    }

    @Test
    void ageOnIsFirstOfSeptemberAndPlaceholderYearsHaveNoAge() {
        assertEquals(25, RatingProfile.ageOn("1863-04-12", 1888));
        assertEquals(21, RatingProfile.ageOn("1866-10-01", 1888));
        assertNull(RatingProfile.ageOn("1865", 1888));
        assertNull(RatingProfile.ageOn("1865-03", 1888));
        assertNull(RatingProfile.ageOn(null, 1888));
    }

    @Test
    void thresholdsGiveFiveTiersAndTheirStars() {
        assertEquals(1, RatingProfile.tierOf(0));
        assertEquals(1, RatingProfile.tierOf(0.2));
        assertEquals(2, RatingProfile.tierOf(0.21));
        assertEquals(3, RatingProfile.tierOf(0.5));
        assertEquals(4, RatingProfile.tierOf(0.8));
        assertEquals(5, RatingProfile.tierOf(0.81));
        assertEquals(5, RatingProfile.tierOf(1));
        assertEquals(5, RatingProfile.tierOf(1.3), "clamped");
        for (int i = 0; i <= 1000; i++) {
            double r = i / 1000.0;
            assertEquals(RatingProfile.tierOf(r), PerceptionStars.band(r, RatingProfile.R_CUTS), "R " + r);
        }
        assertEquals(PerceptionStars.whole(3), RatingProfile.stars(0.5, null), "no confidence: whole stars");
        PerceptionStars.Rating sure = RatingProfile.stars(0.5, 1.0);
        assertTrue(sure.exact());
        assertEquals(6, sure.lo(), "the middle of tier 3 is three stars");
        PerceptionStars.Rating thin = RatingProfile.stars(0.5, 0.1);
        assertFalse(thin.exact(), "a thinly sourced man's stars are a range");
        assertTrue(thin.lo() < 6 && thin.hi() > 6);
        assertEquals("perceive_band_4", RatingProfile.tierWordKey(4));
    }

    @Test
    void squadRatingHandTierWinsAndRAloneDrives() {
        GameData.SquadRating hand = new GameData.SquadRating(4, List.of());
        assertFalse(hand.continuous());
        assertEquals(4, hand.tier());
        GameData.SquadRating both = new GameData.SquadRating(5, 0.3, 1.0, List.of());
        assertFalse(both.continuous(), "a hand tier wins over the script (L3)");
        assertEquals(5, both.tier());
        GameData.SquadRating r = new GameData.SquadRating(null, 0.62, 0.8, List.of());
        assertTrue(r.continuous());
        assertEquals(4, r.tier());
    }

    @Test
    void mixedEntriesLoadAndBadValuesAreErrors() {
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        String good = base.read("core/seasons/1888-89/squads.json")
                .replace("\"fred-dewhurst-1863\": { \"tier\": 5,", "\"fred-dewhurst-1863\": { \"tier\": 5, \"R\": 0.3, \"confidence\": 1,")
                .replace("\"george-drummond-1865\": { \"tier\": 2,", "\"george-drummond-1865\": { \"R\": 0.62, \"confidence\": 0.8,");
        GameData data = GameData.load(withSquads(base, good));
        assertEquals("", data.getReport().errorsText());
        Map<String, GameData.SquadRating> ratings = data.squadRatings(data.squadOf("preston-north-end"));
        assertEquals(5, ratings.get("fred-dewhurst-1863").tier());
        assertFalse(ratings.get("fred-dewhurst-1863").continuous());
        assertTrue(ratings.get("george-drummond-1865").continuous());
        assertEquals(0.62, ratings.get("george-drummond-1865").r(), 1e-9);
        assertEquals(0.8, ratings.get("george-drummond-1865").confidence(), 1e-9);
        assertEquals(1, ratings.get("jack-edwards-1867").tier(), "a plain hand entry unchanged");

        String bad = base.read("core/seasons/1888-89/squads.json")
                .replace("\"fred-dewhurst-1863\": { \"tier\": 5,", "\"fred-dewhurst-1863\": { \"R\": 1.2, \"confidence\": -0.1,")
                .replace("\"george-drummond-1865\": { \"tier\": 2,", "\"george-drummond-1865\": {");
        String errors = GameData.load(withSquads(base, bad)).getReport().errorsText();
        assertTrue(errors.contains("R 1.2 is outside 0-1"), errors);
        assertTrue(errors.contains("confidence -0.1 is outside 0-1"), errors);
        assertTrue(errors.contains("a rating needs a tier or an R"), errors);
    }

    /**
     * No seeded result of a hand entry may move: every shipped hand-rated man gets exactly the attributes the RAT-01
     * code (copied below, as it was before RAT-E4) gave him on the same seed. Re-pinned POS-91: season-1891-92 is the
     * first pack with evidence (R) entries, so those are skipped here (RAT-E4's own tests cover them).
     */
    @Test
    void everyShippedRatedManKeepsHisAttributes() {
        GameData data = GameData.loadDefault();
        int men = 0;
        for (DataRecord squad : data.records("squad", null)) {
            Map<String, Position> positions = data.squadPositions(squad);
            for (Map.Entry<String, GameData.SquadRating> e : data.squadRatings(squad).entrySet()) {
                GameData.SquadRating rating = e.getValue();
                if (rating.continuous()) {
                    continue;
                }
                long seed = e.getKey().hashCode() * 31L + men;
                Player now = new Player();
                Player before = new Player();
                RatingProfile.apply(now, positions.get(e.getKey()), rating.tier(), rating.roles(),
                        RandomSource.seeded(seed));
                rat01(before, positions.get(e.getKey()), rating.tier(), rating.roles(), RandomSource.seeded(seed));
                assertEquals(fingerprint(before), fingerprint(now), e.getKey());
                men++;
            }
        }
        assertTrue(men >= 100, "shipped rated men: " + men);
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static Player continuous(double r, Integer age, long seed) {
        Player p = new Player();
        RatingProfile.applyContinuous(p, Position.CENTRE_FORWARD, r, age, Collections.emptyList(),
                RandomSource.seeded(seed));
        return p;
    }

    private static void assertArrayEquals(double[] expected, double[] actual) {
        org.junit.jupiter.api.Assertions.assertArrayEquals(expected, actual, 1e-9);
    }

    private static String fingerprint(Player p) {
        List<String> out = new ArrayList<>();
        for (String attr : ATTRS) {
            out.add(attr + "=" + get(p, attr));
        }
        return String.join(",", out);
    }

    private static Object get(Player p, String attr) {
        try {
            Method m = Player.class.getMethod("get" + Character.toUpperCase(attr.charAt(0)) + attr.substring(1));
            return m.invoke(p);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(attr, e);
        }
    }

    private static void set(Player p, String attr, int value) {
        try {
            Player.class.getMethod("set" + Character.toUpperCase(attr.charAt(0)) + attr.substring(1), Float.class)
                    .invoke(p, (float) Math.min(23, Math.max(3, value)));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(attr, e);
        }
    }

    /** RAT-01's tier code as it stood before RAT-E4 (the reference the shipped data must still match). */
    private static void rat01(Player player, Position position, int tier, List<String> roles, RandomSource rng) {
        int[] t = RatingProfile.TIERS[Math.max(1, Math.min(5, tier)) - 1];
        List<String> key = RatingProfile.keyAttributes(position);
        for (String attr : ATTRS.subList(0, 32)) {
            boolean isKey = key.contains(attr);
            int lo = isKey ? t[0] : t[2];
            int hi = isKey ? t[1] : t[3];
            set(player, attr, lo + rng.nextInt(hi - lo + 1));
        }
        for (String role : roles) {
            List<String> attrs = RatingProfile.ROLES.get(role);
            if (attrs == null) {
                continue;
            }
            for (String attr : attrs) {
                int v = Math.round((Float) get(player, attr));
                set(player, attr, v + RatingProfile.ROLE_MIN + rng.nextInt(RatingProfile.ROLE_MAX - RatingProfile.ROLE_MIN + 1));
            }
        }
        player.setDribbling(PlayerAttributeGenerator.deriveDribbling(player.getDexterity(), player.getAcceleration(),
                player.getTrickShots(), player.getSpeed()));
        player.setFootballIq(PlayerAttributeGenerator.deriveFootballIq(player.getPerception(),
                player.getPositioning(), player.getTeamwork(), player.getConcentration()));
    }

    private static GameData.Source withSquads(GameData.Source base, String squads) {
        return new GameData.Source() {
            @Override
            public String read(String path) {
                return path.equals("core/seasons/1888-89/squads.json") ? squads : base.read(path);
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
