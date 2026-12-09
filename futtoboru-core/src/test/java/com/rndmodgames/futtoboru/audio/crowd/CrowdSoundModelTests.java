package com.rndmodgames.futtoboru.audio.crowd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.audio.AudioCues;
import com.rndmodgames.futtoboru.audio.CrowdEras;
import com.rndmodgames.futtoboru.audio.crowd.CrowdSoundModel.CueRequest;
import com.rndmodgames.futtoboru.audio.crowd.CrowdSoundModel.Side;
import com.rndmodgames.futtoboru.audio.crowd.CrowdSoundModel.Trigger;

/** SND-06: the pure crowd model (MATCH_SOUND §2). */
class CrowdSoundModelTests {

    private static final CrowdEras ERAS = CrowdEras.loadShipped();
    private static final CrowdEras.Era E1888 = ERAS.forSeason(1888);
    private static final CrowdEras.Era E1965 = ERAS.forSeason(1965);

    private static CrowdSoundModel model(CrowdEras.Era era, int gate, boolean neutral) {
        CrowdSoundModel m = new CrowdSoundModel(era, 42L);
        m.setGround(gate, 50000, neutral, false);
        m.update(0);
        return m;
    }

    private static Optional<CueRequest> cue(List<CueRequest> cues, String id) {
        return cues.stream().filter(c -> c.cueId().equals(id)).findFirst();
    }

    @Test
    void bigGateIsLouderThanSmallGate() {
        CrowdSoundModel big = model(E1965, 40000, false);
        CrowdSoundModel small = model(E1965, 4000, false);
        assertEquals(1f, big.gateGain(), 1e-5);
        assertEquals((float) Math.sqrt(0.1), small.gateGain(), 1e-5);
        assertTrue(big.layers().murmur() > 2.5f * small.layers().murmur());
        CrowdSoundModel empty = model(E1965, 10, false);
        assertEquals(0.15f, empty.gateGain(), 1e-5, "floor");
    }

    @Test
    void homeGoalRoarsAwayGoalGroansWithSmallAwayCheer() {
        CrowdSoundModel m = model(E1888, 10000, false);
        m.setMatchState(30, 1, 1);
        List<CueRequest> home = m.onEvent(Trigger.GOAL, Side.HOME, 1000);
        CueRequest roar = cue(home, AudioCues.ROAR).orElseThrow();
        assertEquals(Side.HOME, roar.end());
        assertTrue(cue(home, AudioCues.APPLAUSE).isPresent());
        assertTrue(home.stream().allMatch(c -> c.gain() <= roar.gain()), "roar is the loudest");

        CrowdSoundModel n = model(E1888, 10000, false);
        n.setMatchState(30, 1, 1);
        List<CueRequest> away = n.onEvent(Trigger.GOAL, Side.AWAY, 1000);
        CueRequest groan = cue(away, AudioCues.GROAN).orElseThrow();
        CueRequest cheer = cue(away, AudioCues.AWAY_CHEER).orElseThrow();
        assertFalse(cue(away, AudioCues.ROAR).isPresent());
        assertEquals(Side.HOME, groan.end());
        assertEquals(Side.AWAY, cheer.end());
        assertEquals(0.95f, groan.gain(), 1e-5);
        assertTrue(cheer.gain() > 0f && cheer.gain() < 0.2f * groan.gain(), "small away cheer " + cheer.gain());
    }

    @Test
    void lateEqualiserSwingIs156AndCupIsCapped() {
        CrowdSoundModel m = model(E1965, 40000, false);
        m.setMatchState(85, 0, 1);
        assertEquals(1.56f, m.swing(Side.HOME), 1e-5);
        assertEquals(1.0f, m.swing(Side.AWAY) / 1.2f, 1e-5, "away going 2-0 up late: late only");
        m.setMatchState(20, 0, 2);
        assertEquals(1.0f, m.swing(Side.HOME), 1e-5, "early, still losing");
        m.setGround(40000, 50000, false, true);
        m.setMatchState(85, 0, 1);
        assertEquals(1.6f, m.swing(Side.HOME), 1e-5, "cap");
    }

    @Test
    void foulAgainstHomeIsBooedFromTheHomeEnd() {
        CrowdSoundModel m = model(E1888, 10000, false);
        List<CueRequest> cues = m.onEvent(Trigger.FOUL, Side.HOME, 500);
        CueRequest boo = cue(cues, AudioCues.BOO).orElseThrow();
        assertEquals(Side.HOME, boo.end());
        assertEquals(0.95f * 0.8f, boo.gain(), 1e-5);
        CueRequest awayBoo = cue(m.onEvent(Trigger.FOUL, Side.AWAY, 900), AudioCues.BOO).orElseThrow();
        assertTrue(awayBoo.gain() < 0.1f * boo.gain());
    }

    @Test
    void neutralGroundSplitsFiftyFifty() {
        CrowdSoundModel m = model(E1888, 10000, true);
        assertEquals(0.5f, m.homeShare(), 1e-6);
        m.setMatchState(30, 0, 0);
        List<CueRequest> away = m.onEvent(Trigger.GOAL, Side.AWAY, 1000);
        assertEquals(0.5f, cue(away, AudioCues.GROAN).orElseThrow().gain(), 1e-5);
        assertEquals(0.5f * 1.3f, cue(away, AudioCues.AWAY_CHEER).orElseThrow().gain(), 1e-5);
        CueRequest homeBoo = cue(m.onEvent(Trigger.FOUL, Side.HOME, 2000), AudioCues.BOO).orElseThrow();
        CueRequest awayBoo = cue(m.onEvent(Trigger.FOUL, Side.AWAY, 3000), AudioCues.BOO).orElseThrow();
        assertEquals(homeBoo.gain(), awayBoo.gain(), 1e-6);
    }

    @Test
    void noChantIn1888ButChantIn1965() {
        assertFalse(E1888.hasLayer(AudioCues.CHANT));
        CrowdSoundModel old = model(E1888, 10000, false);
        old.update(1000);
        assertEquals(0f, old.layers().chant());
        CrowdSoundModel sixties = model(E1965, 40000, false);
        sixties.update(1000);
        assertTrue(sixties.layers().chant() > 0f, "idle chant in 1965");
    }

    @Test
    void reactionDelayIsInWindowAndSameSeedSameOutput() {
        List<CueRequest> a = script(7L);
        List<CueRequest> b = script(7L);
        assertEquals(a, b);
        assertFalse(a.equals(script(8L)), "another seed moves the delays");
        CrowdSoundModel m = model(E1888, 10000, false);
        for (int i = 0; i < 500; i++) {
            long d = m.reactionDelayMs();
            assertTrue(d >= 150 && d <= 400, "delay " + d);
        }
    }

    @Test
    void dangerRampsExcitementUpFastAndDownSlow() {
        CrowdSoundModel m = model(E1965, 40000, false);
        m.setBall(2f, 20f, Side.HOME);
        m.update(400);
        float peak = m.excitement();
        assertTrue(peak > 0.7f, "attack 0.4 s: " + peak);
        assertTrue(m.layers().excite() > 0.6f);
        m.setBall(80f, 0f, Side.HOME);
        m.update(1400);
        assertTrue(m.excitement() > 0.3f && m.excitement() < peak, "release is slow");
        m.update(4000);
        assertEquals(0f, m.excitement(), 1e-5);
    }

    @Test
    void injuryHushesAndFullTimeFadesTheBed() {
        CrowdSoundModel m = model(E1888, 10000, false);
        float murmur = m.layers().murmur();
        m.onEvent(Trigger.INJURY, Side.HOME, 100);
        m.update(1000);
        assertEquals(murmur * 0.5f, m.layers().murmur(), 1e-5);
        m.update(5000);
        assertEquals(murmur, m.layers().murmur(), 1e-5);
        m.setMatchState(90, 0, 1);
        List<CueRequest> ft = m.onEvent(Trigger.FULL_TIME, Side.HOME, 6000);
        assertTrue(ft.stream().anyMatch(c -> c.cueId().equals(AudioCues.BOO) && c.end() == Side.HOME));
        assertTrue(ft.stream().anyMatch(c -> c.cueId().equals(AudioCues.GROAN) && c.end() == Side.HOME));
        m.update(12000);
        assertEquals(0f, m.layers().murmur(), 1e-6);
    }

    private static List<CueRequest> script(long seed) {
        CrowdSoundModel m = new CrowdSoundModel(E1965, seed);
        m.setGround(30000, 45000, false, false);
        m.update(0);
        List<CueRequest> all = new ArrayList<>();
        m.setMatchState(12, 0, 0);
        all.addAll(m.onEvent(Trigger.NEAR_MISS, Side.HOME, 1000));
        all.addAll(m.onEvent(Trigger.GOAL, Side.AWAY, 5000));
        all.addAll(m.onEvent(Trigger.FOUL, Side.HOME, 9000));
        m.setMatchState(88, 0, 1);
        all.addAll(m.onEvent(Trigger.GOAL, Side.HOME, 20000));
        all.addAll(m.onEvent(Trigger.FULL_TIME, Side.HOME, 30000));
        return all;
    }
}
