package com.rndmodgames.futtoboru.engine.season;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.SerializationException;
import com.rndmodgames.futtoboru.system.Log;

/**
 * ALL-01c: a league's rule file on the classpath ({@code rules/<id>.json}, outside the frozen {@code gamedata/core},
 * D42): the rule a league founded in play follows until its competition record reaches core (ALL-01g). Fields may be
 * plain or {@code {"value": ...}} (the staging form, with confidence and note). Read once per id.
 */
final class RuleFile {

    private static final JsonValue NONE = new JsonValue(JsonValue.ValueType.nullValue);
    private static final Map<String, JsonValue> CACHE = new ConcurrentHashMap<>();

    private RuleFile() {
    }

    /** @return the rule file of a competition data id, or null when there is none */
    static JsonValue of(String dataId) {
        if (dataId == null) {
            return null;
        }
        JsonValue v = CACHE.computeIfAbsent(dataId, RuleFile::load);
        return v == NONE ? null : v;
    }

    private static JsonValue load(String id) {
        String path = FoundingRule.PATH_PREFIX + id + ".json";
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        ClassLoader loader = cl != null ? cl : RuleFile.class.getClassLoader();
        try (InputStream in = loader.getResourceAsStream(path)) {
            if (in == null) {
                return NONE;
            }
            return new JsonReader().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException | SerializationException | IllegalArgumentException e) {
            Log.warn(Log.DATA_LOADING, "RuleFile", "Bad " + path + " (" + e.getMessage() + ")");
            return NONE;
        }
    }

    private static JsonValue value(JsonValue root, String field) {
        JsonValue v = root != null ? root.get(field) : null;
        if (v != null && v.isObject()) {
            v = v.get("value");
        }
        return v == null || v.isNull() ? null : v;
    }

    static Integer integer(JsonValue root, String field) {
        JsonValue v = value(root, field);
        return v != null && v.isNumber() ? v.asInt() : null;
    }

    static BigDecimal decimal(JsonValue root, String field) {
        JsonValue v = value(root, field);
        if (v == null || !v.isNumber()) {
            return null;
        }
        return v.isLong() ? BigDecimal.valueOf(v.asLong()) : BigDecimal.valueOf(v.asDouble());
    }

    static String text(JsonValue root, String field) {
        JsonValue v = value(root, field);
        return v != null && v.isString() ? v.asString() : null;
    }
}
