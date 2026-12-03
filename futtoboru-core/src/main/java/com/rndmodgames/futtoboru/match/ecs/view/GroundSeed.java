package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Stadium;

/**
 * FIX-SKYLINE: the seed of a ground's own art (the town behind it, the pitch's grain) belongs to the ground, so a
 * ground looks the same every time it is visited. The match's venue decides: a neutral venue's ground, else the home
 * club's ground; a match with no known ground keeps the match's own seed.
 */
public final class GroundSeed {

    private GroundSeed() {
    }

    /**
     * @param neutral   whether the match is at a neutral venue
     * @param venue     the match's venue (a ground data id), or null
     * @param grounds   ground data id to ground
     * @param homeGround the home club's ground, or null
     * @param fallback  the seed when no ground is known (the match key's hash)
     */
    public static long of(boolean neutral, String venue, Function<String, Stadium> grounds, Stadium homeGround,
            long fallback) {
        Stadium ground = neutral && venue != null ? grounds.apply(venue) : null;
        if (ground == null) {
            ground = homeGround;
        }
        String id = ground == null ? null : ground.getDataId() != null ? ground.getDataId() : ground.getName();
        return id == null ? fallback : mix(id);
    }

    /** A stable 64-bit hash of a ground id (String.hashCode is fixed by the language; spread over the long). */
    static long mix(String id) {
        long h = id.hashCode() * 0x9E3779B97F4A7C15L;
        h ^= h >>> 31;
        return h * 0xBF58476D1CE4E5B9L;
    }
}
