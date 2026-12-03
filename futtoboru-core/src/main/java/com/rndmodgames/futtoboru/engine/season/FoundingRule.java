package com.rndmodgames.futtoboru.engine.season;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.SerializationException;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ALL-01b: the rule by which a league is founded during the game (the Football Alliance, May 1889). A rule input, not
 * play data (D17): the sourced list of clubs invited, the earliest day, the chairs and the minimum to go ahead. Who
 * accepts, who fills the empty chairs and whether the league is founded at all come from the save.
 * <p>
 * Read from the competition record in the game data when it carries {@code foundingInvitations} (ALL-01g, from 16 Dec),
 * else from the classpath rule {@code rules/<id>.json} (outside the frozen {@code gamedata/core}, D42).
 *
 * @param dataId the league's competition data id
 * @param name the league's name
 * @param level its level (2: below the Football League)
 * @param from the earliest founding day
 * @param afterDays days after the League's annual meeting before the invitations go out (placeholder)
 * @param replyDays days the invited clubs have to answer before the founding meeting (placeholder)
 * @param chairs the clubs the league wants
 * @param minimum below this the founding lapses (placeholder)
 * @param invitations club data ids invited, in order
 */
public record FoundingRule(String dataId, String name, int level, LocalDate from, int afterDays, int replyDays,
        int chairs, int minimum, List<String> invitations) {

    /** The Football Alliance's data id. */
    public static final String ALLIANCE = "football-alliance";

    static final String PATH_PREFIX = "rules/";

    public FoundingRule {
        invitations = List.copyOf(invitations);
    }

    private static volatile FoundingRule alliance;

    /** @return the Alliance's founding rule (game data first, then the classpath rule), or null when neither has one */
    public static FoundingRule alliance(GameData data) {
        if (data != null) {
            DataRecord record = data.get(GameData.COMPETITION, ALLIANCE);
            if (record != null && record.has("foundingInvitations")) {
                return fromRecord(record);
            }
        }
        FoundingRule r = alliance;
        if (r == null) {
            r = load(ALLIANCE);
            alliance = r;
        }
        return r;
    }

    private static FoundingRule fromRecord(DataRecord record) {
        JsonValue root = new JsonValue(JsonValue.ValueType.object);
        for (String f : new String[] { "name", "level", "founded", "foundedFrom", "foundingAfterDays", "replyDays",
                "chairs", "minimumClubs", "foundingInvitations" }) {
            JsonValue v = record.raw(f);
            if (v != null) {
                root.addChild(f, copy(v));
            }
        }
        return parse(record.id(), root);
    }

    private static JsonValue copy(JsonValue v) {
        return new JsonReader().parse(v.toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json));
    }

    private static FoundingRule load(String id) {
        String path = PATH_PREFIX + id + ".json";
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        ClassLoader loader = cl != null ? cl : FoundingRule.class.getClassLoader();
        try (InputStream in = loader.getResourceAsStream(path)) {
            if (in == null) {
                Log.warn(Log.DATA_LOADING, "FoundingRule", "No " + path + ": no founding");
                return null;
            }
            return parse(id, new JsonReader().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8)));
        } catch (IOException | SerializationException | IllegalArgumentException e) {
            Log.warn(Log.DATA_LOADING, "FoundingRule", "Bad " + path + " (" + e.getMessage() + "): no founding");
            return null;
        }
    }

    /** Parses a rule (fields may be plain or {@code {"value": ...}}). */
    static FoundingRule parse(String id, JsonValue root) {
        List<String> ids = new ArrayList<>();
        JsonValue inv = root.get("foundingInvitations");
        JsonValue list = inv != null && inv.isObject() ? inv.get("ids") : inv;
        for (JsonValue v = list != null ? list.child : null; v != null; v = v.next) {
            if (v.isString()) {
                ids.add(v.asString());
            }
        }
        String from = text(root.get("foundedFrom"), null);
        if (from == null) {
            String month = text(root.get("founded"), "1889-05");
            from = month.length() == 7 ? month + "-01" : month;
        }
        return new FoundingRule(id, root.getString("name", "Football Alliance"), root.getInt("level", 2),
                LocalDate.parse(from), number(root.get("foundingAfterDays"), 7), number(root.get("replyDays"), 7),
                number(root.get("chairs"), 12), number(root.get("minimumClubs"), 6), ids);
    }

    private static int number(JsonValue v, int def) {
        if (v == null) {
            return def;
        }
        JsonValue n = v.isObject() ? v.get("value") : v;
        return n != null && n.isNumber() ? n.asInt() : def;
    }

    private static String text(JsonValue v, String def) {
        if (v == null) {
            return def;
        }
        JsonValue s = v.isObject() ? v.get("value") : v;
        return s != null && s.isString() ? s.asString() : def;
    }
}
