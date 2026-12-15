package com.rndmodgames.futtoboru.engine.committee;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.Month;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMotion;
import com.rndmodgames.futtoboru.data.CommitteeMotion.MemberVote;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.SupportersMood;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.fans.Supporters;
import com.rndmodgames.futtoboru.engine.grounds.GroundWorks;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.PressRules;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * DEPTH-PRESS (D60 P5): the committee's own monthly motion. On the {@link #DAY}th a committee man tables one motion
 * (raise the admission, a new stand, give the trainer notice, a friendly abroad, ban drink in the pavilion) and the
 * secretary is asked by letter where he stands: <b>support</b>, <b>oppose</b> or <b>amend</b> (the smaller measure:
 * half the rise, banking for the stand, a warning for the trainer). The members vote as for any motion
 * ({@link Motions#tally}, nothing drawn); the secretary's voice carries one man, two when the committee trusts him. A
 * carried motion changes the club (gate, ground, staff, money, terraces); the secretary's confidence moves by whether
 * the room went his way. Unanswered by the reply day, the vote goes ahead without him and his absence is noted.
 *
 * <p>AI clubs (D31): the same motion, tabled from their own stream, and the AI secretary sides with the room
 * ({@link #aiStance}). The only draw is the kind, on {@code committee-tabled:<club>:<year-month>}. Numbers are
 * placeholders (D30).
 */
public final class TabledMotions {

    public static final String MSG_TABLED = "COMMITTEE_TABLED_MOTION";
    public static final String MSG_RESULT = "COMMITTEE_TABLED_RESULT";

    public static final List<String> KINDS = List.of(CommitteeMotion.ADMISSION, GroundWorks.STAND,
            CommitteeMotion.SACK_TRAINER, CommitteeMotion.FRIENDLY_ABROAD, CommitteeMotion.BAN_DRINK);

    /** the secretary's stance; ABSENT when the letter lapsed */
    public enum Stance {
        SUPPORT, OPPOSE, AMEND, ABSENT
    }

    /** the committee tables its motion on this day of the month */
    public static final int DAY = 15;
    /** days the secretary has to answer (placeholder) */
    static final int REPLY_DAYS = 7;
    /** at this confidence the secretary's voice carries two men, else one (placeholder) */
    static final int SWAY_TWO_AT = 60;
    /** confidence moves: the room went his way, against him, an amendment carried / lost, absent (placeholders) */
    static final int CONF_WITH = 2;
    static final int CONF_AGAINST = -3;
    static final int CONF_AMEND_CARRIED = 1;
    static final int CONF_AMEND_LOST = -1;
    static final int CONF_ABSENT = -2;
    /** a friendly abroad: the passage and the inn net of the guarantee, and the terraces' pride (placeholders) */
    static final int ABROAD_PENCE = 30 * 240;
    static final int ABROAD_MOOD = 2;
    /** drink banned: the pavilion bar's lost takings and the members' grumble (placeholders) */
    static final int DRINK_PENCE = 8 * 240;
    static final int DRINK_MOOD = -2;

    private TabledMotions() {
    }

    // ---------------------------------------------------------------------------------------------- rules

    /** @return the bundle key of the tabled kind's name */
    public static String kindKey(String kind) {
        return GroundWorks.isKind(kind) ? GroundWorks.nameKey(kind) : "motion_kind_" + kind;
    }

    /** @return the bundle key of why the committee would not table this kind now, or null when it may */
    static String whyNot(SaveGame game, Club club, String kind, LocalDateTime now) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        if (c == null || c.getMembers().isEmpty() || now == null) {
            return "motion_no_committee";
        }
        switch (kind) {
        case CommitteeMotion.ADMISSION:
            if (c.getAdmissionPercent() >= PressRules.current().getInt(PressRules.ADMISSION_MAX)) {
                return "motion_admission_top";
            }
            return decidedRecently(c, CommitteeMotion.ADMISSION, ADMISSION_COOLDOWN_MONTHS, now)
                    ? "tabled_admission_cooldown" : null; // NAC67-37
        case GroundWorks.STAND:
            return GroundWorks.whyNot(club, kind, now);
        case CommitteeMotion.SACK_TRAINER:
            if (!TrainerHiring.canDismiss(game, club)) {
                return "motion_no_trainer";
            }
            if (sackedRecently(c, now) || TrainerHiring.changedRecently(game, club, now)
                    || (!TeamSheets.isManaged(club, game) && !TrainerHiring.committeeHasGroundsToSack(game, club, now))) {
                return "tabled_sack_grace"; // NAC67-33; REV-ARG68-RE: an AI committee needs grounds, a year's turnover guard
            }
            return null;
        case CommitteeMotion.FRIENDLY_ABROAD:
            // the month before the close season and its first month (England: April-May)
            LocalDate closeStart = com.rndmodgames.futtoboru.engine.contracts.SeasonWindow.closeSeasonStart(now.getYear());
            LocalDate today = now.toLocalDate();
            if (today.isBefore(closeStart.minusMonths(1)) || !today.isBefore(closeStart.plusMonths(1))) {
                return "tabled_abroad_season";
            }
            return balance(club).compareTo(Shortlists.pounds(ABROAD_PENCE)) >= 0 ? null : "motion_no_money";
        case CommitteeMotion.BAN_DRINK:
            for (CommitteeMotion m : c.getMotions()) {
                if (CommitteeMotion.BAN_DRINK.equals(m.getKind()) && m.isPassed()) {
                    return "tabled_drink_banned";
                }
            }
            return null;
        default:
            return "motion_no_committee";
        }
    }

    /** NAC67-37 (placeholder, D30): months after an admission-price motion was decided (carried or lost) before another is tabled */
    static final int ADMISSION_COOLDOWN_MONTHS = 6;

    /** NAC67-37: true when a decided motion of {@code kind} (carried or lost) was put within {@code months} of {@code now} */
    static boolean decidedRecently(ClubCommittee c, String kind, int months, LocalDateTime now) {
        for (CommitteeMotion m : c.getMotions()) {
            if (kind.equals(m.getKind()) && m.getPutOn() != null && m.getPutOn().plusMonths(months).isAfter(now)) {
                return true;
            }
        }
        return false;
    }

    /** NAC67-33 (placeholder, D30): months a carried notice keeps the committee from tabling another, the new man's grace */
    static final int SACK_GRACE_MONTHS = 8;

    /** NAC67-33: true when a "give the trainer notice" motion carried within {@link #SACK_GRACE_MONTHS} of {@code now} */
    static boolean sackedRecently(ClubCommittee c, LocalDateTime now) {
        for (CommitteeMotion m : c.getMotions()) {
            if (CommitteeMotion.SACK_TRAINER.equals(m.getKind()) && m.isPassed() && m.getPutOn() != null
                    && m.getPutOn().plusMonths(SACK_GRACE_MONTHS).isAfter(now)) {
                return true;
            }
        }
        return false;
    }

    /** @return the kinds the committee may table now, in {@link #KINDS} order */
    static List<String> eligible(SaveGame game, Club club, LocalDateTime now) {
        List<String> may = new ArrayList<>();
        for (String kind : KINDS) {
            if (whyNot(game, club, kind, now) == null && !aiOverspends(game, club, kind, now)) {
                may.add(kind);
            }
        }
        return may;
    }

    /** ECO-INT: an AI committee puts a ground work only past the same purse guard as its own ground-works day */
    static boolean aiOverspends(SaveGame game, Club club, String kind, LocalDateTime now) {
        return GroundWorks.isKind(kind) && !TeamSheets.isManaged(club, game)
                && !GroundWorks.aiCanAfford(club, kind, now);
    }

    /** @return the kind actually voted on: the amended form of a stand is banking */
    static String votedKind(String kind, boolean amended) {
        return amended && GroundWorks.STAND.equals(kind) ? GroundWorks.BANKING : kind;
    }

    /** @return what the motion costs the club once, in pence (amended: the smaller measure) */
    public static int costOf(String kind, boolean amended) {
        String k = votedKind(kind, amended);
        if (GroundWorks.isKind(k)) {
            return GroundWorks.priced(k).costPence();
        }
        int full = CommitteeMotion.FRIENDLY_ABROAD.equals(k) ? ABROAD_PENCE
                : CommitteeMotion.BAN_DRINK.equals(k) ? DRINK_PENCE : 0;
        return amended ? full / 2 : full;
    }

    // ---------------------------------------------------------------------------------------------- the vote

    /** @return the members' votes plus the secretary's voice: {yes, no} */
    static int[] count(Club club, String kind, boolean amended, Stance stance) {
        int yes = 0;
        int no = 0;
        for (MemberVote v : Motions.tally(club, votedKind(kind, amended), costOf(kind, amended))) {
            if (v.isYes()) {
                yes++;
            } else {
                no++;
            }
        }
        int sway = club.getCommittee().getConfidence() >= SWAY_TWO_AT ? 2 : 1;
        if (stance == Stance.SUPPORT || stance == Stance.AMEND) {
            yes += sway;
        } else if (stance == Stance.OPPOSE) {
            no += sway;
        }
        return new int[] { yes, no };
    }

    /** @return the bundle key of how the room leans on the motion as tabled (the members only, nothing drawn) */
    public static String forecast(Club club, String kind) {
        int[] n = count(club, kind, false, Stance.ABSENT);
        int margin = n[0] - n[1];
        return margin >= 2 ? "motion_forecast_likely" : margin == 1 ? "motion_forecast_narrow_yes"
                : margin >= -1 ? "motion_forecast_narrow_no" : "motion_forecast_unlikely";
    }

    /** D31: an AI secretary sides with the room (support when the members alone would carry it). */
    public static Stance aiStance(Club club, String kind) {
        int[] n = count(club, kind, false, Stance.ABSENT);
        return n[0] > n[1] ? Stance.SUPPORT : Stance.OPPOSE;
    }

    /**
     * QOL-DESK: the confidence move a stance would bring on the motion as tabled (the members' votes plus his voice,
     * nothing drawn), so a delegate can rate each answer in words + stars before the room votes.
     */
    public static int expectedMove(Club club, String kind, Stance stance) {
        boolean amended = stance == Stance.AMEND;
        int[] n = count(club, kind, amended, stance);
        return confidenceMove(stance, n[0] > n[1]);
    }

    /** @return the confidence move of a stance once the vote is known */
    static int confidenceMove(Stance stance, boolean passed) {
        switch (stance) {
        case SUPPORT:
            return passed ? CONF_WITH : CONF_AGAINST;
        case OPPOSE:
            return passed ? CONF_AGAINST : CONF_WITH;
        case AMEND:
            return passed ? CONF_AMEND_CARRIED : CONF_AMEND_LOST;
        default:
            return CONF_ABSENT;
        }
    }

    // ---------------------------------------------------------------------------------------------- the day

    /**
     * Each day: a tabled motion past its reply day is voted without the secretary; on the {@link #DAY}th every club's
     * committee tables a motion (the player's club by letter, an AI club's settled at once).
     *
     * @return the motions tabled today
     */
    public static int daily(SaveGame game, LocalDateTime now, RandomSource root, MessageManager messages) {
        if (game == null || now == null) {
            return 0;
        }
        int tabled = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            ClubCommittee c = club.getCommittee();
            if (c == null) {
                continue;
            }
            CommitteeMotion open = c.getTabledOpen();
            if (open != null && open.getReplyBy() != null && now.isAfter(open.getReplyBy())) {
                resolve(game, club, Stance.ABSENT, now, messages);
            }
            if (now.getDayOfMonth() != DAY || root == null || c.getTabledOpen() != null) {
                continue;
            }
            List<String> may = eligible(game, club, now);
            if (may.isEmpty()) {
                continue;
            }
            RandomSource rng = root.fork("committee-tabled:" + CommitteeManager.key(club) + ":" + now.getYear() + "-"
                    + now.getMonthValue());
            if (table(game, club, may.get(rng.nextInt(may.size())), now, messages) != null) {
                tabled++;
            }
        }
        return tabled;
    }

    /**
     * The committee tables {@code kind}: the player's club gets the letter, an AI club's secretary answers at once.
     *
     * @return the motion (still open for the player's club), or null when it cannot be tabled
     */
    public static CommitteeMotion table(SaveGame game, Club club, String kind, LocalDateTime now,
            MessageManager messages) {
        if (whyNot(game, club, kind, now) != null || club.getCommittee().getTabledOpen() != null) {
            return null;
        }
        CommitteeMotion m = new CommitteeMotion();
        m.setKind(kind);
        m.setTabled(true);
        m.setPutOn(now);
        m.setSeasonYear(CommitteeManager.seasonOf(game, now));
        m.setCostPence(costOf(kind, false));
        m.setReplyBy(now.toLocalDate().plusDays(REPLY_DAYS).atTime(23, 59, 59));
        club.getCommittee().setTabledOpen(m);
        if (TeamSheets.isManaged(club, game)) {
            Message letter = letter(club, m, now);
            if (messages != null) {
                messages.deliverMessage(letter);
            }
            m.setLetterId(letter.getId() != null ? letter.getId() : -1L);
            return m;
        }
        resolve(game, club, aiStance(club, kind), now, null);
        com.rndmodgames.futtoboru.engine.report.AiLedger.hit(club, com.rndmodgames.futtoboru.engine.report.AiLedger.Kind.LETTER);
        return m;
    }

    /**
     * The secretary's stance on the open motion: the room votes, a carried motion takes effect, the minute is kept
     * and his confidence moves.
     *
     * @return the motion voted, or null when none was open
     */
    public static CommitteeMotion resolve(SaveGame game, Club club, Stance stance, LocalDateTime now,
            MessageManager messages) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        CommitteeMotion m = c != null ? c.getTabledOpen() : null;
        if (m == null || stance == null) {
            return null;
        }
        boolean amended = stance == Stance.AMEND;
        int[] n = count(club, m.getKind(), amended, stance);
        m.getVotes().clear();
        m.getVotes().addAll(Motions.tally(club, votedKind(m.getKind(), amended), costOf(m.getKind(), amended)));
        boolean passed = n[0] > n[1] && carryOut(game, club, m.getKind(), amended, now);
        m.setPassed(passed);
        m.setAmended(amended);
        m.setStance(stance.name());
        m.setCostPence(passed ? costOf(m.getKind(), amended) : 0);
        c.setConfidence(Math.max(0, Math.min(100, c.getConfidence() + confidenceMove(stance, passed))));
        c.setTabledOpen(null);
        c.addMotion(m);
        if (messages != null && TeamSheets.isManaged(club, game)) {
            messages.deliverMessage(result(game, club, m, n, now));
        }
        return m;
    }

    /**
     * FIX-AUG-TRAINER (D31): a committee that sacks its trainer by a carried motion advertises the post the same day,
     * as TRN-02's AI review does (dismiss, then advertise): an AI club, or the player's club while the committee runs
     * it (an August start's close season: no current club then). The secretary at his own desk places the advert
     * himself (Training screen). Without it the post sat unadvertised until the search lapsed, and a club could start
     * the season with no trainer.
     */
    static void advertiseForCommittee(SaveGame game, Club club, LocalDateTime now) {
        if (!TeamSheets.isManaged(club, game)) {
            TrainerHiring.advertise(game, club, now);
        }
    }

    /** A carried motion changes the club. @return false when it could not be done after all (it falls) */
    static boolean carryOut(SaveGame game, Club club, String kind, boolean amended, LocalDateTime now) {
        ClubCommittee c = club.getCommittee();
        SupportersMood s = Supporters.of(club);
        switch (kind) {
        case CommitteeMotion.ADMISSION: {
            PressRules r = PressRules.current();
            int step = r.getInt(PressRules.ADMISSION_STEP) / (amended ? 2 : 1);
            c.setAdmissionPercent(Math.min(r.getInt(PressRules.ADMISSION_MAX), c.getAdmissionPercent() + step));
            s.setMood(clampMood(s.getMood() + r.getInt(PressRules.ADMISSION_MOOD)));
            return true;
        }
        case GroundWorks.STAND:
            return GroundWorks.start(club, votedKind(kind, amended), now);
        case CommitteeMotion.SACK_TRAINER:
            if (amended) {
                return true; // amended: a warning, he stays
            }
            if (TrainerHiring.dismiss(game, club, now) == null) {
                return false;
            }
            advertiseForCommittee(game, club, now);
            return true;
        case CommitteeMotion.FRIENDLY_ABROAD:
            Shortlists.book(club, costOf(kind, amended), now);
            s.setMood(clampMood(s.getMood() + (amended ? ABROAD_MOOD / 2 : ABROAD_MOOD)));
            return true;
        case CommitteeMotion.BAN_DRINK:
            Shortlists.book(club, costOf(kind, amended), now);
            s.setMood(clampMood(s.getMood() + (amended ? DRINK_MOOD / 2 : DRINK_MOOD)));
            return true;
        default:
            return false;
        }
    }

    // ---------------------------------------------------------------------------------------------- letters

    /** @return the club a tabled-motion letter came to, or null */
    public static Club ofLetter(SaveGame game, Message letter) {
        if (game == null || letter == null || !MSG_TABLED.equals(letter.getMessageType())
                || !(letter.getActionData() instanceof Number)) {
            return null;
        }
        return game.getClubById(((Number) letter.getActionData()).longValue());
    }

    /** @return true once the letter's motion was voted (or another tabled since) */
    public static boolean answered(SaveGame game, Message letter) {
        Club club = ofLetter(game, letter);
        CommitteeMotion open = club != null && club.getCommittee() != null ? club.getCommittee().getTabledOpen() : null;
        return open == null || letter.getId() == null || !letter.getId().equals(open.getLetterId());
    }

    /** @return the minute of the motion this letter asked about, or null while it is open or unknown */
    public static CommitteeMotion minuteOf(SaveGame game, Message letter) {
        Club club = ofLetter(game, letter);
        if (club == null || club.getCommittee() == null || letter.getId() == null) {
            return null;
        }
        for (CommitteeMotion m : club.getCommittee().getMotions()) {
            if (m.isTabled() && letter.getId().equals(m.getLetterId())) {
                return m;
            }
        }
        return null;
    }

    private static Message letter(Club club, CommitteeMotion m, LocalDateTime now) {
        String what = LanguageModLoader.getValue(kindKey(m.getKind()));
        String text = LanguageModLoader.format("tabled_body", what) + "\n"
                + LanguageModLoader.getValue(whyKey(m.getKind())) + "\n"
                + (m.getCostPence() > 0
                        ? LanguageModLoader.format("tabled_cost", GameFormat.money(Shortlists.pounds(m.getCostPence())))
                        : LanguageModLoader.getValue("tabled_cost_none"))
                + "\n" + LanguageModLoader.getValue(forecast(club, m.getKind())) + "\n"
                + LanguageModLoader.getValue("tabled_ask");
        Message letter = base(MSG_TABLED, LanguageModLoader.format("tabled_title", what, GameFormat.mediumDate(now.toLocalDate())), text, now);
        letter.setActionData(club.getId());
        ReplyMarks.mark(letter, m.getReplyBy().toLocalDate());
        return letter;
    }

    private static Message result(SaveGame game, Club club, CommitteeMotion m, int[] n, LocalDateTime now) {
        String what = LanguageModLoader.getValue(kindKey(m.getKind()));
        boolean voted = n[0] > n[1];
        String text = LanguageModLoader.format(m.isPassed() ? "tabled_result_carried" : voted ? "tabled_result_voted_undone"
                : "tabled_result_lost", what, GameFormat.integer(n[0]), GameFormat.integer(n[1])) + "\n"
                + LanguageModLoader.getValue(stanceKey(m.getStance()));
        if (!m.isPassed() && voted) { // BIG67-09: the room was for it but it could not be done: say why, not "lost"
            text += "\n" + LanguageModLoader.getValue(CommitteeMotion.SACK_TRAINER.equals(m.getKind())
                    ? "tabled_why_undone_sack_trainer" : "tabled_why_undone");
        } else if (m.isPassed() && CommitteeMotion.SACK_TRAINER.equals(m.getKind()) && !m.isAmended()) {
            com.rndmodgames.futtoboru.data.jobs.TrainerSearch search = TrainerHiring.searchOf(game, club);
            if (search != null && search.getNoticeEnds() != null) { // BIG67-09: when the notice takes effect
                text += "\n" + LanguageModLoader.format("tabled_sack_notice",
                        GameFormat.mediumDate(search.getNoticeEnds().toLocalDate()));
            }
        }
        return base(MSG_RESULT, LanguageModLoader.format("tabled_result_title", what, GameFormat.mediumDate(now.toLocalDate())), text, now);
    }

    private static Message base(String type, String title, String text, LocalDateTime when) {
        Message m = new Message();
        m.setCategory(MessageCategory.MATCH);
        m.setMessageType(type);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(title);
        m.setPlainTextMessage(text);
        m.setMessageTime(when);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    /** @return {@code tabled_why_<kind>}: the mover's case in the letter */
    static String whyKey(String kind) {
        String key = "tabled_why_" + kind;
        return key;
    }

    /** @return {@code tabled_stance_support|oppose|amend|absent} */
    static String stanceKey(String stance) {
        String key = "tabled_stance_" + stance.toLowerCase(java.util.Locale.ROOT);
        return key;
    }

    private static BigDecimal balance(Club club) {
        return com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club) /* ECO-06: weighed against pounds */;
    }

    private static int clampMood(int v) {
        return Math.max(0, Math.min(100, v));
    }
}
