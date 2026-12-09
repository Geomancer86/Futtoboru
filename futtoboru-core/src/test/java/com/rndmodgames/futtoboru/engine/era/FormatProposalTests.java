package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.era.FormatProposal.Outcome;
import com.rndmodgames.futtoboru.engine.era.FormatProposal.Proposal;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;

/**
 * ASM-17: a format proposal goes through the bloc vote: a passed one writes next season's row (and only then), a failed
 * one is minuted and changes nothing, a tie goes to the chair, the same seed gives the same result, and an AI chair
 * tables a growth by his blocs' need for places.
 */
class FormatProposalTests {

    private static final LocalDate START = LocalDate.of(1967, 3, 4);
    private static final LocalDate MEETING = LocalDate.of(1967, 6, 15);
    private static final String COMP = "test-primera";
    private static final String ELECTORATE = "\"electorate\":[{\"from\":\"1967-01-01\",\"voters\":[{\"kind\":\"bloc\","
            + "\"of\":\"big\",\"weight\":1},{\"kind\":\"bloc\",\"of\":\"lower\",\"weight\":1}],\"majority\":0.5}],"
            + "\"terms\":[{\"from\":\"1967-01-01\",\"years\":2}]";
    private static final LivingHistoryData DATA = LivingHistoryData.parse(List.of("{\"bodies\":[{\"id\":\"assoc\","
            + "\"name\":\"Test Association\",\"from\":\"1950-01-01\",\"majority\":0.6,\"memberClubs\":\"test\","
            + "\"meets\":\"06-15\",\"country\":\"argentina\",\"confidence\":\"placeholder\",\"sources\":[\"x\"],\"offices\":["
            + "{\"id\":\"executive\",\"seats\":4," + ELECTORATE + ",\"mayHoldWith\":[],\"generatedHolderFrom\":\"1990-01-01\"},"
            + "{\"id\":\"president\",\"seats\":1," + ELECTORATE + ",\"mayHoldWith\":[],\"generatedHolderFrom\":\"1990-01-01\"}"
            + "]}]}"), null);
    private static final Body BODY = DATA.body("assoc");

    private static SaveGame game(double trust, double favours) {
        SaveGame g = new SaveGame();
        g.setGameStartDate(START.atTime(4, 0));
        g.setGameDate(g.getGameStartDate());
        Country arg = new Country();
        arg.setDataId("argentina");
        List<Club> clubs = new ArrayList<>();
        for (long i = 1; i <= 16; i++) {
            Club c = new Club();
            c.setId(i);
            c.setName("Club " + i);
            c.setCountry(arg);
            c.setClubBalance(BigDecimal.valueOf(500));
            clubs.add(c);
        }
        g.setAllClubs(clubs);
        Person owner = new Person();
        owner.setName("Juan");
        owner.setLastname("Secretario");
        owner.setCurrentClubId(1L);
        g.setOwner(owner);
        g.assignId(owner);
        g.getBlocs().put("argentina/@", "x");
        g.getBlocs().put("argentina/big", "1,2,3,4,5,6,7,8");
        g.getBlocs().put("argentina/lower", "9,10,11,12,13,14,15,16");
        g.getBlocs().put("needs/argentina/@", "x"); // the saved needs: the clubs want places and a way in
        g.getBlocs().put("needs/argentina/big", "places=0.7000;access=0.5000;split=0.3000");
        g.getBlocs().put("needs/argentina/lower", "places=0.9000;access=0.7000");
        for (String bloc : List.of("big", "lower")) {
            BlocVote.setTrust(g, "assoc", bloc, trust);
            BlocVote.setFavours(g, "assoc", bloc, favours);
        }
        League l = new League();
        l.setName("Test Primera");
        l.setDataId(COMP);
        l.setLeagueClubs(new ArrayList<>(clubs));
        Authority a = new Authority();
        a.setLeagues(new ArrayList<>(List.of(l)));
        g.addBody(a);
        return g;
    }

    private static Proposal grow(int size) {
        return new Proposal("assoc", COMP, 1968, size, 1, 0, 2, 2, null);
    }

    private static Outcome table(SaveGame g, Proposal p, long seed) {
        return FormatProposal.table(g, BODY, p, 16, MEETING, RandomSource.seeded(seed), null, false);
    }

    @Test
    void aPassedProposalWritesNextSeasonsRowAndAFailedOneChangesNothing() {
        SaveGame g = game(1, 1);
        assertNull(FormatProposal.sizeFor(g, COMP, 1968), "no vote, no row");
        // the chair's motion: a trusted chair is followed, so a modest growth the clubs need passes on some seed
        Outcome passed = null;
        long seed = 1;
        for (; seed < 40 && passed == null; seed++) {
            SaveGame trial = game(1, 1);
            Outcome o = table(trial, grow(20), seed);
            if (o.passed()) {
                passed = o;
                g = trial;
            }
        }
        assertNotNull(passed, "a trusted chair carries a growth on some seed in 40");
        assertEquals(20, FormatProposal.sizeFor(g, COMP, 1968));
        assertEquals(20, FormatProposal.sizeFor(g, COMP, 1969), "a row holds until a later row replaces it");
        assertNull(FormatProposal.sizeFor(g, COMP, 1967), "the row starts in the season it names");
        assertTrue(FormatProposal.minute(g, grow(20)).startsWith(FormatProposal.PASSED + "|1967-06-15"));
        assertNotNull(passed.letter());
        assertEquals(FormatProposal.MSG_RESULT, passed.letter().getMessageType());
        assertEquals("fmt_already_put", FormatProposal.check(g, grow(24), MEETING), "once per season");

        // a proposal that takes places from clubs that need them is thrown out: nothing is written
        SaveGame cold = game(1, 1);
        Outcome failed = null;
        for (long s = 1; s < 40 && failed == null; s++) {
            SaveGame trial = game(1, 1);
            Outcome o = table(trial, grow(8), s);
            if (!o.passed()) {
                failed = o;
                cold = trial;
            }
        }
        assertNotNull(failed, "a cut the clubs do not want falls on some seed in 40");
        assertNull(FormatProposal.sizeFor(cold, COMP, 1968));
        assertTrue(FormatProposal.minute(cold, grow(8)).startsWith(FormatProposal.FAILED));
        assertTrue(failed.letter().getPlainTextMessage().length() > 0);
    }

    @Test
    void theSameSeedGivesTheSameVoteAndBadProposalsAreRefused() {
        Outcome a = table(game(1, 1), grow(20), 7);
        Outcome b = table(game(1, 1), grow(20), 7);
        assertEquals(a.passed(), b.passed());
        assertEquals(a.forShare(), b.forShare(), 1e-12);
        SaveGame g = game(1, 1);
        assertEquals("fmt_bad_size", FormatProposal.check(g, grow(FormatProposal.MAX_SIZE + 2), MEETING));
        assertEquals("fmt_bad_sections", FormatProposal.check(g,
                new Proposal("assoc", COMP, 1968, 20, 3, 0, 2, 2, null), MEETING));
        assertEquals("fmt_bad_year", FormatProposal.check(g,
                new Proposal("assoc", COMP, 1966, 20, 1, 0, 2, 2, null), MEETING));
        assertFalse(table(g, grow(FormatProposal.MIN_SIZE - 1), 1).passed());
        assertNull(FormatProposal.row(g, COMP, 1970), "a refused proposal writes no row");
        assertFalse(FormatProposal.forecast(g, BODY, grow(20), MEETING, 16).isEmpty(), "the forecast shows each group");
    }

    @Test
    void anAiChairTablesGrowthWhenHisBlocsWantPlacesAndTheVoteDecidesIt() {
        SaveGame g = game(1, 1);
        Proposal p = FormatProposal.aiProposal(g, BODY, MEETING);
        assertNotNull(p, "the clubs of this world need places");
        assertEquals(COMP, p.competition());
        assertTrue(p.size() > 16 && p.size() <= FormatProposal.MAX_SIZE);
        List<Message> sent = FormatProposal.daily(g, MEETING, RandomSource.seeded(3), null, DATA);
        assertEquals(1, sent.size(), "the AI chair puts it on the meeting day");
        assertEquals(1, FormatProposal.minutes(g).size());
        assertTrue(FormatProposal.daily(g, MEETING.plusDays(1), RandomSource.seeded(3), null, DATA).isEmpty(),
                "only on the meeting day");
    }

    @Test
    void theChairTablesADraftFromTheDeskAndOthersMayNot() {
        SaveGame g = game(1, 1);
        assertFalse(FormatProposal.mayTable(g, BODY, MEETING), "only the chair tables");
        PoliticsState.of(g).presidencies().put("assoc/president", "1967-01-01");
        assertTrue(FormatProposal.mayTable(g, BODY, MEETING));
        assertEquals(16, FormatProposal.currentSize(g, BODY, MEETING));
        assertFalse(FormatProposal.forecastOf(g, BODY, MEETING, 20, 1, 2, 2).isEmpty());
        Outcome o = FormatProposal.tableFor(g, BODY, MEETING, RandomSource.seeded(5), null, 20, 1, 2, 2);
        assertNotNull(o.letter());
        assertNotNull(FormatProposal.minute(g, new Proposal("assoc", COMP, FormatProposal.nextYear(MEETING), 20, 1, 0, 2, 2, null)), "tabling records the proposal");
    }

    @Test
    void asmEighteenTheForecastLowersMoneyPerClubWithAWhyAndTheAiWeighsIt() {
        FormatForecast.Forecast big = FormatForecast.of(grow(30), 16);
        assertTrue(big.of("money").stars() <= 2, "30 clubs thin the money per club: " + big.of("money").score());
        assertTrue(big.of("money").why().contains("53%"), big.of("money").why());
        assertFalse(big.of("travel").why().startsWith("fc_why"), "words, not keys: " + big.of("travel").why());
        assertEquals(FormatForecast.measures().size(), FormatForecast.lines(grow(30), 16).size());
        assertEquals(3, FormatForecast.of(grow(16), 16).of("money").stars(), "no change, no effect");
        assertTrue(FormatForecast.lines(grow(30), 16).get(0).contains("stars"), "words + stars (D46)");
        assertFalse(FormatProposal.effectsOf(game(1, 1), BODY, MEETING, 30, 1, 2, 2).isEmpty());
        // the AI weighs the same forecast: a huge growth is not tabled, a modest one is, and a stricter floor refuses it
        assertFalse(FormatForecast.aiAccepts(big), "the money and the talent cost more than the places buy");
        assertTrue(FormatForecast.aiAccepts(FormatForecast.of(grow(20), 16)));
        assertFalse(FormatForecast.aiAccepts(FormatForecast.of(grow(20), 16), 0.2));
    }

    @Test
    void asmEighteenTheActualIsSetAgainstTheForecastASeasonLater() {
        SaveGame g = null;
        for (long seed = 1; seed < 40 && g == null; seed++) {
            SaveGame trial = game(1, 1);
            if (table(trial, grow(20), seed).passed()) {
                g = trial;
            }
        }
        assertNotNull(g, "a trusted chair carries a growth on some seed in 40");
        assertEquals(1, PoliticsState.read(g).forecasts().size(), "a passed format keeps its forecast");
        assertTrue(FormatForecast.reviews(g, "assoc", MEETING).isEmpty(), "nothing to review before the season is played");
        List<FormatForecast.Review> reviews = FormatForecast.reviews(g, "assoc", LocalDate.of(1969, 8, 1));
        assertEquals(FormatForecast.measures().size(), reviews.size());
        FormatForecast.Review money = reviews.get(0);
        assertEquals("money", money.measure());
        assertEquals(FormatForecast.of(grow(20), 16).of("money").stars(), money.forecastStars());
        assertTrue(money.actualStars() > 0, "money has a reader in the ledger");
        assertEquals(0, reviews.get(2).actualStars(), "travel has none: not measured");
        assertFalse(money.line().contains("fc_review"), money.line());
        String kept = PoliticsState.read(g).forecasts().values().iterator().next();
        FormatForecast.reviews(g, "assoc", LocalDate.of(1970, 8, 1));
        assertEquals(kept, PoliticsState.read(g).forecasts().values().iterator().next(), "the actual is written once");
    }
}
