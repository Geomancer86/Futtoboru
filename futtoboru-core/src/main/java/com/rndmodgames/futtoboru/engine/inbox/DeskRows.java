package com.rndmodgames.futtoboru.engine.inbox;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DelegationPolicy;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * DEL-01c (docs/design/INBOX_DELEGATION.md §7 "Secretary's-desk overview"): the rows of the desk overview, one per
 * delegable category of {@code inbox/delegation.json}: who answers it now (his standing policy resolved to a live man,
 * or the secretary himself), his judging stars <b>for that category</b> as the secretary sees them (a range: the
 * secretary reads his own trainer closer than a committee man; {@code placeholder} widths, D30), the men who may be
 * handed it, and this month's count of letters answered by the delegate and by the secretary.
 *
 * <p>The player's desk only: AI clubs get no letters for most categories (their cases are answered at once) and run the
 * rest by the data default role (DELEG-02), so they have no desk to show.
 */
public final class DeskRows {

    /** how wide the secretary's view of a man's judging is (attribute points either side; placeholder, D30) */
    static final float TRAINER_HALF = 3f;
    static final float COMMITTEE_HALF = 4f;

    /**
     * One category on the desk.
     *
     * @param delegate the man who answers it now, null when the secretary does (no policy, or it lapsed)
     * @param judging  the delegate's judging stars for this category as the secretary sees them (NONE when none)
     * @param policy   the standing policy, null when the secretary answers it himself
     * @param lapsed   true when a policy names a man (or office) the club no longer has
     * @param byHim    letters of this kind answered by a delegate this month
     * @param byYou    letters of this kind answered by the secretary himself this month
     * @param eligible the men the data lets him hand it to, in the club's observer order
     * @param trustWhy DEL-01d: why the secretary sees the delegate's judging so (a {@link WhyLine} spec, "His last
     *                 three signings all held their places"), null when nothing of his has been judged yet
     */
    public record Row(String ruleId, String scope, String key, String categoryKey, Observer delegate,
            PerceptionStars.Rating judging, DelegationPolicy policy, boolean lapsed, int byHim, int byYou,
            List<Observer> eligible, String trustWhy) {
    }

    private DeskRows() {
    }

    /** @return the desk's rows for {@code club} (the player's), in the data's order; empty when there is none */
    public static List<Row> of(SaveGame game, Club club, RandomSource root) {
        List<Row> out = new ArrayList<>();
        if (game == null || club == null || club.getId() == null) {
            return out;
        }
        LocalDateTime now = game.getGameDate();
        LocalDate today = now != null ? now.toLocalDate() : null;
        List<Observer> observers = Observers.of(game, club, root);
        for (DataRecord rule : DelegationCatalog.rules()) {
            if (!Boolean.TRUE.equals(rule.bool("delegable", false))) {
                continue;
            }
            String scope = rule.str("scope");
            String key = rule.str("key");
            // TRAIN-AUTO: the secretary's-desk overview is the correspondence load; only letter rules belong on it
            // (its counts are letters answered). A standing-only rule like training (a non-letter scope) is shown on
            // the Responsibilities card and its own screen, not here.
            if (!DelegationPolicy.SCOPE_CATEGORY.equals(scope) && !DelegationPolicy.SCOPE_MESSAGE_TYPE.equals(scope)) {
                continue;
            }
            List<Observer> eligible = new ArrayList<>();
            for (Observer o : observers) {
                String role = InboxDelegate.roleOf(o);
                if (role != null && rule.strs("eligible").contains(role)) {
                    eligible.add(o);
                }
            }
            DelegationPolicy policy = InboxDelegate.policyFor(game, club, scope, key);
            Observer delegate = policy != null ? resolve(policy, eligible) : null;
            int[] counts = counts(game, club, rule, today);
            String id = DelegationCatalog.idOf(rule);
            out.add(new Row(id, scope, key, categoryKey(key), delegate,
                    delegate != null ? judging(game, club.getId(), delegate, id) : PerceptionStars.NONE, policy,
                    policy != null && delegate == null, counts[0], counts[1], eligible,
                    delegate != null ? DelegateTrust.why(DelegateTrust.recent(game, club.getId(), delegate, id))
                            : null));
        }
        return out;
    }

    /** @return the live man a policy names among the eligible: the named man, else the office's first man, else null */
    static Observer resolve(DelegationPolicy policy, List<Observer> eligible) {
        if (policy.getPersonId() != null) {
            String key = "p" + policy.getPersonId();
            for (Observer o : eligible) {
                if (key.equals(o.key())) {
                    return o;
                }
            }
        }
        for (Observer o : eligible) {
            if (policy.getRole() != null && policy.getRole().equals(InboxDelegate.roleOf(o))) {
                return o;
            }
        }
        return null;
    }

    /**
     * @return a man's judging stars for one category as the secretary sees them: the eye that category's scorer reads
     *         (fixtures: his mental eye, the opponent's strength; trainer applicants: his physical eye, a trainer's
     *         craft; men: his whole eye), a range as wide as the secretary's acquaintance with him
     */
    public static PerceptionStars.Rating judging(Observer man, String ruleId) {
        return judging(man, ruleId, DelegateTrust.Drift.NONE);
    }

    /**
     * DEL-01d: as {@link #judging(Observer, String)}, after the trust drift of his record for that kind at his club:
     * picks that turned out well narrow the range, poor ones widen it and pull it down ({@link DelegateTrust#drift}).
     */
    public static PerceptionStars.Rating judging(SaveGame game, Long clubId, Observer man, String ruleId) {
        return judging(man, ruleId, DelegateTrust.drift(DelegateTrust.recent(game, clubId, man, ruleId)));
    }

    static PerceptionStars.Rating judging(Observer man, String ruleId, DelegateTrust.Drift drift) {
        StaffJudgement j = man != null ? man.judgement() : null;
        if (j == null) {
            return PerceptionStars.NONE;
        }
        float centre = switch (ruleId == null ? "" : ruleId) {
            case "friendly-invitation" -> j.getMental();
            case "trainer-applicants" -> j.getPhysical();
            default -> (j.getPhysical() + j.getTechnical() + j.getMental() + j.getKeeper()) / 4f;
        };
        float half = DelegateTrust.half(Observers.TRAINER.equals(man.role()) ? TRAINER_HALF : COMMITTEE_HALF, drift);
        centre = Math.max(Perception.MIN, centre - (drift != null ? drift.shift() : 0f));
        float lo = Math.max(Perception.MIN, centre - half);
        float hi = Math.min(Perception.MAX, centre + half);
        return PerceptionStars.of(Perception.seen(lo, hi, centre));
    }

    /** @return {answered by a delegate, answered by the secretary} this month, of this rule's letters on his desk */
    static int[] counts(SaveGame game, Club club, DataRecord rule, LocalDate today) {
        int[] out = new int[2];
        if (today == null || game.getAllMessages() == null) {
            return out;
        }
        Club player = game.getCurrentClub();
        Long playerId = player != null ? player.getId() : null;
        for (Message m : game.getAllMessages()) {
            if (m == null || Boolean.TRUE.equals(m.getIsDeleted()) || m.isScheduled()) {
                continue;
            }
            DataRecord r = DelegationCatalog.ruleFor(m);
            if (r == null || !DelegationCatalog.idOf(rule).equals(DelegationCatalog.idOf(r))) {
                continue;
            }
            Long owner = InboxDelegate.ownerClubOf(game, m);
            if (owner == null) {
                owner = playerId; // a letter in the inbox with no readable owner is the player's desk
            }
            if (owner == null || !owner.equals(club.getId())) {
                continue;
            }
            if (m.wasDelegated()) {
                LocalDateTime when = m.getHandledOn() != null ? m.getHandledOn() : m.getMessageTime();
                if (sameMonth(when, today)) {
                    out[0]++;
                }
            } else if (Boolean.TRUE.equals(m.getNeedsReply()) && ReplyMarks.answered(game, m)
                    && sameMonth(m.getMessageTime(), today)) {
                out[1]++;
            }
        }
        return out;
    }

    private static boolean sameMonth(LocalDateTime when, LocalDate today) {
        return when != null && when.getYear() == today.getYear() && when.getMonth() == today.getMonth();
    }

    /** @return the bundle key of a category's name on the desk */
    public static String categoryKey(String key) {
        if (key == null) {
            return "";
        }
        return switch (key) {
            case "RECRUITMENT" -> "inbox_category_recruitment";
            case "FRIENDLY_INVITATION" -> "desk_overview_category_friendly";
            case "DISCIPLINE_CASE" -> "inbox_deleg_category_discipline";
            case "SUPPORTERS_PETITION" -> "inbox_deleg_category_petition";
            case "UNREST_REQUEST" -> "inbox_deleg_category_unrest";
            case "TRAINER_APPLICANTS" -> "inbox_deleg_category_trainer";
            case "COMMITTEE_TABLED_MOTION" -> "inbox_deleg_category_motion";
            case "PRESS_REPORTER_LETTER" -> "inbox_deleg_category_reporter";
            case "COMMITTEE_QUESTION" -> "inbox_deleg_category_question";
            default -> key;
        };
    }
}
