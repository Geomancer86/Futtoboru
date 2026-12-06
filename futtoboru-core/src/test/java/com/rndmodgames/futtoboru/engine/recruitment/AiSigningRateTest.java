package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * AIP-02 (D31): a seeded three-season career from 1888-89 with nobody at the desk; the AI League clubs sign men
 * through their offers at a believable rate (DIV-00 saw 0.33 new men a League club in 1888-89). The first season's
 * squads are the historical lists (18 to 35 men, the season's own arrivals among them), so it is held to less.
 */
@Tag("slow")
class AiSigningRateTest extends BaseTest {

    static final int SEASONS = 3;

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void aiLeagueClubsSignTwoToFiveMenASeason() {
        Futtoboru app = new Futtoboru(Long.getLong("aip02.seed", 1L));
        SaveGame game = NewGameFixture.newGameInSession(app);
        List<Set<Long>> league = new ArrayList<>();
        List<LocalDateTime> starts = new ArrayList<>();
        StringBuilder money = new StringBuilder();
        List<Map<String, Double>> debts = new ArrayList<>();
        for (int season = 0; season < SEASONS; season++) {
            starts.add(game.getGameDate());
            // FIX-AIDEBT3: the season ends on the Football League's own rollover (its table back to nothing played);
            // the rollover counter counts every league, so an Alliance finishing on another day ended a season early
            boolean played = false;
            for (int day = 0; day < 800; day++) {
                NewGameFixture.play(app, game, 1, true);
                if (day == 30) { // the bands are set by then (day one of a new game has none yet)
                    league.add(leagueClubs(game, CandidatePools.poolSeason(game, game.getGameDate().toLocalDate())));
                }
                boolean now = footballLeaguePlayed(game);
                if (played && !now) {
                    break;
                }
                played |= now;
            }
            if (league.size() <= season) { // a season shorter than a month still names its clubs
                league.add(leagueClubs(game, CandidatePools.poolSeason(game, game.getGameDate().toLocalDate())));
            }
            money.append(money(game, league.get(season))).append("; ");
            debts.add(aiDebts(game));
        }
        starts.add(game.getGameDate());
        double[] rate = new double[SEASONS];
        StringBuilder why = new StringBuilder();
        for (int season = 0; season < SEASONS; season++) {
            int signed = 0;
            for (Offer o : game.getOffers()) {
                Club club = game.getClubById(o.getClub());
                if (Offer.ACCEPTED.equals(o.getStatus()) && o.getMade() != null && club != null
                        && !Shortlists.isHuman(game, club) && league.get(season).contains(club.getId())
                        && !o.getMade().isBefore(starts.get(season)) && o.getMade().isBefore(starts.get(season + 1))) {
                    signed++;
                }
            }
            rate[season] = signed / (double) league.get(season).size();
            why.append(String.format(Locale.ROOT, "season %d: %d men, %d clubs, %.2f a club; ", season + 1, signed,
                    league.get(season).size(), rate[season]));
        }
        System.out.println("AIP-02 AI money at each season's end " + money);
        System.out.println("AIP-02 AI books over the run " + books(game));
        System.out.println("AIP-02 AI League signings " + why);
        StringBuilder owed = new StringBuilder();
        for (Map<String, Double> d : debts) {
            owed.append(String.format(Locale.ROOT, "GBP %.0f (most %.0f); ",
                    d.values().stream().mapToDouble(Double::doubleValue).sum(),
                    d.values().stream().mapToDouble(Double::doubleValue).max().orElse(0)));
        }
        System.out.println("AIP-02 AI debt at each season's end " + owed);
        assertTrue(rate[0] >= 0.5, "the first season's AI clubs strengthen too: " + why);
        double later = (rate[1] + rate[2]) / 2;
        assertTrue(later >= 2 && later <= 5, "two to five men a League club a season: " + why);
        assertAiDebtBounded(debts);
    }

    /**
     * FIX-AIDEBT (D31) guard: strengthening must not run the AI clubs into debt. At each season's end the AI clubs'
     * summed debt stays under {@link #AI_DEBT_SUM}, no club owes more than {@link #AI_DEBT_CLUB}, and no club is in
     * debt at every season's end with the debt growing each time beyond {@link #AI_DEBT_SLIDE} (a club sliding).
     * Placeholders (D30): 14 seeded runs (seeds 1-8 at FIX-AIDEBT, 1-6 either side of AIP-02) saw at most £1,471
     * summed, £431 one club, and no slide past £120 but Sheffield Wednesday's unsourced rent (£268, ALL-01e).
     */
    static void assertAiDebtBounded(List<Map<String, Double>> debts) {
        for (int s = 0; s < debts.size(); s++) {
            double sum = 0;
            for (Map.Entry<String, Double> e : debts.get(s).entrySet()) {
                sum += e.getValue();
                assertTrue(e.getValue() <= AI_DEBT_CLUB, "season " + (s + 1) + ": " + e.getKey() + " owes GBP "
                        + Math.round(e.getValue()) + " at the season's end; " + debts.get(s));
            }
            assertTrue(sum <= AI_DEBT_SUM, "season " + (s + 1) + ": the AI clubs owe GBP " + Math.round(sum)
                    + " at the season's end; " + debts.get(s));
        }
        for (String club : debts.get(0).keySet()) {
            if (SLIDES_IN_HISTORY.contains(club)) {
                continue; // still held to AI_DEBT_CLUB and AI_DEBT_SUM above
            }
            boolean sliding = true;
            for (int s = 1; s < debts.size() && sliding; s++) {
                Double before = debts.get(s - 1).get(club);
                Double now = debts.get(s).get(club);
                sliding = before != null && now != null && now > before;
            }
            double last = debts.get(debts.size() - 1).getOrDefault(club, 0.0);
            assertTrue(!sliding || debts.size() < 2 || last <= AI_DEBT_SLIDE,
                    club + " slides into debt season on season: " + debts);
        }
    }

    /**
     * FIX-AIDEBT4 (D31): clubs whose slide into debt is their history, left out of the slide check only (the per-club
     * and summed caps still hold them). Sunderland Albion: since TRAVEL-01 (cc537239) a far north-east Alliance club
     * pays £150-175 a season in away fares against ~£200 of Alliance gates, with a wage bill already at the floor
     * (about £2 a week); no spending of its own drives the debt. History agrees: it paid most of the visitors' railway
     * fares in the Alliance, lost over £700 on £2,358 of income in 1890-91, left the Alliance for the expense of
     * those fares and was wound up in May 1892 (https://en.wikipedia.org/wiki/Sunderland_Albion_F.C.).
     */
    static final Set<String> SLIDES_IN_HISTORY = Set.of("Sunderland Albion");

    /** FIX-AIDEBT: the summed season-end debt of the AI clubs (pounds, placeholder D30) */
    static final double AI_DEBT_SUM = 2000;
    /** FIX-AIDEBT: what one AI club may owe at a season's end (pounds, placeholder D30) */
    static final double AI_DEBT_CLUB = 600;
    /** FIX-AIDEBT: how deep a club in debt at every season's end, deeper each time, may get (pounds, placeholder D30) */
    static final double AI_DEBT_SLIDE = 200;

    /** the AI clubs in debt now, by name: what each owes (pounds) */
    private static Map<String, Double> aiDebts(SaveGame game) {
        Map<String, Double> out = new TreeMap<>();
        for (Club c : ContractManager.uniqueClubs(game)) {
            BigDecimal bal = c.getClubBalance();
            if (c.getId() != null && !Shortlists.isHuman(game, c) && bal != null && bal.signum() < 0) {
                out.put(c.getName(), -bal.doubleValue());
            }
        }
        return out;
    }

    /** AI clubs at the season's end: League and others, how many in debt, their debt and weekly wage bill (pounds) */
    private static String money(SaveGame game, Set<Long> league) {
        int[] inDebt = new int[2];
        double[] debt = new double[2];
        double[] wages = new double[2];
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c.getId() == null || Shortlists.isHuman(game, c)) {
                continue;
            }
            int k = league.contains(c.getId()) ? 0 : 1;
            BigDecimal bal = c.getClubBalance() != null ? c.getClubBalance() : BigDecimal.ZERO;
            if (bal.signum() < 0) {
                inDebt[k]++;
                debt[k] -= bal.doubleValue();
            }
            wages[k] += ContractTerms.wageBill(c, false).doubleValue();
        }
        return String.format(Locale.ROOT, "League %d in debt (GBP %.0f), wages GBP %.0f/wk; others %d in debt (GBP %.0f),"
                + " wages GBP %.0f/wk", inDebt[0], debt[0], wages[0], inDebt[1], debt[1], wages[1]);
    }

    /** AI clubs' books over the run (pounds): player wages, one-off payments, all expenses */
    private static String books(SaveGame game) {
        double wages = 0;
        double oneOff = 0;
        double all = 0;
        double net = 0;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c.getId() == null || Shortlists.isHuman(game, c) || c.getExpensesHistory() == null) {
                continue;
            }
            net += c.getClubBalance() != null ? c.getClubBalance().doubleValue() : 0;
            for (com.rndmodgames.futtoboru.data.ClubExpenses e : c.getExpensesHistory()) {
                wages += e.getPlayerWages() != null ? e.getPlayerWages().doubleValue() : 0;
                all += e.getTotalExpenses() != null ? e.getTotalExpenses().doubleValue() : 0;
                if (Shortlists.ONE_OFF.equals(e.getPeriodType()) && e.getTotalExpenses() != null) {
                    oneOff += e.getTotalExpenses().doubleValue();
                }
            }
        }
        return String.format(Locale.ROOT, "player wages GBP %.0f, one-off payments GBP %.0f, all expenses GBP %.0f; balances"
                + " at the end GBP %.0f net", wages, oneOff, all, net);
    }

    /** @return whether the Football League's table shows a match played (false again once it rolls over) */
    private static boolean footballLeaguePlayed(SaveGame game) {
        com.rndmodgames.futtoboru.data.League fl = com.rndmodgames.futtoboru.engine.season.Leagues.topOf(game, com.rndmodgames.futtoboru.engine.season.Leagues.ENGLAND_FL);
        if (fl == null || fl.getLeagueClubs() == null) {
            return false;
        }
        for (Club c : fl.getLeagueClubs()) {
            if (c != null && c.getMatchesPlayed() != null && c.getMatchesPlayed() > 0) {
                return true;
            }
        }
        return false;
    }

    private static Set<Long> leagueClubs(SaveGame game, int season) {
        Set<Long> out = new HashSet<>();
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c.getId() != null && ContractBand.LEAGUE.equals(ContractManager.bandOf(game, c, season).getStanding())) {
                out.add(c.getId());
            }
        }
        return out;
    }
}
