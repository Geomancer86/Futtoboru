package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/** F-13: the touchline reporter. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class CommentaryTest {

    private static final String[] SURNAMES = { "Ross", "Mills-Roberts", "Goodall", "Dewhurst" };

    private static Commentary commentary() {
        return new Commentary("Preston", "Aston Villa", ref -> SURNAMES[ref % SURNAMES.length]);
    }

    private static MatchEvent ev(int minute, MatchEventType type, Team side, int actor, int other, int data) {
        return new MatchEvent(minute * 30L, minute, type, side, actor, other, 0, 0, data);
    }

    /** B-19 V10: a decision the umpires' lean (or the crowd) decided says so; a plain refused appeal stays quiet. */
    @Test
    void theLeanThatDecidedAnAppealIsTold() {
        Commentary c = commentary();
        int lean = MatchEvent.appeal(1, 0, true, 1, true, 1) | MatchEvent.LEAN_DECIDED;
        String foul = c.line(ev(20, MatchEventType.FOUL, Team.AWAY, 2, 0, lean));
        assertTrue(foul.contains("umpire") || foul.contains("partisan") || foul.contains("Preston"), foul);
        String crowd = c.line(ev(21, MatchEventType.FOUL, Team.AWAY, 2, 0, lean | MatchEvent.CROWD_SWAYED));
        assertTrue(crowd.contains("crowd") || crowd.contains("uproar"), crowd);
        String refused = c.line(ev(22, MatchEventType.OFFSIDE_APPEAL, Team.AWAY, 3, -1,
                MatchEvent.appeal(0, 1, true, 0, false, 0) | MatchEvent.LEAN_DECIDED));
        assertTrue(refused != null && !refused.isBlank(), "a refused appeal the lean decided is told");
        assertNull(c.line(ev(23, MatchEventType.OFFSIDE_APPEAL, Team.AWAY, 3, -1,
                MatchEvent.appeal(0, 1, true, 0, false, 0))), "a plain refused appeal is not");
        String plain = c.line(ev(24, MatchEventType.FOUL, Team.AWAY, 2, 0, MatchEvent.appeal(1, 1, false, -1, true, 1)));
        assertFalse(plain.contains("roar") || plain.contains("partisan"), plain);
    }

    @Test
    void everyEventTypeNamesTheMenAndTheClub() {
        Commentary c = commentary();
        assertTrue(c.line(ev(1, MatchEventType.KICK_OFF, Team.HOME, -1, -1, 1)).contains("Preston"));
        assertTrue(c.line(ev(10, MatchEventType.SHOT, Team.HOME, 0, -1, 0)).contains("Ross"));
        assertTrue(c.line(ev(11, MatchEventType.SHOT, Team.HOME, 0, -1, 1)).contains("Ross"));
        String save = c.line(ev(12, MatchEventType.SAVE, Team.AWAY, 1, 0, 0));
        assertTrue(save.contains("Mills-Roberts") && save.contains("Ross"), save);
        assertTrue(c.line(ev(37, MatchEventType.GOAL, Team.HOME, 0, -1, 0)).contains("Ross"));
        assertTrue(c.line(ev(38, MatchEventType.GOAL, Team.AWAY, 2, -1, 1)).contains("Goodall"));
        assertTrue(c.line(ev(40, MatchEventType.OFFSIDE_APPEAL, Team.HOME, 3, -1, MatchEvent.appeal(1, 1, false, -1, true, 0)))
                .contains("Dewhurst"));
        assertNull(c.line(ev(41, MatchEventType.OFFSIDE_APPEAL, Team.HOME, 3, -1, MatchEvent.appeal(0, 0, false, -1, false, 0))));
        for (int kind = 1; kind <= 5; kind++) {
            String foul = c.line(ev(40 + kind, MatchEventType.FOUL, Team.HOME, 0, 1,
                    MatchEvent.appeal(1, 1, false, -1, true, kind)));
            assertTrue(foul.contains("Ross"), foul);
        }
        for (int sev = 1; sev <= 3; sev++) {
            assertTrue(c.line(ev(50 + sev, MatchEventType.INJURY, Team.AWAY, 2, 0, sev)).contains("Goodall"));
        }
        assertTrue(c.line(ev(60, MatchEventType.LACE_CUT, Team.HOME, 0, -1, 0)).contains("Ross"));
        assertNotNull(c.line(ev(61, MatchEventType.HEAVY_BALL, null, -1, -1, 450)));
        assertTrue(c.line(ev(62, MatchEventType.SENDING_OFF, Team.HOME, 0, -1, 0)).contains("Ross"));
        String half = c.line(ev(45, MatchEventType.HALF_TIME, null, -1, -1, 2 | (1 << 8)));
        assertTrue(half.contains("Preston 2") && half.contains("Aston Villa 1"), half);
        String full = c.line(ev(90, MatchEventType.FULL_TIME, null, -1, -1, 3 | (3 << 8)));
        assertTrue(full.contains("Preston 3") && full.contains("Aston Villa 3"), full);
    }

    @Test
    void disputedGoalGivesAppealAndVerdict() {
        Commentary c = commentary();
        int umpires = MatchEvent.appeal(1, 1, false, -1, true, 0) | MatchEvent.GOAL_STOOD;
        int referee = MatchEvent.appeal(1, 0, true, 0, false, 0);
        String a = c.line(ev(30, MatchEventType.DISPUTED_GOAL, Team.HOME, 0, -1, umpires));
        String b = c.line(ev(31, MatchEventType.DISPUTED_GOAL, Team.HOME, 0, -1, referee));
        assertTrue(a.contains("umpires"), a);
        assertTrue(b.contains("referee"), b);
        assertTrue(a.length() > 40 && b.length() > 40);
    }

    @Test
    void variantsRotateAndNeverRepeatBackToBack() {
        Commentary c = commentary();
        Set<String> seen = new HashSet<>();
        String previous = null;
        for (int i = 0; i < 40; i++) {
            // the same man, the same minute: the hash alone would give the same variant every time
            String line = c.line(new MatchEvent(i, 12, MatchEventType.SHOT, Team.HOME, 0, -1, 0, 0, 0));
            assertNotEquals(previous, line);
            previous = line;
            seen.add(line);
        }
        assertTrue(seen.size() >= 2);
        Set<String> kickoffs = new HashSet<>();
        for (int m = 1; m < 30; m++) {
            kickoffs.add(c.line(ev(m, MatchEventType.SHOT, Team.HOME, m % 4, -1, 0)));
        }
        assertTrue(kickoffs.size() >= 3, "variety " + kickoffs.size());
    }

    @Test
    void sameLogSameLinesAndRepeatedAskingIsStable() {
        List<MatchEvent> log = new ArrayList<>();
        for (int m = 1; m <= 60; m++) {
            log.add(ev(m, m % 3 == 0 ? MatchEventType.GOAL : MatchEventType.SHOT, Team.HOME, m % 4, -1, 0));
        }
        Commentary a = commentary();
        Commentary b = commentary();
        a.ground(2, 0.7);
        b.ground(2, 0.7);
        for (MatchEvent e : log) {
            String first = a.line(e);
            assertEquals(first, b.line(e));
            assertEquals(first, a.line(e));
        }
    }

    @Test
    void groundFlavourAppearsOnMuddyAndFrozenPitches() throws Exception {
        Properties en = load("en_us");
        String[] kinds = { null, null, "mud", "frost" };
        for (int surface = 2; surface <= 3; surface++) {
            Commentary flavoured = commentary();
            flavoured.ground(surface, 0.8);
            int extra = 0;
            for (int m = 1; m <= 45; m++) {
                String line = flavoured.line(ev(m, MatchEventType.SHOT, Team.HOME, m % 4, -1, 0));
                for (int n = 1; n <= 3; n++) {
                    if (line.endsWith(en.getProperty("watch_cm_flavour_" + kinds[surface] + "_" + n))) {
                        extra++;
                    }
                }
            }
            assertTrue(extra > 3, kinds[surface] + " flavoured lines " + extra);
        }
    }

    @Test
    void spanishBundlesHoldTheSameVariantsAsEnglish() throws Exception {
        Properties en = load("en_us");
        Properties es = load("sp_sp");
        assertFalse(en.isEmpty());
        int checked = 0;
        for (String key : en.stringPropertyNames()) {
            if (key.startsWith("watch_cm_")) {
                String spanish = es.getProperty(key);
                assertNotNull(spanish, key);
                assertNotEquals(en.getProperty(key), spanish, key);
                assertTrue(load("sp_la").containsKey(key) && load("en_uk").containsKey(key), key);
                checked++;
            }
        }
        assertTrue(checked > 80, "keys " + checked);
    }

    private static Properties load(String bundle) throws Exception {
        Properties p = new Properties();
        try (InputStream in = CommentaryTest.class.getResourceAsStream("/mods/language/BaseBundle_" + bundle + ".properties")) {
            p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        return p;
    }
}
