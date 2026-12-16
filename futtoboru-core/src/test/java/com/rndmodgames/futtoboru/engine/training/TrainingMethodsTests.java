package com.rndmodgames.futtoboru.engine.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubTraining;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.SpecialTrainingWeek;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;

/**
 * TRN-03a: the trainer's methods (roads, ball, baths, table, drink rule) and the week away. Each method's effect and
 * cost, a better trainer gets more from the same regime and a man who does not know a method half, the Monday
 * payment (and the lapse when the purse is empty), the week away's wages and the spree risk, the AI's choice by
 * trainer and purse, the trainer's note and the save round trip. A new 1888-89 game, seed 1888, Preston.
 */
@Tag("slow") // D111: 47 s, over the 2 s of a per-merge test
class TrainingMethodsTests extends BaseTest {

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

    private static void setTrainer(SaveGame game, Club club, int skill) {
        Person trainer = StaffRoles.trainerOf(game, club);
        assertNotNull(trainer, club.getName() + " has a trainer");
        trainer.setJudgement(new StaffJudgement(skill, skill, skill, skill, StaffJudgement.BIAS_PACE, List.of()));
    }

    private void passDays(int days) {
        for (int i = 0; i < days; i++) {
            LocalDateTime today = game.getGameDate().plusDays(1);
            game.setGameDate(today);
            Training.daily(new TrainingContext(game, DatabaseLoader.getInstance(), root, null), today);
        }
    }

    private static Match cupTie(Club home, Club away, LocalDate day, long id) {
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

    private static Club club(String dataId) {
        return DatabaseLoader.getInstance().getClubByDataId(dataId);
    }

    private void worn(Club club) {
        for (Player p : club.getPlayers()) {
            p.setCondition(50.0);
            p.setInjury(null);
        }
    }

    /** the mean condition a club has after one day of rest with this regime and trainer (nothing else differs) */
    private double dayOfRest(String methodId, int skill, int year) {
        Training.setPlan(preston, RESTS, "normal");
        TrainingMethods.clear(preston);
        if (methodId != null) {
            assertTrue(TrainingMethods.set(preston, methodId, year));
        }
        setTrainer(game, preston, skill);
        worn(preston);
        game.setGameDate(LocalDateTime.of(1888, 10, 6, 0, 0)); // Saturday: the next day is a Sunday
        Training.daily(new TrainingContext(game, DatabaseLoader.getInstance(), root, null), game.getGameDate().plusDays(1));
        return Training.meanCondition(preston, rules());
    }

    // --------------------------------------------------------------------------------------- each method

    @Test
    void everyMethodHasAnEffectAndACostThatMatchTheirKind() throws Exception {
        for (String kind : TrainingMethods.KINDS) {
            List<TrainingMethods.Method> list = TrainingMethods.of(kind);
            assertTrue(list.size() >= 2, kind);
            assertTrue(TrainingMethods.neutral(kind).costPence() == 0, "the neutral one is free: " + kind);
            for (TrainingMethods.Method m : list) {
                assertEquals(kind, m.kind());
                LanguageBundleKeysTest.assertKeyInAllBundles("training_method_" + m.id().replace('-', '_'));
                LanguageBundleKeysTest.assertKeyInAllBundles("training_method_why_" + m.id().replace('-', '_'));
            }
            LanguageBundleKeysTest.assertKeyInAllBundles("training_method_kind_" + kind);
        }
        int men = preston.getPlayers().size();
        assertEquals(12 * men, TrainingMethods.weekCostPence(TrainingMethods.byId("brine-baths"), men));
        assertTrue(TrainingMethods.byId("turkish-baths").costPence() > TrainingMethods.byId("brine-baths").costPence());
        for (int a = 0; a <= 5; a++) {
            LanguageBundleKeysTest.assertKeyInAllBundles(TrainingMethods.fitKey(a));
        }
    }

    @Test
    void bathsTheTableAndTemperanceWinConditionBackAtACost() {
        double plain = dayOfRest(null, 14, 1888);
        double brine = dayOfRest("brine-baths", 14, 1888);
        TrainingMethods.clear(preston);
        double turkish = dayOfRest("turkish-baths", 14, 1888);
        TrainingMethods.clear(preston);
        double table = dayOfRest("table-trainers", 14, 1888);
        TrainingMethods.clear(preston);
        double dry = dayOfRest("temperance", 14, 1888);
        assertTrue(brine > plain + 0.5, "brine " + brine + " plain " + plain);
        assertTrue(turkish > brine + 0.3, "Turkish " + turkish + " brine " + brine);
        assertTrue(table > plain && dry > plain, "table " + table + ", temperance " + dry);
        assertTrue(TrainingMethods.byId("turkish-baths").costPence() > 0 && TrainingMethods.byId("table-trainers")
                .costPence() > 0 && TrainingMethods.byId("temperance").costPence() == 0);
    }

    @Test
    void longWalksGiveMoreAndCostSpiritsAndAStrainRisk() {
        setTrainer(game, preston, 14);
        Training.setPlan(preston, Collections.nCopies(ClubTraining.DAYS, "walking"), "normal");
        TrainingMethods.Day usual = TrainingMethods.day(game, preston, 1888, rules());
        TrainingMethods.set(preston, "long-walks", 1888);
        TrainingMethods.Day longWalks = TrainingMethods.day(game, preston, 1888, rules());
        assertTrue(longWalks.physicalGain() > usual.physicalGain());
        assertTrue(longWalks.physicalDrift() > usual.physicalDrift());
        assertTrue(longWalks.physicalInjury() > usual.physicalInjury());
        assertTrue(longWalks.spirits() < 0, "the long road wears on the men: " + longWalks.spirits());
        assertEquals(usual.technicalGain(), longWalks.technicalGain(), 1e-9, "the roads leave the ball alone");
    }

    @Test
    void ballWorkIsEraLimitedAndMuchOfItBuysSkillForKnocks() {
        assertFalse(TrainingMethods.set(preston, "ball-much", 1888), "not before 1895");
        assertTrue(TrainingMethods.available(TrainingMethods.BALL, 1888).stream()
                .noneMatch(m -> m.id().equals("ball-much")));
        assertTrue(TrainingMethods.available(TrainingMethods.BALL, 1896).stream()
                .anyMatch(m -> m.id().equals("ball-much")));
        assertEquals("ball-some", TrainingMethods.methodOf(preston, TrainingMethods.BALL, 1888).id());
        setTrainer(game, preston, 18);
        TrainingMethods.set(preston, "ball-much", 1896);
        assertEquals("ball-some", TrainingMethods.methodOf(preston, TrainingMethods.BALL, 1888).id(),
                "an unready era reads it as the plain method");
        TrainingMethods.Day much = TrainingMethods.day(game, preston, 1896, rules());
        assertTrue(much.technicalDrift() > 1.2 && much.technicalInjury() > 1.1 && much.technicalGain() > 1);
        assertEquals(1.0, much.physicalDrift(), 1e-9);
    }

    @Test
    void theMethodsRaiseSharpnessAndSpiritsWithAGoodTrainer() {
        setTrainer(game, preston, 14);
        TrainingMethods.set(preston, "runs", 1888);
        TrainingMethods.set(preston, "temperance", 1888);
        TrainingMethods.Day fx = TrainingMethods.day(game, preston, 1888, rules());
        assertTrue(fx.sharp() > 0.3, "sharpness " + fx.sharp());
        // a man who has been out of games a month: runs and the dry rule win match fitness back, never past today
        Player man = preston.getPlayers().get(0);
        man.setInjury(null);
        LocalDate today = LocalDate.of(1888, 10, 25);
        man.setLastGameOn(LocalDate.of(1888, 10, 5).atStartOfDay());
        double before = com.rndmodgames.futtoboru.engine.team.MatchFitness.of(man, today);
        for (int d = 0; d < 5; d++) { // a fraction of a day each day, carried in the time of day
            TrainingMethods.applyDay(fx, man, today);
        }
        assertTrue(com.rndmodgames.futtoboru.engine.team.MatchFitness.of(man, today) > before);
        man.setLastGameOn(today.atStartOfDay());
        TrainingMethods.applyDay(fx, man, today);
        assertEquals(today.atStartOfDay(), man.getLastGameOn(), "never past the day");
    }

    // --------------------------------------------------------------------------------------- the trainer

    @Test
    void aBetterTrainerGetsMoreFromTheSameRegimeAndAnUnknownMethodHalf() {
        double plain = dayOfRest(null, 3, 1888);
        double poorBrine = dayOfRest("brine-baths", 3, 1888) - plain;
        TrainingMethods.clear(preston);
        double goodBrine = dayOfRest("brine-baths", 23, 1888) - plain;
        assertTrue(goodBrine > poorBrine * 1.5, "good " + goodBrine + " poor " + poorBrine);

        TrainingMethods.Method turkish = TrainingMethods.byId("turkish-baths");
        setTrainer(game, preston, turkish.minSkill());
        assertTrue(TrainingMethods.knows(game, preston, turkish));
        double knows = TrainingMethods.scale(game, preston, turkish, rules());
        setTrainer(game, preston, turkish.minSkill() - 1);
        assertFalse(TrainingMethods.knows(game, preston, turkish));
        double doesNot = TrainingMethods.scale(game, preston, turkish, rules());
        assertTrue(doesNot < knows * 0.6, knows + " against " + doesNot);
    }

    // --------------------------------------------------------------------------------------- the week's bill

    @Test
    void theRegimeIsPaidOnMondayAndAClubWithNoMoneyFallsBackToThePlainMethods() {
        TrainingMethods.set(preston, "brine-baths", 1888);
        TrainingMethods.set(preston, "table-trainers", 1888);
        preston.setClubBalance(BigDecimal.valueOf(500));
        int men = preston.getPlayers().size();
        assertEquals((12 + 18) * men, TrainingMethods.weekCostPence(preston, 1888));
        game.setGameDate(LocalDateTime.of(1888, 10, 7, 0, 0)); // a Sunday
        passDays(1); // Monday 8 Oct: the first week is paid
        BigDecimal paid = BigDecimal.valueOf(500).subtract(Shortlists.pounds((12 + 18) * men));
        assertEquals(0, paid.compareTo(preston.getClubBalance()), "paid once, on Monday: " + preston.getClubBalance());
        passDays(5);
        assertEquals(0, paid.compareTo(preston.getClubBalance()), "and not again in the week");
        passDays(2);
        assertTrue(preston.getClubBalance().compareTo(paid) < 0, "the next Monday pays again");

        preston.setClubBalance(BigDecimal.ONE);
        passDays(7);
        assertTrue(preston.getTraining().isRegimeLapsed());
        assertTrue(preston.getTraining().getRegime().isEmpty(), "back to the plain methods");
        String note = Training.trainerNote(game, preston, preston.getTraining().getCurrent(), null, rules());
        assertTrue(note.contains(com.rndmodgames.localization.LanguageModLoader.getValue("trainer_note_regime_lapsed")), note);
    }

    // --------------------------------------------------------------------------------------- the week away

    @Test
    void aWeekAwayCostsWagesTooAndTheDrinkRuleAndTheTrainerMoveTheSpreeRisk() {
        Club everton = club("everton");
        LocalDate today = game.getGameDate().toLocalDate();
        cupTie(preston, everton, today.plusDays(8), 9_300_001L);
        preston.setClubBalance(BigDecimal.valueOf(1000));
        assertEquals(Training.Booking.BOOKED,
                Training.bookSpecialWeek(game, preston, "seaside", game.getGameDate(), rules()));
        SpecialTrainingWeek w = preston.getTraining().getWeeks().get(0);
        int men = preston.getPlayers().size();
        assertEquals(TrainingMethods.WAGE_PENCE_PER_MAN_DAY * 6 * men, w.getWagesPence(), "days away from work, made good");
        assertEquals(w.getCostPence() + w.getWagesPence(), w.getTotalPence());
        assertEquals(0, BigDecimal.valueOf(1000).subtract(Shortlists.pounds(w.getTotalPence()))
                .compareTo(preston.getClubBalance()));

        setTrainer(game, preston, 3);
        double beer = TrainingMethods.spreeChance(game, preston, "seaside", 1888, rules());
        setTrainer(game, preston, 23);
        double watched = TrainingMethods.spreeChance(game, preston, "seaside", 1888, rules());
        TrainingMethods.set(preston, "temperance", 1888);
        double dry = TrainingMethods.spreeChance(game, preston, "seaside", 1888, rules());
        assertTrue(watched < beer && dry < watched * 0.5, beer + " " + watched + " " + dry);
        assertTrue(TrainingMethods.spreeChance(game, preston, "country-retreat", 1888, rules()) < dry * 10
                && TrainingMethods.spreeChance(game, preston, "seaside", 1888, rules())
                        > TrainingMethods.spreeChance(game, preston, "country-retreat", 1888, rules()),
                "the seaside tempts more than the country inn");
    }

    @Test
    void menGoOnTheSpreeLoseConditionAndSpiritsAndTheWeekCountsThem() {
        TrainingMethods.clear(preston);
        setTrainer(game, preston, 3);
        worn(preston);
        int hit = 0;
        for (int d = 0; d < 60; d++) {
            List<Player> out = TrainingMethods.spree(game, preston, "seaside", LocalDate.of(1888, 10, 1).plusDays(d),
                    root.fork("spree-test:" + d), rules());
            for (Player p : out) {
                assertTrue(Training.conditionOf(p, rules()) <= 50 - TrainingMethods.SPREE_COST + 1e-9);
                p.setCondition(50.0);
                hit++;
            }
        }
        assertTrue(hit > 0, "over sixty days at the seaside some men are out on the spree");
        TrainingMethods.set(preston, "temperance", 1888);
        int dryHit = 0;
        for (int d = 0; d < 60; d++) {
            dryHit += TrainingMethods.spree(game, preston, "seaside", LocalDate.of(1888, 10, 1).plusDays(d),
                    root.fork("spree-test:" + d), rules()).size();
        }
        assertTrue(dryHit < hit, "temperance keeps them in: " + dryHit + " against " + hit);

        // the whole week through the day loop: the booking counts the men and the change of air sweetens the rest
        Club everton = club("everton");
        cupTie(preston, everton, game.getGameDate().toLocalDate().plusDays(8), 9_300_002L);
        preston.setClubBalance(BigDecimal.valueOf(1000));
        TrainingMethods.clear(preston);
        assertEquals(Training.Booking.BOOKED,
                Training.bookSpecialWeek(game, preston, "seaside", game.getGameDate(), rules()));
        SpecialTrainingWeek w = preston.getTraining().getWeeks().get(0);
        passDays(7);
        assertTrue(w.getSpree() >= 0);
        assertEquals("seaside", preston.getTraining().getReports().isEmpty() ? preston.getTraining().getCurrent().getSpecial()
                : preston.getTraining().getReports().get(0).getSpecial());
    }

    // --------------------------------------------------------------------------------------- the AI

    @Test
    void anAiCommitteeTakesItsTrainersAdviceWithinItsPurse() {
        Club burnley = club("burnley");
        setTrainer(game, burnley, 23);
        burnley.setClubBalance(BigDecimal.valueOf(20000));
        Map<String, String> rich = TrainingMethods.adviceFor(game, burnley, 1888);
        assertEquals("turkish-baths", rich.get(TrainingMethods.BATHS));
        assertEquals("table-trainers", rich.get(TrainingMethods.TABLE));
        assertEquals("ball-some", rich.get(TrainingMethods.BALL), "no ball in earnest in 1888");
        assertEquals("ball-much", TrainingMethods.adviceFor(game, burnley, 1896).get(TrainingMethods.BALL));

        burnley.setClubBalance(BigDecimal.ONE);
        Map<String, String> poor = TrainingMethods.adviceFor(game, burnley, 1888);
        // FIX-AIDEBT3: the purse is 1 % of the balance in pence at 240 to the pound (it was reckoned at 100)
        for (int pounds : new int[] { 40, 150, 400, 900 }) {
            burnley.setClubBalance(BigDecimal.valueOf(pounds));
            assertEquals(TrainingMethods.advise(game, burnley, 1888, Math.round(pounds * 240 * TrainingMethods.AI_PURSE_SHARE)),
                    TrainingMethods.adviceFor(game, burnley, 1888), "GBP " + pounds);
        }
        burnley.setClubBalance(BigDecimal.ONE);
        assertEquals("baths-none", poor.get(TrainingMethods.BATHS), "no money for baths");
        assertEquals("table-plain", poor.get(TrainingMethods.TABLE));

        setTrainer(game, burnley, 3);
        burnley.setClubBalance(BigDecimal.valueOf(20000));
        Map<String, String> raw = TrainingMethods.adviceFor(game, burnley, 1888);
        assertEquals("baths-none", raw.get(TrainingMethods.BATHS), "a raw hand knows no baths");
        assertEquals("table-plain", raw.get(TrainingMethods.TABLE));

        // through the day loop: on Monday the club's regime is the advice, and it pays for it
        setTrainer(game, burnley, 23);
        burnley.setClubBalance(BigDecimal.valueOf(20000));
        game.setGameDate(LocalDateTime.of(1888, 10, 7, 0, 0));
        passDays(1);
        assertEquals("turkish-baths", burnley.getTraining().getRegime().get(TrainingMethods.BATHS));
        assertTrue(burnley.getClubBalance().compareTo(BigDecimal.valueOf(20000)) < 0, "the AI pays for its methods");
        assertFalse(burnley.getTraining().isRegimeLapsed());
    }

    // --------------------------------------------------------------------------------------- the note

    @Test
    void theMondayNoteSaysWhatTheTrainerWouldChange() {
        setTrainer(game, preston, 23);
        preston.setClubBalance(BigDecimal.valueOf(20000));
        TrainingMethods.clear(preston);
        assertFalse(TrainingMethods.changesHeWouldMake(game, preston, 1888).isEmpty());
        assertTrue(TrainingMethods.agreeing(game, preston, 1888) < TrainingMethods.KINDS.size());
        var report = new com.rndmodgames.futtoboru.data.TrainingWeekReport(LocalDateTime.of(1888, 10, 8, 0, 0), "normal");
        report.addSession();
        String note = Training.trainerNote(game, preston, report, null, rules());
        assertTrue(note.contains(com.rndmodgames.localization.LanguageModLoader.getValue("training_method_turkish_baths"))
                || note.contains(com.rndmodgames.localization.LanguageModLoader.getValue("training_method_brine_baths"))
                || note.contains(com.rndmodgames.localization.LanguageModLoader.getValue("training_method_table_trainers")), note);
        // once he is obeyed, he has nothing to add
        for (String id : TrainingMethods.adviceFor(game, preston, 1888).values()) {
            TrainingMethods.set(preston, id, 1888);
        }
        assertTrue(TrainingMethods.changesHeWouldMake(game, preston, 1888).isEmpty());
        assertEquals(TrainingMethods.KINDS.size(), TrainingMethods.agreeing(game, preston, 1888));
        String after = Training.trainerNote(game, preston, report, null, rules());
        assertFalse(after.contains(com.rndmodgames.localization.LanguageModLoader.getValue("training_method_kind_baths")
                + " he would"), after);
    }

    // --------------------------------------------------------------------------------------- the save

    @Test
    void theRegimeTheLapseAndTheWeekAwaySurviveASaveRoundTrip() {
        TrainingMethods.set(preston, "brine-baths", 1888);
        TrainingMethods.set(preston, "temperance", 1888);
        preston.getTraining().setRegimeLapsed(true);
        cupTie(preston, club("everton"), game.getGameDate().toLocalDate().plusDays(8), 9_300_003L);
        preston.setClubBalance(BigDecimal.valueOf(1000));
        assertEquals(Training.Booking.BOOKED,
                Training.bookSpecialWeek(game, preston, "country-retreat", game.getGameDate(), rules()));
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(game, "Methods", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertEquals(List.of(), loaded.getProblems());
        ClubTraining t = loaded.getGame().getClubById(preston.getId()).getTraining();
        assertEquals("brine-baths", t.getRegime().get(TrainingMethods.BATHS));
        assertEquals("temperance", t.getRegime().get(TrainingMethods.DRINK));
        assertTrue(t.isRegimeLapsed());
        assertEquals(preston.getTraining().getWeeks().get(0).getWagesPence(), t.getWeeks().get(0).getWagesPence());
        assertTrue(t.getWeeks().get(0).getWagesPence() > 0);
    }

    @Test
    void anOlderSaveWithoutARegimeTrainsAsBefore() {
        ClubTraining t = new ClubTraining(); // no regime field read: null in the save
        assertTrue(t.getRegime().isEmpty());
        assertFalse(t.isRegimeLapsed());
        preston.setTraining(t);
        assertEquals("walks", TrainingMethods.methodOf(preston, TrainingMethods.ROADS, 1888).id());
        TrainingMethods.Day none = TrainingMethods.day(game, preston, 1888, rules());
        assertEquals(0, none.condition(), 1e-9);
        assertEquals(1.0, none.physicalGain(), 1e-9);
        assertEquals(0, TrainingMethods.weekCostPence(preston, 1888));
    }
}
