package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.system.newgame.StartDate;
import com.rndmodgames.futtoboru.system.newgame.StartProgress;

/**
 * FIX-START-HOLIDAY (D31): the playtest's start, River Plate in 1965 with England and Scotland ticked, on the default
 * opening-day start, played the 107 days from 1 January to the Primera's 18 April opening at about ten seconds a day.
 * It must reach the opening day within a fixed budget, telling the progress listener each day (New Career's "Day n of
 * m" line). Prints the costliest day steps.
 */
@Tag("slow")
class StartHolidayTimeTest extends BaseTest {

    /** the whole start (world build excluded) on the dev machines; the playtest build took 18 minutes */
    static final long BUDGET_MS = 60_000;

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void argentina1965WithEnglandAndScotlandReachesTheOpeningDayWithinTheBudget() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(Career1965.SEED);
        app.prepareNewGame(Career1965.SEED, "1965");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Person owner = new Person();
        owner.setName("Bot");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        Country home = db.getCountryByDataId("argentina");
        owner.setCountry(home);
        List<Country> countries = new ArrayList<>();
        for (String c : List.of("argentina", "england", "scotland")) {
            countries.add(db.getCountryByDataId(c));
        }
        Map<String, Long> steps = new HashMap<>();
        app.getGameEngine().setStepClock((name, nanos) -> steps.merge(name, nanos, Long::sum));
        List<int[]> told = new ArrayList<>();
        List<LocalDate> dates = new ArrayList<>();
        StartProgress progress = (done, total, date) -> {
            told.add(new int[] { done, total });
            dates.add(date);
        };

        long start = System.nanoTime();
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(db.getSeasonByDataId("1965"))
                .manager(owner).countries(countries).startingCountry(home).startDate(StartDate.OPENING)
                .profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId("river-plate-buenos-aires")).ecsEngine(true).seed(Career1965.SEED)
                .progress(progress));
        long ms = (System.nanoTime() - start) / 1_000_000;
        app.getGameEngine().setStepClock(null);

        StringBuilder report = new StringBuilder("FIX-START-HOLIDAY start " + ms + " ms to " + game.getGameDate()
                + ", " + told.size() + " progress calls; costliest steps:");
        steps.entrySet().stream().sorted((a, b) -> Long.compare(b.getValue(), a.getValue())).limit(8)
                .forEach(e -> report.append(' ').append(e.getKey()).append('=').append(e.getValue() / 1_000_000)
                        .append("ms"));
        System.out.println(report);

        assertEquals(LocalDate.of(1965, 4, 18), game.getGameDate().toLocalDate(), "the Primera's opening day");
        assertFalse(told.isEmpty(), "the progress listener was told");
        int total = told.get(0)[1];
        assertEquals(107, total, "1 January to 18 April");
        assertEquals(0, told.get(0)[0]);
        assertEquals(total, told.get(told.size() - 1)[0], "the last call is the desk day");
        assertEquals(LocalDate.of(1965, 4, 18), dates.get(dates.size() - 1));
        assertTrue(ms < BUDGET_MS, report.toString());
    }
}
