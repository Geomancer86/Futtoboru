package com.rndmodgames.futtoboru.engine.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.GameInvariants;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.ClubTraining;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * G-09: the week's plan shifts the attribute drift toward what was trained, intensity raises the injury risk, the
 * trainer's skill scales what training gives and shortens a man's days out, a special week away is paid once and
 * boosts condition, AI clubs train to the era plan (and go away before cup ties), the same seed trains the same, and
 * training is saved with the club. A new 1888-89 game, seed 1888, the manager at Preston; days pass for training only.
 */
@Tag("slow") // D111: 37 s, over the 2 s of a per-merge test
class TrainingTests extends BaseTest {

    private static final List<String> SPRINTS = Collections.nCopies(ClubTraining.DAYS, "sprints");
    private static final List<String> RESTS = Collections.nCopies(ClubTraining.DAYS, "rest");

    private SaveGame game;
    private Club preston;
    private RandomSource root;
    private final PlayerAttributeGenerator generator = new PlayerAttributeGenerator();

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        preston = game.getCurrentClub();
        root = application.random();
        StaffRoles.ensure(game, game.getGameDate(), root); // every club's trainer (R-09)
    }

    /** The engine's daily order for training: the training day, then the attribute step with its drift. */
    private void passDays(int days) {
        for (int i = 0; i < days; i++) {
            LocalDateTime today = game.getGameDate().plusDays(1);
            game.setGameDate(today);
            Training.daily(new TrainingContext(game, DatabaseLoader.getInstance(), root, null), today);
            for (Club club : ContractManager.uniqueClubs(game)) {
                for (Player p : club.getPlayers()) {
                    TrainingDrift drift = Training.driftFor(game, club, p, today.toLocalDate(), trainingRules());
                    Training.noteDrift(club, generator.applyDailyAttributeChanges(p, today,
                            root.fork("training:" + p.getId() + ":" + today.toLocalDate()), drift));
                }
            }
        }
    }

    private void toNext(DayOfWeek day) {
        while (game.getGameDate().getDayOfWeek() != day) {
            game.setGameDate(game.getGameDate().plusDays(1));
        }
    }

    private static double sum(Club club, String... attrs) {
        double s = 0;
        for (Player p : club.getPlayers()) {
            for (String a : attrs) {
                Float v = TrainingDrift.get(p, a);
                s += v != null ? v : 0;
            }
        }
        return s;
    }

    private static void setTrainer(SaveGame game, Club club, int skill) {
        Person trainer = StaffRoles.trainerOf(game, club);
        assertNotNull(trainer, club.getName() + " has a trainer");
        trainer.setJudgement(new StaffJudgement(skill, skill, skill, skill, StaffJudgement.BIAS_PACE, List.of()));
    }

    private static Match cupTie(SaveGame game, Club home, Club away, LocalDate day, long id) {
        Match m = new Match();
        m.setId(id);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchType(Match.CUP_MATCH);
        m.setMatchDateTime(day.atTime(15, 0));
        m.setIsPlayed(false);
        home.getScheduledMatches().add(m);
        away.getScheduledMatches().add(m);
        return m;
    }

    @Test
    void thePlanShiftsTheDriftAsConfigured() {
        // the era week: Tuesday walks, Wednesday sprints, Thursday the ball, Sunday rest
        toNext(DayOfWeek.WEDNESDAY);
        LocalDate wed = game.getGameDate().toLocalDate();
        Player man = preston.getPlayers().get(0);
        TrainingDrift sprints = Training.driftFor(game, preston, man, wed, trainingRules());
        assertTrue(sprints.physical().containsAll(List.of("speed", "acceleration")), sprints.toString());
        assertTrue(sprints.technical().isEmpty());
        TrainingDrift ball = Training.driftFor(game, preston, man, wed.plusDays(1), trainingRules());
        assertTrue(ball.physical().isEmpty() && ball.technical().contains("passing"), ball.toString());
        assertNull(Training.driftFor(game, preston, man, wed.plusDays(4), trainingRules()), "Sunday: rest, the drift stays random");

        // without a drift the old draws, exactly
        Player a = preston.getPlayers().get(1);
        Map<String, Float> before = snapshot(a);
        generator.applyDailyAttributeChanges(a, game.getGameDate(), RandomSource.seeded(7).fork("x"));
        Map<String, Float> old = snapshot(a);
        restore(a, before);
        generator.applyDailyAttributeChanges(a, game.getGameDate(), RandomSource.seeded(7).fork("x"), null);
        assertEquals(old, snapshot(a), "a null drift draws as before");

        // a week of sprints, hard, against a week of rest: speed and acceleration come on
        Map<Long, Map<String, Float>> start = new HashMap<>();
        for (Player p : preston.getPlayers()) {
            start.put(p.getId(), snapshot(p));
        }
        double s0 = sum(preston, "speed", "acceleration");
        Training.setPlan(preston, SPRINTS, "hard");
        passDays(90);
        double sprinted = sum(preston, "speed", "acceleration") - s0;
        for (Player p : preston.getPlayers()) {
            restore(p, start.get(p.getId()));
        }
        Training.setPlan(preston, RESTS, "hard");
        passDays(90);
        double rested = sum(preston, "speed", "acceleration") - s0;
        assertTrue(sprinted > rested + preston.getPlayers().size() * 0.8,
                "sprints " + sprinted + " against rest " + rested);
        assertTrue(preston.getTraining().getReports().stream().anyMatch(r -> r.getRests() >= ClubTraining.DAYS),
                "rest weeks reported");
    }

    private static Map<String, Float> snapshot(Player p) {
        Map<String, Float> m = new HashMap<>();
        for (String a : List.of("acceleration", "speed", "stamina", "strength", "endurance", "jumping", "dexterity",
                "passing", "kicking", "longShots", "trickShots", "heading", "oneTwos", "freeKicks", "cornerKicks",
                "penaltyKicks", "throwIns", "marking", "tackling", "dribbling")) {
            m.put(a, TrainingDrift.get(p, a));
        }
        return m;
    }

    private static void restore(Player p, Map<String, Float> m) {
        m.forEach((a, v) -> {
            if (v != null) {
                TrainingDrift.set(p, a, v);
            }
        });
    }

    private int trainingInjuries(String intensity, int days) {
        for (Club c : ContractManager.uniqueClubs(game)) {
            Training.setPlan(c, SPRINTS, intensity);
        }
        int hurt = 0;
        for (int d = 0; d < days; d++) {
            passDays(1);
            for (Club c : ContractManager.uniqueClubs(game)) {
                for (Player p : c.getPlayers()) {
                    if (p.getInjury() != null) {
                        hurt++;
                        p.setInjury(null); // keep every man training
                    }
                }
            }
        }
        return hurt;
    }

    @Test
    void intensityRaisesTheInjuryRisk() {
        int light = trainingInjuries("light", 28);
        int hard = trainingInjuries("hard", 28);
        assertTrue(hard > light * 2.5, "hard " + hard + " against light " + light);
        assertTrue(light > 0, "even light training hurts a man now and then");
    }

    @Test
    void theTrainersSkillScalesTheEffect() {
        TrainingRules rules = trainingRules();
        assertEquals(rules.value("trainer-scale-min"), Training.scaleFor(StaffJudgement.MIN, rules), 1e-9);
        assertEquals(rules.value("trainer-scale-max"), Training.scaleFor(StaffJudgement.MAX, rules), 1e-9);
        assertEquals(rules.value("no-trainer-scale"), Training.scaleFor(-1, rules), 1e-9);

        // condition from one day's walk, with a poor and with a first-rate trainer
        toNext(DayOfWeek.MONDAY);
        Training.setPlan(preston, Collections.nCopies(ClubTraining.DAYS, "walking"), "normal");
        double poor = walkOnce(3);
        double good = walkOnce(23);
        assertTrue(good > poor, "good " + good + " poor " + poor);
        TrainingDrift d3 = driftWith(3);
        TrainingDrift d23 = driftWith(23);
        assertTrue(d23.share() > d3.share(), d3 + " " + d23);

        // G-02: days out, a little shorter with the best trainer, unchanged with the poorest
        setTrainer(game, preston, StaffJudgement.MAX);
        assertEquals(17, Training.recoveryDays(game, preston, 20, trainingRules()));
        assertEquals(1, Training.recoveryDays(game, preston, 1, trainingRules()));
        setTrainer(game, preston, StaffJudgement.MIN);
        assertEquals(20, Training.recoveryDays(game, preston, 20, trainingRules()));
    }

    /**
     * S-02 regression: the match's injury record says the days the man is really out after the trainer's cut (the
     * slow FullSeasonTests saw a man "play while injured" by the record when the trainer had healed him sooner).
     */
    @Test
    void theMatchRecordKeepsTheDaysOutAfterTheTrainersCut() {
        setTrainer(game, preston, StaffJudgement.MAX);
        Player p = preston.getPlayers().get(0);
        p.setInjury(null);
        p.setConstitution(50.0); // VH-3a: the pin is for a man of ordinary constitution (days out x1)
        com.rndmodgames.futtoboru.data.Match m = new com.rndmodgames.futtoboru.data.Match();
        m.setId(987654L);
        m.setHomeClubId(preston.getId());
        m.setMatchDateTime(game.getGameDate());
        com.rndmodgames.futtoboru.data.MatchInjury hurt = new com.rndmodgames.futtoboru.data.MatchInjury(
                p.getPerson().getId(), com.rndmodgames.futtoboru.data.InjuryKind.values()[0], 30, null, 20);
        m.getHomeInjuries().add(hurt);
        com.rndmodgames.futtoboru.engine.injuries.InjuryManager.applyAfterMatch(game, m, null);
        // Re-pinned 2026-12-03 (TR-6b re-land): constitution is pinned to 50 above, so Constitution.scaleDays is x1 and
        // the trainer's cut alone applies (20 -> 17); record and injury still agree (S-02 invariant).
        assertEquals(17, hurt.getDaysOut().intValue(), "the record keeps the trainer's cut");
        assertEquals(17, (int) p.getInjury().getDaysOut(), "the man is out as long as the record says");
    }

    private double walkOnce(int skill) {
        setTrainer(game, preston, skill);
        LocalDateTime day = game.getGameDate();
        for (Player p : preston.getPlayers()) {
            p.setCondition(50.0);
            p.setInjury(null);
        }
        Training.daily(new TrainingContext(game, DatabaseLoader.getInstance(), root, null), day.plusDays(1));
        return Training.meanCondition(preston, trainingRules());
    }

    private TrainingDrift driftWith(int skill) {
        setTrainer(game, preston, skill);
        return Training.driftFor(game, preston, preston.getPlayers().get(0), game.getGameDate().toLocalDate().plusDays(1), trainingRules());
    }

    @Test
    void aSpecialWeekCostsOnceAndBoostsCondition() {
        Club everton = club("everton");
        LocalDate today = game.getGameDate().toLocalDate();
        assertEquals(Training.Booking.NO_TIE, Training.bookSpecialWeek(game, preston, "seaside", game.getGameDate(), trainingRules()));
        Match tie = cupTie(game, preston, everton, today.plusDays(8), 9_000_001L);
        preston.setClubBalance(BigDecimal.valueOf(100));
        TrainingMethods.clear(preston); // SHEET-METHODS: the trainer's methods cost too; only the week away counts here
        for (Player p : preston.getPlayers()) {
            p.setCondition(50.0);
        }
        // TR-4b (re-pinned): the stay is board a man a day plus the fare for the squad, and the men's wages for the days
        // away; together, once
        int wages = Training.awayWagesPence(preston, 6);
        int stay = AwayVenues.stayPence(preston, AwayVenues.tier("seaside"), 6);
        BigDecimal cost = Shortlists.pounds(stay + wages);

        assertEquals(Training.Booking.BOOKED, Training.bookSpecialWeek(game, preston, "seaside", game.getGameDate(), trainingRules()));
        assertEquals(0, BigDecimal.valueOf(100).subtract(cost).compareTo(preston.getClubBalance()));
        assertEquals(Training.Booking.ALREADY, Training.bookSpecialWeek(game, preston, "seaside", game.getGameDate(), trainingRules()));
        assertNotNull(Training.bookedFor(preston, tie));
        passDays(7); // the week away, the eve of the tie
        assertTrue(Training.meanCondition(preston, trainingRules()) >= 62, "condition " + Training.meanCondition(preston, trainingRules()));
        assertEquals(0, BigDecimal.valueOf(100).subtract(cost).compareTo(preston.getClubBalance()), "paid once");
        long payments = preston.getExpensesHistory().stream().filter(e -> Shortlists.ONE_OFF.equals(e.getPeriodType())
                && e.getOtherExpenses() != null && e.getOtherExpenses().signum() > 0).count();
        assertEquals(1, payments);
        assertTrue(preston.getTraining().getReports().stream().anyMatch(r -> "seaside".equals(r.getSpecial()))
                || "seaside".equals(preston.getTraining().getCurrent().getSpecial()));
        GameInvariants.training("special week", game);

        // no money, no week
        Club burnley = club("burnley");
        cupTie(game, burnley, everton, game.getGameDate().toLocalDate().plusDays(5), 9_000_002L);
        burnley.setClubBalance(BigDecimal.ONE);
        assertEquals(Training.Booking.NO_MONEY, Training.bookSpecialWeek(game, burnley, "seaside", game.getGameDate(), trainingRules()));
    }

    private static Club club(String dataId) {
        return com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getClubByDataId(dataId);
    }

    @Test
    void aiClubsTrainAndGoAwayBeforeCupTies() {
        List<Club> ai = new ArrayList<>();
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != preston && c.getPlayers() != null && c.getPlayers().size() >= 11) {
                ai.add(c);
            }
        }
        LocalDate today = game.getGameDate().toLocalDate();
        for (int i = 0; i + 1 < ai.size() && i < 24; i += 2) {
            cupTie(game, ai.get(i), ai.get(i + 1), today.plusDays(12), 9_100_000L + i);
            ai.get(i).setClubBalance(BigDecimal.valueOf(500));
            ai.get(i + 1).setClubBalance(BigDecimal.valueOf(500));
        }
        passDays(14);
        int away = 0;
        for (Club c : ai) {
            ClubTraining t = c.getTraining();
            assertNotNull(t, c.getName());
            assertTrue(!t.isChosen() || t.getTemplate() != null, "an AI club trains to the era plan or a template");
            assertFalse(t.getReports().isEmpty(), c.getName() + " has a week's report");
            assertTrue(t.getReports().get(0).getSessions() > 0, c.getName() + " trained");
            assertNotNull(c.getPlayers().get(0).getCondition(), c.getName() + " condition counted");
            away += t.getWeeks().size();
        }
        assertTrue(away > 0, "some AI clubs went away before their tie");
        GameInvariants.training("ai", game);
    }

    @Test
    void theSameSeedTrainsTheSameAndTrainingIsSaved() {
        Training.setPlan(preston, List.of("rest", "walking", "sprints", "ball-practice", "skipping", "rest"), "hard");
        cupTie(game, preston, club("everton"), game.getGameDate().toLocalDate().plusDays(9), 9_200_000L);
        preston.setClubBalance(BigDecimal.valueOf(100));
        assertEquals(Training.Booking.BOOKED,
                Training.bookSpecialWeek(game, preston, "country-retreat", game.getGameDate(), trainingRules()));
        String start = SaveCodec.encode(game, "Training", LocalDateTime.of(2000, 1, 1, 0, 0));
        passDays(21);
        String first = fingerprint(game);

        LoadResult again = SaveCodec.decode(start);
        assertEquals(List.of(), again.getProblems());
        NewGameFixture.bind(application, again.getGame());
        game = again.getGame();
        preston = game.getCurrentClub();
        passDays(21);
        assertEquals(first, fingerprint(game), "same seed, same training");

        // the round trip keeps plan, intensity, the week away, the reports and every man's condition
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(game, "Training", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertEquals(List.of(), loaded.getProblems());
        assertEquals(fingerprint(game), fingerprint(loaded.getGame()));
        ClubTraining t = loaded.getGame().getClubById(preston.getId()).getTraining();
        assertTrue(t.isChosen());
        assertEquals("hard", t.getIntensity());
        assertEquals(List.of("rest", "walking", "sprints", "ball-practice", "skipping", "rest"), t.getDays());
        assertEquals(1, t.getWeeks().size());
        assertEquals("country-retreat", t.getWeeks().get(0).getWeek());
        assertFalse(t.getReports().isEmpty());
    }

    private static String fingerprint(SaveGame g) {
        StringBuilder s = new StringBuilder();
        for (Club c : ContractManager.uniqueClubs(g)) {
            s.append(c.getId()).append(':').append(c.getClubBalance()).append(';');
            ClubTraining t = c.getTraining();
            if (t != null) {
                s.append(t.getWeeks().size()).append('/').append(t.getReports().size()).append(';');
                if (t.getCurrent() != null) {
                    s.append(t.getCurrent().getGains()).append(',').append(t.getCurrent().getLosses()).append(',')
                            .append(t.getCurrent().getInjuries()).append(';');
                }
            }
            for (Player p : c.getPlayers()) {
                s.append(p.getId()).append('=').append(p.getCondition()).append(',').append(p.getSpeed()).append(',')
                        .append(p.getStamina()).append(',').append(p.getPassing())
                        .append(p.getInjury() != null ? "i" + p.getInjury().getUntil() : "").append(' ');
            }
        }
        return s.toString();
    }

    @Test
    void conditionMovesTheResultSlightlyAndTextsExist() throws Exception {
        List<Player> eleven = new ArrayList<>(preston.getPlayers().subList(0, 11));
        for (Player p : eleven) {
            p.setCondition(100.0);
        }
        double fit = Training.sideFactor(eleven, trainingRules());
        for (Player p : eleven) {
            p.setCondition(40.0);
        }
        double stale = Training.sideFactor(eleven, trainingRules());
        assertTrue(fit == 1.0 && stale < 1.0 && stale >= 0.95, fit + " " + stale); // CON-01: only below the pivot
        for (Player p : eleven) {
            p.setCondition(null);
        }
        assertEquals(1.0, Training.sideFactor(eleven, trainingRules()), 1e-9, "the start condition is above the pivot");

        for (TrainingRules.Activity a : trainingRules().activities()) {
            LanguageBundleKeysTest.assertKeyInAllBundles("training_activity_" + a.id().replace('-', '_'));
        }
        for (TrainingRules.Intensity i : trainingRules().intensities()) {
            LanguageBundleKeysTest.assertKeyInAllBundles("training_intensity_" + i.id());
        }
        for (TrainingRules.Week w : trainingRules().weeks()) {
            LanguageBundleKeysTest.assertKeyInAllBundles("training_week_name_" + w.id().replace('-', '_'));
            LanguageBundleKeysTest.assertKeyInAllBundles("training_week_example_" + w.id().replace('-', '_'));
        }
        for (Training.Booking b : Training.Booking.values()) {
            LanguageBundleKeysTest.assertKeyInAllBundles("training_booking_" + b.name().toLowerCase());
        }
        for (int c = 0; c <= 100; c += 10) {
            LanguageBundleKeysTest.assertKeyInAllBundles(Training.conditionKey(c));
        }
        for (int s = -1; s <= StaffJudgement.MAX; s++) {
            LanguageBundleKeysTest.assertKeyInAllBundles(Training.trainerKey(s));
        }
        assertEquals(TrainingRules.DEFAULTS.value("condition-match"), trainingRules().value("condition-match"));
        assertEquals(TrainingRules.DEFAULTS.activities().size(), trainingRules().activities().size(),
                "the code defaults are the shipped data");
    }

    /** RF-02: the loaded data's training rules (tests may look the database up; engine/training may not). */
    private static TrainingRules trainingRules() {
        return TrainingRules.of(DatabaseLoader.getInstance());
    }
}
