package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.FinancialSnapshot;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.finances.ClubBooks;
import com.rndmodgames.futtoboru.engine.finances.FinanceWords;
import com.rndmodgames.futtoboru.engine.finances.FinancialSnapshots;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.season.AnnualMeeting;
import com.rndmodgames.futtoboru.system.SaveGame;

/** SAVE-03: old expense records roll into months; every total and every reader's figure stays the same. */
class SaveBooksRollupTests {

    static final LocalDateTime START = LocalDateTime.of(1888, 9, 8, 4, 0);
    static final LocalDateTime TODAY = LocalDateTime.of(1891, 7, 20, 4, 0);

    /** The categories of a record, each read the way the readers read it. */
    static final List<Function<ClubExpenses, BigDecimal>> CATEGORIES = List.of(ClubExpenses::getPlayerWages,
            ClubExpenses::getStaffWages, ClubExpenses::getSecretaryWage, ClubExpenses::getStadiumMaintenance,
            ClubExpenses::getPitchMaintenance, ClubExpenses::getMaterialsEquipment, ClubExpenses::getTravelExpenses,
            ClubExpenses::getMatchdayExpenses, ClubExpenses::getAdministrativeExpenses, ClubExpenses::getStadiumRent,
            ClubExpenses::getOtherExpenses, ClubExpenses::getInterestExpenses, ClubExpenses::getSubscriptions,
            ClubExpenses::getOtherIncome, ClubExpenses::getTotalExpenses);

    private static BigDecimal d(String s) {
        return new BigDecimal(s);
    }

    /** A club with three seasons of weekly books (amounts in pence that vary), one-offs and weekly snapshots. */
    static Club club() {
        Club club = new Club("Rollup Rovers");
        club.setId(7L);
        BigDecimal balance = d("400.00");
        int w = 0;
        for (LocalDateTime at = START; at.isBefore(TODAY); at = at.plusWeeks(1), w++) {
            ClubExpenses e = new ClubExpenses(club.getId(), at, at.plusWeeks(1), "WEEKLY");
            e.setPlayerWages(d("12.00").add(BigDecimal.valueOf(w % 7, 2)));
            e.setStaffWages(d("1.50"));
            e.setSecretaryWage(w % 2 == 0 ? d("0.75") : d("0.00"));
            e.setStadiumMaintenance(BigDecimal.valueOf(100 + w % 13, 2));
            e.setPitchMaintenance(d("0.25"));
            e.setMaterialsEquipment(BigDecimal.valueOf(w % 5, 1));
            e.setTravelExpenses(w % 2 == 1 ? d("3.10") : BigDecimal.ZERO);
            e.setMatchdayExpenses(d("0.4166"));
            e.setAdministrativeExpenses(d("0.20"));
            e.setStadiumRent(d("0.9615"));
            e.setOtherExpenses(d("0.05"));
            e.setInterestExpenses(w > 60 ? d("0.0833") : BigDecimal.ZERO);
            e.setSubscriptions(d("2.3077"));
            e.setRosterSize(20);
            e.setStadiumCapacity(8000);
            e.setStadiumValue(d("1500"));
            e.calculateTotal();
            club.addExpense(e);
            if (w % 3 == 0) {
                ClubExpenses advert = new ClubExpenses(club.getId(), at.plusDays(2), at.plusDays(2), Shortlists.ONE_OFF);
                advert.setAdministrativeExpenses(BigDecimal.valueOf(25 + w, 2));
                advert.calculateTotal();
                club.addExpense(advert);
            }
            if (w % 5 == 0) {
                ClubExpenses fee = new ClubExpenses(club.getId(), at.plusDays(3), at.plusDays(3), Shortlists.ONE_OFF);
                fee.setOtherIncome(BigDecimal.valueOf(300 + w, 2));
                fee.calculateTotal();
                club.addExpense(fee);
            }
            if (w % 11 == 0) {
                ClubExpenses training = new ClubExpenses(club.getId(), at.plusDays(4), at.plusDays(4), Shortlists.ONE_OFF);
                training.setOtherExpenses(d("4.00"));
                training.calculateTotal();
                club.addExpense(training);
            }
            balance = balance.add(d("18.00")).subtract(e.getTotalExpenses());
            FinancialSnapshot s = new FinancialSnapshot(club.getId(), at, balance);
            s.setPeriodType("WEEKLY");
            s.setIncome(d("18.00"));
            s.setExpenditure(e.getTotalExpenses());
            s.setPlayerWages(e.getPlayerWages());
            club.addFinancialSnapshot(s);
        }
        // the one-offs of this week, booked after the last weekly books (the week's snapshot reads them)
        ClubExpenses late = new ClubExpenses(club.getId(), TODAY.minusDays(1), TODAY.minusDays(1), Shortlists.ONE_OFF);
        late.setAdministrativeExpenses(d("0.35"));
        late.calculateTotal();
        club.addExpense(late);
        club.setClubBalance(balance);
        club.setSeasonIncome(d("120"));
        club.setSeasonExpenditure(d("90"));
        return club;
    }

    static SaveGame game(Club club) {
        SaveGame game = new SaveGame();
        game.setGameDate(TODAY);
        game.setAllClubs(new ArrayList<>(List.of(club)));
        return game;
    }

    /** Each category's total per season (seasons start on 1 May) and kind of book (one-off or not). */
    static Map<String, BigDecimal> totals(Club club) {
        Map<String, BigDecimal> t = new TreeMap<>();
        for (ClubExpenses e : club.getExpensesHistory()) {
            LocalDateTime at = e.getPeriodStart();
            int season = at.getMonthValue() >= 5 ? at.getYear() : at.getYear() - 1;
            String kind = Shortlists.ONE_OFF.equals(e.getPeriodType()) ? "oneoff" : "books";
            for (int c = 0; c < CATEGORIES.size(); c++) {
                t.merge(season + "/" + kind + "/" + c, CATEGORIES.get(c).apply(e), BigDecimal::add);
            }
        }
        t.replaceAll((k, v) -> v.stripTrailingZeros());
        return t;
    }

    /** What the readers of the books show. */
    static List<String> readers(Club club) {
        List<String> out = new ArrayList<>();
        LocalDateTime season = ContractCalendar.nextSeasonStart(1890);
        LocalDateTime lastSeason = ContractCalendar.nextSeasonStart(1889);
        out.add("words " + FinanceWords.of(club, season));
        out.add("words start " + FinanceWords.of(club, START));
        for (com.rndmodgames.futtoboru.data.AnnualMeetingRecord.Line l : AnnualMeeting.accounts(club, lastSeason, season.minusDays(1))) {
            out.add("agm " + l.getKey() + " " + l.getAmount().stripTrailingZeros());
        }
        for (com.rndmodgames.futtoboru.data.AnnualMeetingRecord.Line l : AnnualMeeting.accounts(club, season, TODAY)) {
            out.add("agm now " + l.getKey() + " " + l.getAmount().stripTrailingZeros());
        }
        out.add("books share " + ClubBooks.carriedShare(club, TODAY.toLocalDate()));
        out.add("books means " + ClubBooks.means(club, TODAY.toLocalDate()));
        // the week's snapshot (one-offs since the last books): taken, read and taken back
        List<ClubExpenses> books = club.getExpensesHistory();
        ClubExpenses lastWeek = null;
        for (int i = books.size() - 1; i >= 0 && lastWeek == null; i--) {
            lastWeek = "WEEKLY".equals(books.get(i).getPeriodType()) ? books.get(i) : null;
        }
        FinancialSnapshot s = FinancialSnapshots.weekly(club, lastWeek, TODAY);
        club.getFinancialHistory().remove(s);
        out.add("snapshot " + s.getIncome() + " " + s.getExpenditure() + " " + s.getOtherIncome());
        return out;
    }

    @Test
    void oldBooksRollIntoMonthsAndEveryTotalStays() {
        Club club = club();
        Map<String, BigDecimal> before = totals(club);
        int records = club.getExpensesHistory().size();

        SavePruning.Result r = SavePruning.prune(game(club), TODAY);

        int after = club.getExpensesHistory().size();
        assertEquals(records - after, r.books());
        assertTrue(after < records * 2 / 3, records + " records became " + after);
        assertEquals(before, totals(club), "every category's total per season and kind");
        // a second pass changes nothing
        assertEquals(0, SavePruning.prune(game(club), TODAY).books());
        assertEquals(before, totals(club));
    }

    @Test
    void recentBooksKeepTheirLines() {
        Club club = club();
        LocalDateTime cut = TODAY.minusDays(SavePruning.BOOKS_DETAIL_DAYS);
        List<ClubExpenses> recent = new ArrayList<>();
        for (ClubExpenses e : club.getExpensesHistory()) {
            if (!e.getPeriodStart().isBefore(cut)) {
                recent.add(e);
            }
        }

        SavePruning.prune(game(club), TODAY);

        List<ClubExpenses> books = club.getExpensesHistory();
        List<ClubExpenses> tail = books.subList(books.size() - recent.size(), books.size());
        for (int i = 0; i < recent.size(); i++) {
            assertSame(recent.get(i), tail.get(i), "recent record " + i + " kept as it was");
        }
        for (ClubExpenses e : books.subList(0, books.size() - recent.size())) {
            assertTrue(e.getPeriodStart().isBefore(cut));
            assertTrue(SavePruning.MONTHLY.equals(e.getPeriodType()) || Shortlists.ONE_OFF.equals(e.getPeriodType()),
                    e.getPeriodType());
        }
    }

    @Test
    void everyReaderShowsTheSameFiguresOnARolledUpGame() {
        Club club = club();
        List<String> before = readers(club);

        SavePruning.prune(game(club), TODAY);

        assertEquals(before, readers(club));
    }

    @Test
    void aClubWithFewWeeklyBooksKeepsThemAll() {
        Club club = new Club("Few");
        for (int w = 0; w < SavePruning.BOOKS_KEEP_WEEKS - 1; w++) {
            ClubExpenses e = new ClubExpenses(1L, START.plusWeeks(w), START.plusWeeks(w + 1), "WEEKLY");
            e.setPlayerWages(d("5"));
            club.addExpense(e);
        }

        assertEquals(0, SavePruning.prune(game(club), TODAY).books());
        assertEquals(SavePruning.BOOKS_KEEP_WEEKS - 1, club.getExpensesHistory().size());
    }

    @Test
    void aRolledUpGameSavesAndLoadsWithTheSameTotals() {
        Club club = club();
        SavePruning.prune(game(club), TODAY);
        Map<String, BigDecimal> rolled = totals(club);
        com.badlogic.gdx.utils.Json json = SaveCodec.baseJson();
        String text = json.toJson(club.getExpensesHistory(), ArrayList.class, ClubExpenses.class);
        Club loaded = new Club("Loaded");
        @SuppressWarnings("unchecked")
        ArrayList<ClubExpenses> read = json.fromJson(ArrayList.class, ClubExpenses.class, text);
        loaded.setExpensesHistory(read);

        assertEquals(rolled, totals(loaded));
        assertEquals(club.getExpensesHistory().size(), loaded.getExpensesHistory().size());
    }
}
