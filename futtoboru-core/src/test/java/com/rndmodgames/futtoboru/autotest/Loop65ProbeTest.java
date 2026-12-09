package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;

/**
 * LOOP-65 (Council FUT-05, GP-07 + POL-21): an advisory probe of the 1965 inbox. A 1965-66 English First Division
 * career (Royal Arsenal, the first by name) and a 1965 Argentine career as Boca Juniors play on the default desk preset
 * ({@code DeskPreset.DEFAULT}) through their first six League weeks (Monday to Sunday with a League match of the
 * club); the letters dated in each week are counted: decisions (a letter that needs a reply and no delegate answered),
 * replies (a letter that needed a reply and the desk preset's delegate answered), read-only (the rest; notices folded
 * into the week's digest are not counted). One line per week and a total go to the console and
 * {@code target/loop65.txt}. Not a gate: POL-22 tunes the preset when a week has more than 6 decisions.
 */
@Tag("slow")
class Loop65ProbeTest extends BaseTest {

    static final int WEEKS = 6;
    static final List<String> LINES = new ArrayList<>();

    @AfterAll
    static void write() throws IOException {
        Career1965.finish();
        Path out = Paths.get("target", "loop65.txt");
        Files.createDirectories(out.getParent());
        Files.write(out, LINES, StandardCharsets.UTF_8);
        LINES.forEach(System.out::println);
    }

    @Test
    void england() {
        probe("england", Career1965.start("1965-66", "england", "royal-arsenal", List.of("england", "scotland"), false));
    }

    @Test
    void argentina() {
        probe("argentina", Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false));
    }

    private static void probe(String name, Career1965 run) {
        TreeSet<LocalDate> weeks = new TreeSet<>();
        for (int d = 0; d < 500 && run.problems.isEmpty(); d++) {
            run.playTo(run.today());
            weeks.clear();
            for (Match m : run.game.getCurrentClub().getPlayedMatches()) {
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH && m.getMatchDateTime() != null) {
                    weeks.add(m.getMatchDateTime().toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)));
                }
            }
            if (weeks.size() >= WEEKS) {
                LocalDate lastMonday = weeks.stream().skip(WEEKS - 1).findFirst().get();
                if (!run.today().isBefore(lastMonday.plusDays(7))) {
                    break;
                }
            }
        }
        assertTrue(run.problems.isEmpty(), run.problems.toString());
        int n = 0;
        int[] total = new int[3];
        Map<String, Integer> byType = new TreeMap<>();
        for (LocalDate monday : weeks) {
            if (n >= WEEKS) {
                break;
            }
            n++;
            LocalDate sunday = monday.plusDays(6);
            int[] c = new int[3];
            Map<String, Integer> quiet = new TreeMap<>();
            for (Message m : run.game.getAllMessages()) {
                if (m == null || m.getMessageTime() == null || m.getFoldedInto() != null) {
                    continue;
                }
                LocalDate day = m.getMessageTime().toLocalDate();
                if (day.isBefore(monday) || day.isAfter(sunday)) {
                    continue;
                }
                boolean asks = Boolean.TRUE.equals(m.getNeedsReply());
                boolean delegated = m.getHandledByPersonId() != null || m.getHandledByRole() != null
                        || Boolean.TRUE.equals(m.getHandledByPolicy());
                if (asks && !delegated) {
                    c[0]++;
                    byType.merge(String.valueOf(m.getMessageType()), 1, Integer::sum);
                } else if (asks) {
                    c[1]++;
                } else {
                    c[2]++;
                    quiet.merge(String.valueOf(m.getMessageType()), 1, Integer::sum);
                }
            }
            for (int i = 0; i < 3; i++) {
                total[i] += c[i];
            }
            LINES.add(String.format("LOOP-65 %s wk%d (%s): %d decisions, %d replies, %d read-only", name, n, monday, c[0],
                    c[1], c[2]));
            if (c[2] > 30) {
                LINES.add("LOOP-65 " + name + " wk" + n + " read-only by type: " + quiet);
            }
            assertTrue(c[0] >= 0 && c[1] >= 0 && c[2] >= 0);
        }
        LINES.add(String.format("LOOP-65 %s total over %d League weeks: %d decisions, %d replies, %d read-only", name, n,
                total[0], total[1], total[2]));
        LINES.add("LOOP-65 " + name + " decisions by type: " + byType);
        assertTrue(n > 0, "the club played League weeks");
    }
}
