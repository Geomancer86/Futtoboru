package com.rndmodgames.futtoboru.autotest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;

/** REV-NAC67-JUJ: Gimnasia de Jujuy Apr 1967 - Apr 1968 (Regional rigged to the Nacional, then nothing rigged); target/nac67-juj/dump.txt */
@Tag("long")
class JujuySeamTest {

    @Test
    void jujuyApr67ToApr68() throws Exception {
        Nac67Seam seam = Nac67Seam.start(Nac67Seam.INTERIOR_CLUB);
        StringBuilder out = new StringBuilder();
        Set<Long> seen = new HashSet<>();
        Set<Long> start = new HashSet<>();
        try {
            seam.snapshot("START", 1967, out);
            squad("START", seam.club(), out, start, null);
            // Regional: rigged wins until the Nacional exists; letters recorded
            while (seam.seatNacional(seam.today()) == null && seam.today().isBefore(LocalDate.of(1967, 9, 30))) {
                seam.day(true);
                letters(seam, seen, out);
            }
            seam.snapshot("NACEVE", 1967, out);
            seam.playTo(LocalDate.of(1967, 12, 20), seen, out);
            seam.snapshot("DEC67", 1967, out);
            squad("DEC67", seam.club(), out, new HashSet<>(), start);
            seam.playTo(LocalDate.of(1968, 4, 15), seen, out);
            seam.snapshot("END68", 1968, out);
            squad("END68", seam.club(), out, new HashSet<>(), start);
            out.append("TRAINERS clubs ").append(seam.clubsWatched).append(" changed ").append(seam.changedClubs.size())
                    .append(" per month ").append(seam.changesPerMonth).append('\n');
            for (Match m : seam.club().getPlayedMatches()) {
                out.append("MATCH ").append(m.getMatchDateTime()).append(' ').append(m.getHomeClubId()).append(' ')
                        .append(m.getHomeGoals()).append('-').append(m.getAwayGoals()).append(' ').append(m.getAwayClubId())
                        .append(" ed ").append(m.getCompetitionEditionId()).append('\n');
            }
        } finally {
            seam.finish();
            Path dir = Path.of("target", "nac67-juj");
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("dump.txt"), out);
        }
    }

    private static void letters(Nac67Seam seam, Set<Long> seen, StringBuilder out) {
        for (com.rndmodgames.futtoboru.data.Message m : seam.run.game.getAllMessages()) {
            if (m != null && seen.add(m.getId())) {
                String t = m.getPlainTextMessage();
                out.append("MSG ").append(m.getMessageTime()).append(" [").append(m.getMessageType()).append("] ")
                        .append(m.getTitle()).append(" :: ").append(t == null ? "" : t.replace('\n', ' ')).append('\n');
            }
        }
    }

    /** squad size, wage median/p90/max; with {@code base}: men in and out since it */
    private static void squad(String label, Club c, StringBuilder out, Set<Long> ids, Set<Long> base) {
        List<Integer> wages = new ArrayList<>();
        for (Player p : c.getPlayers()) {
            ids.add(p.getId());
            PlayerContract k = c.getContractForPlayer(p.getId());
            if (k != null && k.getWeeklyWage() != null) {
                wages.add(k.getWeeklyWage().intValue());
            }
        }
        java.util.Collections.sort(wages);
        out.append("SQUAD ").append(label).append(" men ").append(ids.size()).append(" wages median ")
                .append(wages.isEmpty() ? 0 : wages.get(wages.size() / 2)).append(" p90 ")
                .append(wages.isEmpty() ? 0 : wages.get(wages.size() * 9 / 10)).append(" max ")
                .append(wages.isEmpty() ? 0 : wages.get(wages.size() - 1));
        if (base != null) {
            int in = 0;
            for (Long id : ids) {
                if (!base.contains(id)) {
                    in++;
                }
            }
            int gone = 0;
            for (Long id : base) {
                if (!ids.contains(id)) {
                    gone++;
                }
            }
            out.append(" in ").append(in).append(" out ").append(gone).append(" (since START)");
        }
        out.append('\n');
    }
}
