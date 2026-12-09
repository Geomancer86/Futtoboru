package com.rndmodgames.futtoboru.engine.jobs;

import java.time.LocalDateTime;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.jobs.JobOffer;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * CAREER-03: a club with a vacant secretary's post weighs the player's secretary too, though he did not apply, by the
 * rule it weighs the AI men ({@link SecretaryMoves}: his standing plus a step for each rank of the club he serves,
 * against its pick and against the best other secretary who applies or is approached). If he is the pick and his
 * standing clears the club's minimum the club writes to him: an offer ({@link JobOffer#isApproach()}) with the usual
 * terms, a deadline and a "why" line. No rule on approaching a club's officer is known for 1888-1900, so the letter
 * is a plain one, written through the club's committee (CAREER-R may stage a rule; none is read). A refusal or a
 * lapsed letter punishes nothing. Draw-free: the same game gives the same approach.
 *
 * <p>CAREER-06 hook: {@link JobManager#approachMade} is called with the club and the offer when the letter goes out.
 */
public final class Approaches {

    /** the letter's reasons (language keys), one argument each */
    static final String WHY_SERVING = "approach_why_serving";
    static final String WHY_NAME = "approach_why_name";

    /** how far above the club's own pick he must weigh to be written to, placeholder (D30) */
    static final int APPROACH_MARGIN = 8;
    /** days after one approach before another club writes, placeholder (D30) */
    static final int APPROACH_GAP_DAYS = 28;

    /** @return true if an approach was made to {@code owner} within {@link #APPROACH_GAP_DAYS} */
    static boolean wroteRecently(SaveGame game, Person owner, LocalDateTime today) {
        for (JobOffer offer : game.getPendingOffers()) {
            if (offer != null && offer.isApproach() && owner.getId().equals(offer.getRecipientId())
                    && offer.getOfferDate() != null && offer.getOfferDate().isAfter(today.minusDays(APPROACH_GAP_DAYS))) {
                return true;
            }
        }
        return false;
    }

    private Approaches() {
    }

    /**
     * The club approaches the player for its vacant post when he is the pick.
     *
     * @return the approach offer made, or null (not the pick, not eligible, or already weighed)
     */
    static JobOffer approach(JobManager jobs, SaveGame game, ClubStaffManager staff, SecretaryMoves moves, Club club,
            Profession post, int pickWeight, String key) {
        Person owner = game.getOwner();
        LocalDateTime today = game.getGameDate();
        if (jobs == null || owner == null || owner.getId() == null || club == null || post == null || today == null
                || staff.isPlayersClub(club) || Committee.hasDismissed(club, owner.getId())) {
            return null;
        }
        if (!com.rndmodgames.futtoboru.engine.club.RoleTitles.isTopPost(post)) {
            return null; // MGR-03b: a club writes to the player for its top post only, whatever its rung calls it
        }
        if (!jobs.playerMayHold(club)) {
            return null; // LD-05 (D73): a club of an AI-only level never writes to the player
        }
        if (!com.rndmodgames.futtoboru.engine.club.PostAdvert.mayApply(game, owner, club)) {
            return null; // MGR-08 (D73): no club writes to a man two rungs below its post without the name for it
        }
        if (!com.rndmodgames.futtoboru.engine.career.AbroadMoves.mayAppoint(game, owner, club)) {
            return null; // MGR-11 (D73): no club writes to a foreign man where the era bars one
        }
        Club own = game.getCurrentClub();
        int weight;
        String why;
        String whyArg;
        if (own != null) {
            if (SecretaryMoves.rank(game, own) >= SecretaryMoves.rank(game, club)) {
                return null; // a club does not look to a smaller one's man for a post as good as his own
            }
            weight = SecretaryMoves.weighedAt(game, owner, own, club);
            why = WHY_SERVING;
            whyArg = own.getName();
        } else {
            weight = com.rndmodgames.futtoboru.engine.career.AbroadMoves.fameAbroad(game, owner, club)
                    + com.rndmodgames.futtoboru.engine.career.CareerLanguages.fit(club, owner); // MGR-11, CAREER-11
            why = WHY_NAME;
            whyArg = club.getName();
        }
        Integer min = JobManager.minStandingFor(game, owner, JobManager.minStanding(game, club)); // DIFF-02
        boolean lacksName = min != null && min > 0 // MGR-11: his name as this club hears it
                && com.rndmodgames.futtoboru.engine.career.AbroadMoves.fameAbroad(game, owner, club) < min;
        if (weight < pickWeight + APPROACH_MARGIN || lacksName) {
            return null;
        }
        if (wroteRecently(game, owner, today)) {
            return null; // a club writes to him at most once in a spell of weeks
        }
        List<Person> others = moves.applicants(club, post, pickWeight, key);
        for (Person other : others) {
            Club from = game.getClubById(other.getCurrentClubId());
            if (from != null && SecretaryMoves.weighedAt(game, other, from, club) >= weight) {
                return null; // a better man applies or is approached
            }
        }
        JobOpening opening = jobs.getOpenOpening(club, post);
        if (opening == null) {
            opening = jobs.createJobOpening(club, post);
            if (opening == null) {
                return null;
            }
            opening.setHeldOpen(true); // held for his answer, filled at its deadline
        }
        if (jobs.hasEverBeenOffered(opening, owner) || jobs.getApplicationFor(owner, opening) != null) {
            return null; // he applied (his application is answered) or has answered this post already
        }
        return jobs.makeApproach(opening, owner, why, whyArg);
    }

}
