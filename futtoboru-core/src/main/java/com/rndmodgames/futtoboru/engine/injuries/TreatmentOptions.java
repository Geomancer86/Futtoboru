package com.rndmodgames.futtoboru.engine.injuries;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.engine.injuries.Treatments.Option;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * FIX-TREAT65: the treatments a club can choose on a day, from {@code gamedata/core/health/treatments.json}: each record
 * is one {@link Option} with its own words and numbers for a date range ({@code from} to {@code to}, inclusive; no
 * {@code to} = from then on) and an injury filter. The 1888 set (sponge and rest, the bone-setter, play him through
 * it) keeps the code's numbers (a record leaves a number out to use them); the code holds the same set as a fallback
 * when no data is loaded. All numbers of the later records are {@code placeholder}s (D30).
 * DC-05 (D80): a record may carry {@code countries} (the clubs' countries it is offered to; none = every country), so
 * a country's own treatments are data alone; the player's club and the AI clubs read the same scope (D31).
 */
public final class TreatmentOptions {

    /**
     * One option for an era. Null numbers use the tuned code defaults of {@link Treatments}.
     *
     * @param kinds        injury kinds it is offered for (empty: all)
     * @param kneeOnly     offered only for a knee injury
     * @param minBaseDays  offered only when the man is out at least this many days with rest
     */
    public record Spec(String id, Option option, LocalDate from, LocalDate to, String nameKey, String whyKey,
            String doneKey, String doneWrongKey, String whyRestKey, Double daysShare, Double wrongChance,
            Double wrongShare, Map<InjuryKind, Integer> feePence, Map<InjuryKind, Double> risk, Set<String> kinds,
            boolean kneeOnly, int minBaseDays, Set<String> countries) {

        boolean covers(LocalDate day) {
            return !day.isBefore(from) && (to == null || !day.isAfter(to));
        }

        /** @return true when offered to a club of that country (no scope, or an unknown country: true) */
        public boolean coversCountry(String country) {
            return countries == null || countries.isEmpty() || country == null || countries.contains(country);
        }

        /** @return true when this option is offered for that injury */
        public boolean offeredFor(InjuryKind kind, boolean knee, int baseDays) {
            return (kinds.isEmpty() || (kind != null && kinds.contains(kind.dataId()))) && (!kneeOnly || knee)
                    && baseDays >= minBaseDays;
        }
    }

    private static volatile Object cachedFor; // GameData.keyOf: never the data itself
    private static volatile List<Spec> cached = List.of();

    private TreatmentOptions() {
    }

    /** The 1888 set in the code: used when no data is loaded or none covers the day. */
    static List<Spec> builtIn() {
        LocalDate from = LocalDate.of(1888, 1, 1);
        Set<String> all = Set.of();
        return List.of(
                new Spec("rest-1888", Option.REST, from, null, "treat_option_rest", "treat_why_line_rest",
                        "treat_done_rest", null, null, null, null, null, Map.of(), Map.of(), all, false, 0, all),
                new Spec("doctor-1888", Option.DOCTOR, from, null, "treat_option_doctor", "treat_why_line_doctor",
                        "treat_done_doctor", "treat_done_doctor_wrong", null, null, null, null, Map.of(), Map.of(), all,
                        false, 0, all),
                new Spec("play-1888", Option.PLAY, from, null, "treat_option_play", "treat_why_line_play",
                        "treat_done_play", "treat_done_play_broke", null, null, null, null, Map.of(), Map.of(), all,
                        false, 0, all));
    }

    /** @return the records of {@code health/treatments.json}, in file order */
    public static List<Spec> from(GameData data) {
        List<Spec> out = new ArrayList<>();
        if (data == null) {
            return out;
        }
        for (DataRecord r : data.records("treatment_option", null)) {
            Option option;
            try {
                option = Option.valueOf(r.str("option", ""));
            } catch (IllegalArgumentException e) {
                continue;
            }
            if (r.str("from", null) == null) {
                continue;
            }
            Map<InjuryKind, Integer> fee = new EnumMap<>(InjuryKind.class);
            Map<InjuryKind, Double> risk = new EnumMap<>(InjuryKind.class);
            put(fee, risk, r, InjuryKind.KNOCK, "Knock");
            put(fee, risk, r, InjuryKind.PASSENGER, "Passenger");
            put(fee, risk, r, InjuryKind.CARRIED_OFF, "CarriedOff");
            out.add(new Spec(r.id(), option, LocalDate.parse(r.str("from")),
                    r.str("to", null) != null ? LocalDate.parse(r.str("to")) : null,
                    r.str("nameKey"), r.str("whyKey"), r.str("doneKey"), r.str("doneWrongKey", null),
                    r.str("whyRestKey", null), num(r, "daysShare"), num(r, "wrongChance"), num(r, "wrongShare"), fee,
                    risk, Set.copyOf(r.strs("kinds")), r.bool("kneeOnly", false), r.integer("minBaseDays") != null
                            ? r.integer("minBaseDays") : 0, Set.copyOf(r.strs("countries"))));
        }
        return out;
    }

    private static Double num(DataRecord r, String field) {
        return r.decimal(field) != null ? r.decimal(field).doubleValue() : null;
    }

    private static void put(Map<InjuryKind, Integer> fee, Map<InjuryKind, Double> risk, DataRecord r, InjuryKind k,
            String suffix) {
        if (r.integer("fee" + suffix) != null) {
            fee.put(k, r.integer("fee" + suffix));
        }
        if (r.decimal("risk" + suffix) != null) {
            risk.put(k, r.decimal("risk" + suffix).doubleValue());
        }
    }

    private static List<Spec> all() {
        DatabaseLoader loader = DatabaseLoader.getInstance();
        GameData data = loader != null ? loader.getGameData() : null;
        if (data == null) {
            return builtIn();
        }
        if (GameData.keyOf(data) != cachedFor) {
            synchronized (TreatmentOptions.class) {
                if (GameData.keyOf(data) != cachedFor) {
                    List<Spec> list = from(data);
                    cached = list.isEmpty() ? builtIn() : list;
                    cachedFor = GameData.keyOf(data);
                }
            }
        }
        return cached;
    }

    /** @return the options of that day (every injury, every country), in the order the letter shows them; never empty */
    public static List<Spec> on(LocalDate day) {
        return on(day, null);
    }

    /** @return the options of that day for a club of {@code country} (null: every country); never empty */
    public static List<Spec> on(LocalDate day, String country) {
        List<Spec> out = new ArrayList<>();
        for (Spec s : all()) {
            if ((day == null || s.covers(day)) && s.coversCountry(country)) {
                out.add(s);
            }
        }
        return out.isEmpty() ? builtIn() : out;
    }

    /** @return the spec of {@code option} on that day; else any record of it; else the code's set (never null) */
    public static Spec specFor(Option option, LocalDate day) {
        return specFor(option, day, null);
    }

    /** @return the spec of {@code option} on that day for a club of {@code country}; never null */
    public static Spec specFor(Option option, LocalDate day, String country) {
        for (Spec s : on(day, country)) {
            if (s.option() == option) {
                return s;
            }
        }
        for (Spec s : all()) {
            if (s.option() == option) {
                return s;
            }
        }
        Option base = option.behaviour();
        for (Spec s : builtIn()) {
            if (s.option() == base) {
                return s;
            }
        }
        return builtIn().get(0);
    }
}
