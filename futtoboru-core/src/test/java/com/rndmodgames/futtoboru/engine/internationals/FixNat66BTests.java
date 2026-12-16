package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/** FIX-NAT66B: knock-out wording, round-robin champions, one fixture set for the Home Championship, the gate share. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class FixNat66BTests extends BaseTest {

    private static GameData DATA = GameData.loadDefault();
    private static final String HC = "british-home-championship";

    private static TournamentState.Match aet(boolean lots, boolean replay) {
        return new TournamentState.Match("f", "england", "germany", 1, 1, 2, 2, true, replay, lots, "england", "instant");
    }

    @Test
    void aKnockOutReportTellsExtraTimeReplayAndLots() {
        assertEquals("", NationalMatchDay.howDecided(new TournamentState.Match("f", "a", "b", 2, 1, 2, 1, false, false,
                false, "a", "instant")));
        String et = NationalMatchDay.howDecided(aet(false, false));
        assertTrue(et.contains("extra time") && et.contains("2-2"), et);
        assertTrue(NationalMatchDay.howDecided(aet(false, true)).contains("replay"));
        assertTrue(NationalMatchDay.howDecided(aet(true, false)).contains("lots"));
    }

    private static Tournament.Result edition(int[][] scores) {
        TournamentState state = new TournamentState(HC, false);
        List<Tournament.Fixture> fixtures = Tournament.fixtures(DATA, HC);
        for (int i = 0; i < scores.length; i++) {
            Tournament.Fixture f = fixtures.get(i);
            int h = scores[i][0];
            int a = scores[i][1];
            state.getPlayed().add(new TournamentState.Match(f.id(), f.home(), f.away(), h, a, h, a, false, false, false,
                    h > a ? f.home() : a > h ? f.away() : null, "strength"));
        }
        return Tournament.fromState(DATA, HC, state, 1L);
    }

    @Test
    void aFinishedRoundRobinHasItsChampionsAndASharedTitleHasNone() {
        Tournament.Result sole = edition(new int[][] { { 1, 0 }, { 0, 2 }, { 2, 1 }, { 4, 1 }, { 1, 4 }, { 3, 4 } });
        assertEquals("england", sole.winner());
        assertTrue(sole.runnerUp() != null);
        Tournament.Result part = edition(new int[][] { { 1, 0 }, { 0, 2 }, { 2, 1 } });
        assertNull(part.winner(), "no title before the last match");
        Tournament.Result shared = edition(new int[][] { { 1, 0 }, { 0, 3 }, { 0, 0 }, { 0, 0 }, { 0, 0 }, { 0, 0 } });
        assertNull(shared.winner(), "the data's rules share this title");
    }

    @Test
    void theHomeChampionshipIsOneFixtureSetWithTheCallUpsAndTheWindows() {
        List<CallUps.Fixture> all = CallUps.from(DATA);
        CallUps.Fixture f = all.stream().filter(x -> "hc-1965-11-10-england-v-northern-ireland".equals(x.id()))
                .findFirst().orElse(null);
        assertTrue(f != null, "the tournament file's fixture is a call-up fixture");
        assertEquals(HC, f.competition());
        assertEquals("home-championship", AwayWindows.of(DATA).kindOf(f));
        assertTrue(CallUps.competitionName(f) != null && !CallUps.competitionName(f).equals(HC), CallUps.competitionName(f));
    }

    @Test
    void theWorldCupManagerGetsASquadLetter() {
        Tournament.Result cup = Tournament.play(DATA, "world-cup-1966", 1966L);
        Message m = TournamentCallUps.squadLetter(new SaveGame(), cup, "england", List.of(), List.of(), CallUps::countryName);
        assertEquals(NationalJob.MSG_SQUAD, m.getMessageType());
        assertTrue(m.getTitle().startsWith("Squad named"), m.getTitle());
    }

    @Test
    void aHomeInternationalBooksTheGateShareAsIncome() {
        SaveGame game = new SaveGame();
        game.setSeed(5L);
        LocalDate day = LocalDate.of(1965, 11, 10);
        CallUps.Fixture f = new CallUps.Fixture("t-1", day, "england", "ireland", "Wembley Stadium", HC);
        double before = NationalBudget.position(game, "england", day).spent();
        InternationalPlay.matchGate(game, null, f, "england");
        assertTrue(NationalBudget.ledger(game, "england", 1965).stream().anyMatch(e -> NationalBudget.GATE.equals(e.kind())),
                "a gate row is in the ledger");
        assertEquals(before, NationalBudget.position(game, "england", day).spent(), 0.0001, "income is not spending");
    }

    @Test
    void theSameTwoSidesMeetingAgainGetTitlesTheInboxKeepsApart() {
        String a = NationalMatchDay.dated("Paper: England v West Germany", LocalDate.of(1966, 2, 23));
        String b = NationalMatchDay.dated("Paper: England v West Germany", LocalDate.of(1966, 7, 30));
        assertTrue(!a.equals(b), a + " / " + b);
    }

    @Test
    void theSquadLetterNamesTheFirstManWithoutALeakedLinkMark() {
        com.rndmodgames.futtoboru.data.Person person = new com.rndmodgames.futtoboru.data.Person();
        person.setName("Ian");
        person.setLastname("St John");
        com.rndmodgames.futtoboru.data.Player man = new com.rndmodgames.futtoboru.data.Player();
        man.setId(861570L);
        man.setPerson(person);
        com.rndmodgames.futtoboru.data.Club club = new com.rndmodgames.futtoboru.data.Club();
        club.setId(7L);
        club.setName("Liverpool");
        CallUps.Fixture f = new CallUps.Fixture("t-2", LocalDate.of(1966, 4, 2), "scotland", "england", "Hampden Park", HC);
        Message m = CallUps.squadLetter(f, "scotland", List.of(new CallUps.Pick(man, club, f, "scotland")), CallUps::countryName);
        assertTrue(m.getPlainTextMessage().contains("\nIan St John (Liverpool)"), m.getPlainTextMessage());
        assertTrue(!m.getPlainTextMessage().contains("P:861570"), m.getPlainTextMessage());
    }
}
