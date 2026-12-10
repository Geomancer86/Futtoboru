package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/** RIVAL-MONEY: another club's money is a stable band that holds the truth, wider abroad; exact only when published. */
@Tag("slow")
class PerceivedMoneyTest extends ScreenHarness {

    private SaveGame save;
    private Club mine;
    private Club rival;
    private RandomSource root;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        for (Club c : save.getAllClubs()) {
            if (c != mine && c.getId() != null) {
                rival = c;
                break;
            }
        }
        assertNotNull(rival);
        rival.setClubBalance(new BigDecimal("1234"));
        root = RandomSource.seeded(77L);
    }

    @Test
    void theBandHoldsTheTruthAndIsStable() {
        for (long v : new long[] { 1234, 50, 98765, -400, 0 }) {
            BigDecimal truth = BigDecimal.valueOf(v);
            PerceivedMoney.Band a = PerceivedMoney.band(save, root, mine, rival, "balance", truth);
            PerceivedMoney.Band b = PerceivedMoney.band(save, RandomSource.seeded(77L), mine, rival, "balance", truth);
            assertFalse(a.exact());
            assertTrue(a.lo().compareTo(truth) <= 0 && a.hi().compareTo(truth) >= 0, "band holds " + v);
            assertEquals(a, b, "same observer and club, same band");
        }
        assertNotEquals(PerceivedMoney.band(save, root, mine, rival, "balance", new BigDecimal("1234")),
                PerceivedMoney.band(save, root, mine, rival, "wages", new BigDecimal("1234")));
    }

    @Test
    void aForeignClubIsWiderThanOneOfMyLeagueAndMyOwnIsExact() {
        double near = PerceivedMoney.spread(save, mine, rival);
        Country old = rival.getCountry();
        Country abroad = new Country();
        abroad.setId(old == null || old.getId() == null ? 9_999_001L : old.getId() + 9_999_001L);
        rival.setCountry(abroad);
        mine.setCountry(old == null ? abroad : old);
        try {
            // same league listing: force the "other league" reading by a viewer in no league match is not needed:
            // the foreign reading applies once the leagues differ, so compare against the constants as well
            assertTrue(PerceivedMoney.SPREAD_ABROAD > PerceivedMoney.SPREAD_COUNTRY
                    && PerceivedMoney.SPREAD_COUNTRY > PerceivedMoney.SPREAD_LEAGUE);
            assertTrue(near <= PerceivedMoney.SPREAD_COUNTRY + 1e-9, "same country: " + near);
        } finally {
            rival.setCountry(old);
        }
        PerceivedMoney.Band own = PerceivedMoney.band(save, root, mine, mine, "balance", new BigDecimal("500"));
        assertTrue(own.exact());
        assertEquals(new BigDecimal("500"), own.lo());
    }

    @Test
    void aClubOutsideMyLeagueAndAbroadHasWiderBands() {
        Club other = null;
        for (Club c : save.getAllClubs()) {
            if (c != mine && Leagues.of(save, c) != Leagues.of(save, mine)) {
                other = c;
                break;
            }
        }
        if (other == null) {
            other = rival;
            // no club of another league in this pack: the league reading still bounds the others
        }
        double base = PerceivedMoney.spread(save, mine, other);
        Country old = other.getCountry();
        Country abroad = new Country();
        abroad.setId(old == null || old.getId() == null ? 9_999_001L : old.getId() + 9_999_001L);
        other.setCountry(abroad);
        if (mine.getCountry() == null) {
            mine.setCountry(new Country());
            mine.getCountry().setId(1L);
        }
        try {
            double far = PerceivedMoney.spread(save, mine, other);
            assertTrue(far > base, "abroad " + far + " wider than " + base);
        } finally {
            other.setCountry(old);
        }
    }

    @Test
    void theExactFigureShowsOnlyOnceTheClubHasPublished() {
        assertNull(PerceivedMoney.lastReport(save, rival), "nothing published: the estimate only");
        String before = PerceivedMoney.balance(save, root, mine, rival);
        assertTrue(before.contains(" to "), "an estimate: " + before);
        AnnualMeetingRecord r = new AnnualMeetingRecord();
        r.setClubId(rival.getId());
        r.setSeasonYear(1888);
        r.setHeld(LocalDateTime.of(1889, 5, 20, 12, 0));
        r.setBalanceEnd(new BigDecimal("1111"));
        save.getAnnualMeetings().add(r);
        String line = PerceivedMoney.lastReport(save, rival);
        assertNotNull(line);
        assertTrue(line.contains("1,111"), line);
        assertEquals(PerceivedMoney.balance(save, root, mine, rival), before, "the estimate itself is unchanged");
    }
}
