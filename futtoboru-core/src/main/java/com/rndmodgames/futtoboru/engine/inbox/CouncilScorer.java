package com.rndmodgames.futtoboru.engine.inbox;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.era.Committee;
import com.rndmodgames.futtoboru.engine.era.Council;
import com.rndmodgames.futtoboru.engine.era.Seat;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * GB-3: an FA council question answered by a committee man of the secretary's club, the way the desk's other letters
 * are delegated (DEL-01). He weighs each answer by what it moves on the five judged values (their sum, Standing
 * counted like the rest), rates it in words + stars with a committee man's doubt ({@link #SPREAD}), takes the best
 * (ties to the first, the most cautious) and applies it through {@link Seat#answer}, the very call of the letter's
 * buttons. The council letters reach the player's desk only (AI secretaries' council work is the election, D31), so
 * the owner is the player's club. Placeholder scale (D30). No draws.
 */
final class CouncilScorer implements InboxDelegate.OptionScorer {

    /** the four cuts of an answer's summed moves into five words + stars (placeholder, D30) */
    static final double[] CUTS = { -4.0, 0.0, 3.0, 6.0 };
    /** a committee man's doubt, in attribute points either side (placeholder, D30) */
    static final double SPREAD = 1.0;

    private static Seat seat() {
        return Council.FA;
    }

    @Override
    public boolean handles(SaveGame game, Message letter) {
        return seat().ofLetter(game, letter) != null;
    }

    static int total(Committee.Option o) {
        int t = 0;
        for (int m : o.moves()) {
            t += m;
        }
        return t;
    }

    @Override
    public InboxDelegate.Choice choose(SaveGame game, Club club, Observer delegate, Message letter, RandomSource root) {
        Committee.Asked asked = seat().ofLetter(game, letter);
        if (asked == null) {
            return null;
        }
        Committee.Option best = null;
        for (Committee.Option o : asked.question().options()) {
            if (best == null || total(o) > total(best)) {
                best = o;
            }
        }
        PerceptionStars.Rating score = PerceptionStars.around(total(best), CUTS, SPREAD);
        String key = seat().labelKey(asked.question().id(), best);
        return new InboxDelegate.Choice(best.id(), score, key,
                WhyLine.of("council_deleg_why", WhyLine.rated(key, score)));
    }

    @Override
    public List<InboxDelegate.Weighed> weigh(SaveGame game, Club club, Observer delegate, Message letter,
            RandomSource root, InboxDelegate.Choice choice) {
        List<InboxDelegate.Weighed> out = new ArrayList<>();
        Committee.Asked asked = seat().ofLetter(game, letter);
        if (asked == null) {
            return out;
        }
        for (Committee.Option o : asked.question().options()) {
            out.add(new InboxDelegate.Weighed(WhyLine.of(seat().labelKey(asked.question().id(), o)),
                    PerceptionStars.around(total(o), CUTS, SPREAD),
                    choice != null && o.id().equals(choice.optionId())));
        }
        return out;
    }

    @Override
    public void apply(SaveGame game, Club club, Message letter, InboxDelegate.Choice choice, RandomSource root,
            MessageManager messages) {
        Committee.Asked asked = seat().ofLetter(game, letter);
        if (asked != null && choice != null) {
            seat().answer(game, asked.season(), asked.question().id(), choice.optionId());
        }
    }

    @Override
    public Long ownerClubId(SaveGame game, Message letter) {
        Club mine = game == null ? null : game.getCurrentClub();
        return mine != null ? mine.getId() : null;
    }
}
