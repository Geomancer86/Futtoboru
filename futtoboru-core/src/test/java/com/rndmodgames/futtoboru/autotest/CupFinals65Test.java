package com.rndmodgames.futtoboru.autotest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;

/**
 * REV-CUP65-B: West Ham 1965-66 with every cup tie of the player's won 2-0 (instant), to {@code -Dcup65.to}
 * (default 31 May 1966): writes target/cup65/finals-{club}.txt with the cup ties, ALL letters and the balance. Long.
 */
@Tag("long")
class CupFinals65Test {

    @Test
    void westHamToTheFinals() throws Exception {
        CupSeam65 seam = CupSeam65.start("west-ham-united", false);
        try {
            LocalDate to = LocalDate.parse(System.getProperty("cup65.to", "1966-05-31"));
            java.util.function.Function<Match, int[]> rig = m -> {
                boolean home = seam.run.game.getCurrentClub().getId().equals(m.getHomeClubId());
                return home ? new int[] { 2, 0 } : new int[] { 0, 2 };
            };
            StringBuilder money = new StringBuilder();
            while (seam.run.problems.isEmpty() && !seam.today().isAfter(to)) {
                seam.day(rig);
            }
            Club mine = seam.run.game.getCurrentClub();
            StringBuilder all = new StringBuilder();
            for (Message m : seam.run.game.getAllMessages()) {
                if (m != null) {
                    all.append("ALLMSG ").append(m.getMessageTime()).append(" [").append(m.getMessageType()).append("] ")
                            .append(m.getTitle()).append(" :: ").append(m.getPlainTextMessage()).append('\n');
                }
            }
            Path file = Path.of("target", "cup65", "finals-west-ham.txt");
            Files.createDirectories(file.getParent());
            Files.writeString(file, seam.out + "\nBALANCE " + mine.getClubBalance() + "\n" + seam.worldCups(true) + "\n"
                    + all + "\nPROBLEMS " + seam.run.problems + "\n" + money);
        } finally {
            seam.finish();
        }
    }
}
