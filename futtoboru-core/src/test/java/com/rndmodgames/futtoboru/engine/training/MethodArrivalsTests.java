package com.rndmodgames.futtoboru.engine.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * TR-7a: methods through the decades: locked before their year, the district lag, the inbox note on 1 January, the AI
 * clubs taking a method up by their profile, the rival training line and its rate limit, and the save.
 */
@Tag("slow") // D111: 76 s, over the 2 s of a per-merge test
class MethodArrivalsTests extends BaseTest {

    private static final class Letters extends MessageManager {
        final List<Message> got = new ArrayList<>();

        Letters() {
            super(null);
        }

        @Override
        public void deliverMessage(Message message) {
            got.add(message);
        }
    }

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

    private static Club club(String dataId) {
        return DatabaseLoader.getInstance().getClubByDataId(dataId);
    }

    private static TrainingMethods.Method method(String id) {
        return TrainingMethods.byId(id);
    }

    private void trainer(Club c, int skill) {
        Person t = StaffRoles.trainerOf(game, c);
        assertNotNull(t, c.getName());
        t.setJudgement(new StaffJudgement(skill, skill, skill, skill, StaffJudgement.BIAS_PACE, List.of()));
    }

    @Test
    void aMethodOfALaterYearIsLockedUntilItReachesTheClub() {
        assertEquals(1, MethodArrivals.lagYears(preston, method("swedish-drill")), "Lancashire is a year from Sheffield");
        assertEquals(1892, MethodArrivals.arrivalYear(preston, method("swedish-drill")));
        assertTrue(TrainingMethods.available(preston, TrainingMethods.ROADS, 1888).stream()
                .noneMatch(m -> m.id().equals("swedish-drill")));
        assertTrue(TrainingMethods.available(preston, TrainingMethods.ROADS, 1891).stream()
                .noneMatch(m -> m.id().equals("swedish-drill")), "begun in 1891 at Sheffield, not here yet");
        assertTrue(TrainingMethods.available(preston, TrainingMethods.ROADS, 1892).stream()
                .anyMatch(m -> m.id().equals("swedish-drill")));
        assertFalse(TrainingMethods.set(preston, "swedish-drill", 1891));
        assertEquals("walks", TrainingMethods.methodOf(preston, TrainingMethods.ROADS, 1891).id());
        assertTrue(TrainingMethods.set(preston, "swedish-drill", 1892));
        List<String> locked = new ArrayList<>();
        for (TrainingMethods.Method m : MethodArrivals.locked(preston, TrainingMethods.TABLE, 1888)) {
            locked.add(m.id());
        }
        assertEquals(List.of("scientific-diet"), locked);
        assertTrue(MethodArrivals.locked(preston, TrainingMethods.ROADS, 1892).isEmpty());
    }

    @Test
    void theLagGrowsWithTheDistanceFromWhereItBegan() {
        TrainingMethods.Method massage = method("massage"); // began in Lancashire, 1890
        assertEquals(1890, MethodArrivals.arrivalYear(preston, massage));
        assertEquals(1890, MethodArrivals.arrivalYear(club("bolton-wanderers"), massage));
        assertEquals(1891, MethodArrivals.arrivalYear(club("aston-villa"), massage), "Birmingham hears a year on");
        assertEquals(1892, MethodArrivals.arrivalYear(club("swifts"), massage), "London two years on");
        assertTrue(MethodArrivals.arrivalYear(club("sheffield-wednesday"), massage) > 1890);
        TrainingMethods.Method drill = method("swedish-drill"); // began in Sheffield, 1891
        assertEquals(1891, MethodArrivals.arrivalYear(club("sheffield-wednesday"), drill));
        assertTrue(MethodArrivals.arrivalYear(preston, drill) > MethodArrivals.arrivalYear(club("sheffield-wednesday"), drill));
        assertEquals(1880, MethodArrivals.arrivalYear(preston, method("walks")), "an old method has no lag");
    }

    @Test
    void theNoteComesOnNewYearsDayOfTheClubsYearAndSaysWhereItBegan() {
        Letters letters = new Letters();
        DatabaseLoader db = DatabaseLoader.getInstance();
        assertTrue(MethodArrivals.deliver(db, preston, LocalDateTime.of(1889, 1, 1, 0, 0), letters).isEmpty());
        assertTrue(MethodArrivals.deliver(db, preston, LocalDateTime.of(1890, 1, 2, 0, 0), letters).isEmpty(),
                "only on the first of January");
        List<TrainingMethods.Method> told = MethodArrivals.deliver(db, preston, LocalDateTime.of(1890, 1, 1, 0, 0), letters);
        assertEquals(List.of("massage"), told.stream().map(TrainingMethods.Method::id).toList());
        assertEquals(1, letters.got.size());
        Message m = letters.got.get(0);
        assertEquals(MethodArrivals.MSG_TRAINING_METHOD, m.getMessageType());
        assertTrue(m.getPlainTextMessage().startsWith("Word from Lancashire: clubs there are trying"), m.getPlainTextMessage());
        assertTrue(m.getPlainTextMessage().contains("Rubbing and massage"));
        // a club further off hears later, and only then
        Club villa = club("aston-villa");
        assertTrue(MethodArrivals.deliver(db, villa, LocalDateTime.of(1890, 1, 1, 0, 0), letters).isEmpty());
        assertEquals(1, MethodArrivals.deliver(db, villa, LocalDateTime.of(1891, 1, 1, 0, 0), letters).size());
        assertEquals(2, letters.got.size());
    }

    @Test
    void theDayLoopTellsThePlayersClubOnNewYearsDay() {
        Letters letters = new Letters();
        LocalDateTime day = LocalDateTime.of(1890, 1, 1, 0, 0);
        game.setGameDate(day);
        Training.daily(new TrainingContext(game, DatabaseLoader.getInstance(), root, letters), day);
        assertTrue(letters.got.stream().anyMatch(m -> MethodArrivals.MSG_TRAINING_METHOD.equals(m.getMessageType())));
    }

    @Test
    void aClubTakesAMethodUpByItsProfile() {
        TrainingMethods.Method drill = method("swedish-drill"); // strain-heavy
        TrainingMethods.Method massage = method("massage"); // restorative
        assertTrue(MethodArrivals.strain(drill));
        assertFalse(MethodArrivals.strain(massage));
        assertEquals(0, MethodArrivals.delay(TrainingProfiles.HARD, drill));
        assertTrue(MethodArrivals.delay(TrainingProfiles.HARD, massage) > 0, "hard clubs are slow to the restorative");
        assertEquals(0, MethodArrivals.delay(TrainingProfiles.CAREFUL, massage));
        assertTrue(MethodArrivals.delay(TrainingProfiles.CAREFUL, drill) > 0, "careful clubs are slow to the strain");
        assertTrue(MethodArrivals.delay(TrainingProfiles.THRIFTY, drill) > 0);
        assertTrue(MethodArrivals.delay(TrainingProfiles.THRIFTY, massage) > 0, "thrifty clubs are late for all");
        assertEquals(0, MethodArrivals.delay(null, drill), "no profile: the plain advice");

        Club bolton = club("bolton-wanderers");
        trainer(bolton, 23);
        bolton.setClubBalance(BigDecimal.valueOf(20000));
        int open = MethodArrivals.arrivalYear(bolton, drill); // 1892
        assertFalse("swedish-drill".equals(TrainingMethods.adviceFor(game, bolton, open - 1, TrainingProfiles.HARD)
                .get(TrainingMethods.ROADS)), "not before it reaches the club");
        assertEquals("swedish-drill", TrainingMethods.adviceFor(game, bolton, open, TrainingProfiles.HARD)
                .get(TrainingMethods.ROADS), "hard takes the strain-heavy one at once");
        for (int y = open; y < open + MethodArrivals.delay(TrainingProfiles.CAREFUL, drill); y++) {
            assertFalse("swedish-drill".equals(TrainingMethods.adviceFor(game, bolton, y, TrainingProfiles.CAREFUL)
                    .get(TrainingMethods.ROADS)), "careful waits: " + y);
        }
        assertEquals("swedish-drill", TrainingMethods.adviceFor(game, bolton, open + 2, TrainingProfiles.CAREFUL)
                .get(TrainingMethods.ROADS));
        // the player's own advice and a profile-less club take it the day it is open
        assertEquals("swedish-drill", TrainingMethods.adviceFor(game, bolton, open).get(TrainingMethods.ROADS));
    }

    @Test
    void theAiRegimeTakesTheMethodOnlyWhenItsProfileHas() {
        Club bolton = club("bolton-wanderers");
        trainer(bolton, 23);
        bolton.setClubBalance(BigDecimal.valueOf(20000));
        Training.of(bolton).setProfile(TrainingProfiles.CAREFUL, StaffRoles.trainerOf(game, bolton).getId());
        TrainingMethods.aiSet(game, bolton, 1892);
        assertFalse("swedish-drill".equals(bolton.getTraining().getRegime().get(TrainingMethods.ROADS)));
        TrainingMethods.aiSet(game, bolton, 1894);
        assertEquals("swedish-drill", bolton.getTraining().getRegime().get(TrainingMethods.ROADS));
    }

    @Test
    void aRivalLineIsRateLimitedAndNeverRepeatsAClubSoon() {
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != preston) {
                Training.of(c).setProfile(TrainingProfiles.HARD, 1L);
            }
        }
        Letters letters = new Letters();
        LocalDateTime monday = LocalDateTime.of(1888, 12, 3, 0, 0);
        assertEquals(java.time.DayOfWeek.MONDAY, monday.getDayOfWeek());
        assertNull(RivalTrainingNews.deliver(game, root, monday.plusDays(1), letters), "Mondays only");
        Club first = RivalTrainingNews.deliver(game, root, monday, letters);
        assertNotNull(first);
        assertEquals(1, letters.got.size());
        String shown = first.getShortName() != null && !first.getShortName().isBlank() ? first.getShortName() : first.getName();
        assertEquals(shown + "'s men are worked hard this winter.", letters.got.get(0).getPlainTextMessage());
        assertNull(RivalTrainingNews.deliver(game, root, monday.plusDays(7), letters), "not the next week");
        assertNull(RivalTrainingNews.deliver(game, root, monday.plusDays(14), letters));
        assertEquals(1, letters.got.size());
        // every third week at most, and a club not twice within the long gap
        Set<Club> named = new HashSet<>();
        named.add(first);
        LocalDateTime day = monday;
        int lines = 1;
        for (int week = 1; week <= 17; week++) { // ~17 weeks: 120 days is the same-club gap
            day = day.plusDays(7);
            Club c = RivalTrainingNews.deliver(game, root, day, letters);
            if (c != null) {
                lines++;
                assertTrue(named.add(c), "named again within the gap: " + c.getName());
            }
        }
        assertEquals(6, lines, "one every three weeks over 18 weeks");
        // another season word
        assertTrue(RivalTrainingNews.line(first, LocalDate.of(1889, 8, 5)).endsWith("this season."));
    }

    @Test
    void theRivalMemorySurvivesTheSave() {
        Training.of(preston).setRivalNews(77L, LocalDate.of(1888, 12, 3));
        LoadResult back = SaveCodec.decode(SaveCodec.encode(game, "TR7a", LocalDateTime.of(2000, 1, 1, 0, 0)));
        Club c = back.getGame().getClubById(preston.getId());
        assertEquals(LocalDate.of(1888, 12, 3), c.getTraining().getRivalNewsOn());
        assertEquals(LocalDate.of(1888, 12, 3), c.getTraining().getRivalNewsOf(77L));
        assertNull(c.getTraining().getRivalNewsOf(78L));
    }
}
