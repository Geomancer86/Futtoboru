package com.rndmodgames.futtoboru.engine.regen;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

import com.rndmodgames.futtoboru.data.Boy;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * RG-17 (REGENS.md section 12, P5 youth): a boy of the list who turns 17 on the intake day comes to the pools as the
 * same man (same {@code Player}/{@code Person}, so his id and {@code regenOf} are kept and nothing is re-rolled).
 * The clubs that followed him see him with a smaller sigma ({@code Perception.FOLLOWED_MINUTES}) and a small interest
 * bonus ({@link #FOLLOW_INTEREST}), through the ranking path the secretary's list and the AI clubs share (D31); the
 * schoolmaster bonus of the club that wrote adds to the chance he accepts its offer ({@code Signings.decide}). A boy
 * nobody followed may sign for an AI club of his own district at once ({@link #AI_TAKE_CHANCE}); otherwise he is an
 * ordinary candidate. Every draw is on a fork named by the boy. Work is O(boys + clubs). Numbers are placeholders (D30).
 */
public final class BoyPromotion {

    /** the interest a club that followed him adds to its estimate of him (0-1 ability scale; placeholder, D30) */
    public static final double FOLLOW_INTEREST = 0.03;
    /** the chance an unfollowed boy signs for the nearest AI club on the day he turns 17 (placeholder, D30) */
    public static final double AI_TAKE_CHANCE = 0.25;

    private BoyPromotion() {
    }

    /** The day's result: how many boys became candidates and how many an AI club took. */
    public record Result(int candidates, int taken) {
    }

    /**
     * Takes the boys who turned 17 off the list: an unfollowed one may sign for an AI club, the rest become candidates
     * of their region (added to {@code game.getCandidates()}).
     *
     * @param up the boys now 17 (already off {@code game.getBoys()})
     * @param regions the pool regions of the day (a boy's own region is found by country and area; else the data's)
     * @param clubs every club of the world
     * @param simulated true for a club of a Full or Quick league (the clubs an unfollowed boy may sign for)
     */
    public static Result promote(SaveGame game, LocalDateTime now, RandomSource root, List<Boy> up,
            List<PoolRegion> regions, List<Club> clubs, Predicate<Club> simulated) {
        int cands = 0;
        int taken = 0;
        Club ours = game.getCurrentClub();
        int season = CandidatePools.poolSeason(game, now.toLocalDate());
        List<PoolRegion> fallback = null;
        for (Boy boy : up) {
            if (boy.getPlayer() == null || boy.getId() == null) {
                continue;
            }
            PoolRegion region = regionOf(boy, regions);
            if (region == null) {
                if (fallback == null) {
                    fallback = CandidatePools.regions(game);
                }
                region = regionOf(boy, fallback);
            }
            if (region == null) {
                continue; // no pool of his country: he leaves the list as before (RG-15)
            }
            RandomSource rng = root.fork("promote:" + boy.getId());
            if (boy.getFollowedBy().isEmpty() && rng.fork("take").nextDouble() < AI_TAKE_CHANCE) {
                Club club = nearestAiClub(region, clubs, ours, simulated, rng.fork("club"));
                if (club != null && ContractManager.engageBoy(game, club, boy.getPlayer(), season, now,
                        rng.fork("sign"))) {
                    taken++;
                    continue;
                }
            }
            boolean wrote = ours != null && Boy.WRITTEN.equals(boy.getStatus())
                    && boy.getFollowedBy().contains(ours.getId());
            game.getCandidates().add(CandidatePools.fromBoy(boy, region, season, now, wrote ? ours.getId() : null));
            cands++;
        }
        return new Result(cands, taken);
    }

    /** @return the region of his country and area, else the first of his country, else null */
    static PoolRegion regionOf(Boy boy, List<PoolRegion> regions) {
        PoolRegion any = null;
        for (PoolRegion r : regions) {
            if (r.country() != null && r.country().equals(boy.getHomeCountry())) {
                if (r.area() != null && r.area().equals(boy.getHomeArea())) {
                    return r;
                }
                if (any == null) {
                    any = r;
                }
            }
        }
        return any;
    }

    /**
     * @return an AI club of the simulated leagues in his pool region (the nearest we know: its own district, else his
     *         country), picked by his own fork among them; null when none
     */
    static Club nearestAiClub(PoolRegion region, List<Club> clubs, Club ours, Predicate<Club> simulated,
            RandomSource rng) {
        List<Club> near = new ArrayList<>();
        List<Club> country = new ArrayList<>();
        for (Club c : clubs) {
            if (c == ours || c.getId() == null || !simulated.test(c)) {
                continue;
            }
            PoolRegion home = CandidatePools.homeRegionOf(c);
            if (home == null) {
                continue;
            }
            if (home.dataId().equals(region.dataId())) {
                near.add(c);
            } else if (home.country() != null && home.country().equals(region.country())) {
                country.add(c);
            }
        }
        List<Club> pick = near.isEmpty() ? country : near;
        if (pick.isEmpty()) {
            return null;
        }
        pick.sort(Comparator.comparing(Club::getId));
        return pick.get(rng.nextInt(pick.size()));
    }

    // ------------------------------------------------------------------------------------------------ the shared terms

    /** @return the interest a club's following adds to its estimate of him (0 when it did not follow him) */
    public static double interest(Candidate c, Club club) {
        return c != null && club != null && c.followedBy(club.getId()) ? FOLLOW_INTEREST : 0;
    }

    /** @return the chance the club's schoolmaster letter adds to his accepting its offer (0 for any other club) */
    public static double bonus(Candidate c, Club club) {
        return c != null && club != null && c.getBonusClub() != null && c.getBonusClub().equals(club.getId())
                ? c.getSchoolmasterBonus() : 0;
    }

    /** @return the club's estimate with the following it holds on a boy turned candidate on top (D31: player and AI) */
    public static ToDoubleFunction<Player> withFollowing(SaveGame game, Club club, ToDoubleFunction<Player> estimate) {
        Map<Long, Candidate> followed = new HashMap<>();
        for (Candidate c : game.getCandidates()) {
            if (c != null && c.getPlayer() != null && c.getPlayer().getId() != null && c.followedBy(club.getId())) {
                followed.put(c.getPlayer().getId(), c);
            }
        }
        if (followed.isEmpty()) {
            return estimate;
        }
        return p -> estimate.applyAsDouble(p)
                + (p == null || p.getId() == null ? 0 : interest(followed.get(p.getId()), club));
    }

    /** @return the year our club first followed him (the card's "Followed since" line), or null when it did not */
    public static Integer followedSince(Candidate c, Club club) {
        return c != null && club != null && c.followedBy(club.getId()) ? c.getFollowedSince() : null;
    }
}
