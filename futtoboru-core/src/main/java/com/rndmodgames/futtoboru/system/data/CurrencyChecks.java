package com.rndmodgames.futtoboru.system.data;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import com.badlogic.gdx.utils.JsonValue;

/**
 * ECO-01 (D73, docs/design/ECONOMY_1965.md §2.2): the record checks of {@code currencies.json} and a country's dated
 * {@code currencies} that a field spec can't say (same checks as {@code check_currency_rules} in
 * {@code tools/data/validate.py}; the cross-record checks of the whole file stay there).
 */
final class CurrencyChecks {

    /** The specs checked here. */
    static final Set<String> SPECS = new HashSet<>(Arrays.asList("currency", "redenomination", "country"));

    private CurrencyChecks() {
    }

    static void check(String specName, JsonValue v, String where, DataReport report) {
        switch (specName) {
        case "currency":
            checkCurrency(v, where, report);
            break;
        case "redenomination":
            JsonValue ratio = v.get("ratio");
            if (ratio != null && ratio.isNumber() && ratio.asDouble() <= 0) {
                report.error(where + ".ratio", "must be above 0 (old units per new unit)");
            }
            checkMinorUnits(v, where, report);
            break;
        case "country":
            checkCountry(v, where, report);
            break;
        default:
            break;
        }
    }

    private static void checkCurrency(JsonValue v, String where, DataReport report) {
        if (!hasSource(v) && !GameData.UNSOURCED_OK.contains(v.getString("confidence", ""))) {
            report.error(where, "no source (only an `estimate` or `placeholder` may have none)");
        }
        String from = v.getString("from", null);
        String until = v.getString("until", null);
        if (from != null && until != null && until.compareTo(from) < 0) {
            report.error(where, "`until` " + until + " is before `from` " + from);
        }
        checkMinorUnits(v, where, report);
        JsonValue list = v.get("redenominations");
        String last = null;
        int i = 0;
        for (JsonValue r = list == null || !list.isArray() ? null : list.child; r != null; r = r.next, i++) {
            String day = r.isObject() ? r.getString("date", null) : null;
            if (day == null) {
                continue;
            }
            String w = where + ".redenominations[" + i + "]";
            if (last != null && day.compareTo(last) <= 0) {
                report.error(w + ".date", day + " is not after the redenomination before it (" + last + ")");
            }
            last = day;
            if (from != null && day.compareTo(from) < 0) {
                report.error(w + ".date", day + " is before the money's `from` " + from);
            }
            if (v.getString("id", "").equals(r.getString("to", null))) {
                JsonValue ratio = r.get("ratio");
                if (ratio != null && ratio.isNumber() && ratio.asDouble() != 1) {
                    report.error(w + ".ratio", "a redenomination to the same money is a display switch: ratio 1");
                }
                if (r.get("display") == null && r.get("minorUnits") == null) {
                    report.error(w, "a display switch changes `display` or `minorUnits`");
                }
            }
        }
    }

    private static void checkCountry(JsonValue v, String where, DataReport report) {
        JsonValue list = v.get("currencies");
        if (list == null || !list.isArray()) {
            return;
        }
        String last = null;
        int i = 0;
        for (JsonValue c = list.child; c != null; c = c.next, i++) {
            if (!c.isObject()) {
                continue;
            }
            String w = where + ".currencies[" + i + "]";
            String from = c.getString("from", null);
            String until = c.getString("until", null);
            if (from != null && until != null && until.compareTo(from) < 0) {
                report.error(w, "`until` " + until + " is before `from` " + from);
            }
            if (i > 0 && from == null) {
                report.error(w + ".from", "only the first currency of a country may have no `from`");
            }
            if (last != null && from != null && from.compareTo(last) <= 0) {
                report.error(w + ".from", from + " overlaps the currency before it (until " + last + ")");
            }
            if (c.next != null && until == null) {
                report.error(w + ".until", "only the last currency of a country may have no `until`");
            }
            last = until;
        }
    }

    private static void checkMinorUnits(JsonValue v, String where, DataReport report) {
        JsonValue m = v.get("minorUnits");
        if (m != null && m.isLong() && m.asLong() < 1) {
            report.error(where + ".minorUnits", "must be at least 1");
        }
    }

    private static boolean hasSource(JsonValue v) {
        JsonValue s = v.get("sources");
        for (JsonValue x = s == null || !s.isArray() ? null : s.child; x != null; x = x.next) {
            if (x.isString() && !x.asString().trim().isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
