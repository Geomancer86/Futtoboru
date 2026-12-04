package com.rndmodgames.futtoboru.engine.inbox;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.UnrestRequest;
import com.rndmodgames.futtoboru.engine.contracts.MidSeasonRelease;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.morale.UnrestRequests;
import com.rndmodgames.futtoboru.engine.morale.UnrestRequests.Answer;
import com.rndmodgames.futtoboru.engine.morale.Words;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.BetterTerms;
import com.rndmodgames.futtoboru.engine.recruitment.ClubJudges;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.engine.recruitment.OpenToOffers;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Range;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * DEL-01b (docs/design/INBOX_DELEGATION.md §5 "Unrest", a man's own): an unhappy man's letter of MOR-02 ("release me"
 * or "I will go home", with his reason) answered by a committee man or the trainer: <b>Mend his complaint</b> (better
 * terms for a wage or a broken promise, a promised place for a man left out), <b>Refuse</b>, <b>List him open to
 * offers</b> or <b>Release him</b>. The delegate weighs the man's worth to the side as <b>he</b> sees him
 * ({@link DelegateEyes#manQuality}, against the squad): a valuable man is kept and his complaint mended, a poor one let
 * go; a poor judge who misreads the man keeps the wrong one or lets a good one go. Only the answers that can be carried
 * out today are weighed (the committee's vote forecast for terms, a squad above eleven for a release). Each is rated in
 * words + stars from his view; the answer goes through {@link UnrestRequests#answer}, the call of the letter's buttons,
 * and an answer that cannot be done falls to the next best, at last a refusal (always possible), as
 * {@link UnrestRequests#settle} does.
 *
 * <p>The scale: worth {@code w} in [-1, 1] (a man {@code worthScale} attribute points over the squad's mean counts 1);
 * each answer suits one worth ({@code inbox/delegation.json} {@code player-unrest}: mend +0.5, refuse 0, list -0.5,
 * release -1) and is worth {@code -|w - ideal|}; refusing a man who said he would go home costs
 * {@code homeRefusePenalty} more (he goes). AI clubs get no letter: {@link UnrestRequests#settle} answers their men at
 * once by his reason (D31), so this scorer serves the player's desk.
 */
final class UnrestScorer implements InboxDelegate.OptionScorer {

    static final String RULE = "player-unrest";
    /** the options in tie order (the kindest first) */
    static final String[] OPTIONS = { InboxDelegate.OPT_MEND, InboxDelegate.OPT_REFUSE, InboxDelegate.OPT_LIST,
            InboxDelegate.OPT_RELEASE };
    /** the four cuts of an option's worth (0 = fits exactly) into five words + stars */
    static final double[] VALUE_CUTS = { -1.2, -0.8, -0.45, -0.2 };

    @Override
    public boolean handles(SaveGame game, Message letter) {
        return game != null && letter != null && UnrestRequests.MSG_REQUEST.equals(letter.getMessageType())
                && UnrestRequests.ofLetter(game, letter) != null;
    }

    @Override
    public InboxDelegate.Choice choose(SaveGame game, Club club, Observer delegate, Message letter, RandomSource root) {
        UnrestRequest r = UnrestRequests.ofLetter(game, letter);
        Player p = r != null ? UnrestRequests.playerOf(game, r) : null;
        Range quality = p == null ? Perception.UNSEEN
                : DelegateEyes.manQuality(game, club, delegate, p, root, ClubJudges.of(game, club, root),
                        (float) w("ownMinutes", Perception.HEARD_MINUTES));
        double squad = DelegateEyes.squadMean(club);
        double wc = quality.seen() ? worth(quality.centre(), squad) : 0;
        double wlo = quality.seen() ? worth(quality.lo(), squad) : -1;
        double whi = quality.seen() ? worth(quality.hi(), squad) : 1;
        boolean home = r != null && UnrestRequest.HOME.equals(r.getKind());
        List<String> ranked = ranked(game, club, r, p, wc, home);
        String best = ranked.isEmpty() ? InboxDelegate.OPT_REFUSE : ranked.get(0);
        double vc = value(best, wc, home);
        double va = value(best, wlo, home);
        double vb = value(best, whi, home);
        double lo = Math.min(va, Math.min(vb, vc));
        double hi = Math.max(va, Math.max(vb, vc));
        double ideal = ideal(best);
        if (ideal >= wlo && ideal <= whi) {
            hi = Math.max(hi, value(best, ideal, home));
        }
        PerceptionStars.Rating score = PerceptionStars.onScale(
                Perception.seen((float) lo, (float) hi, (float) Math.max(lo, Math.min(hi, vc))), VALUE_CUTS);
        String name = p != null ? TeamSheets.nameOf(p) : "";
        String reason = WhyLine.word(reasonKey(r != null ? r.getReason() : null));
        String why = quality.seen()
                ? WhyLine.of("inbox_deleg_why_unrest", name,
                        WhyLine.rated(Perception.bandKey(quality), PerceptionStars.of(quality)), reason)
                : WhyLine.of("inbox_deleg_why_unrest_unseen", name, reason);
        return new InboxDelegate.Choice(best, score, choiceKey(best, r), why);
    }

    /** DEL-01c: the answers that can be done today, each rated over his doubt about the man's worth */
    @Override
    public List<InboxDelegate.Weighed> weigh(SaveGame game, Club club, Observer delegate, Message letter,
            RandomSource root, InboxDelegate.Choice choice) {
        List<InboxDelegate.Weighed> out = new ArrayList<>();
        UnrestRequest r = UnrestRequests.ofLetter(game, letter);
        Player p = r != null ? UnrestRequests.playerOf(game, r) : null;
        Range quality = p == null ? Perception.UNSEEN
                : DelegateEyes.manQuality(game, club, delegate, p, root, ClubJudges.of(game, club, root),
                        (float) w("ownMinutes", Perception.HEARD_MINUTES));
        double squad = DelegateEyes.squadMean(club);
        double wc = quality.seen() ? worth(quality.centre(), squad) : 0;
        double wlo = quality.seen() ? worth(quality.lo(), squad) : -1;
        double whi = quality.seen() ? worth(quality.hi(), squad) : 1;
        boolean home = r != null && UnrestRequest.HOME.equals(r.getKind());
        for (String o : ranked(game, club, r, p, wc, home)) {
            out.add(new InboxDelegate.Weighed(WhyLine.of(choiceKey(o, r)), rating(o, wc, wlo, whi, home),
                    choice != null && o.equals(choice.optionId())));
        }
        return out;
    }

    /** @return an option's worth over the band of worths {@code wlo..whi} his doubt about the man allows */
    static PerceptionStars.Rating rating(String option, double wc, double wlo, double whi, boolean home) {
        double vc = value(option, wc, home);
        double va = value(option, wlo, home);
        double vb = value(option, whi, home);
        double lo = Math.min(va, Math.min(vb, vc));
        double hi = Math.max(va, Math.max(vb, vc));
        double ideal = ideal(option);
        if (ideal >= wlo && ideal <= whi) {
            hi = Math.max(hi, value(option, ideal, home));
        }
        return PerceptionStars.onScale(
                Perception.seen((float) lo, (float) hi, (float) Math.max(lo, Math.min(hi, vc))), VALUE_CUTS);
    }

    @Override
    public void apply(SaveGame game, Club club, Message letter, InboxDelegate.Choice choice, RandomSource root,
            MessageManager messages) {
        UnrestRequest r = UnrestRequests.ofLetter(game, letter);
        if (r == null || choice == null || !r.isOpen()) {
            return;
        }
        LocalDateTime now = game.getGameDate();
        Player p = UnrestRequests.playerOf(game, r);
        double wc = ideal(choice.optionId()); // his pick ranks first, the rest by their distance from it
        // his pick first, then the others in his order; a refusal always closes the request
        List<String> order = new ArrayList<>();
        order.add(choice.optionId());
        for (String o : ranked(game, club, r, p, wc, UnrestRequest.HOME.equals(r.getKind()))) {
            if (!order.contains(o)) {
                order.add(o);
            }
        }
        for (String o : order) {
            if (UnrestRequests.answer(game, r, answerOf(o, r), now, messages) == null) {
                return;
            }
        }
        UnrestRequests.answer(game, r, Answer.REFUSE, now, messages);
    }

    @Override
    public Long ownerClubId(SaveGame game, Message letter) {
        UnrestRequest r = UnrestRequests.ofLetter(game, letter);
        return r != null ? r.getClubId() : null;
    }

    // ------------------------------------------------------------------------------------------- the scale

    /** @return the feasible options, best first by the worth {@code w}, ties in {@link #OPTIONS} order */
    static List<String> ranked(SaveGame game, Club club, UnrestRequest r, Player p, double w, boolean home) {
        List<String> out = new ArrayList<>();
        for (String o : OPTIONS) {
            if (r == null || p == null || feasible(game, club, r, p, o)) {
                out.add(o);
            }
        }
        out.sort((a, b) -> Double.compare(value(b, w, home), value(a, w, home)));
        return out;
    }

    /** @return true when the answer can be carried out today (a refusal always can) */
    static boolean feasible(SaveGame game, Club club, UnrestRequest r, Player p, String option) {
        LocalDateTime now = game.getGameDate();
        LocalDate day = now != null ? now.toLocalDate() : null;
        switch (option) {
            case InboxDelegate.OPT_MEND -> {
                if (mendsByPromise(r)) {
                    return Words.whyNotPromise(game, club, p, now) == null;
                }
                return BetterTerms.whyNot(game, club, p, day) == null && BetterTerms.forecast(game, club, p).approved();
            }
            case InboxDelegate.OPT_LIST -> {
                return OpenToOffers.whyNot(club, p) == null && !OpenToOffers.isOpen(club, p);
            }
            case InboxDelegate.OPT_RELEASE -> {
                return MidSeasonRelease.whyNot(club, p) == null;
            }
            default -> {
                return true;
            }
        }
    }

    /** @return true when his complaint is mended by a promised place (left out) rather than by better terms */
    static boolean mendsByPromise(UnrestRequest r) {
        return r != null && UnrestRequests.LEFT_OUT.equals(r.getReason());
    }

    /** @return the engine answer of an option for this request */
    static Answer answerOf(String option, UnrestRequest r) {
        if (InboxDelegate.OPT_MEND.equals(option)) {
            return mendsByPromise(r) ? Answer.PROMISE : Answer.TERMS;
        }
        if (InboxDelegate.OPT_LIST.equals(option)) {
            return Answer.LIST;
        }
        if (InboxDelegate.OPT_RELEASE.equals(option)) {
            return Answer.RELEASE;
        }
        return Answer.REFUSE;
    }

    /** @return the worth each option suits (placeholder weights, D30) */
    static double ideal(String option) {
        return switch (option) {
            case InboxDelegate.OPT_MEND -> w("mendIdeal", 0.5);
            case InboxDelegate.OPT_LIST -> w("listIdeal", -0.5);
            case InboxDelegate.OPT_RELEASE -> w("releaseIdeal", -1.0);
            default -> w("refuseIdeal", 0.0);
        };
    }

    /** @return how well an option suits a man of worth {@code w}: 0 exactly, less the further off */
    static double value(String option, double w, boolean home) {
        double v = -Math.abs(w - ideal(option));
        if (home && InboxDelegate.OPT_REFUSE.equals(option)) {
            v -= w("homeRefusePenalty", 0.5); // refused, he goes home and is lost to the side for a fortnight
        }
        return v;
    }

    /** @return a man's worth to the side in [-1, 1]: his quality against the squad's mean, by {@code worthScale} */
    static double worth(double quality, double squadMean) {
        double scale = Math.max(0.1, w("worthScale", 2.5));
        return Math.max(-1, Math.min(1, (quality - squadMean) / scale));
    }

    /** @return the true best feasible answer (the game's own reading, exact worth): for tests and comparisons */
    static String truthBest(SaveGame game, Club club, UnrestRequest r) {
        Player p = UnrestRequests.playerOf(game, r);
        double wTrue = p == null ? 0 : worth(DelegateEyes.trueQuality(p), DelegateEyes.squadMean(club));
        List<String> ranked = ranked(game, club, r, p, wTrue, UnrestRequest.HOME.equals(r.getKind()));
        return ranked.isEmpty() ? InboxDelegate.OPT_REFUSE : ranked.get(0);
    }

    /** @return the true worth to the club of answering with {@code option} (0 = the fitting answer) */
    static double truthValue(SaveGame game, Club club, UnrestRequest r, String option) {
        Player p = UnrestRequests.playerOf(game, r);
        double wTrue = p == null ? 0 : worth(DelegateEyes.trueQuality(p), DelegateEyes.squadMean(club));
        return value(option, wTrue, UnrestRequest.HOME.equals(r.getKind()));
    }

    private static String choiceKey(String option, UnrestRequest r) {
        if (InboxDelegate.OPT_MEND.equals(option)) {
            return mendsByPromise(r) ? "inbox_deleg_choice_unrest_promise" : "inbox_deleg_choice_unrest_terms";
        }
        return "inbox_deleg_choice_unrest_" + option;
    }

    private static String reasonKey(String reason) {
        return switch (reason == null ? UnrestRequests.GENERAL : reason) {
            case UnrestRequests.WAGE -> "inbox_deleg_unrest_wage";
            case UnrestRequests.LEFT_OUT -> "inbox_deleg_unrest_left_out";
            case UnrestRequests.BROKEN_PROMISE -> "inbox_deleg_unrest_broken_promise";
            case UnrestRequests.RESULTS -> "inbox_deleg_unrest_results";
            default -> "inbox_deleg_unrest_general";
        };
    }

    private static double w(String name, double def) {
        return DelegationCatalog.weight(RULE, name, def);
    }
}
