package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.GroundCall;
import com.rndmodgames.futtoboru.data.GroundWork;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.grounds.GroundWorks;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * WEATHER-01: the secretary's say on a frozen or waterlogged ground at a home match: the letter, the three answers (play,
 * ask the referee to inspect, call it off), the referee's seeded verdict, the consequences of playing, the drainage
 * work, and the AI clubs deciding by the old rule.
 */
class GroundCallsTests extends BaseTest {

    private static final long SEED = 1890L;
    private static final LocalDate DAY = LocalDate.of(1889, 1, 12);
    private static final LocalTime KICK_OFF = LocalTime.of(15, 0);

    private long nextId = 100;

    /** A ground key frozen or waterlogged on DAY whose old verdict is unfit (or, with {@code unfit} false, fit). */
    private static String doubtfulGround(RandomSource root, boolean unfit) {
        for (int i = 0; i < 20000; i++) {
            String g = "ground-" + i;
            if (Postponements.causeOf(Postponements.weatherOn(root, DAY, g)) != null
                    && (Postponements.calledOff(root, DAY, g) != null) == unfit) {
                return g;
            }
        }
        throw new AssertionError("no ground found");
    }

    private Club club(SaveGame game, String name, String ground) {
        Club c = new Club(name);
        c.setId(nextId++);
        Stadium s = new Stadium();
        s.setName(name + " Park");
        s.setDataId(ground);
        s.setCapacity(5000);
        c.setStadium(s);
        c.setClubBalance(new BigDecimal("1000"));
        c.setCommittee(new com.rndmodgames.futtoboru.data.ClubCommittee());
        game.getAllClubs().add(c);
        return c;
    }

    private Match match(Club home, Club away) {
        Match m = new Match();
        m.setId(nextId++);
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(DAY.atTime(KICK_OFF));
        m.setIsAccepted(true);
        home.getScheduledMatches().add(m);
        away.getScheduledMatches().add(m);
        return m;
    }

    private static void playerManages(SaveGame game, Club club) {
        Person owner = new Person();
        owner.setCurrentClubId(club.getId());
        game.setOwner(owner);
    }

    /** A world with the player at home on a doubtful ground; letters collected. */
    private static final class World {
        SaveGame game = new SaveGame();
        Club home;
        Club away;
        Match match;
        List<Message> letters = new ArrayList<>();
        GroundCall call;
    }

    private World world(RandomSource root, boolean unfit) {
        World w = new World();
        w.home = club(w.game, "Preston", doubtfulGround(root, unfit));
        w.away = club(w.game, "Bolton", "elsewhere");
        w.match = match(w.home, w.away);
        playerManages(w.game, w.home);
        List<Postponements.Postponed> out = Postponements.daily(w.game, DAY, root, w.letters::add);
        assertTrue(out.isEmpty(), "the secretary decides: nothing is put off yet");
        w.call = w.game.getGroundCalls().isEmpty() ? null : w.game.getGroundCalls().get(0);
        return w;
    }

    @Test
    void theMorningLetterAsksTheSecretaryAndTheMatchStandsUnanswered() {
        RandomSource root = RandomSource.seeded(SEED);
        World w = world(root, true);
        assertNotNull(w.call);
        assertEquals(1, w.letters.size());
        Message letter = w.letters.get(0);
        assertEquals(GroundCalls.MSG_CALL, letter.getMessageType());
        assertTrue(ReplyMarks.awaiting(w.game, letter, DAY), "a letter that needs an answer");
        assertTrue(w.call.isOpen());
        assertEquals(DAY.atTime(KICK_OFF), w.match.getMatchDateTime(), "not put off");
        assertTrue(GroundCalls.knockFactor(w.match) > 1.0, "unanswered means play");
        assertSame(w.call, GroundCalls.ofLetter(w.game, letter));
        assertFalse(letter.getPlainTextMessage().isEmpty());
    }

    /** Playtest 4 Dec (sitting 3, bug 11): the open call holds the player's match until answered, that day only. */
    @Test
    void theOpenCallHoldsTheMatchUntilAnsweredThatDayOnly() {
        RandomSource root = RandomSource.seeded(SEED);
        World w = world(root, true);
        w.game.getAllMessages().addAll(w.letters);
        w.game.setGameDate(DAY.atTime(9, 0));
        assertSame(w.letters.get(0), GroundCalls.openLetterToday(w.game));
        GroundCalls.answer(w.game, w.call, GroundCalls.Answer.PLAY, root, w.game.getGameDate(), null);
        assertNull(GroundCalls.openLetterToday(w.game), "answered: the match may be played");
        World later = world(RandomSource.seeded(SEED), true);
        later.game.getAllMessages().addAll(later.letters);
        later.game.setGameDate(DAY.plusDays(1).atTime(9, 0));
        assertNull(GroundCalls.openLetterToday(later.game), "a call left from yesterday holds nothing");
    }

    private static void assertSame(Object a, Object b) {
        org.junit.jupiter.api.Assertions.assertSame(a, b);
    }

    @Test
    void aFitGroundOrADryDayAsksNothing() {
        RandomSource root = RandomSource.seeded(SEED);
        SaveGame game = new SaveGame();
        // September: no frost; a dry ground is never doubtful
        LocalDate sept = LocalDate.of(1888, 9, 15);
        Club home = club(game, "Preston", "ground-dry");
        Club away = club(game, "Bolton", "elsewhere");
        Match m = match(home, away);
        m.setMatchDateTime(sept.atTime(KICK_OFF));
        playerManages(game, home);
        List<Message> letters = new ArrayList<>();
        boolean doubtful = Postponements.causeOf(Postponements.weatherOn(root, sept, "ground-dry")) != null;
        Postponements.daily(game, sept, root, letters::add);
        assertEquals(doubtful, !game.getGroundCalls().isEmpty());
        if (!doubtful) {
            assertTrue(letters.isEmpty());
            assertNull(m.getGroundRisk());
        }
    }

    @Test
    void playingKeepsTheMatchOnWithMoreKnocksAndASmallerGate() {
        RandomSource root = RandomSource.seeded(SEED);
        World w = world(root, true);
        List<Message> out = new ArrayList<>();
        String result = GroundCalls.answer(w.game, w.call, GroundCalls.Answer.PLAY, root, DAY.atTime(9, 0), out::add);
        assertEquals("played", result);
        assertEquals(DAY.atTime(KICK_OFF), w.match.getMatchDateTime());
        assertEquals(GroundCalls.KNOCK_FACTOR, GroundCalls.knockFactor(w.match));
        assertEquals(GroundCalls.GATE_FACTOR, GroundCalls.crowdFactor(w.match));
        assertEquals(1, out.size(), "a paper line");
        assertTrue(out.get(0).getPlainTextMessage().contains("Preston"), out.get(0).getPlainTextMessage());
        assertTrue(ReplyMarks.answered(w.game, w.letters.get(0)));
        assertNull(GroundCalls.answer(w.game, w.call, GroundCalls.Answer.CALL_OFF, root, DAY.atTime(9, 0), out::add),
                "answered once");
    }

    @Test
    void theKnockFactorRaisesKnocksOnTheSameDraws() {
        List<com.rndmodgames.futtoboru.data.Player> men = new ArrayList<>();
        for (int i = 0; i < 2000; i++) {
            men.add(new com.rndmodgames.futtoboru.data.Player());
        }
        com.rndmodgames.futtoboru.engine.injuries.InjuryRules rules = com.rndmodgames.futtoboru.engine.injuries.InjuryRules.DEFAULTS;
        int plain = com.rndmodgames.futtoboru.engine.injuries.MatchInjuries
                .roll(men, rules, RandomSource.seeded(7)).size();
        int risky = com.rndmodgames.futtoboru.engine.injuries.MatchInjuries
                .roll(men, rules, RandomSource.seeded(7), GroundCalls.KNOCK_FACTOR).size();
        assertTrue(risky > plain, plain + " v " + risky);
        assertEquals(plain, com.rndmodgames.futtoboru.engine.injuries.MatchInjuries
                .roll(men, rules, RandomSource.seeded(7), 1.0).size(), "factor 1 is the plain roll");
    }

    @Test
    void anOrdinaryMatchHasNoRisk() {
        Match m = new Match();
        assertEquals(1.0, GroundCalls.knockFactor(m));
        assertEquals(1.0, GroundCalls.crowdFactor(m));
        assertEquals(1.0, GroundCalls.knockFactor(null));
    }

    @Test
    void theRefereesInspectionIsTheSeededVerdictOfTheOldStream() {
        RandomSource root = RandomSource.seeded(SEED);
        World unfit = world(root, true);
        String r1 = GroundCalls.answer(unfit.game, unfit.call, GroundCalls.Answer.INSPECT, root, DAY.atTime(9, 0),
                unfit.letters::add);
        assertEquals("referee_off", r1);
        assertNotEquals(DAY, unfit.match.getMatchDateTime().toLocalDate(), "rearranged");
        assertNull(unfit.match.getGroundRisk());
        assertEquals(1, unfit.match.getPostponements());

        World fit = world(root, false);
        String r2 = GroundCalls.answer(fit.game, fit.call, GroundCalls.Answer.INSPECT, root, DAY.atTime(9, 0),
                fit.letters::add);
        assertEquals("referee_fit", r2);
        assertEquals(DAY, fit.match.getMatchDateTime().toLocalDate(), "passed fit: played");
        assertTrue(GroundCalls.knockFactor(fit.match) > 1.0, "still a frozen or sodden ground");

        // the same seed gives the same verdict again, and it is the old stream's own
        RandomSource again = RandomSource.seeded(SEED);
        World unfit2 = world(again, true);
        assertEquals(r1, GroundCalls.answer(unfit2.game, unfit2.call, GroundCalls.Answer.INSPECT, again,
                DAY.atTime(9, 0), unfit2.letters::add));
        assertNotNull(Postponements.calledOff(again, DAY, Postponements.groundOf(unfit2.match, unfit2.home)));
    }

    @Test
    void callingItOffPutsTheMatchOffPaysBackTheGateAndTheVisitorsMayProtest() {
        RandomSource root = RandomSource.seeded(SEED);
        World w = world(root, false); // the old rule would have played it: the secretary's call stands alone
        BigDecimal homeBefore = w.home.getClubBalance();
        BigDecimal awayBefore = w.away.getClubBalance();
        List<Message> out = new ArrayList<>();
        String result = GroundCalls.answer(w.game, w.call, GroundCalls.Answer.CALL_OFF, root, DAY.atTime(9, 0), out::add);
        assertEquals("club_off", result);
        assertNotEquals(DAY, w.match.getMatchDateTime().toLocalDate(), "rearranged by the League's rule");
        assertEquals("frost".equals(w.call.getCause()) ? "frost" : "flood", w.match.getPostponedWhy());
        assertNull(w.match.getGroundRisk());
        assertEquals(1, out.size());
        String text = out.get(0).getPlainTextMessage();
        assertTrue(text.contains("No tickets had been sold") || text.contains("paid back"), text);
        // a protest costs the home club the visitors' expenses and pays them; no protest moves nothing
        BigDecimal paid = homeBefore.subtract(w.home.getClubBalance());
        assertEquals(paid.negate(), awayBefore.subtract(w.away.getClubBalance()));
        assertTrue(paid.signum() == 0 || paid.compareTo(new BigDecimal("10")) == 0, "paid " + paid);
        assertEquals(paid.signum() > 0, text.contains("protest at a call-off"), text);
    }

    @Test
    void theProtestIsSeededSoTheSameDayGivesTheSameProtest() {
        BigDecimal first = null;
        for (int run = 0; run < 2; run++) {
            RandomSource root = RandomSource.seeded(SEED);
            World w = world(root, true);
            GroundCalls.answer(w.game, w.call, GroundCalls.Answer.CALL_OFF, root, DAY.atTime(9, 0), m -> { });
            BigDecimal paid = new BigDecimal("1000").subtract(w.home.getClubBalance());
            if (first == null) {
                first = paid;
            } else {
                assertEquals(first, paid);
            }
        }
    }

    @Test
    void theAiClubsDecideByTheOldRuleWhoeverTheirOpponentIs() {
        RandomSource root = RandomSource.seeded(SEED);
        SaveGame game = new SaveGame();
        Club home = club(game, "Preston", doubtfulGround(root, true));
        Club away = club(game, "Bolton", "elsewhere");
        Club mine = club(game, "Stoke", "elsewhere-2");
        Match m = match(home, away);
        playerManages(game, mine);
        List<Message> letters = new ArrayList<>();
        List<Postponements.Postponed> out = Postponements.daily(game, DAY, root, letters::add);
        assertEquals(1, out.size(), "put off exactly as before");
        assertTrue(game.getGroundCalls().isEmpty(), "no question for an AI club");
        assertTrue(letters.isEmpty());
        assertNotEquals(DAY, m.getMatchDateTime().toLocalDate());
        // the player away at the same ground: the old rule too (the call is the home club's)
        SaveGame other = new SaveGame();
        Club h = club(other, "Preston", doubtfulGround(root, true));
        Club a = club(other, "Bolton", "elsewhere");
        Match m2 = match(h, a);
        playerManages(other, a);
        List<Message> awayLetters = new ArrayList<>();
        assertEquals(1, Postponements.daily(other, DAY, root, awayLetters::add).size());
        assertEquals(1, awayLetters.size(), "the old letter");
        assertEquals(Postponements.MSG_POSTPONED, awayLetters.get(0).getMessageType());
        assertNotEquals(DAY, m2.getMatchDateTime().toLocalDate());
    }

    @Test
    void theOldVerdictIsUnchangedWithoutDrainageAndLowerWithIt() {
        RandomSource root = RandomSource.seeded(SEED);
        int plain = 0;
        int drained = 0;
        for (int i = 0; i < 4000; i++) {
            String g = "ground-" + i;
            boolean p = Postponements.calledOff(root, DAY, g) != null;
            boolean d = Postponements.calledOff(root, DAY, g, Postponements.DRAINED_UNFIT) != null;
            assertEquals(p, Postponements.calledOff(root, DAY, g, 1.0) != null, "factor 1 changes nothing");
            assertFalse(d && !p, "a drained ground is never unfit where a plain one is fit");
            plain += p ? 1 : 0;
            drained += d ? 1 : 0;
        }
        assertTrue(plain > 0 && drained < plain, plain + " v " + drained);
    }

    @Test
    void aDrainedGroundIsFoundUnfitLessOften() {
        SaveGame game = new SaveGame();
        Club home = club(game, "Preston", "x");
        Match m = new Match();
        assertEquals(1.0, Postponements.drainFactor(m, home));
        home.getCommittee().getGroundBuilt().add(new GroundWork(GroundWorks.DRAINAGE, DAY.atStartOfDay(),
                DAY.atStartOfDay(), 1, 0));
        assertEquals(Postponements.DRAINED_UNFIT, Postponements.drainFactor(m, home));
    }

    @Test
    void drainageIsAGroundWorkOfTheCommitteeThatAddsNoRoom() {
        GroundWorks.Work w = GroundWorks.of(GroundWorks.DRAINAGE);
        assertNotNull(w);
        assertEquals(0, w.places());
        assertTrue(GroundWorks.isKind(GroundWorks.DRAINAGE));
        assertEquals("motion_kind_ground_drainage", GroundWorks.nameKey(GroundWorks.DRAINAGE));
        LocalDateTime may = LocalDateTime.of(1889, 6, 1, 9, 0);
        SaveGame game = new SaveGame();
        Club c = club(game, "Preston", "x");
        assertNull(GroundWorks.whyNot(c, GroundWorks.DRAINAGE, may));
        assertTrue(GroundWorks.start(c, GroundWorks.DRAINAGE, may));
        assertFalse(GroundWorks.built(c, GroundWorks.DRAINAGE));
    }
}
