package com.rndmodgames.futtoboru.engine.regen;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.HypeClaim;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Range;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.generators.PlayerFame;

/**
 * RG-10 (D75, REGENS.md §5 "a claim also nudges the man's fame, AI clubs' interest and his wage demands, so hype costs
 * money"; P3). What a hype claim does while it lives and when it is settled. Every number is a placeholder (D30).
 *
 * <ul>
 * <li><b>Fame.</b> A live <i>public</i> claim (the paper, the town's talk; staff talk stays inside its club) lifts
 * {@code Person.reputation} by {@code FAME_PER_CLAIM * strength * confidence} (strength = how big the claim is, 0 at
 * {@link #STRENGTH_FLOOR} and 1 at a perfect ceiling), at most {@link #FAME_CAP} for one man over all his claims. The
 * lift held is kept on the claim ({@code fameLift}) and follows the claim each Monday. Settled and lived up: the lift
 * is kept for good plus {@link #FAME_LIVED_BONUS}. Bust, faded, or hype turned off: the lift is taken back.</li>
 * <li><b>Wage ask.</b> He and his agent read the papers: the live public claims add {@code WAGE_PER_CLAIM * strength
 * * confidence} to his ask ({@code Player.hypeAsk}, at most {@link #WAGE_CAP}), read by {@code ContractTerms.askingWage}
 * inside his band. A settled claim lifts nothing (bust: the ask eases; lived up: his ability carries it now).</li>
 * <li><b>Interest.</b> A club reads every claim it can hear ({@link Hype#heardBy}) through its own judges
 * ({@link Hype#reading}, D31: a sharp eye sees through the talk, a loose one believes it) and adds
 * {@code INTEREST_PER_CLAIM * strength(its reading) * confidence} to its estimate of the man (ability scale, at most
 * {@link #INTEREST_CAP}). AI signings and approaches rank men by it; a settled or faded claim adds nothing. The
 * player's club reads the same call.</li>
 * </ul>
 * Deterministic: no draws of its own; {@link Hype#reading} uses the seeded per-voice forks of RG-8.
 */
public final class HypeEffects {

    /** a claim this size or under is no news (R scale); strength runs from here to 1.0 */
    static final double STRENGTH_FLOOR = 0.5; // placeholder (D30)
    static final double FAME_PER_CLAIM = 10.0; // placeholder (D30)
    static final int FAME_CAP = 12; // placeholder (D30)
    static final int FAME_LIVED_BONUS = 3; // placeholder (D30): lived up to it, the name sticks and grows
    static final double WAGE_PER_CLAIM = 0.20; // placeholder (D30)
    static final double WAGE_CAP = 0.25; // placeholder (D30)
    static final double INTEREST_PER_CLAIM = 0.08; // placeholder (D30), on the 0-1 ability scale
    static final double INTEREST_CAP = 0.10; // placeholder (D30)

    private HypeEffects() {
    }

    /** @return how big a claim of this size is, 0..1 */
    static double strength(Double size) {
        if (size == null) {
            return 0;
        }
        return Math.max(0, Math.min(1, (size - STRENGTH_FLOOR) / (1 - STRENGTH_FLOOR)));
    }

    private static double confidence(HypeClaim c) {
        return c.getConfidence() == null ? Hype.START_CONFIDENCE : Math.max(0, Math.min(1, c.getConfidence()));
    }

    /**
     * Mondays, after the claims are re-read (called from {@link Hype#weekly}, on or off): sets every man's fame lift and
     * wage ask from his claims; with hype off the live claims hold nothing.
     */
    public static void weekly(SaveGame game) {
        if (game == null || game.getHypeClaims() == null) {
            return;
        }
        boolean on = Hype.enabled(game);
        Map<Long, Player> byId = men(game);
        Map<Long, Integer> fameBudget = new HashMap<>();
        Map<Long, Double> ask = new HashMap<>();
        for (HypeClaim c : game.getHypeClaims()) {
            Player p = byId.get(c.getSubject());
            Person person = p != null ? p.getPerson() : null;
            int held = c.getFameLift() == null ? 0 : c.getFameLift();
            if (c.live() && on && c.isPublic()) {
                double lift = strength(c.getSize()) * confidence(c);
                int budget = fameBudget.getOrDefault(c.getSubject(), FAME_CAP);
                int target = Math.min(budget, (int) Math.round(FAME_PER_CLAIM * lift));
                fameBudget.put(c.getSubject(), budget - target);
                move(c, person, target - held);
                ask.merge(c.getSubject(), WAGE_PER_CLAIM * lift, Double::sum);
            } else if (c.isSettled() && Boolean.TRUE.equals(c.getLivedUp())) {
                if (!Boolean.TRUE.equals(c.getFameKept())) {
                    c.setFameKept(true);
                    if (c.isPublic()) {
                        move(c, person, FAME_LIVED_BONUS); // the gain stays and grows
                    }
                }
            } else if (held != 0) {
                move(c, person, -held); // bust, faded, gone private or hype off: the name falls back
            }
        }
        // the wage ask of every man who carries a claim (or carried one): the live public lift, capped
        for (HypeClaim c : game.getHypeClaims()) {
            Player p = byId.get(c.getSubject());
            if (p == null) {
                continue;
            }
            double a = Math.min(WAGE_CAP, ask.getOrDefault(p.getId(), 0.0));
            p.setHypeAsk(a > 0 ? Math.round(a * 1000) / 1000.0 : null);
        }
    }

    /** moves his reputation by {@code delta}, inside the fame scale, and books what really moved on the claim */
    private static void move(HypeClaim c, Person person, int delta) {
        int held = c.getFameLift() == null ? 0 : c.getFameLift();
        if (delta == 0) {
            return;
        }
        if (person == null) {
            c.setFameLift(held + delta == 0 ? null : held + delta);
            return;
        }
        int before = person.getReputation();
        int after = Math.max(PlayerFame.MIN, Math.min(PlayerFame.MAX, before + delta));
        person.setReputation(after);
        int now = held + (after - before);
        c.setFameLift(now == 0 ? null : now);
    }

    /**
     * @return what the talk about the man adds to this club's estimate of him (0-1 ability scale, 0..
     *         {@link #INTEREST_CAP}): every live claim it can hear, read through its own judges (D31; the player's club
     *         and an AI club alike); 0 with hype off
     */
    public static double interest(SaveGame game, Club club, Player man, RandomSource root) {
        if (game == null || club == null || man == null || man.getId() == null || root == null
                || game.getHypeClaims() == null || game.getHypeClaims().isEmpty() || !Hype.enabled(game)) {
            return 0;
        }
        double sum = 0;
        for (HypeClaim c : game.getHypeClaims()) {
            if (!c.live() || !man.getId().equals(c.getSubject())
                    || !(c.isPublic() || (club.getId() != null && club.getId().equals(c.getClubId())))) {
                continue;
            }
            Range r = Hype.reading(game, club, c, root);
            if (!r.seen()) {
                continue;
            }
            sum += INTEREST_PER_CLAIM * strength(Hype.toR(r.centre())) * confidence(c);
        }
        return Math.min(INTEREST_CAP, Math.round(sum * 10000) / 10000.0);
    }

    /** @return the club's estimate of a man plus the talk it has heard about him (cached per man for one decision) */
    public static java.util.function.ToDoubleFunction<Player> withTalk(SaveGame game, Club club,
            java.util.function.ToDoubleFunction<Player> estimate, RandomSource root) {
        if (game == null || club == null) {
            return estimate;
        }
        // RG-17: a boy turned candidate lifts the interest of the clubs that followed him (the same term for any club)
        estimate = BoyPromotion.withFollowing(game, club, estimate);
        if (game.getHypeClaims() == null || game.getHypeClaims().isEmpty() || !Hype.enabled(game)) {
            return estimate;
        }
        final java.util.function.ToDoubleFunction<Player> base = estimate;
        Map<Long, Double> talk = new HashMap<>();
        return p -> base.applyAsDouble(p) + (p == null || p.getId() == null ? 0
                : talk.computeIfAbsent(p.getId(), id -> interest(game, club, p, root)));
    }

    private static Map<Long, Player> men(SaveGame game) {
        Map<Long, Player> out = new HashMap<>();
        out.putAll(com.rndmodgames.futtoboru.engine.recruitment.Shortlists.men(game)); // candidates, free agents
        for (com.rndmodgames.futtoboru.data.Boy b : game.getBoys()) { // RG-18: a hyped boy's name moves too
            if (b != null && b.getPlayer() != null && b.getPlayer().getId() != null) {
                out.putIfAbsent(b.getPlayer().getId(), b.getPlayer());
            }
        }
        if (game.getAllClubs() == null) {
            return out;
        }
        List<Club> clubs = ContractManager.uniqueClubs(game);
        for (Club club : clubs) {
            if (club.getPlayers() == null) {
                continue;
            }
            for (Player p : club.getPlayers()) {
                if (p != null && p.getId() != null) {
                    out.put(p.getId(), p);
                }
            }
        }
        return out;
    }
}
