package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.Knowledge;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.data.recruitment.TrialDay;
import com.rndmodgames.futtoboru.data.recruitment.TrialMatch;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * TS-02a: the August trial match. The offer comes on its day for its Wednesday, at most four trialists play, each is
 * seen the whole match with the match attributes in focus (more than the practice game), the report has a line per
 * trialist, the AI clubs hold theirs with men picked by position, and the same seed gives the same match.
 */
@Tag("slow")
class TrialMatchTest extends BaseTest {

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static SaveGame newGame(long seed) {
        application.setSeed(seed);
        return NewGameFixture.newGame(application);
    }

    /** the first {@code n} candidates who are nobody's men here, put on the club's list */
    private static List<Player> listMen(SaveGame g, Club club, int n) {
        g.getShortlist().removeIf(e -> club.getId().equals(e.getClub()));
        List<Player> out = new ArrayList<>();
        for (Candidate c : g.getCandidates()) {
            Player p = c.getPlayer();
            if (out.size() < n && p != null && p.getId() != null && p.getPerson() != null && !Perception.isOwn(g, p)
                    && Shortlists.entry(g, club.getId(), p.getId()) == null) {
                Shortlists.arrive(g, club, p, ShortlistEntry.OWN, ShortlistEntry.LISTED, g.getGameDate());
                out.add(p);
            }
        }
        assertEquals(n, out.size(), "enough candidates");
        return out;
    }

    /** the August of the game's first season (a new game starts in the summer before it) */
    private static LocalDate start(SaveGame g) {
        LocalDate d = g.getGameDate().toLocalDate();
        return TrialMatches.seasonStart(d.getMonthValue() < 8 ? LocalDate.of(d.getYear(), 8, 1) : d);
    }

    private static Message offerLetter(SaveGame g) {
        for (Message m : g.getAllMessages()) {
            if (TrialMatches.MSG_OFFER.equals(m.getMessageType())) {
                return m;
            }
        }
        return null;
    }

    /** the offer of the player's club, made on its day */
    private static TrialMatch offered(SaveGame g) {
        LocalDate offer = TrialMatches.offerDay(start(g));
        g.setGameDate(offer.atTime(9, 0));
        TrialMatches.daily(g, g.getGameDate(), RandomSource.seeded(7L));
        return TrialMatches.of(g, g.getCurrentClub().getId(), TrialMatches.seasonOf(offer));
    }

    private static void playOn(SaveGame g, TrialMatch t, long seed) {
        g.setGameDate(t.getDate().toLocalDate().atTime(9, 0));
        TrialMatches.daily(g, g.getGameDate(), RandomSource.seeded(seed));
    }

    @Test
    void theOfferComesOnItsDayForAFreeWednesday() {
        SaveGame g = newGame(1888L);
        Club mine = g.getCurrentClub();
        LocalDate start = start(g);
        assertEquals(LocalDate.of(1888, 8, 1), start, "England's season starts on 1 August");
        LocalDate before = TrialMatches.offerDay(start).minusDays(1);
        if (!before.isBefore(g.getGameDate().toLocalDate())) {
            g.setGameDate(before.atTime(9, 0));
            TrialMatches.daily(g, g.getGameDate(), RandomSource.seeded(7L));
            assertTrue(g.getTrialMatches().isEmpty(), "nothing before the offer day");
        }
        TrialMatch t = offered(g);
        assertNotNull(t, "the offer is made on its day");
        assertTrue(t.isOffered());
        LocalDate day = t.getDate().toLocalDate();
        assertEquals(DayOfWeek.WEDNESDAY, day.getDayOfWeek(), "a Wednesday evening (R§2.3)");
        assertFalse(day.isBefore(start.plusDays(TrialMatches.EARLIEST)));
        assertFalse(TrialMatches.busy(mine, day), "a day with no match of the club");
        Message letter = offerLetter(g);
        assertNotNull(letter);
        assertEquals(t, TrialMatches.ofLetter(g, letter));
        assertTrue(ReplyMarks.awaiting(g, letter, g.getGameDate().toLocalDate()), "it waits for an answer");

        TrialMatches.daily(g, g.getGameDate().plusDays(1), RandomSource.seeded(7L));
        assertEquals(1, g.getTrialMatches().size(), "once a season");

        // an offer never answered lapses on the day
        g.setGameDate(t.getDate());
        TrialMatches.daily(g, g.getGameDate(), RandomSource.seeded(7L));
        assertEquals(TrialMatch.DECLINED, t.getState());
        assertFalse(ReplyMarks.awaiting(g, letter, g.getGameDate().toLocalDate()));
    }

    @Test
    void atMostFourTrialistsAndThePicksCloseBeforeTheDay() {
        SaveGame g = newGame(1888L);
        List<Player> men = listMen(g, g.getCurrentClub(), 6);
        TrialMatch t = offered(g);
        assertTrue(TrialMatches.hold(g, t));
        assertTrue(t.isArranged());
        assertEquals(TrialMatches.MAX_TRIALISTS, t.getTrialists().size(), "the suggestion fills the four places");
        for (TrialMatch.Trialist e : t.getTrialists()) {
            assertEquals(TrialMatch.RESERVES, e.getSide(), "suggested men play in the Reserves");
        }
        Player out = null;
        for (Player p : men) {
            if (t.trialist(p.getId()) == null) {
                out = p;
            }
        }
        assertNotNull(out);
        assertFalse(TrialMatches.setSide(g, t, out.getId(), TrialMatch.FIRST), "a fifth man is refused");
        Long first = t.getTrialists().get(0).getPlayer();
        assertTrue(TrialMatches.setSide(g, t, first, null));
        assertTrue(TrialMatches.setSide(g, t, out.getId(), TrialMatch.FIRST), "a place came free");
        assertTrue(t.trialist(out.getId()).isFirst());
        assertEquals(4, t.getTrialists().size());

        g.setGameDate(t.getDate().minusDays(TrialMatches.NOTICE_DAYS - 1L));
        assertFalse(TrialMatches.canPick(g, t), "the picks close the day before");
        assertFalse(TrialMatches.setSide(g, t, first, TrialMatch.RESERVES));
    }

    @Test
    void eachTrialistIsSeenTheWholeMatchMoreThanInAPracticeGame() {
        SaveGame g = newGame(1888L);
        Club mine = g.getCurrentClub();
        List<Player> men = listMen(g, mine, 2);
        TrialMatch t = offered(g);
        assertTrue(TrialMatches.hold(g, t));
        assertTrue(TrialMatches.setSide(g, t, men.get(1).getId(), TrialMatch.FIRST));
        playOn(g, t, 3L);

        assertTrue(t.isPlayed(), "played on its day: " + t.getState() + " " + t.getReason());
        assertEquals(2, t.getTrialists().size());
        assertTrue(t.getObservers().size() >= 2, "the secretary and the trainer at least: " + t.getObservers());
        for (Observers.Observer o : Observers.committee(mine)) {
            assertTrue(t.getObservers().contains(o.key()), "the committee watched too");
        }
        assertEquals(BigDecimalZero(), t.getGatePounds(), "no gate before TS-02b");
        assertEquals(1 + t.getTrialists().size(), t.getReport().size(), "the score, then a line per trialist");
        for (TrialMatch.Trialist e : t.getTrialists()) {
            Player man = Shortlists.man(g, e.getPlayer());
            assertTrue(e.getMark() > 0);
            assertTrue(String.join(" ", t.getReport()).contains(TrialDays.fullName(man)), "a line for him");
            for (String key : t.getObservers()) {
                Knowledge k = g.knowledgeOf(key, man.getId(), false);
                assertNotNull(k, key + " saw him");
                assertTrue(k.focusMinutes("perception") >= TrialMatches.MINUTES);
                assertTrue(k.focusMinutes(man.getPosition() == Position.GOALKEEPER ? "shot_stopping" : "speed")
                        >= TrialMatches.MINUTES, "a match shows his pace or his hands too");
            }
            TrialDay day = TrialDays.latest(g, mine.getId(), man.getId());
            assertNotNull(day, "the trial is on his record");
            assertEquals(TrialDays.Kind.MATCH.name(), day.getKind());
            assertFalse(TrialDays.canWatch(day, g.getGameDate()), "nothing to watch");
        }
        assertTrue(TrialMatches.MINUTES > PracticeGame.MINUTES, "bigger than the practice game");
        Message report = g.getAllMessages().get(g.getAllMessages().size() - 1);
        assertEquals(TrialMatches.MSG_REPORT, report.getMessageType());
        assertTrue(report.getPlainTextMessage().contains(t.getReport().get(1)), "the letter has the lines");
    }

    private static java.math.BigDecimal BigDecimalZero() {
        return java.math.BigDecimal.ZERO;
    }

    @Test
    void theAiHoldsItsOwnWithMenPickedByPosition() {
        SaveGame g = newGame(1890L);
        Club ai = null;
        for (Club c : g.getAllClubs()) {
            if (c != g.getCurrentClub() && c.getPlayers() != null && c.getPlayers().size() >= 14) {
                ai = c;
                break;
            }
        }
        assertNotNull(ai);
        List<Player> men = listMen(g, ai, 3);
        men.get(0).setPosition(Position.CENTRE_FORWARD);
        men.get(1).setPosition(Position.INSIDE_LEFT);
        men.get(2).setPosition(Position.GOALKEEPER);
        List<TrialMatch.Trialist> picks = TrialMatches.suggest(g, ai);
        assertEquals(3, picks.size());
        int keepers = 0;
        int forwards = 0;
        for (Player p : com.rndmodgames.futtoboru.engine.team.TeamSheets.available(ai)) {
            keepers += p.getPosition() == Position.GOALKEEPER ? 1 : 0;
            forwards += p.getPosition() != null && p.getPosition().getLine() == Position.Line.FORWARD ? 1 : 0;
        }
        boolean keeperFirst = keepers / 2.0 <= forwards / 10.0;
        assertEquals(keeperFirst ? men.get(2).getId() : men.get(0).getId(), picks.get(0).getPlayer(),
                "the thinnest line first (" + keepers + " keepers, " + forwards + " forwards)");
        assertEquals(keeperFirst ? men.get(0).getId() : men.get(2).getId(), picks.get(1).getPlayer(),
                "then one of the other line, before a second forward");

        LocalDate start = start(g);
        LocalDate day = TrialMatches.matchDay(ai, start);
        assertNotNull(day);
        TrialMatches.daily(g, day.minusDays(7).atTime(9, 0), RandomSource.seeded(5L));
        assertNull(TrialMatches.of(g, ai.getId(), TrialMatches.seasonOf(day)), "not before its day");
        TrialMatches.daily(g, day.atTime(9, 0), RandomSource.seeded(5L));
        TrialMatch t = TrialMatches.of(g, ai.getId(), TrialMatches.seasonOf(day));
        assertNotNull(t, "the AI club held its trial match");
        assertTrue(t.isPlayed());
        assertEquals(3, t.getTrialists().size());
        for (TrialMatch.Trialist e : t.getTrialists()) {
            assertEquals(TrialMatch.RESERVES, e.getSide());
            assertNotNull(TrialDays.latest(g, ai.getId(), e.getPlayer()));
        }
        for (Message m : g.getAllMessages()) {
            assertFalse(TrialMatches.MSG_REPORT.equals(m.getMessageType()), "no letter for an AI club's match");
        }
    }

    @Test
    void theSameSeedGivesTheSameMatch() {
        TrialMatch[] played = new TrialMatch[2];
        for (int i = 0; i < 2; i++) {
            SaveGame g = newGame(1889L);
            listMen(g, g.getCurrentClub(), 4);
            TrialMatch t = offered(g);
            TrialMatches.hold(g, t);
            playOn(g, t, 11L);
            played[i] = t;
        }
        assertTrue(played[0].isPlayed());
        assertEquals(played[0].getFirstGoals(), played[1].getFirstGoals());
        assertEquals(played[0].getReserveGoals(), played[1].getReserveGoals());
        assertEquals(played[0].getReport(), played[1].getReport());
    }
}
