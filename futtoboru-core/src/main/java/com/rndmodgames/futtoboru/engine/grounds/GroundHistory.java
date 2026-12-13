package com.rndmodgames.futtoboru.engine.grounds;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.system.data.DataRecord;

/**
 * GRD-01 (D61 F4): a ground through time, read from an optional part of a {@code grounds.json} record
 * (docs/DATA_MODEL.md "Grounds through time"): the capacity by season ({@code capacityHistory}), the works built
 * ({@code works}), the record gate ({@code recordGate}) and the move or closure ({@code closed}).
 * <p>
 * A ground with no history reads exactly as before: {@link #capacityFor} gives the record's single {@code capacity}
 * for every season. The data loader asks it for the capacity of the save's start season, so every reader of
 * {@code Stadium.getCapacity()} (gates, attendance, GatePrice, the pitch size of PITCH-01b...) sees that season's
 * figure. All values in the data are reference facts or {@code placeholder}s (D30); the validator checks them.
 */
public final class GroundHistory {

    /** From the season starting in {@code from}, the ground holds {@code capacity}. */
    public record Step(int from, int capacity, String confidence) { }

    /** A stand built or enlarged; {@code date} is {@code yyyy[-mm[-dd]]}, {@code places} 0 when not known. */
    public record Work(String date, String kind, String name, int places, String confidence) { }

    /** The largest crowd the ground held. */
    public record RecordGate(String date, int attendance, String confidence) { }

    /** The ground closed or the club moved out; {@code successor} is a ground id or null. */
    public record Closure(String date, String successor, String confidence) { }

    private static final GroundHistory NONE = new GroundHistory(Collections.emptyList(), Collections.emptyList(), null,
            null);

    private final List<Step> steps;
    private final List<Work> works;
    private final RecordGate recordGate;
    private final Closure closure;

    private GroundHistory(List<Step> steps, List<Work> works, RecordGate recordGate, Closure closure) {
        this.steps = steps;
        this.works = works;
        this.recordGate = recordGate;
        this.closure = closure;
    }

    /** @return the history of a ground record (empty when it has none: old records load unchanged) */
    public static GroundHistory of(DataRecord ground) {
        if (ground == null) {
            return NONE;
        }
        List<Step> steps = new ArrayList<>();
        JsonValue cap = ground.raw("capacityHistory");
        for (JsonValue s = cap != null && cap.isArray() ? cap.child : null; s != null; s = s.next) {
            steps.add(new Step(s.getInt("from", 0), s.getInt("capacity", 0), s.getString("confidence", null)));
        }
        steps.sort((a, b) -> Integer.compare(a.from(), b.from())); // the validator wants them ordered; be safe anyway
        List<Work> works = new ArrayList<>();
        JsonValue w = ground.raw("works");
        for (JsonValue x = w != null && w.isArray() ? w.child : null; x != null; x = x.next) {
            works.add(new Work(x.getString("date", null), x.getString("kind", null), x.getString("name", null),
                    x.getInt("places", 0), x.getString("confidence", null)));
        }
        RecordGate gate = null;
        JsonValue g = ground.raw("recordGate");
        if (g != null && g.isObject()) {
            gate = new RecordGate(g.getString("date", null), g.getInt("attendance", 0), g.getString("confidence", null));
        }
        Closure closure = null;
        JsonValue c = ground.raw("closed");
        if (c != null && c.isObject()) {
            List<String> next = ground.refs("closed.successor"); // canonical ids, aliases followed
            String successor = next.isEmpty() ? null : next.get(0);
            closure = new Closure(c.getString("date", null), successor, c.getString("confidence", null));
        }
        if (steps.isEmpty() && works.isEmpty() && gate == null && closure == null) {
            return NONE;
        }
        return new GroundHistory(Collections.unmodifiableList(steps), Collections.unmodifiableList(works), gate,
                closure);
    }

    /**
     * The capacity for the season starting in {@code seasonStartYear}: the latest step starting on or before it; with
     * no step that early (or no history at all) the ground's single capacity, {@code base}.
     */
    public Integer capacityFor(int seasonStartYear, Integer base) {
        Integer found = null;
        for (Step s : steps) {
            if (s.from() <= seasonStartYear) {
                found = s.capacity();
            }
        }
        return found != null ? found : base;
    }

    /** ENGREV-13/21: who held the ground and what it was worth from a season on; a null field is not stated. */
    public record Tenure(int from, Boolean owned, java.math.BigDecimal annualRent, java.math.BigDecimal value,
            java.math.BigDecimal landValue) { }

    /**
     * ENGREV-13/21: the tenure of the ground in the season starting in {@code seasonStartYear}: the latest
     * {@code tenureHistory} step on or before it, or null when the record has none that early (the record's own
     * single {@code ownedByClub}, {@code annualRent}, {@code value} and {@code landValue} then stand, as before).
     */
    public static Tenure tenureFor(DataRecord ground, int seasonStartYear) {
        JsonValue t = ground == null ? null : ground.raw("tenureHistory");
        Tenure found = null;
        for (JsonValue s = t != null && t.isArray() ? t.child : null; s != null; s = s.next) {
            int from = s.getInt("from", Integer.MAX_VALUE);
            if (from <= seasonStartYear && (found == null || from >= found.from())) {
                found = new Tenure(from, s.has("owned") ? s.getBoolean("owned") : null, num(s, "annualRent"),
                        num(s, "value"), num(s, "landValue"));
            }
        }
        return found;
    }

    private static java.math.BigDecimal num(JsonValue s, String key) {
        return s.has(key) ? java.math.BigDecimal.valueOf(s.getDouble(key)) : null;
    }

    /** @return the capacity of a ground record for the season starting in {@code seasonStartYear} */
    public static Integer capacityFor(DataRecord ground, int seasonStartYear) {
        return of(ground).capacityFor(seasonStartYear, ground.integer("capacity"));
    }

    /**
     * FU-FLOODLIT: the day the ground's floodlights were switched on, from the optional {@code floodlights} object
     * ({@code date} is {@code yyyy[-mm[-dd]]}; a missing month or day reads as the first), or null when the record
     * names none.
     */
    public static java.time.LocalDate floodlitFrom(DataRecord ground) {
        JsonValue f = ground == null ? null : ground.raw("floodlights");
        String d = f != null && f.isObject() ? f.getString("date", null) : null;
        if (d == null || !d.matches("\\d{4}(-\\d{2}(-\\d{2})?)?")) {
            return null;
        }
        String[] p = d.split("-");
        return java.time.LocalDate.of(Integer.parseInt(p[0]), p.length > 1 ? Integer.parseInt(p[1]) : 1,
                p.length > 2 ? Integer.parseInt(p[2]) : 1);
    }

    /** @return true when the ground is closed (or the club moved out) on or before the year; false with no closure */
    public boolean closedBy(int year) {
        return closure != null && closure.date() != null && closure.date().length() >= 4
                && Integer.parseInt(closure.date().substring(0, 4)) <= year;
    }

    public boolean isEmpty() {
        return steps.isEmpty() && works.isEmpty() && recordGate == null && closure == null;
    }

    public List<Step> steps() {
        return steps;
    }

    public List<Work> works() {
        return works;
    }

    public RecordGate recordGate() {
        return recordGate;
    }

    /**
     * H03-DATA (D31): the record gate as known on {@code day}: null when the record is dated after it (a 1952 crowd
     * is no fact yet in an 1893 career on the shared ground record); a null day or an undated record reads as is.
     */
    public RecordGate recordGateBy(java.time.LocalDate day) {
        if (recordGate == null || day == null || recordGate.date() == null || recordGate.date().length() < 4
                || !recordGate.date().substring(0, 4).matches("\\d{4}")) {
            return recordGate;
        }
        String d = recordGate.date();
        String today = day.toString(); // yyyy-mm-dd: a shorter yyyy or yyyy-mm date compares by its own length
        return d.compareTo(today.substring(0, Math.min(d.length(), today.length()))) > 0 ? null : recordGate;
    }

    public Closure closure() {
        return closure;
    }
}
