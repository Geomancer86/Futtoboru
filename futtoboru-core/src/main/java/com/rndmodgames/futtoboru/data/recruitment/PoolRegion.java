package com.rndmodgames.futtoboru.data.recruitment;

import java.util.List;
import java.util.Map;

/**
 * R-03 (docs/design/RECRUITMENT_AND_TRIALS.md §3.2): a candidate pool region of {@code recruitment/pools.json}. Read-only.
 *
 * @param dataId      stable data id ({@code lancashire})
 * @param runtimeId   its {@code ids.json} number
 * @param country     country data id of the men born here
 * @param area        the language-rate area ({@code areas.json}) they are born in, or null (drawn from the country)
 * @param places      towns, for generated club names and the screen
 * @param clubs       the game clubs whose home is in this region (each club in one region)
 * @param size        the pool's size at the close-season refresh
 * @param monthly     new men a month during the season
 * @param sourceKinds the §3.1 kinds found here (drawn with equal weight)
 * @param originClubs sourced period clubs a man may come from (R-02 {@code origin_clubs.json})
 * @param localClubs  name patterns of generated local clubs, {@code {place}} replaced by a town
 * @param foreignBorn country data id -> share of the region's men born there (D28 Q13)
 * @param upbringing  the football culture a man raised here learned (D28 Q14)
 * @param people      real sourced men who enter this pool first (D28 Q2)
 * @param community   ARG-POOL: the country a man born here takes his names and home language from (a British
 *                    community abroad), or null (his birth country's)
 * @param careerCountries ARG-POOL: the region is built only in a career whose countries include one of these; empty =
 *                    every career
 * @param from        FIX-ARG65-POOLS: the first season (start year) the region is built, or null (always)
 * @param until       FIX-ARG65-POOLS: the last season (start year) the region is built, or null (open)
 * @param communities ENG65-POOLS: country data id -> share of the men born here who take that country's names and
 *                    home language (an Irish, Scots or West Indian family in England); drawn only for a native-born man
 *                    of a region with no single {@code community}; empty = none
 */
public record PoolRegion(String dataId, long runtimeId, String name, String country, String area, List<String> places,
        List<String> clubs, int size, int monthly, List<String> sourceKinds, List<String> originClubs,
        List<String> localClubs, Map<String, Double> foreignBorn, Upbringing upbringing, List<PoolPerson> people,
        String community, List<String> careerCountries, Integer from, Integer until, Map<String, Double> communities) {

    /** The region without the ENG65-POOLS communities. */
    public PoolRegion(String dataId, long runtimeId, String name, String country, String area, List<String> places,
            List<String> clubs, int size, int monthly, List<String> sourceKinds, List<String> originClubs,
            List<String> localClubs, Map<String, Double> foreignBorn, Upbringing upbringing, List<PoolPerson> people,
            String community, List<String> careerCountries, Integer from, Integer until) {
        this(dataId, runtimeId, name, country, area, places, clubs, size, monthly, sourceKinds, originClubs, localClubs,
                foreignBorn, upbringing, people, community, careerCountries, from, until, Map.of());
    }

    /** The region without the FIX-ARG65-POOLS era: built in every season. */
    public PoolRegion(String dataId, long runtimeId, String name, String country, String area, List<String> places,
            List<String> clubs, int size, int monthly, List<String> sourceKinds, List<String> originClubs,
            List<String> localClubs, Map<String, Double> foreignBorn, Upbringing upbringing, List<PoolPerson> people,
            String community, List<String> careerCountries) {
        this(dataId, runtimeId, name, country, area, places, clubs, size, monthly, sourceKinds, originClubs, localClubs,
                foreignBorn, upbringing, people, community, careerCountries, null, null, Map.of());
    }

    /** The region without the ARG-POOL fields: no community, built in every career. */
    public PoolRegion(String dataId, long runtimeId, String name, String country, String area, List<String> places,
            List<String> clubs, int size, int monthly, List<String> sourceKinds, List<String> originClubs,
            List<String> localClubs, Map<String, Double> foreignBorn, Upbringing upbringing, List<PoolPerson> people) {
        this(dataId, runtimeId, name, country, area, places, clubs, size, monthly, sourceKinds, originClubs, localClubs,
                foreignBorn, upbringing, people, null, List.of(), null, null, Map.of());
    }

    /** @return true when the region is built in the season starting in {@code season} (FIX-ARG65-POOLS; no era = always) */
    public boolean inSeason(int season) {
        return (from == null || season >= from) && (until == null || season <= until);
    }

    /** @return true when a career of these countries builds this region in that season (careerCountries and era) */
    public boolean builtFor(java.util.Collection<String> countries, int season) {
        return inSeason(season) && builtFor(countries);
    }

    /** @return true when a career of these country data ids builds this region (ARG-POOL; no list = every career) */
    public boolean builtFor(java.util.Collection<String> countries) {
        if (careerCountries.isEmpty()) {
            return true;
        }
        for (String c : careerCountries) {
            if (countries != null && countries.contains(c)) {
                return true;
            }
        }
        return false;
    }

    public PoolRegion {
        careerCountries = careerCountries == null ? List.of() : List.copyOf(careerCountries);
        places = List.copyOf(places);
        clubs = List.copyOf(clubs);
        sourceKinds = List.copyOf(sourceKinds);
        originClubs = List.copyOf(originClubs);
        localClubs = List.copyOf(localClubs);
        foreignBorn = java.util.Collections.unmodifiableMap(new java.util.LinkedHashMap<>(foreignBorn));
        people = List.copyOf(people);
        communities = communities == null ? Map.of()
                : java.util.Collections.unmodifiableMap(new java.util.LinkedHashMap<>(communities));
    }

    /**
     * The football culture of a region (D28 Q14): each tendency is taken by a man raised here with {@code chance}, so
     * it varies per person and is never a fixed per-country table.
     */
    public record Upbringing(String style, Map<String, Integer> tendencies, double chance) {
        public Upbringing {
            tendencies = java.util.Collections.unmodifiableMap(new java.util.LinkedHashMap<>(tendencies));
        }
    }

    /**
     * A real man of {@code people.json} who enters this pool in seasons {@code from..until} (start years; until null =
     * open) when no squad holds him and he is 17 or older. Only his identity is real: his ability is generated.
     */
    public record PoolPerson(String person, int from, Integer until, String kind, String playsFor, String position) {
        /** @return true when he is listed for the season starting in {@code season} */
        public boolean listedIn(int season) {
            return season >= from && (until == null || season <= until);
        }
    }
}
