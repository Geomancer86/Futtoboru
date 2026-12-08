package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.finances.MoneyEvents;

/**
 * WC66-AID: the six Hansard rows (answer of 4 Aug 1966, World Cup ground aid) load from the 1965-66 pack, and on that
 * day an AI club's balance moves by its grant plus its loan cash.
 */
@Tag("slow")
class WorldCup66AidTest extends BaseTest {

    static final LocalDate DAY = LocalDate.of(1966, 8, 4);
    // club -> {grant, loan} in pounds
    static final Map<String, long[]> AID = Map.of("aston-villa", new long[] { 46100, 9900 },
            "everton", new long[] { 48360, 10740 }, "newton-heath", new long[] { 39940, 9760 },
            "middlesbrough", new long[] { 42900, 30500 }, "sheffield-wednesday", new long[] { 78700, 17700 },
            "sunderland", new long[] { 61300, 3600 });

    static Career1965 run;

    @BeforeAll
    static void start() {
        run = Career1965.start();
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void theSixClubsEventsLoadWithAmountsAndDate() {
        List<MoneyEvents.Row> rows = MoneyEvents.rows();
        assertEquals(12, rows.size());
        for (Map.Entry<String, long[]> e : AID.entrySet()) {
            List<MoneyEvents.Row> mine = rows.stream().filter(r -> r.club().equals(e.getKey()))
                    .collect(Collectors.toList());
            assertEquals(2, mine.size(), e.getKey());
            for (MoneyEvents.Row r : mine) {
                assertEquals(DAY, r.date(), r.id());
                long want = e.getValue()["grant".equals(r.kind()) ? 0 : 1];
                assertEquals(0, BigDecimal.valueOf(want).compareTo(r.amount()), r.id());
            }
        }
    }

    @Test
    void anAiClubsBalanceMovesByGrantPlusLoanCashOnTheDay() {
        Club ai = run.game.getAllClubs().stream().filter(c -> "everton".equals(c.getDataId())).findFirst().orElseThrow();
        BigDecimal before = ai.getClubBalance();
        assertEquals(0, MoneyEvents.daily(run.game, DAY.minusDays(1), null));
        assertEquals(0, before.compareTo(ai.getClubBalance()));
        int booked = MoneyEvents.daily(run.game, DAY, null);
        assertEquals(12, booked, "six clubs, a grant and a loan each");
        assertEquals(0, before.add(new BigDecimal(48360 + 10740)).compareTo(ai.getClubBalance()));
        assertEquals(0, new BigDecimal(10740).compareTo(MoneyEvents.owed(ai)));
    }
}
