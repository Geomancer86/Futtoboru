package com.rndmodgames.futtoboru.system.data;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * CONT-01 (CONTINENTAL_CUPS 2.1, D75): the cross-border club competitions, one {@code continental/<id>.json} per
 * competition in every pack (a later pack's file of the same id replaces it). History only: each edition may hold its
 * final (winner, runner-up, score, venue); no entries, no fixtures yet. CONT-03: {@link #organiser} resolves the
 * organising body (a confederation such as UEFA or CONMEBOL) through the era bodies. Schema checked by
 * {@code tools/data/validate.py}; nothing in gameplay reads it yet.
 */
public final class ContinentalCompetitions {

    /** The final of an edition, as history: names as printed, the winner's goals first. */
    public record Final(LocalDate date, String winner, String runnerUp, String score, boolean extraTime, String venue,
            String city) {
    }

    /** One edition, keyed by the competition's own season ({@code 1965-66} for UEFA, {@code 1966} for CONMEBOL). */
    public record Edition(String season, Final fin, String confidence, List<String> sources) {
    }

    /**
     * One competition. Scope is one of {@code continents}, {@code countries} (ids) or {@code holdersOf} (competition
     * ids); the other two are empty. {@code kind}: playable, ai or news. CONT-04: {@code seasonKey} says how its
     * editions are keyed (split {@code 1965-66} or calendar {@code 1966}), see {@link ContinentalSeasonKeys}.
     */
    public record Competition(String id, String name, String organiser, List<String> continents,
            List<String> countries, List<String> holdersOf, String kind, String from,
            ContinentalSeasonKeys.Kind seasonKey, List<Edition> editions, String confidence) {

        /** The edition of {@code season}, or null. */
        public Edition edition(String season) {
            for (Edition e : editions) {
                if (e.season().equals(season)) {
                    return e;
                }
            }
            return null;
        }
    }

    public static final ContinentalCompetitions EMPTY = new ContinentalCompetitions(Map.of());

    private final Map<String, Competition> byId;

    private ContinentalCompetitions(Map<String, Competition> byId) {
        this.byId = byId;
    }

    /** Every competition, in load order (a replaced one keeps its first place). */
    public List<Competition> all() {
        return new ArrayList<>(byId.values());
    }

    /** The competition {@code id}, or null. */
    public Competition get(String id) {
        return id == null ? null : byId.get(id);
    }

    /**
     * CONT-03: the body that organises competition {@code id} (era/bodies.json, e.g. {@code uefa} of kind
     * {@code confederation}), or null when the competition, the bodies or the body are missing.
     */
    public LivingHistoryData.Body organiser(String id, LivingHistoryData bodies) {
        Competition c = get(id);
        return c == null || bodies == null ? null : bodies.body(c.organiser());
    }

    /** Parses the continental files in load order; throws on a malformed file (GameData reports it). */
    public static ContinentalCompetitions parse(List<String> files) {
        Map<String, Competition> out = new LinkedHashMap<>();
        for (String text : files) {
            Competition c = competition(new JsonReader().parse(text));
            out.put(c.id(), c);
        }
        return new ContinentalCompetitions(Collections.unmodifiableMap(out));
    }

    private static Competition competition(JsonValue v) {
        String id = v.getString("id");
        JsonValue scope = v.get("scope");
        List<Edition> editions = new ArrayList<>();
        JsonValue eds = v.get("editions");
        for (JsonValue e = eds == null ? null : eds.child; e != null; e = e.next) {
            JsonValue f = e.get("final");
            Final fin = f == null ? null
                    : new Final(LocalDate.parse(f.getString("date")), f.getString("winner"), f.getString("runnerUp"),
                            f.getString("score"), f.getBoolean("extraTime", false), f.getString("venue", null),
                            f.getString("city", null));
            editions.add(new Edition(e.getString("season"), fin, e.getString("confidence", null),
                    strings(e.get("sources"))));
        }
        return new Competition(id, v.getString("name"), v.getString("organiser"),
                strings(scope == null ? null : scope.get("continents")),
                strings(scope == null ? null : scope.get("countries")),
                strings(scope == null ? null : scope.get("holdersOf")), v.getString("kind"), v.getString("from"),
                ContinentalSeasonKeys.Kind.parse(v.getString("seasonKey", null), v.getString("from")),
                Collections.unmodifiableList(editions), v.getString("confidence", null));
    }

    private static List<String> strings(JsonValue list) {
        List<String> out = new ArrayList<>();
        for (JsonValue x = list == null ? null : list.child; x != null; x = x.next) {
            out.add(x.asString());
        }
        return Collections.unmodifiableList(out);
    }
}
