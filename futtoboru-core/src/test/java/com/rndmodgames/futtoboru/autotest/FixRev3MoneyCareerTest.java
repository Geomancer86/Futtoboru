package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.club.ChairmanLetter;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.StartingTerms;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.SeasonForecast;
import com.rndmodgames.futtoboru.engine.finances.WageBudget;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIX-REV3-MONEY (REV3-01, REV3-02, REV3-08): the money of an Argentine start reads one story on every screen, seeded
 * (Career1965's seed): the chairman's letter, Finances and the committee read one wage budget, the alone-limit sits
 * above the club's own going wages (player's club and AI alike), and a small regional league's club starts solvent.
 */
@Tag("slow")
class FixRev3MoneyCareerTest {

    /** the budget may move with the season's own gates, but not by more than this share unless it says why */
    static final double DRIFT = 0.25;

    /** REV3-01 and REV3-02: Boca 1965, day one and 1 May */
    @Test
    void bocaReadsOneWageBudgetAndAnAloneLimitAboveItsWages() {
        Career1965 run = Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false);
        try {
            Club boca = run.game.getCurrentClub();
            LocalDate day = run.today();
            WageBudget first = WageBudget.of(run.game, boca);
            assertNotNull(first);
            BigDecimal committee = StartingTerms.engagingMeans(run.game, boca, WageBudget.budgetSeason(boca, day), day);
            assertEquals(ContractCalendar.seasonOf(day), WageBudget.budgetSeason(boca, day), "the playing season, 1965");
            assertEquals(0, first.budget().compareTo(committee), "Finances and the committee read one budget");
            Message letter = run.game.getAllMessages().stream()
                    .filter(m -> ChairmanLetter.MESSAGE_TYPE.equals(m.getMessageType())).findFirst().orElse(null);
            assertNotNull(letter, "the chairman writes in the first week");
            String text = letter.getPlainTextMessage();
            assertTrue(text.contains(BookMoney.text(boca, first.budget())), "the letter's figure is Finances': " + text);
            assertTrue(text.contains(LanguageModLoader.getValue(first.basisKey())), "and says what it is reckoned on");

            for (Club c : run.game.getAllClubs()) { // REV3-02: every pack club, the player's and the AI's
                if (c == null || c.getDataId() == null || StartingTerms.goingWage(c) == null) {
                    continue;
                }
                BigDecimal band = Committee.bandWeekly(c);
                for (PlayerContract k : c.getPlayerContracts()) {
                    if (k != null && !k.isAmateur() && k.getWeeklyWage() != null) {
                        assertTrue(k.getWeeklyWage().compareTo(band) <= 0, c.getDataId() + ": a man on "
                                + k.getWeeklyWage() + " a week above the alone-limit " + band);
                    }
                }
            }

            run.playTo(LocalDate.of(1965, 4, 30));
            WageBudget may = WageBudget.of(run.game, boca);
            assertNotNull(may);
            double drift = Math.abs(may.budget().doubleValue() / first.budget().doubleValue() - 1);
            System.out.println("FIXREV3 boca budget " + first.budget() + " (" + first.basis() + ") -> " + may.budget()
                    + " (" + may.basis() + "), bill " + may.bill() + ", band " + Committee.bandWeekly(boca));
            assertTrue(drift <= DRIFT || may.basis() != first.basis(),
                    "a budget that moves says why: " + first.budget() + " -> " + may.budget());
        } finally {
            Career1965.finish();
        }
    }

    /** REV3-08: Talleres (Liga Cordobesa, five clubs) 1967 starts on wages its means carry and ends the season solvent */
    @Test
    void talleresStartsSolvent() {
        Career1965 run = Career1965.start("1967", "argentina", "talleres-cordoba", List.of("argentina"), false);
        try {
            Club talleres = run.game.getCurrentClub();
            WageBudget wages = WageBudget.of(run.game, talleres);
            assertNotNull(wages);
            SeasonForecast.Forecast season = SeasonForecast.of(run.game, talleres, run.today(), BigDecimal::toPlainString);
            System.out.println("FIXREV3 talleres budget " + wages.budget() + " bill " + wages.bill() + " end "
                    + season.endBalance());
            assertFalse(wages.over(), "the wage bill within the budget: " + wages.bill() + " v " + wages.budget());
            assertTrue(season.endBalance().signum() >= 0, "the season ends solvent: " + season.endBalance());
            BigDecimal dues = season.lines().stream().filter(l -> SeasonForecast.DUES.equals(l.id()))
                    .map(SeasonForecast.Line::amount).findFirst().orElse(BigDecimal.ZERO);
            assertTrue(dues.signum() > 0, "the forecast counts the socios' dues, as the balance books them: " + dues);
        } finally {
            Career1965.finish();
        }
    }
}
