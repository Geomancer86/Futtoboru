package com.rndmodgames.futtoboru.engine.tactics;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.BookTrigger;
import com.rndmodgames.futtoboru.data.CaptainsBook;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.HurtCall;
import com.rndmodgames.futtoboru.data.IntervalWord;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.EcsMatchEngineAdapter;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.match.ecs.ai.CaptainBook;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * TAC-05 (Tactics Core §6): the captain's book in the game, one set of rules for every club (D31) and both engines.
 * <ul>
 *   <li><b>Who carries it out</b> ({@link #captainOf}): the sheet's armband man while he is on the field, else the best
 *       leader left, as the ECS engine reads it ({@code EcsMatchEngine.Live}).</li>
 *   <li><b>How faithfully</b> ({@link #adherence}, {@link #rated}): his leadership and football sense, by the engine's
 *       own formulas ({@link CaptainBook#delayMinutes}, {@link CaptainBook#actChance},
 *       {@link CaptainBook#misreadChance}) on the engine's 0..1 shares of his ratings, shown in words and stars.</li>
 *   <li><b>The instant result</b> ({@link #atInterval}): the book is read once, at the change of ends (its only
 *       moment, MATCH-01..03): each trigger whose situation holds then (the score at the break stands for "after N'")
 *       is carried out: a half-time situation surely (so an old standing order says its word as it always did), any
 *       other read by him (a misread lets it pass) and acted on with his chance; the first plan wins,
 *       steps add up. Chasing says "Go at them", holding "Keep it tight"; a plan or a step puts a tactic in force for
 *       the second half; a hurt-man trigger sets the call on a man nobody else decided.</li>
 * </ul>
 * An empty book changes nothing anywhere: no draw is made and the old paths play bit for bit.
 */
public final class CaptainsBooks {

    private CaptainsBooks() {
    }

    /** Stars cuts of the adherence score (0..1) into 1..5 (placeholder, D30). */
    static final double[] ADHERENCE_CUTS = { 0.45, 0.6, 0.75, 0.88 };

    /** The minutes the book's "after N'" situations may be written for (the short list of the screen). */
    public static final int[] MINUTES = { 30, 45, 60, 70, 80 };

    // ---------------------------------------------------------------------------------------- the captain

    /** A rating as the engine's 0..1 share (the rated-scale offset, then the 3..23 scale), average when none. */
    static double share(Float rating) {
        double v = rating == null || rating.isNaN() ? AthleteInputs.AVERAGE
                : rating - EcsMatchEngineAdapter.RATED_SCALE_OFFSET;
        v = Math.max(3, Math.min(23, v));
        return (v - 3) / 20.0;
    }

    /** His leadership as the engine's share. */
    public static double leadershipShare(Player p) {
        return p == null ? 0 : share(p.getLeadership());
    }

    /** His football sense as the engine's share. */
    public static double senseShare(Player p) {
        return p == null ? 0 : share((float) EcsMatchEngineAdapter.footballIq(p));
    }

    /**
     * The man who carries the book out: the armband man if he is on the sheet and not among {@code out} (person ids
     * of men gone off), else the best leader of the rest; null with nobody.
     */
    public static Player captainOf(TeamSheet sheet, Club club, Collection<Long> out) {
        if (sheet == null || club == null) {
            return null;
        }
        Map<Long, Player> squad = TeamSheets.squadById(club);
        Player armband = sheet.getCaptainId() != null && sheet.isSelected(sheet.getCaptainId())
                ? squad.get(sheet.getCaptainId()) : null;
        if (armband != null && !isOut(armband, out)) {
            return armband;
        }
        Player best = null;
        for (Long id : sheet.selectedIds()) {
            Player p = squad.get(id);
            if (p != null && !isOut(p, out) && (best == null || leadershipShare(p) > leadershipShare(best))) {
                best = p;
            }
        }
        return best;
    }

    private static boolean isOut(Player p, Collection<Long> out) {
        return out != null && p.getPerson() != null && out.contains(p.getPerson().getId());
    }

    /** How faithfully he carries the book out, 0..1 ({@link CaptainBook#adherence}); 0 with no captain. */
    public static double adherence(Player captain) {
        return captain == null ? 0 : CaptainBook.adherence(leadershipShare(captain), senseShare(captain));
    }

    /** CAREER-08: his adherence when his men's view of the secretary adds {@code shift} to his shares (0 = as before) */
    public static double adherence(Player captain, double shift) {
        return captain == null ? 0
                : CaptainBook.adherence(shifted(leadershipShare(captain), shift), shifted(senseShare(captain), shift));
    }

    private static double shifted(double share, double shift) {
        return Math.max(0, Math.min(1, share + shift));
    }

    /** CAREER-08: {@link #rated(Player)} with the secretary's dressing-room shift on the captain's shares */
    public static TacticSheetView.Rated rated(Player captain, double shift) {
        if (captain == null || shift == 0) {
            return rated(captain);
        }
        double a = adherence(captain, shift);
        int band = PerceptionStars.band(a, ADHERENCE_CUTS);
        return new TacticSheetView.Rated("tac_book_adherence_" + band, PerceptionStars.whole(band), a);
    }

    /** His adherence in a word and exact stars ({@code tac_book_adherence_1..5}; none with no captain). */
    public static TacticSheetView.Rated rated(Player captain) {
        if (captain == null) {
            return new TacticSheetView.Rated("tac_book_adherence_none", PerceptionStars.NONE, 0);
        }
        double a = adherence(captain);
        int band = PerceptionStars.band(a, ADHERENCE_CUTS);
        return new TacticSheetView.Rated("tac_book_adherence_" + band, PerceptionStars.whole(band), a);
    }

    /** The minutes he waits before acting on a situation in play (rounded, for the screen). */
    public static int delayMinutes(Player captain) {
        return (int) Math.round(CaptainBook.delayMinutes(leadershipShare(captain)));
    }

    // ---------------------------------------------------------------------------------- the instant result

    /**
     * What a side faces at the change of ends.
     *
     * @param againstWind it plays the second half against the wind
     * @param manHurt     a man of it was hurt by the break
     * @param dangerMan   TAC-14: the other side's most dangerous man has scored (the instant result knows goals only)
     */
    public record Situation(int goalsFor, int goalsAgainst, boolean againstWind, boolean heavyGround,
            boolean frozenGround, boolean manHurt, boolean dangerMan) {
        public Situation(int goalsFor, int goalsAgainst, boolean againstWind, boolean heavyGround,
                boolean frozenGround, boolean manHurt) {
            this(goalsFor, goalsAgainst, againstWind, heavyGround, frozenGround, manHurt, false);
        }
    }

    /**
     * What the book did at the change of ends.
     *
     * @param active   false for an empty book (nothing read: the old path decides)
     * @param word     the word it says (chasing: Go at them; holding: Keep it tight), null for none
     * @param tactic   the tactic it puts in force for the second half, null: unchanged
     * @param hurtCall the call on a hurt man nobody else decided, null: the trainer's advice
     * @param acted    the triggers carried out, in the order written
     */
    public record AtInterval(boolean active, IntervalWord word, Tactic tactic, HurtCall hurtCall,
            List<BookTrigger> acted) {
        public static final AtInterval NONE = new AtInterval(false, null, null, null, List.of());

        public AtInterval {
            acted = acted == null ? List.of() : List.copyOf(acted);
        }
    }

    /** Does the trigger's situation hold at the change of ends (the score then stands for "after N'"). */
    public static boolean holdsAtInterval(BookTrigger t, Situation s) {
        int lead = s.goalsFor() - s.goalsAgainst();
        return switch (t.getWhen()) {
            case BEHIND_AFTER, BEHIND_AT_HALF -> lead < 0;
            case BEHIND_BY_TWO_AFTER -> lead <= -2;
            case AHEAD_AFTER, AHEAD_AT_HALF -> lead > 0;
            case AHEAD_BY_TWO_AFTER -> lead >= 2;
            case LEVEL_AT_HALF -> lead == 0;
            case AGAINST_WIND -> s.againstWind();
            case HEAVY_GROUND -> s.heavyGround();
            case FROZEN_GROUND -> s.frozenGround();
            case MAN_HURT -> s.manHurt();
            case DANGER_MAN_UNMARKED -> s.dangerMan();
        };
    }

    /**
     * The instant result's reading of a side's book at the change of ends.
     *
     * @param sheet   the side's frozen sheet (its book and tactic)
     * @param club    the side's club (its library: the chasing and holding plans)
     * @param captain the man carrying it out ({@link #captainOf}), null: nobody (every situation misread)
     * @param stream  the side's own book stream (only drawn on when the book has triggers)
     */
    public static AtInterval atInterval(TeamSheet sheet, Club club, Situation s, Player captain,
            RandomSource stream) {
        return atInterval(sheet, club, s, captain, stream, 0);
    }

    /** CAREER-08: as above, his men's view of the secretary adding {@code shift} to the captain's shares (0 = as before) */
    public static AtInterval atInterval(TeamSheet sheet, Club club, Situation s, Player captain,
            RandomSource stream, double shift) {
        CaptainsBook book = sheet != null ? sheet.getCaptainsBook() : null;
        if (book == null || book.isEmpty()) {
            return AtInterval.NONE;
        }
        double lead = captain == null ? 0 : shifted(leadershipShare(captain), shift);
        double sense = captain == null ? 0 : shifted(senseShare(captain), shift);
        IntervalWord word = null;
        Tactic tactic = null;
        boolean planned = false;
        HurtCall call = null;
        List<BookTrigger> acted = new ArrayList<>();
        for (BookTrigger t : book.getTriggers()) {
            if (t == null || !t.isValid() || !holdsAtInterval(t, s)) {
                continue;
            }
            if (!t.getWhen().atHalf()) { // a half-time situation is carried onto the field surely, no draw
                if (captain == null || stream.nextDouble() < CaptainBook.misreadChance(sense)) {
                    continue; // misread: he lets it pass
                }
                if (stream.nextDouble() >= CaptainBook.actChance(lead)) {
                    continue; // a situation in play: he did not get to it
                }
            }
            switch (t.getThen()) {
                case CHASING, HOLDING -> {
                    boolean chasing = t.getThen() == BookTrigger.Then.CHASING;
                    if (word == null) {
                        word = chasing ? IntervalWord.ATTACK : IntervalWord.TIGHT;
                    }
                    if (!planned) {
                        planned = true;
                        Tactic plan = club != null ? TacticLibrary.find(club,
                                chasing ? book.getChasingId() : book.getHoldingId()) : null;
                        if (plan != null) {
                            Tactic base = plan.copy();
                            if (tactic != null) { // steps ordered before keep their place
                                for (Map.Entry<String, String> e : tactic.getSettings().entrySet()) {
                                    if (!e.getValue().equals(sheet.getTactic().getStep(e.getKey()))) {
                                        base.setStep(e.getKey(), e.getValue());
                                    }
                                }
                            }
                            tactic = base;
                        }
                    }
                }
                case STEP -> {
                    if (tactic == null) {
                        tactic = sheet.getTactic().copy();
                    }
                    tactic.setStep(t.getSetting(), t.getStep());
                }
                case HURT_CALL -> {
                    if (call == null) {
                        call = t.getHurtCall();
                    }
                }
            }
            acted.add(t);
        }
        return new AtInterval(true, word, tactic, call, acted);
    }

    /**
     * TAC-14: the plan a book slot of a TACTIC order stands for ({@code CaptainBook.CHASING} / {@code HOLDING}), the
     * club's library tactic the sheet's book names; null for the plan slot, a missing plan or no club (the ledger and
     * familiarity count a switch under the tactic actually played).
     */
    public static Tactic planOfSlot(Club club, TeamSheet sheet, int slot) {
        CaptainsBook book = sheet != null ? sheet.getCaptainsBook() : null;
        if (club == null || book == null || (slot != CaptainBook.CHASING && slot != CaptainBook.HOLDING)) {
            return null;
        }
        return TacticLibrary.find(club, slot == CaptainBook.CHASING ? book.getChasingId() : book.getHoldingId());
    }

    // ------------------------------------------------------------------------------------ the short lists

    /** A situation on the screen's short list. */
    public record WhenChoice(BookTrigger.When when, int minute) {
    }

    /** An action on the screen's short list. */
    public record ThenChoice(BookTrigger.Then then, String setting, String step, HurtCall call) {
    }

    /** The situations the screen offers, in period order (the "after N'" ones once per minute of {@link #MINUTES}). */
    public static List<WhenChoice> whenChoices() {
        List<WhenChoice> out = new ArrayList<>();
        for (BookTrigger.When w : BookTrigger.When.values()) {
            if (w.hasMinute()) {
                for (int m : MINUTES) {
                    out.add(new WhenChoice(w, m));
                }
            } else {
                out.add(new WhenChoice(w, 0));
            }
        }
        return out;
    }

    /**
     * The actions the screen offers: the two plans, each step an order of the day stands for ({@link TacticInstructions}:
     * the steps the captain can carry onto the field at a dead ball on every engine), and the hurt-man calls.
     */
    public static List<ThenChoice> thenChoices() {
        List<ThenChoice> out = new ArrayList<>();
        out.add(new ThenChoice(BookTrigger.Then.CHASING, null, null, null));
        out.add(new ThenChoice(BookTrigger.Then.HOLDING, null, null, null));
        for (TeamInstruction order : TeamInstruction.values()) {
            String ref = TacticInstructions.step(order);
            if (ref != null) {
                int colon = ref.indexOf(':');
                out.add(new ThenChoice(BookTrigger.Then.STEP, ref.substring(0, colon), ref.substring(colon + 1), null));
            }
        }
        for (HurtCall c : HurtCall.values()) {
            if (c == HurtCall.SUBSTITUTE) {
                continue; // SUB-04: the substitute is the trainer's call at the interval, by the rules of the day
            }
            out.add(new ThenChoice(BookTrigger.Then.HURT_CALL, null, null, c));
        }
        return out;
    }

    /** The trigger a pair of choices makes, null when they do not go together (a hurt call needs "a man hurt"). */
    public static BookTrigger triggerOf(WhenChoice when, ThenChoice then) {
        if (when == null || then == null) {
            return null;
        }
        BookTrigger t = switch (then.then()) {
            case STEP -> BookTrigger.step(when.when(), when.minute(), then.setting(), then.step());
            case HURT_CALL -> when.when() == BookTrigger.When.MAN_HURT ? BookTrigger.hurt(then.call()) : null;
            default -> BookTrigger.plan(when.when(), when.minute(), then.then());
        };
        return t != null && t.isValid() ? t : null;
    }
}
