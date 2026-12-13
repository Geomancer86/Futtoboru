package com.rndmodgames.futtoboru.autotest;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.preseason.Preseason;
import com.rndmodgames.futtoboru.engine.recruitment.Poaching;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;

/**
 * A-01: what must hold in any game on any day. Each check throws an {@link AssertionError} naming the seed, the
 * date and what is wrong; {@code where} carries the seed and the date.
 */
public final class GameInvariants {

    /** Attributes are on the 3d6 + bonus scale (PlayerAttributeGenerator). */
    static final float ATTRIBUTE_MIN = 3f;
    static final float ATTRIBUTE_MAX = 23f;
    static final int AGE_MIN = 14;
    static final int AGE_MAX = 60;
    /** 1888 pounds: the richest club of the era turned over a few thousand a year */
    static final BigDecimal BALANCE_LIMIT = new BigDecimal("100000");
    /** an injured man is fit again the day after his last day out (InjuryManager.recoverDaily) */
    static final int INJURY_GRACE_DAYS = 1;

    private GameInvariants() {
    }

    static void fail(String where, String what) {
        throw new AssertionError(where + ": " + what);
    }

    static void check(boolean ok, String where, String what) {
        if (!ok) {
            fail(where, what);
        }
    }

    // --------------------------------------------------------------------------------------------- matches

    /**
     * Every match of today was played once, each side by 11 men, or by all its fit men when it had fewer (the
     * documented short side, G-01 kickOff).
     */
    static void todaysSides(String where, SaveGame game, Map<String, Integer> fitBefore, LocalDate day) {
        Map<Long, Match> played = playedById(game);
        // one match a day per club
        Map<Long, Match> todays = new HashMap<>();
        for (Match m : played.values()) {
            if (m.getMatchDateTime() != null && m.getMatchDateTime().toLocalDate().equals(day)) {
                for (Long club : new Long[] { m.getHomeClubId(), m.getAwayClubId() }) {
                    Match other = todays.put(club, m);
                    if (other != null) {
                        Club c = game.getClubById(club);
                        fail(where, (c != null ? c.getName() : club) + " played two matches on " + day + ": "
                                + describe(game, other) + " and " + describe(game, m));
                    }
                }
            }
        }
        for (Map.Entry<String, Integer> e : fitBefore.entrySet()) {
            String[] k = e.getKey().split(":");
            Long id = Long.valueOf(k[0]);
            Match m = played.get(id);
            if (m == null) {
                Match left = scheduledById(game).get(id);
                if (left != null && voidedForDarkness(left, day)) {
                    continue; // ENG-DARKSTOP: played, stopped for bad light, voided and rearranged by the League's rule
                }
                if (left != null) {
                    fail(where, "match " + id + " of " + day + " was not played on its day: " + describe(game, left)
                            + ", postponed from " + left.getPostponedFrom() + " (" + left.getPostponedWhy() + ")");
                }
                continue; // cancelled (a friendly that clashed), no longer anywhere
            }
            TeamSheet sheet = "H".equals(k[1]) ? m.getHomeSheet() : m.getAwaySheet();
            check(sheet != null, where, "match " + id + " has no " + k[1] + " team sheet");
            int expected = Math.min(TeamShape.SLOTS, e.getValue());
            check(sheet.selectedCount() == expected, where, describe(game, m) + " side " + k[1] + " fielded "
                    + sheet.selectedCount() + " men with " + e.getValue() + " fit (expected " + expected + "), sheet "
                    + sheet.getPlayerIds() + " " + sheet.getShape() + ", managed club "
                    + (game.getCurrentClub() != null ? game.getCurrentClub().getName() : null));
        }
    }

    /** Played matches are in exactly the two clubs' lists once; nothing before today is left scheduled. */
    public static void matchesPlayedOnce(String where, SaveGame game, LocalDate today) {
        Map<Long, Integer> seen = new HashMap<>();
        for (Club c : game.getAllClubs()) {
            Set<Long> own = new HashSet<>();
            for (Match m : c.getPlayedMatches()) {
                check(own.add(m.getId()), where, c.getName() + " lists match " + m.getId() + " twice as played");
                check(c.getId().equals(m.getHomeClubId()) || c.getId().equals(m.getAwayClubId()), where,
                        c.getName() + " lists match " + m.getId() + " it did not play");
                check(Boolean.TRUE.equals(m.getIsPlayed()), where, "match " + m.getId() + " in the played list is not played");
                check(m.getHomeGoals() != null && m.getAwayGoals() != null && m.getHomeGoals() >= 0
                        && m.getAwayGoals() >= 0, where, "match " + m.getId() + " has no score");
                seen.merge(m.getId(), 1, Integer::sum);
            }
            for (Match m : c.getScheduledMatches()) {
                check(!own.contains(m.getId()), where, "match " + m.getId() + " both played and scheduled at " + c.getName());
                if (m.getMatchDateTime() != null && m.getHomeClubId() != null && m.getAwayClubId() != null
                        && m.getMatchDateTime().toLocalDate().isBefore(today)) {
                    fail(where, describe(game, m) + " was never played (listed by " + c.getName() + ")");
                }
            }
        }
        for (Map.Entry<Long, Integer> e : seen.entrySet()) {
            check(e.getValue() == 2, where, "match " + e.getKey() + " is in " + e.getValue() + " played lists, not 2");
        }
    }

    /**
     * FIX-UNPLAYED90: a fixture played on {@code day}, stopped by the referee for bad light before its score could
     * stand and voided (DarkStops.voidAndReplay): it is back in the scheduled lists, unplayed, on a later day with the
     * why "darkness" (ENG-FOGSTOP: or "fog"). Not a match left unplayed.
     */
    static boolean voidedForDarkness(Match m, LocalDate day) {
        return com.rndmodgames.futtoboru.engine.simulation.DarkStops.voids(m) > 0
                && com.rndmodgames.futtoboru.engine.simulation.DarkStops.isStopWhy(m.getPostponedWhy())
                && m.getDarkVoidMinute() != null && !Boolean.TRUE.equals(m.getIsPlayed())
                && m.getMatchDateTime() != null && m.getMatchDateTime().toLocalDate().isAfter(day);
    }

    /** A match in words: id, kind, clubs, date, competition, round, score, played flag. */
    static String describe(SaveGame game, Match m) {
        Club h = m.getHomeClubId() != null ? game.getClubById(m.getHomeClubId()) : null;
        Club a = m.getAwayClubId() != null ? game.getClubById(m.getAwayClubId()) : null;
        String kind = m.getMatchType() == null ? "?" : switch (m.getMatchType()) {
            case Match.LEAGUE_MATCH -> "league";
            case Match.CUP_MATCH -> "cup";
            case Match.FRIENDLY_MATCH -> "friendly";
            default -> "type " + m.getMatchType();
        };
        return kind + " match " + m.getId() + " " + (h != null ? h.getName() : m.getHomeClubId()) + " v "
                + (a != null ? a.getName() : m.getAwayClubId()) + " on " + m.getMatchDateTime() + " (competition "
                + m.getCompetitionId() + "/" + m.getCompetitionEditionId() + ", round " + m.getRound() + " "
                + m.getBracketPath() + ", played " + m.getIsPlayed() + " " + m.getHomeGoals() + "-" + m.getAwayGoals()
                + ")";
    }

    static Map<Long, Match> playedById(SaveGame game) {
        Map<Long, Match> out = new HashMap<>();
        for (Club c : game.getAllClubs()) {
            for (Match m : c.getPlayedMatches()) {
                out.put(m.getId(), m);
            }
        }
        return out;
    }

    static Map<Long, Match> scheduledById(SaveGame game) {
        Map<Long, Match> out = new HashMap<>();
        for (Club c : game.getAllClubs()) {
            for (Match m : c.getScheduledMatches()) {
                out.put(m.getId(), m);
            }
        }
        return out;
    }

    // --------------------------------------------------------------------------------------------- tables

    /**
     * The live table of each league adds up (W+D+L=P, points from the rules, goals for = goals against) and equals
     * the league matches of the running edition played so far.
     */
    /** SCOT-PLAY-2: the points the club's body took off it since the edition began (under-the-table verdicts) */
    static int sanctionedPoints(SaveGame game, Club club, CompetitionEdition edition) {
        int off = 0;
        for (com.rndmodgames.futtoboru.data.recruitment.UnderTheTable u : game.getUnderTheTable()) {
            java.time.LocalDateTime when = u.getMade(); // the latest of its days: the verdict comes after them
            for (java.time.LocalDateTime d : new java.time.LocalDateTime[] { u.getInquiry(), u.getDue() }) {
                when = d != null && (when == null || d.isAfter(when)) ? d : when;
            }
            if (u != null && club.getId() != null && club.getId().equals(u.getClub())
                    && com.rndmodgames.futtoboru.data.recruitment.UnderTheTable.POINTS.equals(u.getVerdict())
                    && (edition.getStartDate() == null || when == null || !when.isBefore(edition.getStartDate()))) {
                off += com.rndmodgames.futtoboru.engine.recruitment.AmateurismoMarron.POINTS_OFF;
            }
        }
        // FIX-LINDEBT3: a bribery scandal (Hazards, W-10) takes its points off too: "<day> bribery-scandal <club>"
        // with ";points=n" in the hazard log, on a day of this edition
        String suffix = " " + com.rndmodgames.futtoboru.engine.era.Hazards.SCANDAL + " " + club.getId();
        for (Map.Entry<String, String> e : game.getHazardLog().entrySet()) {
            if (club.getId() == null || !e.getKey().endsWith(suffix)) {
                continue;
            }
            java.time.LocalDate day = java.time.LocalDate.parse(e.getKey().substring(0, e.getKey().indexOf(' ')));
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?:^|;)points=(\\d+)").matcher(e.getValue());
            if (m.find() && (edition.getStartDate() == null || !day.isBefore(edition.getStartDate().toLocalDate()))) {
                off += Integer.parseInt(m.group(1));
            }
        }
        return off;
    }

    private static String hazardsOf(SaveGame game, Club club) {
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, String> e : game.getHazardLog().entrySet()) {
            if (e.getKey().endsWith(" " + club.getId())) {
                b.append('[').append(e.getKey()).append(": ").append(e.getValue()).append(']');
            }
        }
        return b.length() == 0 ? "none" : b.toString();
    }

    public static void tables(String where, SaveGame game) {
        if (game.getMainAuthority() == null) {
            return;
        }
        Map<Long, Match> played = playedById(game);
        for (League league : game.getMainAuthority().getLeagues()) {
            if (league.getEditions().isEmpty() || league.getLeagueClubs() == null) {
                continue;
            }
            CompetitionEdition edition = league.getEditions().get(league.getEditions().size() - 1);
            if (!edition.getFinalStandings().isEmpty()) {
                continue; // between the final table and the next season's start
            }
            CompetitionRules rules = league.getRulesOrDefault();
            Map<Long, int[]> fromMatches = new HashMap<>();
            Set<Long> members = new HashSet<>();
            for (Club c : league.getLeagueClubs()) {
                members.add(c.getId());
            }
            for (Match m : played.values()) {
                // league fixtures carry no edition id: the edition's dates and the league's clubs place them
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH && inEdition(m, edition)
                        && members.contains(m.getHomeClubId()) && members.contains(m.getAwayClubId())) {
                    // FIX-NAC67-E: a match of another competition the clubs play as a league (a Torneo Regional
                    // group of two Liga Cordobesa clubs) is not their league's
                    if (com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder.countsInRow(game, m,
                            game.getClubById(m.getHomeClubId()))) {
                        add(fromMatches, m.getHomeClubId(), m.getHomeGoals(), m.getAwayGoals());
                    }
                    if (com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder.countsInRow(game, m,
                            game.getClubById(m.getAwayClubId()))) {
                        add(fromMatches, m.getAwayClubId(), m.getAwayGoals(), m.getHomeGoals());
                    }
                }
            }
            int gf = 0;
            int ga = 0;
            int n = league.getLeagueClubs().size();
            for (Club c : league.getLeagueClubs()) {
                String w = where + " " + league.getName() + " " + c.getName();
                int p = nz(c.getMatchesPlayed());
                check(p == nz(c.getMatchesWon()) + nz(c.getMatchesDrawn()) + nz(c.getMatchesLost()), w, "W+D+L != P");
                int earned = nz(c.getMatchesWon()) * rules.getPointsForWin()
                        + nz(c.getMatchesDrawn()) * rules.getPointsForDraw()
                        + nz(c.getMatchesLost()) * rules.getPointsForLoss();
                // SCOT-PLAY-2: points the club's body took off it this season (an under-the-table verdict) are
                // the rules too: the table may stand that much below what the matches earned (never below 0)
                int off = sanctionedPoints(game, c, edition);
                int points = nz(c.getPoints());
                check(points == earned || points >= 0 && points < earned && earned - points <= off, w,
                        "points do not follow the rules (" + points + " pts, the matches earn " + earned + " at "
                                + rules.getPointsForWin() + "/" + rules.getPointsForDraw() + "/"
                                + rules.getPointsForLoss() + ", sanctions " + off + ", hazards "
                                + hazardsOf(game, c) + ")");
                check(p <= 2 * (n - 1), w, "played " + p + " of " + 2 * (n - 1));
                int[] r = fromMatches.getOrDefault(c.getId(), new int[5]);
                String rec = p + "p " + nz(c.getMatchesWon()) + "w " + nz(c.getMatchesDrawn()) + "d "
                        + nz(c.getGoalsScored()) + "-" + nz(c.getGoalsConceded());
                String mat = r[0] + "p " + r[1] + "w " + r[2] + "d " + r[3] + "-" + r[4];
                check(rec.equals(mat), w, "table row " + rec + " but the played league matches give " + mat);
                gf += nz(c.getGoalsScored());
                ga += nz(c.getGoalsConceded());
            }
            check(gf == ga, where + " " + league.getName(), "goals for " + gf + " != goals against " + ga);
        }
    }

    /** the club's under-the-table cases with a verdict, for a failure's message */
    private static String verdictsOf(SaveGame game, Club c) {
        StringBuilder out = new StringBuilder();
        for (com.rndmodgames.futtoboru.data.recruitment.UnderTheTable u : game.getUnderTheTable()) {
            if (u != null && c.getId() != null && c.getId().equals(u.getClub()) && u.getVerdict() != null) {
                out.append('[').append(u.getVerdict()).append(" made ").append(u.getMade()).append(" inquiry ")
                        .append(u.getInquiry()).append(" due ").append(u.getDue()).append(']');
            }
        }
        return out.toString();
    }

    static boolean inEdition(Match m, CompetitionEdition edition) {
        // ROLL-FLOW: a carried career's first edition is dated from its 1 April start, and the save's own April
        // matches of the season before sit in those dates: a match of an earlier season (engagements turn on 1 May)
        // is never the edition's
        return m.getMatchDateTime() != null && edition.getStartDate() != null
                && !m.getMatchDateTime().toLocalDate().isBefore(edition.getStartDate().toLocalDate())
                && com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonOf(
                        m.getMatchDateTime().toLocalDate()) >= com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar
                                .startYearOf(edition.getStartDate().toLocalDate())
                && (edition.getEndDate() == null
                        || !m.getMatchDateTime().toLocalDate().isAfter(edition.getEndDate().toLocalDate()));
    }

    private static void add(Map<Long, int[]> rows, Long club, Integer scored, Integer conceded) {
        int[] r = rows.computeIfAbsent(club, k -> new int[5]);
        r[0]++;
        int s = nz(scored);
        int c = nz(conceded);
        if (s > c) {
            r[1]++;
        } else if (s == c) {
            r[2]++;
        }
        r[3] += s;
        r[4] += c;
    }

    static int nz(Integer i) {
        return i == null ? 0 : i;
    }

    /** A cup edition that has its winner leaves no tie unplayed in any club's fixtures. */
    public static void finishedCupsLeaveNoTies(String where, SaveGame game) {
        Set<Long> finished = new HashSet<>();
        for (Competition c : game.getAllCups()) {
            for (CompetitionEdition e : c.getEditions()) {
                if (e.getChampionsId() != null) {
                    finished.add(e.getId());
                }
            }
        }
        for (Club c : game.getAllClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (m.getCompetitionEditionId() != null && finished.contains(m.getCompetitionEditionId())) {
                    fail(where, describe(game, m) + " is still in " + c.getName()
                            + "'s fixtures after its cup was won");
                }
            }
        }
    }

    /** Each competition has one edition per football year, and no two at once. */
    public static void oneEditionPerSeason(String where, SaveGame game) {
        List<Competition> all = new ArrayList<>(game.getAllCups());
        all.addAll(game.getAllLeagues());
        for (Competition c : all) {
            Set<Integer> years = new HashSet<>();
            Set<Long> ids = new HashSet<>();
            for (CompetitionEdition e : c.getEditions()) {
                if (!ids.add(e.getId())) {
                    continue; // the same edition listed by the league and the competition
                }
                if (e.getStartDate() != null) {
                    int y = CommitteeManager.footballYear(e.getStartDate());
                    check(years.add(y), where, c.getName() + " has two editions in " + y + "-" + (y + 1));
                }
            }
        }
    }

    // --------------------------------------------------------------------------------------------- clubs

    /**
     * At the start of a season (1 September): every club has a ground, a secretary (or his post advertised) and
     * at least 11 registered men.
     */
    static void clubsAtSeasonStart(String where, SaveGame game, List<JobOpening> openings) {
        Profession secretary = DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY);
        Set<Long> advertised = new HashSet<>();
        for (JobOpening o : openings) {
            if (secretary.getId().equals(o.getProfessionId())) {
                advertised.add(o.getClubId());
            }
        }
        for (Club c : game.getAllClubs()) {
            String w = where + " " + c.getName();
            check(c.getStadium() != null, w, "no ground");
            // D36-9b: the player is his own club's secretary (never stored)
            Object sec = com.rndmodgames.futtoboru.engine.recruitment.StaffRoles.topPostOf(game, c);
            check(sec != null || advertised.contains(c.getId()), w, "no secretary and the post is not advertised");
            check(c.getPlayers().size() >= TeamShape.SLOTS, w, "only " + c.getPlayers().size() + " registered men");
        }
    }

    /** Each man is registered once, at one club (not twice in a squad, not at two clubs, not also a free agent). */
    public static void oneClubPerMan(String where, SaveGame game) {
        Map<Long, String> at = new HashMap<>();
        for (Club c : game.getAllClubs()) {
            for (Player p : c.getPlayers()) {
                check(p != null && p.getId() != null, where + " " + c.getName(), "a squad man without an id");
                String before = at.put(p.getId(), c.getName());
                check(before == null, where, "player " + p.getId() + " is registered at " + before + " and at "
                        + c.getName());
            }
        }
        for (Player p : game.getFreeAgents()) {
            check(!at.containsKey(p.getId()), where, "free agent " + p.getId() + " is also at " + at.get(p.getId()));
        }
    }

    /** ALL-01a: the one-league rule, a club is listed by at most one league at a time. */
    public static void oneLeaguePerClub(String where, SaveGame game) {
        List<Club> twice = com.rndmodgames.futtoboru.engine.season.Leagues.inTwoLeagues(game);
        check(twice.isEmpty(), where, "clubs in two leagues: " + twice);
    }

    /** Engagements: one running engagement per squad man, none for a man who left, no negative pay. */
    public static void contracts(String where, SaveGame game, int runningSeason) {
        // LG-1892h: after 30 April the rollover may wait for an annual meeting (test-match replays push it into May);
        // a man signed then is engaged for the coming season (CandidatePools.poolSeason), which covers him
        boolean waiting = game.getGameDate() != null && game.getGameDate().toLocalDate()
                .isAfter(com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonEnd(runningSeason).toLocalDate());
        for (Club c : game.getAllClubs()) {
            String w = where + " " + c.getName();
            Set<Long> squad = new HashSet<>();
            for (Player p : c.getPlayers()) {
                squad.add(p.getId());
            }
            Set<Long> engaged = new HashSet<>();
            for (PlayerContract k : c.getPlayerContracts()) {
                if (k == null || !Boolean.TRUE.equals(k.getIsActive())) {
                    continue;
                }
                check(k.getWeeklyWage() != null && k.getWeeklyWage().signum() >= 0, w, "engagement of "
                        + k.getPlayerId() + " has wage " + k.getWeeklyWage());
                check(k.getSummerWage() != null && k.getSummerWage().signum() >= 0, w, "engagement of "
                        + k.getPlayerId() + " has summer pay " + k.getSummerWage());
                check(squad.contains(k.getPlayerId()), w, "pays an engagement to " + k.getPlayerId()
                        + ", who is not in the squad");
                if (k.getSeason() != null && k.getSeason() == runningSeason) {
                    check(engaged.add(k.getPlayerId()), w, "two running engagements for " + k.getPlayerId());
                } else if (waiting && k.getSeason() != null && k.getSeason() == runningSeason + 1) {
                    engaged.add(k.getPlayerId());
                } else if (k.getSeason() != null && k.getSeason() > runningSeason && k.getStartDate() != null
                        && game.getGameDate() != null && !k.getStartDate().isAfter(game.getGameDate())) {
                    // CARRY-90: a club founded before its league's first season (the Irish League's founders, 14 March
                    // 1890) engages its men from the founding day to the end of that first season (SCO-1890 loader):
                    // already running, so it covers him; the 1 May rollover leaves such a club alone (nothing ends)
                    check(engaged.add(k.getPlayerId()), w, "two running engagements for " + k.getPlayerId());
                }
            }
            for (Long id : squad) {
                check(engaged.contains(id), w, "squad man " + id + " has no engagement for " + runningSeason);
            }
            BigDecimal bill = ContractTerms.wageBill(c, false);
            check(bill.signum() >= 0, w, "wage bill " + bill);
        }
    }

    /** Finite, plausible numbers: attributes 3-23, ages, balances. */
    static void values(String where, SaveGame game, LocalDate today) {
        for (Club c : game.getAllClubs()) {
            String w = where + " " + c.getName();
            BigDecimal b = c.getClubBalance();
            check(b != null, w, "no balance");
            check(b.abs().compareTo(BALANCE_LIMIT) < 0, w, "balance " + b + " beyond +-" + BALANCE_LIMIT);
            check(c.getSeasonIncome() == null || c.getSeasonIncome().signum() >= 0, w, "season income "
                    + c.getSeasonIncome());
            check(c.getSeasonExpenditure() == null || c.getSeasonExpenditure().signum() >= 0, w,
                    "season expenditure " + c.getSeasonExpenditure());
            for (Player p : c.getPlayers()) {
                attributes(w, p);
                if (p.getPerson() != null && p.getPerson().getBirthDate() != null) {
                    int age = ContractTerms.age(p, today);
                    check(age >= AGE_MIN && age <= AGE_MAX, w, "player " + p.getId() + " is " + age);
                }
            }
        }
    }

    private static final List<Method> ATTRIBUTES = new ArrayList<>();

    static {
        for (Method m : Player.class.getMethods()) {
            if (m.getName().startsWith("get") && m.getReturnType() == Float.class && m.getParameterCount() == 0) {
                ATTRIBUTES.add(m);
            }
        }
    }

    static void attributes(String where, Player p) {
        for (Method m : ATTRIBUTES) {
            Float v;
            try {
                v = (Float) m.invoke(p);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            if (v == null) {
                continue;
            }
            check(!v.isNaN() && !v.isInfinite() && v >= ATTRIBUTE_MIN && v <= ATTRIBUTE_MAX, where,
                    "player " + p.getId() + " " + m.getName().substring(3) + " = " + v);
        }
    }

    /**
     * R-04: every perceived range (each observer's and the club view) holds the man's true value, for every man the
     * club has seen and the candidates of its own region; the club's own men are exact.
     */
    static void perceivedRangesHoldTheTruth(String where, SaveGame game,
            com.rndmodgames.futtoboru.engine.random.RandomSource root) {
        Club mine = game.getCurrentClub();
        if (mine == null) {
            return;
        }
        Map<Long, Player> men = new HashMap<>();
        Map<Long, com.rndmodgames.futtoboru.data.recruitment.Candidate> candidates = new HashMap<>();
        for (Club c : game.getAllClubs()) {
            for (Player p : c.getPlayers()) {
                if (p != null && p.getId() != null) {
                    men.put(p.getId(), p);
                }
            }
        }
        com.rndmodgames.futtoboru.data.recruitment.PoolRegion own =
                com.rndmodgames.futtoboru.engine.recruitment.CandidatePools.regionOf(mine);
        for (com.rndmodgames.futtoboru.data.recruitment.Candidate c : game.getCandidates()) {
            if (c != null && c.getPlayer() != null && c.getPlayer().getId() != null) {
                men.put(c.getPlayer().getId(), c.getPlayer());
                candidates.put(c.getPlayer().getId(), c);
            }
        }
        Set<Long> check = new HashSet<>();
        for (com.rndmodgames.futtoboru.data.recruitment.Knowledge k : game.getKnowledge()) {
            check.add(k.getPlayer());
        }
        for (com.rndmodgames.futtoboru.data.recruitment.Candidate c : candidates.values()) {
            if (own != null && own.dataId().equals(c.getRegion())) {
                check.add(c.getPlayer().getId());
            }
        }
        check.add(mine.getPlayers().isEmpty() ? null : mine.getPlayers().get(0).getId());
        for (Long id : check) {
            Player p = men.get(id);
            if (p == null) {
                continue; // a man who left the game (released, retired)
            }
            com.rndmodgames.futtoboru.engine.recruitment.Perception.Report r =
                    com.rndmodgames.futtoboru.engine.recruitment.Perception.report(game, p, candidates.get(id), root);
            for (com.rndmodgames.futtoboru.engine.recruitment.Perception.Attr a
                    : com.rndmodgames.futtoboru.engine.recruitment.Perception.ATTRIBUTES) {
                Float truth = a.of(p);
                if (truth == null) {
                    continue;
                }
                com.rndmodgames.futtoboru.engine.recruitment.Perception.Range club = r.consensus().get(a);
                check(club.contains(truth), where, "club view of player " + id + " " + a + " " + club
                        + " misses " + truth);
                check(!r.known() || club.width() == 0f, where, "own player " + id + " " + a + " not exact");
                for (com.rndmodgames.futtoboru.engine.recruitment.Perception.ObserverView v : r.observers()) {
                    com.rndmodgames.futtoboru.engine.recruitment.Perception.Range o = v.ranges().get(a);
                    check(o.contains(truth), where, v.observer() + " on player " + id + " " + a + " " + o
                            + " misses " + truth);
                }
            }
        }
    }

    /**
     * R-05: no man is twice on one club's shortlist (one entry per club and man, whatever its status), and every man
     * an entry names exists: a candidate of the pools or a free agent, at no club.
     */
    static void shortlistsAreSound(String where, SaveGame game) {
        Map<Long, Player> men = com.rndmodgames.futtoboru.engine.recruitment.Shortlists.men(game);
        Set<Long> atClubs = new HashSet<>();
        for (Club c : game.getAllClubs()) {
            for (Player p : c.getPlayers()) {
                if (p != null && p.getId() != null) {
                    atClubs.add(p.getId());
                }
            }
        }
        Set<String> seen = new HashSet<>();
        for (com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry e : game.getShortlist()) {
            check(seen.add(e.getClub() + ":" + e.getPlayer()), where, "player " + e.getPlayer()
                    + " is on club " + e.getClub() + "'s shortlist twice");
            check(men.containsKey(e.getPlayer()), where, e + ": the man is neither a candidate nor a free agent");
            check(!atClubs.contains(e.getPlayer()), where, e + ": the man is in a squad");
            check(game.getClubById(e.getClub()) != null, where, e + ": no such club");
        }
    }

    /**
     * R-07: every squad man has an engagement (professional, or an amateur's expenses-only one); no man is registered
     * with two clubs in a season where the rules ask for consent (a later professional registration must be the FA
     * Council's consented move from the earlier club; an amateur's needs none);
     * a man waiting for his registration waits at the club he is in, and only he is marked unregistered.
     */
    public static void signingsAreSound(String where, SaveGame game) {
        for (Club c : game.getAllClubs()) {
            for (Player p : c.getPlayers()) {
                PlayerContract k = c.getContractForPlayer(p.getId());
                check(k != null && (k.isAmateur() || Boolean.TRUE.equals(k.getIsActive())), where + " " + c.getName(),
                        "squad man " + p.getId() + " has no engagement");
                if (p.getRegistrationDue() != null) {
                    com.rndmodgames.futtoboru.data.recruitment.Registration r =
                            com.rndmodgames.futtoboru.engine.recruitment.Registrations.pendingOf(game, p.getId());
                    check(r != null && c.getId().equals(r.getClub()), where + " " + c.getName(), "player " + p.getId()
                            + " is marked unregistered without a pending registration here");
                }
            }
        }
        Map<String, com.rndmodgames.futtoboru.data.recruitment.Registration> first = new HashMap<>();
        for (com.rndmodgames.futtoboru.data.recruitment.Registration r : game.getRegistrations()) {
            if (r.isPending() && !r.isConsent()) {
                Club c = game.getClubById(r.getClub());
                boolean in = false;
                for (Player p : c != null ? c.getPlayers() : List.<Player>of()) {
                    in |= p != null && r.getPlayer().equals(p.getId());
                }
                check(in, where, r + ": pending, but the man is not in the club's squad");
            }
            if (!com.rndmodgames.futtoboru.data.recruitment.Registration.APPROVED.equals(r.getStatus())) {
                continue;
            }
            String key = r.getPlayer() + ":" + r.getSeason();
            com.rndmodgames.futtoboru.data.recruitment.Registration before = first.get(key);
            // SCOT-PLAY-2: registrations with clubs of two associations (a Scot's with his SFA club, then the FA
            // professional forms of a Scotch professor) are two registers: no FA consent joins them
            if (before != null && !before.getClub().equals(r.getClub()) && consentNeeded(game, r)
                    && sameCountry(game.getClubById(before.getClub()), game.getClubById(r.getClub()))) {
                check(r.isConsent() && before.getClub().equals(r.getFromClub()), where, "player " + r.getPlayer()
                        + " is registered with clubs " + before.getClub() + " and " + r.getClub() + " in "
                        + r.getSeason() + " (" + before + ", " + r + ")");
            }
            first.put(key, r);
        }
    }

    /**
     * FIX-RED7: a second registration needs the FA Council's consent only where {@code recruitment/rules.json} says so
     * on the day he signed: the 1885/1888 rules apply to professionals, so an amateur released in mid-season (SQD-01,
     * MOR-02) may sign for another club as an amateur without it, as amateurs did.
     */
    /** SCOT-PLAY-2: true when both clubs register with the same association (same country; unknown counts as same) */
    private static boolean sameCountry(Club a, Club b) {
        if (a == null || b == null || a.getCountry() == null || b.getCountry() == null
                || a.getCountry().getDataId() == null) {
            return true;
        }
        return a.getCountry().getDataId().equals(b.getCountry().getDataId());
    }

    private static boolean consentNeeded(com.rndmodgames.futtoboru.system.SaveGame game,
            com.rndmodgames.futtoboru.data.recruitment.Registration r) {
        java.time.LocalDate day = r.getSigned() != null ? r.getSigned().toLocalDate()
                : r.getApproval() != null ? r.getApproval().toLocalDate() : null;
        return day == null || com.rndmodgames.futtoboru.engine.recruitment.Registrations.rule(
                com.rndmodgames.futtoboru.data.recruitment.RegistrationRule.Kind.SECOND_REGISTRATION_CONSENT, day,
                r.isProfessional(), game.getClubById(r.getClub())) != null; // FIX-1211a: the club's country's rule
    }

    /**
     * G-09: every man's condition is within 0..100; every special week away was paid once (one one-off training
     * expense per booked week, at its cost) and a tie has at most one week booked. MED-01: the other one-off "other"
     * payments are bone-setter's fees, each matched by its treatment (no payment for a week never booked).
     */
    /** TRAVEL-01 journey cost on an away match of that day, or a PRESS-01 famous friendly fixed that moment at home. */
    static boolean travelOrFamousFriendly(Club c, com.rndmodgames.futtoboru.data.ClubExpenses e) {
        for (List<Match> list : java.util.Arrays.asList(c.getPlayedMatches(), c.getScheduledMatches())) {
            for (Match m : list == null ? List.<Match>of() : list) {
                if (m == null) {
                    continue;
                }
                if (c.getId().equals(m.getAwayClubId()) && m.getAwayTravelPence() != null
                        && m.getMatchDateTime() != null
                        && m.getMatchDateTime().toLocalDate().equals(e.getPeriodStart().toLocalDate())
                        && com.rndmodgames.futtoboru.engine.recruitment.Shortlists.pounds(m.getAwayTravelPence())
                                .compareTo(e.getOtherExpenses()) == 0) {
                    return true;
                }
                // FIX-UNPLAYED90: the journey to a match stopped for bad light and voided was made and paid on its
                // first day; the void clears the match's travel (DarkStops.clearPlay), the replay books its own
                // FIX-PINS41: a voided match may have been put off before it was stopped (postponedFrom keeps the
                // first day, not the voided one): its fare is tied to it by the record's tag (Travel.tagOf)
                if (c.getId().equals(m.getAwayClubId()) && m.getDarkVoids() != null && m.getDarkVoids() > 0
                        && com.rndmodgames.futtoboru.engine.travel.Travel.tagOf(m).equals(e.getTag())) {
                    return true;
                }
                if (c.getId().equals(m.getAwayClubId()) && m.getDarkVoids() != null && m.getDarkVoids() > 0
                        && m.getPostponedFrom() != null
                        && m.getPostponedFrom().toLocalDate().equals(e.getPeriodStart().toLocalDate())) {
                    return true;
                }
                if (c.getId().equals(m.getHomeClubId()) && m.getMatchType() != null
                        && m.getMatchType() == Match.FRIENDLY_MATCH && e.getPeriodStart().equals(m.getProposeDateTime())) {
                    return true;
                }
            }
        }
        return false;
    }

    public static void training(String where, SaveGame game) {
        java.time.LocalDateTime today = game.getGameDate();
        for (Club c : game.getAllClubs()) {
            String w = where + " " + c.getName();
            for (Player p : c.getPlayers()) {
                Double cond = p.getCondition();
                check(cond == null || (!cond.isNaN() && cond >= 0 && cond <= 100), w,
                        "player " + p.getId() + " condition " + cond);
            }
            com.rndmodgames.futtoboru.data.ClubTraining t = c.getTraining();
            List<com.rndmodgames.futtoboru.data.SpecialTrainingWeek> weeks = t != null ? t.getWeeks() : List.of();
            BigDecimal booked = BigDecimal.ZERO;
            java.util.Set<Long> ties = new HashSet<>();
            for (com.rndmodgames.futtoboru.data.SpecialTrainingWeek wk : weeks) {
                check(ties.add(wk.getMatchId()), w, "two weeks away booked for match " + wk.getMatchId());
                booked = booked.add(com.rndmodgames.futtoboru.engine.recruitment.Shortlists.pounds(wk.getTotalPence()));
            }
            List<com.rndmodgames.futtoboru.data.ClubExpenses> oneOffs = new ArrayList<>();
            for (com.rndmodgames.futtoboru.data.ClubExpenses e : c.getExpensesHistory()) {
                if (e != null && com.rndmodgames.futtoboru.engine.recruitment.Shortlists.ONE_OFF.equals(e.getPeriodType())
                        && e.getOtherExpenses() != null && e.getOtherExpenses().signum() > 0) {
                    oneOffs.add(e);
                }
            }
            // each week away is paid by its own record (booked on the day, at its cost) ...
            java.util.Set<com.rndmodgames.futtoboru.data.ClubExpenses> used =
                    java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
            Map<java.time.YearMonth, BigDecimal> unpaid = new HashMap<>();
            for (com.rndmodgames.futtoboru.data.SpecialTrainingWeek wk : weeks) {
                BigDecimal cost = com.rndmodgames.futtoboru.engine.recruitment.Shortlists.pounds(wk.getTotalPence());
                com.rndmodgames.futtoboru.data.ClubExpenses hit = null;
                for (com.rndmodgames.futtoboru.data.ClubExpenses e : oneOffs) {
                    if (!used.contains(e) && single(e) && e.getPeriodStart().equals(wk.getBookedOn())
                            && e.getOtherExpenses().compareTo(cost) == 0) {
                        hit = e;
                        break;
                    }
                }
                if (hit != null) {
                    used.add(hit);
                } else if (wk.getBookedOn() != null) {
                    unpaid.merge(java.time.YearMonth.from(wk.getBookedOn()), cost, BigDecimal::add);
                }
            }
            // ... or, SAVE-03, inside the month's rolled-up one-off record once a save has folded old one-offs
            // FIX-REG-GAP: a month whose one-offs all fell on one instant (the day's tick) rolls up into a record that
            // starts and ends on that instant, so it reads single; past the rollup cut every record counts as folded
            java.time.LocalDateTime rolledBefore = today != null
                    ? today.minusDays(com.rndmodgames.futtoboru.system.save.SavePruning.BOOKS_DETAIL_DAYS) : null;
            for (Map.Entry<java.time.YearMonth, BigDecimal> m : unpaid.entrySet()) {
                BigDecimal folded = BigDecimal.ZERO;
                for (com.rndmodgames.futtoboru.data.ClubExpenses e : oneOffs) {
                    boolean rolled = !single(e) || (rolledBefore != null && e.getPeriodStart().isBefore(rolledBefore));
                    if (!used.contains(e) && rolled && java.time.YearMonth.from(e.getPeriodStart()).equals(m.getKey())) {
                        folded = folded.add(e.getOtherExpenses());
                        used.add(e);
                    }
                }
                check(folded.compareTo(m.getValue()) >= 0, w, "weeks away booked in " + m.getKey() + " cost "
                        + m.getValue() + " but the books hold " + folded + " of rolled-up one-off payments");
            }
            // MED-01: every other one-off "other" payment is a bone-setter's fee, matched by its treatment while the
            // treatment is still kept (Treatments.KEEP_DAYS); no week away paid with no week booked
            for (com.rndmodgames.futtoboru.data.ClubExpenses e : oneOffs) {
                if (used.contains(e) || !single(e) || today == null
                        || e.getPeriodStart().isBefore(today.minusDays(TREATMENT_KEEP_DAYS))) {
                    continue;
                }
                // TRAVEL-01: an away journey's cost, booked on the match's own record; PRESS-01: a famous friendly's
                // guarantee, booked the day it was fixed (SCO-1890 found the invariant did not know either)
                if (travelOrFamousFriendly(c, e)) {
                    continue;
                }
                boolean fee = false;
                for (com.rndmodgames.futtoboru.data.Treatment cure : game.getTreatments()) {
                    if (c.getId().equals(cure.getClubId()) && e.getPeriodStart().equals(cure.getChosenOn())
                            && cure.getCost() != null && cure.getCost().compareTo(e.getOtherExpenses()) == 0) {
                        fee = true;
                        break;
                    }
                }
                check(fee, w, weeks.size() + " weeks away cost " + booked + ", an unexplained one-off payment of "
                        + e.getOtherExpenses() + " on " + e.getPeriodStart());
            }
        }
    }

    /** Treatments.KEEP_DAYS: a settled treatment is kept this long, so its fee can be matched to the books. */
    private static final int TREATMENT_KEEP_DAYS = 120;

    /** True for a one-off record as booked (not rolled into a month by a save). */
    private static boolean single(com.rndmodgames.futtoboru.data.ClubExpenses e) {
        return e.getPeriodStart() != null && e.getPeriodStart().equals(e.getPeriodEnd());
    }

    /** CON-01: the league-average condition must sit in this band once the first month has passed. */
    public static final double LEAGUE_CONDITION_MIN = 55;
    public static final double LEAGUE_CONDITION_MAX = 95;

    /**
     * CON-01 (warn level: prints, never fails): the mean condition of every man at every club, 55..95 after the first
     * month (PT-C01: the league used to sit near 25, so every side played below strength).
     *
     * @return the warning text, or null when the mean is in the band (or the first month is not over)
     */
    public static String leagueCondition(String where, SaveGame game, long daysIn) {
        if (daysIn <= 30) {
            return null;
        }
        double sum = 0;
        int n = 0;
        for (Club c : game.getAllClubs()) {
            for (Player p : c.getPlayers()) {
                sum += com.rndmodgames.futtoboru.engine.training.Training.conditionOf(p, TrainingRules.of(DatabaseLoader.getInstance()));
                n++;
            }
        }
        double mean = n == 0 ? 0 : sum / n;
        if (n > 0 && (mean < LEAGUE_CONDITION_MIN || mean > LEAGUE_CONDITION_MAX)) {
            String w = where + ": league mean condition " + Math.round(mean * 10) / 10.0 + " outside "
                    + LEAGUE_CONDITION_MIN + ".." + LEAGUE_CONDITION_MAX;
            System.err.println("WARN " + w);
            return w;
        }
        return null;
    }

    /** No man at a club is still out after his last day. */
    static void injuriesHeal(String where, SaveGame game, LocalDate today) {
        for (Club c : game.getAllClubs()) {
            for (Player p : c.getPlayers()) {
                PlayerInjury i = p.getInjury();
                if (i != null && i.getUntil() != null) {
                    check(!i.getUntil().toLocalDate().plusDays(INJURY_GRACE_DAYS).isBefore(today), where + " "
                            + c.getName(), "player " + p.getId() + " still injured, out until " + i.getUntil());
                }
            }
        }
    }

    /** Re-election (G-08): each league's new season has as many clubs as the season before. */
    public static void reElectionFillsPlaces(String where, SaveGame game) {
        for (League league : game.getMainAuthority().getLeagues()) {
            List<CompetitionEdition> eds = league.getEditions();
            if (league.isLapsed() || eds.isEmpty()) {
                continue; // LG-1892e: a lapsed league keeps its seasons but has no clubs
            }
            for (int i = 1; i < eds.size(); i++) {
                int before = eds.get(i - 1).getParticipantClubsIds().size();
                int now = eds.get(i).getParticipantClubsIds().size();
                // ALL-01c: a league with chairs (the Alliance's twelve) fills its empty chairs or plays with byes
                com.rndmodgames.futtoboru.engine.season.ReElectionRule rule = league.getDataId() == null ? null
                        : com.rndmodgames.futtoboru.engine.season.ReElectionRule.of(
                                com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getGameData(),
                                league.getDataId());
                Integer chairs = rule != null ? rule.getChairs() : null;
                // LG-14/LG-1892b: a League that grows by the era's rule has the new size
                com.rndmodgames.futtoboru.data.ReElection vote = eds.get(i - 1).getReElection();
                int expected = vote != null && vote.getGrowsTo() != null ? vote.getGrowsTo() : before;
                // PROMO-91: an AI-only founded league takes its season's sourced members (Scotland 1891-92: 12)
                if (eds.get(i).getStartDate() != null) {
                    java.util.List<String> members = com.rndmodgames.futtoboru.engine.season.LeagueRollCall.members(
                            com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance(), league,
                            eds.get(i).getStartDate().getYear());
                    // FIX-LINDEBT: the roll call leaves a league the player's club plays in to the game's own votes
                    boolean players = com.rndmodgames.futtoboru.engine.season.LeagueRollCall.playersLeague(game, league,
                            members);
                    expected = !members.isEmpty() && !players ? members.size() : expected;
                }
                check(chairs != null ? now <= chairs : now == expected, where + " " + league.getName(),
                        eds.get(i).getName() + " has " + now + " clubs, the season before " + before
                                + (chairs != null ? ", chairs " + chairs : ""));
                check(new HashSet<>(eds.get(i).getParticipantClubsIds()).size() == now,
                        where + " " + league.getName(), eds.get(i).getName() + " lists a club twice");
            }
            CompetitionEdition last = eds.get(eds.size() - 1);
            // FIX-ALLIANCE-GAP (D31): between a finished season and its own annual meeting (the Alliance meets the day
            // after the League, ALL-01c), a club the League has just elected has left: the league lists fewer clubs
            // than its last season, never one it did not play; its meeting fills the chairs for the next season
            boolean meetingDue = !last.getFinalStandings().isEmpty() && last.getReElection() != null
                    && !last.getReElection().isHeld();
            if (meetingDue) {
                for (com.rndmodgames.futtoboru.data.Club c : league.getLeagueClubs()) {
                    check(c != null && last.getParticipantClubsIds().contains(c.getId()), where + " " + league.getName(),
                            (c != null ? c.getName() : "a null club") + " listed before its meeting but not in "
                                    + last.getName());
                }
            } else {
                check(league.getLeagueClubs().size() == last.getParticipantClubsIds().size(),
                        where + " " + league.getName(), "the league has " + league.getLeagueClubs().size()
                                + " clubs, its edition " + last.getParticipantClubsIds().size());
            }
        }
    }

    // ------------------------------------------------------------------------------------------ INV-01 dead ends

    /**
     * INV-01 "no dead end": at every stop there is something the player can press, and no queue is stuck.
     * <ul>
     *   <li>a mandatory letter waiting in the inbox (unread, not deleted) opens a screen;</li>
     *   <li>a letter marked for a reply (BUG-01, not lapsed) has its action: an invitation names
     *       its match, an approach is on record, a pre-season item opens a screen (a candidate letter awaits only
     *       while it has men to add or ignore; any other marked letter is answered by reading it);</li>
     *   <li>the next action of the Continue button can be done: "Draw" has a draw letter to open (or one due for
     *       delivery today), "Play match" has a match of the club today with both sides known;</li>
     *   <li>the queues of every club, AI clubs too, move: no open offer, open approach or pending registration is
     *       past its day (they are settled on their day).</li>
     * </ul>
     *
     * @param nextAction {@code FuttoboruGameEngine.getNextGameAction()} for this stop
     */
    public static void noDeadEnd(String where, SaveGame game, int nextAction) {
        LocalDate today = game.getGameDate().toLocalDate();
        boolean drawLetter = false;
        if (game.getAllMessages() != null) {
            for (Message m : game.getAllMessages()) {
                if (m == null || Boolean.TRUE.equals(m.getIsDeleted())) {
                    continue;
                }
                if (Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                    String refused = screenRefuses(game, m);
                    check(refused == null, where, "dead end: the mandatory letter " + letter(m) + " " + refused);
                    drawLetter |= isDraw(m);
                }
                // marked and not lapsed, answered or not: ReplyMarks.answered takes a letter whose approach or
                // match is missing as answered, which is the very dead end looked for here
                if (Boolean.TRUE.equals(m.getNeedsReply()) && !ReplyMarks.lapsed(m, today)) {
                    String missing = missingAction(game, m);
                    check(missing == null, where, "dead end: the letter " + letter(m) + " needs a reply but "
                            + missing);
                }
            }
        }
        if (nextAction == FuttoboruGameEngine.DRAW_ACTION) {
            boolean dueDraw = false;
            LocalDate firstDue = null;
            List<Message> scheduled = game.getScheduledMessages() != null ? game.getScheduledMessages() : List.of();
            for (Message m : scheduled) {
                if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && isDraw(m)) {
                    String refused = screenRefuses(game, m); // the DRAW button delivers and opens it at once
                    check(refused == null, where, "dead end: the scheduled draw " + letter(m) + " " + refused);
                    LocalDate due = m.getScheduledDate() != null ? m.getScheduledDate().toLocalDate() : null;
                    dueDraw |= due != null && !due.isAfter(today);
                    if (due != null && (firstDue == null || due.isBefore(firstDue))) {
                        firstDue = due;
                    }
                }
            }
            check(drawLetter || dueDraw, where, "dead end: Continue waits on a draw but no draw letter can be opened"
                    + (firstDue != null ? " (the first is scheduled for " + firstDue + ")" : ""));
        }
        if (nextAction == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
            Club club = game.getCurrentClub();
            check(club != null && playableToday(club, today), where, "dead end: Continue offers Play match but "
                    + (club == null ? "the player has no club" : club.getName() + " has no match it can play today"));
        }
        for (Offer o : game.getOffers()) {
            if (o.isOpen() && o.getDue() != null && o.getDue().toLocalDate().isBefore(today)) {
                fail(where, "stuck queue: offer " + o.getId() + " of club " + o.getClub() + " to " + o.getPlayer()
                        + " is still open after its day " + o.getDue().toLocalDate());
            }
        }
        for (Approach a : game.getApproaches()) {
            if (a.isOpen() && a.getDue() != null && a.getDue().toLocalDate().isBefore(today)) {
                fail(where, "stuck queue: approach " + a.getId() + " of club " + a.getClub() + " for "
                        + a.getPlayer() + " is still open after its day " + a.getDue().toLocalDate());
            }
        }
        for (Registration r : game.getRegistrations()) {
            if (r.isPending() && r.getApproval() != null && r.getApproval().toLocalDate().isBefore(today)) {
                fail(where, "stuck queue: " + r + " is still pending after its day " + r.getApproval().toLocalDate());
            }
        }
        // INV-01, AI side: the queues where one club waits on another (the player's club included) settle on their
        // day; an AI club never waits for the player
        for (com.rndmodgames.futtoboru.data.FixtureOffer o : game.getFixtureOffers()) {
            if (o != null && o.isOpen() && o.getAnswerBy() != null && o.getAnswerBy().toLocalDate().isBefore(today)) {
                fail(where, "stuck queue: the fixture offer of match " + o.getMatchId() + " from club "
                        + o.getFromClubId() + " to club " + o.getToClubId() + " is still open after its day "
                        + o.getAnswerBy().toLocalDate());
            }
        }
        for (com.rndmodgames.futtoboru.data.UnrestRequest u : game.getUnrestRequests()) {
            if (u != null && u.isOpen() && u.getReplyBy() != null && u.getReplyBy().toLocalDate().isBefore(today)) {
                fail(where, "stuck queue: an unrest request at club " + u.getClubId()
                        + " is still open after its day " + u.getReplyBy().toLocalDate());
            }
        }
        for (com.rndmodgames.futtoboru.data.DisciplineCase c : game.getDisciplineCases()) {
            if (c != null && c.isOpen() && c.getReplyBy() != null && c.getReplyBy().toLocalDate().isBefore(today)) {
                fail(where, "stuck queue: a discipline case at club " + c.getClubId()
                        + " is still open after its day " + c.getReplyBy().toLocalDate());
            }
        }
    }

    /**
     * INV-01: what the game looks like at one stop, for {@link #wayForward}: the Continue button's action, whether
     * Continue would move the day ({@code dayBlocked}: a mandatory draw stops it), and the player's match waiting at
     * the interval for his word (null when none).
     */
    public record Stop(int nextAction, boolean dayBlocked, Match atInterval) {

        /** The stop as the engine has it now. */
        public static Stop of(FuttoboruGameEngine engine, SaveGame game) {
            return new Stop(engine.getNextGameAction(),
                    com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder.hasMandatoryDrawBlocker(game),
                    engine.matchAtInterval());
        }
    }

    /**
     * INV-01 "no dead end", the positive half: at a stop (each time Continue returns without moving the day, and each
     * press of the bot) at least one legal action moves the day forward:
     * <ul>
     *   <li>Continue offered and not stopped by a draw; or "Play match" with a match today (with fewer than eleven
     *       fit men the sheet plays short: G-01 {@code kickOff} fills what it can, nothing refuses it);</li>
     *   <li>a mandatory letter whose action resolves to a {@code GameScreenId} the menu manager shows and whose
     *       screen accepts the answer (a draw screen finds its league or cup edition);</li>
     *   <li>a dismissed secretary with an open post of his profession on the Job Board or a job offer to answer
     *       (there is no "New Club" path in the game today);</li>
     *   <li>a pending draw that can be made (delivered or scheduled: the DRAW button delivers it);</li>
     *   <li>the interval panel waiting for its word, answerable (the match of the player's club, both sides known).</li>
     * </ul>
     * A stop with none fails with the date, the club and the unread letters.
     */
    public static void wayForward(String where, SaveGame game, Stop stop) {
        List<String> ways = waysForward(game, stop);
        if (!ways.isEmpty()) {
            return;
        }
        Club club = game.getCurrentClub();
        List<String> unread = new ArrayList<>();
        if (game.getAllMessages() != null) {
            for (Message m : game.getAllMessages()) {
                if (m != null && !Boolean.TRUE.equals(m.getIsDeleted()) && !Boolean.TRUE.equals(m.getIsRead())) {
                    unread.add(letter(m) + (Boolean.TRUE.equals(m.getIsMandatory()) ? " mandatory" : "")
                            + " -> " + m.getActionScreen());
                }
            }
        }
        fail(where, "dead end: nothing moves the day forward on " + game.getGameDate().toLocalDate() + " at "
                + (club == null ? "no club" : club.getName()) + " (next action " + stop.nextAction()
                + (stop.dayBlocked() ? ", the day is stopped by a draw" : "") + "); unread letters: " + unread);
    }

    /** INV-01: the legal actions that move the day forward at {@code stop}, named; empty at a dead end. */
    static List<String> waysForward(SaveGame game, Stop stop) {
        List<String> ways = new ArrayList<>();
        LocalDate today = game.getGameDate().toLocalDate();
        Club club = game.getCurrentClub();
        if (stop.nextAction() == FuttoboruGameEngine.CONTINUE_GAME_ACTION && !stop.dayBlocked()) {
            ways.add("Continue");
        }
        if (stop.nextAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION && !stop.dayBlocked() && club != null
                && playableToday(club, today)) {
            boolean shortSide = com.rndmodgames.futtoboru.engine.team.TeamSheets.available(club).size()
                    < TeamShape.SLOTS;
            ways.add(shortSide ? "Play match (short)" : "Play match");
        }
        List<Message> letters = game.getAllMessages() != null ? game.getAllMessages() : List.of();
        for (Message m : letters) {
            if (m != null && !Boolean.TRUE.equals(m.getIsDeleted()) && Boolean.TRUE.equals(m.getIsMandatory())
                    && !Boolean.TRUE.equals(m.getIsRead()) && screenRefuses(game, m) == null) {
                ways.add(isDraw(m) ? "the draw " + letter(m) : "the letter " + letter(m));
            }
        }
        List<Message> scheduled = game.getScheduledMessages() != null ? game.getScheduledMessages() : List.of();
        for (Message m : scheduled) {
            if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && isDraw(m) && screenRefuses(game, m) == null) {
                ways.add("the DRAW button for " + letter(m));
            }
        }
        if (club == null && game.getOwner() != null) {
            String post = jobWayBack(game, game.getOwner());
            if (post != null) {
                ways.add(post);
            }
        }
        Match half = stop.atInterval();
        if (half != null && club != null && half.getHomeClubId() != null && half.getAwayClubId() != null
                && game.getClubById(half.getHomeClubId()) != null && game.getClubById(half.getAwayClubId()) != null
                && (club.getId().equals(half.getHomeClubId()) || club.getId().equals(half.getAwayClubId()))) {
            ways.add("the word at the interval");
        }
        return ways;
    }

    /** INV-01: a dismissed secretary's way back: an open post of his profession or a job offer, or null. */
    private static String jobWayBack(SaveGame game, com.rndmodgames.futtoboru.data.Person owner) {
        Long profession = owner.getPrimaryProfession() != null ? owner.getPrimaryProfession().getId() : null;
        for (JobOpening job : game.getActiveJobOpenings() != null ? game.getActiveJobOpenings()
                : List.<JobOpening>of()) {
            if (job != null && job.isAcceptingApplications(game.getGameDate())
                    && (profession == null || profession.equals(job.getProfessionId()))) {
                return "the Job Board (post " + job.getId() + ")";
            }
        }
        for (com.rndmodgames.futtoboru.data.jobs.JobOffer offer : game.getPendingOffers() != null
                ? game.getPendingOffers() : List.<com.rndmodgames.futtoboru.data.jobs.JobOffer>of()) {
            if (offer != null && owner.getId() != null && owner.getId().equals(offer.getRecipientId())
                    && !offer.isExpired(game.getGameDate())
                    && (offer.getStatus() == com.rndmodgames.futtoboru.data.jobs.OfferStatus.PENDING
                            || offer.getStatus() == com.rndmodgames.futtoboru.data.jobs.OfferStatus.NEGOTIATING)) {
                return "a job offer to answer";
            }
        }
        return null;
    }

    /** Screens {@code MainMenuManager.setActiveMainScreen} shows: the menu's entries and their drill-downs. */
    private static Set<com.rndmodgames.futtoboru.menu.GameScreenId> shownScreens() {
        Set<com.rndmodgames.futtoboru.menu.GameScreenId> shown = new HashSet<>();
        for (com.rndmodgames.futtoboru.menu.MenuEntries.MenuEntry e : com.rndmodgames.futtoboru.menu.MenuEntries.ALL) {
            shown.add(e.screen());
        }
        shown.addAll(com.rndmodgames.futtoboru.menu.MenuEntries.DRILL_DOWNS.keySet());
        return shown;
    }

    /**
     * INV-01: why a letter's action button leads nowhere, or null when its screen takes the answer: no screen or an
     * unknown number ({@code NONE}), a screen the menu manager does not show, a draw whose league or cup edition is
     * not in the game.
     */
    static String screenRefuses(SaveGame game, Message m) {
        com.rndmodgames.futtoboru.menu.GameScreenId screen = m.getActionScreen();
        if (screen == null || screen == com.rndmodgames.futtoboru.menu.GameScreenId.NONE) {
            return "opens no screen";
        }
        if (!shownScreens().contains(screen)) {
            return "opens " + screen + ", a screen the game does not show";
        }
        Object data = m.getActionData();
        if (screen == com.rndmodgames.futtoboru.menu.GameScreenId.LEAGUE_DRAW) {
            if (game.getMainAuthority() != null && game.getMainAuthority().getLeagues() != null
                    && data instanceof Long) {
                for (League l : game.getMainAuthority().getLeagues()) {
                    if (l != null && data.equals(l.getId())) {
                        return null;
                    }
                }
            }
            return "opens the league draw of league " + data + ", not in the game";
        }
        if (screen == com.rndmodgames.futtoboru.menu.GameScreenId.CUP_DRAW) {
            if (data instanceof Long && game.getAllCups() != null) {
                for (Competition cup : game.getAllCups()) {
                    for (CompetitionEdition ed : cup != null && cup.getEditions() != null ? cup.getEditions()
                            : List.<CompetitionEdition>of()) {
                        if (ed != null && data.equals(ed.getId())) {
                            return null;
                        }
                    }
                }
            }
            return "opens the cup draw of edition " + data + ", not in the game";
        }
        return null;
    }

    /** INV-01: what a letter awaiting a reply lacks to be answered, or null when it has its action. */
    static String missingAction(SaveGame game, Message m) {
        String type = m.getMessageType() != null ? m.getMessageType() : "";
        if (FriendlyArranger.MESSAGE_INVITATION.equals(type)) {
            return m.getActionData() instanceof Number ? null : "the invitation names no match (no Accept / Decline)";
        }
        if (Poaching.MSG_APPROACH.equals(type)) {
            return Poaching.ofLetter(game, m.getId()) != null ? null
                    : "the approach is not on record (no Counter-offer / Let him go)";
        }
        if (type.startsWith(Preseason.MSG_PREFIX)) {
            return m.getActionScreen() != null ? null : "the pre-season item opens no screen";
        }
        if (com.rndmodgames.futtoboru.engine.season.AllianceFounding.MSG_INVITATION.equals(type)) { // ALL-01b
            return game.getAllianceFounding() != null && m.getId() != null
                    && m.getId().equals(game.getAllianceFounding().getLetterId()) ? null
                    : "the Alliance invitation is not on record (no Join / Decline)";
        }
        return null;
    }

    private static boolean isDraw(Message m) {
        String type = m.getMessageType();
        return "LEAGUE_DRAW".equals(type) || "CUP_DRAW".equals(type) || "FIXTURE_DRAW".equals(type);
    }

    private static boolean playableToday(Club club, LocalDate today) {
        List<Match> scheduled = club.getScheduledMatches() != null ? club.getScheduledMatches() : List.of();
        for (Match m : scheduled) {
            if (m != null && m.getMatchDateTime() != null && m.getMatchDateTime().toLocalDate().equals(today)
                    && m.getHomeClubId() != null && m.getAwayClubId() != null
                    && !Boolean.TRUE.equals(m.getIsPlayed())) {
                return true;
            }
        }
        return false;
    }

    /** The man's registrations, in order, with consent and the club he came from (a failure's detail). */
    private static String registrationsOf(SaveGame game, Long player) {
        List<String> out = new ArrayList<>();
        for (com.rndmodgames.futtoboru.data.recruitment.Registration r : game.getRegistrations()) {
            if (player.equals(r.getPlayer())) {
                out.add(r + (r.isConsent() ? " consent from " + r.getFromClub() : "")
                        + (r.isProfessional() ? " pro" : " amateur") + " signed " + r.getSigned());
            }
        }
        return String.join("; ", out);
    }

    private static String letter(Message m) {
        return "'" + m.getTitle() + "' (" + m.getMessageType() + ", id " + m.getId() + ")";
    }

    /** All the dismissals so far (G-05), every club. */
    static int dismissals(SaveGame game) {
        int n = 0;
        for (Club c : game.getAllClubs()) {
            if (c.getCommittee() != null) {
                n += c.getCommittee().getDismissedIds().size();
            }
        }
        return n;
    }
}
