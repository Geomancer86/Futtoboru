package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchEnd;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/** VIEW-ENGRAVE: the engraving cards' data (shot marks from the stored log, the possession bar's maths) and pixels. */
class StatEngravingTest {

    private static final int HZ = 10;
    private static final int HOME = Team.HOME.ordinal(), AWAY = Team.AWAY.ordinal();
    private static final StatEngraving.Inks INKS = new StatEngraving.Inks(0xE8DFC8FF, 0x2B2620FF, 0x6B6250FF,
            0x8B1A1AFF);

    /** home wins the toss and defends the west end: it attacks east in the first half, west in the second */
    static MatchEventLog log() {
        MatchEventLog log = new MatchEventLog(HZ, 45, -1, 0);
        log.add(0, MatchEventType.TOSS, HOME, -1, -1, 0, 0, PitchEnd.WEST.ordinal());
        log.add(100, MatchEventType.SHOT, HOME, 9, -1, 40, 5, 0);
        log.add(120, MatchEventType.GOAL, HOME, 9, -1, 52.5, 1, 0); // 2 s later: rings the shot
        log.add(300, MatchEventType.SHOT, AWAY, 25, -1, -30, 8, 0); // away attacks west: plotted left
        log.add(900, MatchEventType.GOAL, AWAY, 3, -1, -52.5, 0, 1); // own goal: no shot of anyone's
        log.add(1000, MatchEventType.HALF_TIME, -1, -1, -1, 0, 0, 1);
        log.add(1100, MatchEventType.SHOT, HOME, 10, -1, -45, 10, 0); // home now attacks west
        log.add(2000, MatchEventType.GOAL, AWAY, 26, -1, 52.5, -2, 0); // a scrimmage: no shot before it
        return log;
    }

    @Test
    void shotsAreMarkedWhereKickedWithEachSideTurnedToItsEnd() {
        List<StatEngraving.ShotMark> marks = StatEngraving.shotMarks(log());
        assertEquals(4, marks.size(), marks.toString());
        StatEngraving.ShotMark first = marks.get(0);
        assertTrue(first.home() && first.goal(), "the goal two seconds after rings the shot");
        assertEquals(40 / 52.5, first.u(), 1e-6); // the goal line at 52.5 m stretches the map past 50 m
        assertEquals(5 / 32.0, first.v(), 1e-6);
        StatEngraving.ShotMark away = marks.get(1);
        assertFalse(away.home() || away.goal());
        assertEquals(-30 / 52.5, away.u(), 1e-6, "the away side shoots to the left");
        assertEquals(8 / 32.0, away.v(), 1e-6, "already facing its map end: not turned");
        StatEngraving.ShotMark second = marks.get(2);
        assertTrue(second.home() && !second.goal());
        assertEquals(45 / 52.5, second.u(), 1e-6, "after the change of ends the home shot is still on the right");
        assertEquals(-10 / 32.0, second.v(), 1e-6, "a half turn flips the width with the length");
        StatEngraving.ShotMark scrimmage = marks.get(3);
        assertTrue(scrimmage.goal() && !scrimmage.home());
        assertEquals(-1.0, scrimmage.u(), 1e-6, "a goal with no shot is marked where it crossed, on the away end");
    }

    @Test
    void aLogWithoutATossTakesTheNearerEndAndNullHasNoMarks() {
        MatchEventLog log = new MatchEventLog(HZ, 45, -1, 0);
        log.add(10, MatchEventType.SHOT, AWAY, 20, -1, 35, -4, 0);
        List<StatEngraving.ShotMark> marks = StatEngraving.shotMarks(log);
        assertEquals(1, marks.size());
        assertEquals(-35 / 50.0, marks.get(0).u(), 1e-6);
        assertEquals(4 / 32.0, marks.get(0).v(), 1e-6);
        assertTrue(StatEngraving.shotMarks(null).isEmpty());
    }

    @Test
    void aGoalLongAfterTheShotIsItsOwnMark() {
        MatchEventLog log = new MatchEventLog(HZ, 45, -1, 0);
        log.add(0, MatchEventType.TOSS, HOME, -1, -1, 0, 0, PitchEnd.WEST.ordinal());
        log.add(10, MatchEventType.SHOT, HOME, 9, -1, 30, 0, 0);
        log.add(10 + (long) (StatEngraving.GOAL_AFTER_SHOT_S * HZ) + 1, MatchEventType.GOAL, HOME, 9, -1, 52.5, 0, 0);
        List<StatEngraving.ShotMark> marks = StatEngraving.shotMarks(log);
        assertEquals(2, marks.size());
        assertFalse(marks.get(0).goal());
        assertTrue(marks.get(1).goal());
    }

    @Test
    void possessionBarSharesWholePixelsInProportion() {
        assertEquals(43, StatEngraving.homePixels(50, 50, 86));
        assertEquals(43, StatEngraving.homePixels(49, 49, 86), "rounded shares still fill the bar");
        assertEquals(52, StatEngraving.homePixels(60, 40, 86)); // 51.6 rounds to 52
        assertEquals(86, StatEngraving.homePixels(100, 0, 86));
        assertEquals(0, StatEngraving.homePixels(0, 100, 86));
        assertEquals(9, StatEngraving.homePixels(99, 1, 10), "the away side keeps its pixel");
        assertEquals(1, StatEngraving.homePixels(1, 99, 10), "the home side keeps its pixel");
        assertEquals(43, StatEngraving.homePixels(0, 0, 86));
        assertEquals(-1, StatEngraving.homePixels(-1, 40, 86), "unknown: no bar");
        int[] bar = StatEngraving.possessionBar(60, 40, INKS);
        int w = StatEngraving.BAR_W;
        assertEquals(INKS.ink(), bar[3 * w + 1], "home share solid from the left");
        assertEquals(INKS.ink(), bar[3 * w + 52]);
        assertEquals(INKS.paper(), bar[3 * w + 53], "a paper notch where they meet");
        assertEquals(INKS.ink(), bar[0], "a ruled box");
        assertNull(StatEngraving.possessionBar(-1, -1, INKS));
    }

    @Test
    void shotMapRingsGoalsAndKnocksMarksOutOfTheHatching() {
        List<StatEngraving.ShotMark> marks = StatEngraving.shotMarks(log());
        int[] map = StatEngraving.shotMap(marks, INKS);
        int w = StatEngraving.MAP_W;
        assertEquals(w * StatEngraving.MAP_H, map.length);
        StatEngraving.ShotMark goal = marks.get(0);
        int gx = StatEngraving.mapX(goal.u());
        int gy = StatEngraving.mapY(goal.v());
        assertEquals(INKS.goal(), map[(gy - 3) * w + gx], "the ring's top");
        assertEquals(INKS.goal(), map[gy * w + gx], "its centre dot");
        assertEquals(INKS.paper(), map[(gy - 1) * w + gx], "paper inside the ring");
        StatEngraving.ShotMark shot = marks.get(1);
        int sx = StatEngraving.mapX(shot.u());
        int sy = StatEngraving.mapY(shot.v());
        assertTrue(sx < StatEngraving.PITCH_X0 + StatEngraving.PITCH_W / 2, "an away shot sits left of halfway");
        assertEquals(INKS.ink(), map[sy * w + sx]);
        assertEquals(INKS.paper(), map[(sy - 1) * w + sx - 1], "the halo");
        int hatched = 0;
        for (int c : map) {
            hatched += c == INKS.soft() ? 1 : 0;
        }
        assertTrue(hatched > 500, "a woodcut ground: " + hatched);
        assertEquals(INKS.ink(), map[0], "the card's frame");
        assertTrue(StatEngraving.mapX(1.0) < StatEngraving.PITCH_X0 + StatEngraving.PITCH_W - 1, "inside the lines");
        assertTrue(StatEngraving.mapY(-1.0) < StatEngraving.PITCH_Y0 + StatEngraving.PITCH_H - 1, "inside the lines");
    }

    @Test
    void tallyGatesCountInFivesAndCapWithAPlus() {
        assertEquals(0, inked(StatEngraving.tally(0, false, INKS)));
        assertEquals(3 * StatEngraving.TALLY_H, inked(StatEngraving.tally(3, false, INKS)));
        // a full gate: four strokes and the bar across, which crosses each stroke once
        assertEquals(4 * StatEngraving.TALLY_H + StatEngraving.TALLY_H - 4, inked(StatEngraving.tally(5, false, INKS)));
        int[] right = StatEngraving.tally(2, true, INKS);
        int w = StatEngraving.TALLY_W;
        assertEquals(INKS.ink(), right[w - 5], "home tallies pack to the right");
        assertEquals(0, right[0]);
        int capped = inked(StatEngraving.tally(StatEngraving.MAX_GATES * 5, false, INKS));
        assertEquals(capped + 5, inked(StatEngraving.tally(40, false, INKS)), "past the cap: a plus of five pixels");
    }

    private static int inked(int[] px) {
        int n = 0;
        for (int c : px) {
            n += c == INKS.ink() ? 1 : 0;
        }
        return n;
    }

    /** writes one card (the map, the bar, the tallies) at 4x to target/view-engrave for review; not an assertion */
    @Test
    void writesTheCardImageForReview() throws Exception {
        int z = 4;
        int[] map = StatEngraving.shotMap(StatEngraving.shotMarks(log()), INKS);
        int[] bar = StatEngraving.possessionBar(56, 44, INKS);
        int[][] tallies = { StatEngraving.tally(9, true, INKS), StatEngraving.tally(14, false, INKS),
                StatEngraving.tally(4, true, INKS), StatEngraving.tally(2, false, INKS),
                StatEngraving.tally(7, true, INKS), StatEngraving.tally(11, false, INKS) };
        int tw = StatEngraving.TALLY_W;
        int w = Math.max(StatEngraving.MAP_W, 2 * tw + 12) + 8;
        int h = 4 + StatEngraving.MAP_H + 6 + StatEngraving.BAR_H + 6 + 3 * (StatEngraving.TALLY_H + 4) + 4;
        BufferedImage img = new BufferedImage(w * z, h * z, BufferedImage.TYPE_INT_ARGB);
        fill(img, 0, 0, w, h, INKS.paper(), z);
        int y = 4;
        blit(img, map, StatEngraving.MAP_W, StatEngraving.MAP_H, (w - StatEngraving.MAP_W) / 2, y, z);
        y += StatEngraving.MAP_H + 6;
        blit(img, bar, StatEngraving.BAR_W, StatEngraving.BAR_H, (w - StatEngraving.BAR_W) / 2, y, z);
        y += StatEngraving.BAR_H + 6;
        for (int r = 0; r < 3; r++) {
            int x = (w - (2 * tw + 12)) / 2;
            blit(img, tallies[2 * r], tw, StatEngraving.TALLY_H, x, y, z);
            blit(img, tallies[2 * r + 1], tw, StatEngraving.TALLY_H, x + tw + 12, y, z);
            y += StatEngraving.TALLY_H + 4;
        }
        File out = new File("target/view-engrave/engrave-card.png");
        out.getParentFile().mkdirs();
        ImageIO.write(img, "png", out);
        assertTrue(out.length() > 0);
    }

    private static int argb(int rgba) {
        return (rgba >>> 8) | ((rgba & 0xFF) << 24);
    }

    private static void fill(BufferedImage img, int x0, int y0, int w, int h, int rgba, int z) {
        for (int y = y0 * z; y < (y0 + h) * z; y++) {
            for (int x = x0 * z; x < (x0 + w) * z; x++) {
                img.setRGB(x, y, argb(rgba));
            }
        }
    }

    private static void blit(BufferedImage img, int[] px, int w, int h, int x0, int y0, int z) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = px[y * w + x];
                if ((c & 0xFF) != 0) {
                    fill(img, x0 + x, y0 + y, 1, 1, c, z);
                }
            }
        }
    }
}
