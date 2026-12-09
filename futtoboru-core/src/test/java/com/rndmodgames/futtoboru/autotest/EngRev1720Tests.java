package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.I18NBundle;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.era.SeasonLaws;
import com.rndmodgames.futtoboru.engine.finances.FinanceWords;
import com.rndmodgames.futtoboru.engine.finances.GateBook;
import com.rndmodgames.futtoboru.engine.regen.HypeLines;
import com.rndmodgames.futtoboru.tables.club.ClubDetailData;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/** ENGREV-17..20: the four small bugs of the England 1965 review. */
class EngRev1720Tests {

    private final I18NBundle previous = LanguageModLoader.baseBundle;

    @AfterEach
    void restore() {
        LanguageModLoader.setBundle(previous);
    }

    // ENGREV-17: "Ruinous" beside "Wealthy" cannot be shown
    @Test
    void aWealthyClubIsNeverRuinousInItsWageBill() {
        FinanceWords.Health wealthy = new FinanceWords.Health(5, FinanceWords.HealthWhy.RESERVE, 40);
        FinanceWords.WageBill ruinous = FinanceWords.wageBill(new BigDecimal("95"), new BigDecimal("100"));
        assertEquals(1, ruinous.band());
        assertEquals(2, FinanceWords.agree(wealthy, ruinous).wageBill().band());
        FinanceWords.Health shaky = new FinanceWords.Health(2, FinanceWords.HealthWhy.LOSING, 3);
        assertEquals(1, FinanceWords.agree(shaky, ruinous).wageBill().band()); // a poor club keeps its Ruinous
    }

    // ENGREV-17: the gate shown is the gate the gatemen leave, as booked
    @Test
    void theForecastGateIsWhatTheGatemenLeave() {
        BigDecimal paid = new BigDecimal("100.00");
        BigDecimal counted = GateBook.counted(new Club(), new Match(), paid, 2000);
        assertTrue(counted.compareTo(paid) < 0, "the expected loss at the ground comes off the forecast");
        assertTrue(counted.signum() > 0);
    }

    // ENGREV-18: en_uk writes day, month, year, through the locale formatter
    @Test
    void englishUkDatesAreDayMonthYear() throws Exception {
        File dir = new File(EngRev1720Tests.class.getResource("/mods/language/BaseBundle_en_us.properties").toURI())
                .getParentFile();
        LanguageModLoader.setBundle(I18NBundle.createBundle(new FileHandle(new File(dir, "BaseBundle")), new Locale("en_UK")));
        assertEquals("13 Oct 1965", GameFormat.mediumDate(LocalDate.of(1965, 10, 13)));
        assertEquals("17 March", SeasonLaws.deadlineText("03-17"));
    }

    // ENGREV-19: no place before the first match
    @Test
    void noPlaceBeforeTheSeasonHasStarted() {
        Club own = new Club();
        own.setId(1L);
        own.setName("Aston");
        own.setMatchesPlayed(0);
        own.setPoints(0);
        Club other = new Club();
        other.setId(2L);
        other.setName("Bolton");
        other.setMatchesPlayed(0);
        other.setPoints(0);
        League league = new League();
        league.setLeagueClubs(new ArrayList<>(List.of(own, other)));
        own.setCurrentLeague(league);
        ClubDetailData d = ClubDetailData.of(own, p -> 1, id -> own, id -> null, null);
        assertEquals(0, d.position);
        other.setMatchesPlayed(1);
        d = ClubDetailData.of(own, p -> 1, id -> own, id -> null, null);
        assertTrue(d.position > 0);
    }

    // ENGREV-20: a man named Young is not "young Young"
    @Test
    void aSurnameEqualToTheAdjectiveDoesNotDouble() {
        assertEquals("Talk at Leeds has Young for the next Bastin.",
                HypeLines.fill("Talk at {2} has young {1} for the next {3}.", "x", "Young", "Leeds", "Bastin"));
        assertEquals("Talk at Leeds has young Smith for the next Bastin.",
                HypeLines.fill("Talk at {2} has young {1} for the next {3}.", "x", "Smith", "Leeds", "Bastin"));
    }
}
