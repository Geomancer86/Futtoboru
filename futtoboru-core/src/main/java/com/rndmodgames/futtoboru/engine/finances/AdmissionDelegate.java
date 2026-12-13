package com.rndmodgames.futtoboru.engine.finances;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.AdmissionChoice;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.DelegationPolicy;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.inbox.InboxDelegate;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * PRICE-AI (playtest 2026-12-03): the club's home admission prices handed to the committee as a standing policy, on the
 * same DELEG-01 machinery ({@link DelegationPolicy}) as the inbox desks — no new lever, no new draw. Like
 * {@link com.rndmodgames.futtoboru.engine.inbox.TrainingDelegate} this one answers no letter: gate pricing is a screen
 * choice, so the policy is read in {@link #daily} and, when set for the player's club, the committee sets each coming
 * home match's admission by rule to best serve a chosen goal — <b>fill the ground</b> (an affordable price that fills
 * it) or <b>best gate</b> (the price that brings the most money) — so a long season of gates is not manual clicking.
 *
 * <p>The pricing is the crowd model of {@link GatePrice} ({@link GatePrice#crowd}) weighed over the club's sourced
 * admission steps: deterministic, no draw, no hidden state. The reason is kept on the club's {@link AdmissionChoice}
 * ({@link AdmissionChoice#setWhy}, a {@code price_ai_why_*} key) so it shows on the gate card and the club's desk.
 *
 * <p>The policy is kept under the {@code admission} scope and key of {@code inbox/delegation.json} (neither
 * {@code category} nor {@code messageType}), so it never matches a letter: it only ever governs the gate. The goal is
 * stored on the {@link AdmissionChoice}, so it survives a save round-trip with no format bump. AI clubs keep their own
 * {@link AiGatePrices} pricing (GATE-02): this is only the player's opt-in.
 */
public final class AdmissionDelegate {

    /** The {@code delegation_rule} scope and key of admission (a standing policy, never a letter). */
    public static final String SCOPE = "admission";
    public static final String KEY = "admission";

    /** The two goals the committee may price for (stored on {@link AdmissionChoice#getPricingGoal()}). */
    public enum Goal {
        /** Maximise attendance: the dearest step that still fills the ground. */
        FILL_GROUND,
        /** Maximise the gate: the step that brings the most money (price x attendance). */
        BEST_GATE;
    }

    public static final String GOAL_FILL = "fill_ground";
    public static final String GOAL_BEST = "best_gate";
    public static final String WHY_FILL = "price_ai_why_fill";
    public static final String WHY_BEST = "price_ai_why_best";

    private static final int[] KINDS = { Match.LEAGUE_MATCH, Match.CUP_MATCH, Match.FRIENDLY_MATCH };

    /** The price the committee picks for a kind of match, and why (a {@code price_ai_why_*} key). */
    public record Pick(double pence, String whyKey) {
    }

    private AdmissionDelegate() {
    }

    // ------------------------------------------------------------------------------------------- policy

    /** @return true when {@code club} has handed its home admission to the committee */
    public static boolean isDelegated(SaveGame game, Club club) {
        return InboxDelegate.policyFor(game, club, SCOPE, KEY) != null;
    }

    /** @return the goal the committee prices for ({@link Goal#BEST_GATE} by default when none was chosen) */
    public static Goal goalOf(Club club) {
        AdmissionChoice choice = club != null ? club.getAdmissionChoice() : null;
        return GOAL_FILL.equals(choice != null ? choice.getPricingGoal() : null) ? Goal.FILL_GROUND : Goal.BEST_GATE;
    }

    /** @return the stored goal name for a goal ({@link #GOAL_FILL}/{@link #GOAL_BEST}). */
    public static String nameOf(Goal goal) {
        return goal == Goal.FILL_GROUND ? GOAL_FILL : GOAL_BEST;
    }

    /**
     * Hands {@code club}'s home admission to its committee for {@code goal} from now on (replacing any earlier policy),
     * and prices its coming home matches at once so the choice has an immediate effect.
     */
    public static void delegate(SaveGame game, Club club, Goal goal, LocalDateTime now) {
        if (game == null || club == null || club.getId() == null) {
            return;
        }
        if (club.getAdmissionChoice() == null) {
            club.setAdmissionChoice(new AdmissionChoice());
        }
        club.getAdmissionChoice().setPricingGoal(nameOf(goal == null ? Goal.BEST_GATE : goal));
        InboxDelegate.clearPolicy(game, club, SCOPE, KEY);
        Observer committee = firstCommitteeMan(club);
        Long personId = committee != null && committee.key() != null && committee.key().startsWith("p")
                ? parseLong(committee.key().substring(1)) : null;
        game.getDelegationPolicies().add(new DelegationPolicy(club.getId(), SCOPE, KEY,
                DelegationPolicy.ROLE_COMMITTEE, personId, now));
        priceUpcoming(game, club, now != null ? now.toLocalDate() : null);
        Log.info(Log.ENGINE_GAME, "AdmissionDelegate",
                "home admission handed to the committee for club " + club.getId() + " (" + goalOf(club) + ")");
    }

    /** Takes home admission back to the secretary (the player sets prices by hand again; the prices stay as set). */
    public static void takeBack(SaveGame game, Club club) {
        InboxDelegate.clearPolicy(game, club, SCOPE, KEY);
    }

    // ------------------------------------------------------------------------------------------- the day step

    /**
     * The day step: when the player's club has handed admission to the committee, each coming home match is priced to
     * best serve the chosen goal (the nearest home match of each kind drives that kind's price). Deterministic (no
     * draw). Runs before the day's ticket selling ({@code MatchScheduler}), so the price is set before the gate opens.
     * AI clubs are left to their own GATE-02 pricing.
     */
    public static void daily(SaveGame game, LocalDate today) {
        if (game == null) {
            return;
        }
        Club player = game.getCurrentClub();
        if (player == null || !isDelegated(game, player)) {
            return;
        }
        priceUpcoming(game, player, today);
    }

    /** Prices the next home match of each kind for {@code club}, keeping the reason on the club's choice. */
    static void priceUpcoming(SaveGame game, Club club, LocalDate today) {
        if (game == null || club == null) {
            return;
        }
        Goal goal = goalOf(club);
        for (int kind : KINDS) {
            Match next = nextHome(club, kind, today);
            if (next == null) {
                continue;
            }
            LocalDate day = next.getMatchDateTime() != null ? next.getMatchDateTime().toLocalDate() : today;
            ClubEconomy economy = ClubEconomies.of(game, club, day);
            Pick pick = pick(game, club, next, economy, goal);
            if (club.getAdmissionChoice() == null) {
                club.setAdmissionChoice(new AdmissionChoice());
            }
            club.getAdmissionChoice().set(kind, (int) Math.round(pick.pence()));
            club.getAdmissionChoice().setWhy(kind, pick.whyKey());
        }
    }

    /** @return the club's earliest unplayed home match of {@code kind} on or after {@code today}, or null */
    public static Match nextHome(Club club, int kind, LocalDate today) {
        Match best = null;
        if (club.getScheduledMatches() == null) {
            return null;
        }
        for (Match m : club.getScheduledMatches()) {
            if (m == null || m.getMatchType() == null || m.getMatchType() != kind || m.getMatchDateTime() == null
                    || Boolean.TRUE.equals(m.getIsPlayed()) || !club.getId().equals(m.getHomeClubId())
                    || m.getVenue() != null) {
                continue; // home matches at the club's own ground
            }
            if (today != null && m.getMatchDateTime().toLocalDate().isBefore(today)) {
                continue;
            }
            if (best == null || m.getMatchDateTime().isBefore(best.getMatchDateTime())) {
                best = m;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------------------------------- the pricing core

    /** The committee's price for {@code match} under {@code goal}, from the fixture's pull and the ground. */
    public static Pick pick(SaveGame game, Club home, Match match, ClubEconomy economy, Goal goal) {
        int kind = match.getMatchType() != null ? match.getMatchType() : Match.LEAGUE_MATCH;
        double pull = GatePrice.pull(game, home, match.getAwayClubId(), kind);
        int capacity = home != null && home.getStadium() != null && home.getStadium().getCapacity() != null
                ? home.getStadium().getCapacity() : 0;
        boolean friendly = FriendlyArranger.isFriendly(match);
        double other = (friendly ? economy.getFriendlyCrowd() * FriendlyDraw.factor(game, match) : 1.0) * LeagueGate.crowdFactor(game, match)
                * ExhibitionGate.crowdFactorOf(game, match, false);
        return bestPence(economy.getAdmissionSteps(), economy, kind, pull, capacity, other, goal);
    }

    /**
     * The step that best serves {@code goal}, weighed over the sourced {@code steps} with the crowd's answer to each
     * price ({@link GatePrice#crowd}). For {@link Goal#BEST_GATE}, the step with the most money (price x expected
     * attendance; the cheapest on a tie). For {@link Goal#FILL_GROUND}, the dearest step that still fills the ground
     * (reaches the best attendance any price draws): an affordable price that fills it. Deterministic (pure arithmetic).
     */
    public static Pick bestPence(double[] steps, ClubEconomy economy, int kind, double pull, int capacity,
            double otherFactors, Goal goal) {
        if (steps == null || steps.length == 0) {
            return new Pick(economy.admissionPence(kind), goal == Goal.FILL_GROUND ? WHY_FILL : WHY_BEST);
        }
        if (goal == Goal.FILL_GROUND) {
            double most = 0;
            for (double s : steps) {
                most = Math.max(most, tickets(economy, kind, pull, capacity, otherFactors, s));
            }
            double chosen = steps[0];
            for (double s : steps) { // ascending: keep the dearest step that still reaches the best attendance
                if (tickets(economy, kind, pull, capacity, otherFactors, s) >= most - 1e-6) {
                    chosen = s;
                }
            }
            return new Pick(chosen, WHY_FILL);
        }
        double bestRevenue = -1;
        double chosen = steps[0];
        for (double s : steps) { // ascending: the cheapest step that brings the most money
            double revenue = s * tickets(economy, kind, pull, capacity, otherFactors, s);
            if (revenue > bestRevenue + 1e-6) {
                bestRevenue = revenue;
                chosen = s;
            }
        }
        return new Pick(chosen, WHY_BEST);
    }

    /**
     * The tickets a full week of sale should bring for a home match of {@code kind} at {@code pence}: the ground sold
     * out over a week (the gate model of {@code MatchScheduler}), scaled by the price-independent factors and the
     * crowd's answer to the price, capped at the ground. A large nominal ground is used when the capacity is unknown.
     */
    public static double tickets(ClubEconomy economy, int kind, double pull, int capacity, double otherFactors,
            double pence) {
        double cap = capacity > 0 ? capacity : 1_000_000;
        double base = cap * Math.max(0, otherFactors);
        double sale = base * GatePrice.crowd(economy, kind, pull, pence);
        return Math.max(0, Math.min(cap, sale));
    }

    // ------------------------------------------------------------------------------------------- helpers

    private static Observer firstCommitteeMan(Club club) {
        for (Observer o : Observers.committee(club)) {
            if (DelegationPolicy.ROLE_COMMITTEE.equals(InboxDelegate.roleOf(o))) {
                return o;
            }
        }
        return null;
    }

    private static Long parseLong(String s) {
        try {
            return Long.valueOf(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
