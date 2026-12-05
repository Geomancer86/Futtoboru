package com.rndmodgames.futtoboru.engine.inbox;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.TrainerSearch;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;

/**
 * DEL-01c (docs/design/INBOX_DELEGATION.md §6.3 "undo window", §11 Q3): "Answer it myself instead". A delegated answer
 * may be taken back until the next day step (the window, a {@code placeholder} of one day, D30) and only where the
 * engine can truly undo it; the letter then waits for the secretary again and he answers it with the letter's own
 * buttons. Nothing is kept aside: the undo puts back the very state the letter's buttons read (a man back in the letter,
 * the applicants' letter open again) and the letter is marked taken back, so a standing policy leaves it to him.
 *
 * <p>What can be undone, by the category's rule ({@code inbox/delegation.json}):
 * <ul>
 * <li><b>Recruitment</b>: the men he added or let go return to the letter, while each is still to be had (not signed
 * by a club or gone from the pools). DEL-01d: only his men; a man the secretary answered by hand first keeps that
 * answer.</li>
 * <li><b>Trainer applicants, declined</b>: the letter is open again while the search waits and a man is still free.
 * An <b>engaged</b> trainer has the club's word: not undone.</li>
 * <li><b>Friendly invitations</b>: the other club has his answer (an accepted match is on the calendar).</li>
 * <li><b>Discipline</b>: the answer is entered at once (the fine in the books, the man told, his spirits moved).</li>
 * <li><b>Supporters' petitions</b> and <b>a man's unrest</b>: they have read the reply; a word given is not taken
 * back.</li>
 * </ul>
 * AI clubs get no letters to undo (their delegates answer at once, D31); this is the player's desk only.
 */
public final class DelegateUndo {

    /** the undo window in days after the delegate answered: until the next day step (placeholder, D30) */
    public static final int WINDOW_DAYS = 0;

    /** the reasons an answer cannot be undone (bundle keys) */
    public static final String WHY_NOT_DELEGATED = "inbox_deleg_undo_not_delegated";
    public static final String WHY_WINDOW = "inbox_deleg_undo_window";
    public static final String WHY_LAPSED = "inbox_deleg_undo_lapsed";
    public static final String WHY_FRIENDLY = "inbox_deleg_undo_friendly";
    public static final String WHY_DISCIPLINE = "inbox_deleg_undo_discipline";
    public static final String WHY_PETITION = "inbox_deleg_undo_petition";
    public static final String WHY_UNREST = "inbox_deleg_undo_unrest";
    public static final String WHY_ENGAGED = "inbox_deleg_undo_engaged";
    public static final String WHY_GONE = "inbox_deleg_undo_gone";

    private DelegateUndo() {
    }

    /** @return true when the delegated answer on this letter can be taken back today */
    public static boolean canUndo(SaveGame game, Message letter, LocalDate today) {
        return whyNot(game, letter, today) == null;
    }

    /**
     * @return null when the delegated answer on this letter can be taken back today, else the bundle key of the
     *         reason it cannot (the thread shows it instead of the button)
     */
    public static String whyNot(SaveGame game, Message letter, LocalDate today) {
        if (game == null || letter == null || today == null || !letter.wasDelegated()) {
            return WHY_NOT_DELEGATED;
        }
        DataRecord rule = DelegationCatalog.ruleFor(letter);
        String id = rule != null ? DelegationCatalog.idOf(rule) : "";
        // irreversible answers first: their reason is the truer one, whatever the day
        switch (id) {
            case "friendly-invitation":
                return WHY_FRIENDLY;
            case "discipline":
                return WHY_DISCIPLINE;
            case "supporters-petition":
                return WHY_PETITION;
            case "player-unrest":
                return WHY_UNREST;
            case "trainer-applicants":
                if (!"inbox_deleg_choice_trainer_decline".equals(letter.getHandledChoiceKey())) {
                    return WHY_ENGAGED;
                }
                break;
            case "recruitment":
                break;
            default:
                return WHY_NOT_DELEGATED;
        }
        if (!insideWindow(letter, today)) {
            return WHY_WINDOW;
        }
        if (ReplyMarks.lapsed(letter, today)) {
            return WHY_LAPSED;
        }
        if ("recruitment".equals(id)) {
            return anyManToHave(game, letter) ? null : WHY_GONE;
        }
        return applicantsStillOpen(game, letter) ? null : WHY_GONE;
    }

    /** @return true while today is inside the undo window of the delegated answer */
    static boolean insideWindow(Message letter, LocalDate today) {
        if (letter.getHandledOn() == null) {
            return false; // answered before the window was kept (an older save): no undo
        }
        LocalDate last = letter.getHandledOn().toLocalDate().plusDays(WINDOW_DAYS);
        return !today.isAfter(last);
    }

    /**
     * Takes the delegated answer back: the engine state the letter's buttons read is put back, the stamp cleared and
     * the letter marked taken back (no standing policy answers it again).
     *
     * @return true when it was undone
     */
    public static boolean undo(SaveGame game, Message letter, LocalDate today) {
        if (!canUndo(game, letter, today)) {
            return false;
        }
        DataRecord rule = DelegationCatalog.ruleFor(letter);
        if (rule != null && "recruitment".equals(DelegationCatalog.idOf(rule))) {
            for (ShortlistEntry e : Shortlists.ofLetter(game, letter.getId())) {
                if (settledByHim(letter, e) && Shortlists.man(game, e.getPlayer()) != null) {
                    e.setStatus(ShortlistEntry.OFFERED);
                }
            }
        } else {
            letter.setNeedsReply(true); // the applicants' letter waits for the secretary again
        }
        String who = letter.getHandledByRole();
        letter.setHandledByPersonId(null);
        letter.setHandledByRole(null);
        letter.setHandledChoiceKey(null);
        letter.setHandledWhy(null);
        letter.setHandledOn(null);
        letter.setHandledWeighed(null);
        letter.setHandledMen(null);
        letter.setHandledMark(null);
        letter.setHandledVerdict(null);
        letter.setDelegationTakenBack(Boolean.TRUE);
        com.rndmodgames.futtoboru.engine.career.CraftLearning.forget(letter); // CAREER-04a: undo teaches nothing
        Log.info(Log.ENGINE_GAME, "DelegateUndo", "the secretary took \"" + letter.getTitle() + "\" back from the "
                + who);
        return true;
    }

    private static boolean settled(ShortlistEntry e) {
        return e != null && (ShortlistEntry.LISTED.equals(e.getStatus()) || ShortlistEntry.IGNORED.equals(e.getStatus()));
    }

    /**
     * DEL-01d: true when the delegate settled this man: a man the secretary answered by hand before he handed the
     * letter over keeps the secretary's answer. A letter answered before the men were kept falls back to every
     * settled man.
     */
    private static boolean settledByHim(Message letter, ShortlistEntry e) {
        if (!settled(e)) {
            return false;
        }
        return letter.getHandledMen() == null || letter.getHandledMen().contains(e.getPlayer());
    }

    /** @return true when at least one man the delegate settled is still to be had (in the pools, unsigned) */
    private static boolean anyManToHave(SaveGame game, Message letter) {
        for (ShortlistEntry e : Shortlists.ofLetter(game, letter.getId())) {
            if (settledByHim(letter, e) && Shortlists.man(game, e.getPlayer()) != null) {
                return true;
            }
        }
        return false;
    }

    /** @return true while the applicants' search waits, no trainer is engaged and a man is still free */
    private static boolean applicantsStillOpen(SaveGame game, Message letter) {
        TrainerSearch s = TrainerApplicantScorer.searchOf(game, letter);
        if (s == null || !s.isApplicantsIn() || s.getEngaged() != null) {
            return false;
        }
        for (Long id : s.getApplicants()) {
            Person man = personById(game, id);
            if (man != null && man.getCurrentClubId() == null && !s.getVoted().contains(id)) {
                return true;
            }
        }
        return false;
    }

    private static Person personById(SaveGame game, Long id) {
        if (id == null || game.getAllPersons() == null) {
            return null;
        }
        for (Person p : game.getAllPersons()) {
            if (p != null && id.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }
}
