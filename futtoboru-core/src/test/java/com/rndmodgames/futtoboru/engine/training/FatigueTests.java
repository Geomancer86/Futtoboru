package com.rndmodgames.futtoboru.engine.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubTraining;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.SpecialTrainingWeek;
import com.rndmodgames.futtoboru.data.TrainingWeekReport;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.injuries.MatchInjuries;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.team.MatchFitness;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TR-3a: the hidden fatigue. It builds with hard days, runs and matches (more for an older man and after a week
 * away) and drains with rest; high fatigue costs a little on Saturday and lifts the knock chance a little, an idle
 * man is rusty (the trade-off, within small bounds); frost cancels ball work and softens runs, a heavy ground makes
 * running harder; the trainer's note says it in words; AI clubs rest worn men; it all saves. A new 1888-89 game, seed
 * 1888, Preston.
 */
@Tag("slow")
class FatigueTests extends BaseTest {

    private static final List<String> SPRINTS = Collections.nCopies(ClubTraining.DAYS, "sprints");
    private static final List<String> BALL = Collections.nCopies(ClubTraining.DAYS, "ball-practice");
    private static final List<String> RESTS = Collections.nCopies(ClubTraining.DAYS, "rest");

    private SaveGame game;
    private Club preston;
    private RandomSource root;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        preston = game.getCurrentClub();
        root = application.random();
        StaffRoles.ensure(game, game.getGameDate(), root);
    }

    private static TrainingRules rules() {
        return TrainingRules.of(DatabaseLoader.getInstance());
    }

    private void daily(LocalDate day) {
        game.setGameDate(day.atStartOfDay());
        Training.daily(new TrainingContext(game, DatabaseLoader.getInstance(), root, null), day.atStartOfDay());
    }

    private void setAll(Club club, double fatigue) {
        for (Player p : club.getPlayers()) {
            p.setFatigue(fatigue);
            p.setInjury(null);
        }
    }

    private double mean() {
        return Fatigue.mean(preston);
    }

    /** a Tuesday to Friday with no match of Preston's, on which {@code want} is the training ground, or null */
    private LocalDate dayWith(Fatigue.Ground want, LocalDate from, int span) {
        for (int i = 0; i < span; i++) {
            LocalDate d = from.plusDays(i);
            DayOfWeek w = d.getDayOfWeek();
            if (w.getValue() >= DayOfWeek.TUESDAY.getValue() && w.getValue() <= DayOfWeek.FRIDAY.getValue()
                    && !Training.hasMatchOn(preston, d) && Fatigue.groundOn(root, preston, d) == want) {
                return d;
            }
        }
        return null;
    }

    private double fatigueAfterOneDay(LocalDate day, List<String> plan, String intensity) {
        Training.setPlan(preston, plan, intensity);
        setAll(preston, 50);
        daily(day);
        return mean();
    }

    // ----------------------------------------------------------------------------------- builds and drains

    @Test
    void hardDaysBuildItRestDaysDrainItAndAHardWeekLeavesMoreThanAnEasyOne() {
        LocalDate monday = LocalDate.of(1888, 9, 17);
        double builds = Double.NaN;
        double drains = Double.NaN;
        for (int k = 0; k < 3; k++) { // a day a week: any one that is a plain session day and a plain rest day
            LocalDate tue = monday.plusDays(1 + 7L * k);
            if (!Training.hasMatchOn(preston, tue)) {
                builds = fatigueAfterOneDay(tue, SPRINTS, "hard");
                break;
            }
        }
        assertTrue(builds > 50, "a hard sprint day builds fatigue: " + builds);
        drains = fatigueAfterOneDay(LocalDate.of(1888, 9, 23), RESTS, "normal"); // a Sunday
        assertTrue(drains < 50, "a rest day drains it: " + drains);

        // six days of work: hard leaves the men more tired than light
        double hard = week(SPRINTS, "hard");
        double light = week(SPRINTS, "light");
        assertTrue(hard > light + 8, "hard " + hard + " vs light " + light);
        assertTrue(week(RESTS, "normal") < light, "a week of rest leaves them freshest");
    }

    private double week(List<String> plan, String intensity) {
        // a fresh game each time: same seed, same weather, same matches
        newGame();
        Training.setPlan(preston, plan, intensity);
        setAll(preston, 30);
        LocalDate d = game.getGameDate().toLocalDate();
        for (int i = 0; i < 7; i++) {
            daily(d.plusDays(i + 1));
        }
        return mean();
    }

    @Test
    void olderMenTireMoreAndAMatchAfterAWeekAwayTiresMore() {
        Player young = preston.getPlayers().get(0);
        Player old = preston.getPlayers().get(1);
        LocalDate day = LocalDate.of(1888, 10, 6);
        young.getPerson().setBirthDate(LocalDateTime.of(1868, 1, 1, 0, 0)); // 20
        old.getPerson().setBirthDate(LocalDateTime.of(1855, 1, 1, 0, 0)); // 33
        assertTrue(Fatigue.ageFactor(old, day) > Fatigue.ageFactor(young, day));
        young.setFatigue(30.0);
        old.setFatigue(30.0);
        Fatigue.afterMatch(preston, young, day);
        Fatigue.afterMatch(preston, old, day);
        assertTrue(Fatigue.of(old) > Fatigue.of(young), "the older man tires more in a match");
        // and drains slower on a rest day
        young.setFatigue(60.0);
        old.setFatigue(60.0);
        Fatigue.restDay(young, day);
        Fatigue.restDay(old, day);
        assertTrue(Fatigue.of(old) > Fatigue.of(young), "the older man recovers slower");

        // after a week away the same match costs more
        young.setFatigue(30.0);
        old.setFatigue(30.0);
        Fatigue.afterMatch(preston, young, day);
        double normal = Fatigue.of(young);
        SpecialTrainingWeek away = new SpecialTrainingWeek("seaside", 1L, day.minusDays(8).atStartOfDay(),
                day.minusDays(7).atStartOfDay(), day.minusDays(2).atStartOfDay(), 100);
        Training.of(preston).getWeeks().add(away);
        young.setFatigue(30.0);
        Fatigue.afterMatch(preston, young, day);
        assertTrue(Fatigue.of(young) > normal, "after a week away: " + Fatigue.of(young) + " vs " + normal);
    }

    @Test
    void aWeekAwayBuildsFatigueByItsIntensity() {
        Player p = preston.getPlayers().get(0);
        LocalDate day = LocalDate.of(1888, 11, 5);
        p.setFatigue(30.0);
        Fatigue.awayDay(p, day, rules().intensity("hard").injury());
        double hard = Fatigue.of(p);
        p.setFatigue(30.0);
        Fatigue.awayDay(p, day, rules().intensity("normal").injury());
        assertTrue(hard > Fatigue.of(p) && Fatigue.of(p) > 30 * Fatigue.DAY_KEEP);
    }

    // ------------------------------------------------------------------------------------------ the trade-off

    @Test
    void theTradeOffOnSaturdayStaysWithinSmallBounds() {
        LocalDate sat = LocalDate.of(1888, 10, 6);
        List<Player> eleven = new ArrayList<>(preston.getPlayers().subList(0, 11));
        for (Player p : eleven) {
            p.setLastGameOn(sat.minusDays(5).atStartOfDay()); // played last Saturday: match fit
        }
        double settled = factorAt(eleven, 30, sat);
        double fresh = factorAt(eleven, 0, sat); // fresh but rusty
        double tired = factorAt(eleven, 90, sat); // sharp but worn
        double worn = factorAt(eleven, 100, sat);
        assertEquals(1.0, settled, 1e-9, "a settled week costs nothing");
        assertTrue(fresh < settled && fresh > 0.96, "fresh but rusty costs up to ~3 %: " + fresh);
        assertTrue(tired < settled && tired > 0.94, "a hard week costs up to ~5.5 %: " + tired);
        assertTrue(worn <= tired && worn > 0.93);
        assertEquals(1.0, Fatigue.sideFactor(List.of(), sat), 1e-9);
        // rust of match fitness bites too: no game for a month
        for (Player p : eleven) {
            p.setLastGameOn(sat.minusDays(30).atStartOfDay());
            p.setFatigue(30.0);
        }
        assertTrue(Fatigue.sideFactor(eleven, sat) < settled, "a month without a game is rusty");
        assertTrue(Fatigue.edge(eleven.get(0), sat) <= MatchFitness.of(eleven.get(0), sat));
    }

    private static double factorAt(List<Player> eleven, double fatigue, LocalDate day) {
        for (Player p : eleven) {
            p.setFatigue(fatigue);
        }
        return Fatigue.sideFactor(eleven, day);
    }

    @Test
    void aTiredManIsKnockedMoreOften() {
        Player p = preston.getPlayers().get(0);
        p.setFatigue(0.0);
        assertEquals(1 - Fatigue.KNOCK_EXTRA * Fatigue.START / 100, Fatigue.knockFactor(p), 1e-9);
        p.setFatigue(Fatigue.START);
        assertEquals(1.0, Fatigue.knockFactor(p), 1e-9, "a settled man keeps the calibrated rate");
        p.setFatigue(0.0);
        p.setFatigue(100.0);
        assertEquals(1 + Fatigue.KNOCK_EXTRA * (100 - Fatigue.START) / 100, Fatigue.knockFactor(p), 1e-9);
        List<Player> many = Collections.nCopies(6000, p);
        InjuryRules rules = InjuryRules.current();
        p.setFatigue(0.0);
        long fresh = MatchInjuries.roll(many, rules, root.fork("tr3a-knock")).stream()
                .filter(i -> i.getKindEnum() == InjuryKind.KNOCK).count();
        p.setFatigue(100.0);
        long worn = MatchInjuries.roll(many, rules, root.fork("tr3a-knock")).stream()
                .filter(i -> i.getKindEnum() == InjuryKind.KNOCK).count();
        assertTrue(worn > fresh, "worn " + worn + " vs fresh " + fresh);
        assertTrue(worn < fresh * 2, "only a little more");
    }

    // ------------------------------------------------------------------------------------------------ weather

    @Test
    void frostCancelsBallWorkAndSoftensRunsAHeavyGroundMakesRunningHarder() {
        LocalDate winter = LocalDate.of(1888, 12, 1);
        LocalDate frost = dayWith(Fatigue.Ground.FROST, winter, 90);
        LocalDate fine = dayWith(Fatigue.Ground.FINE, winter, 90);
        LocalDate heavy = dayWith(Fatigue.Ground.HEAVY, winter, 90);
        assertNotNull(frost, "a frozen weekday in the winter");
        assertNotNull(fine);
        assertNotNull(heavy, "a heavy weekday in the winter");

        // ball work: on a fine day it builds, on a frozen one it is off (a rest day, nothing counted as a session)
        double ballFine = fatigueAfterOneDay(fine, BALL, "normal");
        double ballFrost = fatigueAfterOneDay(frost, BALL, "normal");
        assertTrue(ballFine > 50 && ballFrost < 50, "fine " + ballFine + " frost " + ballFrost);
        TrainingWeekReport report = preston.getTraining().getCurrent();
        assertEquals(1, report.getFrostDays());
        assertEquals(0, report.getSessions(), "the ball work was cancelled, not trained");
        assertEquals(1, report.getRests());
        // and the drift: no trained drift from ball work on the frozen ground
        Player p = preston.getPlayers().get(0);
        assertNotNull(Training.driftFor(game, preston, p, fine, rules(), Fatigue.Ground.FINE));
        assertNull(Training.driftFor(game, preston, p, frost, rules(), Fatigue.Ground.FROST));

        // runs: soft on frost, harder on a heavy ground, against a fine day
        double runFine = fatigueAfterOneDay(fine, SPRINTS, "normal");
        double runFrost = fatigueAfterOneDay(frost, SPRINTS, "normal");
        double runHeavy = fatigueAfterOneDay(heavy, SPRINTS, "normal");
        assertTrue(runFrost < runFine, "frost softens the run: " + runFrost + " vs " + runFine);
        assertTrue(runHeavy > runFine, "a heavy ground tires more: " + runHeavy + " vs " + runFine);
        assertEquals(1, preston.getTraining().getCurrent().getHeavyDays());
        TrainingDrift soft = Training.driftFor(game, preston, p, frost, rules(), Fatigue.Ground.FROST);
        TrainingDrift normal = Training.driftFor(game, preston, p, frost, rules(), Fatigue.Ground.FINE);
        assertNotNull(soft);
        assertTrue(soft.share() < normal.share());
    }

    // ------------------------------------------------------------------------------------------------ words

    @Test
    void theWeekIsToldInWordsNeverNumbers() {
        TrainingWeekReport hard = new TrainingWeekReport(LocalDate.of(1888, 10, 1).atStartOfDay(), "hard");
        hard.setFatigue(70f);
        hard.setEdge(100f);
        assertEquals(LanguageModLoader.getValue("trainer_note_fatigue_hard"), Training.fatigueLine(hard));
        assertTrue(Training.fatigueLine(hard).contains("hard week"));
        TrainingWeekReport easy = new TrainingWeekReport(LocalDate.of(1888, 10, 8).atStartOfDay(), "light");
        easy.setFatigue(5f);
        easy.setEdge(60f);
        assertEquals(LanguageModLoader.getValue("trainer_note_fatigue_rusty"), Training.fatigueLine(easy));
        TrainingWeekReport even = new TrainingWeekReport(LocalDate.of(1888, 10, 15).atStartOfDay(), "normal");
        even.setFatigue(25f);
        even.setEdge(98f);
        assertEquals(LanguageModLoader.getValue("trainer_note_fatigue_fresh"), Training.fatigueLine(even));
        TrainingWeekReport between = new TrainingWeekReport(LocalDate.of(1888, 10, 22).atStartOfDay(), "normal");
        between.setFatigue(45f);
        assertNull(Training.fatigueLine(between));
        assertNull(Training.fatigueLine(new TrainingWeekReport(LocalDate.of(1888, 10, 29).atStartOfDay(), "normal")),
                "an older save's report says nothing about legs");

        // the Monday note carries the line and the weather, and says no number of fatigue
        TrainingWeekReport frosty = new TrainingWeekReport(LocalDate.of(1888, 12, 3).atStartOfDay(), "normal");
        frosty.setFatigue(70f);
        frosty.addFrostDay();
        frosty.addHeavyDay();
        String note = Training.trainerNote(game, preston, frosty, null, rules());
        assertTrue(note.contains(LanguageModLoader.getValue("trainer_note_fatigue_hard")), note);
        assertTrue(note.contains(LanguageModLoader.getValue("trainer_note_frost")), note);
        assertTrue(note.contains(LanguageModLoader.getValue("trainer_note_heavy")), note);
        assertFalse(note.contains("70"), "never a number");

        // five words, five stars the other way about
        assertEquals("training_fatigue_1", Fatigue.wordKey(0));
        assertEquals("training_fatigue_5", Fatigue.wordKey(90));
        assertTrue(Fatigue.freshStars(0).lo() > Fatigue.freshStars(90).lo());
    }

    // ------------------------------------------------------------------------------------------------------ AI

    @Test
    void anAiClubRestsWornMenAndKeepsWorkingFreshOnes() {
        Club ai = DatabaseLoader.getInstance().getClubByDataId("everton");
        assertNotNull(ai);
        LocalDate day = LocalDate.of(1888, 10, 15); // a Monday, mid-season, no cup tie near
        for (Player p : ai.getPlayers()) {
            p.setCondition(85.0);
        }
        setAll(ai, 20);
        assertEquals(Training.ERA_WEEK, Training.aiTemplate(ai, day, rules()));
        setAll(ai, 70);
        assertEquals(Training.RECOVERY, Training.aiTemplate(ai, day, rules()), "worn men get the recovery week");

        // and in the day loop: the week it trains to is the recovery week
        game.setGameDate(day.minusDays(1).atStartOfDay());
        Training.daily(new TrainingContext(game, DatabaseLoader.getInstance(), root, null), day.atStartOfDay());
        assertEquals(Training.RECOVERY, ai.getTraining().getTemplate());
    }

    // ------------------------------------------------------------------------------------------------- saving

    @Test
    void fatigueAndTheReportRoundTripAndAnOlderSaveReadsTheSettledStart() {
        Player p = preston.getPlayers().get(0);
        p.setFatigue(63.5);
        preston.getPlayers().get(1).setFatigue(null);
        Training.of(preston).setCurrent(new TrainingWeekReport(LocalDate.of(1888, 10, 8).atStartOfDay(), "hard"));
        TrainingWeekReport r = preston.getTraining().getCurrent();
        r.setFatigue(61f);
        r.setEdge(88f);
        r.addFrostDay();
        r.addFrostDay();
        r.addHeavyDay();
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(game, "Fatigue", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertEquals(List.of(), loaded.getProblems());
        Club back = loaded.getGame().getClubById(preston.getId());
        assertEquals(63.5, back.getPlayers().get(0).getFatigue(), 1e-9);
        assertNull(back.getPlayers().get(1).getFatigue());
        assertEquals(Fatigue.START, Fatigue.of(back.getPlayers().get(1)), 1e-9);
        TrainingWeekReport rb = back.getTraining().getCurrent();
        assertEquals(61f, rb.getFatigue(), 1e-6);
        assertEquals(88f, rb.getEdge(), 1e-6);
        assertEquals(2, rb.getFrostDays());
        assertEquals(1, rb.getHeavyDays());
    }
}
