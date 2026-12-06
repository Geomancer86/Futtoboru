package com.rndmodgames.futtoboru.engine.inbox;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeMotion;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.PressBook;
import com.rndmodgames.futtoboru.engine.committee.TabledMotions;
import com.rndmodgames.futtoboru.engine.era.Committee;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.PressLetters;
import com.rndmodgames.futtoboru.engine.messages.PressRelations;
import com.rndmodgames.futtoboru.engine.messages.PressRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * QOL-DESK: the three letters that ask the secretary where he stands, answered by a committee man by the desk's rule,
 * the same rule the holiday desk ({@code CommitteeDesk}) follows:
 * <ul>
 * <li>the committee's tabled motion ({@link TabledMotions}): he sides with the room ({@link TabledMotions#aiStance});
 * each stance is rated by the confidence it would bring on the members' votes as they stand;</li>
 * <li>the reporter's letter ({@link PressLetters}): he refuses comment ({@link PressLetters#refuseComment}); each
 * answer is rated by how the paper stands with the club, an answer this week will not allow unrated;</li>
 * <li>the League committee's question ({@link Committee}): he gives the middle answer ({@link Committee#middle}); each
 * answer is rated by the sum of what it moves.</li>
 * </ul>
 * No draw; the answer lands by the very call of the letter's buttons. Only the player's club gets these letters as
 * letters (AI clubs answer motions and reporters at once), so this scorer serves his desk.
 */
final class DeskAnswerScorer implements InboxDelegate.OptionScorer {

    static final String RULE_MOTION = "tabled-motion";
    static final String RULE_REPORTER = "press-reporter";
    static final String RULE_QUESTION = "committee-question";

    /** confidence moves (-3..+2) into five words + stars */
    static final double[] CONFIDENCE_CUTS = { -2.5, -1.5, 0.5, 1.5 };
    /** the sum of a committee answer's moves into five words + stars */
    static final double[] MOVES_CUTS = { -6, -2, 2, 6 };

    static final TabledMotions.Stance[] STANCES = { TabledMotions.Stance.SUPPORT, TabledMotions.Stance.OPPOSE,
            TabledMotions.Stance.AMEND };

    @Override
    public boolean handles(SaveGame game, Message letter) {
        return TabledMotions.ofLetter(game, letter) != null || PressLetters.ofLetter(game, letter) != null
                || Committee.ofLetter(game, letter) != null;
    }

    @Override
    public InboxDelegate.Choice choose(SaveGame game, Club club, Observer delegate, Message letter, RandomSource root) {
        if (TabledMotions.ofLetter(game, letter) != null) {
            CommitteeMotion m = openMotion(game, letter);
            if (m == null) {
                return none("motion_support");
            }
            TabledMotions.Stance s = TabledMotions.aiStance(TabledMotions.ofLetter(game, letter), m.getKind());
            String opt = "motion_" + s.name().toLowerCase(Locale.ROOT);
            return new InboxDelegate.Choice(opt, motionRating(game, letter, m, s), choiceKey(opt),
                    WhyLine.of("inbox_deleg_why_motion",
                            WhyLine.word(TabledMotions.forecast(TabledMotions.ofLetter(game, letter), m.getKind()))));
        }
        if (PressLetters.ofLetter(game, letter) != null) {
            Club of = PressLetters.ofLetter(game, letter);
            String opt = "press_" + PressRelations.NO_COMMENT;
            int relation = relationOf(of);
            return new InboxDelegate.Choice(opt, PressRelations.relationStars(relation), choiceKey(opt),
                    WhyLine.of("inbox_deleg_why_press",
                            WhyLine.rated(PressRelations.relationKey(relation), PressRelations.relationStars(relation))));
        }
        Committee.Asked asked = Committee.ofLetter(game, letter);
        Committee.Option mid = asked != null ? Committee.middle(asked.question()) : null;
        if (mid == null) {
            return none("committee_middle");
        }
        return new InboxDelegate.Choice("committee_" + mid.id(), movesRating(mid), mid.labelKey(asked.question().id()),
                WhyLine.of("inbox_deleg_why_committee", Committee.movesText(mid)));
    }

    @Override
    public List<InboxDelegate.Weighed> weigh(SaveGame game, Club club, Observer delegate, Message letter,
            RandomSource root, InboxDelegate.Choice choice) {
        List<InboxDelegate.Weighed> out = new ArrayList<>();
        String chosen = choice != null ? choice.optionId() : null;
        if (TabledMotions.ofLetter(game, letter) != null) {
            CommitteeMotion m = openMotion(game, letter);
            if (m == null) {
                return out;
            }
            for (TabledMotions.Stance s : STANCES) {
                String opt = "motion_" + s.name().toLowerCase(Locale.ROOT);
                out.add(new InboxDelegate.Weighed(WhyLine.of(choiceKey(opt)), motionRating(game, letter, m, s),
                        opt.equals(chosen)));
            }
            return out;
        }
        if (PressLetters.ofLetter(game, letter) != null) {
            Club of = PressLetters.ofLetter(game, letter);
            PerceptionStars.Rating stars = PressRelations.relationStars(relationOf(of));
            for (String statement : PressLetters.ANSWERS) {
                String opt = "press_" + statement;
                boolean may = PressLetters.whyNot(of, statement, game.getGameDate(), PressRules.current()) == null;
                out.add(new InboxDelegate.Weighed(WhyLine.of(choiceKey(opt)), may ? stars : PerceptionStars.NONE,
                        opt.equals(chosen)));
            }
            return out;
        }
        Committee.Asked asked = Committee.ofLetter(game, letter);
        if (asked == null) {
            return out;
        }
        for (Committee.Option o : asked.question().options()) {
            out.add(new InboxDelegate.Weighed(WhyLine.of(o.labelKey(asked.question().id())), movesRating(o),
                    ("committee_" + o.id()).equals(chosen)));
        }
        return out;
    }

    @Override
    public void apply(SaveGame game, Club club, Message letter, InboxDelegate.Choice choice, RandomSource root,
            MessageManager messages) {
        if (choice == null) {
            return;
        }
        String opt = choice.optionId();
        Club motionClub = TabledMotions.ofLetter(game, letter);
        if (motionClub != null) {
            if (openMotion(game, letter) != null) {
                TabledMotions.resolve(game, motionClub, stanceOf(opt), game.getGameDate(), messages);
            }
            return;
        }
        Club pressClub = PressLetters.ofLetter(game, letter);
        if (pressClub != null) {
            PressLetters.refuseComment(game, pressClub, game.getGameDate(), PressRules.current(),
                    PressRules.currentPress());
            return;
        }
        Committee.Asked asked = Committee.ofLetter(game, letter);
        if (asked != null && opt.startsWith("committee_")) {
            Committee.answer(game, asked.season(), asked.question().id(), opt.substring("committee_".length()));
        }
    }

    @Override
    public Long ownerClubId(SaveGame game, Message letter) {
        Club c = TabledMotions.ofLetter(game, letter);
        if (c == null) {
            c = PressLetters.ofLetter(game, letter);
        }
        if (c == null && Committee.ofLetter(game, letter) != null) {
            c = game.getCurrentClub(); // the League question sits on the player's own desk
        }
        return c != null ? c.getId() : null;
    }

    // ------------------------------------------------------------------------------------------------ helpers

    /** @return the bundle key of an option ({@code inbox_deleg_choice_<option>}) */
    static String choiceKey(String option) {
        return "inbox_deleg_choice_" + option;
    }

    private static InboxDelegate.Choice none(String option) {
        return new InboxDelegate.Choice(option, PerceptionStars.NONE, choiceKey(option));
    }

    /** @return the motion this letter asks about while it is still open, else null */
    private static CommitteeMotion openMotion(SaveGame game, Message letter) {
        if (TabledMotions.answered(game, letter)) {
            return null;
        }
        return TabledMotions.ofLetter(game, letter).getCommittee().getTabledOpen();
    }

    private static PerceptionStars.Rating motionRating(SaveGame game, Message letter, CommitteeMotion m,
            TabledMotions.Stance s) {
        return PerceptionStars.onScale(TabledMotions.expectedMove(TabledMotions.ofLetter(game, letter), m.getKind(), s),
                CONFIDENCE_CUTS);
    }

    private static PerceptionStars.Rating movesRating(Committee.Option o) {
        int sum = 0;
        for (int v : o.moves()) {
            sum += v;
        }
        return PerceptionStars.onScale(sum, MOVES_CUTS);
    }

    private static int relationOf(Club club) {
        PressBook book = club != null && club.getCommittee() != null ? club.getCommittee().getPress() : null;
        return PressRelations.relation(club, book != null ? book.getReporterPaperId() : null);
    }

    static TabledMotions.Stance stanceOf(String option) {
        for (TabledMotions.Stance s : STANCES) {
            if (("motion_" + s.name().toLowerCase(Locale.ROOT)).equals(option)) {
                return s;
            }
        }
        return TabledMotions.Stance.SUPPORT;
    }
}
