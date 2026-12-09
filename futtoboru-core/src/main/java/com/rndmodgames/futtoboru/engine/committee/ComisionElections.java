package com.rndmodgames.futtoboru.engine.committee;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.ComisionElection;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.club.ClubPowers;
import com.rndmodgames.futtoboru.engine.era.ClubBoardElection;
import com.rndmodgames.futtoboru.engine.jobs.ClubStaffManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.Ladder;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MGR-12 (D73, MANAGER_CAREER §7, Q7 "both"): the socios of a club led by a <i>comision directiva</i> vote on its
 * election day: the day and cadence come from {@code roles/ladder.json} {@code elections} per country (placeholder,
 * D30), each club up to {@code spread} days after the country's day (a draw-free offset from the club and the year).
 *
 * <p>The sitting list's share of the vote is its lead ({@link #LEAD}) plus the confidence over even
 * ({@link #WEIGHT}) plus a seeded swing ({@link #SWING}, stream {@code comision:vote:<club>:<day>}): a list in good
 * standing usually holds, but a swing can turn it out whatever the results (the Argentine texture, Q7). A new comision
 * is seated from its own stream ({@code comision:seat:...}) and may dismiss the club's top post
 * ({@link #dismissChance}, stream {@code comision:dismiss:...}) with a why line; a man new to the post is spared.
 * The player's club gets a notice {@link #NOTICE_DAYS} days before (the opposition's strength in words and stars) and
 * the result letter (the margin in words and stars, the paper's line, the why line). AI clubs vote alike (D31).
 *
 * <p>The setting {@link #SETTING} = {@link #CONFIDENCE_ONLY} turns the elections off (board confidence only, as in
 * England). Clubs of any other body kind never vote here: English clubs are unchanged and no stream is drawn for them.
 * Every number is a placeholder (D30).
 */
public final class ComisionElections {

    public static final String MSG_NOTICE = "COMISION_ELECTION_NOTICE";
    public static final String MSG_RESULT = "COMISION_ELECTION_RESULT";

    /** the world key of the Q7 setting; absent = seeded elections */
    public static final String SETTING = "comisionElections";
    /** the setting's value for board confidence only (no elections) */
    public static final String CONFIDENCE_ONLY = "confidence";

    /** the notice comes this many days before the vote */
    public static final int NOTICE_DAYS = 14;
    /** the sitting list's lead at even confidence (points of the vote over half) */
    static final double LEAD = 12;
    /** what each point of confidence over (under) 50 adds to (takes from) the sitting list's share */
    static final double WEIGHT = 0.5;
    /** the seeded swing either way (points of the vote) */
    static final double SWING = 25;
    /** a new comision dismisses the top post this often at even confidence, more when it was low */
    static final double DISMISS_BASE = 0.45;
    static final double DISMISS_SLOPE = 0.01;
    static final double DISMISS_MIN = 0.25;
    static final double DISMISS_MAX = 0.9;
    /** ASM-08c: a board seat takes this off the dismissal chance, and his blocs' mean trust takes {@link #SEAT_TRUST} of it more */
    static final double SEAT_RELIEF = 0.1;
    static final double SEAT_TRUST = 0.3;
    static final double SEAT_MIN = 0.05;
    /** a re-elected comision's confidence lifts by this; a new comision starts at {@link #NEW_CONFIDENCE} */
    static final int KEPT_BONUS = 3;
    static final int NEW_CONFIDENCE = 45;
    /** the margin (lead in points of the vote) cut into five words: a knife-edge .. a landslide */
    public static final double[] MARGIN_CUTS = { 4, 10, 20, 35 };
    /** the opposition's chance (percent) cut into five words: weak .. very strong */
    public static final double[] THREAT_CUTS = { 10, 20, 35, 50 };
    /** how unsure the club is of the opposition's strength (attribute points either side) */
    static final double THREAT_SPREAD = 2;

    private ComisionElections() {
    }

    // ------------------------------------------------------------------------------------------------ who, when

    /** @return true when the career holds seeded elections (the Q7 setting is not "confidence only") */
    public static boolean enabled(SaveGame game) {
        return game == null || !CONFIDENCE_ONLY.equals(game.getWorld().get(SETTING));
    }

    /** @return true when the club's body is a comision directiva and the career holds elections */
    public static boolean votes(SaveGame game, Club club) {
        return club != null && enabled(game)
                && CommitteeBodies.COMISION_DIRECTIVA.equals(CommitteeBodies.kindOf(game, club));
    }

    /** @return the club's election day in the year, or null when its country holds none that year */
    public static LocalDate dateOf(Club club, int year) {
        String country = club != null && club.getCountry() != null ? club.getCountry().getDataId() : null;
        Ladder ladder = country != null ? ClubPowers.ladder() : null;
        LocalDate yearEnd = LocalDate.of(year, 12, 31); // SEASON-WINDOW-OK: the rule in force at the year's end
        Ladder.Election e = ladder != null ? ladder.electionAt(country, yearEnd) : null;
        if (e == null || (year - e.from().getYear()) % e.every() != 0) {
            return null;
        }
        int month = Math.max(1, Math.min(12, e.month()));
        int dom = Math.max(1, Math.min(YearMonth.of(year, month).lengthOfMonth(), e.day()));
        LocalDate day = LocalDate.of(year, month, dom).plusDays(offset(club, year, e.spread()));
        return day.isBefore(e.from()) ? null : day;
    }

    /** the club's days after the country's day: draw-free, from the club and the year */
    static int offset(Club club, int year, int spread) {
        return spread <= 0 ? 0 : Math.floorMod((CommitteeManager.key(club) + ":" + year).hashCode(), spread + 1);
    }

    /** @return the club's next election day on or after {@code from} (within two cadences), or null */
    public static LocalDate nextDate(Club club, LocalDate from) {
        for (int y = from.getYear(); y <= from.getYear() + 8; y++) {
            LocalDate d = dateOf(club, y);
            if (d != null && !d.isBefore(from)) {
                return d;
            }
        }
        return null;
    }

    /** @return the chance (0..1) the opposition's list wins at this confidence */
    public static double upsetChance(int confidence) {
        double need = LEAD + (confidence - 50) * WEIGHT; // the swing must take more than this off the sitting list
        return Math.max(0, Math.min(1, (SWING - need) / (2 * SWING)));
    }

    /** @return the chance (0..1) a new comision dismisses the top post, after a comision held at this confidence */
    public static double dismissChance(int confidence) {
        return Math.max(DISMISS_MIN, Math.min(DISMISS_MAX, DISMISS_BASE + (50 - confidence) * DISMISS_SLOPE));
    }

    /**
     * ASM-08c: the same chance for the man judged at {@code club}: a player who holds a board seat is judged by the
     * comision his own blocs helped seat, so his trust in them counts (placeholder weights, D30).
     */
    public static double dismissChance(SaveGame game, Club club, int confidence) {
        double base = dismissChance(confidence);
        if (game == null || club != game.getCurrentClub()
                || ClubBoardElection.NONE.equals(ClubBoardElection.held(game, club))) {
            return base;
        }
        return Math.max(SEAT_MIN, base - SEAT_RELIEF - SEAT_TRUST * ClubBoardElection.seatTrust(game, club));
    }

    // ------------------------------------------------------------------------------------------------ the day

    /**
     * The club's day: the player's notice when the vote is near, the vote on its day.
     *
     * @return true when a vote was held today
     */
    public static boolean day(SaveGame game, Club club, ClubCommittee c, LocalDateTime today, RandomSource root,
            ClubStaffManager staff) {
        if (game == null || c == null || today == null || root == null || !votes(game, club)) {
            return false;
        }
        LocalDate d = today.toLocalDate();
        LocalDate when = nextDate(club, d);
        if (when == null) {
            return false;
        }
        boolean ours = club == game.getCurrentClub();
        if (ours && when.isAfter(d) && !when.minusDays(NOTICE_DAYS).isAfter(d)
                && (c.getElectionNotice() == null || c.getElectionNotice().toLocalDate().isBefore(when.minusDays(NOTICE_DAYS)))) {
            c.setElectionNotice(today);
            notice(game, club, c, today, when);
        }
        if (!when.equals(d) || c.getElection() != null && c.getElection().getDay() != null
                && c.getElection().getDay().toLocalDate().equals(d)) {
            return false;
        }
        hold(game, club, c, today, root, staff);
        return true;
    }

    /** The vote itself: the share, a new comision or the old one kept, a dismissal; the record and the letter. */
    public static ComisionElection hold(SaveGame game, Club club, ClubCommittee c, LocalDateTime today,
            RandomSource root, ClubStaffManager staff) {
        boolean ours = club == game.getCurrentClub();
        String stream = CommitteeManager.key(club) + ":" + today.toLocalDate();
        int confidence = c.getConfidence();
        double swing = (root.fork("comision:vote:" + stream).nextDouble() * 2 - 1) * SWING;
        int share = (int) Math.max(5, Math.min(95, Math.round(50 + LEAD + (confidence - 50) * WEIGHT + swing)));
        ComisionElection e;
        if (share >= 50) {
            c.setConfidence(CommitteeManager.clamp(confidence + KEPT_BONUS));
            CommitteeMember chair = CommitteeBodies.chair(c.getMembers());
            e = new ComisionElection(today, ComisionElection.KEPT, share, chair != null ? chair.getFullName() : "");
            e.setWhy("comision_why_kept");
        } else {
            c.getMembers().clear();
            CommitteeManager.seatFrom(game, club, c, root.fork("comision:seat:" + stream));
            CommitteeMember chair = CommitteeBodies.chair(c.getMembers());
            e = new ComisionElection(today, ComisionElection.NEW, share, chair != null ? chair.getFullName() : "");
            Long topId = CommitteeManager.judgedId(game, club);
            Person top = CommitteeManager.person(game, topId);
            boolean grace = CommitteeManager.newMan(c, today);
            double draw = root.fork("comision:dismiss:" + stream).nextDouble();
            c.setConfidence(NEW_CONFIDENCE);
            c.setWarnings(0);
            c.setLastWarning(null);
            String office = ours ? ClubBoardElection.held(game, club) : ClubBoardElection.NONE;
            if (top != null && !grace && draw < dismissChance(game, club, confidence)) {
                if (ClubBoardElection.PRESIDENT.equals(office)) {
                    // ASM-08c: a president is never dismissed by his own comision: he chooses, by one inbox letter
                    e.setWhy("comision_why_president");
                    PresidentChoice.ask(game, club, today);
                } else {
                    e.setWhy(!ClubBoardElection.NONE.equals(office) ? "comision_why_seat_board"
                            : confidence < CommitteeManager.WARNING_BELOW ? "comision_why_results" : "comision_why_own_man");
                    e.setDismissed(CommitteeManager.fullName(top));
                    c.setSecretaryId(topId);
                    CommitteeManager.dismiss(game, club, c, today, ours, staff, top, null);
                }
            } else {
                e.setWhy(top == null ? "comision_why_empty" : grace ? "comision_why_grace" : "comision_why_spared");
            }
        }
        c.setElection(e);
        Log.info(Log.ENGINE_JOBS, "ComisionElections", club.getName() + " election: " + e.getOutcome() + ", "
                + share + "% for the sitting list" + (e.getDismissed() != null ? ", dismissed " + e.getDismissed() : ""));
        if (ours) {
            result(game, club, c, e);
        }
        return e;
    }

    // ------------------------------------------------------------------------------------------------ the words

    /** @return the margin of the vote in words and stars, as a letter tells it ("a narrow vote (2 stars)") */
    public static String marginText(ComisionElection e) {
        double lead = Math.abs(e.getShare() - 50) * 2.0;
        return PerceptionStars.withText(LanguageModLoader.getValue(marginKey(lead)),
                PerceptionStars.onScale(lead, MARGIN_CUTS));
    }

    /** @return the bundle key of a lead's word */
    public static String marginKey(double lead) {
        return "comision_margin_" + PerceptionStars.band(lead, MARGIN_CUTS);
    }

    /** @return the bundle key of the opposition's strength at this confidence */
    public static String threatKey(int confidence) {
        return "comision_threat_" + PerceptionStars.band(upsetChance(confidence) * 100, THREAT_CUTS);
    }

    /** @return the opposition's strength as the club judges it: a word and the stars it is unsure of */
    public static PerceptionStars.Rating threat(int confidence) {
        return PerceptionStars.around(upsetChance(confidence) * 100, THREAT_CUTS, THREAT_SPREAD);
    }

    /** @return the paper's line on the club's election (any club) */
    public static String pressLine(Club club, ComisionElection e) {
        if (e.getDismissed() != null) {
            return LanguageModLoader.format("comision_press_dismissed", club.getName(), e.getPresident(),
                    e.getDismissed());
        }
        return LanguageModLoader.format(e.isNew() ? "comision_press_new" : "comision_press_kept", club.getName(),
                e.getPresident(), e.getShare());
    }

    private static void notice(SaveGame game, Club club, ClubCommittee c, LocalDateTime today, LocalDate when) {
        CommitteeMember chair = CommitteeBodies.chair(c.getMembers());
        int confidence = c.getConfidence();
        String threat = PerceptionStars.withText(LanguageModLoader.getValue(threatKey(confidence)), threat(confidence));
        post(game, club, today, MSG_NOTICE, LanguageModLoader.format("comision_notice_title", club.getName(),
                GameFormat.mediumDate(when)), LanguageModLoader.format("comision_notice_text", club.getName(),
                chair != null ? chair.getFullName() : "", GameFormat.mediumDate(when), threat), false);
    }

    private static void result(SaveGame game, Club club, ClubCommittee c, ComisionElection e) {
        StringBuilder text = new StringBuilder(LanguageModLoader.format(
                e.isNew() ? "comision_result_new" : "comision_result_kept", club.getName(), e.getPresident(),
                e.getShare(), marginText(e)));
        if (e.getDismissed() != null) {
            text.append("\n\n").append(LanguageModLoader.format("comision_result_dismissed", e.getDismissed(),
                    LanguageModLoader.getValue(e.getWhy())));
        } else {
            text.append("\n\n").append(LanguageModLoader.format("comision_result_why", LanguageModLoader.getValue(e.getWhy())));
        }
        text.append("\n\n").append(LanguageModLoader.format("comision_result_press", pressLine(club, e)));
        post(game, club, e.getDay(), MSG_RESULT, LanguageModLoader.format("comision_result_title", club.getName()),
                text.toString(), e.getDismissed() != null);
    }

    private static Message post(SaveGame game, Club club, LocalDateTime now, String type, String title, String body,
            boolean urgent) {
        Message m = new Message();
        m.setId(game.nextLetterId());
        m.setCategory(MessageCategory.JOB);
        m.setMessageType(type);
        m.setPriority(urgent ? MessagePriority.URGENT : MessagePriority.NORMAL);
        m.setTitle(title);
        m.setPlainTextMessage(body);
        m.setMessageTime(now);
        m.setActionData(club.getId());
        m.setActionScreen(GameScreenId.COMMITTEE);
        m.setIsRead(false);
        m.setIsDeleted(false);
        game.getAllMessages().add(m);
        return m;
    }

    /** @return the club of an election letter, or null when the message is not one */
    public static Club clubOf(SaveGame game, Message m) {
        if (game == null || m == null || !(MSG_RESULT.equals(m.getMessageType()) || MSG_NOTICE.equals(m.getMessageType()))
                || !(m.getActionData() instanceof Number)) {
            return null;
        }
        return game.getClubById(((Number) m.getActionData()).longValue());
    }
}
