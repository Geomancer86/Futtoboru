package com.rndmodgames.futtoboru.engine.cup;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ARG67-23 (D85, D80): a league's mini-tournament, one dated block of a competition record's {@code miniTournaments}
 * list (the Liga Mendocina's Torneo de los 4). When the {@code league} has played {@code afterRound} rounds of the
 * year (0: its final table), the top {@code places} clubs of the table, leaving out the reigning champion, play a
 * {@code knockout} (1 v 4, 2 v 3, then the final) or a single {@code roundRobin}; its winner meets the champion over
 * {@code finalLegs} legs (a level aggregate is played again, up to {@code finalReplays} replays of the same legs, before
 * extra time and kicks decide) and the edition's champion is the winner of that final. {@code champion} says which champion
 * waits for the final: {@code previous} (the league's champion of the season before; {@code holder} is history's, for a
 * world with no such table, D17) or {@code current} (the top of the table the entrants are read from). A
 * {@code PLAYOFF} edge naming the competition reads its winner ({@link Qualification}). No league, club or year is
 * named in Java: the block says all of it.
 *
 * <pre>
 * "miniTournaments": [ { "from": "1968", "until": "1969", "league": "liga-mendocina-primera", "afterRound": 15,
 *     "places": 4, "champion": "previous", "format": "knockout", "finalLegs": 2, "holder": "..." } ]
 * </pre>
 */
public record MiniTournament(String competition, int from, int until, String league, int afterRound, int places,
        String champion, String format, int finalLegs, String holder, int finalReplays) {

    public static final String KNOCKOUT = "knockout";
    public static final String ROUND_ROBIN = "roundRobin";
    /** the champion of the league's season before waits for the final */
    public static final String PREVIOUS = "previous";
    /** the top of the table the entrants are read from waits for the final */
    public static final String CURRENT = "current";

    /** true when the entrants are read mid-season (a round of the table), false for the final table */
    public boolean midSeason() {
        return afterRound > 0;
    }

    /** true when the champion who waits is the season before's */
    public boolean previousChampion() {
        return !CURRENT.equals(champion);
    }

    /** The block of the competition covering {@code year}, or null (no data, no block). */
    public static MiniTournament at(String competition, int year) {
        for (MiniTournament m : of(competition)) {
            if (year >= m.from() && year <= m.until()) {
                return m;
            }
        }
        return null;
    }

    /** Every competition's block covering {@code year}, in data order. */
    public static List<MiniTournament> all(int year) {
        List<MiniTournament> out = new ArrayList<>();
        GameData data = data();
        if (data == null) {
            return out;
        }
        for (DataRecord r : data.records(GameData.COMPETITION, null)) {
            if (r.raw("miniTournaments") == null) {
                continue;
            }
            MiniTournament m = at(r.id(), year);
            if (m != null) {
                out.add(m);
            }
        }
        return out;
    }

    /** The competition's blocks, in data order (empty without data). */
    public static List<MiniTournament> of(String competition) {
        List<MiniTournament> out = new ArrayList<>();
        GameData data = data();
        DataRecord c = data != null && competition != null ? data.get(GameData.COMPETITION, competition) : null;
        JsonValue blocks = c != null ? c.raw("miniTournaments") : null;
        for (JsonValue b = blocks != null && blocks.isArray() ? blocks.child : null; b != null; b = b.next) {
            out.add(parse(competition, b));
        }
        return out;
    }

    /** One block from its JSON. */
    public static MiniTournament parse(String competition, JsonValue b) {
        int from = TieRules.seasonYear(b.getString("from", null));
        String until = b.getString("until", null);
        return new MiniTournament(competition, from, until != null ? TieRules.seasonYear(until) : Integer.MAX_VALUE,
                b.getString("league", null), b.getInt("afterRound", 0), Math.max(2, b.getInt("places", 4)),
                b.getString("champion", PREVIOUS), b.getString("format", KNOCKOUT), Math.max(1, b.getInt("finalLegs", 2)),
                b.getString("holder", null), Math.max(0, Math.min(2, b.getInt("finalReplays", 0))));
    }

    private static GameData data() {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        return db != null ? db.getGameData() : null;
    }
}
