package com.rndmodgames.futtoboru.system.data;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.SerializationException;
import com.rndmodgames.futtoboru.engine.temporal.ExhibitionKinds;
import com.rndmodgames.futtoboru.engine.temporal.GalaKinds;
import com.rndmodgames.futtoboru.match.ecs.view.AtmosphereEra;

/**
 * Game data v2 (P2-4): reads the JSON packs under {@code gamedata/} (decision D14).
 *
 * {@code index.txt} lists the packs in load order, each {@code pack.json} lists its files. The checks are the same
 * as {@code tools/data/validate.py}: an unknown or missing field, a bad id or date, a duplicate id (ignoring case),
 * a reference that doesn't resolve after the aliases, a file listed but missing (or present but not listed, when
 * the folder can be listed) are errors; suspicious data is a warning. A broken record is skipped and reported, it
 * never stops the game.
 *
 * Every record with a data id gets as runtime id its number in the pack's append-only {@code ids.json} registry
 * (P2-5): numbers never change, so saved games keep pointing at the same records when the data is corrected. A
 * renamed record (old id in {@code aliases.json}) inherits the old id's number. A record with no number (a pack
 * without registry, or a record added without running {@code tools/data/assign_ids.py}) gets a temporary one from
 * {@link IdAllocator#DERIVED_START}, with a warning. Objects built at load from the data continue that range.
 *
 * MOD-01b (D56): after the classpath packs, the data packs in the player's {@code <game folder>/mods/data/<pack>/}
 * folders load in folder-name order ({@link #setModsFolder}), each with its own {@code pack.json} and {@code ids.json}
 * range and the same checks. A pack folder that cannot be loaded as a whole (no or bad {@code pack.json}, a listed
 * file missing or not JSON, no {@code ids.json} or a number range that overlaps a loaded pack's) is reported and
 * skipped; inside a pack, a broken record is skipped like a core one.
 */
public class GameData {

    /** Where the packs are read from. */
    public interface Source {

        /** @return the UTF-8 text of a file under the data root, or null when it doesn't exist */
        String read(String path);

        /** @return every {@code .json} file under a folder (paths relative to that folder), or null if unknown */
        List<String> listJson(String folder);

        /** @return the sub-folders of the data root, or null if the root can't be listed (inside a jar) */
        List<String> listFolders();
    }

    // Kinds of data ids (same list as validate.py)
    public static final String CONTINENT = "continent";
    public static final String COUNTRY = "country";
    public static final String PROFESSION = "profession";
    public static final String OCCUPATION = "occupation";
    public static final String COMPETITION = "competition";
    public static final String CLUB = "club";
    public static final String GROUND = "ground";
    public static final String PERSON = "person";
    public static final String REGION = "region";
    public static final String SEASON = "season";
    public static final String EDITION = "edition";
    // R-02 recruitment data, R-11a languages
    public static final String RULE = "rule";
    public static final String WAGE = "wage";
    public static final String ORIGIN = "origin";
    public static final String ORIGIN_CLUB = "origin-club";
    public static final String AREA = "area";
    public static final String LANGUAGE = "language";
    // G-02 injury kinds
    public static final String INJURY = "injury";
    // R-03 candidate pool regions
    public static final String POOL_REGION = "pool-region";
    // R-05 candidate sources
    public static final String NEWSPAPER = "newspaper";
    public static final String AGENT = "agent";
    // NP-04 regional papers
    public static final String PRESS_PAPER = "press-paper";
    // G-09 training
    public static final String TRAINING_ACTIVITY = "training-activity";
    public static final String TRAINING_INTENSITY = "training-intensity";
    public static final String TRAINING_PLAN = "training-plan";
    public static final String TRAINING_WEEK = "training-week";
    public static final String TRAINING_RULE = "training-rule";
    public static final String TRAINING_TEMPLATE = "training-template";
    // G-10 fan-love meter rules
    public static final String FAN_RULE = "fan-rule";
    // D36-8a committee night rules
    public static final String COMMITTEE_RULE = "committee-rule";
    // MOR-01a spirits rules
    public static final String SPIRITS_RULE = "spirits-rule";
    // DIS-01 discipline rules
    public static final String DISCIPLINE_RULE = "discipline-rule";
    // ARGD-11: a country's disciplinary body and its printed sanction formulae
    public static final String DISCIPLINE_BODY = "discipline-body";
    // CAL-01e club running-cost figures
    public static final String FINANCE_RULE = "finance-rule";
    // RET-02b retained-list advice weights
    public static final String ADVICE_RULE = "advice-rule";
    // DATA-INST founding institutions and patrons of clubs (loading is a no-op until a pack ships the files)
    public static final String INSTITUTION = "institution";
    public static final String CLUB_LINK = "club-link";
    // PLACE-01 (D61 F7) towns and cities with a population by year (loading is a no-op until a pack ships places.json)
    public static final String PLACE = "place";
    // REF-02 (D68): real match officials and what each did in a season, history only (D17); `officials.json`, `official_seasons.json`
    public static final String MATCH_OFFICIAL = "match-official";
    public static final String OFFICIAL_SEASON = "official-season";
    // C2-01 (D73): a governing body's pyramid of divisions (pyramids.json); data only, nothing reads it yet
    public static final String PYRAMID = "pyramid";
    // ECO-01 (D73, ECONOMY_1965 §2.2): a money and its dated redenominations (currencies.json; Currencies reads it)
    public static final String CURRENCY = "currency";

    static final List<String> KINDS = Arrays.asList(CONTINENT, COUNTRY, PROFESSION, OCCUPATION, COMPETITION, CLUB,
            GROUND, PERSON, REGION, SEASON, EDITION, RULE, WAGE, ORIGIN, ORIGIN_CLUB, AREA, LANGUAGE,
            INJURY, POOL_REGION, NEWSPAPER, AGENT, PRESS_PAPER, TRAINING_ACTIVITY, TRAINING_INTENSITY, TRAINING_PLAN,
            TRAINING_WEEK, TRAINING_RULE, TRAINING_TEMPLATE, FAN_RULE, COMMITTEE_RULE, SPIRITS_RULE, DISCIPLINE_RULE, DISCIPLINE_BODY,
            FINANCE_RULE, ADVICE_RULE, INSTITUTION, CLUB_LINK, PLACE, MATCH_OFFICIAL, OFFICIAL_SEASON, PYRAMID,
            CURRENCY);

    /** R-02 / R-11a: the grades that may have no source (validate.py UNSOURCED_OK). */
    static final Set<String> UNSOURCED_OK = new HashSet<>(Arrays.asList("estimate", "placeholder"));
    /** NAT-01: validate.py COMPETITION_KINDS. */
    static final List<String> INTERNATIONAL_KINDS = Arrays.asList("round-robin", "tournament", "knockout");
    /** NAT-01: validate.py SELECTION_MODES. */
    static final List<String> SELECTION_MODES = Arrays.asList("committee", "committee-manager", "manager",
            "technical-commission");
    /** R-02: the value fields a rule of each kind needs. */
    static final Map<String, String[]> RULE_VALUES = new HashMap<>();
    static {
        RULE_VALUES.put("residence", new String[] { "miles", "years" });
        RULE_VALUES.put("registration-wait", new String[] { "days" });
        RULE_VALUES.put("max-wage", new String[] { "pence" });
    }
    /** D28 Q12: an origin's attribute nudge is a whole number in -2..2; literacy moves one level at most. */
    static final int NUDGE_MAX = 2;
    static final int LITERACY_SHIFT_MAX = 1;
    /** VAL-03: a cup edition's qualifying rounds, at most (same as validate.py). */
    static final int CUP_QUALIFYING_MAX = 10;
    /** R-11a: the rate fields of a language_rate row; readWriteIfSigns has one share per level 1..4. */
    static final String[] RATE_FIELDS = { "speaks", "only", "signsMen", "signsWomen", "parentsBorn",
            "readWriteIfSigns" };
    static final int READ_WRITE_LEVELS = 4;

    static final Pattern LINK_ID_RE = Pattern
            .compile("^[a-z0-9]+(-[a-z0-9]+)*(--[a-z0-9]+(-[a-z0-9]+)*){2}$");
    static final Pattern OFFICIAL_SEASON_RE = Pattern.compile("^\\d{4}-\\d{2}$");
    static final Pattern LINK_DATE_RE = Pattern.compile("^\\d{4}(-(0[1-9]|1[0-2])-(0[1-9]|[12]\\d|3[01]))?$");
    static final Pattern ID_RE = Pattern.compile("^([a-z0-9]+(-[a-z0-9]+)*\\.)?[a-z0-9]+(-[a-z0-9]+)*$");
    static final Pattern DATE_RE = Pattern.compile("^\\d{4}(-(0[1-9]|1[0-2])(-(0[1-9]|[12]\\d|3[01]))?)?$");
    static final Pattern DATETIME_RE = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}$");

    static final Set<String> ATTRS = new HashSet<>(Arrays.asList("strength", "endurance", "stamina", "speed",
            "acceleration", "jumping", "dexterity", "concentration", "courage", "determination", "leadership",
            "perception", "positioning", "teamwork"));
    static final Map<String, Set<String>> ENUMS = new HashMap<>();

    /** NAT-05: the values of a schema enum (empty when unknown), e.g. {@code national_match_kind}. */
    public static Set<String> enumValues(String name) {
        Set<String> v = ENUMS.get(name);
        return v == null ? Set.of() : java.util.Collections.unmodifiableSet(v);
    }
    static {
        ENUMS.put("confidence", new TreeSet<>(Arrays.asList("verified", "unverified", "placeholder")));
        ENUMS.put("occupation_category", new TreeSet<>(Arrays.asList("TEXTILE", "RAILWAY", "MINING", "CONSTRUCTION",
                "FACTORY", "TRANSPORT", "EDUCATION", "SKILLED_TRADE", "AGRICULTURE", "SERVICE", "OTHER")));
        ENUMS.put("competition_type", new TreeSet<>(Arrays.asList("LEAGUE", "CUP")));
        // W65-01: AM Aug-May, SJ Sep-Jun, CY calendar year
        ENUMS.put("country_calendar", new TreeSet<>(Arrays.asList("AM", "SJ", "CY")));
        // E-01: every place of every shape (data/Position: the 2-3-5's and the TAC65-01 v2 ones) a squad entry may name
        Set<String> positions = new TreeSet<>();
        for (com.rndmodgames.futtoboru.data.Position p : com.rndmodgames.futtoboru.data.Position.values()) {
            positions.add(p.getDataId());
        }
        // POS-91: the source names the line only ("a forward"): squadPositions gives him a free forward slot
        positions.add(GameData.LINE_FORWARD);
        // TAC65-01: the staged words Position.fromDataId reads (same list as tools/data/validate.py)
        positions.addAll(com.rndmodgames.futtoboru.data.Position.aliasWords());
        ENUMS.put("position", positions);
        // H-05: what kind of body a club grew out of (same list as tools/data/validate.py)
        ENUMS.put("club_origin", new TreeSet<>(Arrays.asList("church", "cricket", "works", "school", "old-boys",
                "rugby", "merger", "other")));
        // H-04 sources: docs/data/history/POSITIONS_1888-89.md (same list as tools/data/validate.py)
        ENUMS.put("position_source", new TreeSet<>(Arrays.asList("players-1888-89", "players-1888-89-line",
                "placeholder", "wp-season-1888-89", "wp-season-1888-89-line", "wp-player", "wp-player-line",
                "fa-cup-final-1889")));
        // RAT-01: the role notes of a squad's `ratings` (same list as tools/data/validate.py; the attributes they lift
        // are in RatingProfile)
        ENUMS.put("rating_role", new TreeSet<>(com.rndmodgames.futtoboru.system.generators.RatingProfile.ROLES.keySet()));
        // G-04: the wage band a club's men are engaged on (same list as tools/data/validate.py)
        ENUMS.put("club_standing", new TreeSet<>(Arrays.asList("league", "other", "amateur")));
        // R-02 / R-11a (same lists as tools/data/validate.py)
        ENUMS.put("injury_kind", new TreeSet<>(Arrays.asList("knock", "passenger", "carried-off")));
        // RS-01: a division in sections: the section winners play off, or each section's winner is its own
        ENUMS.put("section_champion", new TreeSet<>(Arrays.asList("play-off", "sections")));
        // G-10: the fan-love meter's rules (same list as tools/data/validate.py)
        ENUMS.put("fan_rule_kind", new TreeSet<>(Arrays.asList("appearance", "goal", "derby-goal", "cup-tie-won",
                "cup-final-won", "absence", "band", "hysteresis", "legend-damping", "jitter")));
        // G-09 (same list as tools/data/validate.py)
        ENUMS.put("training_group", new TreeSet<>(Arrays.asList("physical", "technical", "rest")));
        // DATA-INST (same lists as tools/data/validate.py)
        ENUMS.put("institution_type", new TreeSet<>(Arrays.asList("church", "cricket", "rugby", "old-boys", "pub",
                "brewery", "works", "railway", "school", "athletic")));
        ENUMS.put("link_relation", new TreeSet<>(Arrays.asList("founded-by", "landlord", "patron", "absorbed",
                "meeting-place", "section-of", "works-team-of")));
        ENUMS.put("money_event_kind", new TreeSet<>(Arrays.asList("grant", "loan", "other"))); // MONEY-EVENTS
        ENUMS.put("link_channel", new TreeSet<>(Arrays.asList("ground", "members", "money", "standing", "jobs")));
        ENUMS.put("place_kind", new TreeSet<>(Arrays.asList("city", "town", "village", "district")));
        // RG-1a: where a name pool's decade comes from (same list as tools/data/validate.py)
        ENUMS.put("name_origin", new TreeSet<>(Arrays.asList("packs", "staging", "packs+staging")));
        // ECO-01: £sd or a decimal money (same list as tools/data/validate.py)
        ENUMS.put("currency_display", new TreeSet<>(Arrays.asList("sd", "decimal")));
        // ECO-02: an exchange rate's pivot, regime and market (same lists as tools/data/validate.py)
        // ECO-03: `gold-premium` = paper money per its country's gold coin (`gold-coin`), the GoldPremium series
        ENUMS.put("fx_pivot", new TreeSet<>(Arrays.asList("gold", "usd", "gbp", "gold-coin")));
        ENUMS.put("fx_regime", new TreeSet<>(Arrays.asList("gold", "paper", "peg", "float", "controlled")));
        ENUMS.put("fx_market", new TreeSet<>(Arrays.asList("official", "free", "gold-premium")));
        // TRF-02: a country's transfer market (same lists as tools/data/validate.py)
        ENUMS.put("transfer_system", new TreeSet<>(Arrays.asList("FREE", "RETAIN_1893", "RETAIN_1963", "PASE",
                "LIFE_CONTRACT", "STATE")));
        ENUMS.put("amateur_status", new TreeSet<>(Arrays.asList("NONE", "STRICT", "STATE")));
        ENUMS.put("foreign_import", new TreeSet<>(Arrays.asList("OPEN", "RESIDENCY", "QUOTA", "CLOSED")));
        ENUMS.put("foreign_count", new TreeSet<>(Arrays.asList("citizen", "oriundo", "colonial", "home-nations")));
        ENUMS.put("exit_allowed", new TreeSet<>(Arrays.asList("OPEN", "AGE", "NONE"))); // TRF-10
        ENUMS.put("link_end_reason", new TreeSet<>(Arrays.asList("lapsed", "quarrel", "unknown")));
        // REF-02 (same lists as tools/data/validate.py)
        ENUMS.put("official_role", new TreeSet<>(Arrays.asList("referee", "umpire", "linesman")));
        ENUMS.put("official_competition", new TreeSet<>(Arrays.asList("football-league", "fa-cup")));
        // NP-04: the voice and look of a regional paper (same lists as tools/data/validate.py)
        ENUMS.put("paper_tone", new TreeSet<>(Arrays.asList("sober", "partisan", "sensational")));
        ENUMS.put("paper_palette", new TreeSet<>(Arrays.asList("newsprint", "buff", "rose", "slate")));
        ENUMS.put("paper_rule", new TreeSet<>(Arrays.asList("heavy", "double", "thin")));
        ENUMS.put("paper_masthead_scale", new TreeSet<>(Arrays.asList("heading", "title", "display")));
        ENUMS.put("paper_align", new TreeSet<>(Arrays.asList("center", "left")));
        ENUMS.put("paper_headings", new TreeSet<>(Arrays.asList("plain", "caps")));
        ENUMS.put("data_confidence", new TreeSet<>(Arrays.asList("high", "medium", "low", "estimate", "placeholder")));
        ENUMS.put("rule_kind", new TreeSet<>(Arrays.asList("registration", "residence", "second-registration-consent",
                "registration-wait", "scottish-professional-ban", "retain-and-transfer", "max-wage")));
        ENUMS.put("rule_body", new TreeSet<>(Arrays.asList("fa", "fa-council", "football-league", "sfa", "aafl")));
        ENUMS.put("applies_to", new TreeSet<>(Arrays.asList("professional", "amateur", "all")));
        ENUMS.put("wage_type", new TreeSet<>(Arrays.asList("example", "band", "cap")));
        ENUMS.put("standing", new TreeSet<>(Arrays.asList("leading", "middling", "small", "any")));
        ENUMS.put("source_kind", new TreeSet<>(Arrays.asList("local-junior", "works-team", "scottish-import",
                "league-poach", "released", "amateur", "veteran", "schoolboy")));
        ENUMS.put("origin_club_kind", new TreeSet<>(Arrays.asList("church", "sunday-school", "works", "junior",
                "school", "scottish")));
        // P2-14: the season calendar and a cup's neutral grounds (same lists as tools/data/validate.py)
        ENUMS.put("cup_exempt_rule", new TreeSet<>(Arrays.asList("previous-run")));
        ENUMS.put("season_history_kind", new TreeSet<>(Arrays.asList("agm", "election", "re-election", "vote",
                "adjustment", "other")));
        ENUMS.put("weekday", new TreeSet<>(Arrays.asList("monday", "tuesday", "wednesday", "thursday", "friday",
                "saturday", "sunday")));
        ENUMS.put("cup_round", new TreeSet<>(Arrays.asList("quarter-final", "semi-final", "final")));
        ENUMS.put("neutral_gate", new TreeSet<>(Arrays.asList("association", "shared", "home")));
        ENUMS.put("later_draws", new TreeSet<>(Arrays.asList("open-draw", "bracket")));
        // NAT-02 (NATIONAL_SIDES 2): the enums of windows, posts and the selection rule fields (validate.py has the same)
        ENUMS.put("window_kind", new TreeSet<>(Arrays.asList("friendly", "tour", "qualifier", "finals")));
        ENUMS.put("national_match_kind", new TreeSet<>(Arrays.asList("home-championship", "qualifier", "finals",
                "friendly")));
        ENUMS.put("eligibility_rule", new TreeSet<>(Arrays.asList("birth", "parentage", "residence", "one-country")));
        ENUMS.put("national_post_role", new TreeSet<>(Arrays.asList("manager", "coach", "selector", "assistant",
                "trainer", "physio", "doctor", "scout")));
        ENUMS.put("post_appointer", new TreeSet<>(Arrays.asList("committee", "council", "president")));
        ENUMS.put("dual_role", new TreeSet<>(Arrays.asList("allowed", "forbidden", "part-time")));
        ENUMS.put("friendly_rule", new TreeSet<>(Arrays.asList("body-arranges", "manager-proposes",
                "committee-approves")));
        // LD-01 (LEAGUE_DETAIL 3.1-3.2): the six detail words, a preset rule's scope (a D72 tier or the start country)
        // and which levels of that scope's pyramids it sets (`all`, the top flight, the levels below it, name-only feeders)
        Set<String> details = new TreeSet<>();
        for (com.rndmodgames.futtoboru.system.newgame.Detail d : com.rndmodgames.futtoboru.system.newgame.Detail.values()) {
            details.add(d.id());
        }
        ENUMS.put("league_detail", details);
        // C2-16 (D73, COMPETITIONS_V2 §3): a league's simulation depth per season (LeagueDepth)
        TreeSet<String> depths = new TreeSet<>();
        for (com.rndmodgames.futtoboru.engine.foreign.LeagueDepth d : com.rndmodgames.futtoboru.engine.foreign.LeagueDepth.values()) {
            depths.add(d.id());
        }
        ENUMS.put("league_depth", depths);
        // ARG67-23: a league mini-tournament's waiting champion and format (MiniTournament)
        ENUMS.put("mini_champion", new TreeSet<>(Arrays.asList("previous", "current")));
        ENUMS.put("mini_format", new TreeSet<>(Arrays.asList("knockout", "roundRobin")));
        ENUMS.put("detail_scope", new TreeSet<>(Arrays.asList("start", "T1", "T2", "T3", "T4")));
        ENUMS.put("detail_levels", new TreeSet<>(Arrays.asList("all", "top", "lower", "feeders")));
        // C2-01 (D73): pyramids, competition format blocks, qualification edges (same lists as tools/data/validate.py)
        CompetitionsV2Checks.enums(ENUMS);
        // MGR-01 (D73): the role ladder's rungs, posts, powers and holders (same lists as tools/data/validate.py)
        Ladder.enums(ENUMS);
    }

    /** H-05: the fan-love scale of a squad entry. */
    static final int FAN_TIER_MIN = 0;
    static final int FAN_TIER_MAX = 5;
    /** H-05: specs whose records need links as sources (and a forward period). */
    static final Set<String> SOURCED = new HashSet<>(Arrays.asList("nickname", "club_name", "history_club",
            "history_person"));
    static final Pattern LANG_RE = Pattern.compile("^[a-z]{2,3}(-[A-Z]{2})?$");

    /** The attribute scale (3d6 plus modifiers, PlayerAttributeGenerator): a sourced dribbling value is inside. */
    static final int ATTR_MIN = 3;
    static final int ATTR_MAX = 23;

    static final Pattern MONTHDAY_RE = Pattern.compile("^(0[1-9]|1[0-2])-(0[1-9]|[12]\\d|3[01])$");
    private static final int[] DAYS_IN_MONTH = { 31, 29, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31 };

    /** @return true for a valid month-day {@code MM-DD} (29 February allowed) */
    static boolean isMonthDay(JsonValue v) {
        if (v == null || !v.isString() || !MONTHDAY_RE.matcher(v.asString()).matches()) {
            return false;
        }
        String s = v.asString();
        return Integer.parseInt(s.substring(3)) <= DAYS_IN_MONTH[Integer.parseInt(s.substring(0, 2)) - 1];
    }

    /** A field of a record spec: its type and whether it is required. */
    static final class Field {
        final String type;
        final boolean required;

        Field(String type, boolean required) {
            this.type = type;
            this.required = required;
        }
    }

    /** Record specs: spec name -> field -> type. {@code "str!"} means a required text. */
    static final Map<String, Map<String, Field>> SPECS = new HashMap<>();

    private static void spec(String name, String... fields) {
        Map<String, Field> m = new LinkedHashMap<>();
        for (int i = 0; i < fields.length; i += 2) {
            String t = fields[i + 1];
            boolean req = t.endsWith("!");
            m.put(fields[i], new Field(req ? t.substring(0, t.length() - 1) : t, req));
        }
        SPECS.put(name, m);
    }

    static {
        spec("continent", "id", "str!", "name", "str!");
        spec("country", "id", "str!", "name", "str!", "formalName", "str", "continent", "ref:continent!",
                "selectableByDefault", "bool", "southernHemisphere", "bool",
                // FIX-ARG-MATCHDAY: countries of one group play friendlies with each other (FriendlyReach)
                "friendlyReach", "str",
                // DC-05 (D80): language, groups (home-nations), colonialOf, association (CountryFacts)
                "language", "str", "groups", "strs", "colonialOf", "ref:country", "association", "str",
                "exchangeControls", "list:country_exchange_control",
                // DC-05b (D80): the country whose professional clubs poach its men (the Scotch professors)
                "poachedBy", "ref:country",
                // DC-06r: the day the poachers' clubs are pointed at its men (ScotchProfessors' letter)
                "poachPointerFrom", "date",
                // ENG65-POOLS (D80): a country with no name pool of its own whose men take another's (CandidatePools)
                "namesFrom", "ref:country",
                // FIX-1211a (D80): whose registration rules its clubs read for a kind it has none of (RecruitmentData)
                "registrationRulesFrom", "ref:country",
                // ARG-PLAY-4 (D71 Q3): the country's own money (CareerCurrency)
                "currencySymbol", "str", "currencyCode", "str", "currencyPerPound", "num", "goldPerPound", "num",
                // W65-01 (WORLD_1965 5.4): a dated state, its successors, names by date, its AI leagues' calendar
                "from", "date", "until", "date", "successors", "refs:country", "nameHistory", "list:country_name",
                "calendar", "enum:country_calendar",
                // ECO-01 (D73, ECONOMY_1965 §2.2): the dated money of the country; the currencyPerPound fields stay
                // read for old data until ECO-04/05 move the engine (rules in CurrencyChecks)
                "currencies", "list:country_currency",
                // W65-03 (D73, WORLD_1965 §4.2): dated spells in FIFA and the confederations (engine/world/Bodies)
                "memberships", "list:country_membership",
                // W65-02: where a historical state's dates come from
                "confidence", "enum:confidence", "sources", "strs", "notes", "str");
        // W65-01: one dated name of a country (from..until inclusive, else to the next entry)
        spec("country_name", "from", "date!", "until", "date", "name", "str!");
        spec("competition_name", "from", "date!", "until", "date", "name", "str!", "sources", "strs!");
        // W65-03: one spell of the country's association in a body (an authorities.json id; validate.py checks the
        // link, the founding day and that spells don't overlap)
        spec("country_membership", "body", "str!", "from", "date!", "until", "date", "confidence", "enum:confidence",
                "sources", "strs!", "notes", "str");
        // DC-05 (D80): a dated exchange control on money leaving the country (CrossBorderFees): the wait in days and
        // the body whose permission it is (bundle eco10_control_<body>); until inclusive
        spec("country_exchange_control", "from", "date!", "until", "date", "days", "int!", "body", "str!",
                "confidence", "enum:confidence", "sources", "strs", "notes", "str");
        spec("country_currency", "currency", "ref:currency!", "from", "date", "until", "date", "notes", "str");
        // ECO-01: a money; a redenomination converts `ratio` old units into one of `to` on its day (same as validate.py)
        spec("currency", "id", "str!", "name", "str!", "symbol", "str!", "code", "str", "minorUnits", "int!",
                "display", "enum:currency_display!", "from", "date", "until", "date",
                "redenominations", "list:redenomination", "confidence", "enum:data_confidence!", "sources", "strs!",
                "notes", "str");
        spec("redenomination", "date", "date!", "to", "ref:currency!", "ratio", "num!", "minorUnits", "int",
                "display", "enum:currency_display", "confidence", "enum:data_confidence", "sources", "strs",
                "notes", "str");
        spec("profession", "id", "str!", "name", "str!", "playerSelectable", "bool!");
        spec("occupation", "id", "str!", "name", "str!", "category", "enum:occupation_category!", "bonuses", "attrs!",
                "notes", "str");
        spec("names", "country", "ref:country!", "firstNames", "strs!", "lastNames", "strs!");
        // RG-1a (D75, REGENS.md §6.1): names/<country>.json from tools/data/build_name_pools.py; nothing reads it yet (RG-1b)
        spec("name_pool", "country", "ref:country!", "generatedBy", "str!", "barRule", "str!", "decades",
                "list:name_decade!", "barred", "strs!", "notes", "str", "female", "list:female_decade", "barredSurnames", "strs");
        // SUCC-12 (D83 Q-1): women's first names per birth decade, a source on each row
        spec("female_decade", "decade", "int!", "source", "str!", "confidence", "enum:confidence!", "firstNames",
                "weights!", "notes", "str");
        spec("name_decade", "decade", "int!", "origin", "enum:name_origin!", "people", "int!", "firstNames",
                "weights!", "lastNames", "weights!");
        // G-08: the bottom clubs seek re-election at the annual meeting (seasons starting in From..Until)
        spec("competition", "id", "str!", "name", "str!", "longName", "str", "type", "enum:competition_type!",
                "sources", "strs!", "notes", "str", "reElectionPlaces", "int", "reElectionFrom", "int",
                "reElectionUntil", "int", "annualMeetingAfterDays", "int", "annualMeetingConfidence",
                "enum:confidence", "level", "int", "country", "ref:country", "authority", "str",
                // SCO-CUP2: a cup not played in the seasons starting suspendedFrom..suspendedUntil (a war)
                "suspendedFrom", "int", "suspendedUntil", "int", "suspendedSources", "strs",
                // C2-18a: the first season the cup engine opens an edition; pyramidStage: never (the pyramid plays it)
                "openFrom", "int", "pyramidStage", "bool",
                // SCO-1890 (D58): a league founded during the game: its day, and the clubs that enter the world then
                "founded", "datetime", "founders", "refs?:club",
                // FOUND-DIV3: the competition a founded league takes over on its day (Third South of 1921)
                "replaces", "ref:competition",
                // ER65-01 (D73 Q4): the scope family: an era event scoped to it reaches this competition
                "family", "ref:competition",
                // PACK-89: the country's clubs that enter the world on the founding day outside the league
                "leaguelessClubs", "refs?:club",
                // C2-01 (D73 Q2, COMPETITIONS_V2 §2.2-2.4): dated format, table and stage blocks; nothing reads them yet
                "format", "list:competition_format", "table", "list:table_block", "stages", "list:stage_block",
                // C2-10/C2-11: dated cup tie rules, read by TieRules (a block may name its rounds)
                "ties", "list:tie_block",
                // C2-11: dated cup structure (stages' draws, exemptRound, optIn), read by CupStructure
                "structure", "list:cup_structure",
                // C2-16: dated simulation depth (full, quick, digest), read by LeagueDepth
                "depth", "list:depth_block",
                // ARG67-19: an edition never finished (the 1970 Copa Argentina): season, stage, dated note
                "abandoned", "list:cup_abandoned",
                // ARG67-23: a league's dated mini-tournament (the Torneo de los 4), read by MiniTournament
                "miniTournaments", "list:mini_tournament");
        spec("mini_tournament", "from", "seasonkey!", "until", "seasonkey", "league", "ref:competition!",
                "afterRound", "int!", "places", "int!", "champion", "enum:mini_champion!", "format", "enum:mini_format!",
                "finalLegs", "int!", "finalReplays", "int", "holder", "ref:club", "sources", "strs", "confidence", "enum:data_confidence",
                "notes", "str");
        spec("cup_abandoned", "season", "int!", "after", "str!", "note", "str!", "sources", "strs!",
                "confidence", "enum:confidence");
        spec("depth_block", "from", "seasonkey!", "until", "seasonkey", "depth", "enum:league_depth!",
                "sources", "strs", "confidence", "enum:data_confidence", "notes", "str");
        // MGR-01 (D73, MANAGER_CAREER §2-§5): the role ladder; same specs as tools/data/validate.py, rules in Ladder.check
        spec("role_ladder", "id", "str!", "rungs", "list:ladder_rung", "posts", "list:ladder_post",
                "countries", "list:ladder_country", "confidence", "enum:data_confidence!", "sources", "strs!",
                "notes", "str");
        spec("ladder_rung", "id", "enum:ladder_rung!", "rank", "int!", "name", "str!", "powers", "list:ladder_power!",
                "notes", "str");
        spec("ladder_power", "power", "enum:ladder_power!", "holder", "enum:power_holder!", "or", "enum:power_holder",
                "proposer", "enum:power_holder", "notes", "str");
        spec("ladder_post", "id", "enum:ladder_post!", "name", "str!", "coveredBy", "enum:ladder_post", "notes", "str");
        spec("ladder_country", "country", "ref:country!", "rungs", "list:ladder_step!", "posts", "list:ladder_step",
                "labels", "list:ladder_label!", "clubs", "list:ladder_club", "bodies", "list:ladder_step", "elections", "list:ladder_election",
                "notes", "str");
        // MGR-12: when a country's club bodies hold their elections
        spec("ladder_election", "from", "date!", "every", "int!", "month", "int!", "day", "int!", "spread", "int",
                "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // MGR-02: a club's own sourced rung dates and, where sourced, who picks its side on the secretary-manager rung
        spec("ladder_club", "club", "ref:club!", "rungs", "list:ladder_step!", "select", "enum:power_holder",
                "notes", "str");
        spec("ladder_step", "of", "str!", "from", "date!", "confidence", "enum:data_confidence!", "sources", "strs!",
                "notes", "str");
        spec("ladder_label", "of", "str!", "label", "str!", "native", "str", "from", "date", "notes", "str");
        // C2-01 (D73, COMPETITIONS_V2 §2): same specs as tools/data/validate.py; rules in CompetitionsV2Checks
        spec("pyramid", "id", "str!", "name", "str", "body", "str!", "country", "ref:country!",
                "levels", "list:pyramid_level!", "links", "list:pyramid_link", "feeders", "strs",
                // ER66-06c (D80): its automatic up/down links move clubs by the final table even with a down link
                // (no votes; PyramidRollCall), e.g. Argentina's Primera from 1967
                "movesByTable", "bool",
                "lapses", "list:division_lapse", "nationalCup", "ref:competition", "belowLevel", "int", "sources", "strs!",
                "confidence", "enum:data_confidence!", "notes", "str");
        spec("pyramid_level", "from", "seasonkey!", "until", "seasonkey", "level", "int!",
                "divisions", "refs:competition!", "formedBy", "obj:division_formation", "notes", "str");
        // C2-09: a division's formation (`vote`: the body's election fills it) and a league's lapse below a club count
        spec("division_formation", "kind", "enum:formed_by!", "minimumClubs", "int", "replaces", "str",
                "sources", "strs", "confidence", "enum:data_confidence", "notes", "str");
        spec("division_lapse", "division", "str!", "minimumClubs", "int!", "from", "seasonkey", "until", "seasonkey",
                "sources", "strs", "confidence", "enum:data_confidence", "notes", "str");
        spec("pyramid_link", "from", "seasonkey!", "until", "seasonkey", "upper", "int", "lower", "int!",
                "up", "list:pyramid_move", "down", "list:pyramid_move", "exit", "list:pyramid_move", "eraKey", "str",
                "sources", "strs", "confidence", "enum:data_confidence", "notes", "str");
        spec("pyramid_move", "kind", "enum:pyramid_move!", "count", "int", "perGroup", "int", "places", "nums",
                "pairs", "int", "pairing", "enum:pairing", "legs", "int", "venue", "enum:venue_kind",
                "tie", "enums:tie_rule", "upperPlaces", "nums", "lowerPlaces", "nums", "format", "enum:playoff_format",
                "groupSize", "int", "qualify", "int", "seasons", "int", "minSeasons", "int", "by", "enum:assign_by",
                "body", "str", "chairs", "int", "targetSize", "int", "fillFrom", "enums:pyramid_move", "eraKey", "str",
                "blocking", "bool", "held", "bool", "competition", "ref:competition",
                "sources", "strs", "confidence", "enum:data_confidence", "notes", "str");
        spec("competition_format", "from", "seasonkey!", "until", "seasonkey", "entry", "obj:competition_entry",
                "qualificationDay", "monthday", "venue", "enum:venue_kind", "finalGround", "ref:ground",
                "sources", "strs", "confidence", "enum:data_confidence", "notes", "str");
        spec("competition_entry", "optIn", "bool", "pyramid", "ref:pyramid", "levels", "nums",
                "qualifyingRounds", "int", "properClubs", "int", "exempt", "list:entry_exempt", "notes", "str");
        spec("entry_exempt", "who", "enum:exempt_who!", "round", "str!", "level", "int", "count", "int",
                "notes", "str");
        spec("table_block", "from", "seasonkey!", "until", "seasonkey", "points", "nums!",
                "order", "enums:table_order!", "tableTie", "obj:table_tie_rules", "deductions", "bool",
                "eraKey", "str", "sources", "strs", "confidence", "enum:data_confidence", "notes", "str");
        spec("table_tie_rules", "title", "enum:table_tie", "promotion", "enum:table_tie",
                "relegation", "enum:table_tie");
        spec("stage_block", "from", "seasonkey!", "until", "seasonkey", "kind", "enum:stage_kind!",
                "rounds", "str", "legs", "int", "draw", "enum:draw_kind", "tie", "enums:tie_rule",
                "venue", "enum:venue_kind", "groups", "int", "groupSize", "int", "qualify", "int",
                "order", "enums:table_order", "points", "nums", "opens", "monthday", "closes", "monthday",
                "draws", "strs", "winners", "strs", // ARG67-28
                "sources", "strs", "confidence", "enum:data_confidence", "notes", "str");
        spec("tie_block", "from", "seasonkey!", "until", "seasonkey", "rounds", "str", "legs", "int",
                "tie", "enums:tie_rule!", "awayGoalsFrom", "seasonkey",
                "sources", "strs", "confidence", "enum:data_confidence", "notes", "str");
        // C2-11: a dated cup structure block (engine/cup/CupStructure), same fields as validate.py
        spec("cup_structure", "from", "seasonkey!", "until", "seasonkey", "pyramid", "ref:pyramid",
                "qualifyingRounds", "int", "stages", "list:structure_stage", "exemptRound", "list:structure_exempt",
                "optIn", "obj:structure_opt_in", "sources", "strs", "confidence", "enum:data_confidence",
                "notes", "str");
        spec("structure_stage", "rounds", "str!", "draw", "enum:draw_kind!", "notes", "str",
                // C2-12: a groups stage (sections as mini-leagues, `then` the knockout round they feed)
                "kind", "enum:stage_kind", "groupSize", "int", "legs", "int", "maxMatches", "int", "qualify", "int",
                "points", "nums", "order", "enums:table_order", "then", "str");
        spec("structure_exempt", "round", "str!", "level", "int", "league", "ref:competition",
                "who", "enum:structure_who", "notes", "str");
        spec("structure_opt_in", "levels", "nums", "decline", "int", "declined", "strs", "notes", "str");
        spec("qualification", "to", "ref:competition!", "from", "seasonkey!", "until", "seasonkey",
                "qualificationDay", "monthday", "edges", "list:qualification_edge!",
                "constraints", "enums:qualification_constraint", "excludeIfIn", "refs:competition",
                "perAssociation", "int", "fallback", "enum:qualification_fallback", "sources", "strs!",
                "confidence", "enum:data_confidence!", "notes", "str",
                // C2-13 (engine/cup/Qualification): the most clubs the edges name, only the named enter
                "count", "int", "closed", "bool");
        spec("qualification_edge", "source", "enum:qualification_source!", "competition", "ref:competition",
                "pyramid", "ref:pyramid", "level", "int", "topFlights", "bool", "places", "nums",
                "perAssociation", "int", "stage", "str", "count", "int", "clubs", "refs:club", "notes", "str",
                // C2-13: down the table to the cap, the round its clubs enter, its own fallback and day
                "fill", "bool", "round", "str", "fallback", "enum:qualification_fallback",
                "qualificationDay", "monthday",
                // CONT-05: the day a WITHDRAWAL row was announced (the news line)
                "date", "date",
                // CONT-06: a REGIONAL edge's country; an INVITATION edge's city list (the Fairs Cup)
                "country", "ref:country", "cities", "list:qualification_city",
                // ER66-03: a CUP_WINNER edge's league: only its clubs may take the place, else it passes down its table
                "league", "ref:competition",
                // ARG67-01b: a LEAGUE_PLACE edge's places taken in each section (zone) of the table
                "perSection", "bool",
                // ARG67-03: which season of the league feeds the entry
                "season", "enum:qualification_season",
                // ARG67-12: a PLAYOFF edge's tie rule and venue rule
                "tieRule", "enum:qualification_tie_rule", "venue", "enum:qualification_venue",
                // ARG67-24: the language key of the edge's history line (a club's real route that year)
                "story", "str", "storyClubs", "refs:club");
        // CONT-06: a city's clubs are soft refs (a club only a later pack holds, as a founder in a core-only tree)
        spec("qualification_city", "id", "str!", "name", "str", "clubs", "refs?:club!", "notes", "str");
        // MC-01 (D58): who runs a country's football: parent = the law body above it; ids stay derived at load
        spec("authority", "id", "str!", "name", "str!", "shortName", "str", "country", "ref:country!", "parent", "str",
                "level", "int", "founded", "datetime!", "sources", "strs!",
                // PROMO-BODIES: when it ended, the dates its parent held it, how sure the record is
                "dissolved", "datetime", "parentFrom", "datetime", "parentUntil", "datetime", "confidence",
                "enum:confidence", "notes", "str",
                // ARG-PLAY-3 (D71 Q4): strict amateurism: no wages, fees or retain and transfer before this day
                "amateurUntil", "datetime",
                // FIX-ARG-BODIES-PTS: the leagues the body ran (words, the data holds no competition for some)
                "ran", "strs",
                // SCOT-PLAY-1: the amateur rule holds only in a career whose start season plays the body's country
                "amateurStartOnly", "bool",
                // ARG67-03: the kind of body (regional = a provincial league's) and the names it bore by date
                "kind", "enum:authority_kind", "nameHistory", "list:country_name");
        // H-05: origin, nicknames, rivals, nameHistory (the prose is in text/<lang>/history.json)
        spec("club", "id", "str!", "name", "str!", "fullName", "str", "founded", "int", "foundedOn", "date",
                "country", "ref:country!",
                "sources", "strs!", "notes", "str", "origin", "enum:club_origin", "nicknames", "list:nickname",
                "rivals", "refs:club", "rivalryNames", "list:rivalry_name", "nameHistory", "list:club_name",
                // PLACE-01 (D61 F7): the town the club belongs to (places.json id), optional
                "place", "ref:place",
                // FIX-ASMR-03 (D89): the province (a slug of mods/states/<country>.txt), read by the bloc "regions"
                "province", "str",
                // W65-10 (WORLD_1965 §5.2): an L1 AI-only club and the sourced stars its generated squad is built around
                "aiOnly", "bool", "stars", "refs:person",
                // W65-15 (WORLD_1965 Q2): the states the club played for by date, when its successors are ambiguous
                "stateHistory", "list:club_state",
                // FILLER-FLAG: a generated club the sources do not name (set by the builder that made it)
                "generated", "bool");
        spec("club_state", "from", "date", "until", "date", "country", "ref:country!");
        // PLACE-01 (D61 F7): a town or city with its population by year (docs/DATA_MODEL.md "Places"); same as validate.py
        spec("place", "id", "str!", "name", "str!", "kind", "enum:place_kind!", "area", "ref:area", "country",
                "ref:country!", "aliases", "strs", "population", "list:place_population", "lat", "num", "lon", "num",
                "confidence", "enum:data_confidence!", "sources", "strs", "notes", "str");
        spec("place_population", "year", "int!", "population", "int!", "confidence", "enum:data_confidence!",
                "sources", "strs", "notes", "str");
        spec("nickname", "name", "str!", "from", "int", "to", "int", "period", "bool", "sources", "strs!");
        spec("rivalry_name", "club", "ref:club!", "name", "str!"); // ARGD-05, same as validate.py
        spec("club_name", "name", "str!", "from", "int!", "to", "int", "rename", "bool", "sources", "strs!");
        spec("history_club", "hook", "str!", "history", "strs!", "seasons", "seasontexts", "historyFrom", "strs", "hookFrom", "date", "sources", "strs!");
        spec("history_person", "bio", "str!", "sources", "strs!");
        spec("ground", "id", "str!", "name", "str!", "opened", "int", "capacity", "int", "value", "num",
                "description", "str", "landValue", "num", "ownedByClub", "bool", "annualRent", "num",
                "sources", "strs!", "notes", "str",
                // HON-a (D82 Q-7): the figures that are game estimates (capacity, value, landValue, annualRent)
                "estimates", "strs",
                // GRD-01 (D61 F4): a ground through time (docs/DATA_MODEL.md); all optional
                "capacityHistory", "list:ground_capacity", "works", "list:ground_work", "recordGate", "obj:ground_record",
                "closed", "obj:ground_closed", "floodlights", "obj:ground_floodlights",
                // ENGREV-13/21: who owned the ground and what it cost, by season (at that date's money)
                "tenureHistory", "list:ground_tenure");
        spec("ground_tenure", "from", "int!", "owned", "bool", "annualRent", "num", "value", "num", "landValue", "num",
                "confidence", "enum:data_confidence!", "sources", "strs", "notes", "str");
        spec("ground_capacity", "from", "int!", "capacity", "int!", "confidence", "enum:data_confidence!", "sources",
                "strs", "notes", "str");
        spec("ground_work", "date", "date!", "kind", "str", "name", "str", "places", "int", "confidence",
                "enum:data_confidence!", "sources", "strs", "notes", "str");
        spec("ground_floodlights", "date", "date!", "confidence", "enum:data_confidence!", "sources", "strs",
                "notes", "str");
        spec("ground_record", "date", "date!", "attendance", "int!", "confidence", "enum:data_confidence!", "sources",
                "strs", "notes", "str");
        spec("ground_closed", "date", "date!", "successor", "ref:ground", "confidence", "enum:data_confidence!",
                "sources", "strs", "notes", "str");
        spec("person", "id", "str!", "firstName", "str!", "lastName", "str!", "born", "date!", "country",
                "ref:country!", "confidence", "enum:confidence!", "sources", "strs!", "notes", "str",
                "birthArea", "ref:area", "nicknames", "list:nickname", "knownAs", "str",
                // PREP-FILL (Q-1 A): a generated filler man (tools/data/fill_squad.py), always a placeholder
                "generated", "bool");
        spec("season", "id", "str!", "name", "str!", "description", "str", "start", "datetime!", "sources", "strs!",
                "countries", "refs:country!", "editions", "list:edition!", "calendar", "obj:calendar",
                "countryCalendars", "list:calendar",
                // W65-11 (WORLD_1965 Q8): the world pack decides each country's tier (country id -> T1..T4)
                "countryTiers", "countrytiers",
                // START-89b: men released at the start season's retained lists, free on day one
                "freeAgents", "refs:person",
                // GATE-SCOPE2: history-only season flag; data only, the game ignores it
                "historyOnly", "bool",
                // SCOT-PLAY-1: the only countries a career may start in on this start season (empty = any selected)
                "startCountries", "refs:country",
                // DC-04b (D80): a calendar-year start whose other countries join from their own packs (was COMPANION_FROM_YEAR)
                "companions", "bool",
                // POL-14: where a new career starts by default ("opening" = the first League day); data, not Java (D80)
                "startAt", "str");
        spec("edition", "id", "str!", "competition", "ref:competition!", "name", "str!", "participants",
                "refs:club!", "sources", "strs!", "notes", "str", "neutralVenues", "obj:neutral_venues",
                "format", "obj:cup_format", "namesOnly", "bool", // FIX-TUC65: the listed clubs are a sample, never a full list
                // RS-01: a division in regional sections and how its champion is decided (engine/season/LeagueSections)
                "sections", "list:league_section", "sectionOutcome", "obj:section_outcome");
        spec("league_section", "id", "str!", "name", "str!", "clubs", "refs:club!", "notes", "str");
        spec("section_outcome", "champion", "enum:section_champion!", "confidence", "enum:data_confidence!",
                "sources", "strs", "notes", "str");
        // GD-PACK (VAL-03): a cup edition's entry rule; a season's real AGM outcomes (reference only, D17); a sourced
        // move of a man between two squads of one season. Same fields as tools/data/validate.py.
        spec("cup_format", "qualifyingRounds", "int!", "properClubs", "int!", "exempt", "obj:cup_exempt!",
                "sources", "strs", "notes", "str",
                // FA-QUAL65: the start season's qualifying days and late entrants (start state, read by DatabaseLoader)
                "qualifyingDays", "strs", "qualifyingEntry", "list:cup_entry_round");
        spec("cup_entry_round", "round", "str!", "clubs", "refs:club!", "confidence", "enum:data_confidence!",
                "notes", "str");
        spec("cup_exempt", "rule", "enum:cup_exempt_rule!", "round", "str!", "plusLeague", "bool", "count", "int!",
                "confidence", "enum:data_confidence!", "notes", "str");
        spec("season_history", "id", "str!", "kind", "enum:season_history_kind!", "date", "date", "clubs", "refs:club",
                "summary", "str!", "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str",
                "edition", "str", "points", "int", "competition", "ref:competition"); // FIX-SCO65-A
        spec("squad_move", "person", "ref:person!", "from", "ref:club!", "to", "ref:club!", "date", "date",
                "source", "str!");
        // P2-14 (D30 A9): the season calendar (engine/temporal/CalendarRules) and a cup's neutral grounds
        // (engine/cup/NeutralVenues); a date rule needs exactly one anchor (checkRules), as in validate.py
        spec("calendar", "league", "obj:calendar_league", "cups", "list:calendar_cup", "notes", "str",
                "country", "ref:country", "inverted", "bool", "seasonTurns", "monthday", "rollover", "monthday",
                // ARG67-04: a `countryCalendars` entry of a regional body (an authority id): its divisions' own calendar
                "body", "str");
        spec("calendar_league", "opens", "obj:day_rule!", "closes", "obj:day_rule!", "midweek", "enum:weekday", "matchDay", "enum:weekday",
                "noMatchOn", "monthdays", "extraDays", "monthdays", "breakFrom", "monthday", "breakTo", "monthday", "founding", "monthday", "sources", "strs!", "notes", "str");
        spec("calendar_cup", "competition", "ref:competition!", "opens", "obj:day_rule!", "firstDraw", "obj:day_rule!",
                "laterDraws", "enum:later_draws!", "drawDaysAfterRound", "int", "final", "obj:day_rule!",
                "properFrom", "monthday!", "daysBetweenRounds", "int!", "earlyRoundsOn", "enum:weekday",
                "maxEarlyRounds", "int", "roundDays", "monthdays", "groupDays", "monthdays", "legPairs", "monthdays", "tieDays", "monthdays", "roundDaysSource", "str", "roundDaysConfidence", "enum:confidence", "sources", "strs!", "notes", "str");
        spec("day_rule", "onOrAfter", "monthday", "onOrBefore", "monthday", "weekday", "enum:weekday!",
                "confidence", "enum:confidence!", "source", "str", "notes", "str");
        spec("neutral_venues", "rounds", "list:neutral_round!", "gate", "enum:neutral_gate!", "gateConfidence",
                "enum:confidence!", "sources", "strs!", "notes", "str");
        spec("neutral_round", "round", "enum:cup_round!", "grounds", "refs:ground!", "confidence", "enum:confidence!",
                "notes", "str");
        // E-01 positions / dribbling: keyed by a person id of `players` (checked in checkSquadRoles)
        spec("squad", "club", "ref:club!", "ground", "ref:ground", "balance", "num", "currency", "ref:currency",
                "manager", "ref:person", "managerPost", "str", "managerPostUntil", "str", "president", "ref:person", "wageBill", "num", "wageBillFit", "str", "subscriptions", "num", "leagueCrowdAverage", "int", "foreignGuarantee", "num", "socios", "int", "players", "refs:person!",
                "notes", "str", "moves", "list:squad_move", "positions", "map:squad_position", "dribbling", "map:squad_dribbling", "fanTiers", "tiers:person",
                "ratings", "map:squad_rating", "footballIq", "map:squad_footballIq", "fame", "map:squad_fame");
        spec("squad_rating", "tier", "int", "R", "num", "confidence", "num", "roles", "enums:rating_role!", "source",
                "str!", "evidence", "obj:squad_evidence");
        // RAT-E8: the counted facts behind an R, shown on the man's page as its "why" line
        spec("squad_evidence", "leagueApps", "int", "leagueGoals", "int", "cupApps", "int", "caps", "int", "captain", "bool",
                "honours", "strs");
        // START65-15 (RG-2): caps and honours of a man with no rating entry; reputation only
        spec("squad_fame", "caps", "int", "honours", "strs", "source", "str!");
        spec("squad_position", "position", "enum:position!", "source", "enum:position_source!");
        spec("squad_dribbling", "value", "int!", "source", "str!");
        // FUT-03 IQ-03: a sourced football sense value (most are placeholders per D30 until research gives evidence)
        spec("squad_footballIq", "value", "int!", "source", "str!", "confidence", "enum:confidence!", "notes", "str");
        spec("nationality_modifier", "country", "ref:country!", "modifiers", "attrs!", "notes", "str",
                "footballingStrength", "num");
        spec("region", "id", "str!", "name", "str!", "country", "ref:country!", "modifiers", "attrs!",
                "places", "strs", "notes", "str");
        // one real match of a season (E-00b): reference data only (D17), read by the history screens and calibration
        // tests, never to schedule or decide a match; "played or walkover" is checked by validate.py
        spec("result", "edition", "ref:edition!", "round", "str", "date", "date", "home", "ref:club!", "away",
                "ref:club!", "homeGoals", "int", "awayGoals", "int", "walkover", "ref:club", "attendance", "int",
                "venue", "str", "source", "str!", "notes", "str");
        // G-04: one-season engagements of a season per club standing, money in shillings a week (DATA_MODEL.md)
        spec("contract_band", "standing", "enum:club_standing!", "country", "str", "clubs", "refs:club", "professionalShare", "num!",
                "seasonWageMin", "num!", "seasonWageMax", "numornone!", "summerWageMin", "num!", "summerWageMax", "numornone!",
                "summerPayShare", "num!", "amateurExpenses", "num!", "minimumSquad", "int!", "squadSize", "int!",
                "confidence", "enum:confidence!", "sources", "strs!", "notes", "str");
        // G-12a: a club standing's money outside its players' wages: starting balance and subscriptions in pounds,
        // admission in pence, shares 0-1 (DATA_MODEL.md)
        spec("economy", "standing", "enum:club_standing!", "country", "str", "startingBalance", "num!", "leagueAdmissionPence", "num!",
                "cupAdmissionPence", "num!", "friendlyAdmissionPence", "num!", "friendlyCrowd", "num!",
                "friendlyCrowdMax", "int!", "subscriptions", "num!", "overheads", "num!", "friendlyChance", "num!",
                "idleFriendlyChance", "num", "friendlyGuarantee", "num", "domesticGuaranteeShare", "num", "friendlyGateShare", "num", "admissionSteps", "nums",
                "leagueCrowdScale", "num", "leagueCrowdPull", "num", "leagueCrowdLevels", "nums", "leagueCrowdCarry", "bool", "wageShare", "num",
                "confidence", "enum:confidence!", "sources", "strs!", "notes", "str");
        spec("pack", "id", "str!", "name", "str!", "version", "int!", "dataVersion", "int!", "seasons", "strs!",
                "startSeasons", "strs", "hiddenStart", "bool", "files", "strs!", "squadTarget", "int", "level", "str", "sources", "strs", "notes", "str");
        // R-02 (docs/design/RECRUITMENT_AND_TRIALS.md §6): money in pence (240 to the pound)
        // FIX-1211a (D80): the country whose clubs the rule binds
        spec("rule", "id", "str!", "rule", "enum:rule_kind!", "country", "ref:country!", "from", "date!", "until", "date", "body",
                "enum:rule_body!", "appliesTo", "enum:applies_to!", "days", "int", "miles", "int", "years", "int",
                "pence", "int", "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        spec("wage", "id", "str!", "type", "enum:wage_type!", "from", "date!", "until", "date", "standing",
                "enum:standing!", "club", "ref:club", "person", "ref:person", "weeklyPence", "int",
                "summerWeeklyPence", "int", "minWeeklyPence", "int", "maxWeeklyPence", "int",
                // ECO-11: a country's own bands in its money (minWeekly/maxWeekly), a country's cap (maxMonthly)
                "country", "ref:country", "currency", "ref:currency", "minWeekly", "num", "maxWeekly", "num",
                "maxMonthly", "num", "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        spec("origin", "id", "str!", "name", "str!", "occupations", "refs:occupation!", "sourceKinds",
                "enums:source_kind!", "nudges", "attrs!", "literacyShift", "int!", "confidence",
                "enum:data_confidence!", "sources", "strs!", "notes", "str");
        spec("origin_club", "id", "str!", "name", "str!", "kind", "enum:origin_club_kind!", "place", "str!",
                "country", "ref:country!", "area", "ref:area", "founded", "int", "club", "ref:club", "origins",
                "refs:origin", "confidence", "enum:confidence!", "sources", "strs!", "notes", "str");
        // R-11a (design §10)
        spec("language", "id", "str!", "name", "str!", "countries", "refs:country!", "sources", "strs!", "notes",
                "str");
        spec("area", "id", "str!", "name", "str!", "country", "ref:country!", "weight", "num!", "places", "strs",
                "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // G-02 (D19-3): one record per injury kind
        spec("injury", "id", "str!", "kind", "enum:injury_kind!", "chancePerMatch", "num!", "minDays", "int!",
                "maxDays", "int!", "returnChance", "num", "strengthWhileHurt", "num", "confidence",
                "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // R-03 (RECRUITMENT_AND_TRIALS.md 3.2): a candidate pool region, its upbringing (Q14) and real men (Q2)
        spec("pool_region", "id", "str!", "name", "str!", "country", "ref:country!", "area", "ref:area", "places",
                "strs!", "clubs", "refs:club!", "size", "int!", "monthly", "int!", "sourceKinds", "enums:source_kind!",
                "originClubs", "refs:origin-club", "localClubs", "strs!", "foreignBorn", "shares:country",
                "upbringing", "obj:upbringing!", "people", "list:pool_person", "community", "ref:country",
                "careerCountries", "refs:country", "from", "int", "until", "int", "communities", "shares:country",
                "confidence", "enum:data_confidence!",
                "sources", "strs!", "notes", "str");
        // R-05 (RECRUITMENT_AND_TRIALS.md 3.3): a paper to advertise in, an agent who sells names
        spec("newspaper", "id", "str!", "name", "str!", "place", "str!", "region", "ref:pool-region!", "founded",
                "int!", "costPence", "int!", "replies", "num!", "replyMinDays", "int!", "replyMaxDays", "int!",
                "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // NP-04: a regional paper (its voice and its look); no region = the fallback paper; ARG-PLAY-5: a country = that country's own press
        spec("press_paper", "id", "str!", "name", "str!", "tagline", "str!", "regions", "refs?:pool-region!", "tone",
                "enum:paper_tone!", "palette", "enum:paper_palette!", "rule", "enum:paper_rule!", "mastheadScale",
                "enum:paper_masthead_scale!", "mastheadAlign", "enum:paper_align!", "columns", "int!", "headings",
                "enum:paper_headings!", "favours", "refs:club!", "needles", "refs:club!", "rumourAppetite", "int!",
                "phrasesWin", "strs!", "phrasesDraw", "strs!", "phrasesLoss", "strs!", "phrasesNeedleWin", "strs!",
                "phrasesNeedleLoss", "strs!", "founded", "int", "closed", "int", "country", "ref:country", "from", "int",
                "until", "int", "provinces", "strs", "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        spec("agent", "id", "str!", "name", "str!", "place", "str!", "region", "ref:pool-region!", "feePence",
                "int!", "names", "int!", "inflate", "int!", "from", "int", "until", "int", "clubCountries",
                "refs:country", "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // G-09: a training session, an intensity, an era's default week, a special week away, a scalar rule
        spec("training_activity", "id", "str!", "group", "enum:training_group!", "attributes", "strs!", "condition",
                "num!", "injury", "num!", "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        spec("training_intensity", "id", "str!", "trainedShare", "num!", "up", "num!", "down", "num!", "condition",
                "num!", "injury", "num!", "drain", "num", "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        spec("training_plan", "id", "str!", "from", "int!", "until", "int", "monday", "ref:training-activity!",
                "tuesday", "ref:training-activity!", "wednesday", "ref:training-activity!", "thursday",
                "ref:training-activity!", "friday", "ref:training-activity!", "saturday", "ref:training-activity!",
                "intensity", "ref:training-intensity!", "cupWeek", "bool!", "confidence", "enum:data_confidence!",
                "sources", "strs!", "notes", "str");
        spec("training_week", "id", "str!", "example", "str!", "days", "int!", "activities",
                "refs:training-activity!", "intensity", "ref:training-intensity!", "costPence", "int!", "condition",
                "num!", "injury", "num!", "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        spec("training_template", "id", "str!", "monday", "ref:training-activity!", "tuesday",
                "ref:training-activity!", "wednesday", "ref:training-activity!", "thursday", "ref:training-activity!",
                "friday", "ref:training-activity!", "saturday", "ref:training-activity!", "intensity",
                "ref:training-intensity!", "aiFromMonth", "int", "aiUntilMonth", "int", "confidence",
                "enum:data_confidence!", "sources", "strs!", "notes", "str");
        spec("training_rule", "id", "str!", "value", "num!", "confidence", "enum:data_confidence!", "sources",
                "strs!", "notes", "str");
        // G-10: one record per fan-meter rule
        spec("committee_rule", "id", "str!", "value", "num!", "confidence", "enum:data_confidence!", "sources",
                "strs!", "notes", "str");
        spec("spirits_rule", "id", "str!", "value", "num!", "confidence", "enum:data_confidence!", "sources",
                "strs!", "notes", "str");
        // DELEG-01: one record per delegable inbox category/messageType (who may answer it, the AI default)
        spec("delegation_rule", "id", "str!", "scope", "str!", "key", "str!", "eligible", "strs!", "default", "str!",
                "delegable", "bool!", "weights", "obj:delegation_weights", "confidence", "enum:data_confidence!",
                "sources", "strs!", "notes", "str");
        // GP-16: the one-time help line of a letter kind (`letter` = the message type, `text` = a bundle key)
        spec("letter_help", "id", "str!", "letter", "str", "kindPrefix", "str", "kindSuffix", "str", "text", "str!", "confidence", "enum:data_confidence!",
                "sources", "strs!", "notes", "str");
        // DEL-01a: a delegation scorer's placeholder weights (discipline; supporters' petition)
        spec("delegation_weights", "absence", "num", "lateTrain", "num", "drink", "num", "repeat", "num", "faPending",
                "num", "worthScale", "num", "ownMinutes", "num", "gapDays", "num", "replyDays", "num", "hearGain",
                "num", "promiseGain", "num", "standGain", "num", "lapseLoss", "num", "strengthScale", "num",
                // DEL-01b: a man's unrest; trainer applicants
                "mendIdeal", "num", "refuseIdeal", "num", "listIdeal", "num", "releaseIdeal", "num",
                "homeRefusePenalty", "num", "interviewMinutes", "num", "perShilling", "num", "declineBelow", "num");
        spec("discipline_rule", "id", "str!", "value", "num!", "confidence", "enum:data_confidence!", "sources",
                "strs!", "notes", "str");
        // ARGD-11 (D87): a country's disciplinary body, the years it sat and the formulae its notices printed
        spec("discipline_body", "id", "str!", "country", "ref:country!", "name", "str!", "from", "int!", "until", "int!",
                "confidence", "enum:data_confidence!", "sources", "strs!", "formulae", "list:discipline_formula!",
                "notes", "str");
        spec("discipline_formula", "kind", "str!", "text", "str!", "source", "str");
        // CAL-01e: one record per club running-cost figure (ExpenseCalculator via FinanceRules)
        // ECO-08 (D73, ECONOMY_1965 §4.1): a money figure's base year and money (absent = 1888 pounds)
        spec("finance_rule", "id", "str!", "value", "num!", "baseYear", "int", "currency", "ref:currency",
                "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        spec("advice_rule", "id", "str!", "value", "num!", "confidence", "enum:data_confidence!", "sources",
                "strs!", "notes", "str");
        // FLU-01 (D-5): an influenza wave, its arrival day per pool region, the share of a squad laid low, days abed
        spec("influenza_wave", "id", "str!", "name", "str!", "arrivals", "list:influenza_arrival!", "weeks", "int!",
                "share", "num!", "minDays", "int!", "maxDays", "int!", "confidence", "enum:data_confidence!",
                "sources", "strs!", "notes", "str");
        spec("influenza_arrival", "region", "str!", "date", "date!");
        // FIX-TREAT65: a treatment option offered in a date range, with its words, numbers and injury filter
        spec("treatment_option", "id", "str!", "option", "str!", "from", "date!", "to", "date", "nameKey", "str!",
                "whyKey", "str!", "doneKey", "str!", "doneWrongKey", "str", "whyRestKey", "str", "daysShare", "num",
                "wrongChance", "num", "wrongShare", "num", "feeKnock", "int", "feePassenger", "int", "feeCarriedOff",
                "int", "riskKnock", "num", "riskPassenger", "num", "riskCarriedOff", "num", "kinds", "strs",
                "kneeOnly", "bool", "minBaseDays", "int", "confidence", "enum:data_confidence!", "sources", "strs!",
                "notes", "str",
                // DC-05 (D80): the clubs' countries it is offered to (none = every country)
                "countries", "refs:country");
        // VH-2a (D30): one vice / illness / treatment tuning number for an era (season start years from..to)
        spec("vice_tuning", "id", "str!", "group", "str!", "key", "str!", "value", "num!", "from", "int!", "to", "int",
                "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // D60 P6: one club-stature number for an era (the ceiling a club cannot rise past, the yearly step cap)
        spec("stature_tuning", "id", "str!", "group", "str!", "key", "str!", "value", "num!", "from", "int!", "to", "int",
                "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // DIFF-01: one difficulty modifier row (Easy / Normal / Hard values, its label and description)
        spec("difficulty_mod", "id", "str!", "group", "str!", "name", "str!", "easy", "num!", "normal", "num!", "hard", "num!",
                "unit", "str!", "label", "str!", "description", "str!", "confidence", "enum:data_confidence!",
                "sources", "strs!", "notes", "str",
                // CAREER-04a: the standing-policy share of the delegated-learning row (optional)
                "policyEasy", "num", "policyNormal", "num", "policyHard", "num");
        // LD-01 (D73, LEAGUE_DETAIL 3.2): a league-detail preset, D72 tiers -> the two dials (detail, playable), with
        // per-country rows that win over the tier rules; nothing in play reads it yet
        spec("detail_preset", "id", "str!", "textKey", "str!", "default", "bool", "rules", "list:detail_rule!",
                "countries", "list:detail_country", "confidence", "enum:data_confidence!", "sources", "strs!",
                "notes", "str");
        spec("detail_rule", "scope", "enum:detail_scope!", "levels", "enum:detail_levels!", "detail",
                "enum:league_detail!", "playable", "bool!", "notes", "str");
        spec("detail_country", "country", "ref:country!", "level", "int", "detail", "enum:league_detail!", "playable",
                "bool!", "notes", "str");
        // CAREER-11: one language-use number (placeholder, D30)
        spec("language_use", "id", "str!", "name", "str!", "value", "num!", "unit", "str!", "confidence",
                "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // SUCC-01 (D83): one succession / family rule number by country and from-year (placeholder, D30)
        spec("succession_rule", "id", "str!", "group", "str!", "key", "str!", "value", "num!", "country", "ref:country",
                "from", "int!", "to", "int", "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // ENGREV-21b (D80, D30): the board's aims by country and from-year, the shape of a succession rule
        spec("aims_rule", "id", "str!", "group", "str!", "key", "str!", "value", "num!", "country", "ref:country",
                "from", "int!", "to", "int", "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // ASM-03 (D89): a bloc rule (a club falls in the bloc when every row of that bloc holds) or a non-voting stakeholder
        spec("bloc_rule", "id", "str!", "type", "str!", "bloc", "str!", "criterion", "str", "op", "str", "value", "num",
                "disposition", "num", "word", "str", "body", "str", "country", "ref:country", "from", "int!", "to", "int",
                "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // ASM-15 (D89): the advisors' portfolios, alignment cells, skill range and budget (placeholder numbers, D30)
        spec("advisor_rule", "id", "str!", "type", "str!", "key", "str!", "law", "str", "ethic", "str", "wage", "num",
                "factor", "num", "lo", "int", "hi", "int", "from", "int!", "to", "int", "confidence",
                "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // ASM-21 (D89): a temptation event kind (a dated kind, never a person)
        spec("temptation", "id", "str!", "kind", "str!", "channel", "str!", "gain", "num!", "exposure", "num!",
                "delayYears", "num", "country", "ref:country", "from", "int!", "to", "int", "confidence",
                "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // ASM-23 (D89): a consequence of exposure (a dated kind, never a person)
        spec("consequence", "id", "str!", "kind", "str!", "channel", "str", "landed", "int!", "withinYears", "num!",
                "chance", "num!", "months", "int", "mandateLoss", "int", "cooldownYears", "num", "country",
                "ref:country", "from", "int!", "to", "int", "confidence", "enum:data_confidence!", "sources", "strs!",
                "seizeShare", "num", "creditEndsAtStep", "int", "strikeCap", "int", "notes", "str");
        // ASM-24 (D89): a clean tool of a president (a dated kind, never a person)
        spec("clean_tool", "id", "str!", "kind", "str!", "channel", "str!", "costMandate", "int!", "exposureCut", "num",
                "cover", "num!", "paybackMonths", "int!", "paybackMandate", "int!", "paybackTrust", "num", "costPence", "int", "country",
                "ref:country", "from", "int!", "to", "int", "confidence", "enum:data_confidence!", "sources", "strs!",
                "notes", "str");
        // CAREER-07: a secretary's background (starting differences)
        spec("career_background", "id", "str!", "name", "str!", "fame", "int!", "physical", "int!", "technical", "int!",
                "mental", "int!", "keeper", "int!", "committee", "int!", "press", "int!", "players", "int!",
                "network", "strs!", "weight", "int!",
                // REV65-05: era gate (rung secretary|manager, dated, optional country, default of its rung), as validate.py
                "rung", "str", "from", "date", "until", "date", "country", "refs:country", "default", "bool",
                "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // CHARITY-01: a local charity cup (its clubs, the month its rounds start) and one tuning number for the cups
        spec("charity_cup", "id", "str!", "name", "str!", "region", "str!", "charity", "str!", "founded", "int",
                "clubs", "refs:club!", "startMonth", "int!", "from", "int!", "to", "int", "confidence",
                "enum:data_confidence!", "sources", "strs!", "notes", "str", "organiser", "str"); // FIX-SCO65-A
        spec("charity_tuning", "id", "str!", "group", "str!", "key", "str!", "value", "num!", "from", "int!", "to",
                "int", "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // TR-1 (D30): one training tuning number for an era (season start years from..to); `text` for a name (a district)
        spec("training_tuning", "id", "str!", "group", "str!", "key", "str!", "value", "num!", "text", "str", "from",
                "int!", "to", "int", "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // TRAVEL-01 (D30): one match-travel tuning number for an era
        spec("travel_tuning", "id", "str!", "group", "str!", "key", "str!", "value", "num!", "from", "int!", "to", "int",
                "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // ORD-FOG (D30): one number of the orders to the captain (the murk order)
        spec("orders_tuning", "id", "str!", "group", "str!", "key", "str!", "value", "num!", "from", "int!", "to", "int",
                "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // CALL-UP (D44): an international match day; a capped man is called away from his club that day
        spec("international_match", "id", "str!", "date", "date!", "home", "ref:country!", "away", "ref:country!",
                "venue", "str!", "competition", "str!",
                // NAT-01 (NATIONAL_SIDES 6): optional; a record without them is today's one-day call-up
                "kickOff", "str", "stage", "str", "group", "str", "assemble", "int", "release", "int",
                "neutral", "bool", "score", "str",
                "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // NAT-01: the tournaments, who selects, and the sides; same specs as tools/data/validate.py, nothing reads them yet
        // H-14d: nameHistory = the name by date (the period name shows, `name` is the fallback); a tournament's call-up
        // rules (days of notice, squad size, men who play, quota by line, reputation gain by finish) and final replay
        spec("international_competition", "id", "str!", "name", "str!", "kind", "str!", "from", "int!", "until", "int",
                "sides", "int!", "groups", "int!", "pointsForWin", "int", "tieBreaks", "strs",
                "nameHistory", "list:competition_name", "noticeDays", "int", "squad", "int", "players", "int",
                "quota", "nums", "gain", "nums", "finalReplay", "bool", "knockoutReplay", "bool",
                // NAT-02: the body (authorities.json id) and the dated format and entry blocks
                "qualifiesFor", "str", "qualifiesAs", "ref:country", // NAT66C-01: a group's finals and the place its winner takes
                "playOffDate", "date", "playOffVenue", "str", // NAT66C-01b: the deciding match of leaders level on points
                "body", "str", "format", "list:tournament_format", "entry", "list:tournament_entry",
                "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        spec("tournament_format", "from", "date!", "until", "date", "sides", "int", "groups", "int",
                "pointsForWin", "int", "tieBreaks", "strs", "stages", "strs", "finalReplay", "bool", "sources", "strs!",
                // NAT-11: generated editions (editionsFrom..editionsUntil every cycleYears; open, qualifyingOpen = MM-DD)
                "editionsFrom", "int", "editionsUntil", "int", "cycleYears", "int", "open", "str",
                "matchdayGapDays", "int", "qualifyingOpen", "str", "qualifyingYearsBefore", "int",
                "qualifyingGroupSize", "int", "qualifyingGapDays", "int", "drawDay", "str",
                // NAT-FMT: a second group stage, the best third-placed sides and the knock-out bracket
                "secondGroups", "list:tournament_second_group", "bestThirds", "int",
                "bracket", "list:tournament_bracket",
                // NAT-FMT-COPA: fixed first-stage groups, home-and-away groups and the gaps between days
                "firstGroups", "list:tournament_slot_group", "legs", "int", "groupGapDays", "int", "stageGapDays", "int",
                "group2GapDays", "int", "legGapDays", "int", "playoffGapDays", "int", "closesOnPlayoff", "bool");
        spec("tournament_second_group", "slots", "strs!", "venue", "str");
        spec("tournament_bracket", "stage", "str!", "key", "str!", "home", "str!", "away", "str!", "legs", "int",
                "decide", "strs", "playoffVenue", "str", "dayOffset", "int", "venue", "str"); // NAT-FMT-COPA
        spec("tournament_entry", "from", "date!", "until", "date", "slots", "list:tournament_slot",
                "hostQualifies", "bool", "holderQualifies", "bool", "seeded", "bool", "sources", "strs!");
        spec("tournament_slot", "body", "str!", "count", "int!", "teams", "refs:country",
                "groups", "list:tournament_slot_group");
        // NAT-11c: a qualifying group as printed
        spec("tournament_slot_group", "teams", "refs:country!");
        // NAT-02 (NATIONAL_SIDES 2.2): an edition: a sourced draw, or slots + a seeded draw
        spec("tournament_edition", "id", "str!", "tournament", "str!", "hosts", "refs:country!", "opens", "date!",
                "closes", "date!", "qualifying", "list:tournament_slot", "finals", "list:edition_group",
                "seeded", "bool", "seed", "int", "confidence", "enum:data_confidence!", "sources", "strs!",
                "notes", "str");
        spec("edition_group", "group", "str!", "teams", "refs:country!");
        // NAT-02 (2.3): the dated slots in which a body may play friendlies or tour
        spec("national_window", "id", "str!", "body", "str", "confederation", "str", "from", "date!", "until", "date",
                "kind", "enum:window_kind!", "months", "nums", "dates", "strs", "assembleDays", "int!",
                "releaseDays", "int!", "maxMatches", "int",
                // FIX-NATREV-B (NATREV-01): travel rule, days (0/absent = the placeholder default of AiWindows)
                "gapNearDays", "int", "gapFarDays", "int", "freezeDays", "int", "confidence", "enum:data_confidence!",
                "sources", "strs!", "notes", "str");
        // NAT-02 (2.5): the national job of a body from a day
        spec("national_posts", "id", "str!", "body", "str!", "from", "date!", "until", "date",
                "posts", "list:national_post!", "budget", "obj:national_budget", "dualRole", "enum:dual_role!",
                // ASM-11: the office kinds (president, executive) of the appointing body he may not hold with the post
                "conflicts", "strs",
                "friendlyRule", "enum:friendly_rule!", "confidence", "enum:data_confidence!", "sources", "strs!",
                "notes", "str");
        spec("national_post", "id", "enum:national_post_role!", "count", "int!", "appointedBy",
                "enum:post_appointer!", "contractMonths", "int");
        spec("national_budget", "currency", "ref:currency!", "perYear", "num!", "covers", "enums:national_post_role",
                "travelNear", "num", "travelFar", "num");
        spec("selection_squad", "kind", "enum:national_match_kind!", "size", "int!");
        spec("national_selection", "id", "str!", "country", "ref:country!", "from", "date!", "until", "date",
                "mode", "str!", "person", "str", "clubMustRelease", "bool!", "leagueStops", "bool!",
                "picksAbroad", "bool!", "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str",
                // NAT-02 (2.4): league stops by kind, per-club cap, squad by kind, quota (goal, back, half, forward),
                // eligibility, may-refuse, match fee, amateurs only
                "leagueStopKinds", "enums:national_match_kind", "perClub", "int", "squads", "list:selection_squad",
                "quota", "nums", "eligibility", "enums:eligibility_rule", "playerMayRefuse", "bool",
                "matchFee", "num", "matchFeeCurrency", "ref:currency", "amateurOnly", "bool",
                // NAT-03: gentleman amateur favour, SFA ban on men barred for going south
                "amateurBonus", "num", "sfaBan", "bool");
        // H-14a: a World Cup match: a group match names both sides, a knockout one names slots ("1:A" = winner of group A, "W:qf1")
        spec("tournament_fixture", "id", "str!", "competition", "str!", "stage", "str!", "group", "str", "date", "date!",
                "home", "ref:country", "away", "ref:country", "homeSlot", "str", "awaySlot", "str", "venue", "str!",
                "score", "str", // NAT66C-01: history only (a match before the career met the edition)
                "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // NAT-D-CONF: a side's confederation by date (`until` exclusive); none on a day = no default windows then
        spec("confederation_membership", "id", "str!", "from", "date", "until", "date", "confidence",
                "enum:data_confidence!", "sources", "strs!", "notes", "str");
        spec("national_side", "id", "str!", "country", "ref:country!", "confederations", "list:confederation_membership!", "from", "date", "tier", "int!", "strength", "num!",
                "colours", "strs", "homeGrounds", "strs", "standingSquad", "strs",
                "nameHistory", "list:competition_name",
                "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // NAT-ARG67 (D88): a man the sourced line-ups printed (his pool span) and a printed line-up (history only, D17)
        spec("national_capped", "id", "str!", "country", "ref:country!", "person", "ref:person!", "link", "str",
                "club", "str", "from", "date!", "until", "date!", "caps", "int!", "firstCap", "date!", "lastCap", "date!",
                "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        spec("national_lineup", "id", "str!", "country", "ref:country!", "date", "date!", "opponent", "str!",
                "competition", "str!", "venue", "str", "xi", "strs!", "subs", "strs",
                "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // FIN-OD: Bank Rate in per cent from a day (the overdraft's interest is Bank Rate + a margin)
        // ECO-16 (D73): `country` names a country's own series (absent: the Bank of England's, used where none)
        spec("bank_rate", "id", "str!", "country", "ref:country", "date", "date!", "rate", "num!", "reason", "str",
                "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // ECO-13 (D73): a League's season-end share-out (pools money 1959-60 on, TV 1964-65 on), equal per member club
        spec("league_distribution", "id", "str!", "body", "str!", "kind", "str!", "season", "int!", "total", "num!",
                "members", "int", "competitions", "strs!", "confidence", "enum:data_confidence!", "sources", "strs!",
                "notes", "str");
        // DC-06r (D80): a member-club country row (MemberClubs): from this day its clubs count socios
        spec("member_club", "id", "str!", "country", "ref:country!", "from", "date!", "baseSocios", "int!",
                "duesPence", "int!", "duesTop", "int", "confidence", "enum:data_confidence!", "sources", "strs!",
                "notes", "str");
        // MONEY-EVENTS (FUT-05 G6): a dated real club money event (MoneyEvents): grant, loan or other, signed amount
        spec("club_money_event", "id", "str!", "club", "ref:club!", "date", "date!", "amount", "num!", "kind",
                "enum:money_event_kind!", "principal", "num", "repaymentPerSeason", "num", "years", "int", "reason",
                "str", "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // ECO-12 (D73, ECONOMY_1965): a country's dated admission (AdmissionTables); `monthly` steps toward the next
        spec("admission_price", "id", "str!", "country", "ref:country!", "currency", "ref:currency!", "date", "date!",
                "price", "num!", "monthly", "bool", "region", "str", "clubs", "refs?:club", "until", "date", "confidence",
                "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // ECO-12: a country's League gate rule from a day: the visitors' share and the league's levy (AdmissionTables)
        spec("gate_share", "id", "str!", "country", "ref:country!", "date", "date!", "visitorsShare", "num!", "levy",
                "num!", "cupVisitorsShare", "num", "cupLevy", "num", "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // ECO-02 (D73, ECONOMY_1965 §2.3): a dated exchange rate against a pivot (FxRates); one of perPivot/inPivot
        spec("exchange_rate", "id", "str!", "currency", "ref:currency!", "date", "date!", "pivot", "enum:fx_pivot!",
                "perPivot", "num", "inPivot", "num", "regime", "enum:fx_regime!", "market", "enum:fx_market",
                "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // ECO-07 (D73, ECONOMY_1965 §4.3): a country's price level on a day, in that day's money (PriceIndex)
        spec("price_index", "id", "str!", "country", "ref:country!", "currency", "ref:currency!", "date", "date!",
                "index", "num!", "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // GP-01a (FUT-05 Q-4): a market's asking-price model from a day (AskingPrice); placeholder numbers (D30)
        spec("transfer_fee_model", "id", "str!", "country", "ref:country!", "from", "date!", "basePounds", "num!",
                "ratingPower", "num!", "levelScale", "nums!", "noLeagueScale", "num!", "yearLeftShare", "num!",
                "confidence", "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // TRF-16: a dated real move an AI buyer makes in Historical (HistoricalAnchors); ids are data ids, not refs: the
        // men and clubs may live in a pack or staging only, and an anchor whose man or club is absent is skipped
        spec("transfer_anchor", "id", "str!", "date", "date!", "dateCertainty", "str", "person", "str!", "from", "str!",
                "to", "str!", "fee", "num", "currency", "ref:currency", "feeText", "str", "confidence",
                "enum:data_confidence!", "sources", "strs!", "notes", "str");
        // STAFF-ANCHOR: a dated real change in a club's staff post (StaffAnchors, Historical only); like transfer_anchor
        // the ids are data ids, not refs: a man or club absent from the save leaves the anchor skipped. `role` is a
        // profession data id (the manager's top post is `secretary`); `incoming` names a person record
        spec("staff_anchor", "id", "str!", "date", "date!", "dateCertainty", "str", "club", "str!", "role", "str!",
                "outgoing", "str", "incoming", "str!", "incomingName", "str", "confidence", "enum:data_confidence!",
                "sources", "strs!", "notes", "str");
        // TRF-02: a country's transfer market from a day (TransferMarkets); the *Param fields point at era parameters
        spec("transfer_market", "id", "str!", "country", "ref:country!", "from", "date!", "system",
                "enum:transfer_system!", "amateur", "enum:amateur_status", "eraCompetition", "str", "retainParam", "str",
                "feeCapParam", "str", "wageCapParam", "str", "feeWeeks", "num!", "feeSpan", "num!", "deadline", "str",
                "foreignImport", "enum:foreign_import!", "foreignYears", "int", "foreignQuota", "int", "contractYears", "int", "foreignCounts",
                "enums:foreign_count", "signingOnMax", "num", "playerShare", "num", "exitAllowed", "enum:exit_allowed",
                "exitAge", "int", "outsideFifa", "bool", "foreignOnField", "int", "professionalLevels", "int",
                "defectorBarMonths", "int", // TRF-15
                // ARGD-07: a closed window, the libre day and compensation, the loan limits, who pays the man's share
                "closedDuring", "strs", "libreBy", "str", "libreCompensation", "num", "loanMaxMonths", "int",
                "loansPerSeason", "int", "playerSharePaidBy", "str",
                "default", "bool", // DC-03b: the one default market (a country without a row reads it)
                "confidence", "enum:data_confidence!",
                "sources", "strs!", "notes", "str");
        // DATA-INST: a club_link names exactly one of institution | person
        spec("institution", "id", "str!", "name", "str!", "type", "enum:institution_type!", "founded", "int",
                "confidence", "enum:confidence!", "sources", "strs!", "notes", "str");
        spec("club_link", "id", "str!", "club", "ref:club!", "institution", "ref:institution", "person",
                "ref:person", "relation", "enum:link_relation!", "from", "str!", "until", "str", "channels",
                "enums:link_channel!", "strength", "int!", "endReason", "enum:link_end_reason", "confidence",
                "enum:confidence!", "sources", "strs!", "notes", "str");
        // REF-02 (D68): a real match official as printed, and one row per official, season and role (docs/DATA_MODEL.md "Match officials")
        spec("match_official", "id", "str!", "printedName", "str!", "place", "str", "person", "ref:person",
                "personCandidate", "str", "candidateNote", "str", "sameSurnamePrinted", "refs:match-official",
                "confidence", "enum:confidence!", "sources", "strs!", "notes", "str");
        spec("official_season", "id", "str!", "official", "ref:match-official!", "season", "str!", "role",
                "enum:official_role!", "association", "str", "place", "str", "matches", "list:official_match",
                "confidence", "enum:confidence!", "sources", "strs!", "notes", "str");
        spec("official_match", "date", "str!", "competition", "enum:official_competition", "competitionPrinted", "str",
                "home", "str", "away", "str", "homePrinted", "str", "awayPrinted", "str", "eventId", "str",
                "printedNote", "str", "matchNote", "str", "flags", "strs", "printedRole", "str", "source", "str");
        spec("fan_rule", "id", "str!", "rule", "enum:fan_rule_kind!", "value", "num!", "confidence",
                "enum:data_confidence!", "sources", "strs!", "notes", "str");
        spec("upbringing", "style", "str!", "tendencies", "attrs!", "chance", "num!", "confidence",
                "enum:data_confidence!", "sources", "strs!", "notes", "str");
        spec("pool_person", "person", "ref:person!", "from", "int!", "until", "int", "kind", "enum:source_kind!",
                "playsFor", "str!", "position", "enum:position", "confidence", "enum:confidence!", "sources", "strs!",
                "notes", "str");
        spec("language_rate", "area", "ref:area", "countries", "refs:country", "bornFrom", "int!", "bornUntil",
                "int!", "speaks", "shares:language", "only", "shares:language", "signsMen", "num", "signsWomen",
                "num", "parentsBorn", "shares:country", "readWriteIfSigns", "nums", "confidence",
                "enum:data_confidence!", "sources", "strs!", "notes", "str");
    }

    /** Pack-level file -> {record spec, id kind or null}. */
    static final Map<String, String[]> PACK_FILES = new HashMap<>();
    /** A pack file gone for good and where its records went (same list in tools/data/validate.py). */
    static final Map<String, String> RETIRED_FILES = Map.of("finances/gold_premium.json",
            "ECO-03 moved its records to exchange_rates.json (market `gold-premium`)");
    /** Season file -> {record spec, id kind or null}. */
    static final Map<String, String[]> SEASON_FILES = new HashMap<>();
    static {
        PACK_FILES.put("continents.json", new String[] { "continent", CONTINENT });
        PACK_FILES.put("countries.json", new String[] { "country", COUNTRY });
        PACK_FILES.put("professions.json", new String[] { "profession", PROFESSION });
        PACK_FILES.put("occupations.json", new String[] { "occupation", OCCUPATION });
        PACK_FILES.put("names.json", new String[] { "names", null });
        PACK_FILES.put("authorities.json", new String[] { "authority", null });
        PACK_FILES.put("competitions.json", new String[] { "competition", COMPETITION });
        PACK_FILES.put("clubs.json", new String[] { "club", CLUB });
        PACK_FILES.put("grounds.json", new String[] { "ground", GROUND });
        PACK_FILES.put("people.json", new String[] { "person", PERSON });
        PACK_FILES.put("recruitment/rules.json", new String[] { "rule", RULE });
        PACK_FILES.put("recruitment/wages.json", new String[] { "wage", WAGE });
        PACK_FILES.put("recruitment/origins.json", new String[] { "origin", ORIGIN });
        PACK_FILES.put("recruitment/origin_clubs.json", new String[] { "origin_club", ORIGIN_CLUB });
        PACK_FILES.put("languages.json", new String[] { "language", LANGUAGE });
        PACK_FILES.put("areas.json", new String[] { "area", AREA });
        PACK_FILES.put("language_rates.json", new String[] { "language_rate", null });
        PACK_FILES.put("injuries.json", new String[] { "injury", INJURY });
        PACK_FILES.put("recruitment/pools.json", new String[] { "pool_region", POOL_REGION });
        PACK_FILES.put("recruitment/newspapers.json", new String[] { "newspaper", NEWSPAPER });
        PACK_FILES.put("recruitment/agents.json", new String[] { "agent", AGENT });
        PACK_FILES.put("press/papers.json", new String[] { "press_paper", PRESS_PAPER });
        PACK_FILES.put("training/activities.json", new String[] { "training_activity", TRAINING_ACTIVITY });
        PACK_FILES.put("training/intensities.json", new String[] { "training_intensity", TRAINING_INTENSITY });
        PACK_FILES.put("training/plans.json", new String[] { "training_plan", TRAINING_PLAN });
        PACK_FILES.put("training/weeks.json", new String[] { "training_week", TRAINING_WEEK });
        PACK_FILES.put("training/rules.json", new String[] { "training_rule", TRAINING_RULE });
        PACK_FILES.put("training/templates.json", new String[] { "training_template", TRAINING_TEMPLATE });
        PACK_FILES.put("committee/rules.json", new String[] { "committee_rule", COMMITTEE_RULE });
        PACK_FILES.put("morale/rules.json", new String[] { "spirits_rule", SPIRITS_RULE });
        PACK_FILES.put("inbox/delegation.json", new String[] { "delegation_rule", null });
        PACK_FILES.put("help/letter_help.json", new String[] { "letter_help", null }); // GP-16
        PACK_FILES.put("discipline/rules.json", new String[] { "discipline_rule", DISCIPLINE_RULE });
        PACK_FILES.put("discipline/bodies.json", new String[] { "discipline_body", DISCIPLINE_BODY });
        PACK_FILES.put("finances/rules.json", new String[] { "finance_rule", FINANCE_RULE });
        PACK_FILES.put("finances/bank_rate.json", new String[] { "bank_rate", null });
        PACK_FILES.put("finances/league_distributions.json", new String[] { "league_distribution", null });
        PACK_FILES.put("finances/member_clubs.json", new String[] { "member_club", null });
        PACK_FILES.put("economy/money_events.json", new String[] { "club_money_event", null }); // MONEY-EVENTS
        PACK_FILES.put("finances/admission.json", new String[] { "admission_price", null });
        PACK_FILES.put("finances/gate_shares.json", new String[] { "gate_share", null });
        PACK_FILES.put("transfers/anchors.json", new String[] { "transfer_anchor", null });
        PACK_FILES.put("staff/anchors.json", new String[] { "staff_anchor", null });
        PACK_FILES.put("transfers/markets.json", new String[] { "transfer_market", null });
        PACK_FILES.put("transfers/fee_models.json", new String[] { "transfer_fee_model", null });
        PACK_FILES.put("contracts/advice.json", new String[] { "advice_rule", ADVICE_RULE });
        PACK_FILES.put("health/influenza.json", new String[] { "influenza_wave", null });
        PACK_FILES.put("health/tuning.json", new String[] { "vice_tuning", null });
        PACK_FILES.put("health/treatments.json", new String[] { "treatment_option", null });
        PACK_FILES.put("career/difficulty.json", new String[] { "difficulty_mod", null });
        PACK_FILES.put("career/language_use.json", new String[] { "language_use", null });
        PACK_FILES.put("committee/aims.json", new String[] { "aims_rule", null });
        PACK_FILES.put("career/succession.json", new String[] { "succession_rule", null });
        PACK_FILES.put("people/family.json", new String[] { "succession_rule", null });
        PACK_FILES.put("politics/blocs.json", new String[] { "bloc_rule", null });
        PACK_FILES.put("politics/advisors.json", new String[] { "advisor_rule", null });
        PACK_FILES.put("politics/temptations.json", new String[] { "temptation", null });
        PACK_FILES.put("politics/consequences.json", new String[] { "consequence", null });
        PACK_FILES.put("politics/clean_tools.json", new String[] { "clean_tool", null });
        PACK_FILES.put("career/backgrounds.json", new String[] { "career_background", null });
        PACK_FILES.put("club/stature.json", new String[] { "stature_tuning", null });
        PACK_FILES.put("club/board_traits.json", new String[] { "stature_tuning", null });
        PACK_FILES.put("detail/presets.json", new String[] { "detail_preset", null });
        PACK_FILES.put("cups/charity_cups.json", new String[] { "charity_cup", null });
        PACK_FILES.put("cups/charity_tuning.json", new String[] { "charity_tuning", null });
        PACK_FILES.put("training/tuning.json", new String[] { "training_tuning", null });
        PACK_FILES.put("travel/tuning.json", new String[] { "travel_tuning", null });
        PACK_FILES.put("orders/tuning.json", new String[] { "orders_tuning", null }); // ORD-FOG
        PACK_FILES.put("internationals/home_championship.json", new String[] { "international_match", null });
        // NAT-01: data only, nothing reads them yet (NAT-02/NAT-03 do)
        PACK_FILES.put("internationals/competitions.json", new String[] { "international_competition", null });
        PACK_FILES.put("internationals/selection.json", new String[] { "national_selection", null });
        PACK_FILES.put("internationals/sides.json", new String[] { "national_side", null });
        PACK_FILES.put("internationals/capped.json", new String[] { "national_capped", null }); // NAT-ARG67
        PACK_FILES.put("internationals/lineups.json", new String[] { "national_lineup", null });
        PACK_FILES.put("internationals/editions.json", new String[] { "tournament_edition", null }); // NAT-02
        PACK_FILES.put("internationals/windows.json", new String[] { "national_window", null });
        PACK_FILES.put("internationals/posts.json", new String[] { "national_posts", null });
        PACK_FILES.put("institutions.json", new String[] { "institution", INSTITUTION });
        PACK_FILES.put("club_links.json", new String[] { "club_link", CLUB_LINK });
        PACK_FILES.put("places.json", new String[] { "place", PLACE });
        PACK_FILES.put("officials.json", new String[] { "match_official", MATCH_OFFICIAL });
        PACK_FILES.put("official_seasons.json", new String[] { "official_season", OFFICIAL_SEASON });
        PACK_FILES.put("fans.json", new String[] { "fan_rule", FAN_RULE });
        // C2-01 (D73): data only, nothing reads them yet
        PACK_FILES.put("pyramids.json", new String[] { "pyramid", PYRAMID });
        PACK_FILES.put("qualification.json", new String[] { "qualification", null });
        // MGR-01 (D73): data only, nothing reads it yet (MGR-02 does, through Ladder.of)
        PACK_FILES.put("roles/ladder.json", new String[] { "role_ladder", null });
        PACK_FILES.put("currencies.json", new String[] { "currency", CURRENCY });
        PACK_FILES.put("exchange_rates.json", new String[] { "exchange_rate", null });
        PACK_FILES.put("price_index.json", new String[] { "price_index", null });
        SEASON_FILES.put("squads.json", new String[] { "squad", null });
        // reference only (D17, ReferenceDataGuardTest): read through history/SeasonHistory
        SEASON_FILES.put("history.json", new String[] { "season_history", null });
        SEASON_FILES.put("nationality_modifiers.json", new String[] { "nationality_modifier", null });
        SEASON_FILES.put("region_modifiers.json", new String[] { "region", REGION });
        SEASON_FILES.put("results.json", new String[] { "result", null });
        SEASON_FILES.put("contracts.json", new String[] { "contract_band", null });
        SEASON_FILES.put("economy.json", new String[] { "economy", null });
    }

    // ------------------------------------------------------------------------------------------------------------

    private final DataReport report = new DataReport();

    private final Object key = new Object();

    /**
     * What a static cache remembers of the data it was built from, to see that other data came (null for null). Never
     * the data itself: 36 such caches each kept a whole old copy (about 200 MB) alive after a new game or a load.
     */
    public static Object keyOf(GameData data) {
        return data == null ? null : data.key;
    }

    /** Every record read, in load order (live or not). */
    private final List<DataRecord> loaded = new ArrayList<>();
    /** FIX-START-HOLIDAY: {@link #loaded} by kind, in load order ({@link #all} ran over every record on each call). */
    private final Map<String, List<DataRecord>> loadedByKind = new HashMap<>();
    /** kind -> lower-case id -> live record. */
    private final Map<String, Map<String, DataRecord>> ids = new HashMap<>();
    /** kind -> lower-case id -> where, of every record read (broken ones too), to report duplicates. */
    private final Map<String, Map<String, String>> seenIds = new HashMap<>();
    /** kind -> lower-case old id -> new id. */
    private final Map<String, Map<String, String>> aliases = new HashMap<>();
    /** SAME-MAN-B (D108): the links of {@code people/same_man_links.json}, applied once after every pack is read. */
    private final List<SameManLink> sameManLinks = new ArrayList<>();
    /** spec name -> live records in load order (squads, names, modifiers...). */
    private final Map<String, List<DataRecord>> bySpec = new HashMap<>();
    private final List<String> packs = new ArrayList<>();
    /** MOD-01b: the packs read from the mods folder (also in {@link #packs}), in load order. */
    private final List<String> modPacks = new ArrayList<>();
    /** MOD-01b: the mod pack folders found but skipped as a whole (the report says why). */
    private final List<String> skippedMods = new ArrayList<>();
    /** LOAD-02: the start seasons the packs declare ({@code pack.json} {@code startSeasons}), in load order. */
    private final List<String> startSeasons = new ArrayList<>();
    /** ARG65-04 (producer Q4 A): declared start seasons New Game does not offer yet ({@code pack.json} {@code hiddenStart}) */
    private final java.util.Set<String> hiddenStarts = new java.util.HashSet<>();
    /** START-89: the start season picked at New Game or read from a save ({@link #useStartSeason}); null = default */
    private volatile String chosenStartSeason;
    /** H-05: text entries read, waiting for their keys to be resolved. */
    private final List<PendingText> pendingTexts = new ArrayList<>();
    /** H-05: language -> kind (club, person) -> canonical id -> text. */
    private final Map<String, Map<String, Map<String, HistoryText>>> texts = new HashMap<>();
    /** Pack id -> {version, dataVersion} from its pack.json, in load order. */
    private final Map<String, int[]> packVersions = new LinkedHashMap<>();
    /** Registry ({@code ids.json}) of each pack that has one. */
    private final Map<String, Registry> registries = new LinkedHashMap<>();
    /** kind -> lower id -> runtime id of every live record (and of the old ids that alias to one). */
    private final Map<String, Map<String, Long>> numbers = new HashMap<>();

    /** G-11: era files, collected while the packs are read and built once after them. */
    private String eraBaseline;
    private String eraBaselineWhere;
    private final List<String> eraEvents = new ArrayList<>();
    private final List<String> eraEventsWhere = new ArrayList<>();
    private EraProfile era;
    /** E-02: era/atmosphere.json of every pack in load order, built once after them. */
    private final List<String> atmosphereFiles = new ArrayList<>();
    private final List<String> atmosphereWhere = new ArrayList<>();
    private AtmosphereEra atmosphere = AtmosphereEra.EMPTY;
    /** VIEW-LAMPS-ERA: era/street_lamps.json of every pack in load order. */
    private final List<String> streetLampFiles = new ArrayList<>();
    private final List<String> streetLampWhere = new ArrayList<>();
    private com.rndmodgames.futtoboru.match.ecs.view.StreetLamps streetLamps =
            com.rndmodgames.futtoboru.match.ecs.view.StreetLamps.GAS_ONLY;
    /** POS-a: era/positions.json of every pack in load order (the places by date and country). */
    private final List<String> positionFiles = new ArrayList<>();
    private final List<String> positionWhere = new ArrayList<>();
    private com.rndmodgames.futtoboru.engine.positions.PositionEra positionEra =
            com.rndmodgames.futtoboru.engine.positions.PositionEra.EMPTY;
    /** CAL-DATA: era/scoring.json of every pack in load order (null: none loaded, the shipped core file holds). */
    private final List<String> scoringFiles = new ArrayList<>();
    private final List<String> scoringWhere = new ArrayList<>();
    private com.rndmodgames.futtoboru.engine.simulation.EraScoring.Table scoring;
    /** E-05: era/exhibitions.json of every pack in load order, parsed after them. */
    private final List<String> exhibitionFiles = new ArrayList<>();
    private final List<String> exhibitionWhere = new ArrayList<>();
    private ExhibitionKinds exhibitions = ExhibitionKinds.EMPTY;
    /** GALA-01: era/occasions.json of every pack in load order, parsed after them. */
    private final List<String> galaFiles = new ArrayList<>();
    private final List<String> galaWhere = new ArrayList<>();
    private GalaKinds galas = GalaKinds.EMPTY;
    /** W-05: era/bodies.json of every pack and the last era/livinghistory.json, parsed after them. */
    private final List<String> bodyFiles = new ArrayList<>();
    private final List<String> bodyWhere = new ArrayList<>();
    private String livingHistoryFile;
    private String livingHistoryWhere;
    private LivingHistoryData livingHistory;
    /** CONT-01: continental/<id>.json of every pack in load order, parsed after them. */
    private final List<String> continentalFiles = new ArrayList<>();
    private final List<String> continentalWhere = new ArrayList<>();
    private ContinentalCompetitions continental = ContinentalCompetitions.EMPTY;

    /** Continues after the last data record, for runtime copies made at load (still below GAME_START). */
    private IdAllocator dataIds;

    private GameData() {
        for (String k : KINDS) {
            ids.put(k, new HashMap<>());
            aliases.put(k, new HashMap<>());
        }
    }

    /** MOD-01b: the data packs folder under the game folder (next to {@code savegames/} and {@code mods/language}) */
    public static final String MODS_FOLDER = "mods/data";

    /** RG-11: a regen archive in a mod folder (REGENS.md source C); never read as data records */
    public static final String ARCHIVE_FILE = "archive.json";
    /** POS-a: the core places file on the classpath (read alone when no game data is loaded). */
    public static final String POSITIONS_FILE = "gamedata/core/era/positions.json";

    /** MOD-01b: the folder {@link #loadDefault} reads mod packs from; null = none (tests, before the game starts) */
    private static volatile File modsFolder;

    /** MOD-01b: the player's data packs folder ({@code <game folder>/mods/data}) */
    public static File modsFolder(File gameFolder) {
        return new File(gameFolder, MODS_FOLDER);
    }

    /** H-14d: {@code internationals/tournament_*.json} holds the fixtures of one or more tournaments (data only). */
    static boolean isTournamentFile(String f) {
        return f.startsWith("internationals/tournament_") && f.endsWith(".json");
    }

    /** NAT-02: dated blocks ({@code from}/{@code until}) run oldest first, never overlap; {@code until} after {@code from}. */
    private void checkDatedBlocks(JsonValue rows, String where) {
        if (rows == null || !rows.isArray()) {
            return;
        }
        String lastFrom = null;
        String lastUntil = null;
        int i = 0;
        for (JsonValue b = rows.child; b != null; b = b.next, i++) {
            String from = b.getString("from", null);
            if (from == null || !DATE_RE.matcher(from).matches()) {
                continue;
            }
            String w = where + "[" + i + "]";
            String until = b.getString("until", null);
            if (until != null && until.compareTo(from) <= 0) {
                report.error(w, "`until` " + until + " is not after `from` " + from);
            }
            if (lastFrom != null) {
                if (from.compareTo(lastFrom) <= 0) {
                    report.error(w + ".from", from + " is not after the block before (" + lastFrom + "): oldest first");
                } else if (lastUntil == null || lastUntil.compareTo(from) > 0) {
                    report.error(w, "overlaps the block before (give it an `until` on or before " + from + ")");
                }
            }
            lastFrom = from;
            lastUntil = until;
        }
    }

    /** NAT-02: slot counts above zero, a body named once, no more named teams than slots. */
    private void checkSlots(JsonValue slots, String where) {
        if (slots == null || !slots.isArray()) {
            return;
        }
        Set<String> bodies = new HashSet<>();
        for (JsonValue s = slots.child; s != null; s = s.next) {
            if (s.has("count") && s.getInt("count", 0) < 1) {
                report.error(where + ".count", "one or more");
            }
            if (!bodies.add(s.getString("body", ""))) {
                report.error(where + ".body", "`" + s.getString("body", "") + "` has two slot rows");
            }
            if (s.has("teams") && s.get("teams").size > s.getInt("count", 0)) {
                report.error(where + ".teams", "more teams than slots");
            }
        }
    }

    /** MOD-01b: where {@link #loadDefault} reads mod packs from from now on (null: none) */
    public static void setModsFolder(File folder) {
        modsFolder = folder;
    }

    /** MOD-01b: the folder {@link #loadDefault} reads mod packs from, or null */
    public static File getModsFolder() {
        return modsFolder;
    }

    /** Reads the packs shipped in the game ({@code gamedata/} on the classpath), then the mod packs (MOD-01b). */
    public static GameData loadDefault() {
        return load(new ClasspathSource("gamedata"), modsFolder);
    }

    /** Reads every pack listed in {@code index.txt} of a source. Never throws for bad data. */
    public static GameData load(Source source) {
        return load(source, null);
    }

    /**
     * MOD-01b: reads every pack listed in {@code index.txt} of a source, then every pack folder of {@code mods} (each
     * sub-folder holding a {@code pack.json}, in folder-name order). Never throws for bad data.
     */
    public static GameData load(Source source, File mods) {
        GameData data = new GameData();
        data.read(source, mods);
        return data;
    }

    // ---------------------------------------------------------------------------------------------- lookups

    public DataReport getReport() {
        return report;
    }

    /** @return the packs read, in load order */
    public List<String> getPacks() {
        return Collections.unmodifiableList(packs);
    }

    /** MOD-01b: the packs read from the mods folder, in load order (also in {@link #getPacks}) */
    public List<String> getModPacks() {
        return Collections.unmodifiableList(modPacks);
    }

    /** MOD-01b: the mod pack folders skipped as a whole (each with an error in the report) */
    public List<String> getSkippedMods() {
        return Collections.unmodifiableList(skippedMods);
    }

    /** @return the live records of a kind (e.g. {@link #CLUB}) in load order */
    public List<DataRecord> all(String kind) {
        List<DataRecord> out = new ArrayList<>();
        for (DataRecord r : loadedByKind.getOrDefault(kind, Collections.emptyList())) {
            if (r.live && (r.parent == null || r.parent.live)) {
                out.add(r);
            }
        }
        return out;
    }

    /** @return the live records of a spec without ids ({@code squad}, {@code names}...) for a season (or null = all) */
    public List<DataRecord> records(String spec, String season) {
        List<DataRecord> out = new ArrayList<>();
        for (DataRecord r : bySpec.getOrDefault(spec, Collections.emptyList())) {
            if (r.live && (season == null || season.equals(r.season))) {
                out.add(r);
            }
        }
        return out;
    }

    /**
     * SCO-1890: the clubs whose squads ship in a season's squads.json but that enter the world later, on the founding
     * day of a league founded after the season's start (competitions.json {@code founded} + {@code founders}) and in
     * none of the season's editions. The season's own world (and its research depth) is the rest.
     */
    public java.util.Set<String> laterClubs(String seasonId) {
        java.util.Set<String> out = new java.util.LinkedHashSet<>();
        DataRecord season = seasonId == null ? null : get(SEASON, seasonId);
        if (season == null || !season.has("start")) {
            return out;
        }
        java.time.LocalDateTime start = java.time.LocalDateTime.parse(season.str("start"));
        java.util.Set<String> participants = new java.util.HashSet<>();
        for (DataRecord e : season.children()) {
            participants.addAll(e.refs("participants"));
        }
        for (DataRecord c : all(COMPETITION)) {
            if (c.has("founded") && java.time.LocalDateTime.parse(c.str("founded")).isAfter(start)
                    && !playsCountry(season, c.ref("country")) // FOUND-DIV3: see playsCountry
                    && com.rndmodgames.futtoboru.system.newgame.LeagueDetail.atBuild(this, c.id(), c.ref("country"),
                            competitionLevel(c.id())).builds()) { // ARG-PLAY-7, LD-03: founded only where it builds
                java.util.Set<String> entering = new java.util.LinkedHashSet<>(c.refs("founders"));
                entering.addAll(c.refs("leaguelessClubs")); // PACK-89
                for (String club : entering) {
                    if (!participants.contains(club)) {
                        out.add(club);
                    }
                }
            }
        }
        return out;
    }

    /**
     * ARG-PLAY-7: true when a data season of the country is a calendar-year season (its id a plain year, "1893",
     * DATA_MODEL MC-03): a league it founds is founded only in a career on its calendar (DatabaseLoader
     * foundsInThisCareer), so its founders are never later clubs of another country's start.
     */
    public boolean calendarYearCountry(String country) {
        if (country == null) {
            return false;
        }
        for (DataRecord s : all(SEASON)) {
            if (s.id().matches("\\d{4}") && s.refs("countries").contains(country)) {
                return true;
            }
        }
        return false;
    }

    /**
     * FOUND-DIV3: true when the season has an edition of a competition of {@code country}. A league founded later in a
     * country the season already plays (England's Third Division of 1920) keeps its founders in the start world as
     * that country's clubs outside the League; only a league of a country not yet played (the Scottish League of
     * 1890 in an 1888-89 start) brings its founders in on its day.
     */
    public boolean playsCountry(DataRecord season, String country) {
        if (season == null || country == null) {
            return false;
        }
        for (DataRecord e : season.children()) {
            DataRecord c = get(COMPETITION, e.ref("competition"));
            if (c != null && country.equals(c.ref("country"))) {
                return true;
            }
        }
        return false;
    }

    /** @return the record of a kind with this data id (following aliases, ignoring case), or null */
    public DataRecord get(String kind, String id) {
        String canonical = resolve(kind, id);
        return canonical == null ? null : ids.get(kind).get(canonical);
    }

    /**
     * E-01: a squad's positions by canonical person id (keys follow aliases like {@code players} does).
     *
     * @param squad a {@code squad} record
     */
    public Map<String, com.rndmodgames.futtoboru.data.Position> squadPositions(DataRecord squad) {
        return squadPositions(squad, null);
    }

    /**
     * POS-b (D31): {@link #squadPositions(DataRecord)} for a club of {@code shape} (the era's usual shape of its country
     * and season, {@code ClubShape.eraShape}): a man named only "a forward" takes a forward place of that shape (a
     * 4-2-4: a striker or a wing), not one of the 2-3-5's five. Null: the 2-3-5.
     */
    public Map<String, com.rndmodgames.futtoboru.data.Position> squadPositions(DataRecord squad,
            com.rndmodgames.futtoboru.data.TeamShape shape) {
        Map<String, com.rndmodgames.futtoboru.data.Position> out = new LinkedHashMap<>();
        List<String> lineForwards = new ArrayList<>();
        Map<com.rndmodgames.futtoboru.data.Position, Integer> held = new java.util.EnumMap<>(
                com.rndmodgames.futtoboru.data.Position.class);
        for (Map.Entry<String, JsonValue> e : squadTable(squad, "positions").entrySet()) {
            String person = resolve(PERSON, e.getKey());
            String id = e.getValue().getString("position", null);
            com.rndmodgames.futtoboru.data.Position p = com.rndmodgames.futtoboru.data.Position.fromDataId(id);
            if (person != null && p != null) {
                out.put(person, p);
                held.merge(p, 1, Integer::sum);
            } else if (person != null && LINE_FORWARD.equals(id)) {
                out.put(person, null); // keeps the squad's order; the slot is given below
                lineForwards.add(person);
            }
        }
        // POS-91: a man the source names only "a forward" takes the least-held forward slot of his squad (centre first,
        // then the insides, then the wings), in the squad's order: deterministic, and the shape's forward line stays
        // filled (POS-b: the club's shape's forward places, held against what it needs of each)
        List<com.rndmodgames.futtoboru.data.Position> order = forwardFillOrder(shape);
        for (String person : lineForwards) {
            com.rndmodgames.futtoboru.data.Position best = null;
            for (com.rndmodgames.futtoboru.data.Position slot : order) {
                if (best == null || heldAt(held, shape, slot) * need(shape, best)
                        < heldAt(held, shape, best) * need(shape, slot)) {
                    best = slot;
                }
            }
            out.put(person, best);
            held.merge(best, 1, Integer::sum);
        }
        return out;
    }

    /** POS-b: the forward places of {@code shape} (null: the 2-3-5's five), centre first, then the insides, the wings */
    public static List<com.rndmodgames.futtoboru.data.Position> forwardFillOrder(com.rndmodgames.futtoboru.data.TeamShape shape) {
        if (shape == null || shape == com.rndmodgames.futtoboru.data.TeamShape.TWO_THREE_FIVE) {
            return Arrays.asList(FORWARD_FILL_ORDER);
        }
        List<com.rndmodgames.futtoboru.data.Position> out = new ArrayList<>();
        for (com.rndmodgames.futtoboru.data.Position rank : FORWARD_FILL_ORDER) {
            for (com.rndmodgames.futtoboru.data.Position slot : shape.slots()) {
                if (slot.getLine() == com.rndmodgames.futtoboru.data.Position.Line.FORWARD && slot.fits(rank)
                        && !out.contains(slot)) {
                    out.add(slot);
                }
            }
        }
        return out.isEmpty() ? Arrays.asList(FORWARD_FILL_ORDER) : out;
    }

    /** POS-b: the men already at {@code slot}, counting a place's old word (a centre-forward holds a striker's place) */
    private static int heldAt(Map<com.rndmodgames.futtoboru.data.Position, Integer> held,
            com.rndmodgames.futtoboru.data.TeamShape shape, com.rndmodgames.futtoboru.data.Position slot) {
        if (shape == null || shape == com.rndmodgames.futtoboru.data.TeamShape.TWO_THREE_FIVE) {
            return held.getOrDefault(slot, 0); // the 1888 rule, as it always read
        }
        int n = 0;
        for (Map.Entry<com.rndmodgames.futtoboru.data.Position, Integer> e : held.entrySet()) {
            n += e.getKey().fits(slot) ? e.getValue() : 0;
        }
        return n;
    }

    /** POS-b: the places {@code shape} has of {@code slot} (null shape: one, the 2-3-5's forward places) */
    private static int need(com.rndmodgames.futtoboru.data.TeamShape shape, com.rndmodgames.futtoboru.data.Position slot) {
        if (shape == null || shape == com.rndmodgames.futtoboru.data.TeamShape.TWO_THREE_FIVE) {
            return 1;
        }
        int n = 0;
        for (com.rndmodgames.futtoboru.data.Position p : shape.slots()) {
            n += p == slot ? 1 : 0;
        }
        return Math.max(1, n);
    }

    /** FIX-CB65: the men (canonical person ids) whose squad position is a {@code placeholder}, not a sourced word */
    public java.util.Set<String> placeholderPositions(DataRecord squad) {
        java.util.Set<String> out = new java.util.HashSet<>();
        for (Map.Entry<String, JsonValue> e : squadTable(squad, "positions").entrySet()) {
            String person = resolve(PERSON, e.getKey());
            if (person != null && "placeholder".equals(e.getValue().getString("source", null))) {
                out.add(person);
            }
        }
        return out;
    }

    /** POS-91: the data value of a position that names the forward line only (no slot) */
    public static final String LINE_FORWARD = "forward";

    private static final com.rndmodgames.futtoboru.data.Position[] FORWARD_FILL_ORDER = {
            com.rndmodgames.futtoboru.data.Position.CENTRE_FORWARD, com.rndmodgames.futtoboru.data.Position.INSIDE_RIGHT,
            com.rndmodgames.futtoboru.data.Position.INSIDE_LEFT, com.rndmodgames.futtoboru.data.Position.RIGHT_WING,
            com.rndmodgames.futtoboru.data.Position.LEFT_WING };

    /** RAT-01: a squad's sourced ratings (tier 1-5 and role notes) by canonical person id; a man without one has none. */
    public Map<String, SquadRating> squadRatings(DataRecord squad) {
        Map<String, SquadRating> out = new LinkedHashMap<>();
        for (Map.Entry<String, JsonValue> e : squadTable(squad, "ratings").entrySet()) {
            String person = resolve(PERSON, e.getKey());
            JsonValue tier = e.getValue().get("tier");
            JsonValue r = e.getValue().get("R");
            JsonValue c = e.getValue().get("confidence");
            boolean hasTier = tier != null && tier.isLong();
            boolean hasR = r != null && r.isNumber();
            if (person == null || !hasTier && !hasR) {
                continue;
            }
            List<String> roles = new ArrayList<>();
            JsonValue rl = e.getValue().get("roles");
            for (JsonValue x = rl == null ? null : rl.child; x != null; x = x.next) {
                roles.add(x.asString());
            }
            out.put(person, new SquadRating(hasTier ? Integer.valueOf(tier.asInt()) : null,
                    hasR ? Double.valueOf(r.asDouble()) : null,
                    c != null && c.isNumber() ? Double.valueOf(c.asDouble()) : null, roles,
                    evidenceOf(e.getValue().get("evidence"))));
        }
        return out;
    }

    /**
     * RAT-01: one man's rating tier (1-5) and role notes, see docs/data/history/RATINGS_1888-89.md. RAT-E4 (D62): or a
     * continuous {@code r} (0-1) with its {@code confidence} (0-1) scored from evidence (RATINGS_FROM_EVIDENCE.md);
     * a hand tier wins over R when both are given (section 4, L3), so the five tiers of a hand entry act as before.
     *
     * @param handTier the hand tier, or null
     * @param r        the evidence percentile, or null
     */
    public record SquadRating(Integer handTier, Double r, Double confidence, List<String> roles, Evidence evidence) {
        /** RAT-E4: an entry without counted facts */
        public SquadRating(Integer handTier, Double r, Double confidence, List<String> roles) {
            this(handTier, r, confidence, roles, null);
        }

        /** RAT-01: a hand entry */
        public SquadRating(int tier, List<String> roles) {
            this(tier, null, null, roles);
        }

        /** @return true when the attributes come from R (no hand tier) */
        public boolean continuous() {
            return handTier == null && r != null;
        }

        /** @return the five-tier value shown to the player: the hand tier, else the tier of R */
        public int tier() {
            return handTier != null ? handTier
                    : com.rndmodgames.futtoboru.system.generators.RatingProfile.tierOf(r == null ? 0 : r);
        }
    }

    /**
     * START65-15 (RG-2): a squad's sourced caps and honours of men who have no rating entry, by canonical person id;
     * they set reputation only (never attributes).
     */
    public Map<String, Evidence> squadFame(DataRecord squad) {
        Map<String, Evidence> out = new LinkedHashMap<>();
        for (Map.Entry<String, JsonValue> e : squadTable(squad, "fame").entrySet()) {
            String person = resolve(PERSON, e.getKey());
            if (person != null) {
                out.put(person, new Evidence(null, null, null, intOf(e.getValue(), "caps"), false,
                        honoursOf(e.getValue().get("honours"))));
            }
        }
        return out;
    }

    /** RAT-E8: the counted facts behind an R (null = not recorded; the page omits zeros) */
    public record Evidence(Integer leagueApps, Integer leagueGoals, Integer cupApps, Integer caps, boolean captain,
            List<String> honours) {
        /** RAT-E8: counted facts without honours */
        public Evidence(Integer leagueApps, Integer leagueGoals, Integer cupApps, Integer caps, boolean captain) {
            this(leagueApps, leagueGoals, cupApps, caps, captain, List.of());
        }
    }

    /** RG-2: honours as plain kinds ("champion", "cup-winner") or {"kind": ...} objects */
    private static List<String> honoursOf(JsonValue v) {
        List<String> out = new ArrayList<>();
        for (JsonValue x = v == null || !v.isArray() ? null : v.child; x != null; x = x.next) {
            String kind = x.isObject() ? x.getString("kind", null) : x.isString() ? x.asString() : null;
            if (kind != null) {
                out.add(kind);
            }
        }
        return out;
    }

    private static Evidence evidenceOf(JsonValue v) {
        if (v == null || !v.isObject()) {
            return null;
        }
        return new Evidence(intOf(v, "leagueApps"), intOf(v, "leagueGoals"), intOf(v, "cupApps"), intOf(v, "caps"),
                v.getBoolean("captain", false), honoursOf(v.get("honours")));
    }

    private static Integer intOf(JsonValue v, String name) {
        JsonValue x = v.get(name);
        return x != null && x.isNumber() ? Integer.valueOf(x.asInt()) : null;
    }

    /** E-01: a squad's sourced dribbling values by canonical person id (most players have none: derived). */
    public Map<String, Integer> squadDribbling(DataRecord squad) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (Map.Entry<String, JsonValue> e : squadTable(squad, "dribbling").entrySet()) {
            String person = resolve(PERSON, e.getKey());
            JsonValue v = e.getValue().get("value");
            if (person != null && v != null && v.isLong()) {
                out.put(person, v.asInt());
            }
        }
        return out;
    }

    /**
     * FUT-03 IQ-03: a squad's sourced football sense values by canonical person id (most players have none:
     * derived by {@code PlayerAttributeGenerator.deriveFootballIq}).
     */
    public Map<String, Integer> squadFootballIq(DataRecord squad) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (Map.Entry<String, JsonValue> e : squadTable(squad, "footballIq").entrySet()) {
            String person = resolve(PERSON, e.getKey());
            JsonValue v = e.getValue().get("value");
            if (person != null && v != null && v.isLong()) {
                out.put(person, v.asInt());
            }
        }
        return out;
    }

    /**
     * H-05: a squad's fan-love tiers (0-5) at the start of the season, by canonical person id. A player without an
     * entry has the derived default (the proposal: 1 for a sourced person, 0 for a placeholder).
     */
    public Map<String, Integer> squadFanTiers(DataRecord squad) {
        Map<String, Integer> out = new LinkedHashMap<>();
        JsonValue t = squad == null ? null : squad.json.get("fanTiers");
        for (JsonValue x = t == null || !t.isObject() ? null : t.child; x != null; x = x.next) {
            String person = resolve(PERSON, x.name);
            if (person != null && x.isLong()) {
                out.put(person, x.asInt());
            }
        }
        return out;
    }

    /** H-05: the nicknames of a club or a person (all of them; filter on {@link HistoryName#isPeriod()}). */
    public List<HistoryName> nicknames(DataRecord record) {
        return names(record, "nicknames");
    }

    /** W65-01: a country's names by date (its {@code nameHistory}), oldest first as in the file. */
    public List<CountryName> countryNames(DataRecord country) {
        List<CountryName> out = new ArrayList<>();
        JsonValue v = country == null ? null : country.json.get("nameHistory");
        for (JsonValue x = v == null || !v.isArray() ? null : v.child; x != null; x = x.next) {
            out.add(new CountryName(x.getString("from", ""), x.getString("until", null), x.getString("name", "")));
        }
        return out;
    }

    /** H-05: the names a club carried (a name by season), oldest first as in the file. */
    public List<HistoryName> nameHistory(DataRecord club) {
        return names(club, "nameHistory");
    }

    private static List<HistoryName> names(DataRecord record, String field) {
        List<HistoryName> out = new ArrayList<>();
        JsonValue v = record == null ? null : record.json.get(field);
        for (JsonValue x = v == null || !v.isArray() ? null : v.child; x != null; x = x.next) {
            out.add(new HistoryName(x.getString("name", ""), x.getInt("from", 0), x.getInt("to", 0),
                    x.getBoolean("period", false), x.getBoolean("rename", false), strings(x.get("sources"))));
        }
        return out;
    }

    /**
     * H-05: the history text of a club or a person ({@link #CLUB} / {@link #PERSON}) in a language, falling back to
     * English; null when there is none.
     */
    public HistoryText historyText(String kind, String id, String lang) {
        String canonical = resolve(kind, id);
        if (canonical == null) {
            return null;
        }
        for (String l : new String[] { lang, "en" }) {
            Map<String, Map<String, HistoryText>> byKind = l == null ? null : texts.get(l);
            Map<String, HistoryText> table = byKind == null ? null : byKind.get(kind);
            HistoryText t = table == null ? null : table.get(canonical);
            if (t != null) {
                return t;
            }
        }
        return null;
    }

    /**
     * @return a club's squad of the start season ({@link #startSeason()}), else its first live squad of any season
     *         (load order), or null
     */
    public DataRecord squadOf(String clubId) {
        String club = resolve(CLUB, clubId);
        String start = startSeason();
        DataRecord any = null;
        for (DataRecord sq : records("squad", null)) {
            if (club != null && club.equals(sq.ref("club"))) {
                if (start == null || start.equals(sq.season)) {
                    return sq;
                }
                any = any != null ? any : sq;
            }
        }
        return any;
    }

    /**
     * START-89: the declared start seasons that have a live {@code season.json} (what New Game's season step offers),
     * in load order.
     */
    public List<String> startableSeasons() {
        List<String> out = new ArrayList<>();
        for (String id : startSeasons) {
            DataRecord r = hiddenStarts.contains(id) ? null : get(SEASON, id);
            if (r != null && !out.contains(r.id())) {
                out.add(r.id());
            }
        }
        return out;
    }

    /** START-89: true when {@code id} is a declared start season with a live {@code season.json} (case ignored), hidden ones too: only the New Game list hides them */
    public boolean isStartSeason(String id) {
        if (id == null) {
            return false;
        }
        for (String s : startSeasons) {
            if (s.equalsIgnoreCase(id) && get(SEASON, s) != null) { // START65-08: a hidden start is startable by id
                return true;
            }
        }
        return false;
    }

    /**
     * START-89: the start season the next database build uses ({@link #startSeason()}); null, or a season that is
     * not a declared start season, = the default (the first declared one).
     */
    private boolean reportLogged;

    /** FIX-NEWCAREER-LOAD: true the first time only (the loader logs the read report once per read) */
    public synchronized boolean markReportLogged() {
        boolean first = !reportLogged;
        reportLogged = true;
        return first;
    }

    public void useStartSeason(String id) {
        chosenStartSeason = id;
    }

    /** LOAD-02: the start seasons the packs declare ({@code pack.json} {@code startSeasons}), in load order */
    public List<String> getStartSeasons() {
        return Collections.unmodifiableList(startSeasons);
    }

    /**
     * LOAD-02 (docs/design/SEASON_PACKS.md §1.5, D-2 A): the season whose squads and editions are a new career's
     * start state: the first declared start season with a live {@code season.json}, else (packs that declare none:
     * tests, old mods) the first season read. Every other season gives rules only (calendar, bands, economy) and
     * reference; its squads and edition participants are never read by play (D17). Null when there is no season.
     */
    public String startSeason() {
        List<DataRecord> seasons = all(SEASON);
        if (chosenStartSeason != null && isStartSeason(chosenStartSeason)) {
            for (DataRecord r : seasons) {
                if (r.id().equalsIgnoreCase(chosenStartSeason)) {
                    return r.id();
                }
            }
        }
        for (String id : startSeasons) {
            for (DataRecord r : seasons) {
                if (r.id().equalsIgnoreCase(id)) {
                    return r.id();
                }
            }
        }
        return seasons.isEmpty() ? null : seasons.get(0).id();
    }

    private static Map<String, JsonValue> squadTable(DataRecord squad, String field) {
        Map<String, JsonValue> out = new LinkedHashMap<>();
        JsonValue t = squad == null ? null : squad.json.get(field);
        for (JsonValue x = t == null || !t.isObject() ? null : t.child; x != null; x = x.next) {
            if (x.isObject()) {
                out.put(x.name, x);
            }
        }
        return out;
    }

    /**
     * GD-PACK: a cup edition's entry rule ({@code format}), or null when the edition has none (every edition of the
     * shipped core data, a League). It is a rule, not reference: it may steer the cup draw
     * ({@link com.rndmodgames.futtoboru.engine.cup.CupEntry}); {@code participants} stay start state / reference.
     */
    public CupFormat cupFormat(DataRecord edition) {
        JsonValue f = edition == null ? null : edition.raw("format");
        if (f == null || !f.isObject()) {
            return null;
        }
        JsonValue e = f.get("exempt");
        return new CupFormat(f.getInt("qualifyingRounds", 0), f.getInt("properClubs", 0),
                e == null ? null : e.getString("rule", null), e == null ? null : e.getString("round", null),
                e != null && e.getBoolean("plusLeague", false), e == null ? 0 : e.getInt("count", 0),
                e == null ? null : e.getString("confidence", null));
    }

    /**
     * GD-PACK2: the entry rule of a cup's edition in a season ({@code <competition>-<season>}, e.g.
     * {@code fa-cup-1890-91}), or null when the pack has no such edition or it has no {@code format}. Only the
     * {@code format} field is read, never the edition's {@code participants}: a format is a RULE of the season (how
     * many rounds, who skips them), so the rollover may take it from data; who enters comes from the save's own world
     * (D17). That is why this lives here (the reference guard exempts GameData) and not in the engine.
     */
    public CupFormat cupFormat(String competitionId, String season) {
        return competitionId == null || season == null ? null : cupFormat(get(EDITION, competitionId + "-" + season));
    }

    /** GD-PACK2: the {@code level} a competition record declares (1 = top), or null (then its rule file decides). */
    public Integer competitionLevel(String competitionId) {
        DataRecord c = competitionId == null ? null : get(COMPETITION, competitionId);
        return c != null && c.has("level") ? c.integer("level") : null;
    }

    /**
     * GD-PACK: the sourced moves a squad declares ({@code moves}): the man belongs to both clubs' squads at that
     * season's dates, so registration (later) must read him in both. Ids are canonical; empty when none.
     */
    public List<SquadMove> squadMoves(DataRecord squad) {
        List<SquadMove> out = new ArrayList<>();
        JsonValue moves = squad == null ? null : squad.raw("moves");
        for (JsonValue m = moves == null || !moves.isArray() ? null : moves.child; m != null; m = m.next) {
            String person = resolve(PERSON, m.getString("person", null));
            String from = resolve(CLUB, m.getString("from", null));
            String to = resolve(CLUB, m.getString("to", null));
            if (person != null && from != null && to != null) {
                out.add(new SquadMove(person, from, to, m.getString("date", null), m.getString("source", null)));
            }
        }
        return out;
    }

    /** @return every sourced move of a season's squads, in file order */
    public List<SquadMove> squadMoves(String season) {
        List<SquadMove> out = new ArrayList<>();
        for (DataRecord sq : records("squad", season)) {
            for (SquadMove m : squadMoves(sq)) {
                if (!out.contains(m)) { // both squads may declare the same move
                    out.add(m);
                }
            }
        }
        return out;
    }

    /** @return the canonical club ids whose squad of a season holds the man (two for a man with a move), file order */
    public List<String> squadClubsOf(String personId, String season) {
        String person = resolve(PERSON, personId);
        List<String> out = new ArrayList<>();
        for (DataRecord sq : records("squad", season)) {
            if (person != null && sq.refs("players").contains(person) && sq.ref("club") != null
                    && !out.contains(sq.ref("club"))) {
                out.add(sq.ref("club"));
            }
        }
        return out;
    }

    /** @return the canonical id for a data id (following aliases, ignoring case), or null when unknown */
    public String resolve(String kind, String id) {
        if (id == null || !ids.containsKey(kind)) {
            return null;
        }
        String low = id.toLowerCase();
        for (int depth = 0; depth < 16; depth++) {
            if (ids.get(kind).containsKey(low)) {
                return low;
            }
            String next = aliases.get(kind).get(low);
            if (next == null) {
                return null;
            }
            low = next.toLowerCase();
        }
        return null;
    }

    /** @return pack id -> {version, dataVersion} of every pack read, in load order */
    public Map<String, int[]> getPackVersions() {
        return Collections.unmodifiableMap(packVersions);
    }

    /** @return the highest {@code dataVersion} of the packs read (0 when none) */
    public int getDataVersion() {
        int v = 0;
        for (int[] pv : packVersions.values()) {
            v = Math.max(v, pv[1]);
        }
        return v;
    }

    /** @return the runtime id of a record by data id (aliases followed, ignoring case), or null when unknown */
    public Long numberOf(String kind, String id) {
        if (id == null) {
            return null;
        }
        Map<String, Long> table = numbers.get(kind);
        return table == null ? null : table.get(id.toLowerCase());
    }

    /** @return the allocator for objects built while making the database (from {@link IdAllocator#DERIVED_START}) */
    public IdAllocator getDataIdAllocator() {
        return dataIds;
    }

    // ---------------------------------------------------------------------------------------------- reading

    private void read(Source source, File mods) {
        String index = source.read("index.txt");
        if (index == null) {
            report.error("index.txt", "missing (lists the packs to load)");
            dataIds = new IdAllocator(IdAllocator.DATA_START);
            return;
        }
        for (String line : index.split("\\r?\\n")) {
            String l = line.trim();
            if (!l.isEmpty() && !l.startsWith("#")) {
                packs.add(l);
            }
        }
        List<String> onDisk = source.listFolders();
        if (onDisk != null) {
            for (String p : new TreeSet<>(onDisk)) {
                if (!packs.contains(p)) {
                    report.error("index.txt", "pack folder `" + p + "` is not listed");
                }
            }
        }
        for (String pack : packs) {
            readPack(source, pack);
        }
        readMods(mods);
        buildEra();
        buildContinental();
        applySameMan();
        checkAliases();
        resolveReferences();
        resolveTexts();
        checkLanguageTables();
        warnings();
        assignRuntimeIds();
    }

    /**
     * MOD-01b: the pack folders of {@code mods} after the classpath packs, in folder-name order (stable on every
     * machine). A folder without {@code pack.json} is not a data pack (ignored with a warning); a pack that fails
     * {@link #checkModPack} is reported and skipped as a whole; the others are read like core.
     */
    private void readMods(File mods) {
        if (mods == null || !mods.isDirectory()) {
            return;
        }
        File[] dirs = mods.listFiles(File::isDirectory);
        if (dirs == null) {
            return;
        }
        Arrays.sort(dirs, (a, b) -> a.getName().compareTo(b.getName()));
        FolderSource folder = new FolderSource(mods);
        for (File dir : dirs) {
            String pack = dir.getName();
            if (!new File(dir, "pack.json").isFile()) {
                if (new File(dir, ARCHIVE_FILE).isFile()) {
                    continue; // RG-11: a folder holding a regen archive only (engine.regen.RegenArchives)
                }
                report.warn(MODS_FOLDER + "/" + pack, "no pack.json: not a data pack, ignored");
                continue;
            }
            String why = checkModPack(folder, pack);
            if (why != null) {
                report.error(pack + "/pack.json", "mod pack skipped: " + why);
                skippedMods.add(pack);
                continue;
            }
            packs.add(pack);
            modPacks.add(pack);
            readPack(folder, pack);
        }
    }

    /** MOD-01b: why a mod pack cannot be loaded as a whole, or null when it can (records are checked as it loads) */
    private String checkModPack(Source source, String pack) {
        if (!ID_RE.matcher(pack).matches()) {
            return "the folder name `" + pack + "` is not a pack id (lower-case slug, `author.slug` for a mod)";
        }
        for (String p : packs) {
            if (p.equalsIgnoreCase(pack)) {
                return "a pack `" + p + "` is already loaded";
            }
        }
        JsonValue manifest = quietParse(source, pack + "/pack.json");
        if (manifest == null || !manifest.isObject()) {
            return "pack.json is not a valid JSON object";
        }
        if (!checkRecord(manifest, "pack", pack + "/pack.json", null)) {
            return "pack.json has errors (above)";
        }
        if (!pack.equals(manifest.getString("id"))) {
            return "id `" + manifest.getString("id") + "` differs from its folder `" + pack + "`";
        }
        boolean registry = false;
        for (JsonValue f = manifest.get("files").child; f != null; f = f.next) {
            String file = f.asString();
            registry |= file.equals("ids.json");
            if (source.read(pack + "/" + file) == null) {
                return "`" + file + "` is listed but missing";
            }
            if (quietParse(source, pack + "/" + file) == null) {
                return "`" + file + "` is not valid UTF-8 JSON";
            }
        }
        if (!registry) {
            return "no ids.json (a mod pack needs its own number range: python tools/data/assign_ids.py --mod <folder>)";
        }
        JsonValue ids = quietParse(source, pack + "/ids.json");
        List<long[]> mine = parseRanges(ids.isObject() ? ids.get("range") : null);
        if (mine == null) {
            return "ids.json `range` must be [first, last] (or a list of them) with 1 <= first <= last <= "
                    + IdAllocator.REGISTRY_MAX;
        }
        for (long[] r : mine) {
            String band = IdAllocator.bandProblem(pack, r[0], r[1]);
            if (band != null) {
                return band;
            }
            for (Map.Entry<String, Registry> o : registries.entrySet()) {
                for (long[] x : o.getValue().ranges) {
                    if (r[0] <= x[1] && x[0] <= r[1]) {
                        return "ids.json range [" + r[0] + ", " + r[1] + "] overlaps pack `" + o.getKey() + "` ["
                                + x[0] + ", " + x[1] + "]";
                    }
                }
            }
        }
        return null;
    }

    /**
     * IDS-BLOCK2: the ranges of an {@code ids.json} `range`: one [first, last] (the old form) or a list of such pairs;
     * null when it is neither or a pair is out of bounds.
     */
    static List<long[]> parseRanges(JsonValue range) {
        if (range == null || !range.isArray() || range.size == 0) {
            return null;
        }
        List<JsonValue> pairs = new ArrayList<>();
        if (range.child.isLong()) {
            pairs.add(range);
        } else {
            for (JsonValue p = range.child; p != null; p = p.next) {
                pairs.add(p);
            }
        }
        List<long[]> out = new ArrayList<>();
        for (JsonValue p : pairs) {
            if (!p.isArray() || p.size != 2 || !p.child.isLong() || !p.child.next.isLong()
                    || p.child.asLong() < IdAllocator.DATA_START || p.child.asLong() > p.child.next.asLong()
                    || p.child.next.asLong() > IdAllocator.REGISTRY_MAX) {
                return null;
            }
            out.add(new long[] { p.child.asLong(), p.child.next.asLong() });
        }
        return out;
    }

    /** MOD-01b: a file parsed without reporting (null when missing or not JSON) */
    private static JsonValue quietParse(Source source, String path) {
        String text = source.read(path);
        if (text == null) {
            return null;
        }
        try {
            return new JsonReader().parse(text);
        } catch (SerializationException e) {
            return null;
        }
    }

    private void readPack(Source source, String pack) {
        String manifestWhere = pack + "/pack.json";
        JsonValue manifest = parse(source, pack + "/pack.json", manifestWhere);
        if (manifest == null) {
            return;
        }
        if (!checkRecord(manifest, "pack", manifestWhere, null)) {
            return;
        }
        if (!pack.equals(manifest.getString("id"))) {
            report.error(manifestWhere, "id `" + manifest.getString("id") + "` differs from its folder `" + pack + "`");
        }
        packVersions.put(pack, new int[] { manifest.getInt("version"), manifest.getInt("dataVersion") });
        List<String> listed = new ArrayList<>();
        for (JsonValue f = manifest.get("files").child; f != null; f = f.next) {
            listed.add(f.asString());
        }
        List<String> present = source.listJson(pack);
        if (present != null) {
            Set<String> extra = new TreeSet<>(present);
            extra.remove("pack.json");
            extra.remove(ARCHIVE_FILE); // RG-11: a regen archive is read by RegenArchives, not as data
            extra.removeAll(listed);
            for (String f : extra) {
                report.error(manifestWhere, "`" + f + "` exists but is not listed in `files` (it would never load)");
            }
        }
        for (String f : listed) {
            String where = pack + "/" + f;
            JsonValue data = parse(source, where, where);
            if (data == null) {
                continue;
            }
            String[] parts = f.split("/");
            if (f.equals("aliases.json")) {
                readAliases(data, where);
                continue;
            }
            if (f.equals(SAME_MAN_FILE)) {
                readSameMan(data, where); // SAME-MAN-B (D108): applied by applySameMan after every pack
                continue;
            }
            if (f.equals("ids.json")) {
                readRegistry(data, where, pack);
                continue;
            }
            if (f.equals(ARCHIVE_FILE)) {
                continue; // RG-11: a regen archive (engine.regen.RegenArchives reads it from the mod folder)
            }
            if (f.startsWith("era/")) {
                readEra(source, f, where); // era events (H-06, G-11): built into EraProfile after all packs
                continue;
            }
            if (parts[0].equals("continental")) {
                readContinental(source, parts, where, data); // CONT-01: parsed into ContinentalCompetitions after all packs
                continue;
            }
            if (f.equals("engine/ticks.json") || f.equals("engine/brains.json") || f.startsWith("engine/trees/")) {
                continue; // E-19d tick profiles (TickProfiles), B-06H brains (BrainProfiles) and trees (BtLibrary); validate.py
            }
            if (f.equals("tactics/options.json") || f.equals("tactics/presets.json")
                    || f.equals("tactics/identities.json") || f.equals("tactics/roles.json")
                    || f.equals("tactics/leanings.json") || f.equals("tactics/modern_identities.json")
                    || f.equals("tactics/eras.json") // TAC66-20: TacticTimeline reads the resource
                    || f.equals("tactics/measured_why.json") // TAC-WHY: MeasuredWhy reads the resource
                    || f.equals("ui/board_skins.json")) { // TB-11: TacticBoardSkins reads the resource
                continue; // TAC-01 catalogue (TacticCatalogue), TAC-09 presets (TacticPresets), TAC-11 identities (ClubIdentities), TAC66-09 roles (RoleCatalogue); validate.py
            }
            if (f.equals("youth/intake.json")) {
                continue; // RG-15 intake dates (YouthIntake reads the resource); validate.py checks the file
            }
            if (parts.length == 3 && parts[0].equals("text")) {
                readText(data, where, parts[1], parts[2]);
                continue;
            }
            String season = null;
            String[] spec;
            if (parts.length == 3 && parts[0].equals("seasons")) {
                season = parts[1];
                if (parts[2].equals("season.json")) {
                    readSeason(data, where, pack, season);
                    continue;
                }
                spec = SEASON_FILES.get(parts[2]);
                if (spec == null) {
                    report.error(where, "unknown season file");
                    continue;
                }
            } else {
                spec = PACK_FILES.get(f);
                if (spec == null && isTournamentFile(f)) {
                    spec = new String[] { "tournament_fixture", null }; // H-14d: a tournament is a data file
                }
                if (spec == null && parts.length == 2 && parts[0].equals("names") && parts[1].endsWith(".json")) {
                    spec = new String[] { "name_pool", null }; // RG-1a: one record, its country = the file name
                    String country = parts[1].substring(0, parts[1].length() - 5);
                    if (!data.isArray() || data.size != 1 || !country.equals(data.child.getString("country", null))) {
                        report.error(where, "expected one record whose country is `" + country + "`");
                    }
                }
                if (spec == null && RETIRED_FILES.containsKey(f)) {
                    report.error(where, "retired data file: " + RETIRED_FILES.get(f));
                    continue;
                }
                if (spec == null) {
                    report.error(where, "unknown data file");
                    continue;
                }
            }
            if (!data.isArray()) {
                report.error(where, "expected a list of records");
                continue;
            }
            int i = 0;
            for (JsonValue rec = data.child; rec != null; rec = rec.next, i++) {
                String rid = rec.isObject() ? rec.getString("id", null) : null;
                String rw = where + "[" + i + "]" + (rid != null ? " `" + rid + "`" : "");
                DataRecord r = new DataRecord(spec[0], spec[1], rec, rw, pack, season, null);
                addRecord(r);
            }
        }
        for (JsonValue s = manifest.get("seasons").child; s != null; s = s.next) {
            if (source.read(pack + "/seasons/" + s.asString() + "/season.json") == null) {
                report.error(manifestWhere, "season `" + s.asString() + "` has no seasons/" + s.asString() + "/season.json");
            }
        }
        // LOAD-02 (SEASON_PACKS.md D-2): the seasons a career may start in; each must be one of the pack's seasons
        JsonValue starts = manifest.get("startSeasons");
        for (JsonValue s = starts == null ? null : starts.child; s != null; s = s.next) {
            boolean listedSeason = false;
            for (JsonValue x = manifest.get("seasons").child; x != null; x = x.next) {
                listedSeason |= x.asString().equals(s.asString());
            }
            if (!listedSeason) {
                report.error(manifestWhere, "start season `" + s.asString() + "` is not in `seasons`");
            } else if (!startSeasons.contains(s.asString())) {
                startSeasons.add(s.asString());
                if (manifest.getBoolean("hiddenStart", false)) {
                    hiddenStarts.add(s.asString());
                }
            }
        }
    }

    /**
     * G-11: {@code era/baseline.json} (one pack only, normally core) and every pack's {@code era/events.json}
     * (core first, then mods in index order). Schema and sources are checked by {@code validate.py}; here a file
     * that EraProfile refuses (unknown parameter, wrong type) is a load error.
     */
    private void readEra(Source source, String f, String where) {
        String text = source.read(where);
        if (text == null) {
            return;
        }
        if (f.equals("era/baseline.json")) {
            if (eraBaseline != null) {
                report.error(where, "a second era baseline (" + eraBaselineWhere + " has one); mods add events only");
                return;
            }
            eraBaseline = text;
            eraBaselineWhere = where;
        } else if (f.equals("era/events.json")) {
            eraEvents.add(text);
            eraEventsWhere.add(where);
        } else if (f.equals("era/atmosphere.json")) {
            atmosphereFiles.add(text);
            atmosphereWhere.add(where);
        } else if (f.equals("era/exhibitions.json")) {
            exhibitionFiles.add(text);
            exhibitionWhere.add(where);
        } else if (f.equals("era/street_lamps.json")) {
            streetLampFiles.add(text);
            streetLampWhere.add(where);
        } else if (f.equals("era/positions.json")) {
            positionFiles.add(text);
            positionWhere.add(where);
        } else if (f.equals("era/scoring.json")) {
            scoringFiles.add(text);
            scoringWhere.add(where);
        } else if (f.equals("era/occasions.json")) {
            galaFiles.add(text);
            galaWhere.add(where);
        } else if (f.equals("era/bodies.json")) {
            bodyFiles.add(text);
            bodyWhere.add(where);
        } else if (f.equals("era/livinghistory.json")) {
            livingHistoryFile = text;
            livingHistoryWhere = where;
        } else {
            report.error(where, "unknown era file (only era/baseline.json, era/events.json, era/atmosphere.json, "
                    + "era/exhibitions.json, era/occasions.json, era/bodies.json, era/livinghistory.json, era/street_lamps.json, "
                    + "era/scoring.json, era/positions.json)");
        }
    }

    /** CONT-01: a {@code continental/<id>.json} file; its id must match the file name (validate.py says the same). */
    private void readContinental(Source source, String[] parts, String where, JsonValue v) {
        if (parts.length != 2 || !parts[1].endsWith(".json")) {
            report.error(where, "a continental file is continental/<id>.json");
            return;
        }
        String text = source.read(where);
        String name = parts[1].substring(0, parts[1].length() - ".json".length());
        if (text != null) {
            if (!v.isObject() || !name.equals(v.getString("id", null))) {
                report.error(where, "expected one competition object whose id is the file name `" + name + "`");
                return;
            }
            continentalFiles.add(text);
            continentalWhere.add(where);
        }
    }

    private void buildContinental() {
        if (continentalFiles.isEmpty()) {
            return;
        }
        try {
            continental = ContinentalCompetitions.parse(continentalFiles);
        } catch (RuntimeException e) {
            report.error(String.join(", ", continentalWhere), "continental competitions: " + e.getMessage());
            return;
        }
        // CONT-03: each organiser is an era body (validate.py also checks its kind and founding date)
        for (ContinentalCompetitions.Competition c : continental.all()) {
            if (continentalOrganiser(c.id()) == null) {
                report.error("continental/" + c.id() + ".json", "organiser `" + c.organiser() + "` is not an era body");
            }
        }
    }

    /** CONT-01: the continental competitions of the loaded packs (history only); empty when none or failed to load. */
    public ContinentalCompetitions continental() {
        return continental;
    }

    /** CONT-03: the body that organises continental competition {@code id} (e.g. UEFA), or null. */
    public LivingHistoryData.Body continentalOrganiser(String id) {
        return continental.organiser(id, livingHistory);
    }

    private void buildEra() {
        if (!bodyFiles.isEmpty() || livingHistoryFile != null) {
            try {
                livingHistory = LivingHistoryData.parse(bodyFiles, livingHistoryFile);
            } catch (RuntimeException e) {
                report.error(String.join(", ", bodyWhere) + " " + livingHistoryWhere, "living history: " + e.getMessage());
            }
        }
        if (!exhibitionFiles.isEmpty()) {
            try {
                exhibitions = ExhibitionKinds.parse(exhibitionFiles);
            } catch (RuntimeException e) {
                report.error(String.join(", ", exhibitionWhere), "exhibitions: " + e.getMessage());
            }
        }
        if (!galaFiles.isEmpty()) {
            try {
                galas = GalaKinds.parse(galaFiles);
            } catch (RuntimeException e) {
                report.error(String.join(", ", galaWhere), "occasions: " + e.getMessage());
            }
        }
        if (!atmosphereFiles.isEmpty()) {
            try {
                atmosphere = AtmosphereEra.parse(atmosphereFiles);
            } catch (RuntimeException e) {
                report.error(String.join(", ", atmosphereWhere), "atmosphere era: " + e.getMessage());
            }
        }
        if (!streetLampFiles.isEmpty()) {
            try {
                streetLamps = com.rndmodgames.futtoboru.match.ecs.view.StreetLamps.parse(streetLampFiles);
            } catch (RuntimeException e) {
                report.error(String.join(", ", streetLampWhere), "street lamps: " + e.getMessage());
            }
        }
        if (!positionFiles.isEmpty()) {
            try {
                positionEra = com.rndmodgames.futtoboru.engine.positions.PositionEra.parse(positionFiles);
            } catch (RuntimeException e) {
                report.error(String.join(", ", positionWhere), "positions: " + e.getMessage());
            }
        }
        if (!scoringFiles.isEmpty()) {
            try {
                scoring = com.rndmodgames.futtoboru.engine.simulation.EraScoring.parse(scoringFiles);
            } catch (RuntimeException e) {
                report.error(String.join(", ", scoringWhere), "era scoring: " + e.getMessage());
            }
        }
        if (eraBaseline == null) {
            if (!eraEvents.isEmpty()) {
                report.error(eraEventsWhere.get(0), "era events without an era/baseline.json");
            }
            return;
        }
        try {
            era = EraProfile.parse(eraBaseline, eraEvents);
        } catch (RuntimeException e) {
            report.error(eraEventsWhere.isEmpty() ? eraBaselineWhere : String.join(", ", eraEventsWhere),
                    "era profile: " + e.getMessage());
            era = eraWithoutBrokenFiles();
        }
    }

    /**
     * MOD-01b: the era from the baseline and each events file that parses with the ones kept before it (core first),
     * so one broken mod file never takes the core's era with it; each file left out is reported. Null when the
     * baseline itself fails.
     */
    private EraProfile eraWithoutBrokenFiles() {
        List<String> kept = new ArrayList<>();
        for (int i = 0; i < eraEvents.size(); i++) {
            List<String> trial = new ArrayList<>(kept);
            trial.add(eraEvents.get(i));
            try {
                EraProfile.parse(eraBaseline, trial);
                kept.add(eraEvents.get(i));
            } catch (RuntimeException e) {
                report.error(eraEventsWhere.get(i), "era events skipped: " + e.getMessage());
            }
        }
        try {
            return EraProfile.parse(eraBaseline, kept);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * G-11: the era profile (baseline + the dated events of every pack), or null when the data has none or it
     * failed to load (see the report). Laws, ball, kit and league rules on a date: {@code era().at(date)}.
     */
    public EraProfile era() {
        return era;
    }

    /** W-05: the Living History bodies and meeting constants of the loaded packs, or null when none loaded. */
    public LivingHistoryData livingHistory() {
        return livingHistory;
    }

    /** E-05: the exhibition lamp kinds and rules; empty (no exhibition is ever offered) when absent or failed to load. */
    public ExhibitionKinds exhibitions() {
        return exhibitions;
    }

    /** GALA-01: the daytime gala kinds and rules (era/occasions.json); {@link GalaKinds#EMPTY} without the file. */
    public GalaKinds galas() {
        return galas;
    }

    /** GALA-01: swaps the gala data (a test's lever, e.g. the AI chance at 0); production never calls it. */
    public void setGalas(GalaKinds galas) {
        this.galas = galas != null ? galas : GalaKinds.EMPTY;
    }

    /** E-02: the atmosphere era gate table; empty (every look off) when the data has none or it failed to load. */
    /** CAL-DATA: the scoring rows by date and country of the loaded packs (null when none: the shipped file holds). */
    public com.rndmodgames.futtoboru.engine.simulation.EraScoring.Table scoring() {
        return scoring;
    }

    /** POS-a: the places by date and country of the loaded packs (the old places only when none). */
    public com.rndmodgames.futtoboru.engine.positions.PositionEra positionEra() {
        return positionEra;
    }

    /** VIEW-LAMPS-ERA: the street lamps by date of the loaded packs (gas only when none). */
    public com.rndmodgames.futtoboru.match.ecs.view.StreetLamps streetLamps() {
        return streetLamps;
    }

    public AtmosphereEra atmosphere() {
        return atmosphere;
    }

    /** A text entry read from {@code text/<lang>/history.json}, waiting for its key to be resolved. */
    private static final class PendingText {
        final String lang;
        final String kind;
        final String key;
        final JsonValue entry;
        final String where;

        PendingText(String lang, String kind, String key, JsonValue entry, String where) {
            this.lang = lang;
            this.kind = kind;
            this.key = key;
            this.entry = entry;
            this.where = where;
        }
    }

    private void readText(JsonValue data, String where, String lang, String name) {
        if (!name.equals("history.json")) {
            report.error(where, "unknown text file (only history.json)");
            return;
        }
        if (!LANG_RE.matcher(lang).matches()) {
            report.error(where, "`" + lang + "` is not a language code (like `en`, `es`, `pt-BR`)");
        }
        if (!data.isObject()) {
            report.error(where, "expected an object of kinds (club, person)");
            return;
        }
        for (JsonValue kind = data.child; kind != null; kind = kind.next) {
            String spec = CLUB.equals(kind.name) ? "history_club" : PERSON.equals(kind.name) ? "history_person" : null;
            if (spec == null) {
                report.error(where, "unknown kind `" + kind.name + "` (allowed: club, person)");
                continue;
            }
            if (!kind.isObject()) {
                report.error(where + "." + kind.name, "expected an object of data id -> entry");
                continue;
            }
            for (JsonValue e = kind.child; e != null; e = e.next) {
                String w = where + "." + kind.name + "." + e.name;
                if (checkRecord(e, spec, w, null)) {
                    pendingTexts.add(new PendingText(lang, kind.name, e.name, e, w));
                }
            }
        }
    }

    private static List<String> strings(JsonValue list) {
        List<String> out = new ArrayList<>();
        for (JsonValue x = list == null ? null : list.child; x != null; x = x.next) {
            out.add(x.asString());
        }
        return out;
    }

    private static LocalDate date(String iso) {
        try {
            return iso == null || iso.isEmpty() ? null : LocalDate.parse(iso);
        } catch (java.time.format.DateTimeParseException e) {
            return null;
        }
    }

    private static List<LocalDate> dates(JsonValue list) {
        List<LocalDate> out = new ArrayList<>();
        for (JsonValue x = list == null ? null : list.child; x != null; x = x.next) {
            out.add(date(x.asString()));
        }
        return out;
    }

    /** Resolves the keys of the text entries after aliases; an unknown key is an error and the entry is dropped. */
    private void resolveTexts() {
        for (PendingText t : pendingTexts) {
            String canonical = resolve(t.kind, t.key);
            if (canonical == null) {
                report.error(t.where, "unknown " + t.kind + " `" + t.key + "`");
                continue;
            }
            Map<String, String> seasons = new LinkedHashMap<>();
            JsonValue st = t.entry.get("seasons");
            for (JsonValue x = st == null ? null : st.child; x != null; x = x.next) {
                String season = resolve(SEASON, x.name);
                if (season == null) {
                    report.error(t.where + ".seasons." + x.name, "unknown season `" + x.name + "`");
                } else {
                    seasons.put(season, x.asString());
                }
            }
            texts.computeIfAbsent(t.lang, k -> new HashMap<>()).computeIfAbsent(t.kind, k -> new HashMap<>()).put(
                    canonical, new HistoryText(t.entry.getString("hook", null), strings(t.entry.get("history")),
                            seasons, t.entry.getString("bio", null), strings(t.entry.get("sources")),
                            dates(t.entry.get("historyFrom")), date(t.entry.getString("hookFrom", null))));
        }
        Map<String, HistoryText> none = new HashMap<>();
        for (Map.Entry<String, Map<String, Map<String, HistoryText>>> lang : texts.entrySet()) {
            if ("en".equals(lang.getKey())) {
                continue;
            }
            for (Map.Entry<String, Map<String, HistoryText>> kind : lang.getValue().entrySet()) {
                for (String key : kind.getValue().keySet()) {
                    if (!texts.getOrDefault("en", Collections.emptyMap()).getOrDefault(kind.getKey(), none)
                            .containsKey(key)) {
                        report.error("text/" + lang.getKey() + "/history.json." + kind.getKey(),
                                "`" + key + "` has no entry in text/en (orphan translation)");
                    }
                }
            }
        }
    }

    private void readSeason(JsonValue data, String where, String pack, String season) {
        DataRecord r = new DataRecord("season", SEASON, data, where, pack, season, null);
        addRecord(r);
        if (r.live && !season.equals(data.getString("id", null))) {
            report.error(where, "season id `" + data.getString("id", null) + "` differs from its folder `" + season + "`");
        }
        JsonValue eds = data.get("editions");
        if (r.live && eds != null) {
            int i = 0;
            for (JsonValue ed = eds.child; ed != null; ed = ed.next, i++) {
                DataRecord e = new DataRecord("edition", EDITION, ed, where + ".editions[" + i + "]", pack, season, r);
                r.children.add(e);
                addRecord(e);
            }
        }
    }

    private void readAliases(JsonValue data, String where) {
        if (!data.isObject()) {
            report.error(where, "expected an object of kinds");
            return;
        }
        for (JsonValue kind = data.child; kind != null; kind = kind.next) {
            if (!aliases.containsKey(kind.name)) {
                report.error(where, "unknown kind `" + kind.name + "`");
                continue;
            }
            if (!kind.isObject()) {
                report.error(where + "." + kind.name, "expected an object of old id -> new id");
                continue;
            }
            for (JsonValue a = kind.child; a != null; a = a.next) {
                if (!a.isString()) {
                    report.error(where + "." + kind.name + "." + a.name, "expected an id");
                    continue;
                }
                aliases.get(kind.name).put(a.name.toLowerCase(), a.asString());
            }
        }
    }

    /** SAME-MAN-B (D108): the file of same-man links (a pack file, read like {@code aliases.json}). */
    public static final String SAME_MAN_FILE = "people/same_man_links.json";

    /** SAME-MAN-B (D108): one same man: {@code people[0]} is the kept record, the rest alias onto it. */
    record SameManLink(String id, List<String> people, String where) {
    }

    /**
     * SAME-MAN-B (D108): reads {@code {version, rule, links: [{id, people, basis, confidence, note, evidence}]}}. A
     * link is built only from a printed tie ({@code basis} printed-tie, a read with {@code printsTie}) or two reads of
     * different sources ({@code basis} two-reads); a link that is neither is an error and left out.
     */
    private void readSameMan(JsonValue data, String where) {
        JsonValue links = data.isObject() ? data.get("links") : null;
        if (links == null || !links.isArray()) {
            report.error(where, "expected an object with a `links` list");
            return;
        }
        Set<String> seen = new HashSet<>();
        int i = 0;
        for (JsonValue l = links.child; l != null; l = l.next, i++) {
            String w = where + ".links[" + i + "]";
            String id = l.isObject() ? l.getString("id", null) : null;
            JsonValue people = l.isObject() ? l.get("people") : null;
            if (id == null || !seen.add(id)) {
                report.error(w, id == null ? "a link needs an id" : "duplicate link `" + id + "`");
                continue;
            }
            List<String> ps = new ArrayList<>();
            for (JsonValue x = people == null || !people.isArray() ? null : people.child; x != null; x = x.next) {
                if (x.isString() && !ps.contains(x.asString().toLowerCase())) {
                    ps.add(x.asString().toLowerCase());
                }
            }
            if (people == null || !people.isArray() || ps.size() < 2 || ps.size() != people.size) {
                report.error(w, "link `" + id + "` needs two or more distinct person ids");
                continue;
            }
            String basis = l.getString("basis", "");
            JsonValue ev = l.get("evidence");
            Set<String> sources = new HashSet<>();
            boolean tie = false;
            boolean evOk = ev != null && ev.isArray() && ev.size > 0;
            for (JsonValue e = evOk ? ev.child : null; e != null; e = e.next) {
                JsonValue pt = e.isObject() ? e.get("printsTie") : null;
                if (!e.isObject() || e.getString("source", null) == null || pt == null || !pt.isBoolean()) {
                    evOk = false;
                    break;
                }
                sources.add(e.getString("source"));
                tie |= pt.asBoolean();
            }
            if (!evOk) {
                report.error(w, "link `" + id + "`: each evidence read needs source and printsTie");
            } else if ("printed-tie".equals(basis) ? !tie : !"two-reads".equals(basis) || sources.size() < 2) {
                report.error(w, "link `" + id + "`: needs a printed tie or two reads of different sources (never"
                        + " inferred)");
            } else {
                sameManLinks.add(new SameManLink(id, ps, w));
            }
        }
    }

    /**
     * SAME-MAN-B (D108): every link whose dropped ids stand in the loaded packs folds them onto its kept record: the
     * dropped records leave the live ids and alias to the kept one (like {@code aliases.json}), so a squad, contract
     * or text that names him reaches one man, and the dropped ids keep their numbers through the alias. A link whose
     * ids stand in one club's squad of one season, or whose kept id no loaded pack holds, is an error and not applied;
     * a link with no dropped id loaded does nothing. Links are never inferred.
     */
    private void applySameMan() {
        List<DataRecord> squads = records("squad", null);
        for (SameManLink link : sameManLinks) {
            String kept = resolve(PERSON, link.people().get(0));
            List<DataRecord> dropped = new ArrayList<>();
            for (String p : link.people().subList(1, link.people().size())) {
                String c = resolve(PERSON, p);
                if (c != null && !c.equals(kept) && ids.get(PERSON).get(c) != null
                        && !dropped.contains(ids.get(PERSON).get(c))) {
                    dropped.add(ids.get(PERSON).get(c));
                }
            }
            if (dropped.isEmpty()) {
                continue;
            }
            if (kept == null) {
                report.error(link.where(), "link `" + link.id() + "`: kept person `" + link.people().get(0)
                        + "` is in no loaded pack");
                continue;
            }
            Set<String> man = new HashSet<>();
            man.add(kept);
            for (DataRecord d : dropped) {
                man.add(d.id().toLowerCase());
            }
            String clash = null;
            for (DataRecord sq : squads) {
                JsonValue players = sq.json.get("players");
                Set<String> here = new HashSet<>();
                for (JsonValue x = players == null ? null : players.child; x != null; x = x.next) {
                    String c = x.isString() ? resolve(PERSON, x.asString()) : null;
                    if (c != null && man.contains(c)) {
                        here.add(c);
                    }
                }
                if (here.size() > 1) {
                    clash = sq.json.getString("club", "?") + " " + sq.season + ": " + new TreeSet<>(here);
                    break;
                }
            }
            if (clash != null) {
                report.error(link.where(), "link `" + link.id() + "`: two of its ids stand in one squad (" + clash
                        + "), so they are two men");
                continue;
            }
            for (DataRecord d : dropped) {
                kill(d);
                aliases.get(PERSON).put(d.id().toLowerCase(), kept);
            }
        }
    }

    /** Checks a record and registers it (a broken record is reported and left out). */
    private void addRecord(DataRecord r) {
        loaded.add(r);
        if (r.kind != null) {
            loadedByKind.computeIfAbsent(r.kind, k -> new ArrayList<>()).add(r);
        }
        boolean ok = checkRecord(r.json, r.spec, r.where, r);
        String rid = r.kind != null && r.json.isObject() ? r.json.getString("id", null) : null;
        if (rid != null) {
            // duplicates are found among every record with an id, broken or not (like validate.py)
            String low = rid.toLowerCase();
            String prev = seenIds.computeIfAbsent(r.kind, k -> new HashMap<>()).putIfAbsent(low, r.where);
            if (prev != null) {
                report.error(r.where, "duplicate " + r.kind + " id `" + rid + "` (also " + prev + ")");
                ok = false;
            }
        }
        if (!ok) {
            r.live = false;
            return;
        }
        if (r.kind != null) {
            ids.get(r.kind).put(r.id().toLowerCase(), r);
        }
        bySpec.computeIfAbsent(r.spec, k -> new ArrayList<>()).add(r);
    }

    private JsonValue parse(Source source, String path, String where) {
        String text = source.read(path);
        if (text == null) {
            report.error(where, "file listed but missing");
            return null;
        }
        try {
            JsonValue v = new JsonReader().parse(text);
            if (v == null) {
                report.error(where, "not valid UTF-8 JSON: empty");
            }
            return v;
        } catch (SerializationException e) {
            report.error(where, "not valid UTF-8 JSON: " + e.getMessage());
            return null;
        }
    }

    // ---------------------------------------------------------------------------------------------- checks

    /** @return true when the record has no error (its references are collected into {@code rec} when given) */
    private boolean checkRecord(JsonValue v, String specName, String where, DataRecord rec) {
        int before = report.getErrors().size();
        Map<String, Field> spec = SPECS.get(specName);
        if (v == null || !v.isObject()) {
            report.error(where, "expected an object, got " + (v == null ? "nothing" : v.type()));
            return false;
        }
        for (JsonValue f = v.child; f != null; f = f.next) {
            if (!spec.containsKey(f.name)) {
                report.error(where, "unknown field `" + f.name + "` (allowed: " + String.join(", ", spec.keySet()) + ")");
            }
        }
        for (Map.Entry<String, Field> e : spec.entrySet()) {
            JsonValue x = v.get(e.getKey());
            if (x == null || x.isNull()) {
                if (e.getValue().required) {
                    report.error(where, "missing field `" + e.getKey() + "`");
                }
                continue;
            }
            checkValue(x, e.getKey(), e.getValue().type, where + "." + e.getKey(), rec);
        }
        if ("squad".equals(specName)) {
            checkSquadRoles(v, where);
        }
        if ("contract_band".equals(specName)) {
            checkContractBand(v, where);
        }
        if ("economy".equals(specName)) {
            checkEconomy(v, where);
        }
        if (SOURCED.contains(specName)) {
            checkHistorySourced(v, specName, where);
        }
        checkRecruitmentRecord(specName, v, where);
        checkRules(v, specName, where);
        if (spec.containsKey("id")) {
            JsonValue id = v.get("id");
            Pattern idRe = "club_link".equals(specName) || "official_season".equals(specName) ? LINK_ID_RE : ID_RE;
            if (id != null && id.isString() && !idRe.matcher(id.asString()).matches()) {
                report.error(where, "bad id `" + id.asString()
                        + "` (lower-case slug like `preston-north-end`; mods: `author.slug`)");
            }
        }
        return report.getErrors().size() == before;
    }

    private void checkValue(JsonValue v, String field, String type, String where, DataRecord rec) {
        switch (type) {
        case "str":
            expect(v.isString(), v, where, "text");
            break;
        case "int":
            expect(v.isLong(), v, where, "a whole number");
            break;
        case "num":
            expect(v.isNumber(), v, where, "a number");
            break;
        case "numornone": // WAGE-NOCAP: a number, or the word "none" (no maximum at all)
            expect(v.isNumber() || v.isString() && "none".equals(v.asString()), v, where, "a number or \"none\"");
            break;
        case "bool":
            expect(v.isBoolean(), v, where, "true/false");
            break;
        case "date":
            expect(v.isString() && DATE_RE.matcher(v.asString()).matches(), v, where, "a date yyyy, yyyy-mm or yyyy-mm-dd");
            break;
        case "datetime":
            expect(v.isString() && DATETIME_RE.matcher(v.asString()).matches(), v, where, "a date-time yyyy-mm-ddThh:mm:ss");
            break;
        case "strs":
            expect(isListOfStrings(v), v, where, "a list of texts");
            break;
        case "nums": {
            boolean ok = v.isArray();
            for (JsonValue x = ok ? v.child : null; x != null; x = x.next) {
                ok &= x.isNumber();
            }
            expect(ok, v, where, "a list of numbers");
            break;
        }
        case "monthday":
            expect(isMonthDay(v), v, where, "a month-day MM-DD");
            break;
        case "seasonkey":
            expect(CompetitionsV2Checks.seasonStart(v) != null, v, where,
                    "a season key like 1888-89, 1899-1900 or 1891");
            break;
        case "monthdays": {
            boolean ok = v.isArray();
            for (JsonValue x = ok ? v.child : null; x != null; x = x.next) {
                ok &= isMonthDay(x);
            }
            expect(ok, v, where, "a list of month-days MM-DD");
            break;
        }
        case "weights":
            // RG-1a: an object name -> whole-number weight >= 1
            if (!v.isObject() || v.child == null) {
                expect(false, v, where, "a non-empty object of name -> weight");
                break;
            }
            for (JsonValue a = v.child; a != null; a = a.next) {
                if (a.name.trim().isEmpty()) {
                    report.error(where, "empty name");
                } else if (!a.isLong() || a.asLong() < 1) {
                    report.error(where + "." + a.name, "expected a whole number >= 1");
                }
            }
            break;
        case "attrs":
            if (!v.isObject()) {
                expect(false, v, where, "an object of attribute numbers");
                break;
            }
            for (JsonValue a = v.child; a != null; a = a.next) {
                if (!ATTRS.contains(a.name)) {
                    report.error(where, "unknown attribute `" + a.name + "`");
                } else if (!a.isNumber()) {
                    report.error(where + "." + a.name, "expected a number");
                }
            }
            break;
        default:
            if (type.startsWith("enum:")) {
                Set<String> allowed = ENUMS.get(type.substring(5));
                // POS-91: a position may name its source page directly (an http(s) link)
                boolean url = "position_source".equals(type.substring(5)) && v.isString()
                        && v.asString().matches("https?://\\S+");
                expect(url || v.isString() && allowed.contains(v.asString()), v, where, "one of " + allowed);
            } else if (type.startsWith("enums:")) {
                Set<String> allowed = ENUMS.get(type.substring(6));
                if (!isListOfStrings(v)) {
                    expect(false, v, where, "a list of texts");
                    break;
                }
                for (JsonValue x = v.child; x != null; x = x.next) {
                    if (!allowed.contains(x.asString())) {
                        report.error(where, "`" + x.asString() + "` is not one of " + allowed);
                    }
                }
            } else if (type.startsWith("shares:")) {
                // an object id -> share (a rate row's languages or countries): a key that doesn't resolve is
                // reported and left out, like an entry of a list of references
                if (!v.isObject()) {
                    expect(false, v, where, "an object of id -> share");
                    break;
                }
                int i = 0;
                for (JsonValue x = v.child; x != null; x = x.next, i++) {
                    if (!x.isNumber() || x.asDouble() < 0 || x.asDouble() > 1) {
                        report.error(where + "." + x.name, "expected a share between 0 and 1");
                    }
                    if (rec != null) {
                        rec.refs.add(new DataRecord.Ref(field, type.substring(7), x.name, i, where + "." + x.name));
                    }
                }
            } else if (type.startsWith("ref:")) {
                String path = refPath(field, where, rec);
                if (!v.isString()) {
                    expect(false, v, where, "an id");
                } else if (rec != null) {
                    // a reference inside a nested object (P2-14: calendar.cups[0].competition) is kept by its path
                    // and only dropped when it doesn't resolve; a top-level one skips its record
                    rec.refs.add(new DataRecord.Ref(path, type.substring(4), v.asString(), path.equals(field) ? -1 : 0,
                            where));
                }
            } else if (type.startsWith("refs:") || type.startsWith("refs?:")) {
                if (!isListOfStrings(v)) {
                    expect(false, v, where, "a list of ids");
                    break;
                }
                // FOUND-DIV3 (as validate.py): refs?: an id only a later pack holds (a founder in a core-only tree)
                boolean soft = type.startsWith("refs?:");
                String path = refPath(field, where, rec);
                Map<String, Integer> seen = new LinkedHashMap<>();
                int i = 0;
                for (JsonValue x = v.child; x != null; x = x.next, i++) {
                    seen.merge(x.asString(), 1, Integer::sum);
                    if (rec != null) {
                        DataRecord.Ref ref = new DataRecord.Ref(path, type.substring(soft ? 6 : 5), x.asString(), i,
                                where + "[" + i + "]");
                        ref.soft = soft;
                        rec.refs.add(ref);
                    }
                }
                for (Map.Entry<String, Integer> s : seen.entrySet()) {
                    if (s.getValue() > 1) {
                        report.error(where, "`" + s.getKey() + "` listed " + s.getValue() + " times");
                    }
                }
            } else if (type.startsWith("list:")) {
                if (!v.isArray()) {
                    expect(false, v, where, "a list");
                } else if (!"edition".equals(type.substring(5))) {
                    // small nested records (P2-14: a calendar's cups): each checked against its spec, references
                    // kept on the enclosing record by path; a season's editions are records of their own
                    int i = 0;
                    for (JsonValue x = v.child; x != null; x = x.next, i++) {
                        checkRecord(x, type.substring(5), where + "[" + i + "]", rec);
                    }
                }
            } else if (type.startsWith("obj:")) {
                // one nested object (P2-14: a season's calendar, an edition's neutral grounds)
                checkRecord(v, type.substring(4), where, rec);
            } else if (type.startsWith("tiers:")) {
                // H-05: an object person id -> fan tier 0-5; the keys are checked against the players of the squad
                if (!v.isObject()) {
                    expect(false, v, where, "an object of id -> tier");
                    break;
                }
                for (JsonValue x = v.child; x != null; x = x.next) {
                    if (!x.isLong() || x.asLong() < FAN_TIER_MIN || x.asLong() > FAN_TIER_MAX) {
                        report.error(where + "." + x.name,
                                "tier must be a whole number " + FAN_TIER_MIN + "-" + FAN_TIER_MAX);
                    }
                }
            } else if (type.equals("countrytiers")) {
                // W65-11 (WORLD_1965 Q8): an object country id -> T1..T4; the keys are checked against the countries
                if (!v.isObject()) {
                    expect(false, v, where, "an object of country id -> tier");
                    break;
                }
                int i = 0;
                for (JsonValue x = v.child; x != null; x = x.next, i++) {
                    if (!x.isString() || !x.asString().matches("T[1-4]")) {
                        report.error(where + "." + x.name, "tier must be T1, T2, T3 or T4");
                    }
                    if (rec != null) {
                        rec.refs.add(new DataRecord.Ref(field, "country", x.name, i, where + "." + x.name));
                    }
                }
            } else if (type.equals("seasontexts")) {
                if (!v.isObject()) {
                    expect(false, v, where, "an object of season id -> text");
                    break;
                }
                for (JsonValue x = v.child; x != null; x = x.next) {
                    if (!x.isString() || x.asString().trim().isEmpty()) {
                        report.error(where + "." + x.name, "expected a non-empty text");
                    }
                }
            } else if (type.startsWith("map:")) {
                // an object id -> small record (a squad's positions): each value is checked against its spec
                if (!v.isObject()) {
                    expect(false, v, where, "an object of id -> record");
                    break;
                }
                for (JsonValue x = v.child; x != null; x = x.next) {
                    checkRecord(x, type.substring(4), where + "." + x.name, null);
                }
            }
            break;
        }
    }

    /**
     * The key a reference is kept under on its record: the field name at the top level, else the path inside the
     * record ({@code calendar.cups[0].competition}, {@code neutralVenues.rounds[1].grounds}).
     */
    private static String refPath(String field, String where, DataRecord rec) {
        if (rec == null || !where.startsWith(rec.where + ".")) {
            return field;
        }
        return where.substring(rec.where.length() + 1);
    }

    /** P2-14: what a field spec can't say about the calendar and neutral grounds (same checks in validate.py). */
    private void checkRules(JsonValue v, String specName, String where) {
        if (Ladder.SPECS.contains(specName)) {
            Ladder.check(specName, v, where, report);
            return;
        }
        if (CompetitionsV2Checks.SPECS.contains(specName)) {
            CompetitionsV2Checks.check(specName, v, where, report);
            return;
        }
        if (CurrencyChecks.SPECS.contains(specName)) {
            CurrencyChecks.check(specName, v, where, report);
        }
        switch (specName) {
        case "day_rule": {
            int anchors = (v.get("onOrAfter") != null && !v.get("onOrAfter").isNull() ? 1 : 0)
                    + (v.get("onOrBefore") != null && !v.get("onOrBefore").isNull() ? 1 : 0);
            if (anchors != 1) {
                report.error(where, "a date rule needs exactly one of `onOrAfter` / `onOrBefore`");
            }
            break;
        }
        case "calendar_cup": {
            String[] keys = { "daysBetweenRounds", "maxEarlyRounds", "drawDaysAfterRound" };
            int[] lows = { 1, 0, 0 };
            for (int i = 0; i < keys.length; i++) {
                JsonValue x = v.get(keys[i]);
                if (x != null && x.isLong() && (x.asLong() < lows[i] || x.asLong() > 60)) {
                    report.error(where + "." + keys[i], x.asLong() + " is outside " + lows[i] + "-60");
                }
            }
            break;
        }
        case "calendar":
            countTwice(v.get("cups"), "competition", where + ".cups", " calendars");
            break;
        case "cup_format": {
            JsonValue q = v.get("qualifyingRounds");
            if (q != null && q.isLong() && (q.asLong() < 0 || q.asLong() > CUP_QUALIFYING_MAX)) {
                report.error(where + ".qualifyingRounds", q.asLong() + " is outside 0-" + CUP_QUALIFYING_MAX);
            }
            JsonValue p = v.get("properClubs");
            if (p != null && p.isLong() && (p.asLong() < 2 || Long.bitCount(p.asLong()) != 1)) {
                report.error(where + ".properClubs", p.asLong() + " is not a power of two");
            }
            break;
        }
        case "cup_exempt": {
            JsonValue c = v.get("count");
            if (c != null && c.isLong() && c.asLong() < 0) {
                report.error(where + ".count", "can't be negative");
            }
            break;
        }
        case "season_history": {
            boolean adjustment = "adjustment".equals(v.getString("kind", null));
            JsonValue clubs = v.get("clubs");
            if (adjustment) {
                if (clubs == null || !clubs.isArray() || clubs.size != 1) {
                    report.error(where + ".clubs", "an `adjustment` names exactly one club");
                }
                if (v.getString("edition", null) == null) {
                    report.error(where + ".edition", "an `adjustment` names its edition");
                }
                JsonValue pts = v.get("points");
                if (pts == null || !pts.isLong() || pts.asLong() == 0) {
                    report.error(where + ".points", "an `adjustment` needs a non-zero whole `points` (signed)");
                }
            } else if (v.get("edition") != null || v.get("points") != null) {
                report.error(where, "`edition`/`points` belong to kind `adjustment` only");
            }
            break;
        }
        case "ground_capacity":
        case "ground_work":
        case "ground_record":
        case "ground_closed":
        case "ground_floodlights":
        case "ground_tenure":
            checkGroundFact(v, specName, where);
            break;
        case "ground":
            checkGroundHistory(v, where);
            break;
        case "place":
        case "place_population":
            checkPlace(specName, v, where);
            break;
        case "country":
            checkCountryDates(v, where);
            break;
        case "club":
            checkClubStates(v, where);
            break;
        case "authority":
            checkAuthorityNames(v, where);
            break;
        case "neutral_venues": {
            countTwice(v.get("rounds"), "round", where + ".rounds", " times");
            JsonValue rounds = v.get("rounds");
            int i = 0;
            for (JsonValue r = rounds == null || !rounds.isArray() ? null : rounds.child; r != null; r = r.next, i++) {
                JsonValue g = r.isObject() ? r.get("grounds") : null;
                if (g != null && g.isArray() && g.size == 0) {
                    report.error(where + ".rounds[" + i + "].grounds", "a neutral round needs at least one ground");
                }
            }
            break;
        }
        default:
            break;
        }
    }

    /** GRD-01: a history fact needs a source or the `placeholder` confidence; numbers are above zero. */
    private void checkGroundFact(JsonValue v, String specName, String where) {
        JsonValue src = v.get("sources");
        boolean sourced = src != null && src.isArray() && src.size > 0;
        if (!sourced && !"placeholder".equals(v.getString("confidence", null))) {
            report.error(where, "needs a source, or confidence `placeholder` (D30)");
        }
        String[] keys = "ground_capacity".equals(specName) ? new String[] { "capacity" }
                : "ground_record".equals(specName) ? new String[] { "attendance" }
                : "ground_work".equals(specName) ? new String[] { "places" } : new String[0];
        for (String k : keys) {
            JsonValue n = v.get(k);
            if (n != null && n.isLong() && n.asLong() <= 0) {
                report.error(where + "." + k, "must be more than 0");
            }
        }
    }

    /**
     * PLACE-01: a place, and each of its population figures, has a source or the {@code placeholder} confidence (D30);
     * the years run strictly forwards; a population is more than 0; lat/lon inside the globe (same as validate.py).
     */
    private static String dated(JsonValue v) {
        return v != null && v.isString() && DATE_RE.matcher(v.asString()).matches() ? v.asString() : null;
    }

    /**
     * ARG67-03: a body's {@code nameHistory} runs oldest first, {@code until} not before {@code from}, inside the
     * body's life (same as validate.py check_authority_names).
     */
    private void checkAuthorityNames(JsonValue v, String where) {
        String start = v.getString("founded", "");
        start = start.length() > 10 ? start.substring(0, 10) : start;
        String end = v.getString("dissolved", "");
        end = end.length() > 10 ? end.substring(0, 10) : end;
        String last = null;
        JsonValue names = v.get("nameHistory");
        int i = 0;
        for (JsonValue n = names != null && names.isArray() ? names.child : null; n != null; n = n.next, i++) {
            String f = n.isObject() ? dated(n.get("from")) : null;
            if (f == null) {
                continue;
            }
            String w = where + ".nameHistory[" + i + "]";
            if (last != null && f.compareTo(last) <= 0) {
                report.error(w + ".from", f + " is not after the name before (" + last + "): names run oldest first");
            }
            last = f;
            String u = dated(n.get("until"));
            if (u != null && f.compareTo(u) > 0) {
                report.error(w, "`from` " + f + " is after `until` " + u);
            }
            if (!start.isEmpty() && f.compareTo(start.substring(0, Math.min(f.length(), start.length()))) < 0) {
                report.error(w + ".from", f + " is before the body was founded (" + start + ")");
            }
            if (!end.isEmpty() && f.compareTo(end.substring(0, Math.min(f.length(), end.length()))) > 0) {
                report.error(w + ".from", f + " is after the body was dissolved (" + end + ")");
            }
            String name = n.getString("name", null);
            if (name != null && name.trim().isEmpty()) {
                report.error(w + ".name", "empty");
            }
        }
    }

    /**
     * W65-15: a club's {@code stateHistory} spells run oldest first without overlap, each {@code until} not before its
     * {@code from} (dates compare as text, as a country's; same as validate.py check_club_states).
     */
    private void checkClubStates(JsonValue v, String where) {
        JsonValue spans = v.get("stateHistory");
        String lastUntil = null;
        boolean open = false;
        int i = 0;
        for (JsonValue s = spans != null && spans.isArray() ? spans.child : null; s != null; s = s.next, i++) {
            if (!s.isObject()) {
                continue;
            }
            String w = where + ".stateHistory[" + i + "]";
            String f = dated(s.get("from"));
            String u = dated(s.get("until"));
            if (f != null && u != null && f.compareTo(u) > 0) {
                report.error(w, "`from` " + f + " is after `until` " + u);
            }
            if (i > 0 && (open || f == null || lastUntil != null && f.compareTo(lastUntil) <= 0)) {
                report.error(w + ".from", "overlaps the spell before: spells run oldest first");
            }
            open = u == null;
            lastUntil = u;
        }
    }

    /** W65-01: a dated state runs forwards, never succeeds itself, and its names by date are in order (validate.py). */
    private void checkCountryDates(JsonValue v, String where) {
        String start = dated(v.get("from"));
        String end = dated(v.get("until"));
        if (start != null && end != null && start.compareTo(end) > 0) {
            report.error(where, "`from` " + start + " is after `until` " + end);
        }
        JsonValue succ = v.get("successors");
        String id = v.getString("id", null);
        if (succ != null && succ.isArray()) {
            Set<String> seen = new TreeSet<>();
            Set<String> twice = new TreeSet<>();
            for (JsonValue x = succ.child; x != null; x = x.next) {
                String s = x.isString() ? x.asString() : String.valueOf(x);
                if (id != null && id.equalsIgnoreCase(s)) {
                    report.error(where + ".successors", "a country can't succeed itself");
                }
                if (!seen.add(s)) {
                    twice.add(s);
                }
            }
            if (!twice.isEmpty()) {
                report.error(where + ".successors", "named twice: " + String.join(", ", twice));
            }
        }
        String last = null;
        JsonValue names = v.get("nameHistory");
        int i = 0;
        for (JsonValue n = names != null && names.isArray() ? names.child : null; n != null; n = n.next, i++) {
            String f = n.isObject() ? dated(n.get("from")) : null;
            if (f == null) {
                continue;
            }
            String w = where + ".nameHistory[" + i + "]";
            if (last != null && f.compareTo(last) <= 0) {
                report.error(w + ".from", f + " is not after the name before (" + last + "): names run oldest first");
            }
            last = f;
            String u = dated(n.get("until"));
            if (u != null && f.compareTo(u) > 0) {
                report.error(w, "`from` " + f + " is after `until` " + u);
            }
            if (start != null && f.compareTo(start) < 0) {
                report.error(w + ".from", f + " is before the country's `from` " + start);
            }
            if (end != null && f.compareTo(end) > 0) {
                report.error(w + ".from", f + " is after the country's `until` " + end);
            }
            String name = n.getString("name", null);
            if (name != null && name.trim().isEmpty()) {
                report.error(w + ".name", "empty");
            }
        }
    }

    private void checkPlace(String specName, JsonValue v, String where) {
        if (!hasSourceOrPlaceholder(v)) {
            report.error(where, "needs a source, or confidence `placeholder` (D30)");
        }
        if ("place_population".equals(specName)) {
            JsonValue p = v.get("population");
            if (p != null && p.isLong() && p.asLong() <= 0) {
                report.error(where + ".population", "must be more than 0");
            }
            JsonValue y = v.get("year");
            if (y != null && y.isLong() && (y.asLong() < 1000 || y.asLong() > 2100)) {
                report.error(where + ".year", y.asLong() + " is outside 1000-2100");
            }
            return;
        }
        long prev = Long.MIN_VALUE;
        JsonValue pop = v.get("population");
        int i = 0;
        for (JsonValue e = pop != null && pop.isArray() ? pop.child : null; e != null; e = e.next, i++) {
            JsonValue y = e.isObject() ? e.get("year") : null;
            if (y != null && y.isLong()) {
                if (y.asLong() <= prev) {
                    report.error(where + ".population[" + i + "].year", y.asLong()
                            + " is not after the entry before (years must be strictly rising)");
                }
                prev = y.asLong();
            }
        }
        for (String k : new String[] { "lat", "lon" }) {
            JsonValue x = v.get(k);
            double lim = "lat".equals(k) ? 90 : 180;
            if (x != null && x.isNumber() && Math.abs(x.asDouble()) > lim) {
                report.error(where + "." + k, x.asDouble() + " is outside -" + (int) lim + ".." + (int) lim);
            }
        }
    }

    private boolean hasSourceOrPlaceholder(JsonValue v) {
        return countSources(v) > 0 || "placeholder".equals(v.getString("confidence", null));
    }

    /** GRD-01: the dates and seasons of one ground's history run forwards; a successor is another ground. */
    private void checkGroundHistory(JsonValue v, String where) {
        JsonValue caps = v.get("capacityHistory");
        long prev = Long.MIN_VALUE;
        int i = 0;
        for (JsonValue c = caps != null && caps.isArray() ? caps.child : null; c != null; c = c.next, i++) {
            JsonValue from = c.isObject() ? c.get("from") : null;
            if (from != null && from.isLong()) {
                if (from.asLong() <= prev) {
                    report.error(where + ".capacityHistory[" + i + "].from",
                            from.asLong() + " is not after the entry before (seasons must be in order)");
                }
                prev = from.asLong();
            }
        }
        long opened = v.has("opened") && v.get("opened").isLong() ? v.get("opened").asLong() : Long.MIN_VALUE;
        String last = null;
        JsonValue works = v.get("works");
        i = 0;
        for (JsonValue w = works != null && works.isArray() ? works.child : null; w != null; w = w.next, i++) {
            String d = w.isObject() ? w.getString("date", null) : null;
            if (d == null || !DATE_RE.matcher(d).matches()) {
                continue;
            }
            if (last != null && d.compareTo(last) < 0) {
                report.error(where + ".works[" + i + "].date", "`" + d + "` is before the work before it (`" + last + "`)");
            }
            last = last == null || d.compareTo(last) > 0 ? d : last;
            if (opened != Long.MIN_VALUE && Long.parseLong(d.substring(0, 4)) < opened) {
                report.error(where + ".works[" + i + "].date", "`" + d + "` is before the ground opened (" + opened + ")");
            }
        }
        JsonValue gate = v.get("recordGate");
        String gateDate = gate != null && gate.isObject() ? gate.getString("date", null) : null;
        if (gateDate != null && DATE_RE.matcher(gateDate).matches()) {
            last = last == null || gateDate.compareTo(last) > 0 ? gateDate : last;
            if (opened != Long.MIN_VALUE && Long.parseLong(gateDate.substring(0, 4)) < opened) {
                report.error(where + ".recordGate.date", "`" + gateDate + "` is before the ground opened (" + opened + ")");
            }
        }
        JsonValue closed = v.get("closed");
        String closedDate = closed != null && closed.isObject() ? closed.getString("date", null) : null;
        if (closedDate != null && DATE_RE.matcher(closedDate).matches()) {
            if (last != null && closedDate.substring(0, 4).compareTo(last.substring(0, 4)) < 0) {
                report.error(where + ".closed.date", "`" + closedDate + "` is before the works or record gate (`" + last + "`)");
            }
            if (opened != Long.MIN_VALUE && Long.parseLong(closedDate.substring(0, 4)) < opened) {
                report.error(where + ".closed.date", "`" + closedDate + "` is before the ground opened (" + opened + ")");
            }
            String id = v.getString("id", null);
            if (id != null && id.equalsIgnoreCase(closed.getString("successor", ""))) {
                report.error(where + ".closed.successor", "a ground can't succeed itself");
            }
        }
    }

    /** Reports a value of {@code key} that two entries of a list share ({@code `fa-cup` has 2 calendars}). */
    private void countTwice(JsonValue list, String key, String where, String what) {
        Map<String, Integer> seen = new LinkedHashMap<>();
        for (JsonValue x = list == null || !list.isArray() ? null : list.child; x != null; x = x.next) {
            JsonValue k = x.isObject() ? x.get(key) : null;
            if (k != null && k.isString()) {
                seen.merge(k.asString(), 1, Integer::sum);
            }
        }
        for (Map.Entry<String, Integer> s : seen.entrySet()) {
            if (s.getValue() > 1) {
                report.error(where, "`" + s.getKey() + "` " + (" times".equals(what) ? "listed " + s.getValue() + what
                        : "has " + s.getValue() + what));
            }
        }
    }

    /**
     * E-01: the keys of a squad's {@code positions} / {@code dribbling} are players of that squad; a dribbling
     * value is on the attribute scale and has a source. A player without a position is a warning.
     */
    private void checkSquadRoles(JsonValue sq, String where) {
        Set<String> players = new HashSet<>();
        JsonValue list = sq.get("players");
        for (JsonValue x = list == null || !list.isArray() ? null : list.child; x != null; x = x.next) {
            if (x.isString()) {
                players.add(x.asString());
            }
        }
        for (String field : new String[] { "positions", "dribbling", "fanTiers", "ratings", "footballIq", "fame" }) {
            JsonValue table = sq.get(field);
            if (table == null || !table.isObject()) {
                continue;
            }
            for (JsonValue x = table.child; x != null; x = x.next) {
                if (!players.contains(x.name)) {
                    report.error(where + "." + field, "`" + x.name + "` is not a player of this squad");
                }
                if ("ratings".equals(field) && x.isObject()) {
                    JsonValue tier = x.get("tier");
                    JsonValue src = x.get("source");
                    if (tier != null && tier.isLong() && (tier.asLong() < 1 || tier.asLong() > 5)) {
                        report.error(where + ".ratings." + x.name, "tier " + tier.asLong() + " is outside 1-5");
                    }
                    // RAT-E4 (D62): R and confidence are 0-1; an entry needs a tier or an R
                    JsonValue r = x.get("R");
                    JsonValue c = x.get("confidence");
                    if (r != null && r.isNumber() && (r.asDouble() < 0 || r.asDouble() > 1)) {
                        report.error(where + ".ratings." + x.name, "R " + r.asDouble() + " is outside 0-1");
                    }
                    if (c != null && c.isNumber() && (c.asDouble() < 0 || c.asDouble() > 1)) {
                        report.error(where + ".ratings." + x.name, "confidence " + c.asDouble() + " is outside 0-1");
                    }
                    if (tier == null && r == null) {
                        report.error(where + ".ratings." + x.name, "a rating needs a tier or an R");
                    }
                    if (src != null && src.isString() && src.asString().trim().isEmpty()) {
                        report.error(where + ".ratings." + x.name, "empty source (a rating needs its source)");
                    }
                }
                if (("dribbling".equals(field) || "footballIq".equals(field)) && x.isObject()) {
                    JsonValue val = x.get("value");
                    JsonValue src = x.get("source");
                    if (val != null && val.isLong() && (val.asLong() < ATTR_MIN || val.asLong() > ATTR_MAX)) {
                        report.error(where + "." + field + "." + x.name,
                                "value " + val.asLong() + " is outside " + ATTR_MIN + "-" + ATTR_MAX);
                    }
                    if (src != null && src.isString() && src.asString().trim().isEmpty()) {
                        report.error(where + "." + field + "." + x.name, "empty source (a sourced value needs its source)");
                    }
                }
            }
        }
        JsonValue positions = sq.get("positions");
        for (String pid : players) {
            if (positions == null || !positions.isObject() || positions.get(pid) == null) {
                report.warn(where + " `" + pid + "`", "no position");
            }
        }
    }

    /**
     * G-04 (same rules as tools/data/validate.py): shares 0-1, money not negative and min &lt;= max, squads that can
     * field eleven; only the {@code amateur} band lists clubs. (One band per standing is checked by validate.py.)
     */
    /** G-12a: money and admission are not negative; the crowd, overheads and friendly chance are shares 0-1. */
    private void checkEconomy(JsonValue b, String where) {
        for (String f : new String[] { "startingBalance", "leagueAdmissionPence", "cupAdmissionPence",
                "friendlyAdmissionPence", "subscriptions", "friendlyCrowdMax", "friendlyGuarantee", "leagueCrowdScale",
                "leagueCrowdPull" }) {
            JsonValue v = b.get(f);
            if (v != null && v.isNumber() && v.asDouble() < 0) {
                report.error(where, "`" + f + "` " + v.asDouble() + " is negative");
            }
        }
        for (String f : new String[] { "friendlyCrowd", "overheads", "friendlyChance", "idleFriendlyChance", "friendlyGateShare", "domesticGuaranteeShare", "wageShare" }) {
            JsonValue v = b.get(f);
            if (v != null && v.isNumber() && (v.asDouble() < 0 || v.asDouble() > 1)) {
                report.error(where, "`" + f + "` " + v.asDouble() + " is outside 0-1");
            }
        }
        JsonValue steps = b.get("admissionSteps");
        if (steps != null && steps.isArray()) {
            for (JsonValue x = steps.child; x != null; x = x.next) {
                if (x.isNumber() && x.asDouble() <= 0) {
                    report.error(where, "`admissionSteps` has " + x.asDouble() + ", not above 0");
                }
            }
        }
    }

    private void checkContractBand(JsonValue b, String where) {
        for (String f : new String[] { "professionalShare", "summerPayShare" }) {
            JsonValue v = b.get(f);
            if (v != null && v.isNumber() && (v.asDouble() < 0 || v.asDouble() > 1)) {
                report.error(where, "`" + f + "` " + v.asDouble() + " is outside 0-1");
            }
        }
        for (String f : new String[] { "seasonWageMin", "seasonWageMax", "summerWageMin", "summerWageMax",
                "amateurExpenses" }) {
            JsonValue v = b.get(f);
            if (v != null && v.isNumber() && v.asDouble() < 0) {
                report.error(where, "`" + f + "` " + v.asDouble() + " is negative");
            }
        }
        for (String[] range : new String[][] { { "seasonWageMin", "seasonWageMax" }, { "summerWageMin", "summerWageMax" } }) {
            JsonValue lo = b.get(range[0]);
            JsonValue hi = b.get(range[1]);
            if (lo != null && hi != null && lo.isNumber() && hi.isNumber() && lo.asDouble() > hi.asDouble()) {
                report.error(where, "`" + range[0] + "` is above `" + range[1] + "`");
            }
        }
        JsonValue min = b.get("minimumSquad");
        JsonValue size = b.get("squadSize");
        if (min != null && min.isLong() && min.asLong() < 11) {
            report.error(where, "`minimumSquad` " + min.asLong() + " cannot field eleven");
        }
        if (min != null && size != null && min.isLong() && size.isLong() && min.asLong() > size.asLong()) {
            report.error(where, "`minimumSquad` is above `squadSize`");
        }
        JsonValue clubs = b.get("clubs");
        if (clubs != null && clubs.isArray() && clubs.size > 0 && !"amateur".equals(b.getString("standing", null))) {
            report.error(where, "only the `amateur` band lists clubs");
        }
    }

    /** H-05: sources are non-empty http(s) links, names and prose are not empty, a period runs forwards. */
    private void checkHistorySourced(JsonValue v, String specName, String where) {
        JsonValue src = v.get("sources");
        if (src != null && src.isArray()) {
            if (src.size == 0) {
                report.error(where + ".sources", "empty (every history fact and text needs a source)");
            }
            int i = 0;
            for (JsonValue x = src.child; x != null; x = x.next, i++) {
                if (x.isString() && !x.asString().startsWith("http://") && !x.asString().startsWith("https://")) {
                    report.error(where + ".sources[" + i + "]", "`" + x.asString() + "` is not a link");
                }
            }
        }
        for (String f : new String[] { "name", "hook", "bio" }) {
            JsonValue x = v.get(f);
            if (x != null && x.isString() && x.asString().trim().isEmpty()) {
                report.error(where + "." + f, "empty");
            }
        }
        JsonValue h = v.get("history");
        if ("history_club".equals(specName) && h != null && h.isArray()) {
            boolean bad = h.size == 0;
            for (JsonValue x = h.child; x != null; x = x.next) {
                bad |= x.isString() && x.asString().trim().isEmpty();
            }
            if (bad) {
                report.error(where + ".history", "needs at least one non-empty paragraph");
            }
        }
        JsonValue a = v.get("from");
        JsonValue b = v.get("to");
        if (a != null && b != null && a.isLong() && b.isLong() && a.asLong() > b.asLong()) {
            report.error(where, "`from` " + a.asLong() + " is after `to` " + b.asLong());
        }
    }

    /**
     * R-02 / R-11a record checks beyond the field spec (same as validate.py): a source unless {@code estimate} or
     * {@code placeholder}; {@code until} not before {@code from}; a rule's value fields; a wage example's wage and a
     * band's min <= max; small origin nudges; a rate row's target, band, rates, {@code only} within {@code speaks},
     * no English listed, readWriteIfSigns as 4 shares adding up to 1.
     */
    private void checkRecruitmentRecord(String specName, JsonValue v, String where) {
        switch (specName) {
        case "injury":
            checkSourced(v, where);
            checkInjury(v, where);
            return;
        case "influenza_wave":
            checkSourced(v, where);
            checkInfluenza(v, where);
            return;
        case "treatment_option":
            checkSourced(v, where);
            checkTreatmentOption(v, where);
            return;
        case "advisor_rule": // ASM-15
            checkSourced(v, where);
            return;
        case "clean_tool": // ASM-24: a clean tool; the spec has no person field
            checkSourced(v, where);
            for (String f : new String[] { "person", "name", "holder", "personId", "official", "who" }) {
                if (v.has(f)) {
                    report.error(where, "a clean tool names no person (`" + f + "`)");
                }
            }
            return;
        case "consequence": // ASM-23: a kind of consequence; the spec has no person field
            checkSourced(v, where);
            for (String f : new String[] { "person", "name", "holder", "personId", "official", "who" }) {
                if (v.has(f)) {
                    report.error(where, "a consequence names no person (`" + f + "`)");
                }
            }
            return;
        case "temptation": // ASM-21: an event kind; the spec has no person field, and one found is named in the error
            checkSourced(v, where);
            for (String f : new String[] { "person", "name", "holder", "personId", "official", "who" }) {
                if (v.has(f)) {
                    report.error(where, "a temptation names no person (`" + f + "`)");
                }
            }
            return;
        case "bloc_rule": // ASM-03: its own case (it once shared the tuning group above and flagged their rows)
            checkSourced(v, where);
            if ("bloc".equals(v.getString("type", ""))) {
                if (!v.has("criterion") || !v.has("op") || !v.has("value")) {
                    report.error(where, "a bloc row needs criterion, op and value");
                }
            } else if ("stakeholder".equals(v.getString("type", ""))) {
                if (!v.has("disposition")) {
                    report.error(where, "a stakeholder row needs a disposition");
                }
            } else if ("needword".equals(v.getString("type", ""))) { // FIX-POL88: a dated word (language key) for a need
                if (!v.has("word")) {
                    report.error(where, "a needword row needs a word");
                }
            } else if (!"question".equals(v.getString("type", "")) && !"outside".equals(v.getString("type", ""))) {
                report.error(where, "type is bloc, stakeholder, needword, question or outside");
            }
            return;
        case "vice_tuning":
        case "training_tuning":
        case "stature_tuning":
        case "difficulty_mod":
        case "language_use":
        case "succession_rule":
        case "aims_rule":
        case "career_background":
        case "charity_tuning":
        case "travel_tuning":
        case "orders_tuning":
            checkSourced(v, where);
            if (v.has("to") && v.getInt("to", 0) < v.getInt("from", 0)) {
                report.error(where, "`to` is before `from`");
            }
            return;
        case "charity_cup":
            checkSourced(v, where);
            if (v.has("startMonth") && (v.getInt("startMonth", 0) < 3 || v.getInt("startMonth", 0) > 6)) {
                report.error(where, "a charity cup starts late in the season: month 3 to 6");
            }
            return;
        case "international_match":
            checkSourced(v, where);
            if (v.getString("home", "").equals(v.getString("away", null))) {
                report.error(where, "a side cannot play itself");
            }
            return;
        case "international_competition":
            checkSourced(v, where);
            if (!INTERNATIONAL_KINDS.contains(v.getString("kind", ""))) {
                report.error(where + ".kind", "must be one of " + String.join(", ", INTERNATIONAL_KINDS));
            }
            if (v.has("sides") && v.getInt("sides", 0) < 2) {
                report.error(where + ".sides", "a competition has two sides or more");
            }
            if (v.has("groups") && v.getInt("groups", 0) < 1) {
                report.error(where + ".groups", "a competition has one group or more");
            }
            if (v.has("until") && v.getInt("until", 0) < v.getInt("from", 0)) {
                report.error(where, "`until` is before `from`");
            }
            checkDatedBlocks(v.get("nameHistory"), where + ".nameHistory");
            checkDatedBlocks(v.get("format"), where + ".format");
            checkDatedBlocks(v.get("entry"), where + ".entry");
            for (JsonValue e = v.get("entry") == null ? null : v.get("entry").child; e != null; e = e.next) {
                checkSlots(e.get("slots"), where + ".entry.slots");
            }
            return;
        case "tournament_edition":
            checkSourced(v, where);
            if (v.has("opens") && v.has("closes") && v.getString("closes", "").compareTo(v.getString("opens", "")) < 0) {
                report.error(where, "`closes` is before `opens`");
            }
            checkSlots(v.get("qualifying"), where + ".qualifying");
            boolean drawn = false;
            Set<String> teams = new HashSet<>();
            for (JsonValue g = v.get("finals") == null ? null : v.get("finals").child; g != null; g = g.next) {
                for (JsonValue t = g.get("teams") == null ? null : g.get("teams").child; t != null; t = t.next) {
                    drawn = true;
                    if (!teams.add(t.asString())) {
                        report.error(where + ".finals", "`" + t.asString() + "` is drawn twice");
                    }
                }
            }
            boolean slotsSeeded = v.has("qualifying") && v.get("qualifying").size > 0 && v.getBoolean("seeded", false);
            if (!drawn && !slotsSeeded) {
                report.error(where, "give the draw (`finals` groups) or `qualifying` slots with `seeded`: true");
            }
            if (v.has("seed") && !v.getBoolean("seeded", false)) {
                report.error(where + ".seed", "a seed needs `seeded`: true");
            }
            return;
        case "national_window":
            checkSourced(v, where);
            if (v.has("body") == v.has("confederation")) {
                report.error(where, "give `body` or `confederation` (a default window), one of them");
            }
            if (v.has("until") && v.getString("until", "").compareTo(v.getString("from", "")) <= 0) {
                report.error(where, "`until` is not after `from`");
            }
            if (v.has("months") == v.has("dates")) {
                report.error(where, "give `months` or `dates`, one of them");
            }
            for (JsonValue m = v.get("months") == null ? null : v.get("months").child; m != null; m = m.next) {
                if (m.asInt() < 1 || m.asInt() > 12) {
                    report.error(where + ".months", "month " + m.asInt() + " is not 1 to 12");
                }
            }
            for (JsonValue d = v.get("dates") == null ? null : v.get("dates").child; d != null; d = d.next) {
                if (!DATE_RE.matcher(d.asString()).matches()) {
                    report.error(where + ".dates", "`" + d.asString() + "` is not a date");
                }
            }
            if (v.getInt("assembleDays", 0) < 0 || v.getInt("releaseDays", 0) < 0) {
                report.error(where, "assembleDays and releaseDays are not negative");
            }
            if (v.has("maxMatches") && v.getInt("maxMatches", 0) < 1) {
                report.error(where + ".maxMatches", "one or more");
            }
            return;
        case "national_posts":
            checkSourced(v, where);
            if (v.has("until") && v.getString("until", "").compareTo(v.getString("from", "")) <= 0) {
                report.error(where, "`until` is not after `from`");
            }
            Set<String> roles = new HashSet<>();
            for (JsonValue p = v.get("posts") == null ? null : v.get("posts").child; p != null; p = p.next) {
                if (!roles.add(p.getString("id", ""))) {
                    report.error(where + ".posts", "`" + p.getString("id", "") + "` is listed twice");
                }
                if (p.has("count") && p.getInt("count", 0) < 1) {
                    report.error(where + ".posts", "count is one or more");
                }
                if (p.has("contractMonths") && p.getInt("contractMonths", 0) < 1) {
                    report.error(where + ".posts", "contractMonths is one or more");
                }
            }
            JsonValue budget = v.get("budget");
            if (budget != null) {
                if (budget.getDouble("perYear", 0) < 0) {
                    report.error(where + ".budget.perYear", "not negative");
                }
                for (JsonValue c = budget.get("covers") == null ? null : budget.get("covers").child; c != null;
                        c = c.next) {
                    if (!roles.contains(c.asString())) {
                        report.error(where + ".budget.covers", "`" + c.asString() + "` is not a post of this row");
                    }
                }
            }
            return;
        case "national_selection":
            checkSourced(v, where);
            if (v.has("quota") && v.get("quota").size != 4) {
                report.error(where + ".quota", "four numbers: goal, back, half, forward");
            }
            if (v.has("perClub") && v.getInt("perClub", 0) < 1) {
                report.error(where + ".perClub", "one or more");
            }
            Set<String> squadKinds = new HashSet<>();
            for (JsonValue q = v.get("squads") == null ? null : v.get("squads").child; q != null; q = q.next) {
                if (!squadKinds.add(q.getString("kind", ""))) {
                    report.error(where + ".squads", "`" + q.getString("kind", "") + "` is listed twice");
                }
                if (q.getInt("size", 11) < 11) {
                    report.error(where + ".squads", "a squad has eleven men or more");
                }
            }
            if (v.has("matchFee") && v.getDouble("matchFee", 0) < 0) {
                report.error(where + ".matchFee", "not negative");
            }
            if (v.has("matchFee") && !v.has("matchFeeCurrency")) {
                report.error(where, "`matchFee` needs `matchFeeCurrency`");
            }
            if (!SELECTION_MODES.contains(v.getString("mode", ""))) {
                report.error(where + ".mode", "must be one of " + String.join(", ", SELECTION_MODES));
            }
            if (v.has("until") && v.getString("until", "").compareTo(v.getString("from", "")) <= 0) {
                report.error(where, "`until` is not after `from`");
            }
            return;
        case "national_capped":
        case "national_lineup":
            checkSourced(v, where);
            return;
        case "national_side":
            checkSourced(v, where);
            if (v.has("tier") && (v.getInt("tier", 0) < 1 || v.getInt("tier", 0) > 4)) {
                report.error(where + ".tier", "must be 1 to 4");
            }
            if (v.has("strength") && (v.getDouble("strength", 0) < 0 || v.getDouble("strength", 0) > 1)) {
                report.error(where + ".strength", "must be from 0 to 1");
            }
            return;
        case "bank_rate":
            checkSourced(v, where);
            if (v.has("rate") && (v.getDouble("rate", 0) < 0 || v.getDouble("rate", 0) > 20)) {
                report.error(where, "a bank rate is from 0 to 20 per cent");
            }
            return;
        case "league_distribution":
            checkSourced(v, where);
            if (!"pools".equals(v.getString("kind", "")) && !"tv".equals(v.getString("kind", ""))) {
                report.error(where, "a league distribution's kind is `pools` or `tv`");
            }
            if (v.has("total") && v.getDouble("total", 0) <= 0) {
                report.error(where, "a league distribution's total is above zero");
            }
            return;
        case "admission_price":
            checkSourced(v, where);
            if (v.has("clubs") && v.get("clubs").size == 0) {
                report.error(where, "`clubs` is not empty when given");
            }
            if (v.has("until") && v.has("date") && v.getString("until").compareTo(v.getString("date")) < 0) {
                report.error(where, "`until` is before `date`");
            }
            if (v.has("price") && v.getDouble("price", 0) <= 0) {
                report.error(where, "`price` must be above 0");
            }
            return;
        case "gate_share":
            checkSourced(v, where);
            for (String k : new String[] { "visitorsShare", "levy", "cupVisitorsShare", "cupLevy" }) {
                if (v.has(k) && (v.getDouble(k, 0) < 0 || v.getDouble(k, 0) > 0.5)) {
                    report.error(where, "`" + k + "` is a share from 0 to 0.5");
                }
            }
            return;
        case "exchange_rate": {
            checkSourced(v, where);
            int given = 0;
            for (String k : new String[] { "perPivot", "inPivot" }) {
                if (v.has(k) && !v.get(k).isNull()) {
                    given++;
                    if (v.getDouble(k, 0) <= 0) {
                        report.error(where, "`" + k + "` must be above 0");
                    }
                }
            }
            if (given != 1) {
                report.error(where, "give exactly one of `perPivot` / `inPivot`");
            }
            if (v.has("pivot") && v.getString("pivot", "").equals(v.getString("currency", null))) {
                report.error(where, "a money is not quoted against itself");
            }
            // ECO-03: the gold premium (was finances/gold_premium.json) is quoted against the country's gold coin
            boolean premium = "gold-premium".equals(v.getString("market", null));
            if (premium != "gold-coin".equals(v.getString("pivot", null))) {
                report.error(where, "a `gold-premium` record is quoted against `gold-coin`, and only it");
            }
            if (premium && !v.has("perPivot")) {
                report.error(where, "a gold premium gives `perPivot` (paper units per gold unit)");
            }
            if (premium && v.has("perPivot") && (v.getDouble("perPivot", 0) < 1 || v.getDouble("perPivot", 0) > 10)) {
                report.error(where, "a gold premium is from 1 to 10 paper units per gold unit");
            }
            return;
        }
        case "price_index":
            checkSourced(v, where);
            if (v.has("index") && v.getDouble("index", 0) <= 0) {
                report.error(where, "`index` must be above 0");
            }
            return;
        case "transfer_market":
            checkSourced(v, where);
            checkTransferMarket(v, where);
            return;
        case "committee_rule":
        case "spirits_rule":
        case "discipline_rule":
        case "discipline_body":
        case "finance_rule":
        case "advice_rule":
            checkSourced(v, where);
            return;
        case "fan_rule":
            checkSourced(v, where);
            checkFanRule(v, where);
            return;
        case "detail_preset":
            checkSourced(v, where);
            checkDetailPreset(v, where);
            return;
        case "institution":
        case "match_official":
            checkLinkSources(v, where);
            return;
        case "official_season":
            checkLinkSources(v, where);
            checkOfficialSeason(v, where);
            return;
        case "club_link":
            checkLinkSources(v, where);
            checkClubLink(v, where);
            return;
        case "pool_region":
        case "upbringing":
        case "pool_person":
            checkSourced(v, where);
            checkPoolRecord(specName, v, where);
            return;
        case "rule":
        case "wage":
        case "origin":
        case "area":
        case "language_rate":
        case "newspaper":
        case "agent":
        case "press_paper":
        case "training_activity":
        case "training_intensity":
        case "training_plan":
        case "training_week":
        case "training_rule":
        case "training_template":
        case "delegation_rule":
        case "letter_help":
            checkSourced(v, where);
            break;
        case "origin_club":
        case "language":
            if (countSources(v) == 0) {
                report.error(where, "no source");
            }
            return;
        default:
            return;
        }
        String from = v.getString("from", null);
        String until = v.getString("until", null);
        if (from != null && until != null && dateKey(until) < dateKey(from)) {
            report.error(where, "`until` " + until + " is before `from` " + from);
        }
        if ("rule".equals(specName)) {
            for (String f : RULE_VALUES.getOrDefault(v.getString("rule", ""), new String[0])) {
                if (!v.has(f)) {
                    report.error(where, "a `" + v.getString("rule", "") + "` rule needs `" + f + "`");
                }
            }
            for (String f : new String[] { "days", "miles", "years", "pence" }) {
                JsonValue x = v.get(f);
                if (x != null && x.isNumber() && x.asDouble() <= 0) {
                    report.error(where + "." + f, "must be above 0");
                }
            }
        } else if ("wage".equals(specName)) {
            if ("example".equals(v.getString("type", null)) && !v.has("weeklyPence")) {
                report.error(where, "an `example` needs `weeklyPence`");
            }
            if ("cap".equals(v.getString("type", null))
                    && (!v.has("country") || !v.has("currency") || !v.has("maxMonthly"))) {
                report.error(where, "a `cap` needs `country`, `currency` and `maxMonthly`");
            }
            boolean ownMoney = v.has("currency") && !"gbp".equals(v.getString("currency", null));
            if ("band".equals(v.getString("type", null)) && ownMoney) {
                JsonValue lo = v.get("minWeekly");
                JsonValue hi = v.get("maxWeekly");
                if (lo == null || hi == null) {
                    report.error(where, "a `band` in another money needs `minWeekly` and `maxWeekly`");
                } else if (lo.isNumber() && hi.isNumber() && lo.asDouble() > hi.asDouble()) {
                    report.error(where, "minWeekly " + lo.asDouble() + " is above maxWeekly " + hi.asDouble());
                }
            } else if ("band".equals(v.getString("type", null))) {
                JsonValue lo = v.get("minWeeklyPence");
                JsonValue hi = v.get("maxWeeklyPence");
                if (lo == null || hi == null) {
                    report.error(where, "a `band` needs `minWeeklyPence` and `maxWeeklyPence`");
                } else if (lo.isNumber() && hi.isNumber() && lo.asLong() > hi.asLong()) {
                    report.error(where, "minWeeklyPence " + lo.asLong() + " is above maxWeeklyPence " + hi.asLong());
                }
            }
            for (String f : new String[] { "weeklyPence", "summerWeeklyPence", "minWeeklyPence", "maxWeeklyPence",
                    "minWeekly", "maxWeekly", "maxMonthly" }) {
                JsonValue x = v.get(f);
                if (x != null && x.isNumber() && x.asDouble() < 0) {
                    report.error(where + "." + f, "must not be negative");
                }
            }
        } else if ("origin".equals(specName)) {
            JsonValue n = v.get("nudges");
            for (JsonValue x = n == null || !n.isObject() ? null : n.child; x != null; x = x.next) {
                if (x.isNumber() && (x.asDouble() != Math.rint(x.asDouble()) || Math.abs(x.asDouble()) > NUDGE_MAX)) {
                    report.error(where + ".nudges." + x.name,
                            "a nudge is a whole number from -" + NUDGE_MAX + " to " + NUDGE_MAX);
                }
            }
            JsonValue ls = v.get("literacyShift");
            if (ls != null && ls.isNumber() && Math.abs(ls.asLong()) > LITERACY_SHIFT_MAX) {
                report.error(where + ".literacyShift", "from -" + LITERACY_SHIFT_MAX + " to " + LITERACY_SHIFT_MAX);
            }
        } else if ("area".equals(specName)) {
            JsonValue w = v.get("weight");
            if (w != null && w.isNumber() && (w.asDouble() <= 0 || w.asDouble() > 1)) {
                report.error(where + ".weight", "expected a share above 0 and at most 1");
            }
        } else if ("language_rate".equals(specName)) {
            checkRateRow(v, where);
        }
    }

    private void checkRateRow(JsonValue v, String where) {
        JsonValue lo = v.get("bornFrom");
        JsonValue hi = v.get("bornUntil");
        if (lo != null && hi != null && lo.isLong() && hi.isLong() && lo.asLong() > hi.asLong()) {
            report.error(where, "bornFrom " + lo.asLong() + " is after bornUntil " + hi.asLong());
        }
        if (v.has("area") && v.has("countries")) {
            report.error(where, "a row has an `area` or `countries`, not both");
        }
        boolean any = false;
        for (String f : RATE_FIELDS) {
            any |= v.has(f);
        }
        if (!any) {
            report.error(where, "no rate (one of " + String.join(", ", RATE_FIELDS) + ")");
        }
        JsonValue speaks = v.get("speaks");
        JsonValue only = v.get("only");
        for (JsonValue t : new JsonValue[] { speaks, only }) {
            if (t != null && t.isObject() && t.has("english")) {
                report.error(where + "." + t.name, "English is the default language: list only the others");
            }
        }
        if (sum(speaks) > 1 + 1e-9) {
            report.error(where + ".speaks", "the shares add up to more than 1 (one home language besides English)");
        }
        if (sum(v.get("parentsBorn")) > 1 + 1e-9) {
            report.error(where + ".parentsBorn", "the shares add up to more than 1");
        }
        for (JsonValue x = only == null || !only.isObject() ? null : only.child; x != null; x = x.next) {
            JsonValue s = speaks == null || !speaks.isObject() ? null : speaks.get(x.name);
            if (s == null) {
                report.error(where + ".only." + x.name, "a language in `only` must be in `speaks`");
            } else if (x.isNumber() && s.isNumber() && x.asDouble() > s.asDouble()) {
                report.error(where + ".only." + x.name, x.asDouble() + " speak only it but " + s.asDouble() + " speak it");
            }
        }
        for (String f : new String[] { "signsMen", "signsWomen" }) {
            JsonValue x = v.get(f);
            if (x != null && x.isNumber() && (x.asDouble() < 0 || x.asDouble() > 1)) {
                report.error(where + "." + f, "expected a share between 0 and 1");
            }
        }
        JsonValue rw = v.get("readWriteIfSigns");
        if (rw != null && rw.isArray()) {
            boolean ok = rw.size == READ_WRITE_LEVELS;
            double total = 0;
            for (JsonValue x = rw.child; x != null; x = x.next) {
                ok &= x.isNumber() && x.asDouble() >= 0;
                total += x.isNumber() ? x.asDouble() : 0;
            }
            if (!ok || Math.abs(total - 1) > 0.001) {
                report.error(where + ".readWriteIfSigns", "expected " + READ_WRITE_LEVELS
                        + " shares (signs his name, reads slowly, reads well, writes well) adding up to 1");
            }
        }
    }

    /**
     * R-11a checks across records (same as validate.py): the area weights of a country add up to 1; for one target
     * (area, country, or the default) and rate field the birth-year bands never overlap; a default row with
     * {@code signsMen} exists.
     */
    private void checkLanguageTables() {
        Map<String, Double> weights = new LinkedHashMap<>();
        for (DataRecord a : all(AREA)) {
            weights.merge(a.ref("country"), a.json.getDouble("weight", 0), Double::sum);
        }
        for (Map.Entry<String, Double> e : weights.entrySet()) {
            if (Math.abs(e.getValue() - 1) > 0.005) {
                report.error("areas.json", "the area weights of `" + e.getKey() + "` add up to "
                        + String.format(java.util.Locale.ROOT, "%.3f", e.getValue()) + ", not 1");
            }
        }
        List<DataRecord> rows = records("language_rate", null);
        Map<String, List<DataRecord>> spans = new HashMap<>();
        boolean hasDefault = false;
        for (DataRecord r : rows) {
            List<String> targets = new ArrayList<>();
            if (r.ref("area") != null) {
                targets.add("area " + r.ref("area"));
            } else if (r.has("countries")) {
                for (String c : r.refs("countries")) {
                    targets.add("country " + c);
                }
            } else {
                targets.add("default");
                hasDefault |= r.has("signsMen");
            }
            int lo = r.integer("bornFrom");
            int hi = r.integer("bornUntil");
            for (String t : targets) {
                for (String f : RATE_FIELDS) {
                    if (!r.has(f)) {
                        continue;
                    }
                    List<DataRecord> seen = spans.computeIfAbsent(t + "|" + f, k -> new ArrayList<>());
                    for (DataRecord o : seen) {
                        if (lo <= o.integer("bornUntil") && o.integer("bornFrom") <= hi) {
                            report.error(r.where, "`" + f + "` for " + t + " overlaps " + o.where + " (born "
                                    + o.integer("bornFrom") + "-" + o.integer("bornUntil") + ")");
                        }
                    }
                    seen.add(r);
                }
            }
        }
        if (!rows.isEmpty() && !hasDefault) {
            report.error("language_rates.json",
                    "no default row (no area, no countries) with `signsMen`: a man born abroad has no rate");
        }
    }

    /** @return a share table of a record ({@code speaks}, {@code parentsBorn}...) by canonical id; bad keys left out */
    public Map<String, Double> shares(DataRecord r, String field, String kind) {
        Map<String, Double> out = new LinkedHashMap<>();
        JsonValue t = r == null ? null : r.json.get(field);
        for (JsonValue x = t == null || !t.isObject() ? null : t.child; x != null; x = x.next) {
            String id = resolve(kind, x.name);
            if (id != null && x.isNumber()) {
                out.put(id, x.asDouble());
            }
        }
        return out;
    }

    /** G-02: 0 <= minDays <= maxDays; chances and strengthWhileHurt in 0..1 (each kind once: validate.py). */
    /** G-10: legend-damping and jitter are shares 0..1, the band positive (the cross-rule checks are validate.py's). */
    /** DATA-INST: no source, no record (D14), whatever the confidence. */
    private void checkLinkSources(JsonValue v, String where) {
        if (countSources(v) == 0) {
            report.error(where + ".sources", "empty (every institution and link needs a source)");
        }
    }

    /** REF-02, same checks as validate.py check_official_season: the season is `yyyy-yy` and each match date falls in it (1 Jul to 30 Jun). */
    private void checkOfficialSeason(JsonValue v, String where) {
        String season = v.getString("season", null);
        if (season == null) {
            return;
        }
        if (!OFFICIAL_SEASON_RE.matcher(season).matches()
                || Integer.parseInt(season.substring(5)) != (Integer.parseInt(season.substring(0, 4)) + 1) % 100) {
            report.error(where + ".season", "`" + season + "` is not a season like 1888-89");
            return;
        }
        int start = Integer.parseInt(season.substring(0, 4));
        int i = 0;
        for (JsonValue m = v.get("matches") != null ? v.get("matches").child : null; m != null; m = m.next, i++) {
            String date = m.getString("date", "");
            if (date.length() == 10 && LINK_DATE_RE.matcher(date).matches()) {
                int year = Integer.parseInt(date.substring(0, 4));
                int month = Integer.parseInt(date.substring(5, 7));
                if ((month >= 7 ? year : year - 1) != start) {
                    report.error(where + ".matches[" + i + "].date", date + " is outside the season " + season);
                }
            }
        }
    }

    /** DATA-INST, same checks as validate.py check_club_link: exactly one of institution | person, dates, strength. */
    private void checkClubLink(JsonValue v, String where) {
        int held = (v.get("institution") != null && !v.get("institution").isNull() ? 1 : 0)
                + (v.get("person") != null && !v.get("person").isNull() ? 1 : 0);
        if (held != 1) {
            report.error(where, "a club link needs exactly one of `institution` / `person`");
        }
        for (String k : new String[] { "from", "until" }) {
            JsonValue x = v.get(k);
            if (x != null && x.isString() && !LINK_DATE_RE.matcher(x.asString()).matches()) {
                report.error(where + "." + k, "`" + x.asString() + "` is not a year (1878) or a date (1878-05-01)");
            }
        }
        JsonValue a = v.get("from");
        JsonValue b = v.get("until");
        if (a != null && b != null && a.isString() && b.isString()
                && LINK_DATE_RE.matcher(a.asString()).matches() && LINK_DATE_RE.matcher(b.asString()).matches()
                && b.asString().substring(0, 4).compareTo(a.asString().substring(0, 4)) < 0) {
            report.error(where, "`until` " + b.asString() + " is before `from` " + a.asString());
        }
        JsonValue s = v.get("strength");
        if (s != null && s.isLong() && (s.asLong() < 0 || s.asLong() > 3)) {
            report.error(where + ".strength", s.asLong() + " is outside 0-3");
        }
    }

    /**
     * LD-01, same as validate.py check_detail_presets (the one-default check across records stays in validate.py
     * and DetailPresets): playable needs Quick or Full; every tier T1-T4 has a rule; a scope + levels pair and a
     * country + level pair once each.
     */
    private void checkDetailPreset(JsonValue v, String where) {
        Set<String> tiers = new TreeSet<>(Arrays.asList("T1", "T2", "T3", "T4"));
        Set<String> seen = new HashSet<>();
        JsonValue rules = v.get("rules");
        int i = 0;
        for (JsonValue r = rules == null || !rules.isArray() ? null : rules.child; r != null; r = r.next, i++) {
            checkDetailPlayable(r, where + ".rules[" + i + "]");
            String key = r.getString("scope", "") + "/" + r.getString("levels", "");
            if (!seen.add(key)) {
                report.error(where + ".rules[" + i + "]", "`" + key + "` is set twice");
            }
            tiers.remove(r.getString("scope", ""));
        }
        if (!tiers.isEmpty()) {
            report.error(where + ".rules", "no rule for " + String.join(", ", tiers));
        }
        seen.clear();
        JsonValue countries = v.get("countries");
        i = 0;
        for (JsonValue c = countries == null || !countries.isArray() ? null : countries.child; c != null; c = c.next, i++) {
            checkDetailPlayable(c, where + ".countries[" + i + "]");
            String key = c.getString("country", "") + "/" + (c.has("level") ? c.get("level").toString() : "all");
            if (!seen.add(key)) {
                report.error(where + ".countries[" + i + "]", "`" + key + "` is set twice");
            }
        }
    }

    private void checkDetailPlayable(JsonValue r, String where) {
        com.rndmodgames.futtoboru.system.newgame.Detail d = com.rndmodgames.futtoboru.system.newgame.Detail
                .parse(r.getString("detail", null));
        JsonValue p = r.get("playable");
        if (d != null && p != null && p.isBoolean() && p.asBoolean() && !d.canBePlayable()) {
            report.error(where, "playable needs `quick` or `full`, not `" + d.id() + "`");
        }
    }

    private void checkFanRule(JsonValue v, String where) {
        String rule = v.getString("rule", "");
        JsonValue x = v.get("value");
        if (x == null || !x.isNumber()) {
            return;
        }
        if (("legend-damping".equals(rule) || "jitter".equals(rule)) && (x.asDouble() < 0 || x.asDouble() > 1)) {
            report.error(where + ".value", "must be from 0 to 1");
        }
        if ("band".equals(rule) && x.asDouble() <= 0) {
            report.error(where + ".value", "must be positive");
        }
    }

    /**
     * TRF-02, same per-record checks as validate.py check_transfer_markets (the cross-record ones stay there): a
     * positive fee scale; years with RESIDENCY and a quota with QUOTA only; a strictly amateur body holds no one; a
     * pointer needs the competition it is read for; a deadline is MM-DD.
     */
    private void checkTransferMarket(JsonValue v, String where) {
        if (v.has("feeWeeks") && v.get("feeWeeks").isNumber() && v.getDouble("feeWeeks") <= 0) {
            report.error(where + ".feeWeeks", "must be positive");
        }
        if (v.has("feeSpan") && v.get("feeSpan").isNumber() && v.getDouble("feeSpan") < 0) {
            report.error(where + ".feeSpan", "must not be negative");
        }
        String imp = v.getString("foreignImport", "");
        if ("RESIDENCY".equals(imp) != v.has("foreignYears")) {
            report.error(where + ".foreignYears", "is given with RESIDENCY, and only then");
        }
        if ("QUOTA".equals(imp) != v.has("foreignQuota")) {
            report.error(where + ".foreignQuota", "is given with QUOTA, and only then");
        }
        if ("STRICT".equals(v.getString("amateur", "")) && !"FREE".equals(v.getString("system", ""))) {
            report.error(where + ".system", "a strictly amateur body holds no one: FREE");
        }
        boolean pointer = v.has("retainParam") || v.has("feeCapParam") || v.has("wageCapParam");
        if (pointer && !v.has("eraCompetition")) {
            report.error(where + ".eraCompetition", "an era parameter pointer needs the competition it is read for");
        }
        if (v.has("contractYears") && v.get("contractYears").isLong()
                && (v.getLong("contractYears") < 1 || v.getLong("contractYears") > 5)) {
            report.error(where + ".contractYears", "must be from 1 to 5"); // TRF-04
        }
        // TRF-08: the signing-on limit in pounds (0 = no limit) and the man's share of a fee (0-1)
        if (v.has("signingOnMax") && v.get("signingOnMax").isNumber() && v.getDouble("signingOnMax") < 0) {
            report.error(where + ".signingOnMax", "must not be negative");
        }
        if (v.has("playerShare") && v.get("playerShare").isNumber()
                && (v.getDouble("playerShare") < 0 || v.getDouble("playerShare") > 1)) {
            report.error(where + ".playerShare", "must be from 0 to 1");
        }
        if ("AGE".equals(v.getString("exitAllowed", "")) != v.has("exitAge")) {
            report.error(where + ".exitAge", "is given with AGE, and only then"); // TRF-10
        }
        if (v.has("defectorBarMonths") && v.get("defectorBarMonths").isLong() && (v.getLong("defectorBarMonths") < 1
                || "OPEN".equals(v.getString("exitAllowed", "OPEN")))) { // TRF-15
            report.error(where + ".defectorBarMonths", "must be at least 1, and only where exits are barred (NONE or AGE)");
        }
        String deadline = v.getString("deadline", null);
        if (deadline != null && !deadline.matches("\\d\\d-\\d\\d")) {
            report.error(where + ".deadline", "must be MM-DD");
        }
        // ARGD-07: the libre day MM-DD, a non-negative compensation, loan limits, who pays the share
        String libre = v.getString("libreBy", null);
        if (libre != null && !libre.matches("\\d\\d-\\d\\d")) {
            report.error(where + ".libreBy", "must be MM-DD");
        }
        if (v.has("libreCompensation") && v.get("libreCompensation").isNumber()
                && v.getDouble("libreCompensation") < 0) {
            report.error(where + ".libreCompensation", "must not be negative");
        }
        if (v.has("loanMaxMonths") && v.get("loanMaxMonths").isLong() && v.getLong("loanMaxMonths") < 1) {
            report.error(where + ".loanMaxMonths", "must be at least 1");
        }
        if (v.has("loansPerSeason") && v.get("loansPerSeason").isLong() && v.getLong("loansPerSeason") < 0) {
            report.error(where + ".loansPerSeason", "must not be negative");
        }
        String paidBy = v.getString("playerSharePaidBy", null);
        if (paidBy != null && !"BUYER".equals(paidBy) && !"SELLER".equals(paidBy)) {
            report.error(where + ".playerSharePaidBy", "must be BUYER or SELLER");
        }
    }

    /** R-03, same checks as validate.py check_pools (the cross-record ones stay in validate.py). */
    private void checkPoolRecord(String specName, JsonValue v, String where) {
        if ("pool_region".equals(specName)) {
            if (v.has("size") && v.get("size").isLong() && v.getLong("size") < 1) {
                report.error(where + ".size", "must be at least 1");
            }
            if (v.has("monthly") && v.get("monthly").isLong() && v.getLong("monthly") < 0) {
                report.error(where + ".monthly", "must not be negative");
            }
            if (v.has("foreignBorn") && sum(v.get("foreignBorn")) >= 1) {
                report.error(where + ".foreignBorn", "the shares must add up to less than 1");
            }
            if (v.has("communities") && sum(v.get("communities")) >= 1) { // ENG65-POOLS
                report.error(where + ".communities", "the shares must add up to less than 1");
            }
        } else if ("upbringing".equals(specName)) {
            JsonValue c = v.get("chance");
            if (c != null && c.isNumber() && (c.asDouble() < 0 || c.asDouble() > 1)) {
                report.error(where + ".chance", "must be from 0 to 1");
            }
            JsonValue t = v.get("tendencies");
            for (JsonValue x = t == null || !t.isObject() ? null : t.child; x != null; x = x.next) {
                if (x.isNumber() && (x.asDouble() != Math.rint(x.asDouble()) || Math.abs(x.asDouble()) > NUDGE_MAX)) {
                    report.error(where + ".tendencies." + x.name,
                            "a tendency is a whole number from -" + NUDGE_MAX + " to " + NUDGE_MAX);
                }
            }
        } else {
            JsonValue from = v.get("from");
            JsonValue until = v.get("until");
            if (from != null && until != null && from.isLong() && until.isLong() && until.asLong() < from.asLong()) {
                report.error(where, "`until` " + until.asLong() + " is before `from` " + from.asLong());
            }
        }
    }

    private void checkInjury(JsonValue v, String where) {
        int lo = v.getInt("minDays", 0);
        int hi = v.getInt("maxDays", 0);
        if (lo < 0) {
            report.error(where + ".minDays", "must not be negative");
        }
        if (lo > hi) {
            report.error(where, "minDays " + lo + " is above maxDays " + hi);
        }
        for (String f : new String[] { "chancePerMatch", "returnChance", "strengthWhileHurt" }) {
            JsonValue x = v.get(f);
            if (x != null && x.isNumber() && (x.asDouble() < 0 || x.asDouble() > 1)) {
                report.error(where + "." + f, "must be from 0 to 1");
            }
        }
    }

    /** FLU-01 (same as validate.py check_influenza): weeks >= 1, share 0..1, 1 <= minDays <= maxDays, a region once. */
    private void checkInfluenza(JsonValue v, String where) {
        if (v.getInt("weeks", 1) < 1) {
            report.error(where + ".weeks", "must be at least 1");
        }
        JsonValue share = v.get("share");
        if (share != null && share.isNumber() && (share.asDouble() < 0 || share.asDouble() > 1)) {
            report.error(where + ".share", "must be from 0 to 1");
        }
        int lo = v.getInt("minDays", 1);
        int hi = v.getInt("maxDays", lo);
        if (lo < 1) {
            report.error(where + ".minDays", "must be at least 1");
        }
        if (lo > hi) {
            report.error(where, "minDays " + lo + " is above maxDays " + hi);
        }
        Set<String> regions = new HashSet<>();
        JsonValue arrivals = v.get("arrivals");
        for (JsonValue a = arrivals != null ? arrivals.child : null; a != null; a = a.next) {
            String region = a.isObject() ? a.getString("region", null) : null;
            if (region != null && !regions.add(region)) {
                report.error(where + ".arrivals", "region `" + region + "` arrives twice");
            }
        }
    }

    /** FIX-TREAT65: the option is a known one, `to` not before `from`, fees and risks in range (same as validate.py). */
    private void checkTreatmentOption(JsonValue v, String where) {
        String option = v.getString("option", "");
        if (!java.util.Set.of("REST", "DOCTOR", "PLAY", "CORTISONE", "OPERATION").contains(option)) {
            report.error(where, "option `" + option + "` is not a treatment");
        }
        String from = v.getString("from", "");
        String to = v.getString("to", "");
        if (!to.isEmpty() && to.compareTo(from) < 0) {
            report.error(where, "`to` is before `from`");
        }
        for (String f : new String[] { "riskKnock", "riskPassenger", "riskCarriedOff", "wrongChance" }) {
            if (v.has(f) && (v.getDouble(f, 0) < 0 || v.getDouble(f, 0) > 1)) {
                report.error(where + "." + f, "must be from 0 to 1");
            }
        }
        for (String f : new String[] { "feeKnock", "feePassenger", "feeCarriedOff", "minBaseDays" }) {
            if (v.has(f) && v.getInt(f, 0) < 0) {
                report.error(where + "." + f, "must not be negative");
            }
        }
    }

    private void checkSourced(JsonValue v, String where) {
        if (countSources(v) == 0 && !UNSOURCED_OK.contains(v.getString("confidence", ""))) {
            report.error(where, "no source (only an `estimate` or `placeholder` may have none)");
        }
    }

    private static int countSources(JsonValue v) {
        JsonValue s = v.get("sources");
        int n = 0;
        for (JsonValue x = s == null || !s.isArray() ? null : s.child; x != null; x = x.next) {
            if (x.isString() && !x.asString().trim().isEmpty()) {
                n++;
            }
        }
        return n;
    }

    private static double sum(JsonValue t) {
        double total = 0;
        for (JsonValue x = t == null || !t.isObject() ? null : t.child; x != null; x = x.next) {
            total += x.isNumber() ? x.asDouble() : 0;
        }
        return total;
    }

    /** yyyy / yyyy-mm / yyyy-mm-dd as yyyymmdd (a missing month or day counts as 0), to compare dates. */
    static int dateKey(String d) {
        if (d == null || !DATE_RE.matcher(d).matches()) {
            return 0;
        }
        String[] p = d.split("-");
        int y = Integer.parseInt(p[0]);
        int m = p.length > 1 ? Integer.parseInt(p[1]) : 0;
        int day = p.length > 2 ? Integer.parseInt(p[2]) : 0;
        return y * 10000 + m * 100 + day;
    }

    private void expect(boolean ok, JsonValue v, String where, String expected) {
        if (!ok) {
            String got = v.toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json);
            report.error(where, "expected " + expected + ", got " + (got.length() > 60 ? got.substring(0, 60) : got));
        }
    }

    private static boolean isListOfStrings(JsonValue v) {
        if (!v.isArray()) {
            return false;
        }
        for (JsonValue x = v.child; x != null; x = x.next) {
            if (!x.isString()) {
                return false;
            }
        }
        return true;
    }

    /** An old id must be gone, its target must exist; a bad alias is reported and ignored. */
    private void checkAliases() {
        for (String kind : KINDS) {
            Map<String, String> table = aliases.get(kind);
            for (String old : new ArrayList<>(table.keySet())) {
                if (ids.get(kind).containsKey(old)) {
                    report.error("aliases.json", kind + " alias `" + old + "` is still a live id");
                    table.remove(old);
                }
            }
            for (Map.Entry<String, String> a : new ArrayList<>(table.entrySet())) {
                if (resolve(kind, a.getValue()) == null) {
                    report.error("aliases.json", kind + " alias `" + a.getKey() + "` -> `" + a.getValue()
                            + "`: target does not exist");
                    table.remove(a.getKey());
                }
            }
        }
    }

    /**
     * Resolves every reference after aliases. A record whose single reference doesn't resolve is skipped; an entry
     * of a list that doesn't resolve is left out of the list. Skipping a record can break others, so this repeats
     * until nothing changes.
     */
    private void resolveReferences() {
        boolean changed = true;
        while (changed) {
            changed = false;
            for (DataRecord r : loaded) {
                if (!r.live) {
                    continue;
                }
                if (r.parent != null && !r.parent.live) {
                    kill(r);
                    changed = true;
                    continue;
                }
                for (DataRecord.Ref ref : r.refs) {
                    if (ref.dropped) {
                        continue;
                    }
                    // CONT-05: a qualification record's competition may be a continental one (continental/<id>.json)
                    boolean continentalId = COMPETITION.equals(ref.kind) && continental.get(ref.id) != null;
                    if (!continentalId && resolve(ref.kind, ref.id) == null) {
                        if (ref.soft) { // FOUND-DIV3: left out of the list, as validate.py warns
                            report.warn(ref.where, ref.kind + " `" + ref.id + "` is in no loaded pack");
                            ref.dropped = true;
                            continue;
                        }
                        report.error(ref.where, "unknown " + ref.kind + " `" + ref.id + "`");
                        ref.dropped = true;
                        if (ref.index < 0) {
                            kill(r);
                            changed = true;
                            break;
                        }
                    }
                }
            }
        }
        for (DataRecord r : loaded) {
            if (!r.live) {
                continue;
            }
            for (DataRecord.Ref ref : r.refs) {
                if (ref.dropped) {
                    continue;
                }
                String canonical = resolve(ref.kind, ref.id);
                if (ref.index < 0) {
                    r.resolvedRef.put(ref.field, canonical);
                } else {
                    r.resolvedRefs.computeIfAbsent(ref.field, k -> new ArrayList<>()).add(canonical);
                }
            }
        }
    }

    private void kill(DataRecord r) {
        r.live = false;
        if (r.kind != null && r.id() != null) {
            ids.get(r.kind).remove(r.id().toLowerCase(), r);
        }
        for (DataRecord c : r.children) {
            kill(c);
        }
    }

    /** Warnings for the human review (same as validate.py). */
    private void warnings() {
        for (DataRecord p : all(PERSON)) {
            if ("".equals(p.str("firstName"))) {
                report.warn("person `" + p.id() + "`", "no first name");
            }
        }
        Map<String, List<DataRecord>> squadsBySeason = new LinkedHashMap<>();
        for (DataRecord sq : records("squad", null)) {
            squadsBySeason.computeIfAbsent(sq.season, k -> new ArrayList<>()).add(sq);
        }
        int placeholders = 0;
        for (DataRecord p : all(PERSON)) {
            if ("placeholder".equals(p.str("confidence"))) {
                placeholders++;
            }
        }
        for (Map.Entry<String, List<DataRecord>> e : squadsBySeason.entrySet()) {
            String sid = e.getKey();
            Integer year = sid.length() >= 4 && sid.substring(0, 4).chars().allMatch(Character::isDigit)
                    ? Integer.valueOf(sid.substring(0, 4)) : null;
            Map<String, List<String>> seen = new LinkedHashMap<>();
            for (DataRecord sq : e.getValue()) {
                List<String> players = sq.refs("players");
                if (players.size() < 11) {
                    report.warn("season " + sid + " `" + sq.ref("club") + "`",
                            "only " + players.size() + " players (an XI needs 11)");
                }
                for (String pid : players) {
                    seen.computeIfAbsent(pid, k -> new ArrayList<>()).add(sq.ref("club"));
                    DataRecord person = get(PERSON, pid);
                    String born = person == null ? "" : person.str("born", "");
                    if (year != null && born.length() >= 4) {
                        int age = year - Integer.parseInt(born.substring(0, 4));
                        if (age < 15 || age > 45) {
                            report.warn("season " + sid + " `" + pid + "`", "age " + age + " at the season start");
                        }
                    }
                }
            }
            for (Map.Entry<String, List<String>> s : seen.entrySet()) {
                if (s.getValue().size() > 1) {
                    report.warn("season " + sid + " `" + s.getKey() + "`",
                            "in " + s.getValue().size() + " squads: " + String.join(", ", s.getValue()));
                }
            }
            if (placeholders > 0) {
                report.warn("season " + sid, placeholders + " people are placeholders");
            }
        }
    }

    // ---------------------------------------------------------------------------------------------- ids.json

    /** One pack's {@code ids.json}: its number range, the next free number and kind -> lower data id -> number. */
    static final class Registry {
        final String where;
        /** IDS-BLOCK2: the pack's number ranges [first, last], in hand-out order (the last one holds `next`) */
        final List<long[]> ranges = new ArrayList<>(List.of(new long[] { IdAllocator.DATA_START, IdAllocator.REGISTRY_MAX }));
        long next = Long.MAX_VALUE;
        final Map<String, Map<String, Long>> ids = new LinkedHashMap<>();
        /** PACK-89: kind -> lower data id -> {number, from pack} of the records moved in from a season pack */
        final Map<String, Map<String, Moved>> moved = new LinkedHashMap<>();

        Registry(String where) {
            this.where = where;
        }

        boolean inRange(long n) {
            for (long[] r : ranges) {
                if (r[0] <= n && n <= r[1]) {
                    return true;
                }
            }
            return false;
        }

        boolean inLastRange(long n) {
            long[] r = ranges.get(ranges.size() - 1);
            return r[0] <= n && n <= r[1];
        }

        String rangesText() {
            StringBuilder sb = new StringBuilder();
            for (long[] r : ranges) {
                sb.append(sb.length() == 0 ? "" : ", ").append('[').append(r[0]).append(", ").append(r[1]).append(']');
            }
            return sb.toString();
        }
    }

    /** PACK-89: a record moved into a pack keeps the number the {@code from} pack registered for it. */
    record Moved(long number, String from) {
    }

    /** PACK-89: reads {@code moved} (kind -> data id -> {number, from}); numbers outside the pack's range are allowed. */
    private void readMoved(JsonValue data, String where, Registry reg) {
        JsonValue moved = data.get("moved");
        if (moved == null) {
            return;
        }
        if (!moved.isObject()) {
            report.error(where, "`moved` must be an object of kind -> {data id: {number, from}}");
            return;
        }
        for (JsonValue kind = moved.child; kind != null; kind = kind.next) {
            if (!ids.containsKey(kind.name) || !kind.isObject()) {
                report.error(where + ".moved", "unknown kind `" + kind.name + "` or not an object");
                continue;
            }
            Map<String, Moved> table = reg.moved.computeIfAbsent(kind.name, k -> new LinkedHashMap<>());
            for (JsonValue e = kind.child; e != null; e = e.next) {
                JsonValue n = e.isObject() ? e.get("number") : null;
                JsonValue from = e.isObject() ? e.get("from") : null;
                if (n == null || !n.isLong() || from == null || !from.isString()) {
                    report.error(where + ".moved." + kind.name + "." + e.name, "expected {\"number\": n, \"from\": pack}");
                    continue;
                }
                table.put(e.name.toLowerCase(), new Moved(n.asLong(), from.asString()));
            }
        }
    }

    private void readRegistry(JsonValue data, String where, String pack) {
        Registry reg = new Registry(where);
        registries.put(pack, reg);
        if (!data.isObject()) {
            report.error(where, "expected an object with range, next, ids, retired");
            return;
        }
        List<long[]> parsed = parseRanges(data.get("range"));
        if (parsed != null) {
            reg.ranges.clear();
            reg.ranges.addAll(parsed);
            for (long[] r : parsed) {
                String band = IdAllocator.bandProblem(pack, r[0], r[1]);
                if (band != null) {
                    report.error(where, band);
                }
            }
        } else {
            report.error(where, "`range` must be [first, last] (or a list of them) with 1 <= first <= last <= "
                    + IdAllocator.REGISTRY_MAX);
        }
        JsonValue next = data.get("next");
        if (next != null && next.isLong()) {
            reg.next = next.asLong();
        } else {
            report.error(where, "`next` must be a whole number");
        }
        readMoved(data, where, reg);
        JsonValue kinds = data.get("ids");
        if (kinds == null || !kinds.isObject()) {
            report.error(where, "`ids` must be an object of kind -> {data id: number}");
            return;
        }
        for (JsonValue kind = kinds.child; kind != null; kind = kind.next) {
            if (!ids.containsKey(kind.name) || !kind.isObject()) {
                report.error(where, "unknown kind `" + kind.name + "` or not an object");
                continue;
            }
            Map<String, Long> table = reg.ids.computeIfAbsent(kind.name, k -> new LinkedHashMap<>());
            for (JsonValue e = kind.child; e != null; e = e.next) {
                String at = where + ".ids." + kind.name + "." + e.name;
                if (!e.isLong()) {
                    report.error(at, "expected a whole number");
                    continue;
                }
                long n = e.asLong();
                if (!reg.inRange(n) || (reg.inLastRange(n) && n >= reg.next)) {
                    report.error(at, "number " + n + " is outside the pack's ranges " + reg.rangesText()
                            + " or not below `next` (" + reg.next + ")");
                    continue;
                }
                table.put(e.name.toLowerCase(), n);
            }
        }
    }

    /**
     * Runtime ids: every live record with a data id gets its registry number (its own entry, else the lowest number
     * of the old ids that alias to it); a record without one gets a temporary number from
     * {@link IdAllocator#DERIVED_START} (warned). Then the allocator for objects built at load continues that range.
     */
    private void assignRuntimeIds() {
        // kind -> lower id -> number of every entry; a number used twice is an error and only its first entry counts
        Map<String, Map<String, Long>> entries = new HashMap<>();
        Map<Long, String> byNumber = new HashMap<>();
        for (Map.Entry<String, Registry> pr : registries.entrySet()) {
            Registry reg = pr.getValue();
            for (Map.Entry<String, Map<String, Long>> k : reg.ids.entrySet()) {
                for (Map.Entry<String, Long> e : k.getValue().entrySet()) {
                    String label = pr.getKey() + " " + k.getKey() + " `" + e.getKey() + "`";
                    String prev = byNumber.putIfAbsent(e.getValue(), label);
                    if (prev != null) {
                        report.error(reg.where, "number " + e.getValue() + " is used twice (" + prev + " and " + label + ")");
                        continue;
                    }
                    if (entries.computeIfAbsent(k.getKey(), x -> new HashMap<>()).putIfAbsent(e.getKey(), e.getValue()) != null) {
                        report.error(reg.where, k.getKey() + " `" + e.getKey() + "` has two entries");
                    }
                }
            }
        }
        // PACK-89: a record moved in from a season pack keeps that pack's number. With the pack loaded its own entry
        // must be there with the same number (one registration); without it the moved entry numbers the record.
        for (Map.Entry<String, Registry> pr : registries.entrySet()) {
            Registry reg = pr.getValue();
            for (Map.Entry<String, Map<String, Moved>> k : reg.moved.entrySet()) {
                for (Map.Entry<String, Moved> e : k.getValue().entrySet()) {
                    Moved m = e.getValue();
                    String label = pr.getKey() + " moved " + k.getKey() + " `" + e.getKey() + "`";
                    if (reg.ids.getOrDefault(k.getKey(), Collections.emptyMap()).containsKey(e.getKey())) {
                        report.error(reg.where, k.getKey() + " `" + e.getKey() + "` is both in `ids` and in `moved`");
                        continue;
                    }
                    Registry from = registries.get(m.from());
                    if (from != null) {
                        Long had = from.ids.getOrDefault(k.getKey(), Collections.emptyMap()).get(e.getKey());
                        if (had == null || had != m.number()) {
                            report.error(reg.where, label + " has number " + m.number() + " but " + m.from()
                                    + "/ids.json has " + had);
                        }
                        continue;
                    }
                    String prev = byNumber.putIfAbsent(m.number(), label);
                    if (prev != null) {
                        report.error(reg.where, "number " + m.number() + " is used twice (" + prev + " and " + label + ")");
                        continue;
                    }
                    if (entries.computeIfAbsent(k.getKey(), x -> new HashMap<>()).putIfAbsent(e.getKey(), m.number()) != null) {
                        report.error(reg.where, k.getKey() + " `" + e.getKey() + "` has two entries");
                    }
                }
            }
        }
        // a renamed record inherits the number of its old id (the lowest one when several old ids point to it)
        Map<String, Map<String, Long>> inherited = new HashMap<>();
        for (Map.Entry<String, Map<String, Long>> k : entries.entrySet()) {
            for (Map.Entry<String, Long> e : k.getValue().entrySet()) {
                if (ids.get(k.getKey()).containsKey(e.getKey())) {
                    continue;
                }
                String target = resolve(k.getKey(), e.getKey());
                if (target != null) {
                    inherited.computeIfAbsent(k.getKey(), x -> new HashMap<>()).merge(target, e.getValue(), Math::min);
                }
            }
        }

        dataIds = new IdAllocator(IdAllocator.DERIVED_START);
        Set<String> warnedPacks = new HashSet<>();
        for (DataRecord r : loaded) {
            if (!r.live || r.kind == null || (r.parent != null && !r.parent.live)) {
                continue;
            }
            String low = r.id().toLowerCase();
            Long n = entries.getOrDefault(r.kind, Collections.emptyMap()).get(low);
            if (n == null) {
                n = inherited.getOrDefault(r.kind, Collections.emptyMap()).get(low);
            }
            if (n == null) {
                n = dataIds.nextId();
                if (!registries.containsKey(r.pack)) {
                    if (warnedPacks.add(r.pack)) {
                        report.warn(r.pack + "/ids.json", "missing: the runtime ids of this pack are temporary"
                                + " (run python tools/data/assign_ids.py)");
                    }
                } else {
                    report.warn(r.where, r.kind + " `" + r.id() + "` has no number in " + r.pack
                            + "/ids.json: temporary runtime id " + n + " (run python tools/data/assign_ids.py)");
                }
            }
            r.runtimeId = n;
            numbers.computeIfAbsent(r.kind, k -> new HashMap<>()).put(low, n);
        }
        // old (aliased) ids keep resolving to their record's number
        for (Map.Entry<String, Map<String, Long>> k : entries.entrySet()) {
            for (String old : k.getValue().keySet()) {
                String target = resolve(k.getKey(), old);
                Map<String, Long> table = numbers.get(k.getKey());
                if (target != null && table != null && table.containsKey(target)) {
                    table.putIfAbsent(old, table.get(target));
                }
            }
        }
    }

    // ---------------------------------------------------------------------------------------------- sources

    /** MOD-01b: reads packs from a folder on disk (the player's {@code mods/data}); paths are relative to it. */
    public static class FolderSource implements Source {

        private final File root;

        public FolderSource(File root) {
            this.root = root;
        }

        @Override
        public String read(String path) {
            File f = new File(root, path);
            if (!f.isFile()) {
                return null;
            }
            try {
                String text = new String(java.nio.file.Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
                return text.startsWith("﻿") ? text.substring(1) : text;
            } catch (IOException e) {
                return null;
            }
        }

        @Override
        public List<String> listJson(String folder) {
            File dir = new File(root, folder);
            if (!dir.isDirectory()) {
                return null;
            }
            List<String> out = new ArrayList<>();
            ClasspathSource.collect(dir, "", out);
            return out;
        }

        @Override
        public List<String> listFolders() {
            List<String> out = new ArrayList<>();
            File[] files = root.listFiles(File::isDirectory);
            if (files != null) {
                for (File f : files) {
                    out.add(f.getName());
                }
            }
            return out;
        }
    }

    /** Reads the data from the classpath (the game jar, or {@code target/classes} in development and tests). */
    public static class ClasspathSource implements Source {

        private final String root;
        private final ClassLoader loader;

        public ClasspathSource(String root) {
            this.root = root.endsWith("/") ? root.substring(0, root.length() - 1) : root;
            ClassLoader cl = Thread.currentThread().getContextClassLoader();
            this.loader = cl != null ? cl : GameData.class.getClassLoader();
        }

        @Override
        public String read(String path) {
            try (InputStream in = loader.getResourceAsStream(root + "/" + path)) {
                if (in == null) {
                    return null;
                }
                String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                return text.startsWith("﻿") ? text.substring(1) : text;
            } catch (IOException e) {
                return null;
            }
        }

        private File folder(String path) {
            URL url = loader.getResource(path.isEmpty() ? root : root + "/" + path);
            if (url == null || !"file".equals(url.getProtocol())) {
                return null; // inside a jar: a folder cannot be listed
            }
            try {
                File f = new File(url.toURI());
                return f.isDirectory() ? f : null;
            } catch (URISyntaxException | IllegalArgumentException e) {
                return null;
            }
        }

        @Override
        public List<String> listJson(String folder) {
            File dir = folder(folder);
            if (dir == null) {
                return null;
            }
            List<String> out = new ArrayList<>();
            collect(dir, "", out);
            return out;
        }

        static void collect(File dir, String prefix, List<String> out) {
            File[] files = dir.listFiles();
            if (files == null) {
                return;
            }
            for (File f : files) {
                if (f.isDirectory()) {
                    collect(f, prefix + f.getName() + "/", out);
                } else if (f.getName().endsWith(".json")) {
                    out.add(prefix + f.getName());
                }
            }
        }

        @Override
        public List<String> listFolders() {
            File dir = folder("");
            if (dir == null) {
                return null;
            }
            List<String> out = new ArrayList<>();
            File[] files = dir.listFiles();
            if (files != null) {
                for (File f : files) {
                    if (f.isDirectory()) {
                        out.add(f.getName());
                    }
                }
            }
            return out;
        }
    }
}
