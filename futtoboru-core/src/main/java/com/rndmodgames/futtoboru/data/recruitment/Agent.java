package com.rndmodgames.futtoboru.data.recruitment;

/**
 * R-05 (docs/design/RECRUITMENT_AND_TRIALS.md §3.3, §7): a Scottish agent of {@code recruitment/agents.json} who writes
 * offering men's names for a fee (D28 Q3: agents, no scout role before it is sourced). Read-only.
 *
 * @param dataId    stable data id
 * @param runtimeId its {@code ids.json} number
 * @param region    the pool region his men come from
 * @param feePence  his fee per man, in pence
 * @param names     how many men a letter offers
 * @param inflate   how many attribute points he talks his men up (self-interest, design §4.1)
 * @param from      FIX-ARG65-POOLS: the first season (start year) he writes, or null (always)
 * @param until     FIX-ARG65-POOLS: the last season (start year) he writes, or null (open)
 * @param clubCountries FIX-ARG65-POOLS: the countries of the clubs he writes to; empty = any club
 */
public record Agent(String dataId, long runtimeId, String name, String place, String region, int feePence, int names,
        int inflate, Integer from, Integer until, java.util.List<String> clubCountries) {

    /** An agent with no era or club country: writes to any club in any season. */
    public Agent(String dataId, long runtimeId, String name, String place, String region, int feePence, int names,
            int inflate) {
        this(dataId, runtimeId, name, place, region, feePence, names, inflate, null, null, java.util.List.of());
    }

    public Agent {
        clubCountries = clubCountries == null ? java.util.List.of() : java.util.List.copyOf(clubCountries);
    }

    /**
     * @return true when he writes to a club of {@code country} (null: unknown, any of his) in the season starting in
     *         {@code season}
     */
    public boolean writesTo(String country, int season) {
        return (from == null || season >= from) && (until == null || season <= until)
                && (clubCountries.isEmpty() || country == null || clubCountries.contains(country));
    }
}
