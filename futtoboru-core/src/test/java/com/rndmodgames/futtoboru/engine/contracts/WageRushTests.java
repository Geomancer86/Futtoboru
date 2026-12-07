package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.WageClaim;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * TRF-17: the wave of claims comes only on the day the maximum wage goes, only to the clubs it bound, the same for the
 * same seed, best men first; AI clubs answer by their means; a refusal lowers his spirits with a why line.
 */
@Tag("slow")
class WageRushTests extends BaseTest {

    private static final LocalDate ABOLITION = LocalDate.of(1961, 1, 18);
    private static final LocalDateTime DAY = ABOLITION.atTime(4, 0);

    private SaveGame game;
    private Club mine;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        mine = game.getCurrentClub();
        game.getWageClaims().clear();
    }

    private MessageManager messages() {
        return application.getGameEngine().getMessageManager();
    }

    private Club aiLeagueClub() {
        int season = ContractCalendar.seasonOf(ABOLITION.minusDays(1));
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != mine && !c.getPlayers().isEmpty()
                    && ContractBand.LEAGUE.equals(ContractManager.leagueStanding(game, c, season, true))) {
                return c;
            }
        }
        throw new AssertionError("no AI League club");
    }

    /** A claim for {@code p} asking a shilling more than his wage, due today. */
    private WageClaim claim(Club club, Player p, int extraShillings) {
        WageClaim w = new WageClaim();
        w.setId(100000L + game.getWageClaims().size());
        w.setClubId(club.getId());
        w.setPlayerId(p.getId());
        w.setDueOn(ABOLITION.atTime(12, 0));
        w.setAskedPence(Signings.pence(club.getContractForPlayer(p.getId()).getWeeklyWage()) + extraShillings * 12);
        game.getWageClaims().add(w);
        return w;
    }

    private Player professional(Club club) {
        for (Player p : club.getPlayers()) {
            if (club.getContractForPlayer(p.getId()) != null && !club.getContractForPlayer(p.getId()).isAmateur()
                    && club.getContractForPlayer(p.getId()).getTermsRaised() == null) {
                return p;
            }
        }
        throw new AssertionError("no professional at " + club.getName());
    }

    @Test
    void theWaveComesOnlyOnTheAbolitionDay() {
        assertTrue(WageRush.abolishedOn(ABOLITION));
        assertFalse(WageRush.abolishedOn(ABOLITION.minusDays(1)), "the cap still binds");
        assertFalse(WageRush.abolishedOn(ABOLITION.plusDays(1)), "no cap the day before either");
        assertFalse(WageRush.abolishedOn(LocalDate.of(1960, 1, 18)));
        assertFalse(WageRush.abolishedOn(LocalDate.of(1889, 1, 18)), "1888-1900: no cap at all, never a wave");
        for (LocalDate d : List.of(LocalDate.of(1960, 1, 18), ABOLITION.minusDays(1), ABOLITION.plusDays(1))) {
            WageRush.daily(game, d.atTime(4, 0), application.random(), messages());
            assertTrue(game.getWageClaims().isEmpty(), "no wave on " + d);
        }
        WageRush.daily(game, DAY, application.random(), messages());
        assertFalse(game.getWageClaims().isEmpty(), "the wave on the abolition day");
        int season = ContractCalendar.seasonOf(ABOLITION.minusDays(1));
        for (WageClaim w : game.getWageClaims()) {
            Club c = game.getClubById(w.getClubId());
            assertEquals(ContractBand.LEAGUE, ContractManager.leagueStanding(game, c, season, true),
                    c.getName() + ": only the clubs the cap bound");
        }
        int planned = game.getWageClaims().size();
        WageRush.plan(game, ABOLITION, application.random());
        assertEquals(planned, game.getWageClaims().size(), "planned once");
    }

    @Test
    void sameSeedSameWaveAndTheBetterMenAskFirst() {
        List<WageClaim> first = WageRush.plan(game, ABOLITION, application.random());
        List<String> a = new ArrayList<>();
        first.forEach(w -> a.add(w.getClubId() + ":" + w.getPlayerId() + ":" + w.getDueOn() + ":" + w.getAskedPence()));
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        game.getWageClaims().clear();
        List<String> b = new ArrayList<>();
        WageRush.plan(game, ABOLITION, application.random())
                .forEach(w -> b.add(w.getClubId() + ":" + w.getPlayerId() + ":" + w.getDueOn() + ":" + w.getAskedPence()));
        assertEquals(a, b, "same seed, same wave");

        long early = 0;
        long late = 0;
        int n = first.size();
        for (int i = 0; i < n; i++) {
            WageClaim w = first.get(i);
            long days = w.getDueOn().toLocalDate().toEpochDay() - ABOLITION.toEpochDay();
            assertTrue(days >= 1 && days <= 1 + WageRush.WAVE_DAYS + WageRush.JITTER_DAYS, "within the weeks after");
            Club c = game.getClubById(w.getClubId());
            assertNotNull(c);
        }
        // per club, claims are planned best man first: the first half of each club's claims writes earlier
        for (Club c : ContractManager.uniqueClubs(game)) {
            List<WageClaim> ofClub = new ArrayList<>();
            for (WageClaim w : first) {
                if (c.getId().equals(w.getClubId())) {
                    ofClub.add(w);
                }
            }
            for (int i = 0; i < ofClub.size(); i++) {
                long d = ofClub.get(i).getDueOn().toLocalDate().toEpochDay();
                if (i < ofClub.size() / 2) {
                    early += d;
                } else if (i >= ofClub.size() - ofClub.size() / 2) {
                    late += d;
                }
            }
        }
        assertTrue(early < late, "the better men write first");
    }

    @Test
    void anAiClubAnswersAtOnceByItsMeans() {
        Club ai = aiLeagueClub();
        Player p = professional(ai);
        BigDecimal before = ai.getContractForPlayer(p.getId()).getWeeklyWage();
        ai.setClubBalance(new BigDecimal("1000000"));
        WageClaim rich = claim(ai, p, 1);
        assertEquals(WageRush.Answer.ACCEPT, WageRush.advise(game, rich));
        WageRush.daily(game, DAY.plusDays(1), application.random(), messages());
        assertFalse(rich.isOpen(), "answered at once, no letter");
        assertNull(rich.getLetterId());
        assertEquals("ACCEPT", rich.getAnswer());
        assertTrue(ai.getContractForPlayer(p.getId()).getWeeklyWage().compareTo(before) > 0, "his wage went up");

        Club ai2 = aiLeagueClub();
        Player q = null;
        for (Player x : ai2.getPlayers()) {
            if (x != p && ai2.getContractForPlayer(x.getId()) != null && !ai2.getContractForPlayer(x.getId()).isAmateur()) {
                q = x;
                break;
            }
        }
        assertNotNull(q);
        ai2.setClubBalance(new BigDecimal("-1000"));
        q.setSpirits(50.0);
        WageClaim poor = claim(ai2, q, 1);
        assertEquals(WageRush.Answer.REFUSE, WageRush.advise(game, poor), "a club in debt refuses");
        WageRush.daily(game, DAY.plusDays(1), application.random(), messages());
        assertEquals("REFUSE", poor.getAnswer());
        assertEquals(50.0 + WageRush.REFUSE_SHIFT, Spirits.of(q), 1e-9);
    }

    @Test
    void thePlayersClubGetsALetterAndARefusalLowersHisSpiritsWithAWhy() {
        Player p = professional(mine);
        p.setSpirits(50.0);
        WageClaim w = claim(mine, p, 1);
        WageRush.daily(game, DAY.plusDays(1), application.random(), messages());
        assertTrue(w.isOpen(), "the player answers");
        Message letter = game.getAllMessages().stream().filter(m -> w.getLetterId() != null
                && w.getLetterId().equals(m.getId())).findFirst().orElseThrow();
        assertEquals(WageRush.MSG_CLAIM, letter.getMessageType());
        assertEquals(w, WageRush.ofLetter(game, letter));
        assertTrue(ReplyMarks.awaiting(game, letter, DAY.plusDays(1).toLocalDate()));
        letter.setIsRead(true);
        assertTrue(ReplyMarks.awaiting(game, letter, DAY.plusDays(1).toLocalDate()), "reading is not answering");

        BigDecimal before = mine.getContractForPlayer(p.getId()).getWeeklyWage();
        assertNull(WageRush.answer(game, w, WageRush.Answer.REFUSE, DAY.plusDays(2), application.random(), messages()));
        assertEquals("REFUSE", w.getAnswer());
        assertEquals("trf17_why_refused", w.getWhy());
        assertEquals(50.0 + WageRush.REFUSE_SHIFT, Spirits.of(p), 1e-9, "his spirits fall");
        assertEquals(0, before.compareTo(mine.getContractForPlayer(p.getId()).getWeeklyWage()), "terms unchanged");
        assertFalse(ReplyMarks.awaiting(game, letter, DAY.plusDays(2).toLocalDate()));
        assertTrue(WageRush.doneText(game, w).length() > 10);
    }

    @Test
    void acceptRaisesThroughTheContractCodeAndAnUnansweredLetterIsSettled() {
        Player p = professional(mine);
        WageClaim w = claim(mine, p, 1);
        WageRush.daily(game, DAY.plusDays(1), application.random(), messages());
        assertNull(WageRush.answer(game, w, WageRush.Answer.ACCEPT, DAY.plusDays(1), application.random(), messages()));
        assertEquals(w.getAskedPence().intValue(), Signings.pence(mine.getContractForPlayer(p.getId()).getWeeklyWage()));
        assertNotNull(mine.getContractForPlayer(p.getId()).getTermsRaised(), "BetterTerms marks the raise");

        Player q = null;
        for (Player x : mine.getPlayers()) {
            if (x != p && mine.getContractForPlayer(x.getId()) != null && !mine.getContractForPlayer(x.getId()).isAmateur()) {
                q = x;
                break;
            }
        }
        WageClaim later = claim(mine, q, 1);
        WageRush.daily(game, DAY.plusDays(1), application.random(), messages());
        assertTrue(later.isOpen());
        WageRush.daily(game, DAY.plusDays(WageRush.REPLY_DAYS + 2), application.random(), messages());
        assertFalse(later.isOpen(), "the committee answers an unanswered letter");
    }

    @Test
    void claimsSurviveASave() {
        Player p = professional(mine);
        WageClaim w = claim(mine, p, 2);
        WageRush.daily(game, DAY.plusDays(1), application.random(), messages());
        String text = SaveCodec.encode(game, "TRF-17", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        WageClaim back = loaded.getGame().getWageClaims().get(0);
        assertEquals(w.getAskedPence(), back.getAskedPence());
        assertEquals(w.getLetterId(), back.getLetterId());
        assertTrue(back.isOpen());
    }
}
