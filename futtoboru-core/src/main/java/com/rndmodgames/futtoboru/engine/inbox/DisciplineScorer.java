package com.rndmodgames.futtoboru.engine.inbox;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DisciplineCase;
import com.rndmodgames.futtoboru.data.FaCase;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.discipline.DisciplineCases;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.ClubJudges;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Range;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * DEL-01a (docs/design/INBOX_DELEGATION.md §5 "Discipline"): a discipline letter of DIS-01 (a man absent, late for the
 * train, the worse for drink) answered by a committee man or the trainer: <b>Accept his apology / Fine him / Leave him
 * out</b>. The delegate weighs the man's worth to the side, as <b>he</b> sees him ({@link DelegateEyes#manQuality},
 * against the club's squad), against the gravity of the offence (its kind, a repeat, an FA commission pending on him
 * from DIS-02). A valuable man's first slip is forgiven, a poor man's repeated drinking leaves him out; a poor judge who
 * misreads the man picks the wrong one. Each option is rated in words + stars from his view; the answer goes through
 * {@link DisciplineCases#answer}, the very call of the letter's buttons. Weights: {@code inbox/delegation.json}
 * {@code discipline} ({@code placeholder}, D30).
 *
 * <p>The scale: severity {@code s = gravity - worth}, worth in [-1, 1] (a man {@code worthScale} attribute points over
 * the squad's mean counts 1); each answer suits one severity (accept 0, fine 1, leave out 2) and is worth
 * {@code -|s - ideal|}. AI clubs get no discipline letters (DIS-01 answers their cases at once with
 * {@link DisciplineCases#advise}), so this scorer serves the player's desk.
 */
final class DisciplineScorer implements InboxDelegate.OptionScorer {

    static final String RULE = "discipline";
    /** the options in tie order (the lenient answer first) */
    static final String[] OPTIONS = { InboxDelegate.OPT_PARDON, InboxDelegate.OPT_FINE, InboxDelegate.OPT_LEAVE_OUT };
    /** the severity each option suits */
    static final double[] IDEAL = { 0.0, 1.0, 2.0 };
    /** the four cuts of an option's worth (0 = fits exactly) into five words + stars */
    static final double[] VALUE_CUTS = { -2.0, -1.25, -0.75, -0.3 };

    /** severity bands of the offence for the "why" line: light under 1, serious under 2, grave beyond */
    static final double SERIOUS = 1.0;
    static final double GRAVE = 2.0;

    @Override
    public boolean handles(SaveGame game, Message letter) {
        if (game == null || letter == null || !DisciplineCases.MSG_CASE.equals(letter.getMessageType())) {
            return false;
        }
        DisciplineCase c = DisciplineCases.ofLetter(game, letter);
        return c != null && !c.isDrinkChoice(); // VH-5a: the drink choice (pledge / retreat / release) stays the secretary's
    }

    @Override
    public InboxDelegate.Choice choose(SaveGame game, Club club, Observer delegate, Message letter, RandomSource root) {
        DisciplineCase c = DisciplineCases.ofLetter(game, letter);
        Player p = c != null ? DisciplineCases.playerOf(game, c) : null;
        Range quality = p == null ? Perception.UNSEEN
                : DelegateEyes.manQuality(game, club, delegate, p, root, ClubJudges.of(game, club, root),
                        (float) w("ownMinutes", Perception.HEARD_MINUTES));
        double gravity = c != null ? gravity(game, c) : 0;
        double squad = DelegateEyes.squadMean(club);
        // his worth as he sees it: the centre and the doubt band (unseen: the middle, with the whole band as doubt)
        double wc = quality.seen() ? worth(quality.centre(), squad) : 0;
        double wlo = quality.seen() ? worth(quality.lo(), squad) : -1;
        double whi = quality.seen() ? worth(quality.hi(), squad) : 1;
        int best = best(gravity - wc);
        // the chosen answer's rating: its worth over the band of severities his doubt allows
        double sLo = gravity - whi;
        double sHi = gravity - wlo;
        double vc = value(best, gravity - wc);
        double va = value(best, sLo);
        double vb = value(best, sHi);
        double lo = Math.min(va, Math.min(vb, vc));
        double hi = Math.max(va, Math.max(vb, vc));
        if (IDEAL[best] >= sLo && IDEAL[best] <= sHi) {
            hi = 0;
        }
        PerceptionStars.Rating score = PerceptionStars.onScale(
                Perception.seen((float) lo, (float) hi, (float) Math.max(lo, Math.min(hi, vc))), VALUE_CUTS);
        String name = p != null ? TeamSheets.nameOf(p) : "";
        String why = quality.seen()
                ? WhyLine.of("inbox_deleg_why_discipline", name,
                        WhyLine.rated(Perception.bandKey(quality), PerceptionStars.of(quality)),
                        WhyLine.word(gravityKey(gravity)))
                : WhyLine.of("inbox_deleg_why_discipline_unseen", name, WhyLine.word(gravityKey(gravity)));
        return new InboxDelegate.Choice(OPTIONS[best], score, "inbox_deleg_choice_" + OPTIONS[best], why);
    }

    /** DEL-01c: the three answers, each rated over the severities his doubt about the man allows */
    @Override
    public java.util.List<InboxDelegate.Weighed> weigh(SaveGame game, Club club, Observer delegate, Message letter,
            RandomSource root, InboxDelegate.Choice choice) {
        java.util.List<InboxDelegate.Weighed> out = new java.util.ArrayList<>();
        DisciplineCase c = DisciplineCases.ofLetter(game, letter);
        Player p = c != null ? DisciplineCases.playerOf(game, c) : null;
        Range quality = p == null ? Perception.UNSEEN
                : DelegateEyes.manQuality(game, club, delegate, p, root, ClubJudges.of(game, club, root),
                        (float) w("ownMinutes", Perception.HEARD_MINUTES));
        double gravity = c != null ? gravity(game, c) : 0;
        double squad = DelegateEyes.squadMean(club);
        double wc = quality.seen() ? worth(quality.centre(), squad) : 0;
        double wlo = quality.seen() ? worth(quality.lo(), squad) : -1;
        double whi = quality.seen() ? worth(quality.hi(), squad) : 1;
        for (int i = 0; i < OPTIONS.length; i++) {
            out.add(new InboxDelegate.Weighed(WhyLine.of("inbox_deleg_choice_" + OPTIONS[i]),
                    rating(i, gravity, wc, wlo, whi),
                    choice != null && OPTIONS[i].equals(choice.optionId())));
        }
        return out;
    }

    /** @return option {@code i}'s worth over the band of severities a doubt {@code wlo..whi} on his worth allows */
    static PerceptionStars.Rating rating(int i, double gravity, double wc, double wlo, double whi) {
        double sLo = gravity - whi;
        double sHi = gravity - wlo;
        double vc = value(i, gravity - wc);
        double va = value(i, sLo);
        double vb = value(i, sHi);
        double lo = Math.min(va, Math.min(vb, vc));
        double hi = Math.max(va, Math.max(vb, vc));
        if (IDEAL[i] >= sLo && IDEAL[i] <= sHi) {
            hi = 0;
        }
        return PerceptionStars.onScale(
                Perception.seen((float) lo, (float) hi, (float) Math.max(lo, Math.min(hi, vc))), VALUE_CUTS);
    }

    @Override
    public void apply(SaveGame game, Club club, Message letter, InboxDelegate.Choice choice, RandomSource root,
            MessageManager messages) {
        DisciplineCase c = DisciplineCases.ofLetter(game, letter);
        if (c == null || choice == null) {
            return;
        }
        DisciplineCases.answer(game, c, answerOf(choice.optionId()), game.getGameDate(), messages);
    }

    @Override
    public Long ownerClubId(SaveGame game, Message letter) {
        DisciplineCase c = DisciplineCases.ofLetter(game, letter);
        return c != null ? c.getClubId() : null;
    }

    // ------------------------------------------------------------------------------------------- the scale

    /** @return the engine answer of an option id */
    static DisciplineCases.Answer answerOf(String option) {
        if (InboxDelegate.OPT_FINE.equals(option)) {
            return DisciplineCases.Answer.FINE;
        }
        if (InboxDelegate.OPT_LEAVE_OUT.equals(option)) {
            return DisciplineCases.Answer.LEAVE_OUT;
        }
        return DisciplineCases.Answer.ACCEPT;
    }

    /** @return the gravity of a case: its kind, a repeat, an FA commission pending on the man (DIS-02) */
    static double gravity(SaveGame game, DisciplineCase c) {
        double g = switch (c.getKind() == null ? DisciplineCases.ABSENCE : c.getKind()) {
            case DisciplineCases.DRINK -> w("drink", 1.4);
            case DisciplineCases.LATE_TRAIN -> w("lateTrain", 0.5);
            default -> w("absence", 1.0);
        };
        if (c.isRepeat()) {
            g += w("repeat", 1.0);
        }
        if (faPending(game, c.getPlayerId())) {
            g += w("faPending", 0.5);
        }
        return g;
    }

    /** @return true when an FA commission (DIS-02) has still to hear a complaint against this man */
    static boolean faPending(SaveGame game, Long playerId) {
        if (game == null || playerId == null) {
            return false;
        }
        for (FaCase f : game.getFaCases()) {
            if (f != null && !f.isHeard() && playerId.equals(f.getPlayerId())) {
                return true;
            }
        }
        return false;
    }

    /** @return a man's worth to the side in [-1, 1]: his quality against the squad's mean, by {@code worthScale} */
    static double worth(double quality, double squadMean) {
        double scale = Math.max(0.1, w("worthScale", 2.5));
        return Math.max(-1, Math.min(1, (quality - squadMean) / scale));
    }

    /** @return the index of the option that best suits a severity (ties to the lenient one) */
    static int best(double severity) {
        int best = 0;
        for (int i = 1; i < OPTIONS.length; i++) {
            if (value(i, severity) > value(best, severity)) {
                best = i;
            }
        }
        return best;
    }

    /** @return how well option {@code i} suits a severity: 0 exactly, less the further off */
    static double value(int i, double severity) {
        return -Math.abs(severity - IDEAL[i]);
    }

    /** @return the true best answer for a case (the game's own reading, exact worth): for tests and comparisons */
    static String truthBest(SaveGame game, Club club, DisciplineCase c) {
        Player p = DisciplineCases.playerOf(game, c);
        double wTrue = p == null ? 0 : worth(DelegateEyes.trueQuality(p), DelegateEyes.squadMean(club));
        return OPTIONS[best(gravity(game, c) - wTrue)];
    }

    /** @return the true worth to the club of answering a case with {@code option} (0 = the fitting answer) */
    static double truthValue(SaveGame game, Club club, DisciplineCase c, String option) {
        Player p = DisciplineCases.playerOf(game, c);
        double wTrue = p == null ? 0 : worth(DelegateEyes.trueQuality(p), DelegateEyes.squadMean(club));
        for (int i = 0; i < OPTIONS.length; i++) {
            if (OPTIONS[i].equals(option)) {
                return value(i, gravity(game, c) - wTrue);
            }
        }
        return Double.NEGATIVE_INFINITY;
    }

    private static String gravityKey(double gravity) {
        return gravity >= GRAVE ? "inbox_deleg_gravity_grave"
                : gravity >= SERIOUS ? "inbox_deleg_gravity_serious" : "inbox_deleg_gravity_light";
    }

    private static double w(String name, double def) {
        return DelegationCatalog.weight(RULE, name, def);
    }
}
