package com.rndmodgames.futtoboru.engine.contracts;

import java.math.BigDecimal;
import java.math.RoundingMode;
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
 * home games at {@link #MEAN_FILL} of the capacity (the instant result's gate is 60-90% of it) at the League admission,
 * plus the members' subscriptions, spread over the playing weeks. Above it every professional's wage and summer pay
 * are cut by the same share, never below {@link #MIN_WAGE_SHILLINGS}: a small ground's club paid less than the band
 * sourced at Everton (Stoke's men won a rise to five shillings a week, Albion's earned about ten, docs/data/history/
 * clubs/stoke.md and west-bromwich-albion.md). Placeholder rule (D30): by 1894 over 70% of gross receipts went on
 * wages, outfits and travel (docs/data/history/RECRUITMENT_1888-1900.md 4.4), so wages alone take a little less.
 */
public final class StartingTerms {

    /** share of the expected receipts a committee spends on professionals' wages (placeholder, D30) */
    public static final double WAGE_SHARE = 0.6;
    /** the mean gate as a share of the ground (MatchSimulator: 60-90%) */
    public static final double MEAN_FILL = 0.75;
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

    /**
     * FIX-AIDEBT2 (D31): {@link #weeklyMeans(int, ClubEconomy, int)} on the gate the club counts, not the gate paid:
     * the share its ground and gatemen lose at a mean crowd ({@code GateLeakage.expectedShare}, GRD-02) is taken off
     * the gates first. Before, every committee planned its wages on takings it never booked. Any club alike.
     */
    static BigDecimal weeklyMeans(Club club, int capacity, ClubEconomy economy, int homeGames) {
        double leak = com.rndmodgames.futtoboru.engine.grounds.GateLeakage.expectedShare(club,
                (int) Math.round(capacity * MEAN_FILL));
        // MEANS-01 rule 2: the club's own League price (GATE-02) and its stature (as its gates read it, D60 P6)
        double pence = com.rndmodgames.futtoboru.engine.finances.GatePrice.pence(club, economy,
                com.rndmodgames.futtoboru.data.Match.LEAGUE_MATCH);
        double stature = com.rndmodgames.futtoboru.engine.club.ClubStature.gateFactor(club);
        BigDecimal perGame = BigDecimal.valueOf(capacity * MEAN_FILL * (1.0 - leak) * pence * stature)
                .divide(PENCE_PER_POUND, 10, RoundingMode.HALF_UP);
        BigDecimal recent = WageRelief.recentHomeGate(club); // and its own recent crowds, once it has four
        return meansOf(recent != null ? recent : perGame, homeGames, economy, yearlyCharges(club));
    }

    /** MEANS-01: {@link #WAGE_SHARE} of a season's receipts (a home gate of {@code perGame} pounds) a playing week. */
    static BigDecimal meansOf(BigDecimal perGame, int homeGames, ClubEconomy economy, BigDecimal charges) {
        BigDecimal receipts = perGame.multiply(BigDecimal.valueOf(homeGames)).add(economy.getSubscriptions())
                .subtract(charges).max(BigDecimal.ZERO);
        return receipts.multiply(BigDecimal.valueOf(WAGE_SHARE))
                .divide(BigDecimal.valueOf(ContractCalendar.SEASON_WEEKS), 2, RoundingMode.HALF_UP);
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
        BigDecimal gates = BigDecimal.valueOf(homeGames * capacity * MEAN_FILL * counted * economy.getLeagueAdmissionPence())
                .divide(PENCE_PER_POUND, 4, RoundingMode.HALF_UP);
        BigDecimal receipts = gates.add(economy.getSubscriptions()).subtract(charges).max(BigDecimal.ZERO);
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
            BigDecimal means = club != null && club.getPlayerContracts() != null ? meansOf(g, club, season) : null;
            if (means != null) {
                means = com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, means); // ECO-11: its money
                cutToMeans(club, means);
            }
        }
    }

    /** Every professional's wage and summer pay times the share that brings their bill within {@code means}. */
    static void cutToMeans(Club club, BigDecimal means) {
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
        BigDecimal groundMeans = meansOf(g, club, season);
        if (groundMeans == null) {
            groundMeans = openMeans(g, club, season, day); // FIX-LINDEBT: a club outside both leagues had no limit at all
        }
        BigDecimal ground = com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, groundMeans);
        BigDecimal books = ClubBooks.means(club, day);
        BigDecimal means = ground == null ? books : books == null ? ground : ground.min(books);
        return WageRelief.withGrant(means, club, season); // MEANS-01 rule 3: the committee's grant for wages
    }

    /** FIX-LINDEBT: the home games a club outside the leagues is planned on until it has gates of its own (placeholder, D30) */
    static final int OPEN_HOME_GAMES = 10;

    /**
     * FIX-LINDEBT (D31): what a club outside the Football League and the Alliance (Linfield, the Scots, the amateurs)
     * may spend on its men a playing week. {@link #meansOf} gives such a club no means, so nothing limited its wages
     * and Linfield drifted deeper every year on gates of about 250 pounds. The plan reads the gates it really took:
     * its home gates of the last {@link ClubBooks#YEAR_DAYS} days (any kind of match) once it has
     * {@link WageRelief#MIN_GATES}; before that, the capacity rule ({@link #MEAN_FILL} of the ground) on
     * {@link #OPEN_HOME_GAMES} games, since a fresh club has no crowds to read. Same {@link #meansOf} arithmetic
     * (subscriptions, the ground's rent and the trainer off the top, {@link #WAGE_SHARE} of the rest). Any such club,
     * the player's and the AI's alike; null without a ground.
     */
    static BigDecimal openMeans(SaveGame g, Club club, int season, java.time.LocalDate day) {
        if (g == null || club == null || club.getStadium() == null || club.getStadium().getCapacity() == null
                || g.getMainAuthority() == null) {
            return null;
        }
        ClubEconomy economy = ClubEconomy.forStanding(DatabaseLoader.getInstance().getEconomies(season),
                ContractManager.standingOf(g, club, season));
        return economy == null ? null : openMeansOf(club, economy, day);
    }

    /** {@link #openMeans} on a given economy */
    static BigDecimal openMeansOf(Club club, ClubEconomy economy, java.time.LocalDate day) {
        BigDecimal total = BigDecimal.ZERO;
        int games = 0;
        if (club.getId() != null && club.getPlayedMatches() != null && day != null) {
            java.time.LocalDate from = day.minusDays(ClubBooks.YEAR_DAYS);
            for (com.rndmodgames.futtoboru.data.Match m : club.getPlayedMatches()) {
                if (m != null && Boolean.TRUE.equals(m.getIsPlayed()) && club.getId().equals(m.getHomeClubId())
                        && m.getMatchRevenue() != null && m.getMatchRevenue().signum() > 0
                        && m.getMatchDateTime() != null && !m.getMatchDateTime().toLocalDate().isBefore(from)
                        && !m.getMatchDateTime().toLocalDate().isAfter(day)) {
                    total = total.add(m.getMatchRevenue());
                    games++;
                }
            }
        }
        if (games >= WageRelief.MIN_GATES) {
            return meansOf(total.divide(BigDecimal.valueOf(games), 4, RoundingMode.HALF_UP), games, economy,
                    yearlyCharges(club));
        }
        int capacity = club.getStadium().getCapacity();
        return weeklyMeans(club, capacity, economy, OPEN_HOME_GAMES);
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
            League league = com.rndmodgames.futtoboru.engine.season.Leagues.topOf(g, com.rndmodgames.futtoboru.engine.season.Leagues.ENGLAND_FL);
            if (com.rndmodgames.futtoboru.engine.season.Leagues.lists(league, club)) {
                homeGames = league.getLeagueClubs().size() - 1;
            } else { // ALL-01e: an Alliance club's means are its Alliance gates, at its league's share
                League other = com.rndmodgames.futtoboru.engine.season.Leagues.otherLeagueOf(g, club, com.rndmodgames.futtoboru.engine.season.Leagues.ENGLAND_FL);
                if (other != null && other.getLeagueClubs() != null) {
                    homeGames = other.getLeagueClubs().size() - 1;
                    crowd = com.rndmodgames.futtoboru.engine.finances.LeagueGate.crowdFactor(g, other);
                }
            }
        } else { // the League is not formed yet: the data season's clubs, as ContractManager.standingOf
            java.util.Collection<String> clubs = DatabaseLoader.getInstance().getSeasonLeagueClubs(season);
            homeGames = clubs.contains(club.getDataId()) ? clubs.size() - 1 : 0;
        }
        if (homeGames <= 0) {
            return null;
        }
        ClubEconomy economy = ClubEconomy.forStanding(DatabaseLoader.getInstance().getEconomies(season),
                ContractManager.standingOf(g, club, season));
        return weeklyMeans(club, (int) Math.round(club.getStadium().getCapacity() * crowd), economy, homeGames);
    }
}
