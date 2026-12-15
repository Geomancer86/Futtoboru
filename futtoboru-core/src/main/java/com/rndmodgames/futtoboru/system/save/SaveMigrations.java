package com.rndmodgames.futtoboru.system.save;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.UnaryOperator;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.language.LanguageSkill;
import com.rndmodgames.futtoboru.engine.country.CountryContext;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.LanguageData;
import com.rndmodgames.futtoboru.system.generators.LanguageGenerator;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;

/**
 * Save migrations (P2-5, the DarkBlade pattern): one step per save version, each turns the JSON tree of a version
 * {@code n} save into a version {@code n + 1} tree, before any object is read. Steps are never removed: a save of
 * any supported version climbs the steps up to {@link SaveCodec#SAVE_VERSION}.
 *
 * Version 1 is the first versioned format; v0.4 saves (no {@code saveVersion}) are not migrated (decision D15).
 * To change the format: raise {@link SaveCodec#SAVE_VERSION}, add the step {@code old -> old + 1} here, and keep the
 * real old saves under {@code src/test/resources/saves/} loading in the tests.
 */
public final class SaveMigrations {

    /** from version -> step to the next version. */
    private static final Map<Integer, UnaryOperator<JsonValue>> STEPS = new TreeMap<>();
    static {
        STEPS.put(1, SaveMigrations::addPositionAndDribbling);
        STEPS.put(2, SaveMigrations::addLanguages);
        STEPS.put(3, SaveMigrations::addFootballIq);
        // SAVE-RED: v4 -> v5 changes no field; the load switches a v4 career to the ECS engine (EngineSwitch)
        STEPS.put(4, UnaryOperator.identity());
        STEPS.put(5, SaveMigrations::addTactics);
        // CAREER-02: v6 -> v7 adds the optional Person.fameLog; the fame backfill runs after the load (SaveCodec)
        STEPS.put(6, UnaryOperator.identity());
        STEPS.put(7, SaveMigrations::addBodies);
        // ECO-05: v8 -> v9 tags each club with its book money and turns an Argentine club's books into pesos once
        STEPS.put(8, root -> com.rndmodgames.futtoboru.engine.finances.BookMoney.migrate(root,
                DatabaseLoader.getInstance().getGameData()));
        // ECO-11: v9 -> v10 turns a club's committee wage band into its book money (its terms are in it now)
        STEPS.put(9, root -> com.rndmodgames.futtoboru.engine.finances.BookMoney.migrateTerms(root,
                DatabaseLoader.getInstance().getGameData()));
        // MGR-03b: v10 -> v11 adds the optional Club.rung and Person.contractTitle; the legacy manager's title, the
        // latch and the titles are given after the load (TopPost.ensure, SaveCodec)
        STEPS.put(10, UnaryOperator.identity());
        // RG-4: v11 -> v12 adds game.regenProfiles; an older save has none, so the load builds it from source A
        // (RegenProfiles.ensure, SaveCodec) from the men the save holds
        STEPS.put(11, UnaryOperator.identity());
        // DC-02 (D80): v12 -> v13 gives every league, club and domestic competition without a country England's
        STEPS.put(12, SaveMigrations::addCountries);
        // SUCC-05 (D83): v13 -> v14 adds the optional Person.family; the owner's family is backfilled after the load
        // (FamilyLife.backfill, SaveCodec)
        STEPS.put(13, UnaryOperator.identity());
        // NAT-08 (D88): v14 -> v15 adds the optional game.tournaments; an edition under way on the save's day keeps
        // the seeded model, marked after the load (TournamentState.legacy, SaveCodec)
        STEPS.put(14, UnaryOperator.identity());
        // NAT-14a (D88): v15 -> v16 adds the optional game.nationalPost (the player's national post); an older save
        // holds none, so nothing changes: its career goes on with its club as before
        STEPS.put(15, UnaryOperator.identity());
        // ASM-10 (D89): v16 -> v17 adds the optional game.politics (presidency, agenda, executive motions); an older
        // save holds none and plays on: the state is made when the player first stands for a presidency
        STEPS.put(16, UnaryOperator.identity());
        // ASM-22 (D89): v17 -> v18 adds the optional exposure ledger to game.politics (temptations, exposure,
        // exposureDue, exposed, advisorMoods); an older save holds none, so its president starts with a clean ledger
        STEPS.put(17, UnaryOperator.identity());
        // NAT-ARG67 (D88): v18 -> v19 adds the optional game.cappedHolder (the holding club of the sourced capped men);
        // an older save holds none and the holder is made lazily the first day a side's sourced pool needs it
        STEPS.put(18, UnaryOperator.identity());
        // BRIEF-01: v19 -> v20 adds the optional game.signingBriefs (the signing briefs filed with a club's fee holder);
        // an older save holds none
        STEPS.put(19, UnaryOperator.identity());
        // SIGN-FIX-04: v20 -> v21 adds the optional game.bidTalks (bid forms and agreed fees awaiting terms, once
        // static memory); an older save holds none and its forms open fresh
        STEPS.put(20, UnaryOperator.identity());
        // SIGN-FOLLOW: v21 -> v22 adds the optional game.signingSteps (the Signing views' steps and drafts, once static
        // memory); an older save holds none and its views open at the Target step
        STEPS.put(21, UnaryOperator.identity());
        // ASM-23 (D89): v22 -> v23 adds the optional consequences ledger to game.politics; an older save holds none
        STEPS.put(22, UnaryOperator.identity());
        // ASM-24 (D89): v23 -> v24 adds the optional clean-tools ledger to game.politics; an older save holds none
        STEPS.put(23, UnaryOperator.identity());
    }

    private SaveMigrations() {
    }

    /** @return the steps (read-only), for tests */
    public static Map<Integer, UnaryOperator<JsonValue>> steps() {
        return Collections.unmodifiableMap(STEPS);
    }

    /**
     * Climbs a save tree from {@code version} to {@code target}.
     *
     * @return the migrated tree (its {@code saveVersion} updated), or null when a step is missing
     */
    public static JsonValue migrate(JsonValue root, int version, int target) {
        JsonValue tree = root;
        for (int v = version; v < target; v++) {
            UnaryOperator<JsonValue> step = STEPS.get(v);
            if (step == null) {
                return null;
            }
            tree = step.apply(tree);
            JsonValue sv = tree.get(SaveCodec.SAVE_VERSION_FIELD);
            if (sv != null) {
                sv.set(v + 1, null);
            }
        }
        return tree;
    }

    /**
     * v1 -> v2 (E-01): every player gets {@code dribbling} (the squad's sourced value, else derived from his saved
     * attributes exactly as a new game derives it) and, when the data has one, {@code position} (his club's squad
     * entry). The random attributes stay as saved.
     */
    static JsonValue addPositionAndDribbling(JsonValue root) {
        GameData data = DatabaseLoader.getInstance().getGameData();
        Map<Long, String> personDataId = new HashMap<>();
        for (JsonValue p = child(root, "persons"); p != null; p = p.next) {
            if (p.has("id") && p.has("dataId")) {
                personDataId.put(p.getLong("id"), p.getString("dataId"));
            }
        }
        Map<Long, DataRecord> squadOfPlayer = new HashMap<>();
        if (data != null) {
            for (JsonValue c = child(root, "clubs"); c != null; c = c.next) {
                DataRecord squad = c.has("dataId") ? data.squadOf(c.getString("dataId")) : null;
                for (JsonValue id = squad == null ? null : child(c, "players"); id != null; id = id.next) {
                    if (id.isLong()) {
                        squadOfPlayer.put(id.asLong(), squad);
                    }
                }
            }
        }
        for (JsonValue p = child(root, "players"); p != null; p = p.next) {
            Long id = p.has("id") ? p.getLong("id") : null;
            Long personId = p.has("person") && p.get("person").isLong() ? p.getLong("person") : null;
            DataRecord squad = id == null ? null : squadOfPlayer.get(id);
            String person = data == null || personId == null ? null
                    : data.resolve(GameData.PERSON, personDataId.get(personId));
            if (!p.has("dribbling")) {
                Integer sourced = squad == null || person == null ? null : data.squadDribbling(squad).get(person);
                float value = sourced != null ? sourced
                        : PlayerAttributeGenerator.deriveDribbling(attr(p, "dexterity"), attr(p, "acceleration"),
                                attr(p, "trickShots"), attr(p, "speed"));
                p.addChild("dribbling", new JsonValue((long) value));
            }
            if (!p.has("position") && squad != null && person != null) {
                Position pos = data.squadPositions(squad).get(person);
                if (pos != null) {
                    p.addChild("position", new JsonValue(pos.name()));
                }
            }
        }
        return root;
    }

    /**
     * v2 -> v3 (R-11a): every person gets {@code languages}, {@code homeLanguage}, {@code birthArea} and
     * {@code parentsOrigin}, generated exactly as a new game generates them: on the person's own fork of the game's
     * database stream ({@code seeded(seed).fork("database").fork(LanguageGenerator.streamName(person))}), from his
     * saved country and birth date. A save without a seed is left as it is (the load fills the gap afterwards).
     */
    static JsonValue addLanguages(JsonValue root) {
        return addLanguages(root, DatabaseLoader.getInstance().getLanguageData(), DatabaseLoader.getInstance().getGameData());
    }

    /** The v2 -> v3 step with the data given (public for tests). */
    public static JsonValue addLanguages(JsonValue root, LanguageData languages, GameData data) {
        JsonValue seed = root.has("game") ? root.get("game").get("seed") : null;
        if (languages == null || seed == null || !seed.isLong()) {
            return root;
        }
        RandomSource database = RandomSource.seeded(seed.asLong()).fork("database");
        for (JsonValue p = child(root, "persons"); p != null; p = p.next) {
            if (p.has("languages") && p.get("languages").size > 0) {
                continue;
            }
            Person person = new Person();
            person.setDataId(p.getString("dataId", null));
            person.setId(p.has("id") && p.get("id").isLong() ? p.getLong("id") : null);
            person.setName(p.getString("name", null));
            person.setLastname(p.getString("lastname", null));
            String born = p.has("birthDate") && p.get("birthDate").isString() ? p.getString("birthDate") : null;
            person.setBirthDate(born == null ? null : java.time.LocalDateTime.parse(born));
            String country = p.has("country") && p.get("country").isString() ? p.getString("country") : null;
            if (country != null) {
                // the generator needs only the data id (no database lookup before the load rebuilds it)
                com.rndmodgames.futtoboru.data.Country c = new com.rndmodgames.futtoboru.data.Country();
                c.setDataId(country);
                person.setCountry(c);
            }
            LanguageGenerator.assign(person, languages, data, database);
            if (p.has("languages")) {
                p.remove("languages");
            }
            JsonValue list = new JsonValue(JsonValue.ValueType.array);
            for (LanguageSkill s : person.getLanguages()) {
                JsonValue o = new JsonValue(JsonValue.ValueType.object);
                o.addChild("language", new JsonValue(s.getLanguage()));
                o.addChild("speak", new JsonValue(s.getSpeak()));
                o.addChild("understand", new JsonValue(s.getUnderstand()));
                o.addChild("readWrite", new JsonValue(s.getReadWrite()));
                list.addChild(o);
            }
            p.addChild("languages", list);
            put(p, "homeLanguage", person.getHomeLanguage());
            put(p, "birthArea", person.getBirthArea());
            put(p, "parentsOrigin", person.getParentsOrigin());
        }
        return root;
    }

    /**
     * v3 -> v4 (FUT-03 IQ-02): every player gets {@code footballIq}, the squad's sourced value where the data has
     * one, else derived from his saved perception, positioning, teamwork and concentration exactly as a new game
     * derives it. No dice: the random stream and every other attribute stay as saved.
     */
    static JsonValue addFootballIq(JsonValue root) {
        return addFootballIq(root, DatabaseLoader.getInstance().getGameData());
    }

    /** The v3 -> v4 step with the data given (public for tests; null data = derive every value). */
    public static JsonValue addFootballIq(JsonValue root, GameData data) {
        Map<Long, String> personDataId = new HashMap<>();
        for (JsonValue p = child(root, "persons"); p != null; p = p.next) {
            if (p.has("id") && p.has("dataId") && p.get("dataId").isString()) {
                personDataId.put(p.getLong("id"), p.getString("dataId"));
            }
        }
        Map<Long, DataRecord> squadOfPlayer = new HashMap<>();
        if (data != null) {
            for (JsonValue c = child(root, "clubs"); c != null; c = c.next) {
                DataRecord squad = c.has("dataId") && c.get("dataId").isString() ? data.squadOf(c.getString("dataId")) : null;
                for (JsonValue id = squad == null ? null : child(c, "players"); id != null; id = id.next) {
                    if (id.isLong()) {
                        squadOfPlayer.put(id.asLong(), squad);
                    }
                }
            }
        }
        Map<DataRecord, Map<String, Integer>> sourcedBySquad = new HashMap<>();
        for (JsonValue p = child(root, "players"); p != null; p = p.next) {
            if (p.has("footballIq")) {
                continue;
            }
            Long id = p.has("id") && p.get("id").isLong() ? p.getLong("id") : null;
            Long personId = p.has("person") && p.get("person").isLong() ? p.getLong("person") : null;
            DataRecord squad = id == null ? null : squadOfPlayer.get(id);
            String person = data == null || personId == null ? null
                    : data.resolve(GameData.PERSON, personDataId.get(personId));
            Integer sourced = squad == null || person == null ? null
                    : sourcedBySquad.computeIfAbsent(squad, data::squadFootballIq).get(person);
            float value = sourced != null ? sourced
                    : PlayerAttributeGenerator.deriveFootballIq(attr(p, "perception"), attr(p, "positioning"),
                            attr(p, "teamwork"), attr(p, "concentration"));
            p.addChild("footballIq", new JsonValue((long) value));
        }
        return root;
    }

    /**
     * v5 -> v6 (TAC-01): every club with a standing team sheet gets a tactic library of one tactic, the plain tactic of
     * that sheet ({@code Tactic.fromLegacy}: its shape, and the "dribbling" passing game for a dribbling side), id
     * {@code default}, in force, and the sheet carries a copy of it. The sheet's shape and style stay as saved (they are
     * what the tactic derives), so the club plays exactly as before. Frozen match sheets are left as they are (a sheet
     * without a tactic plays the plain tactic of its shape and style). No dice.
     */
    static JsonValue addTactics(JsonValue root) {
        for (JsonValue c = child(root, "clubs"); c != null; c = c.next) {
            JsonValue sheet = c.get("teamSheet");
            if (sheet == null || !sheet.isObject() || c.has("tactics")) {
                continue;
            }
            String shape = sheet.has("shape") && sheet.get("shape").isString() ? sheet.getString("shape") : null;
            boolean dribbling = "DRIBBLING".equals(sheet.getString("style", null));
            JsonValue list = new JsonValue(JsonValue.ValueType.array);
            list.addChild(legacyTactic(shape, dribbling));
            c.addChild("tactics", list);
            c.addChild("activeTacticId", new JsonValue(Tactic.DEFAULT_ID));
            if (!sheet.has("tactic")) {
                sheet.addChild("tactic", legacyTactic(shape, dribbling));
            }
        }
        return root;
    }

    /** The JSON of {@code Tactic.fromLegacy(DEFAULT_ID, shape, style, null)}. */
    private static JsonValue legacyTactic(String shape, boolean dribbling) {
        JsonValue t = new JsonValue(JsonValue.ValueType.object);
        t.addChild("id", new JsonValue(Tactic.DEFAULT_ID));
        if (shape != null) {
            t.addChild("shape", new JsonValue(shape));
        }
        if (dribbling) {
            JsonValue settings = new JsonValue(JsonValue.ValueType.object);
            settings.addChild(Tactic.PASSING, new JsonValue("dribbling"));
            t.addChild("settings", settings);
        }
        return t;
    }

    private static void put(JsonValue o, String field, String value) {
        if (o.has(field)) {
            o.remove(field);
        }
        if (value != null) {
            o.addChild(field, new JsonValue(value));
        }
    }

    /**
     * v7 -> v8 (C2-04, COMPETITIONS_V2 §4.3): the game gets {@code bodies}, its governing bodies, built from the one
     * body an older save holds: {@code [mainAuthority]} (its runtime id), with every league it lists, in the same
     * order, so {@code Leagues.all} sees the same leagues as before and the career plays on identically. A save without
     * a main authority gets an empty list; a tree that already has {@code bodies} is left as it is.
     */
    static JsonValue addBodies(JsonValue root) {
        JsonValue game = root == null ? null : root.get("game");
        if (game == null || !game.isObject() || game.has("bodies")) {
            return root;
        }
        JsonValue list = new JsonValue(JsonValue.ValueType.array);
        JsonValue main = game.get("mainAuthority");
        if (main != null && main.isLong()) {
            list.addChild(new JsonValue(main.asLong()));
        }
        game.addChild("bodies", list);
        return root;
    }

    /**
     * v12 -> v13 (DC-02, D80): every league, club and domestic competition carries its country. A league without a
     * {@code country} gets its calendar country ({@code countryDataId}), else {@link CountryContext#LEGACY_COUNTRY}; a
     * club without one gets the legacy country; a competition without a {@code countryId} (and not continental) gets
     * its data record's country, else (no record: one made in play) the legacy country; a record of no country (an
     * international tournament) stays without. England was the only country that could be missing before. No dice.
     */
    static JsonValue addCountries(JsonValue root) {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        GameData data = db != null ? db.getGameData() : null;
        return addCountries(root, id -> {
            com.rndmodgames.futtoboru.data.Country c = db != null ? db.getCountryByDataId(id) : null;
            return c != null ? c.getId() : null;
        }, competition -> {
            DataRecord r = data != null && competition != null ? data.get(GameData.COMPETITION, competition) : null;
            return r == null ? CountryContext.LEGACY_COUNTRY : r.ref("country");
        });
    }

    /**
     * The v12 -> v13 step with its lookups given (public for tests).
     *
     * @param countryRuntimeId a country data id to its runtime id (null when unknown)
     * @param competitionCountry a competition data id (or null) to its country data id (null: a competition of no
     *            country)
     */
    public static JsonValue addCountries(JsonValue root, java.util.function.Function<String, Long> countryRuntimeId,
            java.util.function.Function<String, String> competitionCountry) {
        for (JsonValue l = child(root, "leagues"); l != null; l = l.next) {
            if (missing(l, "country")) {
                String calendar = l.has("countryDataId") && l.get("countryDataId").isString()
                        ? l.getString("countryDataId") : null;
                put(l, "country", calendar != null ? calendar : CountryContext.LEGACY_COUNTRY);
            }
        }
        for (JsonValue c = child(root, "clubs"); c != null; c = c.next) {
            if (missing(c, "country")) {
                put(c, "country", CountryContext.LEGACY_COUNTRY);
            }
        }
        for (JsonValue c = child(root, "competitions"); c != null; c = c.next) {
            if (!missing(c, "countryId") || "CONTINENTAL".equals(c.getString("kind", null))) {
                continue;
            }
            String dataId = c.has("dataId") && c.get("dataId").isString() ? c.getString("dataId") : null;
            String country = competitionCountry.apply(dataId);
            Long id = country != null ? countryRuntimeId.apply(country) : null;
            if (id != null) {
                if (c.has("countryId")) {
                    c.remove("countryId");
                }
                c.addChild("countryId", new JsonValue(id));
            }
        }
        return root;
    }

    private static boolean missing(JsonValue o, String field) {
        JsonValue v = o.get(field);
        return v == null || v.isNull();
    }

    private static JsonValue child(JsonValue v, String field) {
        JsonValue list = v == null ? null : v.get(field);
        return list == null ? null : list.child;
    }

    private static Float attr(JsonValue player, String field) {
        JsonValue v = player.get(field);
        return v == null || !v.isNumber() ? null : v.asFloat();
    }
}
