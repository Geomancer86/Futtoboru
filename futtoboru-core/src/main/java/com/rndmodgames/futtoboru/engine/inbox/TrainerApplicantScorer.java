package com.rndmodgames.futtoboru.engine.inbox;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.TrainerSearch;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Range;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * DEL-01b (docs/design/INBOX_DELEGATION.md §5, §10 item 6): the trainer applicants' letter of TRN-01 answered by a
 * committee man: <b>Engage the best of them</b> or <b>Decline them all</b>. He reads each man's craft (the trainer's
 * skill, {@link TrainerHiring#skillOf}) through <b>his own</b> eye ({@link DelegateEyes#trainerSkill}: a shrewd man's
 * error is small, a poor one's large) and weighs it against the wage the man asks; men already taken, or whom the
 * committee has voted down or would not pay ({@link Committee#previewWage}, a forecast that draws nothing) are passed
 * over. When the best of them looks no better than {@code declineBelow} he declines them all, and the committee
 * appoints a man at the search's end ({@code StaffRoles.ensure}). The answer goes through {@link TrainerHiring#engage},
 * the call of the Training screen's Engage button (engine/jobs is not changed); a man voted down falls to the next in
 * his order. Weights: {@code inbox/delegation.json} {@code trainer-applicants} ({@code placeholder}, D30).
 *
 * <p>AI clubs get no letter: their committee takes the best man it will pay for the day the applicants arrive
 * ({@code TrainerHiring.aiChoose}, on the men's true skill, D31), so this scorer serves the player's desk.
 */
final class TrainerApplicantScorer implements InboxDelegate.OptionScorer {

    static final String RULE = "trainer-applicants";

    /** One applicant as the delegate sees him. */
    record Seen(Person man, int askPence, Range skill, double value) {
    }

    @Override
    public boolean handles(SaveGame game, Message letter) {
        return game != null && letter != null && TrainerHiring.MSG_APPLICANTS.equals(letter.getMessageType())
                && searchOf(game, letter) != null;
    }

    @Override
    public InboxDelegate.Choice choose(SaveGame game, Club club, Observer delegate, Message letter, RandomSource root) {
        List<Seen> seen = ranked(game, club, searchOf(game, letter), delegate, root);
        if (seen.isEmpty()) {
            return new InboxDelegate.Choice(InboxDelegate.OPT_DECLINE, PerceptionStars.NONE,
                    "inbox_deleg_choice_trainer_decline", WhyLine.of("inbox_deleg_why_trainer_none"));
        }
        Seen best = seen.get(0);
        PerceptionStars.Rating stars = PerceptionStars.onScale(best.skill(), Training.TRAINER_STAR_CUTS);
        String word = WhyLine.rated(Training.trainerKey(Math.round(best.skill().centre())), stars);
        String name = nameOf(best.man());
        if (best.skill().centre() < w("declineBelow", 6)) {
            return new InboxDelegate.Choice(InboxDelegate.OPT_DECLINE, stars, "inbox_deleg_choice_trainer_decline",
                    WhyLine.of("inbox_deleg_why_trainer_decline", name, word));
        }
        List<Long> order = new ArrayList<>();
        for (Seen s : seen) {
            order.add(s.man().getId());
        }
        return new InboxDelegate.Choice(InboxDelegate.OPT_ENGAGE, stars, "inbox_deleg_choice_trainer_engage",
                WhyLine.of("inbox_deleg_why_trainer_engage", name, word), order);
    }

    /** DEL-01c: each applicant still to be had, his craft as the committee man sees it, then "decline them all" */
    @Override
    public List<InboxDelegate.Weighed> weigh(SaveGame game, Club club, Observer delegate, Message letter,
            RandomSource root, InboxDelegate.Choice choice) {
        List<InboxDelegate.Weighed> out = new ArrayList<>();
        boolean engage = choice != null && InboxDelegate.OPT_ENGAGE.equals(choice.optionId());
        boolean first = true;
        for (Seen s : ranked(game, club, searchOf(game, letter), delegate, root)) {
            PerceptionStars.Rating stars = PerceptionStars.onScale(s.skill(), Training.TRAINER_STAR_CUTS);
            out.add(new InboxDelegate.Weighed(WhyLine.of("inbox_deleg_weigh_trainer", nameOf(s.man()),
                    WhyLine.word(Training.trainerKey(Math.round(s.skill().centre())))), stars, engage && first));
            first = false;
        }
        out.add(new InboxDelegate.Weighed(WhyLine.of("inbox_deleg_choice_trainer_decline"), PerceptionStars.NONE,
                !engage));
        return out;
    }

    @Override
    public void apply(SaveGame game, Club club, Message letter, InboxDelegate.Choice choice, RandomSource root,
            MessageManager messages) {
        if (choice == null) {
            return;
        }
        if (InboxDelegate.OPT_ENGAGE.equals(choice.optionId()) && choice.order() != null) {
            // his order: the best as he sees him first; a man the committee votes down falls to the next
            for (Long id : choice.order()) {
                if (TrainerHiring.engage(game, club, id, game.getGameDate())
                        .result() == TrainerHiring.Result.ENGAGED) {
                    return;
                }
            }
        }
        letter.setNeedsReply(false); // declined (or none would come): the committee appoints a man at the search's end
    }

    @Override
    public Long ownerClubId(SaveGame game, Message letter) {
        return letter != null && letter.getActionData() instanceof Long ? (Long) letter.getActionData() : null;
    }

    // ------------------------------------------------------------------------------------------- the scale

    /** @return the applicants still to be had, as the delegate sees them, best value first (ties by id) */
    static List<Seen> ranked(SaveGame game, Club club, TrainerSearch s, Observer delegate, RandomSource root) {
        List<Seen> out = new ArrayList<>();
        if (s == null || !s.isApplicantsIn() || s.getEngaged() != null) {
            return out;
        }
        float minutes = (float) w("interviewMinutes", 30);
        // MGR-05: a top post that holds the staff power engages without a vote
        boolean alone = com.rndmodgames.futtoboru.engine.club.ClubPowers.topPostDecides(game, club,
                com.rndmodgames.futtoboru.engine.club.ClubPowers.STAFF);
        for (int i = 0; i < s.getApplicants().size(); i++) {
            Long id = s.getApplicants().get(i);
            Person man = personById(game, id);
            int ask = i < s.getAsks().size() && s.getAsks().get(i) != null ? s.getAsks().get(i) : 0;
            if (man == null || man.getCurrentClubId() != null || s.getVoted().contains(id)
                    || !alone && !Committee.previewWage(game, club,
                            com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, Shortlists.pounds(ask)), false)
                            .approved()) {
                continue;
            }
            Range r = DelegateEyes.trainerSkill(root, delegate, man, TrainerHiring.skillOf(man), minutes);
            double centre = r.seen() ? r.centre() : (Perception.MIN + Perception.MAX) / 2.0;
            out.add(new Seen(man, ask, r, value(centre, ask)));
        }
        out.sort((a, b) -> {
            int c = Double.compare(b.value(), a.value());
            return c != 0 ? c : Long.compare(a.man().getId(), b.man().getId());
        });
        return out;
    }

    /** @return an applicant's worth to the club: his skill less what he asks ({@code perShilling} a shilling a week) */
    static double value(double skill, int askPence) {
        return skill - w("perShilling", 0.1) * (askPence / 12.0);
    }

    /** @return the true worth of engaging a man (the game's own reading): for tests and comparisons */
    static double truthValue(Person man, int askPence) {
        return value(TrainerHiring.skillOf(man), askPence);
    }

    static TrainerSearch searchOf(SaveGame game, Message letter) {
        if (game == null || letter == null || !(letter.getActionData() instanceof Long)) {
            return null;
        }
        TrainerSearch s = TrainerHiring.searchOf(game, game.getClubById((Long) letter.getActionData()));
        // the search this very letter brought (an older search's letter does not answer the new one)
        return s != null && letter.getId() != null && letter.getId().equals(s.getLetter()) ? s : null;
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

    private static String nameOf(Person man) {
        return ((man.getName() != null ? man.getName() : "") + " "
                + (man.getLastname() != null ? man.getLastname() : "")).trim();
    }

    private static double w(String name, double def) {
        return DelegationCatalog.weight(RULE, name, def);
    }
}
