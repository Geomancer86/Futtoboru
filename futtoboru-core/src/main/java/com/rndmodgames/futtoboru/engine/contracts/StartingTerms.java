package com.rndmodgames.futtoboru.engine.contracts;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.finances.ClubBooks;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-STOKE: the engagements a club starts the game with fit its means, as its committee would have made them.
 *
 * <p>A squad in the data lists every man who played that season, reserves and lent men included (Stoke's 32: eleven
 * reserves who played the Warwick County cup tie and two Preston men lent for one game, docs/data/history/clubs/
 * stoke.md). A committee paid its first-team squad, not every name in the season's stats: the men beyond the best
 * {@link ContractBand#getSquadSize()} (by ability, ties by id) are on amateur terms (expenses only).
 *
 * <p>A League club pays its professionals no more than {@link #WAGE_SHARE} of what its ground can take: the League
 * home games at the crowd the day's sale brings ({@link #saleCrowd}, ECO88-01) at the League admission, the expected
 * friendlies and Cup ties ({@link #otherGates}), plus the members' subscriptions, spread over the playing weeks. Above it every professional's wage and summer pay
 * are cut by the same share, never below {@link #MIN_WAGE_SHILLINGS}: a small ground's club paid less than the band
 * sourced at Everton (Stoke's men won a rise to five shillings a week, Albion's earned about ten, docs/data/history/
 * clubs/stoke.md and west-bromwich-albion.md). Placeholder rule (D30): by 1894 over 70% of gross receipts went on
 * wages, outfits and travel (docs/data/history/RECRUITMENT_1888-1900.md 4.4), so wages alone take a little less.
 */
public final class StartingTerms {

    /** share of the expected receipts a committee spends on professionals' wages (placeholder, D30) */
    public static final double WAGE_SHARE = 0.6;
    /** the mean gate as a share of the ground (MatchSimulator: 60-90%; GroundRent's reckoning) */
    public static final double MEAN_FILL = 0.75;

    /**
     * ECO88-01 (D31): the League crowd a committee reckons its wages on: what the day's sale brings on average
     * ({@code LeagueGate.expectedSale}, about 58% of a 10,000 ground), not {@link #MEAN_FILL}. Before it the means
     * planned on three gates in four of the ground, the books took under three in five, and the day-one bills the
     * means allowed ran the 1888 League clubs into debt (Notts County -GBP 663, Derby -505 from April to December).
     */
    static double saleCrowd(int capacity) {
        return com.rndmodgames.futtoboru.engine.finances.LeagueGate.expectedSale(capacity);
    }
    /** the lowest season wage a cut leaves a professional (Stoke's five shillings) */
    public static final int MIN_WAGE_SHILLINGS = 5;

    private static final BigDecimal PENCE_PER_POUND = BigDecimal.valueOf(240);

    /** ECO-11: {@link #MIN_WAGE_SHILLINGS} in the club's own money (whole twentieths of it; the same for a £ club) */
    public static int minWageShillings(Club club) {
        return ContractBand.shillings(com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club,
                ContractBand.ofShillings(MIN_WAGE_SHILLINGS)));
    }

    private StartingTerms() {
    }

    /** JUJ-04: engagements a squad needs before its own pay scale and mix of paid and unpaid men lead (placeholder, D30) */
    public static final int SCALE_MIN_MEN = 8;

    /**
     * JUJ-04 (D31): the share of paid men a new engagement is drawn on: the club's own mix once it has
     * {@link #SCALE_MIN_MEN} engagements (a club of half amateurs does not sign all professionals), else the band's.
     */
    public static double proShareAtClub(Club club, double bandShare) {
        if (club == null || club.getPlayerContracts() == null) {
            return bandShare;
        }
        int all = 0;
        int paid = 0;
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c == null || !c.getIsActive()) {
                continue;
            }
            all++;
            if (!c.isAmateur() && c.getWeeklyWage() != null && c.getWeeklyWage().signum() > 0) {
                paid++;
            }
        }
        return all >= SCALE_MIN_MEN && paid > 0 ? paid / (double) all : bandShare;
    }

    /**
     * JUJ-04 (D31): the best weekly wage the club pays today (its pay scale's top), or null when fewer than
     * {@link #SCALE_MIN_MEN} are engaged or none is paid: a signing never asks above it.
     */
    public static BigDecimal payScaleTop(Club club) {
        if (club == null || club.getPlayerContracts() == null) {
            return null;
        }
        int all = 0;
        BigDecimal top = null;
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c == null || !c.getIsActive()) {
                continue;
            }
            all++;
            if (!c.isAmateur() && c.getWeeklyWage() != null && c.getWeeklyWage().signum() > 0
                    && (top == null || c.getWeeklyWage().compareTo(top) > 0)) {
                top = c.getWeeklyWage();
            }
        }
        return all >= SCALE_MIN_MEN ? top : null;
    }

    /** ARG68-09: the most a man asks at a club, as a multiple of its means shared over a squad (placeholder, D30; FIX-JUJ-B: 1.0, a squad all asking the cap costs the means, not 1.2 times the receipts, WAGE_SHARE being 0.6) */
    public static final double MEANS_ASK_MULTIPLE = 1.0;

    /**
     * ARG68-09 (D31): the band as a man of this club reads it when he names his price. A small club (an interior
     * club on a few gates) sat in the League band of its competition, so its men asked what a big club pays and
     * the committee, cutting the offers to its means, drew refusals from two men in five at the turn. A man knows
     * what the club can carry: his ask stops at {@link #MEANS_ASK_MULTIPLE} times the club's means over a squad
     * (never below the least wage). The same band for a club whose means are unknown, bare (amateur terms) or
     * already above the band's top. Any club, the player's and the AI's alike.
     *
     * @param season the season he would be engaged for
     */
    public static ContractBand meansBand(SaveGame g, Club club, ContractBand band, int season,
            java.time.LocalDate day) {
        if (g == null || club == null || band == null || day == null || band.getSquadSize() <= 0) {
            return band;
        }
        BigDecimal means = engagingMeans(g, club, season, day);
        if (means == null || means.signum() <= 0 || booksBare(club, season, day)) {
            return band;
        }
        double cap = means.doubleValue() / band.getSquadSize() * MEANS_ASK_MULTIPLE;
        int shillings = Math.max(minWageShillings(club), (int) Math.floor(cap * 20));
        BigDecimal capPounds = ContractBand.ofShillings(shillings);
        // FIX-JUJ-C: a club whose bill already sits within its means never asks its best-paid man for less than he has:
        // the cap was the means over a squad, an average, and pulled every renewal ask of a pack-paid club down with it
        BigDecimal top = goingWage(club);
        if (top == null && band.isSeasonWageUncapped()) {
            top = payScaleTop(club); // ENG65MB-02: an uncapped band's top is a tier figure, not a wage: the club's own best man is the scale
        }
        BigDecimal floor = ContractBand.ofShillings(minWageShillings(club));
        if (top != null) {
            BigDecimal average = capPounds;
            // ENG65MB-02: and when the band asks more of this squad than the pack pays it (Celtic: a 107 star, the rest on
            // 35-47, every ask at 1.5 times the wage), the whole band shrinks by what the squad is paid over what it asks,
            // so the asks fall to the pay scale; the spread stays (never below MIN_ASK_SCALE of the best man's wage)
            double spread = paidOverAsked(club, band, day);
            if (spread < 1.0) {
                capPounds = ContractBand.ofShillings((int) Math.ceil(ContractBand.shillings(top) * Math.max(spread, MIN_ASK_SCALE)));
            } else {
                capPounds = capPounds.max(top); // FIX-JUJ-C
            }
            // ENG65MB-03: and the least a man asks is the low end of what the squad is paid (as the pack pays it), so a
            // falling means does not take the band floor to nothing
            BigDecimal low = goingLow(club);
            if (low != null) {
                floor = floor.max(low);
            }
            double carried = carriedShare(ContractTerms.wageBill(club, false), means);
            if (carried < 1.0) {
                // FIX-MEANS-CLIFF (D31): a bill a little over the means dropped the cap straight to the average (Lincoln:
                // means 34, bill 38.65, its best men offered half their wage), while a bill a little under kept them
                // whole. The same cap now shrinks by the share of the bill the means carry, never below that average
                BigDecimal least = average.min(capPounds);
                capPounds = scaled(capPounds, carried).max(least);
                floor = scaled(floor, carried).max(ContractBand.ofShillings(minWageShillings(club))).min(capPounds);
            }
        }
        return capPounds.compareTo(band.getSeasonWageMax()) >= 0 ? band
                : band.scaledTo(capPounds, floor); // BIG67-03: the spread stays
    }

    /** FIX-MEANS-CLIFF: the share of the wage bill the club's means carry: 1 for a bill within them */
    static double carriedShare(BigDecimal bill, BigDecimal means) {
        return bill == null || bill.compareTo(means) <= 0 ? 1.0 : means.doubleValue() / bill.doubleValue();
    }

    private static BigDecimal scaled(BigDecimal pounds, double share) {
        return ContractBand.ofShillings((int) Math.floor(ContractBand.shillings(pounds) * share));
    }

    /** ENG65MC-01: the least a man of unchanged standing asks, as a share of his own going wage (placeholder, D30) */
    public static final double MIN_OWN_ASK = 0.85;
    /** ENG65MC-01: below this share of his wage the band's ask says his standing fell (age, form): no floor then (placeholder, D30) */
    public static final double FELL_BELOW = 0.3;
    /** ENG65C-05: the most a man whose standing did not rise asks, as a share of his own wage (placeholder, D30) */
    public static final double MAX_OWN_ASK = 1.5;

    /**
     * ENG65MC-01 (D31): what a man at this club asks when he renews: the band's ask, but a man of a pack-paid club whose
     * ask sits near his wage (his standing is unchanged) never asks a third less than he has: the pay-scale shrink of
     * {@link #meansBand} is for the squad as a whole, not a cut for its best-paid man. The band's ask for anyone else.
     */
    public static BigDecimal askNear(Club club, com.rndmodgames.futtoboru.data.Player p, ContractBand band, java.time.LocalDate day) {
        BigDecimal ask = ContractTerms.askingWage(p, band, day);
        PlayerContract c = club != null && p != null ? club.getContractForPlayer(p.getId()) : null;
        if (c == null || !c.getIsActive() || c.isAmateur() || c.getWeeklyWage() == null || c.getWeeklyWage().signum() <= 0) {
            return ask;
        }
        // ENG65C-05 (D31): nor more than MAX_OWN_ASK of his own wage, unless his standing rose (the papers' hype, RG-10):
        // a man paid on a pack's scale read the means band's ability ask (up to its 107.75 top) and asked 2-4.6x his wage
        BigDecimal most = ContractBand.ofShillings((int) Math.ceil(ContractBand.shillings(c.getWeeklyWage()) * MAX_OWN_ASK
                * (1 + (p.getHypeAsk() != null && p.getHypeAsk() > 0 ? p.getHypeAsk() : 0))));
        if (ask.compareTo(most) > 0) {
            ask = most;
        }
        if (goingWage(club) == null) {
            return ask;
        }
        double w = c.getWeeklyWage().doubleValue();
        if (ask.doubleValue() >= w * FELL_BELOW && ask.doubleValue() < w * MIN_OWN_ASK) {
            return ContractBand.ofShillings((int) Math.ceil(ContractBand.shillings(c.getWeeklyWage()) * MIN_OWN_ASK));
        }
        return ask;
    }

    /** ENG65MB-02: the least a rich club's ask band shrinks to the pay scale, as a share of its best man's wage (placeholder, D30) */
    public static final double MIN_ASK_SCALE = 0.65;

    /** ENG65MB-02: what the club's professionals are paid over what {@code band} would have them ask (1 with none) */
    public static double paidOverAsked(Club club, ContractBand band, java.time.LocalDate day) {
        if (club == null || club.getPlayers() == null) {
            return 1.0;
        }
        double paid = 0;
        double asked = 0;
        for (com.rndmodgames.futtoboru.data.Player p : club.getPlayers()) {
            PlayerContract c = p != null ? club.getContractForPlayer(p.getId()) : null;
            if (c == null || c.isAmateur() || c.getWeeklyWage() == null || c.getWeeklyWage().signum() <= 0) {
                continue;
            }
            paid += c.getWeeklyWage().doubleValue();
            asked += ContractTerms.askingWage(p, band, day).doubleValue();
        }
        return asked > 0 ? paid / asked : 1.0;
    }

    /**
     * ENG65MB-03: the quarter-point of the club's professional wages (its money), what the lower-paid half of a pack
     * squad earns; null with fewer than four professionals.
     */
    public static BigDecimal goingLow(Club club) {
        if (club == null || club.getPlayerContracts() == null) {
            return null;
        }
        java.util.List<BigDecimal> pros = new java.util.ArrayList<>();
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c != null && c.getIsActive() && !c.isAmateur() && c.getWeeklyWage() != null && c.getWeeklyWage().signum() > 0) {
                pros.add(c.getWeeklyWage());
            }
        }
        if (pros.size() < 4) {
            return null;
        }
        pros.sort(null);
        return pros.get(pros.size() / 4);
    }

    /**
     * Fits a loaded club's engagements to its means: reserves beyond the band's squad size go on amateur terms, then
     * a League club's professional wages are cut to what its gates carry.
     *
     * @param homeGames the League home games of its season (0 for a club outside the League: no wage cut)
     * @return the club's playing-season wage bill afterwards (pounds a week)
     */
    public static BigDecimal fit(Club club, ContractBand band, ClubEconomy economy, int homeGames) {
        if (club == null || band == null) {
            return BigDecimal.ZERO;
        }
        reservesOnExpenses(club, band);
        if (homeGames > 0 && economy != null && club.getStadium() != null && club.getStadium().getCapacity() != null) {
            cutToMeans(club, weeklyMeans(club, club.getStadium().getCapacity(), economy, homeGames));
        }
        return ContractTerms.wageBill(club, false);
    }

    /** START65-09: the weeks a year a squad's {@code wageBill} is paid over (a 1965 professional is paid all year) */
    public static final int BILL_WEEKS = 52;

    /**
     * START65-09: a squad whose data names its yearly wage bill (the 1965-66 pack, ECO-11) starts on that bill, not on
     * its ground's means: reserves beyond the band's squad size go on amateur terms, then every professional's wage and
     * summer pay are scaled by the one share that brings the week's bill to {@code yearlyBill / }{@link #BILL_WEEKS}
     * (up or down; never below {@link #MIN_WAGE_SHILLINGS}). Draw-free; the player's club and the AI's alike (D31).
     *
     * @return the club's playing-season wage bill afterwards (its money a week)
     */
    public static BigDecimal fitToBill(Club club, ContractBand band, BigDecimal yearlyBill) {
        if (club == null || band == null) {
            return BigDecimal.ZERO;
        }
        reservesOnExpenses(club, band);
        if (yearlyBill == null || yearlyBill.signum() <= 0) {
            return ContractTerms.wageBill(club, false);
        }
        BigDecimal pros = BigDecimal.ZERO;
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c != null && !c.isAmateur() && c.getWeeklyWage() != null) {
                pros = pros.add(c.getWeeklyWage());
            }
        }
        if (pros.signum() > 0) {
            double share = yearlyBill.doubleValue() / BILL_WEEKS / pros.doubleValue();
            for (PlayerContract c : club.getPlayerContracts()) {
                if (c == null || c.isAmateur() || c.getWeeklyWage() == null || c.getWeeklyWage().signum() <= 0) {
                    continue;
                }
                BigDecimal wage = cutWage(c.getWeeklyWage(), share);
                c.setWeeklyWage(wage);
                c.setSummerWage(cutSummer(c.getSummerWage(), share, wage));
            }
        }
        return ContractTerms.wageBill(club, false);
    }

    /** FIX-NAC67-I: the home games a club outside any league reckons on (the Nacional's interior clubs; placeholder, D30) */
    static final int OUTSIDE_LEAGUE_HOME_GAMES = 11;

    /**
     * FIX-NAC67-I (NAC67-25, D31): a placeholder yearly bill (a band's median, not the club's own figure; PackBooks) is capped at
     * what its ground takes, as {@link #fit} does for a club of 1888: {@link #WAGE_SHARE} of a season's receipts
     * ({@link #weeklyMeans}) over the playing weeks. A small interior club no longer opens on the bill of a Primera B
     * club it cannot pay (San Martin de Mendoza: m$n 9.5M a year against gates of 1.3k). A sourced bill is never
     * passed here. Draw-free; the player's club and the AI's alike.
     *
     * @return the means' yearly share of the wage bill, in pounds (the engine's money; null when the club has no ground)
     */
    public static BigDecimal placeholderAllowance(Club club, ClubEconomy economy, int homeGames) {
        return placeholderAllowance(club, economy, homeGames, null);
    }

    /** ECO-ARG-MEANS: {@link #placeholderAllowance(Club, ClubEconomy, int)} at the price the gate charges on {@code day} */
    public static BigDecimal placeholderAllowance(Club club, ClubEconomy economy, int homeGames, LocalDate day) {
        if (club == null || economy == null || club.getStadium() == null || club.getStadium().getCapacity() == null) {
            return null;
        }
        int home = homeGames > 0 ? homeGames : OUTSIDE_LEAGUE_HOME_GAMES;
        BigDecimal allowed = weeklyMeans(club, club.getStadium().getCapacity(), economy, home, day)
                .multiply(BigDecimal.valueOf(ContractCalendar.SEASON_WEEKS));
        return allowed.signum() > 0 ? allowed : null;
    }

    /**
     * FIX-AIDEBT2 (D31): {@link #weeklyMeans(int, ClubEconomy, int)} on the gate the club counts, not the gate paid:
     * the share its ground and gatemen lose at a mean crowd ({@code GateLeakage.expectedShare}, GRD-02) is taken off
     * the gates first. Before, every committee planned its wages on takings it never booked. Any club alike.
     */
    static BigDecimal weeklyMeans(Club club, int capacity, ClubEconomy economy, int homeGames) {
        return weeklyMeans(club, capacity, economy, homeGames, null);
    }

    /**
     * ECO-ARG-MEANS (D31): {@link #weeklyMeans(Club, int, ClubEconomy, int)} at the League price the gate charges on
     * {@code day} ({@code GatePrice.leaguePence}: a country's dated admission table from 1946, ECO-12), not the raw
     * economy ladder. Before it an Argentine club of 1967 reckoned its gates at 4d (about m$n 11) while its gate
     * charged the table's m$n 80: Boca's means read m$n 351k a week on a bill of 653k, every committee refused every
     * new wage, and once four home gates were played the same means read m$n 1.8M. Without a day, or without a table
     * (before 1946), the ladder price as before. Any club alike.
     */
    static BigDecimal weeklyMeans(Club club, int capacity, ClubEconomy economy, int homeGames, LocalDate day) {
        return weeklyMeans(club, capacity, economy, homeGames, day, saleCrowd(capacity));
    }

    /**
     * ENG65M-03 (D31): {@link #weeklyMeans(Club, int, ClubEconomy, int, LocalDate)} on {@code crowd}, the League crowd
     * the club expects a home game ({@link #expectedCrowd}).
     */
    static BigDecimal weeklyMeans(Club club, int capacity, ClubEconomy economy, int homeGames, LocalDate day,
            double crowd) {
        double leak = com.rndmodgames.futtoboru.engine.grounds.GateLeakage.expectedShare(club,
                (int) Math.round(crowd));
        // MEANS-01 rule 2: the club's own League price (GATE-02) and its stature (as its gates read it, D60 P6)
        double pence = day != null ? com.rndmodgames.futtoboru.engine.finances.GatePrice.leaguePence(club, economy, day)
                : com.rndmodgames.futtoboru.engine.finances.GatePrice.pence(club, economy,
                        com.rndmodgames.futtoboru.data.Match.LEAGUE_MATCH);
        double stature = com.rndmodgames.futtoboru.engine.club.ClubStature.gateFactor(club);
        BigDecimal perGame = BigDecimal.valueOf(crowd * (1.0 - leak) * pence * stature)
                .divide(PENCE_PER_POUND, 10, RoundingMode.HALF_UP);
        BigDecimal recent = WageRelief.recentHomeGate(club); // and its own recent crowds, once it has four
        BigDecimal means = meansOf(recent != null ? recent : perGame, homeGames, economy, yearlyCharges(club));
        // FIX-JUJ-C: a club whose men draw the playing wage all year (ContractTerms.yearRoundPay, 52 weeks) pays its
        // wage share over a year, not over the playing season: the same share of receipts is a weekly bill of 35/52
        return ContractTerms.yearRoundPay(club) ? means.multiply(BigDecimal.valueOf(ContractCalendar.SEASON_WEEKS))
                .divide(BigDecimal.valueOf(BILL_WEEKS), 2, RoundingMode.HALF_UP) : means;
    }

    /**
     * MEANS-01: {@link #WAGE_SHARE} of a season's receipts (a home gate of {@code perGame} pounds) a playing week.
     * ECO88-01 (D31): the receipts are the League gates, the expected friendlies and Cup ties ({@link #otherGates}) and
     * the members' subscriptions, less the year's charges, as the books take them.
     */
    static BigDecimal meansOf(BigDecimal perGame, int homeGames, ClubEconomy economy, BigDecimal charges) {
        BigDecimal receipts = perGame.multiply(BigDecimal.valueOf(homeGames))
                .add(otherGates(perGame, homeGames, economy)).add(economy.getSubscriptions())
                .subtract(charges).max(BigDecimal.ZERO);
        // ENG65M-03: the season's economy row may name its own share (1965-66: placeholder, D30)
        return receipts.multiply(BigDecimal.valueOf(economy.wageShareOr(WAGE_SHARE)))
                .divide(BigDecimal.valueOf(ContractCalendar.SEASON_WEEKS), 2, RoundingMode.HALF_UP);
    }

    /** ECO88-01: the home Cup ties a club reckons on a season (placeholder, D30: one, the first round's) */
    public static final double CUP_HOME_TIES = 1.0;
    /** ECO88-01: the Cup ties, home and away, that take a Saturday from the friendlies (placeholder, D30) */
    public static final int CUP_SATURDAYS = 2;

    /**
     * ECO88-01 (D31): what a season's friendlies and Cup ties bring beside the League gates, in pounds, from the same
     * economy row the day's sale reads. Friendlies: the playing Saturdays the League and the Cup leave free
     * ({@link ContractCalendar#SEASON_WEEKS} less two League games a home game, less {@link #CUP_SATURDAYS}), each
     * filled at the row's {@code friendlyChance} (the AI clubs' own seeking chance), each drawing
     * {@code friendlyCrowd} of a League crowd (never above {@code friendlyCrowdMax}) at the friendly price; the home
     * side keeps the gate less the visitors' take and the visitors get the take, so a friendly is worth half its gate
     * on the average of home and away. Cup: {@link #CUP_HOME_TIES} home tie at the Cup price. A club with a League
     * Saturday every week (1965's 42 games) has no friendly to reckon on. The same for every club (D31, D80: data).
     * Before it a committee of 1888 planned its wages on its League gates alone, roughly half of what a League club
     * took (Everton 1888-89: gate receipts GBP 4,328 against League gates of about GBP 1,300, staging
     * accounts-everton-1888-89).
     */
    public static BigDecimal otherGates(BigDecimal perGame, int homeGames, ClubEconomy economy) {
        if (perGame == null || perGame.signum() <= 0 || economy == null || economy.getLeagueAdmissionPence() <= 0) {
            return BigDecimal.ZERO;
        }
        double league = economy.getLeagueAdmissionPence();
        double crowd = perGame.doubleValue() * 240.0 / league; // the League crowd the gate stands for
        double friendlyCrowd = crowd * economy.getFriendlyCrowd();
        if (economy.getFriendlyCrowdMax() > 0) {
            friendlyCrowd = Math.min(friendlyCrowd, economy.getFriendlyCrowdMax());
        }
        double friendlyGate = friendlyCrowd * economy.getFriendlyAdmissionPence() / 240.0;
        int free = Math.max(0, ContractCalendar.SEASON_WEEKS - 2 * homeGames - CUP_SATURDAYS);
        double friendlies = free * Math.max(0, Math.min(1, economy.getFriendlyChance())) * friendlyGate / 2.0;
        double cup = CUP_HOME_TIES * perGame.doubleValue() * economy.getCupAdmissionPence() / league;
        return BigDecimal.valueOf(friendlies + cup).setScale(4, RoundingMode.HALF_UP);
    }

    /**
     * FIX-AIDEBT3 (D31): what the club pays a year before its men, so the committee plans wages on the money left:
     * the ground's rent ({@code GroundLeases.rent}, GRD-03a's rises included) and the trainer's methods it has set
     * (TRN-03a, paid every Monday of the year), in pounds. The player's club and the AI's alike.
     */
    public static BigDecimal yearlyCharges(Club club) {
        if (club == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal rent = com.rndmodgames.futtoboru.engine.grounds.GroundLeases.rent(club);
        long regime = club.getPlayers() == null ? 0
                : (long) com.rndmodgames.futtoboru.engine.training.TrainingMethods.weekCostPence(club, Integer.MAX_VALUE)
                        * REGIME_WEEKS;
        return (rent != null ? rent : BigDecimal.ZERO)
                .add(BigDecimal.valueOf(regime).divide(PENCE_PER_POUND, 4, RoundingMode.HALF_UP));
    }

    /** the Mondays a year the trainer's methods are paid on */
    static final int REGIME_WEEKS = 52;

    /** The men beyond the band's squad size (the weakest) on amateur terms. */
    static void reservesOnExpenses(Club club, ContractBand band) {
        List<Player> ranked = new ArrayList<>(club.getPlayers());
        if (ranked.size() <= band.getSquadSize()) {
            return;
        }
        ranked.sort(Comparator.comparingDouble((Player p) -> -ContractTerms.ability(p))
                .thenComparing(Player::getId, Comparator.nullsLast(Comparator.naturalOrder())));
        for (Player p : ranked.subList(band.getSquadSize(), ranked.size())) {
            PlayerContract c = club.getContractForPlayer(p.getId());
            if (c == null || c.isAmateur()) {
                continue;
            }
            c.setContractType(ContractType.AMATEUR);
            c.setWeeklyWage(BigDecimal.ZERO);
            c.setSummerWage(BigDecimal.ZERO);
            c.setWeeklyExpenses(band.getAmateurExpenses());
        }
    }

    /** What a club may pay its professionals a playing week: {@link #WAGE_SHARE} of its expected receipts */
    static BigDecimal weeklyMeans(int capacity, ClubEconomy economy, int homeGames) {
        return weeklyMeans(capacity, economy, homeGames, 1.0, BigDecimal.ZERO);
    }

    private static BigDecimal weeklyMeans(int capacity, ClubEconomy economy, int homeGames, double counted,
            BigDecimal charges) {
        BigDecimal perGame = BigDecimal.valueOf(saleCrowd(capacity) * counted * economy.getLeagueAdmissionPence())
                .divide(PENCE_PER_POUND, 4, RoundingMode.HALF_UP);
        BigDecimal receipts = perGame.multiply(BigDecimal.valueOf(homeGames))
                .add(otherGates(perGame, homeGames, economy)).add(economy.getSubscriptions()).subtract(charges)
                .max(BigDecimal.ZERO);
        return receipts.multiply(BigDecimal.valueOf(WAGE_SHARE))
                .divide(BigDecimal.valueOf(ContractCalendar.SEASON_WEEKS), 2, RoundingMode.HALF_UP);
    }

    /**
     * FIX-RED460 (D31): the load's {@link #fit} runs before a club has a stature (MEANS-01 rule 2 reads it, D60 P6),
     * so a club of less than middling stature started its first day over the means every later wage vote reads
     * (Derby: a bill of 22.40 a week on means of 21.07, every rise voted down). Once {@code ClubStature.ensureAll} has
     * run on a new game, every club's professionals are cut to the means of today's season by the same rule; a club
     * already within them is left alone. Draw-free; the player's club and the AI's alike.
     */
    public static void refitToMeans(SaveGame g) {
        if (g == null || g.getAllClubs() == null || g.getGameDate() == null) {
            return;
        }
        int season = ContractCalendar.seasonOf(g.getGameDate().toLocalDate());
        for (Club club : g.getAllClubs()) {
            if (club != null && club.getPlayerContracts() != null && packBill(club)) {
                // START65-09: the squad's own wage bill stands (fitToBill), the pack is its source. FIX-ENG65MEANS (D31): but
                // a bill is a division's anchored figure, and a club whose sourced home crowd (ENG65C-04) prices its
                // means below it (Kilmarnock 1119 on 840) opens within the means every wage vote reads: cut down only
                // (only a club whose sourced home crowd sets its means; any other pack bill is the pack's own and stands)
                java.time.LocalDate today = g.getGameDate().toLocalDate();
                BigDecimal engaging = club.getLeagueCrowdAverage() == null ? null : engagingMeans(g, club, season, today);
                if (engaging != null && engaging.signum() > 0) {
                    cutToMeans(club, engaging);
                }
                continue;
            }
            BigDecimal means = club != null && club.getPlayerContracts() != null ? meansOf(g, club, season) : null;
            if (means != null) {
                means = com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, means); // ECO-11: its money
                cutToMeans(club, means);
            }
        }
    }

    /**
     * ECO88-01 (D31, FIX-RED-1213): once every start fit has run (the bands, the means, a pack's bill, a small league's
     * share), each professional's ask for the engagement he holds is the wage he signed for: he signed those terms, so
     * he does not start "wage-short" against an ask the band would set today (Spirits read 0.36 of the ask after the
     * start's cut, -3.84 spirits a week from the first day). A new engagement (the rollover, a re-signing) asks anew.
     * Draw-free; the player's club and the AI's alike.
     */
    public static void anchorAsks(SaveGame g) {
        if (g == null || g.getAllClubs() == null) {
            return;
        }
        for (Club club : g.getAllClubs()) {
            if (club == null || club.getPlayerContracts() == null) {
                continue;
            }
            for (PlayerContract c : club.getPlayerContracts()) {
                if (c != null && !c.isAmateur() && c.getWeeklyWage() != null && c.getWeeklyWage().signum() > 0
                        && c.getSeason() != null) {
                    c.signAsk(c.getWeeklyWage());
                }
            }
        }
    }

    /**
     * ECO88-01 (L4-01): the running costs a committee reckons beside its men's pay until the opening day, as a share of
     * that pay (placeholder, D30: the 1888 books run at roughly half the wage bill; nothing sourced for 1965).
     */
    public static final double CLOSE_SEASON_RUNNING = 0.5;

    /**
     * ECO88-01 (L4-01, D31): what the club pays until its League's opening day from {@code day}: each week's pay of its
     * engagements as the books will charge it ({@link ContractTerms#weeklyPay}: summer pay in the close season, the
     * season's wage in a playing week without a match, as April of a start), plus {@link #CLOSE_SEASON_RUNNING} of it
     * for the running costs. Zero on or after the opening day. In the club's own money.
     */
    public static BigDecimal closeSeasonNeed(Club club, LocalDate day) {
        if (club == null || day == null || club.getPlayerContracts() == null) {
            return BigDecimal.ZERO;
        }
        String country = club.getCountry() != null ? club.getCountry().getDataId() : null;
        LocalDate opening = com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar.forDate(day, country)
                .leagueOpening();
        if (opening == null || !opening.isAfter(day)) {
            return BigDecimal.ZERO;
        }
        BigDecimal pay = BigDecimal.ZERO;
        for (LocalDate week = day; week.isBefore(opening); week = week.plusWeeks(1)) {
            for (PlayerContract c : club.getPlayerContracts()) {
                BigDecimal w = ContractTerms.weeklyPay(club, c, week);
                if (w != null) {
                    pay = pay.add(w);
                }
            }
        }
        return pay.multiply(BigDecimal.valueOf(1.0 + CLOSE_SEASON_RUNNING)).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * ECO-COVER (L4-01, D31): a new game's balances come from data: the builders open every generated balance with its
     * close season in hand (tools/data CLOSE_SEASON_WEEKS x the wage bill, +50% running, placeholder D30) and a sourced
     * balance is never raised (Preston 1888's GBP 300 stands). Only a club the start data gave no balance at all (it
     * fell back to its standing's starting balance, {@link Club#isBalanceFromFallback}) is raised to
     * {@link #closeSeasonNeed}. Draw-free; the player's club and the AI's alike.
     */
    public static void coverCloseSeason(SaveGame g) {
        if (g == null || g.getAllClubs() == null || g.getGameDate() == null) {
            return;
        }
        LocalDate day = g.getGameDate().toLocalDate();
        for (Club club : g.getAllClubs()) {
            if (club == null || club.getClubBalance() == null || !club.isBalanceFromFallback()) {
                continue;
            }
            BigDecimal need = closeSeasonNeed(club, day);
            if (club.getClubBalance().compareTo(need) < 0) {
                club.setClubBalance(need);
            }
        }
    }

    /**
     * FIX-REV3-MONEY (REV3-02): the club's own going wage, the highest professional's weekly wage (its money), for a
     * club whose terms come from its squad's real wage bill ({@link #packBill}); null otherwise (its terms come from
     * the committee's bands, which then set the limit). The committee's alone-limit never sits below it: a board that
     * pays its best man 72,000 a week does not vote on a wage of 35,000. Any club, the player's and the AI's alike.
     */
    public static BigDecimal goingWage(Club club) {
        if (club == null || club.getPlayerContracts() == null || DatabaseLoader.getInstance() == null
                || club.getDataId() == null || !packBill(club)) {
            return null;
        }
        BigDecimal top = null;
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c != null && !c.isAmateur() && c.getWeeklyWage() != null
                    && (top == null || c.getWeeklyWage().compareTo(top) > 0)) {
                top = c.getWeeklyWage();
            }
        }
        return top;
    }

    /**
     * FIX-REV3-MONEY (REV3-08): on a new game, once the start season's leagues exist and before the committees set
     * their bands, every club whose squad names its yearly wage bill ({@link #packBill}) and plays in a small league
     * ({@link #seasonShare}) starts on that share of the bill. Draw-free; the player's club and the AI's alike.
     */
    public static void fitSmallLeagues(SaveGame g) {
        if (g == null || g.getAllClubs() == null || DatabaseLoader.getInstance() == null) {
            return;
        }
        for (Club club : ContractManager.uniqueClubs(g)) {
            if (club == null || club.getDataId() == null || club.getPlayerContracts() == null || !packBill(club)) {
                continue;
            }
            double share = seasonShare(g, club);
            if (share < 1.0) {
                scaleWages(club, share);
            }
        }
    }

    /** placeholder (D30): a league with fewer home games than this share of its country's top division's is "small" */
    static final double SMALL_LEAGUE_SHARE = 0.5;

    /**
     * FIX-REV3-MONEY (REV3-08): the share of a full league year a club's own league gives it: its home games against
     * those of its country's top division, when under {@link #SMALL_LEAGUE_SHARE} (a regional league of three to five
     * clubs: Talleres's Liga Cordobesa of 1967 is 4 home games, the Primera's 21); 1 otherwise (or with no league
     * to read). A pack's yearly wage bill is reckoned for a full league year (the band of its strength), so a club of
     * a small league starts on that share of it and solvent, as such a club was. Any club alike (D31), data only (D80).
     */
    public static double seasonShare(SaveGame g, Club club) {
        League own = com.rndmodgames.futtoboru.engine.season.Leagues.of(g, club);
        String country = club.getCountry() != null ? club.getCountry().getDataId() : null;
        League top = country == null ? null : com.rndmodgames.futtoboru.engine.season.Leagues.topOf(g,
                com.rndmodgames.futtoboru.engine.season.Pyramids.ofCountry(country));
        if (own == null || top == null || own == top || own.getLeagueClubs() == null || top.getLeagueClubs() == null) {
            return 1.0;
        }
        int ownGames = own.getLeagueClubs().size() - 1;
        int topGames = top.getLeagueClubs().size() - 1;
        if (ownGames <= 0 || topGames <= 0) {
            return 1.0;
        }
        double share = ownGames / (double) topGames;
        return share < SMALL_LEAGUE_SHARE ? share : 1.0;
    }

    /** every professional's wage and summer pay times {@code share} (never below {@link #MIN_WAGE_SHILLINGS}) */
    static void scaleWages(Club club, double share) {
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c == null || c.isAmateur() || c.getWeeklyWage() == null || c.getWeeklyWage().signum() <= 0) {
                continue;
            }
            BigDecimal wage = cutWage(c.getWeeklyWage(), share);
            c.setWeeklyWage(wage);
            c.setSummerWage(cutSummer(c.getSummerWage(), share, wage));
        }
    }

    /** START65-09: true when the start season's squad of the club names its own yearly wage bill */
    static boolean packBill(Club club) {
        DatabaseLoader.SquadPosts posts = DatabaseLoader.getInstance().getSquadPosts(club.getDataId());
        return posts != null && posts.wageBill() != null && posts.wageBill().signum() > 0;
    }

    /** Every professional's wage and summer pay times the share that brings their bill within {@code means}. */
    public static void cutToMeans(Club club, BigDecimal means) {
        BigDecimal pros = BigDecimal.ZERO;
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c != null && !c.isAmateur() && c.getWeeklyWage() != null) {
                pros = pros.add(c.getWeeklyWage());
            }
        }
        BigDecimal amateurs = ContractTerms.wageBill(club, false).subtract(pros);
        BigDecimal room = means.subtract(amateurs);
        if (pros.signum() <= 0 || pros.compareTo(room) <= 0) {
            return;
        }
        double share = Math.max(0, room.doubleValue()) / pros.doubleValue();
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c == null || c.isAmateur() || c.getWeeklyWage() == null || c.getWeeklyWage().signum() <= 0) {
                continue;
            }
            BigDecimal wage = cutWage(c.getWeeklyWage(), share);
            c.setWeeklyWage(wage);
            c.setSummerWage(cutSummer(c.getSummerWage(), share, wage));
        }
        trimToMeans(club, means);
    }

    /**
     * FIX-REV88-09c (D31): the cut rounds each wage to the nearest shilling, so the bill could end a few shillings over
     * the means it was cut to, and seven of the twelve 1888 League clubs (Preston: 20.65 on 20.61) opened "over the
     * committee's budget". Takes a shilling at a time off the best-paid professional above the least wage (ties: the
     * first in the club's list) until the bill is within. Draw-free; the player's club and the AI's alike.
     */
    static void trimToMeans(Club club, BigDecimal means) {
        int min = MIN_WAGE_SHILLINGS;
        for (int guard = 0; guard < 2000 && ContractTerms.wageBill(club, false).compareTo(means) > 0; guard++) {
            PlayerContract top = null;
            for (PlayerContract c : club.getPlayerContracts()) {
                if (c != null && !c.isAmateur() && c.getWeeklyWage() != null
                        && ContractBand.shillings(c.getWeeklyWage()) > min
                        && (top == null || c.getWeeklyWage().compareTo(top.getWeeklyWage()) > 0)) {
                    top = c;
                }
            }
            if (top == null) {
                return; // every man on the least wage: the bill stands
            }
            BigDecimal wage = ContractBand.ofShillings(ContractBand.shillings(top.getWeeklyWage()) - 1);
            top.setWeeklyWage(wage);
            if (top.getSummerWage() != null && top.getSummerWage().compareTo(wage) >= 0) {
                top.setSummerWage(ContractBand.ofShillings(Math.max(1, ContractBand.shillings(wage) - 1)));
            }
        }
    }

    /** A wage times {@code share}, never below {@link #MIN_WAGE_SHILLINGS}. */
    static BigDecimal cutWage(BigDecimal wage, double share) {
        return ContractBand.ofShillings(Math.max(MIN_WAGE_SHILLINGS,
                (int) Math.round(ContractBand.shillings(wage) * share)));
    }

    /** Summer pay times {@code share}, kept below the (cut) wage; none stays none. */
    static BigDecimal cutSummer(BigDecimal summer, double share, BigDecimal cutWage) {
        if (summer == null || summer.signum() <= 0) {
            return summer;
        }
        int cut = Math.max(1, (int) Math.round(ContractBand.shillings(summer) * share));
        return ContractBand.ofShillings(Math.min(cut, ContractBand.shillings(cutWage) - 1)); // summer pay stays lower
    }

    /**
     * FIX-DEBT (D31): what the committee may spend on its men a playing week in the season it engages them for, on
     * {@code day} (its retained list, the rollover's signings): the ground's means ({@link #meansOf}) and what the
     * last year's books carry ({@link ClubBooks#means}), the lower of the two; null when neither sets a limit. Any
     * club, the player's and the AI's alike.
     */
    public static BigDecimal engagingMeans(SaveGame g, Club club, int season, java.time.LocalDate day) {
        // ECO-11: in the club's own money, as its terms and wage bill are (the ground's means are reckoned in pounds)
        BigDecimal ground = com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, meansOf(g, club, season));
        if (ground != null) { // FIX-REV3-MONEY (REV3-08): a member club's socios pay their dues too
            ground = ground.add(duesMeans(g, club, day));
        }
        BigDecimal books = ClubBooks.means(club, day);
        BigDecimal means = ground == null ? books : books == null ? ground : ground.min(books);
        return WageRelief.withGrant(means, club, season); // MEANS-01 rule 3: the committee's grant for wages
    }

    /**
     * FIX-REV3-MONEY (REV3-08): a member club's yearly socios' dues ({@code MemberClubs}: its socios today, else the
     * number its stature draws, at the month's due), {@link #WAGE_SHARE} of them a playing week, in its money; zero for
     * a club that is not a member club on the day. A member club lived on its dues as much as on its gates: before
     * it a club of a five-club regional league was reckoned on its four gates alone. Any club alike (D31).
     */
    public static BigDecimal duesMeans(SaveGame g, Club club, java.time.LocalDate day) {
        if (g == null || club == null || day == null) {
            return BigDecimal.ZERO;
        }
        com.rndmodgames.futtoboru.engine.finances.MemberClubs.Row r = com.rndmodgames.futtoboru.engine.finances.MemberClubs
                .memberRow(g, club, day);
        if (r == null) {
            return BigDecimal.ZERO;
        }
        int socios = club.getMembership() != null && club.getMembership().getSocios() > 0
                ? club.getMembership().getSocios() : com.rndmodgames.futtoboru.engine.finances.MemberClubs.target(club, r);
        BigDecimal month = com.rndmodgames.futtoboru.engine.finances.MemberClubs.dues(g, club, r, socios, day);
        return month.multiply(BigDecimal.valueOf(12L)).multiply(BigDecimal.valueOf(WAGE_SHARE))
                .divide(BigDecimal.valueOf(ContractCalendar.SEASON_WEEKS), 2, RoundingMode.HALF_UP);
    }

    /** FIX-REV3-MONEY (REV3-01): what {@link #engagingMeans} is reckoned on today */
    public enum MeansBasis {
        /** the gates the club's ground is expected to take (a fresh start: fewer than four home League gates) */
        GROUND,
        /** the club's own latest home League gates ({@code WageRelief.recentHomeGate}) */
        GATES,
        /** last year's books, which carry less than the gates ({@code ClubBooks.means}) */
        BOOKS;

        /** the bundle key of the line that says it */
        public String key() {
            return "wage_budget_basis_" + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /**
     * FIX-REV3-MONEY (REV3-01): why {@link #engagingMeans} reads as it does on {@code day}, so a budget that moves (the
     * chairman's letter reckoned it on the ground, the season's own gates later) says why. Null with no means.
     */
    public static MeansBasis meansBasis(SaveGame g, Club club, int season, java.time.LocalDate day) {
        BigDecimal pounds = meansOf(g, club, season);
        BigDecimal ground = pounds == null ? null
                : com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, pounds).add(duesMeans(g, club, day));
        BigDecimal books = ClubBooks.means(club, day);
        if (ground == null && books == null) {
            return null;
        }
        if (books != null && (ground == null || books.compareTo(ground) < 0)) {
            return MeansBasis.BOOKS;
        }
        return WageRelief.recentHomeGate(club) != null ? MeansBasis.GATES : MeansBasis.GROUND;
    }

    /**
     * FIX-LINDEBT2 (D31): true when the club's last year of books ({@link ClubBooks#means}: the year's receipts less
     * every cost it booked, rent, ground, staff, secretary, admin, fares and the debt to pay down, with the committee's
     * grant for wages, MEANS-01 rule 3) leaves less than one {@link #MIN_WAGE_SHILLINGS} wage a playing week. Such a
     * committee pays no professional: it keeps its men and engages new ones on amateur terms (expenses only), as a
     * period committee did when the gates did not cover the ground. Before it a club whose rent and running costs ate
     * its gates kept men at the least wage on the overdraft, and the debt grew every season (Linfield: 92, 140, 227).
     * Amateur terms are open to every club of the game's associations (the IFA was amateur to 1894, the SFA to 1893,
     * and English clubs always kept amateurs), so no club is left out. Null books (under a year of them, a game's first
     * season) never bind. Any club, the player's and the AI's alike: for the player's club it is the committee's advice
     * on the retained list and its terms for the men it engages, the secretary's own decisions stay his.
     *
     * @param season the season the men would be engaged for (its grant)
     */
    public static boolean booksBare(Club club, int season, java.time.LocalDate day) {
        BigDecimal books = club != null && day != null ? ClubBooks.means(club, day) : null;
        if (books == null) {
            return false;
        }
        BigDecimal means = WageRelief.withGrant(books, club, season);
        return ContractBand.shillings(means) < minWageShillings(club);
    }

    /**
     * What the club's committee may spend on professionals a playing week in a season, or null for a club outside the
     * League or without a ground (no cap). The same rule as {@link #fit} applies at the start of the game. ALL-01e: an
     * Alliance club's means are its Alliance home games at {@code LeagueGate.ALLIANCE_CROWD} of its ground.
     */
    public static BigDecimal meansOf(SaveGame g, Club club, int season) {
        if (g == null || club == null || club.getStadium() == null || club.getStadium().getCapacity() == null
                || g.getMainAuthority() == null) {
            return null;
        }
        int homeGames = 0;
        double crowd = 1.0;
        if (ContractManager.hasLeagueClubs(g)) { // ALL-01a: the Football League's clubs, by id
            League league = com.rndmodgames.futtoboru.engine.season.Leagues.topOf(g, com.rndmodgames.futtoboru.engine.season.Leagues.legacyPyramid());
            if (com.rndmodgames.futtoboru.engine.season.Leagues.lists(league, club)) {
                homeGames = league.getLeagueClubs().size() - 1;
            } else { // ALL-01e: an Alliance club's means are its Alliance gates, at its league's share
                League other = com.rndmodgames.futtoboru.engine.season.Leagues.otherLeagueOf(g, club, com.rndmodgames.futtoboru.engine.season.Leagues.legacyPyramid());
                if (other != null && other.getLeagueClubs() != null) {
                    homeGames = other.getLeagueClubs().size() - 1;
                    crowd = com.rndmodgames.futtoboru.engine.finances.LeagueGate.crowdFactor(g, other);
                }
            }
        } else {
            // FIX-REV3-MONEY (REV3-01/08): a club of another pyramid counts the home games of its own league (a
            // 5-club regional league is 4 home games, not the whole country's season list)
            League own = com.rndmodgames.futtoboru.engine.season.Leagues.of(g, club);
            if (own != null && own.getLeagueClubs() != null && own.getLeagueClubs().size() > 1) {
                homeGames = own.getLeagueClubs().size() - 1;
            } else { // the League is not formed yet: the data season's clubs, as ContractManager.standingOf
                java.util.Collection<String> clubs = DatabaseLoader.getInstance().getSeasonLeagueClubs(season);
                homeGames = clubs.contains(club.getDataId()) ? clubs.size() - 1 : 0;
            }
        }
        if (homeGames <= 0) {
            return null;
        }
        LocalDate day = g.getGameDate() != null ? g.getGameDate().toLocalDate() : null;
        // ENG65M-03 (D31): in the close season the wages are paid from the coming season's gates: its economy row
        // and its opening day's price, not the closing season's (a 1965-66 start on 1 April read the row and price
        // of an older season, no crowd curve and the cheap ladder)
        int ecoSeason = season;
        LocalDate opening = day == null ? null : com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar.forDate(day,
                club.getCountry() != null ? club.getCountry().getDataId() : null).leagueOpening();
        if (opening != null && opening.isAfter(day)) {
            ecoSeason = Math.max(season, ContractCalendar.seasonOf(club, opening));
            day = opening;
        }
        ClubEconomy economy = com.rndmodgames.futtoboru.engine.finances.ClubEconomies.ofSeason(club, ecoSeason,
                ContractManager.standingOf(g, club, season)); // POL-02: the dated rows of the club's own calendar
        int capacity = (int) Math.round(club.getStadium().getCapacity() * crowd);
        return weeklyMeans(club, capacity, economy, homeGames, day, expectedCrowd(g, club, economy, capacity));
    }

    /**
     * ENG65M-03 (D31): the League crowd a committee reckons a home game on. From a season whose economy row carries a
     * League crowd curve (CAL-GATE65b: 1965-66 on) the sale draws the crowd of the club's members' money and its
     * division ({@code ClubEconomy.leagueCrowd}, {@code LeagueGate.membersShare}), never above the ground; the means
     * read that crowd too. Before it they read {@link #saleCrowd} of the ground, the older rule, while the gates took
     * the curve's crowd: 60 of 297 clubs opened 1965-66 with a pack bill over means priced on a crowd they never drew
     * (Lincoln: means 274 a week on a bill of 500) and no committee would sign a man until its own gates came in.
     * Without a curve (every season before 1965-66) {@link #saleCrowd} of the ground as before. Any club alike.
     */
    static double expectedCrowd(SaveGame g, Club club, ClubEconomy economy, int capacity) {
        double sale = saleCrowd(capacity);
        if (economy == null) {
            return sale;
        }
        League own = com.rndmodgames.futtoboru.engine.season.Leagues.of(g, club);
        // CAL-GATE88-B: the club's carried crowd (or a newcomer's) wherever the season's row carries crowds
        double curve = com.rndmodgames.futtoboru.engine.finances.CarriedCrowd.of(g, club, economy,
                com.rndmodgames.futtoboru.engine.season.Leagues.effectiveLevelOf(g, own));
        return curve > 0 ? Math.min(capacity, curve) : sale;
    }
}
