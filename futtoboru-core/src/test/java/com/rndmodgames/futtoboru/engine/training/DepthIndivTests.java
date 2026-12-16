package com.rndmodgames.futtoboru.engine.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.IndividualWork;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.TrainingGrid;
import com.rndmodgames.futtoboru.data.TrainingWeekReport;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;

/**
 * DEPTH-INDIV: individual training as a per-man focus. The narrow focuses shift his drift to their attributes; the
 * size follows his age and temper (and the trainer); an older man's own session strains him more; progress since the
 * work began is tracked in words and stars spread by the trainer; the weekly look writes "coming on" / "gone stale"
 * notes and the trainer's note reads them; the AI's weak-side rule picks the narrow focus; progress survives a save.
 */
@Tag("slow") // D111: 21 s, over the 2 s of a per-merge test
class DepthIndivTests extends BaseTest {

    private static final List<String> BALL = List.of("ball-practice", "ball-practice", "ball-practice",
            "ball-practice", "ball-practice", "rest");

    @AfterEach
    void clean() {
        TrainingTuning.reset();
        IndividualTraining.off = false;
    }

    private static TrainingRules rules() {
        return TrainingRules.of(DatabaseLoader.getInstance());
    }

    private SaveGame newGame() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        StaffRoles.ensure(game, game.getGameDate(), application.random());
        return game;
    }

    private static LocalDate freeMonday(SaveGame game, Club club) {
        LocalDate d = game.getGameDate().toLocalDate().with(java.time.temporal.TemporalAdjusters.next(DayOfWeek.MONDAY));
        while (true) {
            boolean free = true;
            for (int i = 0; i < 8; i++) {
                free &= !Training.hasMatchOn(club, d.plusDays(i));
            }
            if (free) {
                return d;
            }
            d = d.plusWeeks(1);
        }
    }

    private static List<Player> fitMen(Club club) {
        List<Player> out = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            if (p != null && p.getId() != null && Availability.isAvailable(p) && p.getPosition() != Position.GOALKEEPER) {
                out.add(p);
            }
        }
        return out;
    }

    private static void bornIn(Player p, int year) {
        p.getPerson().setBirthDate(LocalDateTime.of(year, 6, 1, 0, 0));
    }

    @Test
    void aNarrowFocusShiftsHisDriftToItsAttributes() {
        SaveGame game = newGame();
        Club mine = game.getCurrentClub();
        TrainingRules rules = rules();
        LocalDate monday = freeMonday(game, mine);
        TrainingGrids.setGrid(mine, TrainingGrid.single(List.of("walking", "walking", "walking", "walking", "walking",
                "rest"), "normal"), true, monday.atStartOfDay());
        Player man = fitMen(mine).get(0);
        LocalDate tue = monday.plusDays(1);
        TrainingDrift team = Training.driftFor(game, mine, man, tue, rules);
        String[][] cases = { { IndividualTraining.EXTRA_DRIBBLING, "dribbling" },
                { IndividualTraining.EXTRA_KICKING, "kicking" }, { IndividualTraining.HEADING_CHARGING, "heading" } };
        for (String[] c : cases) {
            assertEquals(IndividualTraining.Outcome.SET, IndividualTraining.set(mine, man, c[0], 0, monday.atStartOfDay()));
            TrainingDrift own = Training.driftFor(game, mine, man, tue, rules);
            assertTrue(own.technical().contains(c[1]), c[0] + " trains " + c[1] + ": " + own.technical());
            assertEquals(IndividualTraining.kind(c[0]).attributes(), own.technical());
            assertTrue(own.share() > team.share(), c[0] + ": more of his days trained");
        }
    }

    @Test
    void theYoungAndTheSteadyTakeMoreFromIt() {
        SaveGame game = newGame();
        Club mine = game.getCurrentClub();
        LocalDate day = game.getGameDate().toLocalDate();
        Player man = fitMen(mine).get(0);
        man.setTemperament(50.0);
        bornIn(man, day.getYear() - 19);
        double young = IndividualTraining.manGain(man, day);
        bornIn(man, day.getYear() - 27);
        double prime = IndividualTraining.manGain(man, day);
        bornIn(man, day.getYear() - 35);
        double old = IndividualTraining.manGain(man, day);
        assertTrue(young > prime && prime > old, young + " > " + prime + " > " + old);
        assertEquals(1.0, prime, 1e-9, "a man of 27 and average temper: as the trainer gives it");
        bornIn(man, day.getYear() - 27);
        man.setTemperament(10.0);
        double steady = IndividualTraining.manGain(man, day);
        man.setTemperament(90.0);
        double hot = IndividualTraining.manGain(man, day);
        assertTrue(steady > prime && hot < prime, "a hot head sticks less at lone work: " + steady + " v " + hot);
        // the cost: an old man's own session strains him more
        bornIn(man, day.getYear() - 35);
        double oldStrain = IndividualTraining.ageStrain(man, day);
        bornIn(man, day.getYear() - 24);
        assertTrue(oldStrain > IndividualTraining.ageStrain(man, day), "older legs pay more");
    }

    @Test
    void theGainFollowsHisAgeThroughTheDayLoopAndTheForecast() {
        SaveGame game = newGame();
        Club mine = game.getCurrentClub();
        TrainingRules rules = rules();
        LocalDate monday = freeMonday(game, mine);
        TrainingGrids.setGrid(mine, TrainingGrid.single(BALL, "normal"), true, monday.atStartOfDay());
        Player man = fitMen(mine).get(0);
        man.setTemperament(50.0);
        IndividualTraining.set(mine, man, IndividualTraining.EXTRA_SPRINTS, 0, monday.atStartOfDay());
        bornIn(man, monday.getYear() - 19);
        double youngShare = Training.driftFor(game, mine, man, monday.plusDays(1), rules).share();
        double youngFocus = IndividualTraining.forecast(game, mine, man, monday, rules).focus();
        bornIn(man, monday.getYear() - 35);
        double oldShare = Training.driftFor(game, mine, man, monday.plusDays(1), rules).share();
        double oldFocus = IndividualTraining.forecast(game, mine, man, monday, rules).focus();
        assertTrue(youngShare > oldShare, youngShare + " v " + oldShare);
        assertTrue(youngFocus > oldFocus, youngFocus + " v " + oldFocus);
    }

    @Test
    void theWeeklyLookNotesProgressAndStalenessAndTheNoteReadsThem() {
        SaveGame game = newGame();
        Club mine = game.getCurrentClub();
        LocalDate monday = freeMonday(game, mine);
        Player man = fitMen(mine).get(0);
        man.setDribbling(8f);
        man.setOneTwos(8f);
        IndividualTraining.set(mine, man, IndividualTraining.EXTRA_DRIBBLING, 0, monday.atStartOfDay());
        IndividualWork w = IndividualTraining.workOf(mine, man);
        assertEquals(16f, w.getBase(), 1e-6, "his start is kept");
        assertEquals(1, IndividualTraining.progressBand(man, w), "nothing to show yet");

        TrainingWeekReport r1 = new TrainingWeekReport(monday.atStartOfDay(), "normal");
        man.setDribbling(9f);
        IndividualTraining.weeklyLook(mine, r1);
        assertEquals(List.of(man.getId() + "|" + IndividualTraining.EXTRA_DRIBBLING + "|up"), r1.getNotes());
        String line = Training.notesLine(mine, r1);
        assertNotNull(line);
        assertTrue(line.contains(Training.nameOf(man)), line);
        assertTrue(line.startsWith(com.rndmodgames.localization.LanguageModLoader.format("training_notes_line", "")
                .replace(".", "").trim()), line);

        for (int week = 1; week < IndividualTraining.STALE_WEEKS; week++) {
            TrainingWeekReport r = new TrainingWeekReport(monday.plusWeeks(week).atStartOfDay(), "normal");
            IndividualTraining.weeklyLook(mine, r);
            assertTrue(r.getNotes().isEmpty(), "quiet weeks say nothing yet");
        }
        TrainingWeekReport stale = new TrainingWeekReport(monday.plusWeeks(3).atStartOfDay(), "normal");
        IndividualTraining.weeklyLook(mine, stale);
        assertEquals(List.of(man.getId() + "|" + IndividualTraining.EXTRA_DRIBBLING + "|stale"), stale.getNotes());

        man.setDribbling(12f);
        man.setOneTwos(10f);
        assertEquals(6.0, IndividualTraining.progress(man, w), 1e-6);
        assertEquals(5, IndividualTraining.progressBand(man, w), "a different man");
        // the stars: the observer's doubt follows the trainer; without one he is less sure
        assertEquals(0.0, IndividualTraining.progressSpread(Training.SKILL_MIN + Training.SKILL_SPAN), 1e-9);
        assertTrue(IndividualTraining.progressSpread(-1) > IndividualTraining.progressSpread(Training.SKILL_MIN));
        PerceptionStars.Rating none = PerceptionStars.around(3.0,
                IndividualTraining.PROGRESS_CUTS, IndividualTraining.progressSpread(-1));
        assertTrue(!none.exact(), "no trainer: a range of stars");
        assertTrue(IndividualTraining.progressStars(game, mine, man, w).seen());

        // the same work again keeps his start; a new kind starts afresh
        IndividualTraining.set(mine, man, IndividualTraining.EXTRA_DRIBBLING, 2, monday.atStartOfDay());
        assertEquals(16f, IndividualTraining.workOf(mine, man).getBase(), 1e-6);
        IndividualTraining.set(mine, man, IndividualTraining.REST, 1, monday.atStartOfDay());
        assertNull(IndividualTraining.workOf(mine, man).getBase(), "rest has nothing to gain");
    }

    @Test
    void theWeekRollWritesNotesOnTheReport() {
        SaveGame game = newGame();
        Club mine = game.getCurrentClub();
        LocalDate monday = freeMonday(game, mine);
        Player man = fitMen(mine).get(0);
        IndividualTraining.set(mine, man, IndividualTraining.EXTRA_KICKING, 0, monday.atStartOfDay());
        TrainingContext ctx = new TrainingContext(game, DatabaseLoader.getInstance(), application.random(), null);
        game.setGameDate(monday.atTime(4, 0));
        Training.daily(ctx, game.getGameDate());
        man.setKicking(man.getKicking() + 2f);
        game.setGameDate(monday.plusWeeks(1).atTime(4, 0));
        Training.daily(ctx, game.getGameDate());
        List<TrainingWeekReport> reports = Training.of(mine).getReports();
        TrainingWeekReport closed = reports.get(reports.size() - 1);
        assertTrue(closed.getNotes().contains(man.getId() + "|" + IndividualTraining.EXTRA_KICKING + "|up"),
                "the closed week notes his kicking: " + closed.getNotes());
        String note = Training.trainerNote(game, mine, closed, null, rules());
        assertTrue(note.contains(Training.notesLine(mine, closed)), note);
        // survives a save
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(game, "Indiv", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertEquals(List.of(), loaded.getProblems());
        Club back = loaded.getGame().getClubById(mine.getId());
        IndividualWork w = back.getTraining().workOf(man.getId());
        assertNotNull(w.getBase());
        assertNotNull(w.getLast());
        TrainingWeekReport backClosed = back.getTraining().getReports().get(back.getTraining().getReports().size() - 1);
        assertEquals(closed.getNotes(), backClosed.getNotes());
    }

    @Test
    void aHardClubWorksAClumsyRegularOnHisWeakerFoot() {
        SaveGame game = newGame();
        TrainingRules rules = rules();
        Club hard = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != game.getCurrentClub() && c.getPlayers() != null && c.getPlayers().size() > 12 && hard == null) {
                hard = c;
            }
        }
        assertNotNull(hard);
        Training.of(hard).setProfile(TrainingProfiles.HARD, null);
        List<Player> hm = fitMen(hard);
        for (Player p : hm) {
            Training.setCondition(p, 90);
            Fatigue.set(p, 10);
            p.setSpeed(10f);
            p.setAcceleration(10f);
            p.setPassing(10f);
            p.setDribbling(10f);
            p.setKicking(10f);
        }
        TeamSheet sheet = new TeamSheet();
        sheet.setPlayerId(5, hm.get(2).getId());
        sheet.setPlayerId(6, hm.get(3).getId());
        hard.setTeamSheet(sheet);
        hm.get(2).setDribbling(3f); // fast, clumsy on the dribble
        hm.get(2).setPassing(5f);
        hm.get(2).setKicking(6f);
        hm.get(3).setKicking(3f); // fast, a poor kick
        hm.get(3).setPassing(5f);
        hm.get(3).setDribbling(6f);
        LocalDate monday = freeMonday(game, hard);
        IndividualTraining.aiPick(game, hard, monday, rules);
        assertEquals(IndividualTraining.EXTRA_DRIBBLING, IndividualTraining.workOf(hard, hm.get(2)).getKind());
        assertEquals(IndividualTraining.EXTRA_KICKING, IndividualTraining.workOf(hard, hm.get(3)).getKind());
    }

    @Test
    void theWordsAreInEveryBundle() throws Exception {
        for (String k : new String[] { "training_ind_progress", "training_notes_line", "training_notes_up",
                "training_notes_stale" }) {
            LanguageBundleKeysTest.assertKeyInAllBundles(k);
        }
        for (int b = 1; b <= 5; b++) {
            LanguageBundleKeysTest.assertKeyInAllBundles("training_ind_progress_" + b);
        }
        for (IndividualTraining.Kind k : IndividualTraining.kinds()) {
            if (!k.attributes().isEmpty()) {
                LanguageBundleKeysTest.assertKeyInAllBundles("training_notes_at_" + IndividualTraining.keyOf(k.id()));
            }
        }
    }
}
