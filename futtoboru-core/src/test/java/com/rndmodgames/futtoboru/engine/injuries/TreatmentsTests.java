package com.rndmodgames.futtoboru.engine.injuries;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.data.Treatment;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.injuries.Treatments.Option;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.SplittableRandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * MED-01: each treatment's effect on days, fee and risk; the fee booked through the books; the committee's choice of
 * an unanswered letter; the AI clubs' rule (D31); a man played through it breaking down; same seed, same game.
 */
@Tag("slow") // D111: 21 s, over the 2 s of a per-merge test
class TreatmentsTests extends BaseTest {

    private static final LocalDateTime DAY = LocalDateTime.of(1888, 10, 6, 15, 0);

    private static Treatment record(InjuryKind kind, int base, double luck) {
        Treatment t = new Treatment();
        t.setKind(kind.dataId());
        t.setBaseDays(base);
        t.setLuck(luck);
        t.setHurtOn(DAY.toLocalDate().atStartOfDay());
        return t;
    }

    /** The man of rank {@code rank} by ability in his club (0 = the best). */
    private static Player ranked(Club club, int rank) {
        List<Player> men = new ArrayList<>(club.getPlayers());
        men.sort(Comparator.comparingDouble((Player q) -> -ContractTerms.ability(q)).thenComparing(Player::getId));
        return men.get(rank);
    }

    private static Club aiClub(SaveGame game) {
        for (Club c : game.getAllClubs()) {
            if (c != null && c != game.getCurrentClub() && c.getPlayers().size() > 12) {
                return c;
            }
        }
        throw new AssertionError("no AI club");
    }

    /** Hurts {@code p} on DAY for {@code days} and opens his treatment (human = the letter waits). */
    private static Treatment hurt(SaveGame game, Club club, Player p, InjuryKind kind, int days, double luck,
            boolean human) {
        p.setInjury(new PlayerInjury(kind, DAY.toLocalDate().atStartOfDay(), days, null));
        Treatment t = Treatments.open(game, club, p, kind, DAY, days, null, null, true, DAY, null);
        t.setLuck(luck);
        if (!human) {
            t.setDecideBy(null);
            Treatments.choose(game, t, Treatments.advise(game, t, DAY.toLocalDate()).option(), DAY, false, null);
        }
        return t;
    }

    @Test
    void eachOptionHasItsDaysFeeAndRisk() {
        Treatment t = record(InjuryKind.PASSENGER, 20, 0.9);
        Treatments.Effect rest = Treatments.effect(t, Option.REST);
        assertEquals(20, rest.days());
        assertEquals(0, rest.cost().signum());
        assertEquals(0.0, rest.risk());
        Treatments.Effect doctor = Treatments.effect(t, Option.DOCTOR);
        assertEquals(12, doctor.days(), "the bone-setter: fewer days");
        assertEquals(0, Shortlists.pounds(252).compareTo(doctor.cost()), "a guinea for a passenger");
        assertTrue(doctor.risk() > 0 && doctor.wrongDays() > 20, "a bad setting keeps him out longer");
        Treatments.Effect play = Treatments.effect(t, Option.PLAY);
        assertEquals(0, play.days(), "playing through it: no days off");
        assertEquals(0, play.cost().signum());
        assertTrue(play.wrongDays() > 20, "if it gives way, longer than resting");
        assertTrue(Treatments.effect(record(InjuryKind.CARRIED_OFF, 20, 0.9), Option.PLAY).risk() > play.risk());
        assertTrue(Treatments.effect(record(InjuryKind.KNOCK, 5, 0.9), Option.PLAY).risk() < play.risk());
        assertTrue(Treatments.effect(record(InjuryKind.CARRIED_OFF, 20, 0.9), Option.DOCTOR).cost()
                .compareTo(doctor.cost()) > 0, "two guineas for a man carried off");
        // D46: words and stars agree
        assertEquals(5, Treatments.safetyStars(rest.risk()));
        assertEquals("treat_risk_none", Treatments.riskKey(rest.risk()));
        assertEquals(1, Treatments.safetyStars(0.6));
        assertTrue(Treatments.safetyStars(play.risk()) < Treatments.safetyStars(doctor.risk()));
    }

    @Test
    void restKeepsHisDaysAndTheDoctorShortensThemAndBooksTheFee() {
        SaveGame game = NewGameFixture.newGame(application);
        game.setGameDate(DAY);
        Club mine = game.getCurrentClub();
        mine.setClubBalance(new BigDecimal("100"));
        Player a = mine.getPlayers().get(0);
        Player b = mine.getPlayers().get(1);
        Player c = mine.getPlayers().get(2);
        Treatment rest = hurt(game, mine, a, InjuryKind.PASSENGER, 20, 0.9, true);
        Treatment good = hurt(game, mine, b, InjuryKind.PASSENGER, 20, 0.9, true);
        Treatment bad = hurt(game, mine, c, InjuryKind.PASSENGER, 20, 0.01, true);
        int expensesBefore = mine.getExpensesHistory().size();
        BigDecimal seasonBefore = mine.getSeasonExpenditure();

        assertTrue(Treatments.choose(game, rest, Option.REST, DAY, false, null));
        assertEquals(DAY.toLocalDate().plusDays(20), a.getInjury().getUntil().toLocalDate());
        assertEquals(0, new BigDecimal("100").compareTo(mine.getClubBalance()), "rest is free");

        Treatments.choose(game, good, Option.DOCTOR, DAY, false, null);
        assertEquals(DAY.toLocalDate().plusDays(12), b.getInjury().getUntil().toLocalDate(), "back sooner");
        assertFalse(good.isWentWrong());
        BigDecimal fee = Shortlists.pounds(252);
        assertEquals(0, new BigDecimal("100").subtract(fee).compareTo(mine.getClubBalance()), "the fee is paid");
        assertEquals(0, seasonBefore.add(fee).compareTo(mine.getSeasonExpenditure()), "into the season's spending");
        ClubExpenses booked = mine.getExpensesHistory().get(mine.getExpensesHistory().size() - 1);
        assertEquals(expensesBefore + 1, mine.getExpensesHistory().size(), "one record in the books");
        assertEquals(0, fee.compareTo(booked.getOtherExpenses()));
        assertEquals(0, fee.compareTo(good.getCost()));

        Treatments.choose(game, bad, Option.DOCTOR, DAY, false, null);
        assertTrue(bad.isWentWrong(), "a low draw: the setting goes wrong");
        assertEquals(DAY.toLocalDate().plusDays(28), c.getInjury().getUntil().toLocalDate(), "out longer");
        assertFalse(Treatments.choose(game, bad, Option.REST, DAY, false, null), "settled once");
    }

    @Test
    void playingThroughItClearsHimAndABadInjuryGivesWay() {
        SaveGame game = NewGameFixture.newGame(application);
        game.setGameDate(DAY);
        Club mine = game.getCurrentClub();
        Player safe = mine.getPlayers().get(0);
        Player unlucky = mine.getPlayers().get(1);
        Treatment ok = hurt(game, mine, safe, InjuryKind.PASSENGER, 10, 0.9, true);
        Treatment worse = hurt(game, mine, unlucky, InjuryKind.PASSENGER, 10, 0.1, true);
        Treatments.choose(game, ok, Option.PLAY, DAY, false, null);
        Treatments.choose(game, worse, Option.PLAY, DAY, false, null);
        assertNull(safe.getInjury(), "no days off");
        assertNull(unlucky.getInjury());
        assertTrue(TeamSheets.isAvailable(unlucky));
        assertNotNull(worse.getBreaksDownOn());
        assertNull(ok.getBreaksDownOn());

        int letters = game.getAllMessages().size();
        Treatments.daily(game, DAY.plusDays(Treatments.PLAY_BREAKS_AFTER_DAYS - 1), gameEngine.getMessageManager());
        assertNull(unlucky.getInjury(), "still playing");
        Treatments.daily(game, DAY.plusDays(Treatments.PLAY_BREAKS_AFTER_DAYS), gameEngine.getMessageManager());
        assertNotNull(unlucky.getInjury(), "it gives way on his day");
        assertEquals(18, unlucky.getInjury().getDaysOut(), "longer than the 10 days of rest");
        assertNull(worse.getBreaksDownOn());
        assertTrue(game.getAllMessages().size() > letters, "the secretary is told");
        assertNull(safe.getInjury());
    }

    @Test
    void anUnansweredLetterTakesTheCommitteesChoice() {
        SaveGame game = NewGameFixture.newGame(application);
        game.setGameDate(DAY);
        Club mine = game.getCurrentClub();
        Player p = ranked(mine, mine.getPlayers().size() - 1); // not one of the eleven: rest
        Treatment t = hurt(game, mine, p, InjuryKind.CARRIED_OFF, 30, 0.9, true);
        assertTrue(t.isOpen());
        assertEquals(DAY.toLocalDate().plusDays(Treatments.REPLY_DAYS), t.getDecideBy().toLocalDate());
        Treatments.daily(game, DAY.plusDays(Treatments.REPLY_DAYS), gameEngine.getMessageManager());
        assertTrue(t.isOpen(), "the letter waits until its day is over");
        Treatments.daily(game, DAY.plusDays(Treatments.REPLY_DAYS + 1), gameEngine.getMessageManager());
        assertFalse(t.isOpen());
        assertTrue(t.isByCommittee());
        assertEquals(Option.REST.name(), t.getChoice());
        Message last = game.getAllMessages().get(game.getAllMessages().size() - 1);
        assertEquals(InjuryManager.MSG_TREATMENT, last.getMessageType(), "the committee tells the secretary");
        assertFalse(last.getPlainTextMessage().contains("treat_"), last.getPlainTextMessage());
    }

    @Test
    void aiClubsWeighTheirMoneyAndTheMansPlace() {
        SaveGame game = NewGameFixture.newGame(application);
        game.setGameDate(DAY);
        Club ai = aiClub(game);
        ai.setClubBalance(new BigDecimal("500"));
        Treatment reserve = hurt(game, ai, ranked(ai, ai.getPlayers().size() - 1), InjuryKind.CARRIED_OFF, 30, 0.9,
                false);
        assertEquals(Option.REST.name(), reserve.getChoice(), "a reserve rests: it costs nothing");
        Treatment star = hurt(game, ai, ranked(ai, 0), InjuryKind.CARRIED_OFF, 30, 0.9, false);
        assertEquals(Option.DOCTOR.name(), star.getChoice(), "the best man, long out, a rich club: the bone-setter");
        Treatment knock = hurt(game, ai, ranked(ai, 1), InjuryKind.KNOCK, 5, 0.9, false);
        assertEquals(Option.PLAY.name(), knock.getChoice(), "one of the eleven with a slight knock plays on");
        Treatment passenger = hurt(game, ai, ranked(ai, 2), InjuryKind.PASSENGER, 10, 0.9, false);
        assertEquals(Option.REST.name(), passenger.getChoice(), "too bad to play on, too short for the fee");

        ai.setClubBalance(BigDecimal.ONE);
        Treatment poor = hurt(game, ai, ranked(ai, 3), InjuryKind.CARRIED_OFF, 30, 0.9, false);
        assertEquals(Option.REST.name(), poor.getChoice(), "a poor club cannot spare the fee");
        assertEquals("treat_why_cannot_afford", Treatments.advise(game, poor, DAY.toLocalDate()).whyKey());
    }

    @Test
    void theMatchGivesTheHumanALetterToAnswerAndTheAiAChoiceSameSeedSameGame() {
        String first = playOnce();
        String second = playOnce();
        assertEquals(first, second, "same seed, same treatments");
    }

    private String playOnce() {
        SaveGame game = NewGameFixture.newGame(application);
        game.setGameDate(DAY);
        Club mine = game.getCurrentClub();
        Club ai = aiClub(game);
        ai.setClubBalance(new BigDecimal("500"));
        Player hurtMine = mine.getPlayers().get(0);
        Player hurtAi = ranked(ai, 0);
        Match m = new Match();
        m.setId(996_001L);
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(mine.getId());
        m.setAwayClubId(ai.getId());
        m.setMatchDateTime(DAY);
        m.getHomeInjuries().add(new MatchInjury(hurtMine.getPerson().getId(), InjuryKind.PASSENGER, 30, null, 12));
        m.getAwayInjuries().add(new MatchInjury(hurtAi.getPerson().getId(), InjuryKind.CARRIED_OFF, 60, null, 40));
        ai.getPlayedMatches().add(m);

        InjuryManager.applyAfterMatch(game, m, gameEngine.getMessageManager(), new SplittableRandomSource(77L));

        Treatment mineT = null;
        Treatment aiT = null;
        for (Treatment t : game.getTreatments()) {
            if (mine.getId().equals(t.getClubId())) {
                mineT = t;
            } else if (ai.getId().equals(t.getClubId())) {
                aiT = t;
            }
        }
        assertNotNull(mineT);
        assertTrue(mineT.isOpen(), "the secretary chooses");
        Message letter = null;
        for (Message msg : game.getAllMessages()) {
            if (InjuryManager.MSG_INJURY.equals(msg.getMessageType())) {
                letter = msg;
            }
        }
        assertNotNull(letter);
        assertEquals(letter.getId(), mineT.getLetterId());
        assertTrue(ReplyMarks.awaiting(game, letter, DAY.toLocalDate()), "the letter needs an answer");
        assertNotNull(aiT);
        assertEquals(Option.DOCTOR.name(), aiT.getChoice(), "the AI club chose at once");
        assertEquals(aiT.getFinalDays(), m.getAwayInjuries().get(0).getDaysOut(), "the record says his real days");
        assertEquals(DAY.toLocalDate().plusDays(aiT.getFinalDays()), hurtAi.getInjury().getUntil().toLocalDate());

        Treatments.choose(game, mineT, Option.REST, DAY, false, null);
        assertFalse(ReplyMarks.awaiting(game, letter, DAY.toLocalDate()), "answered");
        return mineT.getLuck() + "/" + aiT.getLuck() + "/" + aiT.getFinalDays() + "/" + aiT.isWentWrong();
    }
}
