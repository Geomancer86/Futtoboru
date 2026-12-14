package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Random;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * Expense Calculator v1.0
 * 
 * Calculates detailed club expenses based on historical 1888-89 data.
 * Uses deterministic randomization for repeatable results with variation.
 * 
 * Based on Everton FC 1888-89 expense records.
 * 
 * @author Geomancer86
 */
public class ExpenseCalculator {
    
    private final Futtoboru game;

    /** CAL-01e: fixed running-cost figures (tests), or null to read {@link FinanceRules#rules()} at each call */
    private final Map<String, BigDecimal> fixedRules;

    /** @param game owns the random source the monthly variation is forked from (null: the database loader's) */
    public ExpenseCalculator(Futtoboru game) {
        this(game, null);
    }

    /** @param rules the running-cost figures to use (null: the loaded game data's, {@link FinanceRules#rules()}) */
    ExpenseCalculator(Futtoboru game, Map<String, BigDecimal> rules) {
        this.game = game;
        this.fixedRules = rules;
    }

    /**
     * BUG-10: the club secretary's weekly salary before the club's overhead share (placeholder, D30: listed for
     * review; nothing sourced on 1888 secretaries' pay yet). An amateur club's small share stands for an honorary
     * secretary's expenses. CAL-01e: the code default; the game reads {@code secretary-wage} of
     * {@code finances/rules.json}.
     */
    static final BigDecimal SECRETARY_WAGE = FinanceRules.defaults().get(FinanceRules.SECRETARY_WAGE);

    /**
     * FIX-ECO: the share of the administrative costs (printing, postage, advertising) that runs on in the close
     * season: the annual meeting, next season's fixtures and engagements (placeholder, D30). CAL-01e: the code
     * default; the game reads {@code close-season-admin}.
     */
    static final BigDecimal CLOSE_SEASON_ADMIN = FinanceRules.defaults().get(FinanceRules.CLOSE_SEASON_ADMIN);

    private Map<String, BigDecimal> rules() {
        return fixedRules != null ? fixedRules : FinanceRules.rules();
    }

    /** A rule value between min and max at the draw {@code u} in [0, 1) */
    private static BigDecimal between(Map<String, BigDecimal> rules, String min, String max, double u) {
        BigDecimal lo = rules.get(min);
        return lo.add(rules.get(max).subtract(lo).multiply(BigDecimal.valueOf(u)));
    }

    /**
     * Calculate weekly expenses for a club
     * 
     * Uses deterministic randomization based on year/month/clubId for repeatability
     * 
     * @param club The club
     * @param gameDate Current game date (for seasonal/randomization)
     * @return ClubExpenses with all categories filled
     */
    public ClubExpenses calculateWeeklyExpenses(Club club, LocalDateTime gameDate) {
        if (club == null || gameDate == null) {
            return null;
        }
        
        ClubExpenses expenses = new ClubExpenses();
        expenses.setClubId(club.getId());
        expenses.setPeriodStart(gameDate);
        expenses.setPeriodEnd(gameDate.plusWeeks(1));
        expenses.setPeriodType("WEEKLY");
        
        Map<String, BigDecimal> rules = rules();

        // Get club attributes for scaling
        int rosterSize = club.getPlayers() != null ? club.getPlayers().size() : 20;
        Stadium stadium = club.getStadium();
        // ENG65C-01b (D31): Stadium.getValue() reads zero for a ground with no value in the data, so the default must
        // stand in for zero too, or every such club (most AI grounds of 1965) pays no ground upkeep at all
        BigDecimal stadiumValue = stadium != null && stadium.getValue() != null && stadium.getValue().signum() > 0 ?
            stadium.getValue() : rules.get(FinanceRules.DEFAULT_GROUND_VALUE);
        int stadiumCapacity = stadium != null && stadium.getCapacity() != null ?
            stadium.getCapacity() : rules.get(FinanceRules.DEFAULT_GROUND_CAPACITY).intValue();
        
        expenses.setRosterSize(rosterSize);
        expenses.setStadiumValue(stadiumValue);
        expenses.setStadiumCapacity(stadiumCapacity);
        
        // Monthly random stream (for repeatability): same game seed + year/month/club = same random values
        Random monthlyRandom = Futtoboru.randomOf(game)
                .fork("expenses:" + club.getId() + ":" + gameDate.getYear() + "-" + gameDate.getMonthValue()).asRandom();
        
        // G-12a: the club's standing pays its share of the base overheads (a League club all, an amateur club
        // little: no paid trainer or groundsman) and takes its members' subscriptions (economy.json)
        ClubEconomy economy = ClubEconomies.of(game != null ? game.getCurrentGame() : null, club,
                gameDate.toLocalDate());
        // CRAM-INFLATION, ECO-08: running costs are figures of their base year (rules.json `baseYear`/`currency`, 1888
        // pounds by default), carried to the season's price level by the index ratio (1.0 in 1888-89 or without a mode)
        FinanceRules.Base costBase = FinanceRules.base(FinanceRules.ADMIN_MIN);
        BigDecimal level = com.rndmodgames.futtoboru.system.newgame.Inflation.costFactor(
                game != null ? game.getCurrentGame() : null, gameDate.toLocalDate(), costBase.baseYear(),
                costBase.currency());
        BigDecimal share = BigDecimal.valueOf(economy.getOverheads()).multiply(level);

        // FIX-ECO: the close season (May-August) costs only what a club paid without football; every draw is still
        // made, so the playing season's figures and the month's stream stay as they were
        boolean closeSeason = ContractCalendar.isCloseSeason(club, gameDate.toLocalDate());
        boolean tenant = stadium != null && !stadium.isOwned();

        // Calculate each expense category
        BigDecimal stadiumUpkeep = calculateStadiumMaintenance(rules, stadiumValue, monthlyRandom);
        BigDecimal pitchUpkeep = calculatePitchMaintenance(rules, stadiumValue, gameDate, monthlyRandom,
                com.rndmodgames.futtoboru.engine.temporal.Climate.countryOf(club));
        // ARG-PLAY-4 (D71 Q3): balls and kit are imported; a paper-money country pays the gold premium on them
        BigDecimal equipment = GoldPremium.importCost(calculateMaterialsEquipment(rules, rosterSize, monthlyRandom),
                club.getCountry(), gameDate.toLocalDate());
        BigDecimal[] staff = calculateStaffWages(rules, stadiumCapacity, monthlyRandom);
        // TRN-01: a trainer the committee engaged is paid the wage it agreed (the draw above is still made)
        Integer agreedPence = game != null && game.getCurrentGame() != null
                ? game.getCurrentGame().getTrainerWages().get(String.valueOf(club.getId())) : null;
        if (agreedPence != null) {
            staff[0] = BigDecimal.valueOf(agreedPence).divide(BigDecimal.valueOf(240), 4, RoundingMode.HALF_UP);
        }
        // MGR-09: the coaching staff it engaged are paid the wages agreed, on top
        boolean postWageAgreed = false;
        if (game != null && game.getCurrentGame() != null) {
            for (String post : com.rndmodgames.futtoboru.engine.jobs.StaffPosts.POSTS) {
                Integer pence = game.getCurrentGame().getTrainerWages()
                        .get(com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.wageKey(club, post));
                if (pence != null) {
                    postWageAgreed = true;
                    staff[0] = staff[0].add(BigDecimal.valueOf(pence).divide(BigDecimal.valueOf(240), 4,
                            RoundingMode.HALF_UP));
                }
            }
        }
        BigDecimal admin = calculateAdministrativeExpenses(rules, rosterSize, monthlyRandom);
        BigDecimal[] other = calculateOtherExpenses(rules, monthlyRandom);
        BigDecimal staffWages = staff[0].add(staff[1]);
        BigDecimal otherCosts = other[0].add(other[1]).add(other[2]).add(other[3]);
        // ALL-01e: the rent the club's gates can bear (GroundRent), a playing week's share of it
        BigDecimal rent = com.rndmodgames.futtoboru.system.newgame.Inflation.apply(calculateStadiumRent(
                GroundRent.annual(game != null ? game.getCurrentGame() : null, club, gameDate.toLocalDate())), level);
        if (closeSeason) {
            // a tenant's ground goes back to its summer use (most 1888 League grounds were cricket grounds let to
            // the football club for the winter): no rent, upkeep or groundsman of his; an owner keeps one man on it.
            // No trainer, kit, doctor, training or entertaining without matches; the insurance runs on.
            if (tenant) {
                stadiumUpkeep = BigDecimal.ZERO;
                pitchUpkeep = BigDecimal.ZERO;
            }
            rent = BigDecimal.ZERO;
            staffWages = tenant ? BigDecimal.ZERO : staff[2];
            equipment = BigDecimal.ZERO;
            admin = admin.multiply(rules.get(FinanceRules.CLOSE_SEASON_ADMIN));
            otherCosts = other[1];
        }
        // ECO-SMALL: a club of its own money runs the non-wage lines no higher than its squad's bill allows
        // FIX-ARGM-08: an AI member club in debt spends less beyond its wages (AiDebtRelief)
        BigDecimal debtKeep = AiDebtRelief.spendFactor(game != null ? game.getCurrentGame() : null, club);
        BigDecimal keep = runningCostFactor(club, scaled(stadiumUpkeep, share).add(scaled(pitchUpkeep, share))
                .add(scaled(equipment, share)).add(scaled(admin.setScale(2, RoundingMode.HALF_UP), share))
                .add(scaled(otherCosts.setScale(2, RoundingMode.HALF_UP), share))).multiply(debtKeep);
        expenses.setStadiumMaintenance(scaled(stadiumUpkeep, share).multiply(keep).setScale(2, RoundingMode.HALF_UP));
        expenses.setPitchMaintenance(scaled(pitchUpkeep, share).multiply(keep).setScale(2, RoundingMode.HALF_UP));
        expenses.setMaterialsEquipment(scaled(equipment, share).multiply(keep).setScale(2, RoundingMode.HALF_UP));
        expenses.setStaffWages(staffCap(game != null ? game.getCurrentGame() : null, club,
                scaled(staffWages.setScale(2, RoundingMode.HALF_UP), share), agreedPence != null || postWageAgreed)
                .multiply(debtKeep).setScale(2, RoundingMode.HALF_UP));
        // BUG-10: every club pays its secretary (the player at his own club), no draw (the month's draws stay put)
        expenses.setSecretaryWage(secretaryWage(game != null ? game.getCurrentGame() : null, club, share,
                rules.get(FinanceRules.SECRETARY_WAGE)).multiply(debtKeep).setScale(2, RoundingMode.HALF_UP));
        expenses.setAdministrativeExpenses(scaled(admin.setScale(2, RoundingMode.HALF_UP), share).multiply(keep)
                .setScale(2, RoundingMode.HALF_UP));
        expenses.setStadiumRent(rent);
        expenses.setOtherExpenses(scaled(otherCosts.setScale(2, RoundingMode.HALF_UP), share).multiply(keep)
                .setScale(2, RoundingMode.HALF_UP));
        // FIX-DUES: a member club (MemberClubs counts its socios) takes their monthly dues instead of the weekly
        // members' subscriptions, from the day its country's member row is in force; other clubs keep them
        expenses.setSubscriptions(MemberClubs.memberRow(game != null ? game.getCurrentGame() : null, club,
                gameDate.toLocalDate()) != null ? BigDecimal.ZERO : economy.weeklySubscriptions());
        
        // Player wages (v1.0: from PlayerContract system)
        // CRAM-POLISH: wages follow the price level; ECO-08: a contract's wage is money of the game's own days, so it
        // drifts from the career start only (a 1965 start's wages do not take the jump from the 1888 base year)
        BigDecimal playerWages = com.rndmodgames.futtoboru.system.newgame.Inflation.apply(
                calculatePlayerWages(club, gameDate).add(com.rndmodgames.futtoboru.engine.recruitment.Loans
                        .wageAdjustment(game != null ? game.getCurrentGame() : null, club, gameDate.toLocalDate())),
                com.rndmodgames.futtoboru.system.newgame.Inflation.drift(
                        game != null ? game.getCurrentGame() : null, gameDate.toLocalDate())); // TRF-07: a loan's wage share
        // ECO-11: the contract terms are in the club's own money already; the rest of the week converts below
        boolean ownMoney = BookMoney.rate(club) != null;
        expenses.setPlayerWages(ownMoney ? BigDecimal.ZERO : playerWages);
        // SCOT-PLAY-2: a strictly amateur Scottish club's expenses to its men (broken time, travel), at its policy;
        // worked out in engine pounds like the lines above, booked in the club's own money by weekToBooks below
        expenses.setMenExpenses(com.rndmodgames.futtoboru.system.newgame.Inflation.apply(
                com.rndmodgames.futtoboru.engine.era.AmateurExpenses.weekly(game != null ? game.getCurrentGame() : null,
                        club, gameDate.toLocalDate()), level)); // running costs follow the price level
        
        // Travel expenses (calculated per match, not weekly)
        expenses.setTravelExpenses(BigDecimal.ZERO); // Calculated separately per away match
        
        // Matchday expenses (calculated per match, not weekly)
        expenses.setMatchdayExpenses(BigDecimal.ZERO); // Calculated separately per match
        
        // Calculate total
        expenses.setTotalExpenses(expenses.calculateTotal());
        // ECO-06: worked out in engine pounds, booked in the club's own money (an Argentine club's in pesos m$n)
        BookMoney.weekToBooks(club, expenses);
        if (ownMoney) {
            expenses.setPlayerWages(playerWages.setScale(2, RoundingMode.HALF_UP));
            expenses.setTotalExpenses(expenses.calculateTotal());
        }
        
        return expenses;
    }
    
    /**
     * BUG-10: the week's salary of the club's secretary ({@link StaffRoles#topPostOf}: the player at his own club,
     * an AI club's secretary), {@code wage} ({@code secretary-wage}, CAL-01e) times the club's overhead share;
     * nothing while the post is empty (the day after a dismissal).
     */
    static BigDecimal secretaryWage(SaveGame save, Club club, BigDecimal share, BigDecimal wage) {
        if (save == null || club == null || StaffRoles.topPostOf(save, club) == null) {
            return BigDecimal.ZERO;
        }
        return secretaryCap(club, scaled(wage, share));
    }

    /** ECO-ARG-B: an AI club's staff (trainer, groundsmen) cost at most this share of its players' wage bill (placeholder, D30) */
    static final double STAFF_SHARE_OF_PLAYERS = 0.25;

    /**
     * ECO-ARG-B: a small club of its own money ran the 1888 pounds-a-week staff figures at the price level and paid
     * its trainer and groundsmen as much as its whole squad (Huracan Las Heras 1967: m$n 2.29M against 2.34M). An AI
     * club's staff week is held to {@link #STAFF_SHARE_OF_PLAYERS} of its players' weekly bill; the player's own club
     * pays the wages its committee agreed, and a pound club the base figures.
     *
     * @param pounds the week's staff wages in engine pounds
     * @return the wages in engine pounds
     */
    static BigDecimal staffCap(SaveGame save, Club club, BigDecimal pounds) {
        return staffCap(save, club, pounds, true);
    }

    /**
     * @param agreed true when the player's committee agreed the wages (they stand); ECO-SMALL: the player's club with
     *        no agreed wage pays the base figures, which the cap holds as it does an AI club's
     */
    static BigDecimal staffCap(SaveGame save, Club club, BigDecimal pounds, boolean agreed) {
        if (save == null || club == null || (club == save.getCurrentClub() && agreed) || BookMoney.rate(club) == null) {
            return pounds;
        }
        BigDecimal bill = com.rndmodgames.futtoboru.engine.contracts.ContractTerms.wageBill(club, false);
        if (bill.signum() <= 0) {
            return pounds;
        }
        BigDecimal cap = BookMoney.toPounds(club, bill.multiply(BigDecimal.valueOf(STAFF_SHARE_OF_PLAYERS)))
                .setScale(2, RoundingMode.HALF_UP);
        return pounds.min(cap);
    }

    /** ECO-SMALL: a own-money club's non-wage running costs (upkeep, kit, administration, other) are at most this share of its players' weekly bill (placeholder, D30) */
    static final double RUNNING_SHARE_OF_PLAYERS = 0.3;

    /**
     * ECO-SMALL: the factor (at most 1) that holds the week's non-wage running costs of a club of its own money to
     * {@link #RUNNING_SHARE_OF_PLAYERS} of its players' weekly bill: the 1888 pounds-a-week figures at the price level
     * ran a small interior club (Talleres 1967: m$n 35,000 a week on a squad bill of 16,000) well above its means.
     * A pound club, and a club with no paid squad, runs the base figures (1).
     *
     * @param pounds the week's non-wage running costs in engine pounds, before the cap
     */
    static BigDecimal runningCostFactor(Club club, BigDecimal pounds) {
        if (club == null || BookMoney.rate(club) == null || pounds.signum() <= 0) {
            return BigDecimal.ONE;
        }
        BigDecimal bill = ContractTerms.wageBill(club, false);
        if (bill.signum() <= 0) {
            return BigDecimal.ONE;
        }
        BigDecimal cap = BookMoney.toPounds(club, bill.multiply(BigDecimal.valueOf(RUNNING_SHARE_OF_PLAYERS)));
        return cap.compareTo(pounds) >= 0 ? BigDecimal.ONE : cap.divide(pounds, 6, RoundingMode.HALF_UP);
    }

    /** ECO-ARG-B: the secretary's pay never exceeds this many of the club's average player weeks (placeholder, D30) */
    static final double SECRETARY_WAGE_PLAYERS = 0.5;

    /**
     * ECO-ARG-B: a club that keeps its books in its own money (an Argentine one) pays its secretary no more than
     * {@link #SECRETARY_WAGE_PLAYERS} of an average player week of its own squad, as ECO-INT capped its staff: a
     * small interior club no longer pays the pounds-a-week figure meant for a city club. A pound club, and a club
     * with no paid squad, pays the base wage.
     *
     * @param pounds the week's wage in engine pounds
     * @return the wage in engine pounds
     */
    static BigDecimal secretaryCap(Club club, BigDecimal pounds) {
        if (BookMoney.rate(club) == null) {
            return pounds;
        }
        int paid = 0;
        for (com.rndmodgames.futtoboru.data.PlayerContract c : club.getPlayerContracts()) {
            if (c != null && Boolean.TRUE.equals(c.getIsActive())) {
                paid++;
            }
        }
        BigDecimal bill = com.rndmodgames.futtoboru.engine.contracts.ContractTerms.wageBill(club, false);
        if (paid == 0 || bill.signum() <= 0) {
            return pounds;
        }
        BigDecimal cap = BookMoney.toPounds(club, bill.multiply(BigDecimal.valueOf(SECRETARY_WAGE_PLAYERS))
                .divide(BigDecimal.valueOf(paid), 4, RoundingMode.HALF_UP)).setScale(2, RoundingMode.HALF_UP);
        return pounds.min(cap);
    }

    /** A base overhead times the club's share of it, to the penny */
    private static BigDecimal scaled(BigDecimal amount, BigDecimal share) {
        return amount.multiply(share).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Calculate stadium maintenance (stands, facilities)
     * Base: 5% of stadium value annually
     * Variation: ±20% monthly
     */
    private BigDecimal calculateStadiumMaintenance(Map<String, BigDecimal> rules, BigDecimal stadiumValue,
            Random random) {
        // Annual: 5% of stadium value
        BigDecimal annualMaintenance = stadiumValue.multiply(rules.get(FinanceRules.GROUND_UPKEEP_SHARE));
        BigDecimal weeklyBase = annualMaintenance.divide(BigDecimal.valueOf(52), 4, RoundingMode.HALF_UP);
        
        // Monthly variation: ±20% (0.8 to 1.2)
        double variation = 0.8 + (random.nextDouble() * 0.4);
        
        return weeklyBase.multiply(BigDecimal.valueOf(variation)).setScale(2, RoundingMode.HALF_UP);
    }
    
    /**
     * Calculate pitch maintenance
     * Base: 2% of stadium value annually
     * Variation: ±30% monthly
     * Seasonal: Higher in winter (wet weather)
     */
    private BigDecimal calculatePitchMaintenance(Map<String, BigDecimal> rules, BigDecimal stadiumValue,
            LocalDateTime gameDate, Random random, String country) {
        // Annual: 2% of stadium value
        BigDecimal annualMaintenance = stadiumValue.multiply(rules.get(FinanceRules.PITCH_UPKEEP_SHARE));
        BigDecimal weeklyBase = annualMaintenance.divide(BigDecimal.valueOf(52), 4, RoundingMode.HALF_UP);
        
        // Monthly variation: ±30% (0.7 to 1.3)
        double variation = 0.7 + (random.nextDouble() * 0.6);
        
        // Seasonal multiplier (winter = higher maintenance; ARG-PLAY-2b: the club's hemisphere, Climate)
        double seasonalMultiplier = com.rndmodgames.futtoboru.engine.temporal.Climate.upkeepFactor(
                gameDate.toLocalDate(), country);

        return weeklyBase.multiply(BigDecimal.valueOf(variation))
                         .multiply(BigDecimal.valueOf(seasonalMultiplier))
                         .setScale(2, RoundingMode.HALF_UP);
    }
    
    /**
     * Calculate materials and equipment costs
     * Per player: £0.025-0.060/week
     * Variation: ±25% monthly
     */
    private BigDecimal calculateMaterialsEquipment(Map<String, BigDecimal> rules, int rosterSize, Random random) {
        // Per player weekly cost
        BigDecimal perPlayerCost = between(rules, FinanceRules.KIT_MIN, FinanceRules.KIT_MAX, random.nextDouble());
        
        // Monthly variation: ±25% (0.75 to 1.25)
        double variation = 0.75 + (random.nextDouble() * 0.5);
        
        return perPlayerCost.multiply(BigDecimal.valueOf(rosterSize))
                            .multiply(BigDecimal.valueOf(variation))
                            .setScale(2, RoundingMode.HALF_UP);
    }
    
    /**
     * Calculate staff wages
     * Trainer: £1.00-2.00/week
     * Groundsmen: £0.50-1.00/week per groundsman (1 per 5000 capacity)
     *
     * @return the trainer's wage, all the groundsmen's wages, one groundsman's wage (unrounded)
     */
    private BigDecimal[] calculateStaffWages(Map<String, BigDecimal> rules, int stadiumCapacity, Random random) {
        // Trainer wage
        BigDecimal trainerWage = between(rules, FinanceRules.TRAINER_MIN, FinanceRules.TRAINER_MAX,
                random.nextDouble());

        // Groundsmen (1 per 5000 capacity, minimum 1)
        int numGroundsmen = Math.max(1, stadiumCapacity / rules.get(FinanceRules.CAPACITY_PER_GROUNDSMAN).intValue());
        BigDecimal groundsmanWage = between(rules, FinanceRules.GROUNDSMAN_MIN, FinanceRules.GROUNDSMAN_MAX,
                random.nextDouble());
        return new BigDecimal[] { trainerWage, groundsmanWage.multiply(BigDecimal.valueOf(numGroundsmen)),
                groundsmanWage };
    }
    
    /**
     * Calculate administrative expenses
     * Base: £0.50-2.00/week
     * Scales with roster size
     * Variation: ±15% monthly
     */
    private BigDecimal calculateAdministrativeExpenses(Map<String, BigDecimal> rules, int rosterSize, Random random) {
        // Base weekly cost
        BigDecimal baseAdmin = between(rules, FinanceRules.ADMIN_MIN, FinanceRules.ADMIN_MAX, random.nextDouble());
        
        // Scale with roster size (20 players = 1.0x, 30 players = 1.2x)
        double clubSizeMultiplier = 0.8 + ((double)rosterSize / 20.0 * 0.4);
        
        // Monthly variation: ±15% (0.85 to 1.15)
        double variation = 0.85 + (random.nextDouble() * 0.3);
        
        return baseAdmin.multiply(BigDecimal.valueOf(clubSizeMultiplier))
                        .multiply(BigDecimal.valueOf(variation))
                        .setScale(2, RoundingMode.HALF_UP);
    }
    
    /**
     * Calculate stadium rent (if rented) for a week of the playing season
     * From Stadium data: annualRent / 35 (FIX-ECO: the year's rent is paid over the playing weeks, when the club
     * has the ground; nothing in the close season)
     */
    private BigDecimal calculateStadiumRent(BigDecimal annualRent) {
        if (annualRent == null || annualRent.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }

        return annualRent.divide(BigDecimal.valueOf(ContractCalendar.SEASON_WEEKS), 2, RoundingMode.HALF_UP);
    }

    /**
     * Calculate other expenses
     * Medical, insurance, training, entertainment
     * Variation: ±20% monthly
     *
     * @return medical, insurance, training, entertainment (unrounded)
     */
    private BigDecimal[] calculateOtherExpenses(Map<String, BigDecimal> rules, Random random) {

        // Monthly variation: ±20% (0.8 to 1.2)
        BigDecimal variation = BigDecimal.valueOf(0.8 + (random.nextDouble() * 0.4));

        // Medical, insurance, training, entertainment (draws in this order)
        BigDecimal medical = between(rules, FinanceRules.MEDICAL_MIN, FinanceRules.MEDICAL_MAX, random.nextDouble())
                .multiply(variation);
        BigDecimal insurance = between(rules, FinanceRules.INSURANCE_MIN, FinanceRules.INSURANCE_MAX,
                random.nextDouble()).multiply(variation);
        BigDecimal training = between(rules, FinanceRules.TRAINING_MIN, FinanceRules.TRAINING_MAX,
                random.nextDouble()).multiply(variation);
        BigDecimal entertainment = between(rules, FinanceRules.ENTERTAINMENT_MIN, FinanceRules.ENTERTAINMENT_MAX,
                random.nextDouble()).multiply(variation);

        return new BigDecimal[] { medical, insurance, training, entertainment };
    }
    
    /**
     * The week's pay of the club's men (G-04): each engagement running on {@code gameDate} costs its weekly wage
     * (plus an amateur's expenses) in the playing season and its summer pay in the close season (May-August; nothing
     * for a man without summer pay), see {@link ContractTerms#weeklyPay}.
     *
     * @param club The club
     * @param gameDate the first day of the week booked
     * @return Total weekly player wages
     */
    static BigDecimal calculatePlayerWages(Club club, LocalDateTime gameDate) {
        if (club == null || gameDate == null || club.getPlayerContracts() == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal totalWages = BigDecimal.ZERO;
        for (PlayerContract contract : club.getPlayerContracts()) {
            totalWages = totalWages.add(ContractTerms.weeklyPay(club, contract, gameDate.toLocalDate()));
        }
        return totalWages.setScale(2, RoundingMode.HALF_UP);
    }
}
