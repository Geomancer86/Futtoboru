package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Match;

/**
 * REV-CUP65: plays a 1965-66 First Division club (West Ham United, in both cups) and a Fourth Division club (Lincoln
 * City) to {@code -Dcup65.to} (default 31 Dec 1965; Lincoln 14 Feb 1966) with the player's first League Cup tie given as 1-1, its replay
 * 1-1 too (so extra time is played by the tie's own rules), and writes target/cup65/{club}.txt. Long: ~10-18 min.
 */
@Tag("long")
class CupSeam65Test {

    private static void play(String club, boolean ecs, String defaultTo) throws Exception {
        CupSeam65 seam = CupSeam65.start(club, ecs);
        try {
            LocalDate to = LocalDate.parse(System.getProperty("cup65.to", defaultTo));
            // the player's first League Cup tie and its replay level: the replay goes to extra time
            java.util.function.Function<Match, int[]> rig = m -> "football-league-cup".equals(seam.cupOf(m))
                    && (m.getBracketPath() == null || !m.getBracketPath().contains("RR")) && m.getRound() != null
                    && m.getRound() <= 2 && (m.getBracketPath() == null || m.getBracketPath().length() < 12)
                            ? new int[] { 1, 1 } : null;
            while (seam.run.problems.isEmpty() && !seam.today().isAfter(to)) {
                seam.day(rig);
            }
            Path file = Path.of("target", "cup65", club + (ecs ? "-ecs" : "") + ".txt");
            Files.createDirectories(file.getParent());
            Files.writeString(file, seam.out + "\n" + seam.worldCups(false) + "\nPROBLEMS " + seam.run.problems + "\n");
            assertTrue(seam.out.indexOf("RIGGED") >= 0, "the player met a League Cup tie: " + file);
        } finally {
            seam.finish();
        }
    }

    @Test
    void firstDivisionClub() throws Exception {
        play("west-ham-united", false, "1965-12-31");
    }

    @Test
    void fourthDivisionClub() throws Exception {
        play("lincoln-city", false, "1966-02-14"); // into the FA Cup proper (round 3 on 22 Jan)
    }
}
