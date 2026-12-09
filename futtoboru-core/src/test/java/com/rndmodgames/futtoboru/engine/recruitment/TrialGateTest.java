package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.data.recruitment.TrialMatch;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.messages.WeeklyPaper;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.ReserveFriendlies;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TS-02b: the trial match's gate from the 1889 season (none in 1888), booked in the club's books and shown in the
 * letter; a paper line per trialist naming him; and a booked trial evening is taken for every friendly, the player's
 * and the AI's.
 */
@Tag("slow")
class TrialGateTest extends BaseTest {

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static SaveGame newGame(long seed) {
        application.setSeed(seed);
        return NewGameFixture.newGame(application);
    }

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

    /** the trial match of the player's club in the August of {@code year}, held with four men and played */
    private static TrialMatch played(SaveGame g, int year, long seed) {
        LocalDate start = LocalDate.of(year, 8, 1);
        listMen(g, g.getCurrentClub(), 4);
        g.setGameDate(TrialMatches.offerDay(start).atTime(9, 0));
        TrialMatches.daily(g, g.getGameDate(), RandomSource.seeded(7L));
        TrialMatch t = TrialMatches.of(g, g.getCurrentClub().getId(), year);
        assertNotNull(t, "offered");
        assertTrue(TrialMatches.hold(g, t));
        g.setGameDate(t.getDate().toLocalDate().atTime(9, 0));
        TrialMatches.daily(g, g.getGameDate(), RandomSource.seeded(seed));
        assertTrue(t.isPlayed(), "played on its day");
        return t;
    }

    private static BigDecimal gateIncome(Club club) {
        BigDecimal sum = BigDecimal.ZERO;
        for (ClubExpenses e : club.getExpensesHistory()) {
            if (e != null && TrialMatches.TAG.equals(e.getTag())) {
                sum = sum.add(e.getOtherIncome());
            }
        }
        return sum;
    }

    private static Message reportLetter(SaveGame g) {
        Message found = null;
        for (Message m : g.getAllMessages()) {
            if (TrialMatches.MSG_REPORT.equals(m.getMessageType())) {
                found = m;
            }
        }
        return found;
    }

    @Test
    void noGateIn1888() {
        SaveGame g = newGame(1888L);
        Club mine = g.getCurrentClub();
        BigDecimal before = mine.getClubBalance();
        TrialMatch t = played(g, 1888, 11L);
        assertEquals(0, t.getCrowd());
        assertEquals(0, t.getGatePounds().signum());
        assertEquals(0, gateIncome(mine).signum());
        assertEquals(0, before.compareTo(mine.getClubBalance()), "the books did not move");
        assertFalse(reportLetter(g).getPlainTextMessage().contains("at the gate"), "no gate told");
    }

    @Test
    void aGateInAugust1889IsBookedAndShown() {
        SaveGame g = newGame(1889L);
        Club mine = g.getCurrentClub();
        BigDecimal before = mine.getClubBalance();
        TrialMatch t = played(g, 1889, 11L);
        assertTrue(t.getGatePounds().signum() > 0, "a gate is taken");
        assertTrue(t.getCrowd() > 0);
        assertTrue(t.getGatePounds().doubleValue() > 5 && t.getGatePounds().doubleValue() < 60,
                "about nineteen pounds at a typical club, got " + t.getGatePounds());
        BigDecimal books = BookMoney.toBooks(mine, t.getGatePounds());
        assertEquals(0, books.compareTo(gateIncome(mine)), "booked under its ledger tag, in the club's own money");
        assertEquals(0, before.add(books).compareTo(mine.getClubBalance()), "and onto the balance");
        String body = reportLetter(g).getPlainTextMessage();
        assertTrue(body.contains(String.valueOf(t.getCrowd())) || body.contains("crowd"), "the letter shows the crowd");
        assertTrue(body.contains(TrialMatches.gateText(mine, t)), "and the gate");
    }

    @Test
    void theSameSeedGivesTheSameGate() {
        BigDecimal[] gate = new BigDecimal[2];
        int[] crowd = new int[2];
        for (int i = 0; i < 2; i++) {
            SaveGame g = newGame(1889L);
            TrialMatch t = played(g, 1889, 11L);
            gate[i] = t.getGatePounds();
            crowd[i] = t.getCrowd();
        }
        assertEquals(0, gate[0].compareTo(gate[1]));
        assertEquals(crowd[0], crowd[1]);
    }

    @Test
    void thePaperNamesEveryTrialistOfTheClubAndOneMenOfEachAiClub() {
        SaveGame g = newGame(1889L);
        Club mine = g.getCurrentClub();
        Club ai = null;
        for (Club c : g.getAllClubs()) {
            if (c != mine && c.getPlayers() != null && c.getPlayers().size() >= 14) {
                ai = c;
                break;
            }
        }
        assertNotNull(ai);
        listMen(g, ai, 3);
        TrialMatch t = played(g, 1889, 11L);
        LocalDate day = t.getDate().toLocalDate();
        TrialMatch aiMatch = TrialMatches.of(g, ai.getId(), 1889);
        if (aiMatch == null) { // the AI's evening may be another Wednesday: play the days up to it
            for (LocalDate d = day.plusDays(1); aiMatch == null && d.isBefore(day.plusDays(30)); d = d.plusDays(1)) {
                TrialMatches.daily(g, d.atTime(9, 0), RandomSource.seeded(5L));
                aiMatch = TrialMatches.of(g, ai.getId(), 1889);
            }
        }
        assertNotNull(aiMatch);
        assertTrue(aiMatch.isPlayed());
        LocalDate monday = day.with(java.time.temporal.TemporalAdjusters.next(java.time.DayOfWeek.MONDAY));
        List<String> lines = WeeklyPaper.trialLines(g, monday, LanguageModLoader::getValue);
        assertEquals(4, lines.size() - (aiMatch.getDate().toLocalDate().isBefore(monday)
                && !aiMatch.getDate().toLocalDate().isBefore(monday.minusDays(7)) ? 1 : 0),
                "a line per trialist of ours");
        int named = 0;
        for (TrialMatch.Trialist e : t.getTrialists()) {
            assertNotNull(e.getName());
            for (String l : lines) {
                if (l.contains(e.getName())) {
                    named++;
                    break;
                }
            }
        }
        assertEquals(4, named, "each is named in the paper");
        for (String l : lines) {
            assertTrue(l.startsWith("At "), l);
            assertFalse(l.contains("{"), "no raw key or hole: " + l);
        }
        assertTrue(WeeklyPaper.trialLines(g, monday.plusDays(7), LanguageModLoader::getValue).isEmpty(),
                "the week after, nothing");
        Message paper = WeeklyPaper.build(g, monday, LanguageModLoader::getValue);
        assertNotNull(paper, "an August number is printed for the trials");
        assertTrue(paper.getPlainTextMessage().contains(t.getTrialists().get(0).getName()));
    }

    @Test
    void aBookedTrialEveningIsTakenForEveryFriendly() {
        SaveGame g = newGame(1889L);
        Club mine = g.getCurrentClub();
        Club ai = null;
        for (Club c : g.getAllClubs()) {
            if (c != mine && c.getPlayers() != null && c.getPlayers().size() >= 14) {
                ai = c;
                break;
            }
        }
        listMen(g, mine, 2);
        listMen(g, ai, 2);
        LocalDate start = LocalDate.of(1889, 8, 1);
        g.setGameDate(TrialMatches.offerDay(start).atTime(9, 0));
        TrialMatches.daily(g, g.getGameDate(), RandomSource.seeded(7L));
        TrialMatch offer = TrialMatches.of(g, mine.getId(), 1889);
        assertNotNull(offer);
        LocalDate myDay = offer.getDate().toLocalDate();
        assertTrue(mine.hasTrialMatchOn(myDay), "the offered evening is booked");
        assertTrue(FriendlyArranger.hasMatchOn(mine, myDay, null), "a first-team friendly is not put on it");
        LocalDate aiDay = TrialMatches.matchDay(ai, start);
        assertTrue(ai.hasTrialMatchOn(aiDay), "the AI books its evening ahead");
        assertTrue(FriendlyArranger.hasMatchOn(ai, aiDay, null), "nor the AI's");

        // a September evening (the playing season: reserve friendlies are allowed then)
        LocalDate sept = LocalDate.of(1889, 9, 4);
        LocalDate today = LocalDate.of(1889, 8, 29);
        for (Club c : List.of(mine, ai)) {
            c.setTrialMatchAt(sept.atTime(18, 0));
            assertEquals(ReserveFriendlies.Reason.BUSY, ReserveFriendlies.checkClub(g, c, sept, today, true),
                    c.getName() + ": no reserve friendly on the trial evening");
            assertFalse(ReserveFriendlies.freeDays(g, c, today).contains(sept));
            assertEquals(ReserveFriendlies.Reason.BUSY, ReserveFriendlies.arrange(g, c, null, 0, true, sept, today));
            assertTrue(FriendlyArranger.hasMatchOn(c, sept, null));
            c.setTrialMatchAt(null);
            assertFalse(FriendlyArranger.hasMatchOn(c, sept, null) && c.hasTrialMatchOn(sept));
        }
        // declined: the evening is free again
        offer.setState(TrialMatch.OFFERED);
        mine.setTrialMatchAt(offer.getDate());
        assertTrue(TrialMatches.decline(g, offer));
        assertFalse(mine.hasTrialMatchOn(myDay), "a declined offer frees the evening");
        assertNull(mine.getTrialMatchAt());
    }
}
