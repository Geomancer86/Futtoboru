package com.rndmodgames.futtoboru.engine.committee;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.system.Log;

/**
 * FIX-ARGREV-01: the trades the generated men of a body follow, per country and dated:
 * {@code trades/<country id>.json} on the classpath, placeholder data (D30) outside the frozen core pack, like
 * {@code officials/<country>.json}. Each period has {@code from}/{@code to} years (either may be absent) and the trade
 * ids; the label of a trade is the bundle key {@code committee_occupation_<id>}. A country with no file, or no period
 * on the year, has no list here: the caller keeps its default trades.
 */
public final class CommitteeTrades {

    private record Period(int from, int to, List<String> trades) {
    }

    private static final Map<String, List<Period>> BY_COUNTRY = new ConcurrentHashMap<>();

    private CommitteeTrades() {
    }

    /** @return the trade ids of the country on that year, or an empty list when the data has none */
    public static List<String> tradesOf(String countryId, int year) {
        if (countryId == null || !countryId.matches("[a-z0-9-]+")) {
            return List.of();
        }
        for (Period p : BY_COUNTRY.computeIfAbsent(countryId, CommitteeTrades::read)) {
            if (year >= p.from() && year <= p.to()) {
                return p.trades();
            }
        }
        return List.of();
    }

    private static List<Period> read(String countryId) {
        List<Period> out = new ArrayList<>();
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        ClassLoader loader = cl != null ? cl : CommitteeTrades.class.getClassLoader();
        try (InputStream in = loader.getResourceAsStream("trades/" + countryId + ".json")) {
            if (in == null) {
                return out;
            }
            JsonValue root = new JsonReader().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            for (JsonValue v = root.get("periods") != null ? root.get("periods").child : null; v != null; v = v.next) {
                List<String> ids = new ArrayList<>();
                for (JsonValue t = v.get("trades") != null ? v.get("trades").child : null; t != null; t = t.next) {
                    ids.add(t.asString());
                }
                if (!ids.isEmpty()) {
                    out.add(new Period(v.getInt("from", Integer.MIN_VALUE), v.getInt("to", Integer.MAX_VALUE), List.copyOf(ids)));
                }
            }
        } catch (IOException | RuntimeException e) {
            Log.warn(Log.DATA_LOADING, "CommitteeTrades", "Bad trades/" + countryId + ".json (" + e.getMessage() + ")");
        }
        return out;
    }
}
