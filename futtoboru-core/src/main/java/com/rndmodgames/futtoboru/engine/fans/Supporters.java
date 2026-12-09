package com.rndmodgames.futtoboru.engine.fans;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeMover;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.data.SupportersMood;
import com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FAN-01: the supporters' mood for a club, moved once a week (with the committee's judgement) by the week's results,
 * the derbies, the gates against the ground and the League place. Every club has one (D31). It reads nothing it does
 * not already have and reaches no gate or committee yet (FAN-02). All numbers are placeholders (D30).
 */
public final class Supporters {

    public static final String WIN = "win";
    public static final String DEFEAT = "defeat";
    public static final String HEAVY_DEFEAT = "heavy_defeat";
    public static final String DERBY_WIN = "derby_win";
    public static final String DERBY_DEFEAT = "derby_defeat";
    public static final String BIG_GATE = "big_gate";
    public static final String HIGH_PLACE = "high_place";
    public static final String LOW_PLACE = "low_place";

    /** The bands' upper limits (exclusive): 0 angry, 1 discontented, 2 waiting, 3 warm, 4 devoted. */
    static final int[] BAND_LIMITS = { 20, 40, 60, 80 };
    /** A League place counts after this many games. */
    static final int PLACE_AFTER = 4;
    static final int DRIFT_DIVISOR = 6;
    static final double BIG_GATE_SHARE = 0.6;

    private Supporters() {
    }

    /** @return the club's supporters, made on first use */
    public static SupportersMood of(Club club) {
        if (club.getSupporters() == null) {
            club.setSupporters(new SupportersMood());
        }
        return club.getSupporters();
    }

    /** CHARITY-01: moves the mood at once by {@code delta} (0..100) and keeps the cause (its bundle key is {@link #causeKey}). */
    public static void shift(Club club, LocalDateTime week, int delta, String cause) {
        if (club == null || delta == 0) {
            return;
        }
        SupportersMood s = of(club);
        s.setMood(Math.max(0, Math.min(100, s.getMood() + delta)));
        s.addCauses(List.of(new CommitteeMover(week, cause, delta > 0, Math.abs(delta), null)));
    }

    /** FAN-02: the most the mood moves a crowd, either way (placeholder, D30): devoted +10%, angry -10% */
    public static final double CROWD_BAND = 0.10;
    /** FAN-02: the committee hears a warm crowd from this mood and a cross one below {@link #CROSS_BELOW} */
    public static final int WARM_FROM = 60;
    public static final int CROSS_BELOW = 40;

    /** FAN-02: the share of the crowd a mood draws: 1.0 at an even mood, within 1 +/- {@link #CROWD_BAND} */
    public static double crowdFactor(int mood) {
        return 1.0 + (Math.max(0, Math.min(100, mood)) - SupportersMood.EVEN) / (double) SupportersMood.EVEN * CROWD_BAND;
    }

    /** FAN-02: the crowd a club's supporters bring (1.0 for no club or no mood yet) */
    public static double crowdFactor(Club club) {
        return club == null || club.getSupporters() == null ? 1.0 : crowdFactor(club.getSupporters().getMood());
    }

    /** FAN-02: the gate "why" line for a club's secretary: the crowd's word and stars, and what it does to the sale */
    public static String gateLine(Club club) {
        int mood = club == null || club.getSupporters() == null ? SupportersMood.EVEN : club.getSupporters().getMood();
        int percent = (int) Math.round(Math.abs(crowdFactor(mood) - 1.0) * 100);
        String key = percent == 0 ? "gate_crowd_even" : mood < SupportersMood.EVEN ? "gate_crowd_low" : "gate_crowd_high";
        String word = com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars
                .withText(LanguageModLoader.getValue(bandKey(mood)), stars(mood));
        return LanguageModLoader.format("gate_crowd_head", word) + " " + LanguageModLoader.format(key, percent);
    }

    /** @return the band 0 (angry) to 4 (devoted) of a mood */
    public static int band(int mood) {
        for (int i = 0; i < BAND_LIMITS.length; i++) {
            if (mood < BAND_LIMITS[i]) {
                return i;
            }
        }
        return BAND_LIMITS.length;
    }

    /** D46: the mood's band edges as the cuts of its stars (a star and its word never disagree) */
    public static final double[] STAR_CUTS = { 20, 40, 60, 80 };

    /** D46: the mood 0..100 as exact stars: the secretary hears the crowd directly, no doubt */
    public static com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.Rating stars(int mood) {
        return com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.onScale(mood, STAR_CUTS);
    }

    /** @return the bundle key of the mood's word */
    public static String bandKey(int mood) {
        return "supporters_mood_" + band(mood);
    }

    /** @return the bundle key of a cause */
    public static String causeKey(CommitteeMover cause) {
        return causeKey(cause.getCause());
    }

    /** @return the bundle key of a cause by its name */
    public static String causeKey(String cause) {
        return "supporters_cause_" + cause;
    }

    /**
     * The week's causes, heaviest first, for the matches played in (from, to].
     *
     * @param derby true for a match against a rival
     * @param place the club's League place, or null; {@code size} the clubs in the League
     */
    public static List<CommitteeMover> weekCauses(Club club, Predicate<Match> derby, Integer place, Integer size,
            LocalDateTime from, LocalDateTime to) {
        List<CommitteeMover> out = new ArrayList<>();
        for (Match m : club.getPlayedMatches()) {
            if (m == null || m.getMatchDateTime() == null || !m.getMatchDateTime().isAfter(from)
                    || m.getMatchDateTime().isAfter(to) || m.getHomeGoals() == null || m.getAwayGoals() == null) {
                continue;
            }
            boolean friendly = m.getMatchType() != null && m.getMatchType() == Match.FRIENDLY_MATCH;
            boolean home = club.getId().equals(m.getHomeClubId());
            int margin = home ? m.getHomeGoals() - m.getAwayGoals() : m.getAwayGoals() - m.getHomeGoals();
            boolean rival = !friendly && derby != null && derby.test(m);
            if (margin > 0) {
                add(out, to, WIN, true, friendly ? 1 : 4, m.getId());
                if (rival) {
                    add(out, to, DERBY_WIN, true, 3, m.getId());
                }
            } else if (margin < 0) {
                boolean heavy = margin <= -4;
                add(out, to, heavy ? HEAVY_DEFEAT : DEFEAT, false, friendly ? 1 : heavy ? 5 : 3, m.getId());
                if (rival) {
                    add(out, to, DERBY_DEFEAT, false, 3, m.getId());
                }
            }
        }
        int capacity = club.getStadium() != null && club.getStadium().getCapacity() != null
                ? club.getStadium().getCapacity() : 0;
        int bigGates = 0;
        for (MatchIncome income : club.getMatchIncomes()) {
            if (income != null && income.getAttendance() != null && income.getMatchDate() != null && capacity > 0
                    && club.getId().equals(income.getClubId()) && income.getMatchDate().isAfter(from)
                    && !income.getMatchDate().isAfter(to)
                    && income.getAttendance() / (double) capacity >= BIG_GATE_SHARE) {
                bigGates++;
            }
        }
        add(out, to, BIG_GATE, true, bigGates, null);
        if (place != null && size != null && size >= 3 && club.getMatchesPlayed() != null
                && club.getMatchesPlayed() >= PLACE_AFTER) {
            int third = size / 3;
            if (place <= third) {
                add(out, to, HIGH_PLACE, true, 1, null);
            } else if (place > size - third) {
                add(out, to, LOW_PLACE, false, 1, null);
            }
        }
        out.sort((a, b) -> Integer.compare(b.getWeight(), a.getWeight()));
        return out;
    }

    private static void add(List<CommitteeMover> out, LocalDateTime week, String cause, boolean up, int weight,
            Long matchId) {
        if (weight > 0) {
            out.add(new CommitteeMover(week, cause, up, weight, matchId));
        }
    }

    /** Applies a week's causes to the mood: their net weight, then a drift back towards an even mood. */
    public static void apply(SupportersMood s, List<CommitteeMover> week) {
        int net = 0;
        for (CommitteeMover c : week) {
            net += c.isUp() ? c.getWeight() : -c.getWeight();
        }
        int drift = (int) Math.round((SupportersMood.EVEN - s.getMood()) / (double) DRIFT_DIVISOR);
        s.setMood(Math.max(0, Math.min(100, s.getMood() + net + drift)));
        s.addCauses(week);
    }

    /** One club's week, called with the committee's weekly judgement; {@code tables} caches League tables by id. */
    public static void weekly(SaveGame game, Club club, League league, LocalDateTime from, LocalDateTime to,
            Map<Long, List<Club>> tables) {
        Integer place = null;
        Integer size = null;
        if (league != null && club.getMatchesPlayed() != null && club.getMatchesPlayed() >= PLACE_AFTER) {
            List<Club> table = tables.computeIfAbsent(league.getId(),
                    id -> new LeagueStandingsManager().calculateStandings(league));
            for (int i = 0; i < table.size(); i++) {
                if (club.getId().equals(table.get(i).getId())) {
                    place = i + 1;
                    size = table.size();
                }
            }
        }
        apply(of(club), weekCauses(club, m -> Derbies.isDerby(game, m), place, size, from, to));
    }

    /**
     * The causes worth telling: the heaviest kept on the mood's side (up when the mood is even or better, down
     * otherwise), else the heaviest of all; at most {@code max}, no cause twice.
     */
    public static List<CommitteeMover> told(SupportersMood s, int max) {
        boolean up = s.getMood() >= SupportersMood.EVEN;
        List<CommitteeMover> side = new ArrayList<>();
        for (CommitteeMover c : s.getCauses()) {
            if (c.isUp() == up) {
                side.add(c);
            }
        }
        List<CommitteeMover> pick = side.isEmpty() ? new ArrayList<>(s.getCauses()) : side;
        pick.sort((a, b) -> Integer.compare(b.getWeight(), a.getWeight()));
        List<CommitteeMover> out = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        for (CommitteeMover c : pick) {
            if (out.size() < max && !seen.contains(c.getCause())) {
                seen.add(c.getCause());
                out.add(c);
            }
        }
        return out;
    }

    /** @return the one line the player reads: the mood in a word, and its causes when it has any */
    public static String line(SupportersMood s, int max) {
        List<String> names = new ArrayList<>();
        for (CommitteeMover c : told(s, max)) {
            names.add(c.getCause());
        }
        return line(s.getMood(), names);
    }

    /** @return only the cause half of the line, for a card whose verdict row already shows the mood word */
    public static String causeLine(SupportersMood s, int max) {
        List<String> causes = new ArrayList<>();
        for (CommitteeMover c : told(s, max)) {
            causes.add(LanguageModLoader.getValue(causeKey(c.getCause())));
        }
        return causes.isEmpty() ? LanguageModLoader.getValue("supporters_cause_nothing")
                : LanguageModLoader.format("supporters_cause", String.join(", ", causes));
    }

    /** As {@link #line(SupportersMood, int)}, from a stored mood and cause names (the annual meeting's record). */
    public static String line(int mood, List<String> causeNames) {
        String word = LanguageModLoader.getValue(bandKey(mood));
        List<String> causes = new ArrayList<>();
        for (String c : causeNames) {
            causes.add(LanguageModLoader.getValue(causeKey(c)));
        }
        return causes.isEmpty() ? LanguageModLoader.format("supporters_line_nothing", word)
                : LanguageModLoader.format("supporters_line", word, String.join(", ", causes));
    }
}
