package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.report.MatchReport;

/**
 * REV-MATCH65: the instant-result path of a 1965-66 English match day as the player reads it. A career is played to
 * 30 August 1965 (the Charity Shield and the first League Saturdays); every played match of the player's club gets
 * its report, and every letter since the first kick, dumped to {@code target/match-rev65.txt} and scanned for raw keys,
 * unfilled {n} slots and words of the wrong era (goal judges, umpires, the committee, in a 1965 match report).
 */
@Tag("slow")
class MatchRev65Tests extends BaseTest {

    private static final Path OUT = Path.of("target", "match-rev65.txt");
    private static final Pattern RAW_KEY = Pattern.compile("\\b[a-z]+(_[a-z0-9]+){2,}\\b");
    private static final Pattern SLOT = Pattern.compile("\\{\\d+\\}");
    private static final Pattern WRONG_ERA = Pattern.compile("(?i)\\b(goal[- ]judges?|umpires?|committee)\\b");
    static Career1965 run;

    @BeforeAll
    static void play() {
        run = Career1965.start();
        run.playTo(LocalDate.of(1965, 8, 30));
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void theReportsAndLettersOfTheFirstMatchDaysAreClean() throws IOException {
        List<String> found = new ArrayList<>();
        StringBuilder dump = new StringBuilder();
        for (Match m : run.game.getCurrentClub().getPlayedMatches()) {
            MatchReport r = MatchReport.of(run.game, m);
            dump.append("== ").append(m.getMatchDateTime()).append(' ').append(m.getHomeGoals()).append('-')
                    .append(m.getAwayGoals()).append("\n").append(r.getHeadline()).append("\n")
                    .append(r.getParagraph()).append("\n");
            scan(found, "report " + m.getMatchDateTime(), r.getHeadline() + " " + r.getParagraph());
        }
        for (Message msg : run.game.getAllMessages()) {
            if (msg == null || msg.getMessageTime() == null || msg.getMessageTime().toLocalDate()
                    .isBefore(LocalDate.of(1965, 8, 13))) {
                continue;
            }
            String body = msg.getTitle() + " | " + msg.getPlainTextMessage();
            dump.append("-- ").append(msg.getMessageTime()).append(' ').append(msg.getMessageType()).append("\n")
                    .append(body).append("\n");
            scan(found, "letter " + msg.getMessageType() + " " + msg.getMessageTime(), body);
        }
        Files.writeString(OUT, dump.toString());
        assertTrue(found.isEmpty(), found.toString());
    }

    private static void scan(List<String> found, String where, String text) {
        for (Pattern p : List.of(RAW_KEY, SLOT, WRONG_ERA)) {
            java.util.regex.Matcher mt = p.matcher(text == null ? "" : text);
            while (mt.find()) {
                found.add(where + ": " + mt.group());
            }
        }
    }
}
