package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.function.Function;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Match;

/**
 * REV-88-1214: Preston North End 1888-89 on the instant result with its FA Cup ties rigged to wins (the semi-final 1-1
 * first: the replay is at the same neutral ground), to 3 Apr 1889, to see the semi-final, final, gates, letters and
 * the season review as a secretary would. Writes target/cup88/preston.txt. Long.
 */
@Tag("long")
class Cup88SeamTest {

    @Test
    void prestonToTheFinal() throws Exception {
        CupSeam65 seam = new CupSeam65Factory().start();
        try {
            Function<Match, int[]> rig = m -> {
                if (!"fa-cup".equals(seam.cupOf(m))) {
                    return null;
                }
                boolean home = seam.run.game.getCurrentClub().getId().equals(m.getHomeClubId());
                String path = m.getBracketPath() == null ? "" : m.getBracketPath();
                boolean replay = path.endsWith("R");
                boolean semi = m.getMatchDateTime().getMonthValue() == 3 && m.getMatchDateTime().getDayOfMonth() < 25;
                if (semi && !replay) {
                    return new int[] { 1, 1 };
                }
                return home ? new int[] { 2, 0 } : new int[] { 0, 2 };
            };
            LocalDate to = LocalDate.parse(System.getProperty("cup88.to", "1889-05-05"));
            while (seam.run.problems.isEmpty() && !seam.today().isAfter(to)) {
                seam.day(rig);
            }
            Path file = Path.of("target", "cup88", "preston.txt");
            Files.createDirectories(file.getParent());
            Files.writeString(file, seam.out + "\n" + seam.worldCups(true) + "\nPROBLEMS " + seam.run.problems + "\n");
            assertTrue(seam.out.indexOf("RIGGED") >= 0, "the player met an FA Cup tie: " + file);
        } finally {
            seam.finish();
        }
    }

    /** CupSeam65's constructor is private: start through its 1965 factory's own Career */
    private static final class CupSeam65Factory {
        CupSeam65 start() {
            return CupSeam65.start("1888-89", "england", "preston-north-end", false);
        }
    }
}
