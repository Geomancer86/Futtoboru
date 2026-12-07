package com.rndmodgames.futtoboru.engine.regen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.RegenProfile;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePoolsAccess;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.RegenShare;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** RG-7: the New Game regen options reach the door (off: none; the share moves how many), keep their words and the save. */
class RegenOptionsTests extends BaseTest {

    private static final LocalDateTime START = LocalDateTime.of(1889, 5, 1, 0, 0);
    private static final int SEASON = 1889;

    private static SaveGame game() {
        SaveGame g = new SaveGame();
        TreeMap<String, Double> shape = new TreeMap<>();
        String[] attrs = RegenProfiles.SHAPE_ATTRIBUTES;
        for (int i = 0; i < attrs.length; i++) {
            shape.put(attrs[i], (double) ((i * 7) % 11 - 5));
        }
        RegenProfile r = new RegenProfile();
        r.setId("A:old-man-1860");
        r.setSource(RegenProfile.RECORD);
        r.setLabel("Template A:old-man-1860");
        r.setCountry("england");
        r.setBirthArea("lancashire");
        r.setEra(1888);
        r.setPosition(Position.RIGHT_WING.name());
        r.setShape(shape);
        r.setPeakR(0.8);
        r.setPeakAge(26);
        r.setTemperament(80.0);
        r.setConstitution(20.0);
        r.setFame(50);
        r.setPersonDataId("old-man-1860");
        List<RegenProfile> pool = new ArrayList<>();
        pool.add(r);
        g.setRegenProfiles(pool);
        return g;
    }

    /** how many of {@code count} generated men are regens (a fresh cooldown for each: the single template repeats) */
    private static int regens(SaveGame g, int count) {
        int n = 0;
        RandomSource root = RandomSource.seeded(77L);
        for (int i = 0; i < count; i++) {
            for (RegenProfile r : g.getRegenProfiles()) {
                r.setLastRegenSeason(null);
            }
            Candidate c = CandidatePoolsAccess.generated(g, "lancashire", SEASON, START,
                    root.fork("recruit:cand:" + SEASON + ":lancashire:" + i), Regens.Door.of(g));
            n += c.getPlayer().getPerson().getRegenOf() != null ? 1 : 0;
        }
        return n;
    }

    @Test
    void theDefaultsLeaveNoMarkAndReadAsOnAndSome() {
        SaveGame g = game();
        WorldOptions.recordRegens(g, true, RegenShare.SOME);
        assertTrue(g.getWorld().get(WorldOptions.REGENS) == null && g.getWorld().get(WorldOptions.REGEN_SHARE) == null);
        assertTrue(WorldOptions.regens(g));
        assertEquals(RegenShare.SOME, WorldOptions.regenShare(g));
        assertEquals(Regens.SHARE, RegenShare.DEFAULT.share(), 1e-9, "the default share is RG-5's");
        assertTrue(WorldOptions.regens(new SaveGame()), "an older save: on");
        assertFalse(WorldOptions.nonDefault(g).containsKey(WorldOptions.REGENS));
    }

    @Test
    void regensOffGivesNoDoorAndNoRegens() {
        SaveGame g = game();
        assertNotNull(Regens.Door.of(g));
        WorldOptions.recordRegens(g, false, RegenShare.SOME);
        assertNull(Regens.Door.of(g), "off: no door");
        assertEquals(0, regens(g, 200));
        assertEquals("off", WorldOptions.nonDefault(g).get(WorldOptions.REGENS));
    }

    @Test
    void theShareMovesHowManyMenAreRegens() {
        SaveGame g = game();
        WorldOptions.recordRegens(g, true, RegenShare.FEW);
        int few = regens(g, 400);
        WorldOptions.recordRegens(g, true, RegenShare.SOME);
        int some = regens(g, 400);
        WorldOptions.recordRegens(g, true, RegenShare.MOST);
        int most = regens(g, 400);
        assertTrue(few > 0 && few < some && some < most, few + " < " + some + " < " + most);
    }

    @Test
    void theWindowFollowsTheWorldSetting() {
        assertEquals(40, Regens.windowYears(WorldMode.HISTORICAL));
        assertEquals(80, Regens.windowYears(WorldMode.LIVING_HISTORY));
        assertEquals(0, Regens.windowYears(WorldMode.SANDBOX));
    }

    @Test
    void theOptionsSurviveASaveRoundTrip() {
        SaveGame g = game();
        WorldOptions.recordRegens(g, false, RegenShare.MOST);
        LoadResult back = SaveCodec.decode(SaveCodec.encode(g, "RG-7", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertTrue(back.isLoaded(), back.toString());
        assertFalse(WorldOptions.regens(back.getGame()));
        assertEquals(RegenShare.MOST, WorldOptions.regenShare(back.getGame()));
        assertNull(Regens.Door.of(back.getGame()), "still no door after loading");
    }

    @Test
    void likenessIsOneForTheSameShapeAndLowForTheOpposite() {
        RegenProfile t = game().getRegenProfiles().get(0);
        com.rndmodgames.futtoboru.data.Player same = new com.rndmodgames.futtoboru.data.Player();
        // a man drawn on the template's own shape: mean 12 plus the shape
        for (String a : RegenProfiles.SHAPE_ATTRIBUTES) {
            Double s = t.getShape().get(a);
            if (s != null && !Regens.DERIVED.contains(a)) {
                Regens.set(same, a, (float) (12 + s));
            }
        }
        Double like = Regens.likeness(same, t);
        assertNotNull(like);
        assertTrue(like > 0.9, "alike: " + like);
        assertEquals(5, Regens.likenessBand(like));
        assertEquals(1, Regens.likenessBand(-0.5));
        assertTrue(Regens.likenessStars(like, true).exact());
        assertFalse(Regens.likenessStars(0.5, false).exact(), "an outsider is not sure");
    }

    @Test
    void pressHypeDefaultsOnLeavesNoMarkAndSurvivesASave() {
        SaveGame g = game();
        WorldOptions.recordHype(g, true);
        assertTrue(WorldOptions.hype(g) && WorldOptions.hype(new SaveGame()) && g.getWorld().get(WorldOptions.HYPE) == null);
        assertFalse(WorldOptions.nonDefault(g).containsKey(WorldOptions.HYPE));
        WorldOptions.recordHype(g, false);
        assertEquals("off", WorldOptions.nonDefault(g).get(WorldOptions.HYPE));
        LoadResult back = SaveCodec.decode(SaveCodec.encode(g, "RG-7b", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertTrue(back.isLoaded(), back.toString());
        assertFalse(WorldOptions.hype(back.getGame()));
        assertFalse(Hype.enabled(back.getGame()));
    }
}
