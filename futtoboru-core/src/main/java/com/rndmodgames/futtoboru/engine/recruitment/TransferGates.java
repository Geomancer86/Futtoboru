package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.PersonBar;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-10 (D73, TRANSFERS_ABROAD 2.2 and 7): the three gates a move between countries passes, in order, each with its
 * why line naming the rule and the body:
 * <ol>
 * <li><b>Exit</b> (the selling club's body): {@code exitAllowed} of its market ({@link TransferMarkets}): OPEN, AGE(n)
 * (Yugoslavia's men from 28) or NONE (state football).</li>
 * <li><b>Clearance</b>: the man's own bars ({@link Bars}, TRF-03: a bar of a body stops a move to that body's country,
 * FIFA's every move), then the international clearance: none needed before FIFA (1904); a body outside FIFA
 * ({@code outsideFifa}, Colombia's DiMayor 1949-54) gives and takes none: he may go, an outlaw at home (TRF-14).</li>
 * <li><b>Entry</b> (the buying club's body): {@code foreignImport} of its market: OPEN, RESIDENCY(n) (England 1931-78;
 * TRF-12's clock, {@link Residency}: passes once he has lived n years in the buyer's country), QUOTA(n) (the
 * foreigners already on the buyer's books) or CLOSED (Italy from summer 1966, Spain 1962-73); a man the body counts as its own
 * ({@code foreignCounts}: citizen, oriundo, colonial, home-nations) always passes.</li>
 * </ol>
 * A country with no market row on the day trades with the open defaults (not England's rules). A move inside one
 * country, or between the home nations (one UK market, TRANSFERS_ABROAD 5.7), and a free man signing (no club to
 * leave) are domestic: no gate, nothing read, so domestic play is byte for byte as before. Every move path asks the
 * same check, for the player's club and the AI's alike (D31): AI clubs never try a move a gate refuses.
 */
public final class TransferGates {

    public static final String EXIT = "exit";
    public static final String CLEARANCE = "clearance";
    public static final String ENTRY = "entry";

    /** the home nations: one market, and men of one count as their own in another ({@code home-nations}) */
    static final Set<String> HOME_NATIONS = Set.of("england", "scotland", "wales", "ireland");
    /** men of a body's colonies it counts as its own ({@code colonial}); placeholder lists (D30, verify) */
    static final Map<String, Set<String>> COLONIES = Map.of(
            "portugal", Set.of("angola", "mozambique", "cape-verde", "guinea-bissau", "sao-tome-and-principe"),
            "france", Set.of("algeria", "morocco", "tunisia", "senegal", "mali", "ivory-coast", "cameroon",
                    "madagascar", "guinea"));
    /** the country a body's bar closes (a body not listed, and FIFA, closes every country) */
    static final Map<String, String> BAR_COUNTRY = Map.of(PersonBar.BODY_SFA, "scotland");
    static final String BODY_FIFA = "fifa";
    /** FIFA's founding (21 May 1904): international clearance from here; placeholder for each body's entry (verify) */
    static final String FIFA_FLAG = "league.fifaMembers"; // DC-04a: dated in core/era/events.json (FIFA, 21 May 1904)

    /** DC-04a: true from the day FIFA exists (era flag {@code league.fifaMembers}). */
    static boolean fifaExists(LocalDate day) {
        return com.rndmodgames.futtoboru.engine.era.EraRules.on(day, null, FIFA_FLAG);
    }

    static final String KEY = "trf10_";
    /** the countries whose body has its own name in the bundle ({@code trf10_body_<country>}); others read "the X association" */
    static final Set<String> NAMED_BODIES = Set.of("england", "scotland", "wales", "ireland", "argentina", "italy",
            "spain", "west-germany", "france", "netherlands", "portugal", "soviet-union", "yugoslavia", "colombia",
            "uruguay", "brazil", "mexico", "hungary");

    /** One gate's answer: passed or not, and its why line. */
    public record Gate(String gate, boolean passed, String why) {
    }

    /** The answer of the three gates (none for a domestic move). */
    public record Result(boolean domestic, List<Gate> gates) {

        /** @return true when every gate passed (a domestic move always) */
        public boolean allowed() {
            return refusal() == null;
        }

        /** @return the first gate that refused, or null */
        public Gate refusal() {
            for (Gate g : gates) {
                if (!g.passed()) {
                    return g;
                }
            }
            return null;
        }

        /** @return the why line of the first refusal, or null when the move may go */
        public String why() {
            Gate g = refusal();
            return g != null ? g.why() : null;
        }

        /** @return every gate's why line, in order (empty for a domestic move) */
        public List<String> whyLines() {
            List<String> out = new ArrayList<>();
            for (Gate g : gates) {
                out.add(g.why());
            }
            return out;
        }
    }

    static final Result DOMESTIC = new Result(true, List.of());

    private TransferGates() {
    }

    /**
     * The three gates for {@code man} leaving {@code from} (null: a free man) for {@code to} on {@code day}.
     *
     * @return the gates' answers; {@link Result#domestic()} with no gates when the move does not cross a border
     */
    public static Result check(Player man, Club from, Club to, LocalDate day) {
        if (man == null || day == null || !crossBorder(from, to)) {
            return DOMESTIC;
        }
        String x = ContractCalendar.countryOf(from);
        String y = ContractCalendar.countryOf(to);
        TransferMarkets.Market sell = TransferMarkets.of(TransferMarkets.all(), x, day);
        TransferMarkets.Market buy = TransferMarkets.of(TransferMarkets.all(), y, day);
        List<Gate> gates = new ArrayList<>(3);
        gates.add(exit(man, from, sell, day));
        gates.add(clearance(man, from, to, sell, buy, day));
        gates.add(entry(man, x, to, buy, day));
        return new Result(false, Collections.unmodifiableList(gates));
    }

    /** @return true when the move may go (a domestic move always) */
    public static boolean allowed(Player man, Club from, Club to, LocalDate day) {
        return check(man, from, to, day).allowed();
    }

    /** @return the why line of the first gate that refuses the move, or null when it may go */
    public static String refusal(Player man, Club from, Club to, LocalDate day) {
        return check(man, from, to, day).why();
    }

    /** @return true when a move between the two clubs crosses a border (not one country, not two home nations) */
    public static boolean crossBorder(Club from, Club to) {
        if (from == null || to == null) {
            return false;
        }
        String x = ContractCalendar.countryOf(from);
        String y = ContractCalendar.countryOf(to);
        if (x == null || y == null || x.equals(y)) {
            return false;
        }
        return !(HOME_NATIONS.contains(x) && HOME_NATIONS.contains(y));
    }

    // ------------------------------------------------------------------------------------------------ the gates

    static Gate exit(Player man, Club from, TransferMarkets.Market sell, LocalDate day) {
        String body = body(from, day);
        String rule = sell != null ? sell.exitAllowed() : "OPEN";
        if ("NONE".equals(rule)) {
            return new Gate(EXIT, false, line("exit_none", body));
        }
        if ("AGE".equals(rule) && sell.exitAge() != null) {
            Integer age = age(man, day);
            boolean old = age == null || age >= sell.exitAge();
            return new Gate(EXIT, old, line(old ? "exit_age_ok" : "exit_age", body, sell.exitAge(),
                    age != null ? age : "?"));
        }
        return new Gate(EXIT, true, line("exit_open", body));
    }

    static Gate clearance(Player man, Club from, Club to, TransferMarkets.Market sell, TransferMarkets.Market buy,
            LocalDate day) {
        String y = ContractCalendar.countryOf(to);
        for (PersonBar b : Bars.inForce(man, day)) {
            String closes = BAR_COUNTRY.get(b.getBody());
            if (BODY_FIFA.equals(b.getBody()) || closes == null || closes.equals(y)) {
                return new Gate(CLEARANCE, false, LanguageModLoader.format(KEY + "clearance_bar", Bars.whyLine(b)));
            }
        }
        if (!fifaExists(day)) {
            return new Gate(CLEARANCE, true, line("clearance_none"));
        }
        if (sell != null && sell.outsideFifa()) {
            return new Gate(CLEARANCE, true, line("clearance_outlaw_out", body(from, day)));
        }
        if (buy != null && buy.outsideFifa()) {
            return new Gate(CLEARANCE, true, line("clearance_outlaw_in", body(to, day), body(from, day)));
        }
        return new Gate(CLEARANCE, true, line("clearance_fifa", body(from, day), lower(body(to, day))));
    }

    static Gate entry(Player man, String sellerCountry, Club to, TransferMarkets.Market buy, LocalDate day) {
        String body = body(to, day);
        String y = ContractCalendar.countryOf(to);
        List<String> counts = counts(buy);
        if (ownMan(man, y, counts, sellerCountry)) {
            return new Gate(ENTRY, true, line("entry_own", body));
        }
        String rule = buy != null ? buy.foreignImport() : "OPEN";
        if (!eraAllowsForeigners(y, day)) { // ER66-05: the era parameter shuts the door too
            rule = "CLOSED";
        }
        switch (rule) {
        case "CLOSED":
            return new Gate(ENTRY, false, line("entry_closed", body));
        case "RESIDENCY": { // TRF-12: the clock; a man who has never lived here has 0 years
            int n = buy.foreignYears() != null ? buy.foreignYears() : 0;
            int lived = Residency.years(man, null, y, day);
            return lived >= n ? new Gate(ENTRY, true, line("entry_residency_ok", body, n))
                    : new Gate(ENTRY, false, line("entry_residency", body, n));
        }
        case "QUOTA": {
            int quota = buy.foreignQuota() != null ? buy.foreignQuota() : 0;
            int held = foreigners(to, man, y, counts);
            boolean room = held < quota;
            return new Gate(ENTRY, room, line(room ? "entry_quota" : "entry_quota_full", body, quota, to.getName(),
                    held));
        }
        default:
            return new Gate(ENTRY, true, line("entry_open", body));
        }
    }

    /** ER66-05: the era parameter naming the day a country's clubs may register foreign men */
    public static final String FOREIGN_SIGNINGS = "league.foreignSigningsAllowed";

    /** @return false when the era of {@code country} on {@code day} says its clubs register no new foreign man (absent: allowed) */
    public static boolean eraAllowsForeigners(String country, LocalDate day) {
        try {
            EraProfile.Resolved era = EraRules.at(day, country, null);
            return era == null || !era.has(FOREIGN_SIGNINGS) || era.getBoolean(FOREIGN_SIGNINGS);
        } catch (RuntimeException e) {
            return true; // no era data (a bare test world): no rule
        }
    }

    /** @return true when the market row or the era shuts {@code club}'s country to new foreign men on {@code day} */
    public static boolean closedToForeigners(Club club, LocalDate day) {
        String c = ContractCalendar.countryOf(club);
        if (c == null || day == null) {
            return false;
        }
        TransferMarkets.Market m = TransferMarkets.of(TransferMarkets.all(), c, day);
        return (m != null && m.foreignClosed()) || !eraAllowsForeigners(c, day);
    }

    /**
     * ER66-05: the Abroad list's why line when {@code mine}'s own country is shut to new foreign men on {@code day}
     * ("The Italian federation registers no new foreign players: nobody abroad may come"), else null.
     */
    public static String closedEntryLine(Club mine, LocalDate day) {
        if (mine == null || !closedToForeigners(mine, day)) {
            return null;
        }
        return LanguageModLoader.format("er66_05_closed_home", body(mine, day));
    }

    // ------------------------------------------------------------------------------------------------ who counts

    /** @return the foreigners on {@code club}'s books (him left out), as its body counts them */
    static int foreigners(Club club, Player him, String country, List<String> counts) {
        int n = 0;
        for (Player p : club.getPlayers()) {
            if (p != null && p != him && (him == null || p.getId() == null || !p.getId().equals(him.getId()))
                    && !ownMan(p, country, counts, country)) {
                n++;
            }
        }
        return n;
    }

    /**
     * @param home the country taken as his when his own is not known (the club he plays for)
     * @return true when the body of {@code country} counts the man as its own by {@code counts}
     */
    static boolean ownMan(Player p, String country, List<String> counts, String home) {
        Person person = p != null ? p.getPerson() : null;
        String nat = nationality(person);
        if (nat == null) {
            nat = home;
        }
        for (String c : counts) {
            switch (c) {
            case "citizen":
                if (country.equals(nat)) {
                    return true;
                }
                break;
            case "home-nations":
                if (HOME_NATIONS.contains(country) && HOME_NATIONS.contains(nat)) {
                    return true;
                }
                break;
            case "oriundo":
                if (person != null && country.equals(person.getParentsOrigin())) {
                    return true;
                }
                break;
            case "colonial":
                if (COLONIES.getOrDefault(country, Set.of()).contains(nat)) {
                    return true;
                }
                break;
            default:
                break;
            }
        }
        return false;
    }

    private static List<String> counts(TransferMarkets.Market m) {
        return m == null || m.foreignCounts() == null || m.foreignCounts().isEmpty() ? List.of("citizen")
                : m.foreignCounts();
    }

    private static String nationality(Person person) {
        Country c = person != null ? person.getCountry() : null;
        return c != null ? c.getDataId() : null;
    }

    private static Integer age(Player p, LocalDate day) {
        Person person = p.getPerson();
        return person == null || person.getBirthDate() == null ? null
                : CandidatePools.age(person, day.atStartOfDay());
    }

    // ------------------------------------------------------------------------------------------------ words

    /** @return the body of the club's country, capitalised for the start of a sentence ("The Italian federation") */
    static String body(Club club, LocalDate day) {
        String country = ContractCalendar.countryOf(club);
        String named;
        if (country != null && NAMED_BODIES.contains(country)) {
            named = LanguageModLoader.getValue(KEY + "body_" + country);
        } else {
            Country c = club != null ? club.getCountry() : null;
            String name = c != null && c.getNameOn(day) != null ? c.getNameOn(day) : country;
            named = LanguageModLoader.format(KEY + "body_any", name);
        }
        return named.isEmpty() ? named : Character.toUpperCase(named.charAt(0)) + named.substring(1);
    }

    private static String lower(String body) {
        return body.startsWith("The ") ? "the " + body.substring(4) : body;
    }

    private static String line(String key, Object... args) {
        return LanguageModLoader.format(KEY + key, args);
    }
}
