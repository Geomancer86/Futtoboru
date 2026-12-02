package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.report.MatchVoices.Side;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Voice;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MD-02g: the captain, the trainer and the crowd of a watched match, from scripted live events and crowd samples:
 * what triggers each voice, the rate limits, the shown-time rule, determinism and no raw keys.
 */
class LiveVoicesTests {

    private static final int HZ = 30;
    private static final long MINUTE = 60L * HZ;
    private static final MatchEventLog LOG = new MatchEventLog(HZ, 45, 0, 0);
    /** home players are refs 0..15, away 16..31 */
    private static final String[] NAMES = { "Ross", "Goodall", "Dewhurst", "Drummond", "Gordon", "Holmes", "Howarth",
            "Robertson", "Russell", "Thomson", "Trainer", "Ross2", "x", "x", "x", "x", "Brodie", "Hunter", "Wykes",
            "Lowder", "Cooper", "Allen", "Shelton", "Baynton", "Mason", "Fletcher", "Knight", "x", "x", "x", "x",
            "x" };

    private static LiveVoices voices(String captain) {
        return voices("match:test", captain);
    }

    private static LiveVoices voices(String key, String captain) {
        return new LiveVoices(key, Team.HOME, captain, "Preston", ref -> ref >= 0 && ref < 32 ? NAMES[ref] : null,
                LOG::minuteOf, LanguageModLoader::getValue);
    }

    private static long tickAt(int minute) {
        return minute <= 45 ? (minute - 1) * MINUTE + 10 : (45 + (minute - 46)) * MINUTE + 10;
    }

    private static MatchEvent ev(int minute, MatchEventType type, Team side, int actor, int data) {
        return new MatchEvent(tickAt(minute), minute, type, side, actor, -1, 0, 0, data);
    }

    private static MatchEvent shot(int minute, Team side, int actor) {
        return ev(minute, MatchEventType.SHOT, side, actor, 0);
    }

    /** a free kick given against {@code offender} */
    private static MatchEvent foul(int minute, Team offender) {
        return ev(minute, MatchEventType.FOUL, offender, offender == Team.HOME ? 3 : 19,
                MatchEvent.appeal(1, 1, false, -1, true, 1));
    }

    private static MatchEvent goal(int minute, Team side, int actor) {
        return ev(minute, MatchEventType.GOAL, side, actor, 0);
    }

    private static MatchEvent hurt(int minute, Team side, int actor, int severity) {
        return ev(minute, MatchEventType.INJURY, side, actor, severity);
    }

    private static MatchEvent whistle(int minute, MatchEventType type) {
        return ev(minute, type, null, -1, 0);
    }

    private static List<LiveVoices.Line> feed(LiveVoices v, MatchEvent... events) {
        List<LiveVoices.Line> out = new ArrayList<>();
        for (MatchEvent e : events) {
            out.addAll(v.upTo(e.tick()));
            out.addAll(v.event(e));
        }
        return out;
    }

    private static List<LiveVoices.Line> of(List<LiveVoices.Line> lines, Voice voice) {
        return lines.stream().filter(l -> l.voice() == voice).toList();
    }

    private static void noRawKeys(List<LiveVoices.Line> lines) {
        for (LiveVoices.Line l : lines) {
            assertFalse(l.text().contains("voices_"), "raw key: " + l.text());
            assertFalse(l.text().contains("{"), "unfilled argument: " + l.text());
            assertFalse(l.text().isBlank());
        }
    }

    /** a busy match: shots both ways, an away man clear, goals, knocks, the whistles */
    private static MatchEvent[] script() {
        return new MatchEvent[] { shot(3, Team.AWAY, 20), shot(5, Team.AWAY, 20), shot(7, Team.AWAY, 21),
                shot(8, Team.AWAY, 20), shot(9, Team.AWAY, 22), foul(10, Team.HOME), goal(12, Team.AWAY, 20),
                hurt(14, Team.HOME, 4, MatchEvent.KNOCK), hurt(15, Team.HOME, 5, MatchEvent.KNOCK),
                shot(20, Team.HOME, 8), foul(25, Team.AWAY), whistle(45, MatchEventType.HALF_TIME),
                shot(50, Team.HOME, 8), shot(52, Team.HOME, 8), shot(53, Team.HOME, 9), shot(55, Team.HOME, 7),
                foul(60, Team.AWAY), hurt(62, Team.HOME, 6, MatchEvent.PASSENGER), goal(70, Team.HOME, 8),
                hurt(75, Team.AWAY, 18, MatchEvent.CARRIED_OFF), whistle(90, MatchEventType.FULL_TIME) };
    }

    @Test
    void theSameMatchAlwaysReadsTheSame() {
        List<LiveVoices.Line> a = feed(voices("Ross"), script());
        List<LiveVoices.Line> b = feed(voices("Ross"), script());
        assertEquals(a, b);
        assertTrue(a.size() >= 6, "the busy script speaks: " + a);
        noRawKeys(a);
        // another match picks its own variants (same triggers, same count)
        List<LiveVoices.Line> other = feed(voices("match:other", "Ross"), script());
        assertEquals(a.size(), other.size());
        assertNotEquals(a.stream().map(LiveVoices.Line::text).toList(),
                other.stream().map(LiveVoices.Line::text).toList());
    }

    @Test
    void everyLineIsAtItsEventsTick() {
        MatchEvent[] script = script();
        LiveVoices v = voices("Ross");
        for (MatchEvent e : script) {
            for (LiveVoices.Line l : v.event(e)) {
                assertEquals(e.tick(), l.tick());
                assertEquals(e.minute(), l.minute());
                assertEquals(Side.HOME, l.side(), "the secretary's side's chip");
            }
        }
    }

    @Test
    void theCaptainNeverSpeaksInOpenPlay() {
        LiveVoices v = voices("Ross");
        List<LiveVoices.Line> lines = feed(v, shot(3, Team.AWAY, 20), shot(5, Team.AWAY, 20), shot(7, Team.AWAY, 21),
                shot(8, Team.AWAY, 20), shot(9, Team.AWAY, 22), shot(11, Team.HOME, 8));
        assertTrue(lines.isEmpty(), "shots are open play: " + lines);
    }

    @Test
    void pressedBackHeSaysSoAtTheNextFreeKick() {
        LiveVoices v = voices("Ross");
        List<LiveVoices.Line> lines = feed(v, shot(3, Team.AWAY, 20), shot(5, Team.AWAY, 21), shot(7, Team.AWAY, 22),
                shot(8, Team.AWAY, 23), shot(9, Team.AWAY, 24), foul(10, Team.HOME));
        List<LiveVoices.Line> captain = of(lines, Voice.CAPTAIN);
        assertEquals(1, captain.size(), lines.toString());
        assertTrue(captain.get(0).text().startsWith("Ross"), captain.get(0).text());
        assertTrue(captain.get(0).text().contains("5"), "their shots in the window: " + captain.get(0).text());
        assertEquals(MatchEventLevel.EXTENDED, captain.get(0).level());
    }

    @Test
    void aManPullingClearIsNamed() {
        LiveVoices v = voices("Ross");
        List<LiveVoices.Line> lines = feed(v, shot(3, Team.AWAY, 20), shot(20, Team.AWAY, 20),
                shot(30, Team.AWAY, 20), foul(32, Team.HOME));
        List<LiveVoices.Line> captain = of(lines, Voice.CAPTAIN);
        assertEquals(1, captain.size(), lines.toString());
        assertTrue(captain.get(0).text().contains("Cooper"), captain.get(0).text());
        // and once only
        assertTrue(of(feed(v, foul(45 - 2, Team.HOME)), Voice.CAPTAIN).isEmpty());
        // our own man clear: encouragement
        LiveVoices w = voices("Ross");
        List<LiveVoices.Line> ours = of(feed(w, shot(3, Team.HOME, 8), shot(20, Team.HOME, 8), shot(30, Team.HOME, 8),
                foul(32, Team.AWAY)), Voice.CAPTAIN);
        assertEquals(1, ours.size());
        assertTrue(ours.get(0).text().contains("Russell"), ours.get(0).text());
    }

    @Test
    void aGoalAgainstAlwaysBringsTheCaptainAtKeyLevel() {
        LiveVoices v = voices("Ross");
        List<LiveVoices.Line> lines = feed(v, foul(10, Team.AWAY), goal(11, Team.AWAY, 20));
        List<LiveVoices.Line> captain = of(lines, Voice.CAPTAIN);
        assertEquals(1, captain.size(), "a goal against speaks inside the gap: " + lines);
        assertEquals(MatchEventLevel.KEY, captain.get(0).level());
        // our goal brings no goal-against line
        assertTrue(of(feed(voices("Ross"), goal(11, Team.HOME, 8)), Voice.CAPTAIN).isEmpty());
    }

    @Test
    void theCaptainIsRateLimited() {
        LiveVoices v = voices("Ross");
        feed(v, shot(3, Team.AWAY, 20), shot(4, Team.AWAY, 21), shot(5, Team.AWAY, 22), shot(6, Team.AWAY, 23),
                shot(7, Team.AWAY, 24), shot(8, Team.AWAY, 20), shot(9, Team.AWAY, 20));
        assertEquals(1, of(feed(v, foul(10, Team.HOME)), Voice.CAPTAIN).size());
        // inside the gap: silent, even with a clear man waiting
        assertTrue(of(feed(v, foul(10 + LiveVoices.CAPTAIN_GAP - 1, Team.HOME)), Voice.CAPTAIN).isEmpty());
        // past it: the clear man
        List<LiveVoices.Line> later = of(feed(v, foul(10 + LiveVoices.CAPTAIN_GAP, Team.HOME)), Voice.CAPTAIN);
        assertEquals(1, later.size());
        assertTrue(later.get(0).text().contains("Cooper"), later.get(0).text());
    }

    @Test
    void anOrderIsPassedAtTheNextDeadBallNotBefore() {
        LiveVoices v = voices("Ross");
        v.order(tickAt(20), "2-3-5");
        assertTrue(of(feed(v, foul(19, Team.AWAY)), Voice.CAPTAIN).isEmpty(), "given after this stoppage");
        assertTrue(of(feed(v, shot(21, Team.HOME, 8)), Voice.CAPTAIN).isEmpty(), "open play");
        List<LiveVoices.Line> said = of(feed(v, foul(22, Team.AWAY)), Voice.CAPTAIN);
        assertEquals(1, said.size());
        assertTrue(said.get(0).text().contains("2-3-5"), said.get(0).text());
        assertTrue(of(feed(v, foul(23, Team.AWAY)), Voice.CAPTAIN).isEmpty(), "said once");
    }

    @Test
    void theTrainerSpeaksOfHisOwnSidesHurtsAsTheyHappen() {
        LiveVoices v = voices("Ross");
        List<LiveVoices.Line> knock = feed(v, hurt(10, Team.HOME, 4, MatchEvent.KNOCK));
        assertEquals(1, knock.size());
        assertEquals(Voice.TRAINER, knock.get(0).voice());
        assertTrue(knock.get(0).text().contains("Gordon"), knock.get(0).text());
        assertEquals(MatchEventLevel.EXTENDED, knock.get(0).level());
        // a second knock inside the gap: silent; a passenger always speaks, at key level
        assertTrue(feed(v, hurt(11, Team.HOME, 5, MatchEvent.KNOCK)).isEmpty());
        List<LiveVoices.Line> passenger = of(feed(v, hurt(12, Team.HOME, 6, MatchEvent.PASSENGER)), Voice.TRAINER);
        assertEquals(1, passenger.size());
        assertEquals(MatchEventLevel.KEY, passenger.get(0).level());
        assertTrue(passenger.get(0).text().contains("Howarth"), passenger.get(0).text());
        // the other side's hurts are not his
        assertTrue(of(feed(v, hurt(30, Team.AWAY, 18, MatchEvent.CARRIED_OFF)), Voice.TRAINER).isEmpty());
        // the same man's knock is told once
        assertTrue(feed(v, hurt(40, Team.HOME, 4, MatchEvent.KNOCK)).isEmpty());
    }

    @Test
    void atTheBreakTheCaptainCountsShotsAndTheTrainerTheFit() {
        LiveVoices v = voices("Ross");
        List<LiveVoices.Line> half = feed(v, shot(5, Team.HOME, 8), shot(6, Team.HOME, 8), shot(30, Team.HOME, 9),
                shot(31, Team.AWAY, 20), whistle(45, MatchEventType.HALF_TIME));
        List<LiveVoices.Line> captain = of(half, Voice.CAPTAIN);
        assertEquals(1, captain.size());
        assertTrue(captain.get(0).text().contains("3") && captain.get(0).text().contains("1"), captain.get(0).text());
        assertEquals(MatchEventLevel.KEY, captain.get(0).level());
        assertEquals(1, of(half, Voice.TRAINER).size(), "all fit");
        // a hurt man: no "all fit" at the break
        LiveVoices w = voices("Ross");
        List<LiveVoices.Line> hurtHalf = feed(w, hurt(10, Team.HOME, 4, MatchEvent.KNOCK),
                whistle(45, MatchEventType.HALF_TIME));
        assertEquals(1, of(hurtHalf, Voice.TRAINER).size(), "only the knock itself");
    }

    @Test
    void withNoCaptainOnlyTheTrainerAndTheCrowdSpeak() {
        List<LiveVoices.Line> lines = feed(voices(null), script());
        assertTrue(of(lines, Voice.CAPTAIN).isEmpty());
        assertFalse(of(lines, Voice.TRAINER).isEmpty());
    }

    @Test
    void theCrowdSpeaksOnceTheMinuteIsShownAndWhenItsMoodSwings() {
        LiveVoices v = voices("Ross");
        for (long t = tickAt(10); t < tickAt(11); t += HZ) {
            v.crowd(t, t == tickAt(10) + 20 * HZ ? 0.6 : 0.1, 0);
        }
        assertTrue(v.upTo(tickAt(10) + 40 * HZ).isEmpty(), "minute 10 is not over on screen");
        List<LiveVoices.Line> roar = v.upTo(tickAt(11));
        assertEquals(1, roar.size());
        assertEquals(Voice.CROWD, roar.get(0).voice());
        assertTrue(roar.get(0).text().contains("Preston") || !roar.get(0).text().contains("{"), roar.get(0).text());
        assertTrue(roar.get(0).tick() < tickAt(11), "the line is at its minute's tick");
        // the same mood again inside the gap: silent; a swing to anger after the gap speaks
        for (long t = tickAt(12); t < tickAt(13); t += HZ) {
            v.crowd(t, 0.5, 0);
        }
        assertTrue(v.upTo(tickAt(13)).isEmpty());
        for (long t = tickAt(20); t < tickAt(21); t += HZ) {
            v.crowd(t, -0.5, 0.4);
        }
        List<LiveVoices.Line> angry = v.upTo(tickAt(21));
        assertEquals(2, angry.size(), "anger and the ropes: " + angry);
        noRawKeys(angry);
        assertEquals(MatchEventLevel.EXTENDED, angry.get(0).level());
    }

    @Test
    void moodBands() {
        assertEquals(2, LiveVoices.band(LiveVoices.ROAR));
        assertEquals(1, LiveVoices.band(LiveVoices.CONTENT));
        assertEquals(0, LiveVoices.band(0));
        assertEquals(-1, LiveVoices.band(-LiveVoices.CONTENT));
        assertEquals(-2, LiveVoices.band(-1));
    }
}
