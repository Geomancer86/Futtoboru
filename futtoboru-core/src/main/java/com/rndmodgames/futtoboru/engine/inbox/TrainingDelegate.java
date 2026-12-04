package com.rndmodgames.futtoboru.engine.inbox;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DelegationPolicy;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * TRAIN-AUTO (playtest 2026-12-03): training handed to the trainer as a standing policy, on the same DELEG-01
 * machinery ({@link DelegationPolicy}) as the inbox desks — no new lever, no new draw. Unlike the inbox delegations
 * this one answers no letter: training is a weekly screen choice, so the policy is read in {@link Training#daily} and,
 * when set for the player's club, the trainer sets the week's plan and intensity by rule each Monday
 * (pre-season / a cup week / recovery / the era week, {@link Training#aiTemplate} — the same rule AI clubs train by,
 * reused, not rebuilt), so a deep squad is not manual weekly clicking. The player takes it back any time and sets the
 * week himself again.
 *
 * <p>The policy is kept under the {@code training} scope and key of {@code inbox/delegation.json}, which is neither
 * {@code category} nor {@code messageType}, so {@link InboxDelegate#covers} and {@link DelegationCatalog#ruleFor} never
 * match it against a letter: it only ever governs the screen. It is a {@link DelegationPolicy} like any other, so it is
 * saved with the game and survives a save round-trip with no format bump.
 */
public final class TrainingDelegate {

    /** The {@code delegation_rule} scope and key of training (a standing policy, never a letter). */
    public static final String SCOPE = "training";
    public static final String KEY = "training";

    private TrainingDelegate() {
    }

    /** @return true when {@code club} has handed its weekly training to the trainer */
    public static boolean isDelegated(SaveGame game, Club club) {
        return InboxDelegate.policyFor(game, club, SCOPE, KEY) != null;
    }

    /**
     * Hands {@code club}'s weekly training to its trainer from now on (replacing any earlier training policy). The
     * trainer's person id is stored when he is known, so the standing order follows his office; the role is always
     * {@code trainer}.
     */
    public static void delegate(SaveGame game, Club club, LocalDateTime now) {
        if (game == null || club == null || club.getId() == null) {
            return;
        }
        InboxDelegate.clearPolicy(game, club, SCOPE, KEY);
        com.rndmodgames.futtoboru.engine.training.Training.of(club).setSettled(true); // playtest 4 Dec, bug 5
        Person trainer = StaffRoles.trainerOf(game, club);
        Long personId = trainer != null ? trainer.getId() : null;
        game.getDelegationPolicies().add(new DelegationPolicy(club.getId(), SCOPE, KEY, DelegationPolicy.ROLE_TRAINER,
                personId, now));
        Log.info(Log.ENGINE_GAME, "TrainingDelegate", "training handed to the trainer for club " + club.getId());
    }

    /** Takes the weekly training back to the secretary (the player sets the week himself again). */
    public static void takeBack(SaveGame game, Club club) {
        InboxDelegate.clearPolicy(game, club, SCOPE, KEY);
    }

    /**
     * The trainer's weekly pick when training is delegated: the rule-based template for {@code day}
     * ({@link Training#aiTemplate}) applied to the club's week ({@link Training#applyTemplate}). Deterministic (no
     * draw). A no-op returning null when training is not delegated for the club.
     *
     * @return the template id applied, or null when training is not delegated
     */
    public static String applyWeekly(SaveGame game, Club club, LocalDate day, TrainingRules rules) {
        if (club == null || day == null || rules == null || !isDelegated(game, club)) {
            return null;
        }
        String id = Training.aiTemplate(club, day, rules);
        Training.applyTemplate(club, id, rules); // TR-2: the grid becomes the template's (any afternoons dropped)
        return id;
    }
}
