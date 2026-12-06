package com.rndmodgames.futtoboru.system.data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * SCO-1890 (D58): a league founded during the game, from its competitions.json record: {@code founded} (the day) and
 * {@code founders} (the clubs that enter the world that day and form its first season). The Scottish League of 30
 * April 1890 is the first. FOUND-DIV3: {@code replaces}, a league of the game this one takes over on its day (renamed,
 * its clubs kept, the founders added): the Third Division South of 1921 takes over the Third Division of 1920.
 *
 * @param competitionDataId the competition's data id ({@code scottish-league})
 * @param countryDataId     its country's data id (its season calendar), or null
 * @param founded           the founding day
 * @param founders          the founders' club data ids, in data order
 * @param replaces          the data id of the competition it takes over, or null
 * @param leagueless        PACK-89: the country's clubs that enter the world on the same day outside the league
 *                          (competitions.json {@code leaguelessClubs}: Queen's Park, Hibernian... in 1890)
 */
public record FoundedLeague(String competitionDataId, String countryDataId, LocalDateTime founded,
        List<String> founders, String replaces, List<String> leagueless) {

    public FoundedLeague {
        founders = List.copyOf(founders);
        leagueless = leagueless == null ? List.of() : List.copyOf(leagueless);
    }

    public FoundedLeague(String competitionDataId, String countryDataId, LocalDateTime founded,
            List<String> founders, String replaces) {
        this(competitionDataId, countryDataId, founded, founders, replaces, List.of());
    }

    /** PACK-89: the founders, then the clubs that enter with them outside the league, each once, in data order. */
    public List<String> entering() {
        java.util.LinkedHashSet<String> all = new java.util.LinkedHashSet<>(founders);
        all.addAll(leagueless);
        return List.copyOf(all);
    }

    public FoundedLeague(String competitionDataId, String countryDataId, LocalDateTime founded,
            List<String> founders) {
        this(competitionDataId, countryDataId, founded, founders, null);
    }
}
