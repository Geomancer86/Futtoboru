package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ExhibitionPlan;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.localization.LanguageModLoader;

/** E-05 S9 and S11: the AI clubs' exhibition roll (same gates as the player's) and the letters of the night. */
@Tag("slow") // D111: 29 s, over the 2 s of a per-merge test
public class ExhibitionAiAndLettersTests extends BaseTest {

    /** A Saturday: the AI friendly day; the evening is chosen after it. */
    private static final LocalDate SATURDAY = LocalDate.of(1888, 10, 20);

    private SaveGame game;
    private Club host;
    private Club visitors;
    private GameData data;
    private FriendlyArranger arranger;

    @BeforeEach
    void setUp() {
        game = NewGameFixture.newGame(application);
        game.setGameDate(LocalDateTime.of(1888, 10, 8, 9, 0));
        arranger = new FriendlyArranger(application, 1.0);
        host = game.getCurrentClub();
        visitors = arranger.possibleOpponents(host).get(0);
        data = DatabaseLoader.getInstance().getGameData();
        host.setClubBalance(new BigDecimal("500"));
    }

    private ExhibitionArranger.AiNight firstRoll(Club h) {
        for (long seed = 0; seed < 4000; seed++) {
            ExhibitionArranger.AiNight night = ExhibitionArranger.aiRoll(game, data, RandomSource.seeded(seed), h,
                    visitors, SATURDAY);
            if (night != null) {
                return night;
            }
        }
        return null;
    }

    @Test
    void anAiNightPassesEveryGateOfThePlayersAndIsDeterministic() {
        ExhibitionArranger.AiNight night = firstRoll(host);
        assertNotNull(night, "about three in a hundred rolls bring a night");
        assertTrue(night.date().isAfter(SATURDAY));
        int weekday = night.date().getDayOfWeek().getValue();
        assertTrue(weekday >= 1 && weekday <= 4, "Monday to Thursday: " + night.date());
        assertEquals(ExhibitionArranger.Refusal.NONE,
                ExhibitionArranger.check(game, data, host, visitors, night.date(), night.kind(), true));
        // the same seed and club give the same night
        long seed = 0;
        while (ExhibitionArranger.aiRoll(game, data, RandomSource.seeded(seed), host, visitors, SATURDAY) == null) {
            seed++;
        }
        assertEquals(ExhibitionArranger.aiRoll(game, data, RandomSource.seeded(seed), host, visitors, SATURDAY),
                ExhibitionArranger.aiRoll(game, data, RandomSource.seeded(seed), host, visitors, SATURDAY));
    }

    @Test
    void anAiClubWithoutTheHireNorOutsideTheEraNeverRolls() {
        host.setClubBalance(new BigDecimal("39"));
        assertNull(firstRoll(host), "the purse must cover the hire");
        host.setClubBalance(new BigDecimal("500"));
        for (long seed = 0; seed < 600; seed++) {
            assertNull(ExhibitionArranger.aiRoll(game, data, RandomSource.seeded(seed), host, visitors,
                    LocalDate.of(1901, 10, 19)), "past the lamp era");
        }
    }

    @Test
    void anAiNightCountsAgainstTheOneASeasonOfTheClub() {
        ExhibitionArranger.AiNight night = firstRoll(host);
        assertNotNull(night);
        Match m = new Match();
        m.setId(game.getIdAllocator().nextId());
        m.setHomeClubId(host.getId());
        m.setMatchDateTime(night.date().atTime(19, 30));
        m.setExhibition(new ExhibitionPlan(night.kind().id(), night.kind().lampCount(), night.kind().hireShillings()));
        host.getScheduledMatches().add(m);
        assertNull(firstRoll(host), "a club holds one a season");
    }

    private Match acceptedNight() {
        Match m = arranger.propose(host, visitors, LocalDate.of(1888, 10, 24), true, data.exhibitions().kind("wells-light"));
        assertNotNull(m);
        game.setGameDate(game.getGameDate().plusDays(1));
        assertEquals(FriendlyArranger.Reason.NONE, arranger.answerProposals(host).get(m.getId()));
        return m;
    }

    @Test
    void theRestOfTheHireIsPaidOnTheDayAndTheNightIsReported() {
        Match m = acceptedNight();
        MessageManager messages = new MessageManager(application);
        BigDecimal afterDeposit = host.getClubBalance();
        m.setIsPlayed(true);
        m.setHomeGoals(2);
        m.setAwayGoals(1);
        m.setAttendance(3000);
        ExhibitionLetters.afterMatch(game, data, messages, m, host, visitors);
        assertEquals(0, afterDeposit.subtract(host.getClubBalance()).compareTo(new BigDecimal("20.00")),
                "the other 400 shillings");
        assertEquals(800, m.getExhibition().getDepositPaidShillings());
        assertEquals(1, count(ExhibitionLetters.REPORT));
        // paid once
        ExhibitionLetters.afterMatch(game, data, messages, m, host, visitors);
        assertEquals(0, afterDeposit.subtract(host.getClubBalance()).compareTo(new BigDecimal("20.00")));
    }

    @Test
    void aTotalFailureLetterNamesTheMinuteAndEachFailureHasItsOwnLetter() {
        Match m = acceptedNight();
        MessageManager messages = new MessageManager(application);
        m.setIsPlayed(true);
        m.setHomeGoals(0);
        m.setAwayGoals(0);
        m.setAttendance(1000);
        m.getExhibition().setFailure(ExhibitionPlan.Failure.TOTAL, 37, 0);
        ExhibitionLetters.afterMatch(game, data, messages, m, host, visitors);
        assertEquals(1, count(ExhibitionLetters.FAILED_TOTAL));
        Message total = first(ExhibitionLetters.FAILED_TOTAL);
        assertTrue(total.getPlainTextMessage().contains("37"), total.getPlainTextMessage());
        assertFalse(total.getPlainTextMessage().contains("{"), "every placeholder filled");
        assertEquals(0, count(ExhibitionLetters.FAILED_FLICKER));
    }

    @Test
    void theAcceptanceAndTheAiOfferHaveLetters() {
        Match m = acceptedNight();
        assertEquals(1, count(ExhibitionLetters.ACCEPTED), "the answer wrote the letter");
        MessageManager messages = new MessageManager(application);
        assertTrue(first(ExhibitionLetters.ACCEPTED).getPlainTextMessage().contains("Wells lights"));
        ExhibitionLetters.declined(game, data, messages, m, visitors);
        assertEquals(1, count(ExhibitionLetters.DECLINED_COST));
        String line = ExhibitionLetters.offerLine(data, m, visitors);
        assertTrue(line.contains("Wells lights") && line.contains(visitors.getName()), line);
        assertEquals("", ExhibitionLetters.offerLine(data, new Match(), visitors));
    }

    @Test
    void theFirstNightOfTheSeasonIsTheOneThePressPrints() {
        Match first = acceptedNight();
        host.getPlayedMatches().add(first);
        Match later = new Match();
        later.setId(game.getIdAllocator().nextId());
        later.setHomeClubId(visitors.getId());
        later.setMatchDateTime(first.getMatchDateTime().plusDays(14));
        later.setExhibition(new ExhibitionPlan("arc-light", 4, 1200));
        visitors.getPlayedMatches().add(later);
        assertTrue(ExhibitionLetters.firstOfSeason(game, first));
        assertFalse(ExhibitionLetters.firstOfSeason(game, later));
        assertFalse(ExhibitionLetters.firstOfSeason(game, new Match()));
    }

    @Test
    void theTextKeysExistInTheBundle() {
        for (String key : new String[] { "friendly_lamps_label", "friendly_lamps_cost", "friendly_lamps_risk",
                "exhibition_offered_ai", "exhibition_accepted_body", "exhibition_declined_cost_body",
                "exhibition_failed_flicker_body", "exhibition_failed_partial_body", "exhibition_failed_total_body",
                "exhibition_report_body", "paper_else_lamp" }) {
            assertNotNull(LanguageModLoader.getValue(key), key);
            assertFalse(LanguageModLoader.getValue(key).isBlank(), key);
        }
    }

    private int count(String type) {
        int n = 0;
        for (Message m : game.getAllMessages()) {
            if (type.equals(m.getMessageType())) {
                n++;
            }
        }
        return n;
    }

    private Message first(String type) {
        return game.getAllMessages().stream().filter(m -> type.equals(m.getMessageType())).findFirst().orElseThrow();
    }
}
