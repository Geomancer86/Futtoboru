package com.rndmodgames.futtoboru.engine.recruitment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.recruitment.Loan;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.era.PostwarRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-07 (D73, docs/design/TRANSFERS_ABROAD.md 5.5): loans. The era parameter {@code league.loansPerSeason} (the
 * Football League's 2 from 1966-67, event {@code league-1966-loans}; 0 before) is read for a club's league through
 * the scoped read, and caps both the men a club takes in and the men it lends out in one season. A loan is domestic,
 * costs no fee and runs to the season's end (the day the retained lists open): the man moves to the borrower's squad
 * with his engagement (so he plays for the borrower, team sheet and all, and not for his club), the borrower pays his
 * wage ({@link #BORROWER_WAGE_SHARE}, placeholder D30), and he goes back on {@link Loan#getReturnOn()}. No loan is
 * agreed in the close season or after the borrower's league transfer deadline (TRF-06). AI clubs lend and borrow by
 * the same rules (D31): on Mondays a club short of fit men takes a young man in, and a club with a full squad lends
 * its youngest out. Before the event the cap is 0 and nothing happens (no draw).
 */
public final class Loans {

    /** the share of a loaned man's wage the borrower pays (the rest stays with his club); placeholder (D30) */
    static final double BORROWER_WAGE_SHARE = 1.0;
    /** a "young man" AI clubs lend out (his age on the day); placeholder (D30) */
    static final int YOUNG_AGE = 21;
    /** an AI club with fewer fit men than this looks for cover; placeholder (D30) */
    static final int COVER_FIT_MEN = 13;
    /** the chance a Monday that an AI club needing cover (or with men to spare) acts; placeholder (D30) */
    static final double AI_CHANCE_A_WEEK = 0.5;

    private static final Map<EraProfile, Map<String, Map<LocalDate, Integer>>> CACHE = new ConcurrentHashMap<>();

    private Loans() {
    }

    // ------------------------------------------------------------------------------------------- the rule

    /** The loans {@code club} may take in (and lend out) a season on {@code day}: 0 before the event, or outside a league. */
    public static int cap(SaveGame game, Club club, LocalDate day) {
        String league = TransferDeadline.leagueOf(game, club);
        if (league == null || day == null) {
            return 0;
        }
        int era = CACHE.computeIfAbsent(EraRules.profile(), p -> new ConcurrentHashMap<>())
                .computeIfAbsent(league, l -> new ConcurrentHashMap<>())
                .computeIfAbsent(day, d -> Math.max(0, PostwarRules.loansPerSeason(EraRules.at(d, null, league))));
        if (era > 0) {
            return era;
        }
        // ARGD-07: a market whose law allows loans (Argentina's cesion temporaria, 1973) names its own cap
        Integer market = TransferMarkets.forClub(club, day).loansPerSeason();
        return market != null ? Math.max(0, market) : 0;
    }

    /** The engagement season holding {@code day} for {@code club}. */
    static int seasonOf(Club club, LocalDate day) {
        return ContractCalendar.seasonOf(club, day);
    }

    /**
     * The day a loan made on {@code day} ends: the season's end, when the retained lists open; ARGD-07: never later
     * than the lender's market's {@code loanMaxMonths} after the day (Ley 20.160 Art. 15: at most one year).
     */
    public static LocalDate returnDay(Club lender, LocalDate day) {
        LocalDate end = ContractCalendar.retainedListOpens(lender, seasonOf(lender, day));
        Integer months = day != null ? TransferMarkets.forClub(lender, day).loanMaxMonths() : null;
        if (months != null && months > 0 && end.isAfter(day.plusMonths(months))) {
            end = day.plusMonths(months);
        }
        return end;
    }

    /** How many men {@code club} has taken in this season (running or back). */
    public static int takenIn(SaveGame game, Club club, int season) {
        int n = 0;
        for (Loan l : game.getLoans()) {
            if (l.getSeason() == season && Objects.equals(club.getId(), l.getBorrower())) {
                n++;
            }
        }
        return n;
    }

    /** How many men {@code club} has lent out this season (running or back). */
    public static int lentOut(SaveGame game, Club club, int season) {
        int n = 0;
        for (Loan l : game.getLoans()) {
            if (l.getSeason() == season && Objects.equals(club.getId(), l.getLender())) {
                n++;
            }
        }
        return n;
    }

    /** The loans running now that touch {@code club} (in or out), in the order they were made. */
    public static List<Loan> running(SaveGame game, Club club) {
        List<Loan> out = new ArrayList<>();
        for (Loan l : game.getLoans()) {
            if (!l.isReturned() && (Objects.equals(club.getId(), l.getBorrower())
                    || Objects.equals(club.getId(), l.getLender()))) {
                out.add(l);
            }
        }
        return out;
    }

    /** True while {@code p} is on loan at {@code club} (his engagement names the club that lent him). */
    public static boolean onLoan(Club club, Player p) {
        PlayerContract c = club != null && p != null && p.getId() != null ? club.getContractForPlayer(p.getId()) : null;
        return c != null && c.isOnLoan();
    }

    /**
     * The bundle key saying why {@code lender} may not lend {@code p} to {@code borrower} on {@code day}, or null when
     * the loan may be made. The text takes {0} the cap, {1} the borrower's transfer deadline.
     */
    public static String whyNot(SaveGame game, Club lender, Club borrower, Player p, LocalDate day) {
        if (game == null || lender == null || borrower == null || p == null || p.getId() == null || day == null) {
            return "trf07_why_none";
        }
        if (Objects.equals(lender.getId(), borrower.getId())) {
            return "trf07_why_same_club";
        }
        int capIn = cap(game, borrower, day);
        int capOut = cap(game, lender, day);
        if (capIn <= 0 || capOut <= 0) {
            return "trf07_why_no_loans";
        }
        if (!Objects.equals(ContractCalendar.countryOf(lender), ContractCalendar.countryOf(borrower))) {
            return "trf07_why_abroad";
        }
        if (!TransferGates.allowed(p, lender, borrower, day)) {
            return "trf10_loan_why_gate"; // TRF-10: the three gates (domestic loans pass without a read)
        }
        if (ContractCalendar.isCloseSeason(borrower, day) || !day.isBefore(returnDay(lender, day))) {
            return "trf07_why_season";
        }
        if (TransferDeadline.passed(game, borrower, day)) {
            return "trf07_why_deadline";
        }
        if (TransferWindow.closed(game, borrower, lender, day)) {
            return Signings.WHY_WINDOW; // ARGD-07: no loan while the window is closed (the Nacional)
        }
        PlayerContract c = lender.getContractForPlayer(p.getId());
        if (c == null || !ContractManager.containsSame(lender.getPlayers(), p)) {
            return "trf07_why_not_his";
        }
        if (c.isOnLoan()) {
            return "trf07_why_on_loan";
        }
        if (p.getRegistrationDue() != null || Registrations.pendingOf(game, p.getId()) != null) {
            return "trf07_why_registration";
        }
        if (takenIn(game, borrower, seasonOf(borrower, day)) >= capIn) {
            return "trf07_why_cap_in";
        }
        if (lentOut(game, lender, seasonOf(lender, day)) >= capOut) {
            return "trf07_why_cap_out";
        }
        if (!Poaching.canLose(lender, p)) {
            return "trf07_why_thin";
        }
        return null;
    }

    /** {@link #whyNot} in words (the cap and the borrower's deadline filled in), or null when the loan may be made. */
    public static String whyText(SaveGame game, Club lender, Club borrower, Player p, LocalDate day) {
        String key = whyNot(game, lender, borrower, p, day);
        if (key == null) {
            return null;
        }
        LocalDate deadline = borrower != null && day != null ? TransferDeadline.deadlineFor(game, borrower, day) : null;
        return LanguageModLoader.format(key, cap(game, borrower != null ? borrower : lender, day),
                deadline != null ? GameFormat.mediumDate(deadline) : "");
    }

    // ------------------------------------------------------------------------------------------- the move

    /**
     * {@code lender} lends {@code p} to {@code borrower} until the season's end, no fee: he moves to the borrower's
     * squad with his engagement (the borrower pays it), and his club's team sheet forgets him.
     *
     * @return the loan, or null when {@link #whyNot} refuses it
     */
    public static Loan lend(SaveGame game, Club lender, Club borrower, Player p, LocalDateTime now) {
        LocalDate day = now != null ? now.toLocalDate() : null;
        if (whyNot(game, lender, borrower, p, day) != null) {
            return null;
        }
        PlayerContract c = lender.getContractForPlayer(p.getId());
        ContractManager.removeSame(lender.getPlayers(), p);
        lender.getPlayerContracts().remove(c);
        c.setClubId(borrower.getId());
        c.setLoanFrom(lender.getId());
        Residency.arrive(p, lender, borrower, day); // TRF-12: a loan abroad starts his clock there
        borrower.getPlayers().add(p);
        borrower.addPlayerContract(c);
        if (p.getPerson() != null) {
            p.getPerson().setCurrentClubId(borrower.getId());
        }
        if (lender.getTeamSheet() != null) {
            TeamSheets.standing(lender); // his club's standing sheet forgets him
        }
        Loan loan = new Loan(game.getIdAllocator().nextId(), p.getId(), lender.getId(), borrower.getId(),
                seasonOf(lender, day), now, returnDay(lender, day).atStartOfDay());
        game.getLoans().add(loan);
        return loan;
    }

    /** He goes back: off the borrower's squad and books, onto his club's with his engagement. */
    static void bringBack(SaveGame game, Loan loan) {
        loan.setReturned(true);
        Club lender = clubOf(game, loan.getLender());
        Club borrower = clubOf(game, loan.getBorrower());
        Player p = borrower != null ? playerOf(borrower, loan.getPlayer()) : null;
        if (lender == null || borrower == null || p == null) {
            return; // he left the borrower some other way: nothing to bring back
        }
        PlayerContract c = borrower.getContractForPlayer(p.getId());
        ContractManager.removeSame(borrower.getPlayers(), p);
        if (c != null) {
            borrower.getPlayerContracts().remove(c);
            c.setClubId(lender.getId());
            c.setLoanFrom(null);
            lender.addPlayerContract(c);
        }
        lender.getPlayers().add(p);
        Residency.arrive(p, borrower, lender, game.getGameDate() != null ? game.getGameDate().toLocalDate()
                : loan.getReturnOn() != null ? loan.getReturnOn().toLocalDate() : null); // TRF-12: home again
        if (p.getPerson() != null) {
            p.getPerson().setCurrentClubId(lender.getId());
        }
        if (borrower.getTeamSheet() != null) {
            TeamSheets.standing(borrower);
        }
    }

    /** The men whose loans end on or before {@code day} go back to their clubs. */
    public static int returnDue(SaveGame game, LocalDate day) {
        int n = 0;
        for (Loan l : new ArrayList<>(game.getLoans())) {
            if (!l.isReturned() && l.getReturnOn() != null && !day.isBefore(l.getReturnOn().toLocalDate())) {
                bringBack(game, l);
                n++;
            }
        }
        return n;
    }

    // ------------------------------------------------------------------------------------------- the day

    /**
     * Daily (every club, D31): loans that have run their course end; on Mondays AI clubs lend and borrow. Nothing is
     * drawn while no club has a loan allowance (every season before the event).
     */
    public static void daily(SaveGame game, LocalDateTime now, RandomSource root) {
        if (game == null || now == null) {
            return;
        }
        LocalDate day = now.toLocalDate();
        returnDue(game, day);
        if (day.getDayOfWeek() == DayOfWeek.MONDAY && root != null) {
            aiLoans(game, now, root);
        }
    }

    /**
     * The AI side (D31): a club short of fit men takes a young man in from a club that can spare him; a club with a
     * full squad lends its youngest man to the club most in need. One loan a club a week at most, by the same rules
     * (cap, deadline, season) as the player's club.
     *
     * @return how many loans were made
     */
    static int aiLoans(SaveGame game, LocalDateTime now, RandomSource root) {
        LocalDate day = now.toLocalDate();
        List<Club> clubs = ContractManager.uniqueClubs(game);
        int made = 0;
        for (Club club : clubs) {
            if (club.getId() == null || Shortlists.isHuman(game, club) || cap(game, club, day) <= 0) {
                continue;
            }
            boolean needs = needsCover(game, club, day);
            boolean spare = !needs && hasSpare(game, club, day);
            if (!needs && !spare) {
                continue;
            }
            RandomSource rng = root.fork("loans:ai:" + CandidateSources.clubKey(club) + ":" + day);
            if (rng.nextDouble() >= AI_CHANCE_A_WEEK) {
                continue;
            }
            Pair pair = needs ? coverFor(game, clubs, club, day) : outFor(game, clubs, club, day);
            if (pair != null && lend(game, pair.lender, pair.borrower, pair.man, now) != null) {
                made++;
            }
        }
        return made;
    }

    private record Pair(Club lender, Club borrower, Player man) {
    }

    /** True when an AI club has too few fit men (or too few men) and may take one in. */
    static boolean needsCover(SaveGame game, Club club, LocalDate day) {
        ContractBand band = ContractManager.bandOf(game, club, CandidatePools.poolSeason(game, day));
        return TeamSheets.available(club).size() < COVER_FIT_MEN || club.getPlayers().size() < band.getMinimumSquad();
    }

    /** True when an AI club's squad is full: it may lend a young man out. */
    static boolean hasSpare(SaveGame game, Club club, LocalDate day) {
        ContractBand band = ContractManager.bandOf(game, club, CandidatePools.poolSeason(game, day));
        return club.getPlayers().size() >= band.getSquadSize() && club.getPlayers().size() > band.getMinimumSquad();
    }

    /** The young man {@code borrower} takes in: from the AI club with the most men, its youngest who may go. */
    private static Pair coverFor(SaveGame game, List<Club> clubs, Club borrower, LocalDate day) {
        Pair best = null;
        int bestSize = -1;
        for (Club lender : clubs) {
            if (lender.getId() == null || lender == borrower || Shortlists.isHuman(game, lender)
                    || needsCover(game, lender, day)) {
                continue;
            }
            Player man = youngest(game, lender, borrower, day);
            if (man != null && lender.getPlayers().size() > bestSize) {
                best = new Pair(lender, borrower, man);
                bestSize = lender.getPlayers().size();
            }
        }
        return best;
    }

    /** Where {@code lender}'s youngest man goes: the AI club most short of fit men that may take him. */
    private static Pair outFor(SaveGame game, List<Club> clubs, Club lender, LocalDate day) {
        Pair best = null;
        int fewest = Integer.MAX_VALUE;
        for (Club borrower : clubs) {
            if (borrower.getId() == null || borrower == lender || Shortlists.isHuman(game, borrower)
                    || hasSpare(game, borrower, day)) {
                continue;
            }
            int fit = TeamSheets.available(borrower).size();
            if (fit >= fewest) {
                continue;
            }
            Player man = youngest(game, lender, borrower, day);
            if (man != null) {
                best = new Pair(lender, borrower, man);
                fewest = fit;
            }
        }
        return best;
    }

    /** {@code lender}'s youngest man of {@link #YOUNG_AGE} or under who may go to {@code borrower} and whose wage it can pay. */
    private static Player youngest(SaveGame game, Club lender, Club borrower, LocalDate day) {
        Player best = null;
        int bestAge = Integer.MAX_VALUE;
        for (Player p : lender.getPlayers()) {
            if (p == null || p.getPerson() == null || p.getPerson().getBirthDate() == null) {
                continue;
            }
            int age = ContractTerms.age(p, day);
            if (age > YOUNG_AGE || age >= bestAge || whyNot(game, lender, borrower, p, day) != null) {
                continue;
            }
            PlayerContract c = lender.getContractForPlayer(p.getId());
            int pence = Signings.pence(borrowerShare(c != null ? c.getWeeklyWage() : BigDecimal.ZERO));
            if (pence > 0 && !Signings.affords(borrower, pence)) {
                continue;
            }
            best = p;
            bestAge = age;
        }
        return best;
    }

    // ------------------------------------------------------------------------------------------- wages

    /** The borrower's share of a weekly wage (pounds). */
    public static BigDecimal borrowerShare(BigDecimal weekly) {
        return share(weekly, BORROWER_WAGE_SHARE);
    }

    private static BigDecimal share(BigDecimal weekly, double share) {
        return weekly == null ? BigDecimal.ZERO
                : weekly.multiply(BigDecimal.valueOf(share)).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * The week's correction to {@code club}'s wage bill for its loans: the borrower books a loaned man's engagement
     * (it travels with him), so the lender pays back the part the borrower does not carry. 0 while
     * {@link #BORROWER_WAGE_SHARE} is 1 (the borrower pays it all).
     */
    public static BigDecimal wageAdjustment(SaveGame game, Club club, LocalDate day) {
        return wageAdjustment(game, club, day, BORROWER_WAGE_SHARE);
    }

    static BigDecimal wageAdjustment(SaveGame game, Club club, LocalDate day, double share) {
        if (game == null || club == null || club.getId() == null || day == null || share >= 1.0
                || game.getLoans().isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (Loan l : game.getLoans()) {
            boolean in = club.getId().equals(l.getBorrower());
            boolean out = club.getId().equals(l.getLender());
            if (l.isReturned() || (!in && !out)) {
                continue;
            }
            Club borrower = in ? club : clubOf(game, l.getBorrower());
            PlayerContract c = borrower != null ? borrower.getContractForPlayer(l.getPlayer()) : null;
            if (c == null) {
                continue;
            }
            BigDecimal rest = ContractTerms.weeklyPay(borrower, c, day).subtract(
                    share(ContractTerms.weeklyPay(borrower, c, day), share));
            // ECO-11: the engagement is in the borrower's money; the lender pays its part in its own
            total = in ? total.subtract(rest)
                    : total.add(com.rndmodgames.futtoboru.engine.finances.BookMoney.convert(borrower, club, rest));
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    // ------------------------------------------------------------------------------------------- the screen

    /** One man the player's club could borrow, with the club that would lend him. */
    public record Offer(Player man, Club lender) {
    }

    /**
     * The men the player's club could take in on {@code day}: AI clubs' young men ({@link #YOUNG_AGE} and two years
     * over) that may go to it, the youngest first, at most {@code max}. Empty when the club may take no one in.
     */
    public static List<Offer> borrowable(SaveGame game, Club club, LocalDate day, int max) {
        List<Offer> out = new ArrayList<>();
        if (game == null || club == null || cap(game, club, day) <= 0) {
            return out;
        }
        for (Club lender : ContractManager.uniqueClubs(game)) {
            if (lender.getId() == null || lender == club || Shortlists.isHuman(game, lender)) {
                continue;
            }
            for (Player p : lender.getPlayers()) {
                if (p != null && p.getPerson() != null && p.getPerson().getBirthDate() != null
                        && ContractTerms.age(p, day) <= YOUNG_AGE + 2
                        && whyNot(game, lender, club, p, day) == null) {
                    out.add(new Offer(p, lender));
                }
            }
        }
        out.sort((a, b) -> Integer.compare(ContractTerms.age(a.man(), day), ContractTerms.age(b.man(), day)));
        return out.size() > max ? new ArrayList<>(out.subList(0, max)) : out;
    }

    /** The AI club that would take {@code p} on loan from {@code lender}: the one shortest of fit men; null for none. */
    public static Club borrowerFor(SaveGame game, Club lender, Player p, LocalDate day) {
        Club best = null;
        int fewest = Integer.MAX_VALUE;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c.getId() == null || c == lender || Shortlists.isHuman(game, c)
                    || whyNot(game, lender, c, p, day) != null) {
                continue;
            }
            int fit = TeamSheets.available(c).size();
            if (fit < fewest) {
                best = c;
                fewest = fit;
            }
        }
        return best;
    }

    /** The club with id {@code id} among the world's clubs, or null. */
    public static Club clubOf(SaveGame game, Long id) {
        if (id == null) {
            return null;
        }
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (id.equals(c.getId())) {
                return c;
            }
        }
        return null;
    }

    private static Player playerOf(Club club, Long id) {
        for (Player p : club.getPlayers()) {
            if (p != null && id != null && id.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }

    /** The loan of {@code p} running now, or empty. */
    public static Optional<Loan> runningOf(SaveGame game, Player p) {
        for (Loan l : game.getLoans()) {
            if (!l.isReturned() && p != null && Objects.equals(p.getId(), l.getPlayer())) {
                return Optional.of(l);
            }
        }
        return Optional.empty();
    }
}
