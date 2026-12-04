package com.rndmodgames.futtoboru.system.data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * SCO-1890 (D58): a league founded during the game, from its competitions.json record: {@code founded} (the day) and
 * {@code founders} (the clubs that enter the world that day and form its first season). The Scottish League of 30
 * April 1890 is the first.
 *
 * @param competitionDataId the competition's data id ({@code scottish-league})
 * @param countryDataId     its country's data id (its season calendar), or null
 * @param founded           the founding day
 * @param founders          the founders' club data ids, in data order
 */
public record FoundedLeague(String competitionDataId, String countryDataId, LocalDateTime founded,
        List<String> founders) {

    public FoundedLeague {
        founders = List.copyOf(founders);
    }
}
