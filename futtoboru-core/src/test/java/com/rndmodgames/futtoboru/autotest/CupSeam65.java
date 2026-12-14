package com.rndmodgames.futtoboru.autotest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder;

/**
 * REV-CUP65: a reusable seam to see England's 1965-66 cup weeks as a player. A 1965-66 career is pressed day by day
 * like the Continue button; the player's own cup ties can be given a score the day they fall due ({@code rig}: the
 * only thing faked, recorded the way a played match is, so the tie's own rules schedule the replay, play the extra
 * time and so on); everything else is the game's own day. {@link #dump} writes what a secretary would see: each cup
 * match with date, ground, score (after extra time), gate and money, the club's week and its men's health.
 * Test code only.
 */
public final class CupSeam65 {

    public final Career1965 run;
    private final Map<Long, String> cupOfEdition = new HashMap<>();
    private final Set<Long> seenMessages = new HashSet<>();
    private final Set<Long> seenMatches = new HashSet<>();
    public final StringBuilder out = new StringBuilder();

    private CupSeam65(Career1965 run) {
        this.run = run;
    }

    public static CupSeam65 start(String clubDataId, boolean ecs) {
        return new CupSeam65(Career1965.start("1965-66", "england", clubDataId, List.of("england", "scotland"), ecs));
    }

    /** REV-88-1214: the same seam for any start (season data id, country, club) on one country */
    public static CupSeam65 start(String seasonDataId, String country, String clubDataId, boolean ecs) {
        return new CupSeam65(Career1965.start(seasonDataId, country, clubDataId, List.of(country), ecs));
    }

    public void finish() {
        Career1965.finish();
    }

    public LocalDate today() {
        return run.game.getGameDate().toLocalDate();
    }

    /** the cup data id of a match ("fa-cup", "football-league-cup"...), or null when it is no cup tie */
    public String cupOf(Match m) {
        if (m == null || m.getCompetitionEditionId() == null) {
            return null;
        }
        if (cupOfEdition.isEmpty() || !cupOfEdition.containsKey(m.getCompetitionEditionId())) {
            for (Competition c : run.game.getAllCups()) {
                for (CompetitionEdition e : c.getEditions()) {
                    cupOfEdition.put(e.getId(), c.getDataId());
                }
            }
        }
        return cupOfEdition.get(m.getCompetitionEditionId());
    }

    /** one day as the Continue button plays it; {@code rig} gives {home, away} for a player's cup tie due, or null */
    public void day(Function<Match, int[]> rig) {
        FuttoboruGameEngine engine = run.engine;
        LocalDateTime before = run.game.getGameDate();
        for (int press = 0; press < 8 && !run.game.getGameDate().isAfter(before); press++) {
            for (Message m : run.game.getAllMessages()) {
                if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                    m.setIsRead(true);
                    m.setIsMandatory(false);
                }
            }
            if (rig != null) {
                rigDue(rig);
            }
            if (engine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                engine.playMatchAndContinue();
            } else {
                engine.continueGame();
            }
        }
        report();
    }

    private void rigDue(Function<Match, int[]> rig) {
        Club mine = run.game.getCurrentClub();
        if (mine == null || mine.getScheduledMatches() == null) {
            return;
        }
        for (Match m : new ArrayList<>(mine.getScheduledMatches())) {
            if (m != null && cupOf(m) != null && !Boolean.TRUE.equals(m.getIsPlayed()) && m.getMatchDateTime() != null
                    && !m.getMatchDateTime().toLocalDate().isAfter(today()) && m.getHomeClubId() != null
                    && m.getAwayClubId() != null
                    && (mine.getId().equals(m.getHomeClubId()) || mine.getId().equals(m.getAwayClubId()))) {
                int[] score = rig.apply(m);
                if (score != null) {
                    m.setHomeGoals(score[0]);
                    m.setAwayGoals(score[1]);
                    m.setIsPlayed(Boolean.TRUE);
                    out.append("RIGGED ").append(describe(m)).append('\n');
                    new MatchResultRecorder(run.app, run.engine.getMessageManager()).record(m);
                }
            }
        }
    }

    public String name(Long clubId) {
        Club c = clubId == null ? null : run.game.getClubById(clubId);
        return c == null ? "(" + clubId + ")" : c.getName();
    }

    public String describe(Match m) {
        return cupOf(m) + " " + m.getBracketPath() + " R" + m.getRound() + " " + m.getMatchDateTime() + " "
                + name(m.getHomeClubId()) + " v " + name(m.getAwayClubId()) + " @" + m.getVenue() + " "
                + m.getHomeGoals() + "-" + m.getAwayGoals() + (Boolean.TRUE.equals(m.getExtraTime()) ? " aet" : "")
                + " att " + m.getAttendance() + " rev " + m.getMatchRevenue();
    }

    /** the new letters about cups and the player's new cup matches of the day, with his men's health */
    private void report() {
        Club mine = run.game.getCurrentClub();
        for (Message m : run.game.getAllMessages()) {
            if (m != null && seenMessages.add(m.getId())) {
                String text = (m.getTitle() + " " + m.getPlainTextMessage()).toLowerCase();
                if (text.contains("cup") || text.contains("replay") || text.contains("extra time")
                        || text.contains("final") || text.contains("tie")) {
                    out.append("MSG ").append(m.getMessageTime()).append(" [").append(m.getMessageType()).append("] ")
                            .append(m.getTitle()).append(" :: ").append(m.getPlainTextMessage()).append('\n');
                }
            }
        }
        if (mine == null) {
            return;
        }
        for (Match m : mine.getPlayedMatches()) {
            if (cupOf(m) != null && seenMatches.add(m.getId())) {
                int hurt = 0;
                double cond = 0;
                int n = 0;
                for (Player p : mine.getPlayers()) {
                    hurt += p.getInjury() != null ? 1 : 0;
                    cond += p.getCondition() == null ? 0 : p.getCondition();
                    n++;
                }
                out.append("MINE ").append(describe(m)).append(" | balance ").append(mine.getClubBalance())
                        .append(" | hurt ").append(hurt).append(" cond ").append(n == 0 ? 0 : Math.round(cond / n))
                        .append(" | week:");
                LocalDate d = m.getMatchDateTime().toLocalDate();
                List<Match> around = new ArrayList<>(mine.getPlayedMatches());
                around.addAll(mine.getScheduledMatches());
                for (Match o : around) {
                    if (o != null && o != m && o.getMatchDateTime() != null && !o.getMatchDateTime().toLocalDate()
                            .isBefore(d.minusDays(4)) && !o.getMatchDateTime().toLocalDate().isAfter(d.plusDays(4))) {
                        out.append(' ').append(o.getMatchDateTime().toLocalDate()).append(' ')
                                .append(cupOf(o) != null ? cupOf(o) : "league/other").append(' ')
                                .append(name(o.getHomeClubId())).append('-').append(name(o.getAwayClubId())).append(';');
                    }
                }
                out.append('\n');
            }
        }
    }

    /** every cup match of the world with a replay/extra-time/leg/neutral mark, or all of one cup when {@code all} */
    public String worldCups(boolean all) {
        Map<String, Match> sorted = new TreeMap<>();
        Set<Long> ids = new HashSet<>();
        for (Club c : run.game.getAllClubs()) {
            List<Match> both = new ArrayList<>(c.getPlayedMatches());
            both.addAll(c.getScheduledMatches());
            for (Match m : both) {
                String cup = cupOf(m);
                if (cup != null && m.getMatchDateTime() != null && ids.add(m.getId())) {
                    String path = m.getBracketPath() == null ? "" : m.getBracketPath();
                    boolean mark = all || path.endsWith("R") || path.contains("L2") || path.contains("RR")
                            || Boolean.TRUE.equals(m.getExtraTime()) || m.getVenue() != null;
                    if (mark) {
                        sorted.put(m.getMatchDateTime() + " " + cup + " " + path + " " + m.getId(), m);
                    }
                }
            }
        }
        StringBuilder sb = new StringBuilder();
        for (Match m : sorted.values()) {
            sb.append("WORLD ").append(describe(m)).append(" played ").append(m.getIsPlayed()).append('\n');
        }
        return sb.toString();
    }
}
