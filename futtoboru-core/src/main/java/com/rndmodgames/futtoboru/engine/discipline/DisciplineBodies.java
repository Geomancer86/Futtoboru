package com.rndmodgames.futtoboru.engine.discipline;

import java.util.LinkedHashMap;
import java.util.Map;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ARGD-11 (D87): the disciplinary body of a country and the sanction formulae its notices printed, as dated data
 * ({@code gamedata/core/discipline/bodies.json}; Argentina's is the "Tribunal de Penas de la AFA", quoted in
 * Spanish as period colour). A country with no row has none: the letters keep the Football Association's wording
 * (England unchanged). No country or year lives in code (D80).
 */
public final class DisciplineBodies {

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

    /** @return the country's body and formulae (data {@code discipline/bodies.json}), or an empty one ({@link #appliesIn} always false) */
    public static DisciplineBodies forCountry(String countryId) {
        if (countryId == null) {
            return NONE;
        }
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        GameData data = db != null ? db.getGameData() : null;
        if (data == null) {
            data = GameData.loadDefault();
        }
        for (DataRecord r : data.all(GameData.DISCIPLINE_BODY)) {
            if (countryId.equals(r.ref("country"))) {
                return of(r);
            }
        }
        return NONE;
    }

    private static DisciplineBodies of(DataRecord r) {
        Map<String, String> f = new LinkedHashMap<>();
        JsonValue list = r.raw("formulae");
        for (JsonValue v = list != null ? list.child : null; v != null; v = v.next) {
            f.put(v.getString("kind", ""), v.getString("text", ""));
        }
        Integer from = r.integer("from");
        Integer until = r.integer("until");
        return new DisciplineBodies(r.str("name"), from != null ? from : 0, until != null ? until : 0, f);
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
