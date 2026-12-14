package com.rndmodgames.futtoboru.autotest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Match;

/** REV-ARG68-BA: Buenos Aires clubs through the 1967 turn and into 1968; dumps to target/arg68-ba/ (reusable via play) */
@Tag("long")
class Arg68BaSeamTest {

    @Test
    void primeraClubHuracan() throws Exception {
        play("club-atletico-huracan", "huracan", LocalDate.of(1968, 4, 15));
    }

    @Test
    void primeraBClubTigre() throws Exception {
        play("club-atletico-tigre", "tigre", LocalDate.of(1968, 4, 15));
    }

    @Test
    void bigClubRiverPlate() throws Exception {
        play("river-plate-buenos-aires", "river", LocalDate.of(1968, 4, 15));
    }

    /** a 1967 career as {@code club}: letters, snapshots (Jul/Dec 67, Apr 68) and the played matches, into the dump */
    static void play(String club, String name, LocalDate end) throws Exception {
        Nac67Seam seam = Nac67Seam.start(club);
        StringBuilder out = new StringBuilder();
        Set<Long> seen = new HashSet<>();
        try {
            seam.snapshot("START", 1967, out);
            seam.playTo(LocalDate.of(1967, 7, 31), seen, out);
            seam.snapshot("JUL67", 1967, out);
            seam.playTo(LocalDate.of(1967, 12, 20), seen, out);
            seam.snapshot("DEC67", 1967, out);
            seam.playTo(end, seen, out);
            seam.snapshot("END68", 1968, out);
            out.append("TRAINERS clubs ").append(seam.clubsWatched).append(" changed ").append(seam.changedClubs.size())
                    .append(" per month ").append(seam.changesPerMonth).append('\n');
            for (Match m : seam.club().getPlayedMatches()) {
                out.append("MATCH ").append(m.getMatchDateTime()).append(' ').append(m.getHomeClubId()).append(' ')
                        .append(m.getHomeGoals()).append('-').append(m.getAwayGoals()).append(' ').append(m.getAwayClubId())
                        .append(" ed ").append(m.getCompetitionEditionId()).append(" att ").append(m.getAttendance()).append('\n');
            }
        } finally {
            seam.finish();
            Path dir = Path.of("target", "arg68-ba");
            Files.createDirectories(dir);
            Files.writeString(dir.resolve(name + ".txt"), out);
        }
    }
}
