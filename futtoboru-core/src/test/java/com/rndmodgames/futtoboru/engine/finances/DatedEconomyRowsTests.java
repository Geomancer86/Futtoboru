package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * POL-02: the GroundRent and StartingTerms estimates read the dated economy rows (the 1888 row in 1888, the 1965 row in
 * 1965, the earlier row between rows), through the one reader {@link ClubEconomies}, for the player's club and the AI's.
 */
@Tag("slow") // D111: 14 s, over the 2 s of a per-merge test
class DatedEconomyRowsTests {

    private static final BigDecimal SUBS_1888 = BigDecimal.valueOf(40);
    private static final BigDecimal SUBS_1950 = BigDecimal.valueOf(55);
    private static final BigDecimal SUBS_1965 = BigDecimal.valueOf(90);

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    /** rows for every standing of a season, differing only in the subscriptions */
    private static List<ClubEconomy> rows(BigDecimal subscriptions) {
        List<ClubEconomy> out = new ArrayList<>();
        for (String standing : List.of(ContractBand.LEAGUE, ContractBand.OTHER, ContractBand.AMATEUR,
                ContractBand.ALLIANCE)) {
            ClubEconomy e = ClubEconomy.defaults(standing);
            e.setSubscriptions(subscriptions);
            out.add(e);
        }
        return out;
    }

    @BeforeEach
    void rows1888And1965() {
        DatabaseLoader.resetDatabaseLoaderInstance();
        DatabaseLoader db = DatabaseLoader.getInstance();
        db.putEconomiesForTest(1888, false, rows(SUBS_1888));
        db.putEconomiesForTest(1950, false, rows(SUBS_1950));
        db.putEconomiesForTest(1965, false, rows(SUBS_1965));
    }

    private static Club club() {
        Club c = new Club();
        c.setId(1L);
        c.setDataId("test");
        Stadium s = new Stadium();
        s.setCapacity(4000);
        c.setStadium(s);
        return c;
    }

    private static BigDecimal subscriptions(LocalDate day) {
        return ClubEconomies.of(new SaveGame(), club(), day).getSubscriptions();
    }

    @Test
    void anOneEightyEightDateReadsTheOneEightyEightRow() {
        assertEquals(0, SUBS_1888.compareTo(subscriptions(LocalDate.of(1888, 9, 8))));
    }

    @Test
    void aNineteenSixtyFiveDateReadsTheNineteenSixtyFiveRow() {
        assertEquals(0, SUBS_1965.compareTo(subscriptions(LocalDate.of(1965, 8, 21))));
        // January 1966 is still the 1965-66 season
        assertEquals(0, SUBS_1965.compareTo(subscriptions(LocalDate.of(1966, 1, 15))));
    }

    @Test
    void aDateBetweenRowsTakesTheEarlierRow() {
        // (the real data's 1889-1925 rows are loaded too, so the earlier row is checked between the injected 1950 and 1965)
        assertEquals(0, SUBS_1950.compareTo(subscriptions(LocalDate.of(1960, 10, 3))));
    }

    @Test
    void theGroundRentEstimateTakesTheDatedSubscriptions() {
        BigDecimal in1888 = GroundRent.expectedTakings(new SaveGame(), club(), LocalDate.of(1888, 9, 8));
        BigDecimal in1965 = GroundRent.expectedTakings(new SaveGame(), club(), LocalDate.of(1965, 8, 21));
        // no league and no data season: the takings are the friendlies' plus the subscriptions, the rows' only difference
        assertEquals(0, SUBS_1965.subtract(SUBS_1888).compareTo(in1965.subtract(in1888)));
    }
}
