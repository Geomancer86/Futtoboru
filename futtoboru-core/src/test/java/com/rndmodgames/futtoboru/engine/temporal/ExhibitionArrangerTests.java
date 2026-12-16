package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import com.rndmodgames.futtoboru.data.FriendlyTerms;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.temporal.ExhibitionArranger.Refusal;
import com.rndmodgames.futtoboru.engine.temporal.ExhibitionKinds.Kind;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/** E-05 S7: the gates of an exhibition night, the offer, the deposit at acceptance and the drawn failure. */
@Tag("slow") // D111: 28 s, over the 2 s of a per-merge test
public class ExhibitionArrangerTests extends BaseTest {

    /** A Wednesday in the season (the game starts 1 Apr 1888; the clock is moved to 1 Oct). */
    private static final LocalDate WEDNESDAY = LocalDate.of(1888, 10, 17);

    private SaveGame game;
    private Club preston;
    private Club visitors;
    private GameData data;
    private Kind wells;
    private FriendlyArranger arranger;

    @BeforeEach
    void setUp() {
        game = NewGameFixture.newGame(application);
        game.setGameDate(LocalDateTime.of(1888, 10, 1, 9, 0));
        preston = game.getCurrentClub();
        arranger = new FriendlyArranger(application, 1.0);
        visitors = arranger.possibleOpponents(preston).get(0);
        data = DatabaseLoader.getInstance().getGameData();
        wells = data.exhibitions().kind("wells-light");
        preston.setClubBalance(new BigDecimal("500"));
    }

    private Refusal check(LocalDate day) {
        return ExhibitionArranger.check(game, data, preston, visitors, day, wells, true);
    }

    @Test
    void anOrdinaryEveningIsAllowed() {
        assertEquals(Refusal.NONE, check(WEDNESDAY));
    }

    @Test
    void refusesTheWrongDayMonthNoticeHostAndEra() {
        assertEquals(Refusal.WRONG_DAY, check(LocalDate.of(1888, 10, 20)), "a Saturday");
        assertEquals(Refusal.WRONG_DAY, check(LocalDate.of(1889, 6, 5)), "June");
        assertEquals(Refusal.SHORT_NOTICE, check(LocalDate.of(1888, 10, 10)), "nine days ahead");
        assertEquals(Refusal.NOT_HOST,
                ExhibitionArranger.check(game, data, preston, visitors, WEDNESDAY, wells, false));
        assertEquals(Refusal.NOT_OFFERED, check(LocalDate.of(1901, 1, 9)), "past the lamp era");
        Kind bulbs = data.exhibitions().kind("bulbs-on-poles");
        assertEquals(Refusal.NOT_OFFERED,
                ExhibitionArranger.check(game, data, preston, visitors, WEDNESDAY, bulbs, true), "bulbs only from 1895");
    }

    @Test
    void refusesWhenThePurseCannotCoverTheHire() {
        preston.setClubBalance(new BigDecimal("39.99")); // 800 shillings = 40 pounds
        assertEquals(Refusal.NO_MONEY, check(WEDNESDAY));
        preston.setClubBalance(new BigDecimal("40"));
        assertEquals(Refusal.NONE, check(WEDNESDAY));
    }

    @Test
    void oneASeasonPerClubAndAShareOfThree() {
        Match mine = arranger.propose(preston, visitors, WEDNESDAY, true, wells);
        assertNotNull(mine);
        assertEquals(Refusal.HAS_ONE, check(WEDNESDAY.plusDays(7)));
        // the next season is free again
        assertEquals(Refusal.NONE, ExhibitionArranger.check(game, data, preston, visitors, LocalDate.of(1889, 10, 16),
                wells, true));
        // two more clubs fill the league-wide cap of three
        java.util.List<Club> others = arranger.possibleOpponents(preston);
        for (int i = 1; i <= 2; i++) {
            Match m = new Match();
            m.setId(game.getIdAllocator().nextId());
            m.setHomeClubId(others.get(i).getId());
            m.setMatchDateTime(WEDNESDAY.plusDays(i).atTime(19, 30));
            m.setExhibition(new ExhibitionPlan("arc-light", 4, 1200));
            others.get(i).getScheduledMatches().add(m);
        }
        Club fresh = others.get(3);
        fresh.setClubBalance(new BigDecimal("500"));
        assertEquals(Refusal.LEAGUE_CAP,
                ExhibitionArranger.check(game, data, fresh, preston, WEDNESDAY.plusDays(14), wells, true));
    }

    @Test
    void proposeWritesTheEveningOfferWithRaisedGuarantee() {
        Match m = arranger.propose(preston, visitors, WEDNESDAY, true, wells);
        assertNotNull(m);
        assertTrue(preston.getProposedMatches().contains(m));
        assertEquals(LocalDateTime.of(1888, 10, 17, 19, 30), m.getMatchDateTime());
        assertEquals(19, m.getKickOffHour());
        assertEquals("wells-light", m.getExhibition().getKindId());
        assertEquals(14, m.getExhibition().getLampCount());
        assertEquals(ExhibitionPlan.Failure.NONE, m.getExhibition().getFailure(), "not drawn before the answer");
        // the guarantee is the plain figure x1.5
        Match plain = new Match();
        plain.setMatchDateTime(WEDNESDAY.atTime(15, 0));
        plain.setFriendlyTerms(new FriendlyTerms(100, 30));
        ExhibitionArranger.attach(plain, wells, data.exhibitions().rules());
        assertEquals(150, plain.getFriendlyTerms().getGuaranteeShillings());
        assertEquals(30, plain.getFriendlyTerms().getSharePercent());
        assertEquals("gala", plain.getOccasion(), "E-06: an exhibition night is a gala");
        assertEquals(LocalTime(19, 30), plain.getMatchDateTime().toLocalTime());
    }

    private static java.time.LocalTime LocalTime(int h, int m) {
        return java.time.LocalTime.of(h, m);
    }

    @Test
    void aRefusedNightIsNotProposed() {
        assertNull(arranger.propose(preston, visitors, LocalDate.of(1888, 10, 20), true, wells));
        assertTrue(preston.getProposedMatches().isEmpty());
        assertNull(arranger.propose(preston, visitors, WEDNESDAY, false, wells));
    }

    @Test
    void acceptanceDrawsTheFailureAndBooksHalfTheHire() {
        Match m = arranger.propose(preston, visitors, WEDNESDAY, true, wells);
        BigDecimal before = preston.getClubBalance();
        BigDecimal spentBefore = preston.getSeasonExpenditure();
        game.setGameDate(game.getGameDate().plusDays(1));
        assertEquals(FriendlyArranger.Reason.NONE, arranger.answerProposals(preston).get(m.getId()));
        assertTrue(preston.getScheduledMatches().contains(m));
        assertEquals(400, m.getExhibition().getDepositPaidShillings(), "half of 800 shillings");
        assertEquals(0, before.subtract(preston.getClubBalance()).compareTo(new BigDecimal("20.00")), "20 pounds");
        assertEquals(0, preston.getSeasonExpenditure().subtract(spentBefore).compareTo(new BigDecimal("20.0000")));
        // the same seed and match id always give the same night
        ExhibitionPlan again = ExhibitionPlans.draw(ExhibitionArranger.rootOf(game), m, wells,
                data.exhibitions().rules());
        assertEquals(again.getFailure(), m.getExhibition().getFailure());
        assertEquals(again.getFailureMinute(), m.getExhibition().getFailureMinute());
        // answering twice books once
        ExhibitionArranger.onAccepted(game, data, m);
        assertEquals(0, before.subtract(preston.getClubBalance()).compareTo(new BigDecimal("20.00")));
    }

    @Test
    void aClashCallsTheNightOffAndTheDepositIsLost() {
        Match m = arranger.propose(preston, visitors, WEDNESDAY, true, wells);
        game.setGameDate(game.getGameDate().plusDays(1));
        arranger.answerProposals(preston);
        BigDecimal afterDeposit = preston.getClubBalance();
        Match cup = new Match();
        cup.setId(game.getIdAllocator().nextId());
        cup.setMatchType(Match.CUP_MATCH);
        cup.setHomeClubId(preston.getId());
        cup.setAwayClubId(visitors.getId());
        cup.setMatchDateTime(WEDNESDAY.atTime(15, 0));
        preston.getScheduledMatches().add(cup);
        arranger.cancelClashes(preston);
        assertTrue(preston.getScheduledMatches().stream().noneMatch(x -> x == m), "the night is off");
        assertEquals(0, afterDeposit.compareTo(preston.getClubBalance()), "no refund");
    }
}
