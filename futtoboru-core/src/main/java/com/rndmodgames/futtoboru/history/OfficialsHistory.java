package com.rndmodgames.futtoboru.history;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * REF-02 (D68): the real match officials of the seasons as the papers printed them, from {@code officials.json}
 * ({@code match_official}) and {@code official_seasons.json} ({@code official_season}): read-only history for the history
 * screens and the pages of the men who are also people in the game.
 *
 * <p><b>Reference data only (decision D17).</b> A match the player plays still draws its officials from the invented
 * REF-01 pool ({@code engine/officials/OfficialsPool}); nothing here decides or schedules a match. It lives in this
 * package so {@code ReferenceDataGuardTest}'s rule (only {@code history/} reads real records) holds. Every count is a floor:
 * the source transcribes Everton's matches and the FA Cup finals only.
 *
 * @param id the {@code official_season} id, {@code <official>--<season>--<role>}
 * @param officialId the {@code match_official} id
 * @param name the name as printed
 * @param place the town or club as printed, or null
 * @param personId the {@code people.json} id when the man is one of the game's people, else null
 * @param season e.g. {@code 1891-92}
 * @param role referee, umpire (before 1 Sep 1891) or linesman (from it)
 * @param association a county FA when printed, else null
 * @param matches the matches printed for him that season (may be empty)
 */
public record OfficialsHistory(String id, String officialId, String name, String place, String personId, String season,
        String role, String association, List<Match> matches) {

    /** one match a man officiated in: its date, the competition (or null when unprinted) and the clubs as printed. */
    public record Match(String date, String competition, String home, String away) {
    }

    /** @return every official-season row of a season, referees first then umpires and linesmen, by name */
    public static List<OfficialsHistory> of(GameData data, String season) {
        List<OfficialsHistory> out = new ArrayList<>();
        for (OfficialsHistory h : all(data)) {
            if (h.season().equals(season)) {
                out.add(h);
            }
        }
        return out;
    }

    /** @return the rows of one man by his people id, oldest season first (empty when he is no official) */
    public static List<OfficialsHistory> ofPerson(GameData data, String personId) {
        List<OfficialsHistory> out = new ArrayList<>();
        if (personId == null) {
            return out;
        }
        for (OfficialsHistory h : all(data)) {
            if (personId.equals(h.personId())) {
                out.add(h);
            }
        }
        out.sort(Comparator.comparing(OfficialsHistory::season));
        return out;
    }

    /** @return every row, by season, then referees before umpires before linesmen, then by name */
    public static List<OfficialsHistory> all(GameData data) {
        List<OfficialsHistory> out = new ArrayList<>();
        if (data == null) {
            return out;
        }
        for (DataRecord r : data.all(GameData.OFFICIAL_SEASON)) {
            DataRecord man = data.get(GameData.MATCH_OFFICIAL, r.ref("official"));
            if (man == null) {
                continue;
            }
            List<Match> matches = new ArrayList<>();
            JsonValue list = r.raw("matches");
            for (JsonValue m = list == null ? null : list.child; m != null; m = m.next) {
                matches.add(new Match(m.getString("date", null), m.getString("competition", null),
                        m.getString("homePrinted", m.getString("home", "?")),
                        m.getString("awayPrinted", m.getString("away", "?"))));
            }
            out.add(new OfficialsHistory(r.id(), man.id(), man.str("printedName"), man.str("place"), man.ref("person"),
                    r.str("season"), r.str("role"), r.str("association"), List.copyOf(matches)));
        }
        out.sort(Comparator.comparing(OfficialsHistory::season).thenComparing(h -> rank(h.role()))
                .thenComparing(OfficialsHistory::name));
        return out;
    }

    private static int rank(String role) {
        return "referee".equals(role) ? 0 : "umpire".equals(role) ? 1 : 2;
    }
}
