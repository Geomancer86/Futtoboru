package com.rndmodgames.futtoboru.engine.messages;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.team.PushingForPlace;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NP-03 (docs/design/PLAY_FIRST.md): the inbox's weekly budget, run once a day after the day's letters arrived and the
 * delegates answered theirs.
 * <ul>
 * <li>A week (Monday to Sunday) shows at most {@link #WEEKLY_CAP} informational letters (notices, press bits, routine
 * reports). The ones beyond it are folded into one digest letter, "Also this week": each is filed away (QOL-14, still
 * in the Filed view) and named in the digest, never dropped.</li>
 * <li>A letter that wants an answer or a decision is never capped or delayed: marked for a reply (BUG-01), mandatory,
 * urgent, a job letter, one a delegate answered (DELEG-01), or one of the kinds listed in {@link #ALWAYS_SHOWN}.</li>
 * <li>On a Monday, when the week gone brought the secretary nothing (the paper apart), one short "quiet week" line from
 * the committee or the trainer.</li>
 * </ul>
 * Only the player's desk has letters: AI clubs receive none, so there is no AI side. No random draw (the quiet line's
 * wording follows the week's number).
 */
public final class InboxBudget {

    /** Informational letters shown per week before the rest fold into the digest (D30: placeholder). */
    public static final int WEEKLY_CAP = 4;

    public static final String MSG_DIGEST = "WEEK_DIGEST";
    public static final String MSG_QUIET = "QUIET_WEEK";

    /** Wordings of the quiet line from the committee ({0}: the club) and from the trainer ({0}: his name). */
    static final String[] QUIET_COMMITTEE = { "inbox_quiet_committee_1", "inbox_quiet_committee_2",
            "inbox_quiet_committee_3" };
    static final String[] QUIET_TRAINER = { "inbox_quiet_trainer_1", "inbox_quiet_trainer_2", "inbox_quiet_trainer_3" };

    /** Kinds that always reach the tray: the player's own results, the committee's verdicts, the season's close. */
    static final Set<String> ALWAYS_SHOWN = Set.of("MATCH_RESULT", "WELCOME", "SEASON_SUMMARY", "COMMITTEE_WARNING",
            "COMMITTEE_FINAL_WARNING", "COMMITTEE_DISMISSAL", "COMMITTEE_RELIEVED", "COMMITTEE_REVIEW", "COMMITTEE_TESTIMONIAL",
            "REELECTION_RESULT", "CUP_DRAW_RESULT", "LEAGUE_COMPLETE", "CUP_COMPLETE", "CUP_WON",
            "FAMILY_BIRTH", "FAMILY_CHILD"); // SUCC-05: a child born is never folded into the digest

    /** Prefixes of kinds that always reach the tray (pre-season items, debts, job letters). */
    static final List<String> ALWAYS_SHOWN_PREFIXES = List.of(com.rndmodgames.futtoboru.engine.preseason.Preseason.MSG_PREFIX,
            "FINANCE_DEBT_", "JOB_");

    private InboxBudget() {
    }

    /** The day's pass: the quiet line on a Monday, then the week's cap. */
    public static void daily(SaveGame game, LocalDate today) {
        if (game == null || today == null || game.getAllMessages() == null) {
            return;
        }
        WeekAsks.daily(game, today); // WK-02: at most six asks; the five newer kinds go to Also this week
        quietWeek(game, today);
        applyCap(game, today);
        reservesPushing(game, today);
    }

    /** @return the Monday that starts the week of {@code day} */
    public static LocalDate weekStart(LocalDate day) {
        return day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    /**
     * True when the letter wants an answer or a decision, or is a kind that always reaches the tray: never folded and
     * not counted against the cap.
     */
    public static boolean isProtected(Message m) {
        if (m == null) {
            return true;
        }
        if (com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.MSG_RIVAL.equals(m.getMessageType())) {
            return false; // POL-18: a rival's trainer change is news (a JOB letter by category), one per club: it folds
        }
        if (Boolean.TRUE.equals(m.getNeedsReply()) || Boolean.TRUE.equals(m.getIsMandatory())
                || m.getPriority() == MessagePriority.URGENT || m.getCategory() == MessageCategory.JOB
                || m.wasDelegated()) {
            return true;
        }
        String type = m.getMessageType() != null ? m.getMessageType() : "";
        if (ALWAYS_SHOWN.contains(type) || ReplyMarks.isCandidateLetter(type)
                || com.rndmodgames.futtoboru.engine.recruitment.Poaching.MSG_APPROACH.equals(type)) {
            return true; // a candidate or approach letter gets its reply mark later the same day; never fold it first
        }
        for (String prefix : ALWAYS_SHOWN_PREFIXES) {
            if (type.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    /** True for the budget's own letters and the weekly paper: neither counted nor folded. */
    static boolean isOwnOrPaper(Message m) {
        String type = m.getMessageType();
        return MSG_DIGEST.equals(type) || MSG_QUIET.equals(type) || WeeklyPaper.MSG_TYPE.equals(type)
                || ResultsDigest.MSG_TYPE.equals(type); // QOL-INBOX: the week's results digest
    }

    /** True when the letter counts against the week's cap (an informational letter in the tray or filed by hand). */
    public static boolean isInformational(Message m) {
        return m != null && !Boolean.TRUE.equals(m.getIsDeleted()) && !isOwnOrPaper(m) && !isProtected(m)
                && !WeekAsks.isAlsoKind(m.getMessageType()); // WK-02: those go to the digest on their own
    }

    /**
     * Folds the informational letters of {@code today}'s week beyond {@link #WEEKLY_CAP} into the week's digest. The
     * first letters to arrive keep their place; an unread one past the cap is filed and named in the digest.
     *
     * @return how many letters were folded today
     */
    public static int applyCap(SaveGame game, LocalDate today) {
        LocalDate from = weekStart(today);
        List<Message> week = new ArrayList<>();
        for (Message m : game.getAllMessages()) {
            if (isInformational(m) && inRange(m, from, today)) {
                week.add(m);
            }
        }
        if (week.size() <= WEEKLY_CAP) {
            return 0;
        }
        week.sort(ARRIVAL);
        Message digest = null;
        int folded = 0;
        for (Message m : week.subList(WEEKLY_CAP, week.size())) {
            if (m.getFoldedInto() != null || Boolean.TRUE.equals(m.getIsRead())
                    || Boolean.TRUE.equals(m.getIsFiled())) {
                continue; // folded already, or the player has it in hand
            }
            if (digest == null) {
                digest = digestOf(game, from, today);
            }
            m.setFoldedInto(digest.getId());
            m.setIsFiled(true);
            m.setIsRead(true);
            folded++;
        }
        if (digest != null) {
            redate(game, digest);
            LetterTokens.set(digest, digestBody(game, digest)); // LINK-ALL-03: marked names, spans stored
            digest.setIsRead(false); // new names on it: it comes back to the top of the tray
        }
        return folded;
    }

    /**
     * FIX-ARGREV-10: a letter that is news only (a rival's trainer change) goes straight to the week's digest: filed,
     * read and named there, never a letter of its own in the tray.
     */
    public static void digestOnly(SaveGame game, Message m, LocalDate today) {
        Message digest = digestOf(game, weekStart(today), today);
        m.setFoldedInto(digest.getId());
        m.setIsFiled(true);
        m.setIsRead(true);
        redate(game, digest);
        LetterTokens.set(digest, digestBody(game, digest)); // LINK-ALL-03: marked names, spans stored
        digest.setIsRead(false);
    }

    /** The digest of the week starting {@code from}, made the first time a letter folds into it. */
    static Message digestOf(SaveGame game, LocalDate from, LocalDate today) {
        for (Message m : game.getAllMessages()) {
            if (m != null && MSG_DIGEST.equals(m.getMessageType()) && inRange(m, from, from.plusDays(6))) {
                return m;
            }
        }
        Message digest = new Message();
        digest.setId(game.nextLetterId());
        digest.setCategory(MessageCategory.SYSTEM);
        digest.setMessageType(MSG_DIGEST);
        digest.setPriority(MessagePriority.LOW);
        digest.setTitle(LanguageModLoader.getValue("inbox_digest_title"));
        digest.setMessageTime(today.atTime(9, 0));
        digest.setIsRead(false);
        digest.setIsDeleted(false);
        game.getAllMessages().add(digest);
        return digest;
    }

    /** REV88-12: the digest is dated at its last item, never before the days it lists. */
    static void redate(SaveGame game, Message digest) {
        for (Message m : foldedInto(game, digest)) {
            if (m.getMessageTime() != null && (digest.getMessageTime() == null
                    || m.getMessageTime().isAfter(digest.getMessageTime()))) {
                digest.setMessageTime(m.getMessageTime());
            }
        }
    }

    /** "Also this week: …" with one line per folded letter, oldest first. */
    static String digestBody(SaveGame game, Message digest) {
        List<Message> folded = foldedInto(game, digest);
        StringBuilder body = new StringBuilder(LanguageModLoader.getValue("inbox_digest_intro"));
        int rivals = 0;
        for (Message m : folded) {
            if (com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.MSG_RIVAL.equals(m.getMessageType())) {
                rivals++; // POL-18: one line for all the rivals' trainer changes of the week
                continue;
            }
            String title = m.getTitle() != null ? m.getTitle() : LanguageModLoader.getValue("inbox_no_title");
            body.append('\n').append(LanguageModLoader.format("inbox_digest_line",
                    GameFormat.mediumDate(m.getMessageTime()), title));
            if (m.getHeldBack() != null) { // WK-02: why it is here and not asking
                body.append(' ').append(LanguageModLoader.getValue(WeekAsks.HELD_CAP.equals(m.getHeldBack())
                        ? "inbox_held_cap" : "inbox_held_kind"));
            }
        }
        if (rivals > 0) {
            body.append('\n').append(LanguageModLoader.format("inbox_digest_rivals", rivals));
        }
        // RES-01: the second eleven's results of the week, one line each (never a letter per match)
        Club club = game.getCurrentClub();
        if (club != null && digest.getMessageTime() != null) {
            LocalDate from = weekStart(digest.getMessageTime().toLocalDate());
            for (com.rndmodgames.futtoboru.data.ReserveResult r
                    : com.rndmodgames.futtoboru.engine.team.SecondEleven.resultsBetween(club, from, from.plusDays(6))) {
                body.append('\n').append(reserveLineMarked(game, r));
            }
        }
        body.append(pushingLines(game, digest));
        if (!folded.isEmpty()) {
            body.append("\n\n").append(footer(folded.size()));
        }
        return body.toString();
    }

    /** REV88-08: "1 notice in all" for one folded letter, "3 notices in all" for more. */
    static String footer(int folded) {
        return LanguageModLoader.format(folded == 1 ? "inbox_digest_footer_one" : "inbox_digest_footer", folded);
    }

    /** GP-10: the trainer's "pushing for a place" lines of this digest (empty when it carries none). */
    static String pushingLines(SaveGame game, Message digest) {
        Club club = game.getCurrentClub();
        if (club == null || digest.getMessageTime() == null || !Boolean.TRUE.equals(digest.getIsPushing())) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        List<PushingForPlace.Push> men = PushingForPlace.of(club, digest.getMessageTime().toLocalDate());
        if (!men.isEmpty()) {
            out.append("\n\n").append(LanguageModLoader.getValue("push_intro"));
            for (PushingForPlace.Push p : men) {
                out.append('\n').append(PushingForPlace.lineMarked(p));
            }
        }
        return out.toString();
    }

    /**
     * GP-10: on a Monday the trainer reports on the reserves in the week's digest: the men pushing for a place (the
     * second eleven's results of the week are already in it). Once a week; the digest comes back to the top.
     */
    public static Message reservesPushing(SaveGame game, LocalDate today) {
        if (game == null || today == null || today.getDayOfWeek() != DayOfWeek.MONDAY || game.getCurrentClub() == null
                || PushingForPlace.of(game.getCurrentClub(), today).isEmpty()) {
            return null;
        }
        Message digest = digestOf(game, weekStart(today), today);
        if (Boolean.TRUE.equals(digest.getIsPushing())) {
            return digest;
        }
        digest.setIsPushing(true);
        digest.setActionScreen(GameScreenId.MAIN_SQUAD);
        redate(game, digest);
        LetterTokens.set(digest, digestBody(game, digest)); // LINK-ALL-03: marked names, spans stored
        digest.setIsRead(false);
        return digest;
    }

    /** RES-01: "Second eleven, Sat 6 Oct: 3-1 at home to Bolton Wanderers' reserves" */
    public static String reserveLine(SaveGame game, com.rndmodgames.futtoboru.data.ReserveResult r) {
        return LetterTokens.strip(reserveLineMarked(game, r));
    }

    /** LINK-ALL-03: the same line with the opponent's club marked for the letter */
    public static String reserveLineMarked(SaveGame game, com.rndmodgames.futtoboru.data.ReserveResult r) {
        Club other = game.getClubById(r.getOpponentId());
        String name = r.getOpponentName() != null ? r.getOpponentName()
                : other != null && other.getName() != null ? other.getName() : "";
        return LanguageModLoader.format(r.isHome() ? "second_xi_digest_home" : "second_xi_digest_away",
                GameFormat.mediumDate(r.getDate()), r.getGoalsFor(), r.getGoalsAgainst(),
                LetterTokens.club(other, name));
    }

    /**
     * RES-01: the player's second eleven played today: its result goes into the week's digest (made if the week has
     * none yet), which comes back to the top of the tray.
     */
    public static Message reservesPlayed(SaveGame game, LocalDate today) {
        if (game == null || today == null || game.getCurrentClub() == null || game.getAllMessages() == null) {
            return null;
        }
        Message digest = digestOf(game, weekStart(today), today);
        redate(game, digest);
        LetterTokens.set(digest, digestBody(game, digest)); // LINK-ALL-03: marked names, spans stored
        digest.setIsRead(false);
        return digest;
    }

    /** @return the letters folded into {@code digest}, oldest first */
    public static List<Message> foldedInto(SaveGame game, Message digest) {
        List<Message> out = new ArrayList<>();
        if (game == null || digest == null || digest.getId() == null || game.getAllMessages() == null) {
            return out;
        }
        for (Message m : game.getAllMessages()) {
            if (m != null && digest.getId().equals(m.getFoldedInto())) {
                out.add(m);
            }
        }
        out.sort(ARRIVAL);
        return out;
    }

    /**
     * On a Monday: when the week gone (Monday to Sunday) brought no letter but the paper, and the player has a club and
     * had that whole week in the game, one short line in period voice from the trainer or the committee.
     *
     * @return the quiet line delivered, or null
     */
    public static Message quietWeek(SaveGame game, LocalDate today) {
        if (today.getDayOfWeek() != DayOfWeek.MONDAY) {
            return null;
        }
        Club club = game.getCurrentClub();
        if (club == null) {
            return null;
        }
        LocalDate from = today.minusDays(7);
        LocalDate to = today.minusDays(1);
        LocalDateTime start = game.getGameStartDate();
        if (start != null && start.toLocalDate().isAfter(from)) {
            return null; // the first, partial week is not a quiet one
        }
        for (Message m : game.getAllMessages()) {
            if (m == null || Boolean.TRUE.equals(m.getIsDeleted())) {
                continue;
            }
            if (MSG_QUIET.equals(m.getMessageType()) && inRange(m, today, today)) {
                return null; // already written today
            }
            if (!isOwnOrPaper(m) && inRange(m, from, to)) {
                return null; // something came across the desk
            }
        }
        long week = ChronoUnit.WEEKS.between(LocalDate.of(1888, 1, 2), today);
        int variant = (int) Math.floorMod(week, (long) QUIET_COMMITTEE.length);
        Person trainer = StaffRoles.trainerOf(game, club);
        String body;
        if (trainer != null && Math.floorMod(week, 2L) == 0) {
            body = LanguageModLoader.format(QUIET_TRAINER[variant], LetterTokens.person(trainer, nameOf(trainer)));
        } else {
            body = LanguageModLoader.format(QUIET_COMMITTEE[variant], LetterTokens.club(club));
        }
        Message quiet = new Message();
        quiet.setId(game.nextLetterId());
        quiet.setCategory(MessageCategory.SYSTEM);
        quiet.setMessageType(MSG_QUIET);
        quiet.setPriority(MessagePriority.LOW);
        quiet.setTitle(LanguageModLoader.getValue("inbox_quiet_title"));
        LetterTokens.set(quiet, body);
        quiet.setMessageTime(today.atTime(9, 0));
        quiet.setIsRead(false);
        quiet.setIsDeleted(false);
        game.getAllMessages().add(quiet);
        return quiet;
    }

    private static String nameOf(Person p) {
        String first = p.getName() != null ? p.getName() : "";
        String last = p.getLastname() != null ? p.getLastname() : "";
        return (first + " " + last).trim();
    }

    private static boolean inRange(Message m, LocalDate from, LocalDate to) {
        if (m.getMessageTime() == null) {
            return false;
        }
        LocalDate d = m.getMessageTime().toLocalDate();
        return !d.isBefore(from) && !d.isAfter(to);
    }

    private static final Comparator<Message> ARRIVAL = Comparator
            .comparing(Message::getMessageTime, Comparator.nullsLast(Comparator.<LocalDateTime>naturalOrder()))
            .thenComparing(Message::getId, Comparator.nullsLast(Comparator.<Long>naturalOrder()));
}
