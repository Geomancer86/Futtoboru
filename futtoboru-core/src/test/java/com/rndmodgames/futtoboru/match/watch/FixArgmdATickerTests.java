package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.officials.MatchOfficials;
import com.rndmodgames.futtoboru.engine.report.MatchFacts;
import com.rndmodgames.futtoboru.engine.report.MatchReport;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.localization.LanguageModLoader;

/** ARGMD-04/05: a 1965 ticker and report read in 1960s English, 1888 keeps its prose; a rivalry shows at the kick-off. */
class FixArgmdATickerTests {

    private static final String[] OLD = { "custodian", "leather", "bundled", "ends are changed", "set the ball rolling",
            "umpire", "twelve-yard", "twelve yard", "own posts", "own goal", "leave the ground", "sent off the field",
            "dismissed", "new law", "flung himself", "frozen turf", "mere bog", "wet leather", "sets the sun" };
    private static final String[] SURNAMES = { "Ross", "Mills-Roberts", "Goodall", "Dewhurst" };

    private static Club club(long id, String name) {
        Club c = new Club(name);
        c.setId(id);
        return c;
    }

    private static MatchOfficials.Crew crew(boolean modern) {
        Match m = new Match();
        m.setHomeClubId(1L);
        m.setAwayClubId(2L);
        m.setMatchDateTime(LocalDateTime.of(1888, 10, 6, 15, 0));
        MatchOfficials.Crew c = MatchOfficials.of(m, club(1, "Boca Juniors"), club(2, "River Plate"));
        return modern ? new MatchOfficials.Crew(c.referee(), c.homeUmpire(), c.awayUmpire(), true, true) : c;
    }

    private static MatchEvent ev(int minute, MatchEventType type, Team side, int actor, int other, int data) {
        return new MatchEvent(minute * 30L, minute, type, side, actor, other, 0, 0, data);
    }

    private static Commentary commentary(boolean modern, boolean named) {
        MatchOfficials.Crew crew = crew(modern);
        Commentary c = new Commentary("Boca Juniors", "River Plate", ref -> SURNAMES[ref % SURNAMES.length]);
        if (named) {
            c.officials(crew.referee().surname(), crew.homeUmpire().surname(), crew.awayUmpire().surname());
        }
        c.linesmen(crew.linesmen());
        c.neutral(crew.neutral());
        return c;
    }

    /** every kind of event the era words differ on, over many minutes */
    private static List<String> lines(Commentary c) {
        List<String> out = new ArrayList<>();
        MatchEventType[] kinds = { MatchEventType.SHOT, MatchEventType.SAVE, MatchEventType.GOAL, MatchEventType.NEAR_MISS,
                MatchEventType.INJURY, MatchEventType.HEAVY_BALL, MatchEventType.HALF_TIME, MatchEventType.FULL_TIME };
        for (int minute = 1; minute <= 40; minute++) {
            for (MatchEventType k : kinds) {
                String l = c.line(ev(minute, k, Team.HOME, 1 + minute % 3, 2, 1));
                if (l != null) {
                    out.add(l);
                }
            }
            for (int kind = 1; kind <= 7; kind++) {
                String l = c.line(ev(minute, MatchEventType.FOUL, Team.HOME, 2, 3,
                        MatchEvent.appeal(1, 1, false, -1, true, kind)));
                if (l != null) {
                    out.add(l);
                }
            }
            // FIX-ARGMD-07: the big save, the own goal, the sending-off, the toss and the three penalty endings
            for (int[] x : new int[][] { { 0, 1 << 8 }, { 1, 1 } }) {
                String l = c.line(ev(minute, x[0] == 0 ? MatchEventType.SAVE : MatchEventType.GOAL, Team.HOME, 1, 2, x[1]));
                if (l != null) {
                    out.add(l);
                }
            }
            out.add(c.line(ev(minute, MatchEventType.SENDING_OFF, Team.HOME, 2, -1, 0)));
            out.add(c.line(ev(minute, MatchEventType.TOSS, Team.HOME, -1, -1, minute % 2)));
            out.add(c.line(ev(minute, MatchEventType.PENALTY, Team.HOME, 1, 2, minute % 3)));
            out.add(c.line(ev(minute, MatchEventType.KICK_OFF, Team.HOME, -1, -1, 1)));
            out.add(c.line(ev(minute + 45, MatchEventType.KICK_OFF, Team.AWAY, -1, -1, 1)));
        }
        return out;
    }

    private static boolean oldWord(String line) {
        String l = line.toLowerCase(Locale.ROOT);
        for (String w : OLD) {
            if (l.contains(w)) {
                return true;
            }
        }
        return false;
    }

    @Test
    void a1965TickerReadsInSixtiesEnglishAndTheOldPeriodProseSurvivesIn1888() {
        for (boolean named : new boolean[] { false, true }) {
            List<String> modern = lines(commentary(true, named));
            for (String l : modern) {
                assertFalse(l.contains("{") || l.startsWith("watch_cm_"), l);
                assertFalse(oldWord(l), "1965 line in 1888 prose: " + l);
            }
            long old = lines(commentary(false, named)).stream().filter(FixArgmdATickerTests::oldWord).count();
            assertTrue(old > 0, "1888 keeps its period prose");
        }
    }

    @Test
    void theWeatherFlavourOfA1965MatchReadsInSixtiesEnglish() {
        for (int surface : new int[] { 2, 3, 0 }) {
            for (double wet : new double[] { 0.0, 0.9 }) {
                Commentary c = commentary(true, false);
                c.ground(surface, wet);
                List<String> out = lines(c);
                assertTrue(out.stream().anyMatch(l -> l.contains("pitch") || l.contains("wind") || l.contains("rain")
                        || l.contains("mud") || l.contains("frost")), "a flavour line");
                out.forEach(l -> assertFalse(oldWord(l) || l.startsWith("watch_cm_"), l));
            }
        }
    }

    @Test
    void theFix07SetsKeepTheCountsOfTheSetsTheyStandFor() {
        String[] tickers = { "save_big", "goal_own", "sent_off", "penalty_scored", "penalty_saved", "penalty_missed",
                "toss_west", "toss_east" };
        for (String t : tickers) {
            assertEquals(count("watch_cm_" + t + "_"), count("watch_cm_" + t + "_md_"), t);
        }
        assertEquals(count("watch_cm_sent_off_named_"), count("watch_cm_sent_off_md_named_"));
        for (String k : new String[] { "mud", "frost", "rain", "wind" }) {
            assertEquals(count("watch_cm_flavour_" + k + "_"), count("watch_cm_flavour_md_" + k + "_"), k);
        }
        String[] reports = { "sent_off", "penalty_scored", "penalty_saved", "penalty_missed", "toss_wind_first",
                "toss_wind_later", "toss_sun", "toss_slope", "weather_fine", "weather_rain", "weather_grey",
                "weather_drizzle", "weather_wet", "weather_muddy", "weather_frozen" };
        for (String r : reports) {
            assertEquals(count("report_" + r + "_"), count("report_" + r + "_md_"), r);
        }
    }

    @Test
    void theModernSetsKeepTheCountsOfTheSetsTheyStandFor() {
        String[][] tokens = { { "kickoff" }, { "kickoff_second" }, { "shot" }, { "header" }, { "save" }, { "goal" },
                { "miss_over" }, { "disputed" }, { "offside" }, { "appeal_refused" }, { "foul_1" }, { "foul_2" },
                { "foul_3" }, { "foul_4" }, { "foul_5" }, { "foul_6" }, { "foul_7" }, { "injury_1" }, { "injury_2" },
                { "injury_3" }, { "heavy" }, { "half_time" }, { "full_time" }, { "disputed_ref_stood" },
                { "disputed_ref_off" } };
        for (String[] t : tokens) {
            String p = "watch_cm_" + t[0] + "_";
            int lm = count(p + "lm_");
            assertEquals(lm > 0 ? lm : count(p), count(p + "md_"), t[0]);
            int named = count(p + "lm_named_") > 0 ? count(p + "lm_named_") : count(p + "named_");
            if (count(p + "md_named_") > 0) {
                assertEquals(named, count(p + "md_named_"), t[0] + " named");
            }
        }
    }

    private static int count(String base) {
        int n = 0;
        while (LanguageModLoader.hasValue(base + (n + 1))) {
            n++;
        }
        return n;
    }

    @Test
    void theRivalrysNameIsToldAtTheFirstKickOffOnly() {
        Commentary c = commentary(true, false);
        c.rivalry("Superclásico");
        assertTrue(c.line(ev(1, MatchEventType.KICK_OFF, Team.HOME, -1, -1, 1)).contains("Superclásico"));
        Commentary plain = commentary(true, false);
        assertFalse(plain.line(ev(1, MatchEventType.KICK_OFF, Team.HOME, -1, -1, 1)).contains("Superclásico"));
        assertFalse(plain.line(ev(2, MatchEventType.SHOT, Team.HOME, 1, -1, 0)).contains("Superclásico"));
    }

    private static MatchFacts facts() {
        List<MatchFacts.Goal> goals = List.of(new MatchFacts.Goal(12, true, "Rojas"),
                new MatchFacts.Goal(40, false, "Onega"), new MatchFacts.Goal(67, true, "Mas"));
        LocalDateTime day = LocalDateTime.of(1965, 6, 6, 15, 0);
        return new MatchFacts("1-2@1965", 1965L, "Boca Juniors", "River Plate", 2, 1, goals, true, 0, null, 0, 0, false,
                false, null, 0, day.toLocalDate(), null, null);
    }

    @Test
    void theReportNamesTheRivalryWhenTheTwoMeetAndNotOtherwise() {
        String with = MatchReport.write(facts(), null, List.of(), crew(true), "Superclásico",
                LanguageModLoader::getValue).getParagraph();
        assertTrue(with.contains("Superclásico"), with);
        String without = MatchReport.write(facts(), null, List.of(), crew(true), null, LanguageModLoader::getValue)
                .getParagraph();
        assertFalse(without.contains("Superclásico"), without);
        assertFalse(oldWord(without), without);
    }
}
