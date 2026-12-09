package com.rndmodgames.futtoboru.engine.inbox;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.fans.SupportersPetitions;
import com.rndmodgames.futtoboru.engine.fans.SupportersPetitions.Answer;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.ClubJudges;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Range;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * DEL-01a (docs/design/INBOX_DELEGATION.md §5 "Unrest", the supporters' side): a supporters' petition answered by a
 * committee man: <b>Receive their deputation / Promise to strengthen the side / Stand by the men</b>. What each answer
 * earns hangs on how good the eleven truly is against the League ({@link SupportersPetitions#gain}); the delegate reads
 * the eleven through <b>his own</b> eyes ({@link DelegateEyes#sideStrength}), so a poor judge may promise new men to a
 * good side, or stand by a poor one. Each option is rated in words + stars from his view; the answer goes through
 * {@link SupportersPetitions#answer}, the very call of the letter's buttons. AI clubs get no petition letters (their
 * petitions are answered at once by {@link SupportersPetitions#advise}), so this scorer serves the player's desk.
 */
final class PetitionScorer implements InboxDelegate.OptionScorer {

    static final String RULE = SupportersPetitions.RULE;
    /** the options in tie order (hearing them first, the safest) */
    static final String[] OPTIONS = { InboxDelegate.OPT_HEAR, InboxDelegate.OPT_PROMISE, InboxDelegate.OPT_STAND };
    static final Answer[] ANSWERS = { Answer.HEAR, Answer.PROMISE, Answer.STAND };
    /** the four cuts of the mood an answer earns into five words + stars */
    static final double[] GAIN_CUTS = { -3.0, 0.0, 3.0, 6.0 };
    /** the four cuts of the eleven's standing against the League into five words (the "why" line) */
    static final double[] STANDING_CUTS = { -0.6, -0.2, 0.2, 0.6 };

    @Override
    public boolean handles(SaveGame game, Message letter) {
        return SupportersPetitions.ofLetter(game, letter) != null;
    }

    @Override
    public InboxDelegate.Choice choose(SaveGame game, Club club, Observer delegate, Message letter, RandomSource root) {
        Range side = DelegateEyes.sideStrength(game, club, delegate, root, ClubJudges.of(game, club, root),
                (float) DelegationCatalog.weight(RULE, "ownMinutes", Perception.HEARD_MINUTES));
        double league = DelegateEyes.leagueStrength(game);
        double sc = side.seen() ? SupportersPetitions.standing(side.centre(), league) : 0;
        double slo = side.seen() ? SupportersPetitions.standing(side.lo(), league) : -1;
        double shi = side.seen() ? SupportersPetitions.standing(side.hi(), league) : 1;
        int best = 0;
        for (int i = 1; i < ANSWERS.length; i++) {
            if (SupportersPetitions.gain(ANSWERS[i], sc) > SupportersPetitions.gain(ANSWERS[best], sc)) {
                best = i;
            }
        }
        // each answer's gain is straight in the standing: its band is the gains at the ends of his doubt
        double gc = SupportersPetitions.gain(ANSWERS[best], sc);
        double ga = SupportersPetitions.gain(ANSWERS[best], slo);
        double gb = SupportersPetitions.gain(ANSWERS[best], shi);
        double lo = Math.min(ga, Math.min(gb, gc));
        double hi = Math.max(ga, Math.max(gb, gc));
        PerceptionStars.Rating score = PerceptionStars.onScale(Perception.seen((float) lo, (float) hi, (float) gc),
                GAIN_CUTS);
        PerceptionStars.Rating standing = PerceptionStars.onScale(
                Perception.seen((float) slo, (float) shi, (float) sc), STANDING_CUTS);
        String why = WhyLine.of("inbox_deleg_why_petition",
                WhyLine.rated("inbox_deleg_side_" + PerceptionStars.band(sc, STANDING_CUTS), standing));
        return new InboxDelegate.Choice(OPTIONS[best], score, "inbox_deleg_choice_" + OPTIONS[best], why);
    }

    /** DEL-01c: the three answers, each rated by the mood it would earn over his doubt about the eleven */
    @Override
    public java.util.List<InboxDelegate.Weighed> weigh(SaveGame game, Club club, Observer delegate, Message letter,
            RandomSource root, InboxDelegate.Choice choice) {
        java.util.List<InboxDelegate.Weighed> out = new java.util.ArrayList<>();
        Range side = DelegateEyes.sideStrength(game, club, delegate, root, ClubJudges.of(game, club, root),
                (float) DelegationCatalog.weight(RULE, "ownMinutes", Perception.HEARD_MINUTES));
        double league = DelegateEyes.leagueStrength(game);
        double sc = side.seen() ? SupportersPetitions.standing(side.centre(), league) : 0;
        double slo = side.seen() ? SupportersPetitions.standing(side.lo(), league) : -1;
        double shi = side.seen() ? SupportersPetitions.standing(side.hi(), league) : 1;
        for (int i = 0; i < ANSWERS.length; i++) {
            double gc = SupportersPetitions.gain(ANSWERS[i], sc);
            double ga = SupportersPetitions.gain(ANSWERS[i], slo);
            double gb = SupportersPetitions.gain(ANSWERS[i], shi);
            PerceptionStars.Rating r = PerceptionStars.onScale(Perception.seen((float) Math.min(ga, Math.min(gb, gc)),
                    (float) Math.max(ga, Math.max(gb, gc)), (float) gc), GAIN_CUTS);
            out.add(new InboxDelegate.Weighed(WhyLine.of("inbox_deleg_choice_" + OPTIONS[i]), r,
                    choice != null && OPTIONS[i].equals(choice.optionId())));
        }
        return out;
    }

    @Override
    public void apply(SaveGame game, Club club, Message letter, InboxDelegate.Choice choice, RandomSource root,
            MessageManager messages) {
        Club target = SupportersPetitions.ofLetter(game, letter);
        if (target == null || choice == null) {
            return;
        }
        SupportersPetitions.answer(game, target, answerOf(choice.optionId()), game.getGameDate(), messages);
    }

    @Override
    public Long ownerClubId(SaveGame game, Message letter) {
        Club target = SupportersPetitions.ofLetter(game, letter);
        return target != null ? target.getId() : null;
    }

    /** @return the engine answer of an option id */
    static Answer answerOf(String option) {
        for (int i = 0; i < OPTIONS.length; i++) {
            if (OPTIONS[i].equals(option)) {
                return ANSWERS[i];
            }
        }
        return Answer.HEAR;
    }
}
