package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.CompetitionEdition;

/** REV-NAC67-IN: the seam seats an interior club (Jujuy, Regional group A) in the 1967 Nacional's 16 */
@Tag("long")
class Nac67SeamTest {

    /** REV-READ: the player's letters of the run as one page (a run that never got a game writes none). */
    private static void lettersOf(Nac67Seam seam, String start) {
        try {
            com.rndmodgames.futtoboru.tables.inbox.ReviewLetters.write(seam.run.game, start, Path.of("target", "review-letters"));
        } catch (Exception | AssertionError e) {
            System.out.println("REV-READ: no letters page for " + start + ": " + e);
        }
    }

    @Test
    void interiorClubReachesTheNacionalsEve() {
        Nac67Seam seam = Nac67Seam.start(Nac67Seam.INTERIOR_CLUB);
        try {
            CompetitionEdition nac = seam.seatNacional(LocalDate.of(1967, 9, 30));
            assertNotNull(nac, "the Nacional opened by 30 Sep 1967");
            assertTrue(Nac67Seam.opened(nac));
            assertTrue(nac.getParticipantClubsIds().contains(seam.run.game.getCurrentClub().getId()),
                    "the interior club is one of the Nacional's clubs");
            assertTrue(nac.getParticipantClubsIds().size() == 16, "16 clubs: " + nac.getParticipantClubsIds().size());
        } finally {
            seam.finish();
        }
    }

    /** REV-NAC67-IN: plays the Nacional through as Jujuy and writes target/nac67-in/dump.txt (letters, matches, money) */
    @Test
    void playTheNacionalThrough() throws Exception {
        Nac67Seam seam = Nac67Seam.start(Nac67Seam.INTERIOR_CLUB);
        StringBuilder out = new StringBuilder();
        try {
            CompetitionEdition nac = seam.seatNacional(LocalDate.of(1967, 9, 30));
            assertNotNull(nac);
            com.rndmodgames.futtoboru.engine.report.AiLedger.enable(true); // AI-LEDGER-1
            com.rndmodgames.futtoboru.data.Club me = seam.run.game.getCurrentClub();
            out.append("EVE ").append(seam.today()).append(" balance ").append(me.getClubBalance()).append('\n');
            Set<Long> seen = new HashSet<>();
            LocalDate end = LocalDate.of(1967, 12, 31);
            while (nac.getChampionsId() == null && !seam.today().isAfter(end)) {
                seam.day(false);
                for (com.rndmodgames.futtoboru.data.Message m : seam.run.game.getAllMessages()) {
                    if (m != null && seen.add(m.getId())) {
                        out.append("MSG ").append(m.getMessageTime()).append(" [").append(m.getMessageType()).append("] ")
                                .append(m.getTitle()).append(" :: ").append(m.getPlainTextMessage()).append('\n');
                    }
                }
            }
            out.append("END ").append(seam.today()).append(" champion ").append(nac.getChampionsId()).append(" balance ")
                    .append(me.getClubBalance()).append('\n');
            for (com.rndmodgames.futtoboru.data.Match m : me.getPlayedMatches()) {
                if (nac.getId().equals(m.getCompetitionEditionId())) {
                    out.append("MATCH ").append(m.getMatchDateTime()).append(' ').append(m.getHomeClubId()).append(' ')
                            .append(m.getHomeGoals()).append('-').append(m.getAwayGoals()).append(' ')
                            .append(m.getAwayClubId()).append(" att ").append(m.getAttendance()).append(" travel ")
                            .append(m.getAwayTravel()).append('\n');
                }
            }
            for (com.rndmodgames.futtoboru.data.LeagueStandingRow r : nac.getFinalStandings()) {
                out.append("ROW ").append(r.getPosition()).append(' ').append(r.getClubId()).append(' ')
                        .append(r.getPlayed()).append(' ').append(r.getPoints()).append('\n');
            }
            for (com.rndmodgames.futtoboru.data.ClubMoneyEntry e : me.getMoneyEvents()) {
                out.append("MONEY ").append(e).append('\n');
            }
            out.append(com.rndmodgames.futtoboru.engine.report.AiLedger.print(seam.run.game, c -> c == me));
        } finally {
            com.rndmodgames.futtoboru.engine.report.AiLedger.enable(false);
            lettersOf(seam, "Nac67In");
            seam.finish();
            Path dir = Path.of("target", "nac67-in");
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("dump.txt"), out);
        }
    }

    /** REV-ARG68-TURN: Jujuy through the 1967 Nacional and into 1968; writes target/arg68-turn/dump.txt */
    @Test
    void theTurnIntoNineteenSixtyEight() throws Exception {
        Nac67Seam seam = Nac67Seam.start(Nac67Seam.INTERIOR_CLUB);
        StringBuilder out = new StringBuilder();
        try {
            CompetitionEdition nac = seam.seatNacional(LocalDate.of(1967, 9, 30));
            assertNotNull(nac);
            Set<Long> seen = new HashSet<>();
            seam.playTo(LocalDate.of(1967, 12, 20), seen, out);
            seam.snapshot("DEC67", 1967, out);
            seam.playTo(LocalDate.of(1968, 3, 10), seen, out);
            seam.snapshot("MAR68", 1968, out);
            for (com.rndmodgames.futtoboru.data.Match m : seam.run.game.getCurrentClub().getPlayedMatches()) {
                if (m.getMatchDateTime() != null && m.getMatchDateTime().getYear() == 1968) {
                    out.append("MATCH ").append(m.getMatchDateTime()).append(' ').append(m.getHomeClubId()).append(' ')
                            .append(m.getHomeGoals()).append('-').append(m.getAwayGoals()).append(' ')
                            .append(m.getAwayClubId()).append(" ed ").append(m.getCompetitionEditionId()).append('\n');
                }
            }
        } finally {
            lettersOf(seam, "Arg68Turn");
            seam.finish();
            Path dir = Path.of("target", "arg68-turn");
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("dump.txt"), out);
        }
    }
}
