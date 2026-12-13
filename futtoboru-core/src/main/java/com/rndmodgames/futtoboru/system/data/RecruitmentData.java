package com.rndmodgames.futtoboru.system.data;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.recruitment.Agent;
import com.rndmodgames.futtoboru.data.recruitment.Newspaper;
import com.rndmodgames.futtoboru.data.recruitment.Origin;
import com.rndmodgames.futtoboru.data.recruitment.OriginClub;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.data.recruitment.RegistrationRule;
import com.rndmodgames.futtoboru.data.recruitment.WageRecord;

/**
 * R-02: the recruitment data of the packs ({@code recruitment/rules.json}, {@code wages.json}, {@code origins.json},
 * {@code origin_clubs.json}) as read-only objects, with the lookups later slices need (rules in force on a day, the
 * wage band of a standing) and R-03's candidate pool regions ({@code recruitment/pools.json}). Built once per
 * {@link GameData}.
 */
public final class RecruitmentData {

    private final List<RegistrationRule> rules = new ArrayList<>();
    /** FIX-1211a: countries.json {@code registrationRulesFrom} (a country to the one whose rows it borrows) */
    private final Map<String, String> rulesFrom = new LinkedHashMap<>();
    private final List<WageRecord> wages = new ArrayList<>();
    private final Map<String, Origin> origins = new LinkedHashMap<>();
    private final Map<String, OriginClub> originClubs = new LinkedHashMap<>();
    private final Map<String, PoolRegion> pools = new LinkedHashMap<>();
    private final Map<String, Newspaper> newspapers = new LinkedHashMap<>();
    private final Map<String, Agent> agents = new LinkedHashMap<>();

    private RecruitmentData() {
    }

    public static RecruitmentData from(GameData data) {
        RecruitmentData out = new RecruitmentData();
        for (DataRecord r : data.all(GameData.RULE)) {
            out.rules.add(new RegistrationRule(r.id(), r.runtimeId(),
                    RegistrationRule.Kind.fromDataId(r.str("rule")), r.ref("country"), day(r.str("from")),
                    day(r.str("until")),
                    r.str("body"), r.str("appliesTo"), r.integer("days"), r.integer("miles"), r.integer("years"),
                    r.integer("pence"), r.str("confidence"), r.strs("sources")));
        }
        for (DataRecord r : data.all(GameData.COUNTRY)) {
            if (r.ref("registrationRulesFrom") != null) {
                out.rulesFrom.put(r.id(), r.ref("registrationRulesFrom"));
            }
        }
        for (DataRecord r : data.all(GameData.WAGE)) {
            out.wages.add(new WageRecord(r.id(), r.runtimeId(), "band".equals(r.str("type")), day(r.str("from")),
                    day(r.str("until")), r.str("standing"), r.ref("club"), r.ref("person"), r.integer("weeklyPence"),
                    r.integer("summerWeeklyPence"), r.integer("minWeeklyPence"), r.integer("maxWeeklyPence"),
                    r.str("confidence"), r.strs("sources")).withMoney(r.str("type"), r.ref("country"),
                            r.ref("currency"), r.decimal("minWeekly"), r.decimal("maxWeekly"), r.decimal("maxMonthly")));
        }
        for (DataRecord r : data.all(GameData.ORIGIN)) {
            out.origins.put(r.id(), new Origin(r.id(), r.runtimeId(), r.str("name"), r.refs("occupations"),
                    r.strs("sourceKinds"), r.attrs("nudges"), r.integer("literacyShift"), r.str("confidence")));
        }
        for (DataRecord r : data.all(GameData.ORIGIN_CLUB)) {
            out.originClubs.put(r.id(), new OriginClub(r.id(), r.runtimeId(), r.str("name"), r.str("kind"),
                    r.str("place"), r.ref("country"), r.ref("area"), r.integer("founded"), r.ref("club"),
                    r.refs("origins")));
        }
        // R-03 candidate pool regions
        for (DataRecord r : data.all(GameData.POOL_REGION)) {
            com.badlogic.gdx.utils.JsonValue up = r.raw("upbringing");
            Map<String, Integer> tendencies = new LinkedHashMap<>();
            JsonValueReader.attrs(up == null ? null : up.get("tendencies"), tendencies);
            PoolRegion.Upbringing upbringing = new PoolRegion.Upbringing(up == null ? "" : up.getString("style", ""),
                    tendencies, up == null ? 0 : up.getDouble("chance", 0));
            Map<String, Double> foreign = new LinkedHashMap<>();
            com.badlogic.gdx.utils.JsonValue fb = r.raw("foreignBorn");
            for (com.badlogic.gdx.utils.JsonValue x = fb == null ? null : fb.child; x != null; x = x.next) {
                foreign.put(x.name, x.asDouble());
            }
            Map<String, Double> communities = new LinkedHashMap<>(); // ENG65-POOLS
            com.badlogic.gdx.utils.JsonValue cm = r.raw("communities");
            for (com.badlogic.gdx.utils.JsonValue x = cm == null ? null : cm.child; x != null; x = x.next) {
                communities.put(x.name, x.asDouble());
            }
            List<PoolRegion.PoolPerson> people = new ArrayList<>();
            com.badlogic.gdx.utils.JsonValue list = r.raw("people");
            int i = 0;
            for (com.badlogic.gdx.utils.JsonValue x = list == null ? null : list.child; x != null; x = x.next, i++) {
                // a nested reference is kept by its path as a one-entry list (P2-14)
                List<String> resolved = r.refs("people[" + i + "].person");
                String person = resolved.isEmpty() ? null : resolved.get(0);
                if (person == null) {
                    continue; // an unresolved person (reported by the load)
                }
                com.badlogic.gdx.utils.JsonValue until = x.get("until");
                people.add(new PoolRegion.PoolPerson(person, x.getInt("from"),
                        until == null || until.isNull() ? null : until.asInt(), x.getString("kind"),
                        x.getString("playsFor"), x.getString("position", null)));
            }
            out.pools.put(r.id(), new PoolRegion(r.id(), r.runtimeId(), r.str("name"), r.ref("country"), r.ref("area"),
                    r.strs("places"), r.refs("clubs"), r.integer("size"), r.integer("monthly"), r.strs("sourceKinds"),
                    r.refs("originClubs"), r.strs("localClubs"), foreign, upbringing, people, r.ref("community"),
                    r.refs("careerCountries"), r.integer("from"), r.integer("until"), communities));
        }
        // R-05 candidate sources
        for (DataRecord r : data.all(GameData.NEWSPAPER)) {
            out.newspapers.put(r.id(), new Newspaper(r.id(), r.runtimeId(), r.str("name"), r.str("place"),
                    r.ref("region"), r.integer("founded"), r.integer("costPence"), r.decimal("replies").doubleValue(),
                    r.integer("replyMinDays"), r.integer("replyMaxDays")));
        }
        for (DataRecord r : data.all(GameData.AGENT)) {
            out.agents.put(r.id(), new Agent(r.id(), r.runtimeId(), r.str("name"), r.str("place"), r.ref("region"),
                    r.integer("feePence"), r.integer("names"), r.integer("inflate"), r.integer("from"),
                    r.integer("until"), r.refs("clubCountries")));
        }
        return out;
    }

    /** R-05: the papers, in file order */
    public Map<String, Newspaper> getNewspapers() {
        return Collections.unmodifiableMap(newspapers);
    }

    /**
     * R-05: the papers taking adverts in that year (founded by then), in file order. ENG65-POOLS: and whose pool region
     * is built that year (an 1888 region's paper is gone when the 1960s regions take over; replies come from its region).
     */
    public List<Newspaper> newspapersIn(int year) {
        List<Newspaper> out = new ArrayList<>();
        for (Newspaper n : newspapers.values()) {
            PoolRegion region = n.region() == null ? null : pools.get(n.region());
            if (n.founded() <= year && (region == null || region.inSeason(year))) {
                out.add(n);
            }
        }
        return out;
    }

    /** R-05: the agents, in file order */
    public Map<String, Agent> getAgents() {
        return Collections.unmodifiableMap(agents);
    }

    /** yyyy, yyyy-mm or yyyy-mm-dd as its first day; null stays null. */
    static LocalDate day(String date) {
        if (date == null) {
            return null;
        }
        String[] p = date.split("-");
        return LocalDate.of(Integer.parseInt(p[0]), p.length > 1 ? Integer.parseInt(p[1]) : 1,
                p.length > 2 ? Integer.parseInt(p[2]) : 1);
    }

    public List<RegistrationRule> getRules() {
        return Collections.unmodifiableList(rules);
    }

    /** @return the rules of every country in force on that day, in file order */
    public List<RegistrationRule> rulesInForce(LocalDate day) {
        List<RegistrationRule> out = new ArrayList<>();
        for (RegistrationRule r : rules) {
            if (r.inForceOn(day)) {
                out.add(r);
            }
        }
        return out;
    }

    /**
     * FIX-1211a (D80): the rules that bind {@code country}'s clubs on that day, in file order: its own rows, and for a
     * kind it has no row of at all, the rows of its {@code registrationRulesFrom} country (countries.json; the home
     * nations read England's, a placeholder). A country with neither has no rule of that kind: never another's.
     */
    public List<RegistrationRule> rulesInForce(LocalDate day, String country) {
        List<RegistrationRule> out = new ArrayList<>();
        for (RegistrationRule r : rulesOf(country)) {
            if (r.inForceOn(day)) {
                out.add(r);
            }
        }
        return out;
    }

    /** FIX-1211a: every row (any date) that binds {@code country}'s clubs, as {@link #rulesInForce(LocalDate, String)} */
    public List<RegistrationRule> rulesOf(String country) {
        List<RegistrationRule> out = new ArrayList<>();
        if (country == null) {
            return out;
        }
        java.util.Set<RegistrationRule.Kind> own = java.util.EnumSet.noneOf(RegistrationRule.Kind.class);
        for (RegistrationRule r : rules) {
            if (country.equals(r.getCountry()) && r.getKind() != null) {
                own.add(r.getKind());
            }
        }
        String from = rulesFrom.get(country);
        for (RegistrationRule r : rules) {
            if (country.equals(r.getCountry())
                    || (from != null && from.equals(r.getCountry()) && r.getKind() != null && !own.contains(r.getKind()))) {
                out.add(r);
            }
        }
        return out;
    }

    /** FIX-1211a: true when {@code country}'s clubs have a row of that kind on any date (own or borrowed) */
    public boolean hasKind(RegistrationRule.Kind kind, String country) {
        for (RegistrationRule r : rulesOf(country)) {
            if (r.getKind() == kind) {
                return true;
            }
        }
        return false;
    }

    /** @return the latest-starting rule of a kind of any country in force on that day, or null (the SFA's ban) */
    public RegistrationRule rule(RegistrationRule.Kind kind, LocalDate day) {
        return latest(kind, rulesInForce(day));
    }

    /** FIX-1211a (D80): the latest-starting rule of a kind binding {@code country}'s clubs on that day, or null */
    public RegistrationRule rule(RegistrationRule.Kind kind, LocalDate day, String country) {
        return latest(kind, rulesInForce(day, country));
    }

    private static RegistrationRule latest(RegistrationRule.Kind kind, List<RegistrationRule> rows) {
        RegistrationRule best = null;
        for (RegistrationRule r : rows) {
            if (r.getKind() == kind && (best == null || r.getFrom().isAfter(best.getFrom()))) {
                best = r;
            }
        }
        return best;
    }

    public List<WageRecord> getWages() {
        return Collections.unmodifiableList(wages);
    }

    /** @return the wage band of a standing on that day (that standing first, else {@code any}), or null */
    public WageRecord band(String standing, LocalDate day) {
        return band(standing, day, null);
    }

    /**
     * ECO-11: the wage band of a standing on that day in {@code countryId}: that country's own bands (in its money)
     * when it has one covering the day, else the default country's (DC-03b: the one the data flags, England's in the
     * shipped data; its bands carry their country like any other's); that standing first, else {@code any}; or null.
     */
    public WageRecord band(String standing, LocalDate day, String countryId) {
        if (countryId != null) {
            WageRecord own = band(standing, day, countryId, true);
            if (own != null) {
                return own;
            }
        }
        return band(standing, day, com.rndmodgames.futtoboru.engine.country.CountryContext.economyDefault(), true);
    }

    /** ECO-11: the country's own wage cap on that day (a {@code cap} record), or null */
    public WageRecord cap(String countryId, LocalDate day) {
        if (countryId == null || day == null) {
            return null;
        }
        for (WageRecord w : wages) {
            if (w.isCap() && countryId.equals(w.getCountryId()) && w.covers(day)) {
                return w;
            }
        }
        return null;
    }

    private WageRecord band(String standing, LocalDate day, String countryId, boolean unused) {
        WageRecord any = null;
        for (WageRecord w : wages) {
            if (w.isBand() && !w.isCap() && java.util.Objects.equals(w.getCountryId(), countryId)
                    && w.covers(day)) {
                if (w.getStanding().equals(standing)) {
                    return w;
                }
                if ("any".equals(w.getStanding()) && any == null) {
                    any = w;
                }
            }
        }
        return any;
    }

    public Map<String, Origin> getOrigins() {
        return Collections.unmodifiableMap(origins);
    }

    public Origin origin(String id) {
        return id == null ? null : origins.get(id);
    }

    public Map<String, OriginClub> getOriginClubs() {
        return Collections.unmodifiableMap(originClubs);
    }

    /** R-03: the candidate pool regions, in file order */
    public Map<String, PoolRegion> getPools() {
        return Collections.unmodifiableMap(pools);
    }

    /** @return the pool region of a game club (by its data id), or null when no region lists it */
    public PoolRegion poolOfClub(String clubDataId) {
        return poolOfClub(clubDataId, null);
    }

    /**
     * ENG65-POOLS: the pool region of a game club in the season starting in {@code season}: the first region listing it
     * whose era holds the season (a club is in an 1888 region and a 1965 region); null season: the first listing it.
     */
    public PoolRegion poolOfClub(String clubDataId, Integer season) {
        for (PoolRegion r : pools.values()) {
            if (clubDataId != null && r.clubs().contains(clubDataId) && (season == null || r.inSeason(season))) {
                return r;
            }
        }
        return null;
    }

    /** Reads a JSON attribute object (name -> whole number). */
    private static final class JsonValueReader {
        static void attrs(com.badlogic.gdx.utils.JsonValue v, Map<String, Integer> out) {
            for (com.badlogic.gdx.utils.JsonValue x = v == null || !v.isObject() ? null : v.child; x != null;
                    x = x.next) {
                out.put(x.name, (int) Math.round(x.asDouble()));
            }
        }
    }

    /** @return the origin clubs of a rate area, in file order */
    public List<OriginClub> originClubsIn(String area) {
        List<OriginClub> out = new ArrayList<>();
        for (OriginClub c : originClubs.values()) {
            if (area != null && area.equals(c.getAreaDataId())) {
                out.add(c);
            }
        }
        return out;
    }
}
