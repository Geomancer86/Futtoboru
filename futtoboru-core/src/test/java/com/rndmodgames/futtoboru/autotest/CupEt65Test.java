package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;

/**
 * REV-CUP65-B: an ECS career where the player's single League Cup ties are given as 1-1 so the replays are played by
 * the engine; the run stops at the first player's match that went to extra time (or 20 Dec) and every extra-time
 * match of the world is checked: scorer ids and goal minutes add up to the score. Long.
 */
@Tag("long")
class CupEt65Test {

    @Test
    void ecsExtraTimeScorersAddUp() throws Exception {
        CupSeam65 seam = CupSeam65.start("west-ham-united", true);
        try {
            LocalDate to = LocalDate.parse(System.getProperty("cup65.to", "1965-12-20"));
            java.util.function.Function<Match, int[]> rig = m -> "football-league-cup".equals(seam.cupOf(m))
                    && m.getBracketPath() != null && !m.getBracketPath().endsWith("R") && !m.getBracketPath().contains("L")
                            ? new int[] { 1, 1 } : null;
            StringBuilder sb = new StringBuilder();
            boolean found = false;
            while (!found && seam.run.problems.isEmpty() && !seam.today().isAfter(to)) {
                seam.day(rig);
                for (Match m : seam.run.game.getCurrentClub().getPlayedMatches()) {
                    found |= Boolean.TRUE.equals(m.getExtraTime());
                }
            }
            int bad = 0;
            for (Club c : seam.run.game.getAllClubs()) {
                for (Match m : c.getPlayedMatches()) {
                    if (seam.cupOf(m) != null && Boolean.TRUE.equals(m.getExtraTime())) {
                        int hs = m.getHomeScorerIds().size(), as = m.getAwayScorerIds().size();
                        int hm = m.getHomeGoalMinutes().size(), am = m.getAwayGoalMinutes().size();
                        boolean ok = hs == m.getHomeGoals() && as == m.getAwayGoals() && hm == hs && am == as;
                        bad += ok ? 0 : 1;
                        sb.append(ok ? "OK  " : "BAD ").append(seam.describe(m)).append(" scorers ").append(hs).append('-')
                                .append(as).append(" minutes ").append(m.getHomeGoalMinutes()).append(m.getAwayGoalMinutes())
                                .append('\n');
                    }
                }
            }
            Path file = Path.of("target", "cup65", "et-ecs.txt");
            Files.createDirectories(file.getParent());
            Files.writeString(file, seam.out + "\n" + sb + "\nPROBLEMS " + seam.run.problems + "\n");
            assertTrue(bad == 0, "extra-time scorers add up: " + file);
        } finally {
            seam.finish();
        }
    }
}
