package com.rndmodgames.futtoboru.engine.discipline;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.SerializationException;

/**
 * ARGD-11 (D87): the disciplinary body of a country and the sanction formulae its notices printed, as dated data
 * ({@code discipline/<country id>.json} on the classpath; Argentina's is the "Tribunal de Penas de la AFA", quoted in
 * Spanish as period colour). A country with no file has none: the letters keep the Football Association's wording
 * (England unchanged). No country or year lives in code (D80).
 */
public final class DisciplineBodies {

    private static final String PATH = "discipline/%s.json";
    private static final Map<String, DisciplineBodies> CACHE = new ConcurrentHashMap<>();
    private static final DisciplineBodies NONE = new DisciplineBodies(null, 0, 0, Map.of());

    private final String name;
    private final int from;
    private final int to;
    private final Map<String, String> formulae;

    private DisciplineBodies(String name, int from, int to, Map<String, String> formulae) {
        this.name = name;
        this.from = from;
        this.to = to;
        this.formulae = formulae;
    }

    /** @return the country's body and formulae, or an empty one ({@link #appliesIn} always false) */
    public static DisciplineBodies forCountry(String countryId) {
        if (countryId == null || !countryId.matches("[a-z0-9-]+")) {
            return NONE;
        }
        return CACHE.computeIfAbsent(countryId, DisciplineBodies::read);
    }

    private static DisciplineBodies read(String id) {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        ClassLoader loader = cl != null ? cl : DisciplineBodies.class.getClassLoader();
        try (InputStream in = loader.getResourceAsStream(String.format(PATH, id))) {
            if (in == null) {
                return NONE;
            }
            JsonValue root = new JsonReader().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            JsonValue body = root.get("body");
            Map<String, String> f = new LinkedHashMap<>();
            JsonValue list = root.get("formulae");
            for (JsonValue v = list != null ? list.child : null; v != null; v = v.next) {
                f.put(v.name, v.getString("text", ""));
            }
            return body == null ? NONE
                    : new DisciplineBodies(body.getString("name", null), body.getInt("from", 0), body.getInt("to", 0), f);
        } catch (IOException | SerializationException e) {
            return NONE;
        }
    }

    /** @return true when this country has a body that sat in {@code year} */
    public boolean appliesIn(int year) {
        return name != null && year >= from && year <= to;
    }

    /** @return the body's name as printed (Spanish) */
    public String name() {
        return name;
    }

    /** @return the formula of a sanction kind with {@code {key}} placeholders filled from {@code args} (key, value pairs); null if none */
    public String formula(String kind, String... args) {
        String text = formulae.get(kind);
        if (text == null) {
            return null;
        }
        for (int i = 0; i + 1 < args.length; i += 2) {
            text = text.replace("{" + args[i] + "}", args[i + 1]);
        }
        return text;
    }
}
