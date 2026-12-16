package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.ClubMembership;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.DuesEntry;
import com.rndmodgames.futtoboru.data.LimitedCompany;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.club.ClubStature;
import com.rndmodgames.futtoboru.engine.committee.CommitteeBodies;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.grounds.LimitedCompanies;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Inflation;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * ECO-15 (D73, docs/design/ECONOMY_1965.md §5 "Socio dues", "Directors' loans", "Elections"): who owns a club and
 * what that brings in, booked once a month on the 1st for every club, the player's and the AI's alike (D31).
 * <ul>
 * <li><b>Member clubs</b> (a country row of {@link #rows()} in force, the club not a board): Argentina's comision
 * directiva clubs first ({@link CommitteeBodies#kindOf}), then Spain, Portugal and West Germany. The socios drift
 * towards what the club's stature draws and swing with the last month's results; their dues ({@code socios x dues})
 * reach the club's book money as a ledger line ({@link ClubMembership#getDues()}, Finances "Socio dues"). An election
 * risk (0-100 with a why line) follows the results, the treasury and the socios' trend: the manager career reads it
 * later; nothing acts on it yet.</li>
 * <li><b>Board clubs</b> (the limited-company rung, only once the country's own default body is a board: English
 * clubs before their board date are untouched): the directors lend what a club in the red needs, up to what their
 * generosity stands for, and are repaid when the books allow; each July the board declares a dividend from the
 * year's profit, capped by the FA's rule (5% of the share capital from 1896, 7.5% from 1920, repo ERA_ECONOMY 2.4).</li>
 * </ul>
 * Every number but the dividend caps is a placeholder (D30).
 */
public final class MemberClubs {

    /** a member-club country row: from this day its clubs count socios; base socios at stature 50; dues in 1888 pence a month */
    public record Row(String country, LocalDate from, int baseSocios, int duesPence, String confidence,
            int duesTop) {

        /** a row whose dues are in 1888 pence at the price level (ECO-15) */
        public Row(String country, LocalDate from, int baseSocios, int duesPence, String confidence) {
            this(country, from, baseSocios, duesPence, confidence, 0);
        }
    }

    /**
     * ARG65-08: a row with {@code duesTop} above 0 states its dues in the club's own money (a month's due of a
     * Primera A club, m$n), by band of the club's stature ({@link #DUES_BAND_SHARES}); the pack's balances and wage
     * bills are in that money, so nothing passes through pounds (placeholder, D30)
     */
    public static final double[] DUES_BAND_SHARES = { 1.0, 0.75, 0.5, 0.3 };
    /** the stature cuts of the dues bands: top, upper, middle, lower */
    static final double[] DUES_BAND_CUTS = { 70, 50, 30 };

    /** DC-06r (D80): the member-club rows are data (spec {@code member_club}), in file order per country */
    static final String SPEC = "member_club";
    static final String RESOURCE = "gamedata/core/finances/member_clubs.json";

    private static Object cachedFor; // GameData.keyOf: never the data itself
    private static List<Row> cached;
    private static List<Row> shipped;

    /** the fewest socios a member club keeps */
    static final int MIN_SOCIOS = 20;
    /** a month's pull towards the stature's draw */
    static final double DRIFT = 0.08;
    /** a month's swing at a perfect (or hopeless) month of results */
    static final double FORM_SWING = 0.06;
    /** the results the election risk reads: the last this many matches */
    static final int RISK_MATCHES = 8;
    /** the risk's words and stars, cut at */
    public static final double[] RISK_CUTS = { 20, 40, 60, 80 };

    /** board rung: pounds (1888) a fully generous director stands for in loans */
    static final BigDecimal DIRECTOR_LOAN_POUNDS = new BigDecimal("150");
    /** board rung: the share capital of a board club with no share issue of its own (1888 pounds) */
    static final BigDecimal DEFAULT_CAPITAL_POUNDS = new BigDecimal("2000");
    /** board rung: the share of the year's profit the board would pay out before the cap */
    static final BigDecimal PAYOUT = new BigDecimal("0.5");
    /** the month the dividend is declared (after the season's books close) */
    static final int DIVIDEND_MONTH = 7;

    private MemberClubs() {
    }

    // -------------------------------------------------------------------------------------------- who is what

    /**
     * DC-06r (D80): the member-club country rows (placeholders, D30) of the loaded game data, else the shipped
     * {@code finances/member_clubs.json}; a new country gets member clubs from a row alone.
     */
    public static synchronized List<Row> rows() {
        com.rndmodgames.futtoboru.system.DatabaseLoader db = com.rndmodgames.futtoboru.system.DatabaseLoader.loadedOrNull();
        com.rndmodgames.futtoboru.system.data.GameData data = db != null ? db.getGameData() : null;
        if (data != null) {
            if (com.rndmodgames.futtoboru.system.data.GameData.keyOf(data) != cachedFor) {
                List<Row> out = new ArrayList<>();
                for (com.rndmodgames.futtoboru.system.data.DataRecord r : data.records(SPEC, null)) {
                    out.add(read(r::raw));
                }
                cached = List.copyOf(out);
                cachedFor = com.rndmodgames.futtoboru.system.data.GameData.keyOf(data);
            }
            if (!cached.isEmpty()) {
                return cached;
            }
        }
        if (shipped == null) {
            shipped = readShipped();
        }
        return shipped;
    }

    static Row read(java.util.function.Function<String, com.badlogic.gdx.utils.JsonValue> f) {
        com.badlogic.gdx.utils.JsonValue top = f.apply("duesTop");
        return new Row(f.apply("country").asString(), LocalDate.parse(f.apply("from").asString()),
                f.apply("baseSocios").asInt(), f.apply("duesPence").asInt(), f.apply("confidence").asString(),
                top != null ? top.asInt() : 0);
    }

    private static List<Row> readShipped() {
        List<Row> out = new ArrayList<>();
        try (java.io.InputStream in = MemberClubs.class.getClassLoader().getResourceAsStream(RESOURCE)) {
            if (in == null) {
                return List.of();
            }
            com.badlogic.gdx.utils.JsonValue root = new com.badlogic.gdx.utils.JsonReader()
                    .parse(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            for (com.badlogic.gdx.utils.JsonValue v = root.child; v != null; v = v.next) {
                out.add(read(v::get));
            }
        } catch (java.io.IOException e) {
            return List.of();
        }
        return List.copyOf(out);
    }

    /** @return the member row in force for the country on the day, or null */
    public static Row row(String country, LocalDate day) {
        Row found = null;
        if (country == null || day == null) {
            return null;
        }
        for (Row r : rows()) {
            if (r.country().equals(country) && !day.isBefore(r.from())) {
                found = r;
            }
        }
        return found;
    }

    private static String countryOf(Club club) {
        return club != null && club.getCountry() != null ? club.getCountry().getDataId() : null;
    }

    /** @return the member row the club counts socios by, or null when it is not a member club on the day */
    public static Row memberRow(SaveGame game, Club club, LocalDate day) {
        Row r = row(countryOf(club), day);
        if (r == null || CommitteeBodies.BOARD.equals(CommitteeBodies.kindOf(game, club))) {
            return null;
        }
        return r;
    }

    /** @return true when the club is on the board rung: a board, in a country whose clubs are boards by now */
    public static boolean boardRung(SaveGame game, Club club, LocalDate day) {
        if (club == null || day == null || row(countryOf(club), day) != null) {
            return false;
        }
        return CommitteeBodies.BOARD.equals(CommitteeBodies.defaultKind(countryOf(club), day))
                && CommitteeBodies.BOARD.equals(CommitteeBodies.kindOf(game, club));
    }

    // ------------------------------------------------------------------------------------------------ monthly

    /** The day step: on the 1st of a month every club's membership books. @return the clubs booked */
    public static int daily(SaveGame game, LocalDate day) {
        return daily(game, day, null);
    }

    /** As {@link #daily(SaveGame, LocalDate)}; the player's club's works proposal is a letter through {@code messages} */
    public static int daily(SaveGame game, LocalDate day,
            com.rndmodgames.futtoboru.engine.messages.MessageManager messages) {
        if (game == null || day == null || day.getDayOfMonth() != 1) {
            return 0;
        }
        int n = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (monthly(game, club, day, messages)) {
                n++;
            }
        }
        return n;
    }

    /** One club's month (once per month). @return true when anything was booked */
    public static boolean monthly(SaveGame game, Club club, LocalDate day) {
        return monthly(game, club, day, null);
    }

    static boolean monthly(SaveGame game, Club club, LocalDate day,
            com.rndmodgames.futtoboru.engine.messages.MessageManager messages) {
        Row r = memberRow(game, club, day);
        boolean board = r == null && boardRung(game, club, day);
        if (r == null && !board) {
            return false;
        }
        ClubMembership m = club.getMembership();
        if (m == null) {
            m = new ClubMembership();
            club.setMembership(m);
        }
        int month = day.getYear() * 12 + day.getMonthValue();
        if (m.getLastMonth() == month) {
            return false;
        }
        m.setLastMonth(month);
        if (r != null) {
            members(game, club, m, r, day, messages);
        } else {
            board(club, m, day);
        }
        return true;
    }

    private static void members(SaveGame game, Club club, ClubMembership m, Row r, LocalDate day,
            com.rndmodgames.futtoboru.engine.messages.MessageManager messages) {
        int before = m.getSocios() > 0 ? m.getSocios() : target(club, r);
        int now = m.getSocios() > 0 ? nextSocios(before, target(club, r), form(club, day.minusDays(31), day)) : before;
        m.setSociosBefore(before);
        m.setSocios(now);
        BigDecimal dues = dues(game, club, r, now, day);
        if (dues.signum() > 0) {
            book(club, dues);
            m.addDues(new DuesEntry(day.atStartOfDay(), dues, now));
        }
        works(game, club, m, day, messages);
        Risk risk = electionRisk(club, day);
        m.setElection(risk.points(), risk.whyKey());
    }

    /** ECO-ARG-B: the share of a month's surplus a club of its own money puts into its institution (placeholder, D30) */
    public static final BigDecimal WORKS_SHARE = new BigDecimal("0.8");

    /** JUJ-02: a balance above this many reserves offers a share of the excess each month (placeholder, D30) */
    public static final BigDecimal WORKS_EXCESS_MULTIPLE = new BigDecimal("2");
    /** JUJ-02: the share of that excess offered a month (placeholder, D30) */
    public static final BigDecimal WORKS_EXCESS_SHARE = new BigDecimal("0.1");

    /** ECO-ARG-B: the reserve it keeps first, in years of its players' wage bill (placeholder, D30) */
    public static final BigDecimal WORKS_RESERVE_YEARS = new BigDecimal("0.5");

    /**
     * ECO-ARG-B: a big Argentine club did not bank its gates: its socios' club built stands, sedes and sports sections
     * with them (Racing's 1967 books ran to m$n 100M by October on gates and dues alone). Each month a member club in
     * its own money spends {@link #WORKS_SHARE} of the month's gain on them, never below a reserve of
     * {@link #WORKS_RESERVE_YEARS} of its players' wage bill; a month in the red takes nothing back. Every club alike
     * (D31). Reads {@code dividendBase} as the balance at the last month's close (a member club has no dividend).
     *
     * @return the money spent, in the club's book money (zero when none)
     */
    static BigDecimal works(SaveGame game, Club club, ClubMembership m, LocalDate day,
            com.rndmodgames.futtoboru.engine.messages.MessageManager messages) {
        BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        if (BookMoney.rate(club) == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal base = m.getDividendBase();
        BigDecimal spent = BigDecimal.ZERO;
        if (m.getWorksOffer() != null) {
            WorksProposals.lapse(club); // last month's proposal went unanswered: the money stays in the bank
        }
        BigDecimal reserve = com.rndmodgames.futtoboru.engine.contracts.ContractTerms.wageBill(club, false)
                .multiply(BigDecimal.valueOf(52)).multiply(WORKS_RESERVE_YEARS);
        BigDecimal room = balance.subtract(reserve).max(BigDecimal.ZERO);
        // JUJ-01: base is the high-water mark of the balance; only ground gained beyond it is skimmed, so a month in
        // the red is not taken back by skimming the months that mend it
        BigDecimal gain = base != null && balance.compareTo(base) > 0
                ? balance.subtract(base).multiply(WORKS_SHARE) : BigDecimal.ZERO;
        // JUJ-02: the secretary's club, with a balance well above the reserve, is offered a slice of the excess even
        // when the month brought no new high (he may decline it; an AI club spends by the gain rule alone)
        BigDecimal excess = game != null && club == game.getCurrentClub()
                ? balance.subtract(reserve.multiply(WORKS_EXCESS_MULTIPLE)).max(BigDecimal.ZERO)
                        .multiply(WORKS_EXCESS_SHARE) : BigDecimal.ZERO;
        spent = gain.max(excess).min(room).setScale(2, RoundingMode.HALF_UP);
        if (spent.signum() > 0 && game != null && club == game.getCurrentClub()) {
            // D41: the player's own club proposes; nothing is spent without the secretary's word
            WorksProposals.propose(club, spent, day.atStartOfDay(), messages);
            spent = BigDecimal.ZERO;
        } else if (spent.signum() > 0) {
            WorksProposals.spend(club, spent, day.atStartOfDay());
        }
        BigDecimal after = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        m.setDividendBase(base != null ? base.max(after) : after);
        return spent.signum() > 0 ? spent : BigDecimal.ZERO;
    }

    /**
     * @return the socios the club's stature draws: the row's base at stature 50, a quarter at 0, 1.75 times at 100.
     *         FIX-ARG67R-14: a club whose pack states its socios draws those, moved only by the stature's change since
     *         they were first read (before, its 8,500 drifted to the Primera A row's 25,000 and the wage budget rose 60%)
     */
    public static int target(Club club, Row r) {
        double stature = ClubStature.points(club);
        ClubMembership m = club != null ? club.getMembership() : null;
        if (m != null && m.getSociosStated() > 0) {
            if (m.getStatedStature() <= 0 && stature > 0) {
                m.setStatedStature(stature);
            }
            double base = m.getStatedStature() > 0 ? m.getStatedStature() : stature;
            double ratio = (0.25 + 1.5 * stature / 100.0) / (0.25 + 1.5 * base / 100.0);
            return Math.max(MIN_SOCIOS, (int) Math.round(m.getSociosStated() * ratio));
        }
        return Math.max(MIN_SOCIOS, (int) Math.round(r.baseSocios() * (0.25 + 1.5 * stature / 100.0)));
    }

    /**
     * @param form the last month's results, 0 (all lost) to 1 (all won), NaN when no match was played
     * @return next month's socios: a pull towards the stature's draw and a swing with the results
     */
    public static int nextSocios(int socios, int target, double form) {
        double next = socios + (target - socios) * DRIFT;
        if (!Double.isNaN(form)) {
            next += socios * FORM_SWING * (form - 0.5) * 2;
        }
        return Math.max(MIN_SOCIOS, (int) Math.round(next));
    }

    /** @return a month's dues in the club's book money: socios x the row's pence, at the season's price level */
    public static BigDecimal dues(SaveGame game, Club club, Row r, int socios, LocalDate day) {
        if (r.duesTop() > 0 && BookMoney.rate(club) != null) {
            return ownMoneyDues(game, club, r, socios, day);
        }
        BigDecimal pounds = BigDecimal.valueOf((long) socios * r.duesPence()).divide(BigDecimal.valueOf(240), 4,
                RoundingMode.HALF_UP);
        pounds = Inflation.apply(pounds, Inflation.costFactor(game, day));
        return BookMoney.toBooks(club, pounds.setScale(2, RoundingMode.HALF_UP), day);
    }

    /** ARG65-08: a month's dues in the club's own money: socios x the band's due, drifting with prices from the start */
    static BigDecimal ownMoneyDues(SaveGame game, Club club, Row r, int socios, LocalDate day) {
        BigDecimal due = BigDecimal.valueOf(r.duesTop() * DUES_BAND_SHARES[duesBand(club)]);
        return due.multiply(BigDecimal.valueOf(socios))
                .multiply(Inflation.drift(game, day)).setScale(2, RoundingMode.HALF_UP);
    }

    /** @return the club's dues band, 0 (the top) to 3, by its stature */
    public static int duesBand(Club club) {
        double stature = ClubStature.points(club);
        int band = 0;
        while (band < DUES_BAND_CUTS.length && stature < DUES_BAND_CUTS[band]) {
            band++;
        }
        return band;
    }

    /** income to the club's books: balance, season and month */
    private static void book(Club club, BigDecimal amount) {
        BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        club.setClubBalance(balance.add(amount));
        club.setSeasonIncome(club.getSeasonIncome().add(amount));
        club.setMonthIncome(club.getMonthIncome().add(amount));
    }

    // -------------------------------------------------------------------------------------------- the results

    /** @return the points share (win 1, draw 1/2) of the club's matches played in [from, to), NaN when none */
    public static double form(Club club, LocalDate from, LocalDate to) {
        double points = 0;
        int n = 0;
        for (Match match : played(club, to)) {
            if (!match.getMatchDateTime().toLocalDate().isBefore(from)) {
                points += points(club, match);
                n++;
            }
        }
        return n == 0 ? Double.NaN : points / n;
    }

    /** @return the points share of the club's last {@code count} matches before {@code to}, NaN when none */
    public static double lastForm(Club club, LocalDate to, int count) {
        List<Match> all = played(club, to);
        all.sort((a, b) -> b.getMatchDateTime().compareTo(a.getMatchDateTime()));
        double points = 0;
        int n = 0;
        for (Match match : all) {
            if (n >= count) {
                break;
            }
            points += points(club, match);
            n++;
        }
        return n == 0 ? Double.NaN : points / n;
    }

    private static List<Match> played(Club club, LocalDate to) {
        List<Match> out = new ArrayList<>();
        if (club == null || club.getPlayedMatches() == null || club.getId() == null) {
            return out;
        }
        for (Match match : club.getPlayedMatches()) {
            if (match != null && match.getMatchDateTime() != null && match.getHomeGoals() != null
                    && match.getAwayGoals() != null && match.getMatchDateTime().toLocalDate().isBefore(to)
                    && (club.getId().equals(match.getHomeClubId()) || club.getId().equals(match.getAwayClubId()))) {
                out.add(match);
            }
        }
        return out;
    }

    private static double points(Club club, Match match) {
        boolean home = club.getId().equals(match.getHomeClubId());
        int own = home ? match.getHomeGoals() : match.getAwayGoals();
        int other = home ? match.getAwayGoals() : match.getHomeGoals();
        return own > other ? 1 : own == other ? 0.5 : 0;
    }

    // ------------------------------------------------------------------------------------------- the election

    /** the election risk: points 0-100 and the bundle key of its why line */
    public record Risk(double points, String whyKey) {
    }

    /**
     * @return how likely the socios are to vote in a new president at the next election, 0-100: the last
     *         {@link #RISK_MATCHES} results, a treasury in the red and falling socios each add; the largest names the
     *         why line ({@code eco15_why_results}, {@code _treasury}, {@code _socios}, else {@code _calm})
     */
    public static Risk electionRisk(Club club, LocalDate day) {
        double form = lastForm(club, day, RISK_MATCHES);
        double results = Double.isNaN(form) ? 0 : Math.max(0, 0.55 - form) * 100;
        BigDecimal balance = club.getClubBalance();
        double treasury = balance != null && balance.signum() < 0 ? 20 : 0;
        ClubMembership m = club.getMembership();
        double socios = 0;
        if (m != null && m.getSociosBefore() > 0 && m.getSocios() < m.getSociosBefore()) {
            socios = Math.min(15, (m.getSociosBefore() - m.getSocios()) * 300.0 / m.getSociosBefore());
        }
        double points = Math.max(0, Math.min(100, 10 + results + treasury + socios));
        String why = "eco15_why_calm";
        double top = 5;
        if (results > top) {
            why = "eco15_why_results";
            top = results;
        }
        if (treasury > top) {
            why = "eco15_why_treasury";
            top = treasury;
        }
        if (socios > top) {
            why = "eco15_why_socios";
        }
        return new Risk(points, why);
    }

    /** @return the bundle key of the risk in words ({@code eco15_risk_0} calm to {@code eco15_risk_4} grave) */
    public static String riskKey(double points) {
        int band = 0;
        for (double cut : RISK_CUTS) {
            if (points >= cut) {
                band++;
            }
        }
        return "eco15_risk_" + band;
    }

    /** @return the risk as stars (everyone reads the socios' mood alike: exact) */
    public static PerceptionStars.Rating riskStars(double points) {
        return PerceptionStars.onScale(points, RISK_CUTS);
    }

    // ---------------------------------------------------------------------------------------------- the board

    private static void board(Club club, ClubMembership m, LocalDate day) {
        BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        BigDecimal owed = m.getDirectorsLoans();
        if (balance.signum() < 0) {
            BigDecimal lend = balance.negate().min(loanLimit(club, day).subtract(owed)).max(BigDecimal.ZERO);
            if (lend.signum() > 0) {
                club.setClubBalance(balance.add(lend));
                m.setDirectorsLoans(owed.add(lend));
            }
        } else if (owed.signum() > 0 && balance.compareTo(owed.multiply(BigDecimal.valueOf(2))) >= 0) {
            club.setClubBalance(balance.subtract(owed)); // repaid once the books hold twice the debt
            m.setDirectorsLoans(BigDecimal.ZERO);
        }
        balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        if (m.getDividendBase() == null) {
            m.setDividendBase(balance);
            return;
        }
        if (day.getMonthValue() == DIVIDEND_MONTH) {
            BigDecimal profit = balance.subtract(m.getDividendBase());
            BigDecimal paid = m.getDirectorsLoans().signum() > 0 ? BigDecimal.ZERO
                    : dividend(profit, shareCapital(club, day), day).min(balance.max(BigDecimal.ZERO));
            if (paid.signum() > 0) {
                club.setClubBalance(balance.subtract(paid));
                club.setSeasonExpenditure(club.getSeasonExpenditure().add(paid));
                club.setMonthExpenditure(club.getMonthExpenditure().add(paid));
            }
            m.setLastDividend(paid, day.atStartOfDay());
            m.setDividendBase(club.getClubBalance());
        }
    }

    /** @return what the directors stand for in loans: their generosity times the pounds of a name, in book money */
    public static BigDecimal loanLimit(Club club, LocalDate day) {
        ClubCommittee c = club.getCommittee();
        double generosity = 0;
        if (c != null) {
            for (CommitteeMember member : c.getMembers()) {
                if (member != null) {
                    generosity += member.getGenerosity();
                }
            }
        }
        return BookMoney.toBooks(club, DIRECTOR_LOAN_POUNDS.multiply(BigDecimal.valueOf(generosity))
                .setScale(2, RoundingMode.HALF_UP), day);
    }

    /** @return the share capital: what the club's share issue raised (GRD-03b), else the placeholder, in book money */
    public static BigDecimal shareCapital(Club club, LocalDate day) {
        LimitedCompany co = LimitedCompanies.of(club);
        BigDecimal pounds = co != null && co.getRaisedPence() > 0
                ? BigDecimal.valueOf(co.getRaisedPence()).divide(BigDecimal.valueOf(240), 2, RoundingMode.HALF_UP)
                : DEFAULT_CAPITAL_POUNDS;
        return BookMoney.toBooks(club, pounds, day);
    }

    /** @return the FA's dividend cap in per cent of the share capital on the day (repo ERA_ECONOMY 2.4), null before 1896 */
    public static BigDecimal dividendCap(LocalDate day) {
        if (day == null || day.getYear() < 1896) {
            return null;
        }
        return day.getYear() >= 1920 ? new BigDecimal("7.5") : new BigDecimal("5");
    }

    /** @return the dividend on the year's profit: half of it, never over the cap on the capital; zero without profit */
    public static BigDecimal dividend(BigDecimal profit, BigDecimal capital, LocalDate day) {
        if (profit == null || profit.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal wanted = profit.multiply(PAYOUT);
        BigDecimal cap = dividendCap(day);
        if (cap != null && capital != null) {
            wanted = wanted.min(capital.multiply(cap).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));
        }
        return wanted.setScale(2, RoundingMode.HALF_UP);
    }

    // ------------------------------------------------------------------------------------------------ reading

    /** @return the dues booked since {@code from} (the Finances screen's season line), in book money */
    public static BigDecimal duesSince(Club club, LocalDateTime from) {
        BigDecimal sum = BigDecimal.ZERO;
        ClubMembership m = club != null ? club.getMembership() : null;
        if (m == null) {
            return sum;
        }
        for (DuesEntry e : m.getDues()) {
            if (e.getDay() != null && (from == null || !e.getDay().isBefore(from))) {
                sum = sum.add(e.getAmount());
            }
        }
        return sum;
    }

    /** @return the last month's dues entry, or null */
    public static DuesEntry lastDues(Club club) {
        ClubMembership m = club != null ? club.getMembership() : null;
        return m == null || m.getDues().isEmpty() ? null : m.getDues().get(m.getDues().size() - 1);
    }
}
