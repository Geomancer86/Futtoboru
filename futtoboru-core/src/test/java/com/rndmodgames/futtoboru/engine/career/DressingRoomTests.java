package com.rndmodgames.futtoboru.engine.career;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.discipline.DisciplineCases.Answer;
import com.rndmodgames.futtoboru.engine.jobs.FameLog;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.tactics.CaptainsBooks;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * CAREER-08: his men's view of the secretary: each source moves it the right way and says why, each reader, the AI
 * secretary through the same functions, no dice, and an older save (no field) loads at neutral.
 */
@Tag("slow") // D111: 56 s, over the 2 s of a per-merge test
class DressingRoomTests extends BaseTest {

    private static final LocalDateTime MONDAY = LocalDateTime.of(1888, 10, 1, 4, 0);
    private static final LocalDate DAY = MONDAY.toLocalDate();

    private SaveGame game;
    private Club club;
    private Person sec;
    private List<Player> eleven;
    private Player benched;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        club = game.getCurrentClub();
        sec = StaffRoles.topPostOf(game, club);
        assertNotNull(sec);
        sec.setDressingRoom(null);
        sec.getDressingRoomWhy().clear();
        eleven = new ArrayList<>(club.getPlayers().subList(0, 11));
        benched = club.getPlayers().get(11);
        for (Player p : club.getPlayers()) {
            p.setSpirits(null);
            p.setTemperament(50.0);
            p.setInjury(null);
        }
    }

    private Match played(LocalDateTime day, int mine, int theirs, Player in, Player out) {
        Match m = new Match();
        m.setHomeClubId(club.getId());
        m.setAwayClubId(-1L);
        m.setMatchDateTime(day);
        m.setIsPlayed(true);
        m.setHomeGoals(mine);
        m.setAwayGoals(theirs);
        TeamSheet sheet = new TeamSheet();
        int slot = 0;
        for (Player p : eleven) {
            sheet.setPlayerId(slot++, p == out ? in.getId() : p.getId());
        }
        m.setHomeSheet(sheet);
        club.getPlayedMatches().add(m);
        return m;
    }

    private void season(int matches) {
        for (int i = 0; i < matches; i++) {
            played(MONDAY.minusDays(60 - i * 3), 1, 1, benched, null);
        }
    }

    private Map<String, Double> week() {
        return DressingRoom.weekOf(club, MONDAY, TrainingRules.of(DatabaseLoader.getInstance()));
    }

    // ----------------------------------------------------------------------------------------------- the sources

    @Test
    void aPromiseKeptRaisesAndBrokenLowersAndEachSaysWhy() {
        DressingRoom.promise(sec, true, DAY);
        assertTrue(DressingRoom.of(sec) > 0);
        double up = DressingRoom.of(sec);
        DressingRoom.promise(sec, false, DAY);
        assertTrue(DressingRoom.of(sec) < up, "breaking his word costs more than keeping it earned");
        List<DressingRoom.Entry> why = DressingRoom.entries(sec);
        assertEquals(DressingRoom.PROMISE_BROKEN, why.get(0).source(), "newest first");
        assertEquals(DressingRoom.PROMISE_KEPT, why.get(1).source());
        assertEquals(1888, why.get(0).year());
    }

    @Test
    void theRetainedListMovesItByFairDealing() {
        DressingRoom.retained(sec, true, true, true, false, DAY);
        double fair = DressingRoom.of(sec);
        assertTrue(fair > 0, "re-engaged on fair terms");
        DressingRoom.retained(sec, true, false, false, false, DAY);
        assertTrue(DressingRoom.of(sec) < fair, "a low offer turned down");
        double before = DressingRoom.of(sec);
        DressingRoom.retained(sec, false, false, false, true, DAY);
        assertTrue(DressingRoom.of(sec) < before, "a regular let go");
        double after = DressingRoom.of(sec);
        DressingRoom.retained(sec, false, false, false, false, DAY);
        DressingRoom.retained(sec, true, true, false, false, DAY);
        assertEquals(after, DressingRoom.of(sec), 1e-12, "a seldom-used man let go, or fair terms refused: nothing");
    }

    @Test
    void disciplineIsFairHarshOrLax() {
        DressingRoom.discipline(sec, Answer.FINE, false, DAY);
        assertTrue(DressingRoom.of(sec) > 0, "a fine is fair");
        double fair = DressingRoom.of(sec);
        DressingRoom.discipline(sec, Answer.LEAVE_OUT, false, DAY);
        assertTrue(DressingRoom.of(sec) < fair, "leaving a man out for a first offence is harsh");
        assertEquals(DressingRoom.DISCIPLINE_HARSH, DressingRoom.entries(sec).get(0).source());
        double harsh = DressingRoom.of(sec);
        DressingRoom.discipline(sec, Answer.ACCEPT, false, DAY);
        assertEquals(harsh, DressingRoom.of(sec), 1e-12, "a first offence let go moves nothing");
        DressingRoom.discipline(sec, Answer.ACCEPT, true, DAY);
        assertTrue(DressingRoom.of(sec) < harsh, "letting a repeat offender off is lax");
        DressingRoom.discipline(sec, Answer.LEAVE_OUT, true, DAY);
        assertEquals(DressingRoom.DISCIPLINE_FAIR, DressingRoom.entries(sec).get(0).source(), "a repeat left out is fair");
    }

    @Test
    void resultsMoveTheWeek() {
        played(MONDAY.minusDays(2), 3, 0, benched, null);
        assertTrue(week().get(DressingRoom.RESULTS) > 0, "a win");
        club.getPlayedMatches().clear();
        played(MONDAY.minusDays(2), 0, 3, benched, null);
        assertTrue(week().get(DressingRoom.RESULTS) < 0, "a defeat");
        club.getPlayedMatches().clear();
        played(MONDAY.minusDays(2), 1, 1, benched, null);
        assertEquals(0, week().get(DressingRoom.RESULTS), 1e-12, "a draw");
    }

    @Test
    void selectionDroppingARegularAndNeverPickingAManCostsIt() {
        season(6); // six matches of the eleven
        played(MONDAY.minusDays(2), 1, 1, benched, eleven.get(0)); // a regular dropped for the bench man
        Map<String, Double> w = week();
        assertTrue(w.get(DressingRoom.DROPPED_REGULAR) < 0, "a regular dropped: " + w);
        assertTrue(w.get(DressingRoom.NEVER_PICKED) <= 0);
        club.getPlayedMatches().clear();
        assertEquals(0, week().get(DressingRoom.DROPPED_REGULAR), 1e-12, "nothing dropped: nothing");
    }

    @Test
    void aHardWeekCostsAndAnEasyWeekGives() {
        TrainingRules rules = TrainingRules.of(DatabaseLoader.getInstance());
        List<String> days = Training.planDays(club, 1888, rules);
        Training.setPlan(club, days, "hard");
        assertTrue(week().get(DressingRoom.TRAINING_HARD) < 0);
        Training.setPlan(club, days, "light");
        assertTrue(week().get(DressingRoom.TRAINING_LIGHT) > 0);
        Training.setPlan(club, days, "normal");
        assertFalse(week().containsKey(DressingRoom.TRAINING_HARD) || week().containsKey(DressingRoom.TRAINING_LIGHT));
    }

    @Test
    void theWeeklyPassMovesItWritesAWhyLineAndDriftsBackToNeutral() {
        played(MONDAY.minusDays(2), 3, 0, benched, null);
        Spirits.weekly(game, MONDAY); // the day loop's own call
        assertTrue(DressingRoom.of(sec) > 0);
        assertEquals(DressingRoom.RESULTS, DressingRoom.entries(sec).get(0).source());
        sec.setDressingRoom(80.0);
        club.getPlayedMatches().clear();
        DressingRoom.weekly(sec, club, MONDAY.plusDays(7), TrainingRules.of(DatabaseLoader.getInstance()));
        assertTrue(DressingRoom.of(sec) < 80, "a quiet week lets it settle");
        sec.setDressingRoom(99.9);
        for (int i = 0; i < 20; i++) {
            DressingRoom.promise(sec, true, DAY);
        }
        assertEquals(DressingRoom.MAX, DressingRoom.of(sec), 1e-9, "kept within +100");
        long kept = DressingRoom.entries(sec).stream().filter(e -> e.source().equals(DressingRoom.PROMISE_KEPT)).count();
        assertEquals(1, kept, "the same cause in a year is one line");
    }

    // ------------------------------------------------------------------------------------------------ the readers

    @Test
    void theReadersAreSmallNeutralAtZeroAndRightWayUp() {
        assertEquals(0, DressingRoom.contractTerm(sec), 1e-12);
        assertEquals(1, DressingRoom.lossFactor(sec), 1e-12);
        assertEquals(0, DressingRoom.adherenceShift(sec), 1e-12);
        assertEquals(0, DressingRoom.contractTerm(null), 1e-12);
        sec.setDressingRoom(100.0);
        assertEquals(DressingRoom.CONTRACT_WEIGHT, DressingRoom.contractTerm(sec), 1e-12);
        assertTrue(DressingRoom.lossFactor(sec) < 1);
        assertTrue(DressingRoom.adherenceShift(sec) > 0);
        sec.setDressingRoom(-100.0);
        assertTrue(DressingRoom.contractTerm(sec) < 0);
        assertTrue(DressingRoom.lossFactor(sec) > 1);
        assertTrue(DressingRoom.adherenceShift(sec) < 0);
    }

    @Test
    void contractWillingnessFollowsHisMenButIsNeverTheReasonGiven() {
        ContractTerms.Odds base = new ContractTerms.Odds(0.6, Map.of("wage", -0.1), null);
        assertEquals(base, ContractTerms.withRoom(base, sec), "neutral: the odds come back as they were");
        sec.setDressingRoom(100.0);
        ContractTerms.Odds loved = ContractTerms.withRoom(base, sec);
        assertEquals(0.6 + DressingRoom.CONTRACT_WEIGHT, loved.chance(), 1e-12);
        sec.setDressingRoom(-100.0);
        ContractTerms.Odds hated = ContractTerms.withRoom(base, sec);
        assertTrue(hated.chance() < base.chance());
        assertEquals("wage", hated.cause(), "his men's view is never the named cause");
    }

    @Test
    void aDefeatFallsLessOnMenWhoTrustHim() {
        Player man = eleven.get(0);
        man.setSpirits(50.0);
        played(MONDAY.minusDays(2), 0, 3, benched, null);
        Spirits.weekly(game, MONDAY);
        double neutral = 50 - Spirits.of(man);
        man.setSpirits(50.0);
        sec.setDressingRoom(100.0);
        Spirits.weekly(game, MONDAY);
        double trusted = 50 - Spirits.of(man);
        sec.setDressingRoom(-100.0);
        man.setSpirits(50.0);
        Spirits.weekly(game, MONDAY);
        double resented = 50 - Spirits.of(man);
        assertTrue(trusted < neutral && neutral < resented, trusted + " < " + neutral + " < " + resented);
    }

    @Test
    void theCaptainCarriesTheBookMoreFaithfullyForAManHisMenTrust() {
        Player captain = eleven.get(0);
        double neutral = CaptainsBooks.adherence(captain, 0);
        assertEquals(CaptainsBooks.adherence(captain), neutral, 1e-12);
        assertTrue(CaptainsBooks.adherence(captain, 0.05) >= neutral);
        assertTrue(CaptainsBooks.adherence(captain, -0.05) <= neutral);
        assertTrue(CaptainsBooks.adherence(captain, 0.05) + CaptainsBooks.adherence(captain, -0.05) >= 0);
    }

    // ---------------------------------------------------------------------------- AI parity, determinism, saves

    @Test
    void anAiSecretaryGetsTheSameSourcesAndTheSameWeeklyPass() {
        Person ai = new Person();
        ai.setName("Harry");
        ai.setLastname("Jones");
        played(MONDAY.minusDays(2), 3, 0, benched, null);
        DressingRoom.weekly(ai, club, MONDAY, TrainingRules.of(DatabaseLoader.getInstance()));
        assertTrue(DressingRoom.of(ai) > 0, "aggregate weekly pass: the same function");
        DressingRoom.promise(ai, false, DAY);
        DressingRoom.discipline(ai, Answer.RELEASE, false, DAY);
        DressingRoom.retained(ai, false, false, false, true, DAY);
        assertEquals(DressingRoom.RETAINED_REGULAR, DressingRoom.entries(ai).get(0).source());
        // and the club's other secretary, whoever holds the post, is read by the day loop's own lookup
        for (Club other : com.rndmodgames.futtoboru.engine.contracts.ContractManager.uniqueClubs(game)) {
            Person s = other == club ? null : StaffRoles.topPostOf(game, other);
            if (s != null) {
                assertEquals(0, DressingRoom.of(s), 1e-12);
                break;
            }
        }
    }

    @Test
    void noDiceTheSameWeekGivesTheSameNumbers() {
        season(6);
        played(MONDAY.minusDays(2), 2, 1, benched, eleven.get(1));
        Person a = new Person();
        Person b = new Person();
        TrainingRules rules = TrainingRules.of(DatabaseLoader.getInstance());
        DressingRoom.weekly(a, club, MONDAY, rules);
        DressingRoom.weekly(b, club, MONDAY, rules);
        assertEquals(a.getDressingRoom(), b.getDressingRoom(), 0);
        assertEquals(a.getDressingRoomWhy(), b.getDressingRoomWhy());
    }

    @Test
    void anOldSaveWithNoDressingRoomLoadsAtNeutralAndANewOneKeepsIt() {
        String old = SaveCodec.encode(game, "CAREER-08", LocalDateTime.of(2000, 1, 1, 0, 0));
        assertFalse(java.util.regex.Pattern.compile("dressingRoom[^W]").matcher(old).find(), "a neutral man writes no value");
        LoadResult loaded = SaveCodec.decode(old);
        assertTrue(loaded.isLoaded(), loaded.toString());
        Person owner = loaded.getGame().getOwner();
        assertEquals(0, owner.getDressingRoom(), 0);
        assertTrue(owner.getDressingRoomWhy().isEmpty());
        assertTrue(owner.getSpells().isEmpty());

        DressingRoom.promise(game.getOwner(), true, DAY);
        Spells.observe(club, game.getOwner(), DAY);
        String now = SaveCodec.encode(game, "CAREER-08", LocalDateTime.of(2000, 1, 1, 0, 0));
        Person back = SaveCodec.decode(now).getGame().getOwner();
        assertEquals(game.getOwner().getDressingRoom(), back.getDressingRoom(), 1e-12);
        assertEquals(game.getOwner().getDressingRoomWhy(), back.getDressingRoomWhy());
        assertEquals(game.getOwner().getSpells(), back.getSpells());
    }

    // -------------------------------------------------------------------------------------------------- spells

    @Test
    void spellsOpenCloseAndCountHonoursForAnySecretary() {
        Person man = new Person();
        Club other = com.rndmodgames.futtoboru.engine.contracts.ContractManager.uniqueClubs(game).stream().filter(c -> c != club).findFirst().orElseThrow();
        Spells.observe(club, man, LocalDate.of(1888, 10, 1));
        Spells.observe(club, man, LocalDate.of(1888, 10, 8));
        assertEquals(1, man.getSpells().size(), "the same club twice: one spell");
        FameLog.add(man, 1889, 5, List.of(FameLog.TITLE));
        Spells.observe(other, man, LocalDate.of(1891, 9, 1));
        assertEquals(2, man.getSpells().size());
        List<Spells.Spell> rows = Spells.rows(man, other.getId());
        assertEquals(other.getId(), rows.get(0).clubId(), "newest first");
        assertTrue(rows.get(0).running());
        assertEquals(1888, rows.get(1).from());
        assertEquals(1891, rows.get(1).to());
        assertEquals(1, rows.get(1).honours());
        assertEquals(Spells.LEFT, rows.get(1).end());
        FameLog.add(man, 1892, -6, List.of(FameLog.DISMISSED));
        assertEquals(Spells.DISMISSED, Spells.rows(man, other.getId()).get(0).end());
        assertEquals(1892, Spells.rows(man, other.getId()).get(0).to());
        Person idle = new Person();
        Spells.observe(club, idle, LocalDate.of(1888, 10, 1));
        assertTrue(Spells.rows(idle, club.getId()).get(0).running());
        assertEquals(Spells.LEFT, Spells.rows(idle, null).get(0).end(), "out of a post: reads as left");
    }
}
