package com.rndmodgames.futtoboru.autotest;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SCO-1890: a digest of England's football in a game, to prove a second country leaves it as it was: every match played
 * by a club outside Scotland (date, clubs by data id, score, kind), and England's League fixtures of a season (date,
 * clubs). Only existing APIs, so the same probe runs on the code before a change (the pinned values come from there).
 */
public final class EnglandDigest {

    private EnglandDigest() {
    }

    private static boolean scottish(Club c) {
        return c != null && c.getCountry() != null && "scotland".equals(c.getCountry().getDataId());
    }

    private static String id(SaveGame g, Long clubId) {
        Club c = g.getClubById(clubId);
        return c != null && c.getDataId() != null ? c.getDataId() : String.valueOf(clubId);
    }

    /** Every played match of a club outside Scotland, up to and including {@code until}. */
    public static List<String> played(SaveGame g, LocalDate until) {
        Set<String> out = new HashSet<>();
        for (Club c : g.getAllClubs()) {
            if (c == null || scottish(c) || c.getPlayedMatches() == null) {
                continue;
            }
            for (Match m : c.getPlayedMatches()) {
                if (m == null || m.getMatchDateTime() == null || m.getMatchDateTime().toLocalDate().isAfter(until)) {
                    continue;
                }
                out.add(m.getMatchDateTime() + " " + id(g, m.getHomeClubId()) + " " + id(g, m.getAwayClubId()) + " "
                        + m.getHomeGoals() + "-" + m.getAwayGoals() + " t" + m.getMatchType());
            }
        }
        List<String> sorted = new ArrayList<>(out);
        Collections.sort(sorted);
        return sorted;
    }

    /** England's League fixtures (played or to play) dated from {@code from} to {@code to}: date and clubs. */
    public static List<String> leagueFixtures(SaveGame g, LocalDate from, LocalDate to) {
        Set<String> out = new HashSet<>();
        for (Club c : g.getAllClubs()) {
            if (c == null || scottish(c)) {
                continue;
            }
            for (List<Match> list : List.of(c.getPlayedMatches(), c.getScheduledMatches())) {
                for (Match m : list == null ? List.<Match>of() : list) {
                    if (m == null || m.getMatchType() == null || m.getMatchType() != Match.LEAGUE_MATCH
                            || m.getMatchDateTime() == null) {
                        continue;
                    }
                    LocalDate d = m.getMatchDateTime().toLocalDate();
                    if (!d.isBefore(from) && !d.isAfter(to)) {
                        out.add(d + " " + id(g, m.getHomeClubId()) + " " + id(g, m.getAwayClubId()));
                    }
                }
            }
        }
        List<String> sorted = new ArrayList<>(out);
        Collections.sort(sorted);
        return sorted;
    }

    public static String sha(List<String> lines) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            for (String s : lines) {
                md.update(s.getBytes(StandardCharsets.UTF_8));
                md.update((byte) '\n');
            }
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest()) {
                sb.append(Character.forDigit((b >> 4) & 0xF, 16)).append(Character.forDigit(b & 0xF, 16));
            }
            return sb.substring(0, 16) + "/" + lines.size();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
