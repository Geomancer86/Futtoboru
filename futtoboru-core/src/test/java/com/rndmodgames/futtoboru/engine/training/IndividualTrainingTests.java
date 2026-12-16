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
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.IndividualWork;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.TrainingGrid;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;

/**
 * TR-IND: individual work. Set and stop; its length runs out; at most a few men and goalkeeping practice for a keeper
 * only; none on a match day or its eve; extra work shifts the man's drift toward its attributes and costs his legs and
 * condition, rest spares them; the AI gives work by its profile; work survives a save and an old save loads without it.
 * (No work at all leaves training unchanged: TrainingGridPinTests.)
 */
@Tag("slow") // D111: 42 s, over the 2 s of a per-merge test
class IndividualTrainingTests extends BaseTest {

    private static final List<String> WALKS = List.of("walking", "walking", "walking", "walking", "walking", "rest");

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

    private static void day(SaveGame game, LocalDate day) {
        game.setGameDate(day.atTime(4, 0));
        Training.daily(new TrainingContext(game, DatabaseLoader.getInstance(), application.random(), null),
                game.getGameDate());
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

    private static Player keeper(Club club) {
        for (Player p : club.getPlayers()) {
            if (p != null && p.getPosition() == Position.GOALKEEPER) {
                return p;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------------- tests

    @Test
    void workIsSetStoppedAndRunsItsLength() {
        SaveGame game = newGame();
        Club mine = game.getCurrentClub();
        LocalDate monday = freeMonday(game, mine);
        Player man = fitMen(mine).get(0);
        assertEquals(IndividualTraining.Outcome.SET,
                IndividualTraining.set(mine, man, IndividualTraining.EXTRA_SPRINTS, 1, monday.atTime(9, 0)));
        IndividualWork w = IndividualTraining.workOf(mine, man);
        assertNotNull(w);
        assertEquals(monday.plusWeeks(1).atStartOfDay(), w.getUntil(), "a week from today");
        assertTrue(w.runsOn(monday.plusDays(6)) && !w.runsOn(monday.plusDays(7)));
        IndividualTraining.tidy(mine, monday.plusDays(6));
        assertNotNull(IndividualTraining.workOf(mine, man), "still on in its week");
        IndividualTraining.tidy(mine, monday.plusDays(7));
        assertNull(IndividualTraining.workOf(mine, man), "its week is over");
        assertTrue(mine.getTraining().getIndividual().isEmpty(), "none left");

        IndividualTraining.set(mine, man, IndividualTraining.EXTRA_BALL, 0, monday.atStartOfDay());
        assertNull(IndividualTraining.workOf(mine, man).getUntil(), "until stopped");
        IndividualTraining.set(mine, man, IndividualTraining.WALKING_CURE, 2, monday.atStartOfDay());
        assertEquals(1, mine.getTraining().getIndividual().size(), "a new work replaces his old");
        assertEquals(IndividualTraining.WALKING_CURE, IndividualTraining.workOf(mine, man).getKind());
        IndividualTraining.stop(mine, man);
        assertNull(IndividualTraining.workOf(mine, man));
    }

    @Test
    void atMostAFewMenAndGoalkeepingForAKeeperOnly() {
        SaveGame game = newGame();
        Club mine = game.getCurrentClub();
        LocalDateTime now = game.getGameDate();
        List<Player> men = fitMen(mine);
        int max = IndividualTraining.maxMen();
        for (int i = 0; i < max; i++) {
            assertEquals(IndividualTraining.Outcome.SET,
                    IndividualTraining.set(mine, men.get(i), IndividualTraining.REST, 1, now));
        }
        assertEquals(IndividualTraining.Outcome.FULL,
                IndividualTraining.set(mine, men.get(max), IndividualTraining.REST, 1, now), "one too many");
        assertEquals(IndividualTraining.Outcome.SET,
                IndividualTraining.set(mine, men.get(0), IndividualTraining.EXTRA_BALL, 1, now),
                "a man already on work may change it");
        assertEquals(IndividualTraining.Outcome.KEEPER_ONLY,
                IndividualTraining.set(mine, men.get(0), IndividualTraining.GOALKEEPING, 1, now));
        assertFalse(IndividualTraining.kindsFor(men.get(0)).contains(IndividualTraining.kind(IndividualTraining.GOALKEEPING)));
        Player gk = keeper(mine);
        if (gk != null) {
            IndividualTraining.stop(mine, men.get(1));
            assertEquals(IndividualTraining.Outcome.SET,
                    IndividualTraining.set(mine, gk, IndividualTraining.GOALKEEPING, 1, now));
        }
        Club other = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != mine && c.getPlayers() != null && !c.getPlayers().isEmpty()) {
                other = c;
            }
        }
        assertEquals(IndividualTraining.Outcome.NOT_HIS,
                IndividualTraining.set(mine, other.getPlayers().get(0), IndividualTraining.REST, 1, now));
    }

    @Test
    void noWorkOnAMatchDayItsEveOrASunday() {
        SaveGame game = newGame();
        Club mine = game.getCurrentClub();
        TrainingRules rules = rules();
        LocalDate monday = freeMonday(game, mine);
        Player man = fitMen(mine).get(0);
        IndividualTraining.set(mine, man, IndividualTraining.EXTRA_SPRINTS, 0, monday.atStartOfDay());
        assertNotNull(IndividualTraining.kindOn(mine, man, monday.plusDays(1), Fatigue.Ground.FINE, rules));
        Match m = new Match();
        m.setId(9_800_001L);
        m.setHomeClubId(mine.getId());
        m.setAwayClubId(mine.getId() + 1);
        m.setMatchType(Match.CUP_MATCH);
        m.setMatchDateTime(monday.plusDays(3).atTime(15, 0));
        m.setIsPlayed(false);
        mine.getScheduledMatches().add(m);
        assertNull(IndividualTraining.kindOn(mine, man, monday.plusDays(3), Fatigue.Ground.FINE, rules), "match day");
        assertNull(IndividualTraining.kindOn(mine, man, monday.plusDays(2), Fatigue.Ground.FINE, rules), "its eve");
        assertNull(IndividualTraining.kindOn(mine, man, monday.plusDays(6), Fatigue.Ground.FINE, rules), "Sunday");
        IndividualTraining.Forecast fc = IndividualTraining.forecast(game, mine, man, monday, rules);
        assertEquals(4, fc.days(), "Mon, Tue, Fri, Sat");
        assertEquals(2, fc.paused(), "the eve and the match day");
        IndividualTraining.set(mine, man, IndividualTraining.EXTRA_BALL, 0, monday.atStartOfDay());
        assertNull(IndividualTraining.kindOn(mine, man, monday.plusDays(1), Fatigue.Ground.FROST, rules),
                "no ball work on a frozen ground");
    }

    @Test
    void extraWorkShiftsTheDriftAndTheTrainerScalesIt() {
        SaveGame game = newGame();
        Club mine = game.getCurrentClub();
        TrainingRules rules = rules();
        LocalDate monday = freeMonday(game, mine);
        TrainingGrids.setGrid(mine, TrainingGrid.single(List.of("ball-practice", "ball-practice", "ball-practice",
                "ball-practice", "ball-practice", "rest"), "normal"), true, monday.atStartOfDay());
        Player man = fitMen(mine).get(0);
        LocalDate tue = monday.plusDays(1);
        man.setTemperament(50.0); // DEPTH-INDIV: a man of 27 and average temper takes the trainer's push as given
        man.getPerson().setBirthDate(tue.minusYears(27).atStartOfDay());
        TrainingDrift team = Training.driftFor(game, mine, man, tue, rules);
        IndividualTraining.set(mine, man, IndividualTraining.EXTRA_SPRINTS, 0, monday.atStartOfDay());
        TrainingDrift own = Training.driftFor(game, mine, man, tue, rules);
        assertEquals(List.of("speed", "acceleration"), own.physical(), "his sprints train speed and acceleration");
        assertEquals(team.technical(), own.technical(), "the morning's ball work as before");
        assertTrue(own.share() > team.share(), "more trained: " + team.share() + " v " + own.share());
        // the trainer's skill scales the gain: a better trainer, a bigger push
        double scaleNow = Training.trainerScale(game, mine, TrainingRules.PHYSICAL, rules);
        double add = own.share() - team.share();
        assertEquals(rules.intensity("normal").trainedShare() * scaleNow * IndividualTraining.driftMul()
                * IndividualTraining.manGain(man, tue), add, 1e-9); // DEPTH-INDIV: x his age and temper
        // rest: no drift at all
        IndividualTraining.set(mine, man, IndividualTraining.REST, 0, monday.atStartOfDay());
        assertNull(Training.driftFor(game, mine, man, tue, rules), "a rested man trains nothing");
        // off the roads on a walking day: no physical drift
        TrainingGrids.setGrid(mine, TrainingGrid.single(WALKS, "normal"), true, monday.atStartOfDay());
        IndividualTraining.set(mine, man, IndividualTraining.OFF_THE_ROADS, 0, monday.atStartOfDay());
        assertNull(Training.driftFor(game, mine, man, tue, rules), "off the roads: no runs");
        // a keeper's practice trains his keeping
        Player gk = keeper(mine);
        if (gk != null && Availability.isAvailable(gk)) {
            IndividualTraining.stop(mine, man);
            IndividualTraining.set(mine, gk, IndividualTraining.GOALKEEPING, 0, monday.atStartOfDay());
            TrainingDrift k = Training.driftFor(game, mine, gk, tue, rules);
            assertTrue(k.technical().contains("shotStopping"), "his practice trains his keeping");
        }
    }

    @Test
    void extraWorkCostsHisLegsAndRestSparesThem() {
        double[] fatigue = new double[3];
        double[] condition = new double[3];
        String[] kinds = { null, IndividualTraining.EXTRA_SPRINTS, IndividualTraining.REST };
        for (int run = 0; run < 3; run++) {
            SaveGame game = newGame();
            Club mine = game.getCurrentClub();
            LocalDate monday = freeMonday(game, mine);
            TrainingGrids.setGrid(mine, TrainingGrid.single(WALKS, "normal"), true, monday.atStartOfDay());
            Player man = fitMen(mine).get(0);
            if (kinds[run] != null) {
                IndividualTraining.set(mine, man, kinds[run], 0, monday.atStartOfDay());
            }
            day(game, monday);
            day(game, monday.plusDays(1));
            fatigue[run] = Fatigue.of(man);
            condition[run] = Training.conditionOf(man, rules());
        }
        assertTrue(fatigue[1] > fatigue[0], "sprints of his own tire him: " + fatigue[0] + " v " + fatigue[1]);
        assertTrue(condition[1] < condition[0] || fatigue[1] > fatigue[0]);
        assertTrue(fatigue[2] < fatigue[0], "a rest spares his legs: " + fatigue[0] + " v " + fatigue[2]);
        assertTrue(condition[2] > condition[0], "and brings his condition back: " + condition[0] + " v " + condition[2]);
        // the forecast says so: sprints are riskier and heavier than the walks alone
        SaveGame game = newGame();
        Club mine = game.getCurrentClub();
        LocalDate monday = freeMonday(game, mine);
        TrainingGrids.setGrid(mine, TrainingGrid.single(WALKS, "normal"), true, monday.atStartOfDay());
        Player man = fitMen(mine).get(0);
        IndividualTraining.set(mine, man, IndividualTraining.EXTRA_SPRINTS, 0, monday.atStartOfDay());
        IndividualTraining.Forecast sprints = IndividualTraining.forecast(game, mine, man, monday, rules());
        IndividualTraining.set(mine, man, IndividualTraining.REST, 0, monday.atStartOfDay());
        IndividualTraining.Forecast rest = IndividualTraining.forecast(game, mine, man, monday, rules());
        assertTrue(sprints.load() > rest.load() && sprints.riskPerThousand() > rest.riskPerThousand());
        assertTrue(sprints.focus() > 0 && rest.focus() == 0);
        assertTrue(rest.legsBand() >= sprints.legsBand());
    }

    @Test
    void aiClubsGiveWorkByTheirProfile() {
        SaveGame game = newGame();
        TrainingRules rules = rules();
        Club careful = null;
        Club hard = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != game.getCurrentClub() && c.getPlayers() != null && c.getPlayers().size() > 12) {
                if (careful == null) {
                    careful = c;
                } else if (hard == null) {
                    hard = c;
                }
            }
        }
        assertNotNull(hard);
        LocalDate monday = freeMonday(game, careful);
        Training.of(careful).setProfile(TrainingProfiles.CAREFUL, null);
        List<Player> cm = fitMen(careful);
        for (Club c : List.of(careful, hard)) {
            for (Player p : c.getPlayers()) {
                if (p != null) {
                    Training.setCondition(p, 90);
                    Fatigue.set(p, 10);
                }
            }
        }
        Training.setCondition(cm.get(0), 40); // back from a knock
        Fatigue.set(cm.get(1), 90); // legs gone
        IndividualTraining.aiPick(game, careful, monday, rules);
        assertEquals(IndividualTraining.WALKING_CURE, IndividualTraining.workOf(careful, cm.get(0)).getKind());
        assertEquals(IndividualTraining.REST, IndividualTraining.workOf(careful, cm.get(1)).getKind());

        Training.of(hard).setProfile(TrainingProfiles.HARD, null);
        List<Player> hm = fitMen(hard);
        TeamSheet sheet = new TeamSheet();
        for (int i = 0; i < hm.size(); i++) {
            Training.setCondition(hm.get(i), 90);
            hm.get(i).setSpeed(10f);
            hm.get(i).setAcceleration(10f);
            hm.get(i).setPassing(10f);
            hm.get(i).setDribbling(10f);
            hm.get(i).setKicking(10f);
        }
        sheet.setPlayerId(5, hm.get(3).getId());
        hard.setTeamSheet(sheet);
        hm.get(3).setSpeed(4f);
        hm.get(3).setAcceleration(4f);
        IndividualTraining.aiPick(game, hard, monday, rules);
        assertEquals(IndividualTraining.EXTRA_SPRINTS, IndividualTraining.workOf(hard, hm.get(3)).getKind(),
                "a hard club works on a regular's slow legs");
        assertNull(IndividualTraining.workOf(hard, hm.get(4)), "not a man who is not a regular");
        // thrifty: one man at most; unprofiled: none
        Training.of(careful).putWork(cm.get(0).getId(), null);
        Training.of(careful).putWork(cm.get(1).getId(), null);
        Training.of(careful).setProfile(null, null);
        IndividualTraining.aiPick(game, careful, monday, rules);
        assertTrue(Training.of(careful).getIndividual().isEmpty(), "an unprofiled club gives none");
        // through the day loop the AI's work drops off when it ends
        for (int i = 0; i < 30; i++) {
            day(game, monday.plusDays(i));
        }
        for (Club c : ContractManager.uniqueClubs(game)) {
            for (IndividualWork w : c.getTraining() != null ? c.getTraining().getIndividual() : List.<IndividualWork>of()) {
                assertTrue(w.getUntil() == null || w.getUntil().toLocalDate().isAfter(monday.plusDays(29)),
                        c.getName() + ": ended work is dropped");
                assertTrue(c.getTraining().getIndividual().size() <= IndividualTraining.maxMen());
            }
        }
    }

    @Test
    void workSurvivesASaveAndAnOldSaveLoadsWithoutIt() {
        SaveGame game = newGame();
        Club mine = game.getCurrentClub();
        LocalDate monday = freeMonday(game, mine);
        Player man = fitMen(mine).get(0);
        IndividualTraining.set(mine, man, IndividualTraining.WALKING_CURE, 2, monday.atStartOfDay());
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(game, "Ind", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertEquals(List.of(), loaded.getProblems());
        Club back = loaded.getGame().getClubById(mine.getId());
        IndividualWork w = back.getTraining().workOf(man.getId());
        assertNotNull(w);
        assertEquals(IndividualTraining.WALKING_CURE, w.getKind());
        assertEquals(monday.plusWeeks(2).atStartOfDay(), w.getUntil());
        assertEquals(monday.atStartOfDay(), w.getStart());

        SaveGame old = newGame();
        String text = SaveCodec.encode(old, "Old", LocalDateTime.of(2000, 1, 1, 0, 0));
        assertFalse(text.contains("\"individual\""), "nothing of individual work is written");
        LoadResult oldLoaded = SaveCodec.decode(text);
        assertEquals(List.of(), oldLoaded.getProblems());
        Club reloaded = oldLoaded.getGame().getClubById(old.getCurrentClub().getId());
        assertTrue(Training.of(reloaded).getIndividual().isEmpty());
    }

    @Test
    void theWordsAreInEveryBundle() throws Exception {
        for (String k : new String[] { "training_ind_title", "training_ind_hint", "training_ind_none",
                "training_ind_man", "training_ind_set", "training_ind_stop", "training_ind_full",
                "training_ind_keeper_only", "training_ind_until", "training_ind_until_stopped",
                "training_ind_why_paused", "player_ind_none" }) {
            LanguageBundleKeysTest.assertKeyInAllBundles(k);
        }
        for (IndividualTraining.Kind k : IndividualTraining.kinds()) {
            LanguageBundleKeysTest.assertKeyInAllBundles("training_ind_kind_" + IndividualTraining.keyOf(k.id()));
            LanguageBundleKeysTest.assertKeyInAllBundles("training_ind_why_" + IndividualTraining.keyOf(k.id()));
        }
        for (int len : IndividualTraining.LENGTHS) {
            LanguageBundleKeysTest.assertKeyInAllBundles("training_ind_len_" + len);
        }
        for (int b = 1; b <= 5; b++) {
            LanguageBundleKeysTest.assertKeyInAllBundles("training_ind_focus_" + b);
        }
    }
}
