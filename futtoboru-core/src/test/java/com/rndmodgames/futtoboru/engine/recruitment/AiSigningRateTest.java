package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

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
        for (int season = 0; season < SEASONS; season++) {
            starts.add(game.getGameDate());
            int before = app.getGameEngine().getAuthorityManager().getSeasonRollovers();
            for (int day = 0; day < 800
                    && app.getGameEngine().getAuthorityManager().getSeasonRollovers() == before; day++) {
                NewGameFixture.play(app, game, 1, true);
                if (day == 30) { // the bands are set by then (day one of a new game has none yet)
                    league.add(leagueClubs(game, CandidatePools.poolSeason(game, game.getGameDate().toLocalDate())));
                }
            }
            money.append(money(game, league.get(season))).append("; ");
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
        assertTrue(rate[0] >= 0.5, "the first season's AI clubs strengthen too: " + why);
        double later = (rate[1] + rate[2]) / 2;
        assertTrue(later >= 2 && later <= 5, "two to five men a League club a season: " + why);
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
