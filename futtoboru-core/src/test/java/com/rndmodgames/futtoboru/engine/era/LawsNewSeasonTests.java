package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.era.LawsPage.NewLaw;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/** LAWS-65 (PR-12, GP-13): the laws page's "New this season" content, the League Cup's first-round line and the substitute day's hint. */
class LawsNewSeasonTests extends BaseTest {

    private static final String SUBSTITUTE = "league-1965-one-substitute-injury";
    private static final String LEAGUE = "football-league";
    private static final String LEAGUE_CUP = "football-league-cup";

    @Test
    void theSeasonBeingPreparedListsItsNewLawWithItsSource() {
        for (LocalDate day : List.of(LocalDate.of(1965, 4, 1), LocalDate.of(1965, 8, 22))) {
            List<NewLaw> news = LawsPage.newThisSeason(day, "england", List.of(LEAGUE));
            NewLaw sub = news.stream().filter(n -> n.id().equals(SUBSTITUTE)).findFirst().orElse(null);
            assertNotNull(sub, day + ": " + news);
            assertEquals(LocalDate.of(1965, 8, 21), sub.from());
            assertNotNull(sub.source(), "every line names its source");
            assertTrue(news.stream().allMatch(n -> !n.from().isBefore(LocalDate.of(1965, 7, 1))
                    && !n.from().isAfter(LocalDate.of(1966, 6, 30))), news.toString());
        }
    }

    @Test
    void theLeagueCupFirstRoundWeekAndItsSourceComeFromTheData() {
        SeasonCalendar calendar = SeasonCalendar.forSeason(LawsPage.seasonStartYear(LocalDate.of(1965, 4, 1)),
                "england");
        assertEquals(LocalDate.of(1965, 9, 1), calendar.cupFirstRound(LEAGUE_CUP));
        assertNotNull(calendar.cupRules(LEAGUE_CUP).getRoundDaysSource());
        assertEquals("placeholder", calendar.cupRules(LEAGUE_CUP).getRoundDaysConfidence());
    }

    @Test
    void theSubstituteDayHintIsSentWhenTheBundleWordsIt() {
        EraProfile.Event event = EraRules.profile().events().stream().filter(e -> e.id().equals(SUBSTITUTE))
                .findFirst().orElseThrow();
        List<Message> out = EraEventScheduler.followUps(new SaveGame(), event, LocalDate.of(1965, 8, 21));
        assertEquals(1, out.size(), "the hint (no club in the game, so no answer line)");
        assertEquals(EraEventScheduler.HINT_TYPE, out.get(0).getMessageType());
        assertTrue(out.get(0).getPlainTextMessage().contains("substitute"), out.get(0).getPlainTextMessage());
    }
}
