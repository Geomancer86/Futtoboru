package com.rndmodgames.futtoboru.engine.grounds;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GRD-02: turnstiles and gatemen. Some of what is paid at the gate is never counted: men climb in over the fence or
 * slip past the gate, and gatemen pocket coin. The share lost depends on the ground (turnstiles count every man in,
 * fencing keeps the climbers out), on the gatemen's honesty (0..100, drawn once per club, re-drawn when the committee
 * changes them), on whether a committee man watches the gate, and on the size of the crowd (a big crowd hides more).
 * It is applied after the price ({@link #count}): the takings counted are what the club books. AI clubs keep the same
 * gate and change or watch their gatemen by their balance ({@link #daily}, D31). Every number is a placeholder (D30);
 * turnstiles at Gregory Ground (with fencing, nearly 400 pounds, 1885) and at Everton (1889-90) are the sourced
 * examples of the purchase, not of the leakage.
 */
public final class GateLeakage {

    /** an open ground, no turnstiles: the share that climbs in or slips past (placeholder) */
    public static final double OPEN_GROUND = 0.06;
    /** a ground with turnstiles: the share still lost at the ground (placeholder) */
    public static final double TURNSTILE_GROUND = 0.015;
    /** fencing round the ground keeps this share of the climbers out (placeholder) */
    public static final double FENCING_CUT = 0.4;
    /** the share the least honest gatemen pocket (honesty 0); honest men (100) pocket none (placeholder) */
    public static final double POCKET_MAX = 0.12;
    /** turnstiles count the clicks: pocketing falls to this share (placeholder) */
    public static final double TURNSTILE_POCKET = 0.35;
    /** a committee man at the gate: pocketing falls to this share (placeholder) */
    public static final double WATCH_POCKET = 0.5;
    /** a crowd of this many hides the full share; smaller crowds less, down to {@link #CROWD_MIN} (placeholder) */
    public static final int CROWD_FULL = 8000;
    public static final double CROWD_MIN = 0.5;
    /** never more than this share goes missing */
    public static final double MAX_SHARE = 0.25;
    /** new gatemen are drawn between these honesties (placeholder) */
    public static final int HONESTY_LOW = 20;
    public static final int HONESTY_HIGH = 90;
    /** what changing the gatemen costs, in pence (two pounds; placeholder) */
    public static final int CHANGE_PENCE = 2 * 240;
    /** gatemen are changed at most once in this many days */
    public static final int CHANGE_DAYS = 28;
    /** what a watch on the gate costs a month, in pence (five shillings; placeholder) */
    public static final int WATCH_PENCE = 5 * 12;
    /** D46: the honesty's word cuts (light-fingered .. beyond reproach) */
    public static final double[] HONESTY_CUTS = { 30, 45, 60, 75 };
    /** D46: the secretary's doubt about gatemen nobody watches, in attribute points either side */
    static final double UNWATCHED_SPREAD = 4.0;
    /** AI clubs: change gatemen below this honesty, watch below {@link #AI_WATCH_BELOW}, with the cost this many times in hand */
    static final int AI_CHANGE_BELOW = 40;
    static final int AI_WATCH_BELOW = 60;
    static final int AI_PURSE_TIMES = 10;

    private GateLeakage() {
    }

    private static String key(Club club) {
        return club.getDataId() != null ? club.getDataId() : String.valueOf(club.getId());
    }

    private static int draw(RandomSource rng) {
        return rng.nextInt(HONESTY_LOW, HONESTY_HIGH + 1);
    }

    /** @return the gatemen's honesty (0..100), drawn once on the stream {@code gatemen:<club>}; 50 without a committee or a source */
    public static int honesty(Club club, RandomSource root) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        if (c == null) {
            return 50;
        }
        if (c.getGatemenHonesty() == null) {
            if (root == null) {
                return 50;
            }
            c.setGatemenHonesty(draw(root.fork("gatemen:" + key(club))));
        }
        return c.getGatemenHonesty();
    }

    public static boolean watched(Club club) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        return c != null && c.isGateWatched();
    }

    /** @return the share lost at the ground itself (climbers, men slipping past), before the crowd's size */
    public static double groundShare(Club club) {
        if (GroundWorks.built(club, GroundWorks.TURNSTILES)) {
            return TURNSTILE_GROUND;
        }
        return OPEN_GROUND * (GroundWorks.built(club, GroundWorks.FENCING) ? 1.0 - FENCING_CUT : 1.0);
    }

    /** @return the share the gatemen pocket, before the crowd's size */
    public static double pocketShare(Club club, int honesty) {
        double share = POCKET_MAX * (100 - Math.max(0, Math.min(100, honesty))) / 100.0;
        if (GroundWorks.built(club, GroundWorks.TURNSTILES)) {
            share *= TURNSTILE_POCKET;
        }
        return watched(club) ? share * WATCH_POCKET : share;
    }

    /** @return how much of the share a crowd of {@code crowd} hides: {@link #CROWD_MIN} for none, 1.0 from {@link #CROWD_FULL} */
    public static double crowdScale(int crowd) {
        return CROWD_MIN + (1.0 - CROWD_MIN) * Math.min(1.0, Math.max(0, crowd) / (double) CROWD_FULL);
    }

    /** @return the share of what is paid at the gate that goes missing (0..{@link #MAX_SHARE}) */
    public static double share(Club club, int honesty, int crowd) {
        return Math.min(MAX_SHARE, (groundShare(club) + pocketShare(club, honesty)) * crowdScale(crowd));
    }

    /**
     * FIX-AIDEBT2: the share a committee expects to lose at a gate of {@code crowd}, for planning its wages: its own
     * gatemen once they are named, the middle of the draw before. Any club alike.
     */
    public static double expectedShare(Club club, int crowd) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        int h = c != null && c.getGatemenHonesty() != null ? c.getGatemenHonesty() : (HONESTY_LOW + HONESTY_HIGH) / 2;
        return share(club, h, crowd);
    }

    /**
     * One day's sale at the club's own ground: the share lost is taken off what was paid and added to the match's
     * missing gate. A neutral venue loses nothing to the club's gatemen.
     *
     * @return the pounds counted (what the club books)
     */
    public static BigDecimal count(Club home, Match match, BigDecimal paid, RandomSource root) {
        if (home == null || match == null || paid == null || paid.signum() <= 0 || match.getVenue() != null) {
            return paid;
        }
        int crowd = match.getAttendance() != null ? match.getAttendance() : 0;
        double share = share(home, honesty(home, root), crowd);
        BigDecimal lost = paid.multiply(BigDecimal.valueOf(share)).setScale(paid.scale() < 2 ? 2 : paid.scale(),
                RoundingMode.HALF_UP).min(paid);
        if (lost.signum() <= 0) {
            return paid;
        }
        match.setGateMissing(match.getGateMissing().add(lost));
        return paid.subtract(lost);
    }

    /** @return the share of the paid gate that went missing at a played match, in whole percent (0 without one) */
    public static int missingPercent(Match match) {
        if (match == null || match.getGateMissing().signum() <= 0) {
            return 0;
        }
        BigDecimal paid = match.getMatchRevenue().add(match.getGateMissing());
        return paid.signum() <= 0 ? 0
                : match.getGateMissing().multiply(BigDecimal.valueOf(100)).divide(paid, 0, RoundingMode.HALF_UP).intValue();
    }

    // ------------------------------------------------------------------------------------------- the committee choices

    /** @return the bundle key of why the gatemen cannot be changed now, or null when they can */
    public static String changeWhyNot(Club club, LocalDateTime now) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        if (c == null || now == null) {
            return "motion_ground_none";
        }
        if (c.getGatemenChangedOn() != null && c.getGatemenChangedOn().plusDays(CHANGE_DAYS).isAfter(now)) {
            return "gatemen_change_wait";
        }
        BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        return balance.compareTo(Shortlists.pounds(CHANGE_PENCE)) < 0 ? "motion_no_money" : null;
    }

    /** Dismisses the gatemen and engages new ones (honesty re-drawn on {@code gatemen:<club>:<date>}), paid at once. */
    public static boolean change(Club club, LocalDateTime now, RandomSource root) {
        if (changeWhyNot(club, now) != null || root == null) {
            return false;
        }
        ClubCommittee c = club.getCommittee();
        Shortlists.book(club, CHANGE_PENCE, now);
        c.setGatemenHonesty(draw(root.fork("gatemen:" + key(club) + ":" + now.toLocalDate())));
        c.setGatemenChangedOn(now);
        return true;
    }

    /** Puts a committee man on the gate, or takes him off (paid monthly while he watches). */
    public static void setWatched(Club club, boolean watch) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        if (c != null) {
            c.setGateWatched(watch);
        }
    }

    /**
     * Each day: on the 1st every club watching its gate pays {@link #WATCH_PENCE}; on the AI secretaries' day (the 8th)
     * an AI club changes gatemen it thinks light-fingered, or puts a watch on middling ones, with the cost
     * {@link #AI_PURSE_TIMES} times in hand (and stops a watch it cannot afford).
     *
     * @return the clubs whose gate changed today (AI choices)
     */
    public static int daily(SaveGame game, LocalDateTime today, RandomSource root) {
        if (game == null || today == null) {
            return 0;
        }
        int changed = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            ClubCommittee c = club.getCommittee();
            if (c == null) {
                continue;
            }
            honesty(club, root); // every club has its gatemen from the first day (the book names them)
            if (today.getDayOfMonth() == 1 && c.isGateWatched()) {
                Shortlists.book(club, WATCH_PENCE, today);
            }
            if (today.getDayOfMonth() != com.rndmodgames.futtoboru.engine.committee.Motions.AI_DAY
                    || TeamSheets.isManaged(club, game) || root == null) {
                continue;
            }
            BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
            int h = honesty(club, root);
            if (h < AI_CHANGE_BELOW && balance.compareTo(Shortlists.pounds(CHANGE_PENCE * AI_PURSE_TIMES)) >= 0
                    && change(club, today, root)) {
                changed++;
                continue;
            }
            boolean afford = balance.compareTo(Shortlists.pounds(WATCH_PENCE * AI_PURSE_TIMES)) >= 0;
            boolean want = afford && honesty(club, root) < AI_WATCH_BELOW
                    && !GroundWorks.built(club, GroundWorks.TURNSTILES);
            if (want != c.isGateWatched()) {
                c.setGateWatched(want);
                changed++;
            }
        }
        return changed;
    }

    // ---------------------------------------------------------------------------------------------------- the why

    /** @return the bundle key of the honesty's word */
    public static String honestyKey(int honesty) {
        return "gatemen_honesty_" + (PerceptionStars.band(honesty, HONESTY_CUTS) - 1);
    }

    /** D46: the gatemen as the secretary judges them: exact when a committee man watches, else in doubt */
    public static PerceptionStars.Rating stars(Club club, int honesty) {
        return PerceptionStars.around(honesty, HONESTY_CUTS, watched(club) ? 0 : UNWATCHED_SPREAD);
    }

    /**
     * The gate's "why" line for the gate book: the ground, the gatemen (word and stars) and the share of a full gate
     * that goes missing.
     */
    public static String gateLine(Club club, RandomSource root) {
        int h = honesty(club, root);
        String ground = LanguageModLoader.getValue(GroundWorks.built(club, GroundWorks.TURNSTILES) ? "gate_leak_turnstiles"
                : GroundWorks.built(club, GroundWorks.FENCING) ? "gate_leak_fenced" : "gate_leak_open");
        String where = club != null && club.getStadium() != null && club.getStadium().getName() != null
                ? club.getStadium().getName() : club != null ? club.getName() : "";
        String men = LanguageModLoader.format("gate_leak_gatemen", where,
                PerceptionStars.withText(LanguageModLoader.getValue(honestyKey(h)), stars(club, h)));
        if (watched(club)) {
            men = men + LanguageModLoader.getValue("gate_leak_watched");
        }
        int percent = (int) Math.round(share(club, h, CROWD_FULL) * 100);
        return LanguageModLoader.format("gate_leak_line", ground, men, GameFormat.integer(percent));
    }

    /** @return the book's line for a played home gate that lost money, or null */
    public static String rowLine(Match match) {
        if (match == null || match.getGateMissing().signum() <= 0) {
            return null;
        }
        return LanguageModLoader.format("gate_leak_row",
                com.rndmodgames.futtoboru.engine.finances.Money.format(match.getMatchRevenue().add(match.getGateMissing())),
                com.rndmodgames.futtoboru.engine.finances.Money.format(match.getMatchRevenue()),
                GameFormat.integer(missingPercent(match)));
    }
}
