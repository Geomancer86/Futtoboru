package com.rndmodgames.futtoboru.engine.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.PlayerBot;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubTraining;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * TR-6a: the AI clubs' training profiles: drawn from the trainer and the committee, each profile's choices (template,
 * regime purse, week away, captain days), a new profile when the trainer changes, the bot's variants and the save.
 */
class TrainingProfilesTest extends BaseTest {

    private SaveGame game;
    private Club club;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        StaffRoles.ensure(game, game.getGameDate(), application.random());
        club = ContractManager.uniqueClubs(game).stream().filter(c -> c != game.getCurrentClub()).findFirst()
                .orElseThrow();
    }

    private void judges(Club c, int physical, int mental, double patience, double generosity, double balance) {
        Person trainer = StaffRoles.trainerOf(game, c);
        trainer.setJudgement(new StaffJudgement(physical, 12, mental, 10, StaffJudgement.BIAS_PACE, List.of()));
        for (CommitteeMember m : c.getCommittee().getMembers()) {
            m.setPatience(patience);
            m.setGenerosity(generosity);
        }
        c.setClubBalance(BigDecimal.valueOf(balance));
    }

    @Test
    void trainerAndCommitteeDrawTheProfile() {
        judges(club, 22, 5, 0.1, 0.6, 500); // a sprinter's trainer, a committee that wants results
        assertEquals(TrainingProfiles.HARD, TrainingProfiles.choose(game, club));
        judges(club, 6, 22, 0.95, 0.6, 500); // a trainer with a mind for the men, a patient committee
        assertEquals(TrainingProfiles.CAREFUL, TrainingProfiles.choose(game, club));
        judges(club, 12, 10, 0.5, 0.0, 20); // a close-fisted committee, a poor purse
        assertEquals(TrainingProfiles.THRIFTY, TrainingProfiles.choose(game, club));
    }

    @Test
    void theDrawIsSeededAndWithinTheThree() {
        String a = TrainingProfiles.choose(game, club);
        assertEquals(a, TrainingProfiles.choose(game, club));
        Set<String> seen = new HashSet<>();
        for (Club c : ContractManager.uniqueClubs(game)) {
            String p = TrainingProfiles.choose(game, c);
            assertTrue(TrainingProfiles.ALL.contains(p), p);
            seen.add(p);
        }
        assertTrue(seen.size() >= 2, "the clubs differ: " + seen);
    }

    @Test
    void theDayLoopGivesEveryAiClubAProfileOnItsFirstMonday() {
        LocalDateTime day = game.getGameDate();
        while (day.getDayOfWeek() != DayOfWeek.MONDAY) {
            day = day.plusDays(1);
        }
        game.setGameDate(day);
        Training.daily(new TrainingContext(game, DatabaseLoader.getInstance(), application.random(), null), day);
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c == game.getCurrentClub()) {
                assertNull(TrainingProfiles.of(c), "the player's club has none");
            } else {
                assertNotNull(TrainingProfiles.of(c), c.getName());
            }
        }
    }

    @Test
    void aNewTrainerDrawsTheProfileAgain() {
        judges(club, 22, 5, 0.1, 0.6, 500);
        assertTrue(TrainingProfiles.refresh(game, club));
        assertEquals(TrainingProfiles.HARD, TrainingProfiles.of(club));
        assertTrue(!TrainingProfiles.refresh(game, club), "the same trainer keeps his way");
        Long old = club.getTraining().getProfileTrainer();
        com.rndmodgames.futtoboru.data.Profession post = DatabaseLoader.getInstance()
                .getProfessionByDataId(com.rndmodgames.futtoboru.data.Profession.TRAINER);
        Person next = StaffRoles.generate(game, club, post, game.getGameDate(), application.random(), "tr6a-new");
        club.setStaffId(post.getId(), next.getId()); // the committee engaged another man
        assertNotEquals(old, next.getId());
        next.setJudgement(new StaffJudgement(6, 12, 22, 10, StaffJudgement.BIAS_PACE, List.of()));
        for (CommitteeMember m : club.getCommittee().getMembers()) {
            m.setPatience(0.95);
        }
        assertTrue(TrainingProfiles.refresh(game, club), "a new man, a new way");
        assertEquals(TrainingProfiles.CAREFUL, TrainingProfiles.of(club));
        assertEquals(next.getId(), club.getTraining().getProfileTrainer());
    }

    @Test
    void hardWorksMoreAndRestsOnlyWhenWorn() {
        LocalDate day = LocalDate.of(1888, 10, 8);
        double pivot = 70;
        String hard = TrainingProfiles.HARD;
        // a plain recovery week (a little under the pivot): the hard club carries on with the era week
        assertEquals(Training.ERA_WEEK, TrainingProfiles.template(hard, Training.RECOVERY, 66, 20, pivot, day, true, true));
        // badly worn: it rests
        assertEquals(Training.RECOVERY, TrainingProfiles.template(hard, Training.RECOVERY, 50, 20, pivot, day, true, true));
        assertEquals(Training.RECOVERY, TrainingProfiles.template(hard, Training.RECOVERY, 80, 80, pivot, day, true, true));
        // fit men: the cup week's hard sessions on alternate weeks
        int hardWeeks = 0;
        for (int w = 0; w < 10; w++) {
            if (Training.CUP_WEEK.equals(TrainingProfiles.template(hard, Training.ERA_WEEK, 80, 20, pivot,
                    day.plusWeeks(w), true, true))) {
                hardWeeks++;
            }
        }
        assertEquals(5, hardWeeks);
        assertTrue(TrainingProfiles.weekTimes(hard) > TrainingProfiles.weekTimes(null));
        assertEquals(Set.of(TrainingMethods.BATHS, TrainingMethods.DRINK), TrainingProfiles.skipKinds(hard));
    }

    @Test
    void carefulRestsSoonerAndTakesTheSpa() {
        LocalDate day = LocalDate.of(1888, 10, 8);
        String careful = TrainingProfiles.CAREFUL;
        // 74 is over the pivot (no plain rest) but a careful club rests already
        assertEquals(Training.RECOVERY, TrainingProfiles.template(careful, Training.ERA_WEEK, 74, 20, 70, day, true, true));
        assertEquals(Training.RECOVERY, TrainingProfiles.template(careful, Training.ERA_WEEK, 85, 45, 70, day, true, true));
        assertEquals(Training.ERA_WEEK, TrainingProfiles.template(careful, Training.ERA_WEEK, 85, 20, 70, day, true, true));
        assertEquals(AwayVenues.SPA, TrainingProfiles.tierFor(careful, AwayVenues.SEASIDE));
        assertEquals(AwayVenues.INN, TrainingProfiles.tierFor(careful, AwayVenues.INN));
        assertTrue(TrainingProfiles.purseTimes(careful) > 1);
    }

    @Test
    void thriftySpendsLittleAndLeansOnTheCaptain() {
        String thrifty = TrainingProfiles.THRIFTY;
        assertEquals(AwayVenues.INN, TrainingProfiles.tierFor(thrifty, AwayVenues.SPA));
        assertTrue(TrainingProfiles.weekTimes(thrifty) < 1);
        // a rich club: the careful regime costs more than the thrifty one
        club.setClubBalance(BigDecimal.valueOf(150));
        int year = 1888;
        long careful = cost(TrainingMethods.adviceFor(game, club, year, TrainingProfiles.CAREFUL));
        long thr = cost(TrainingMethods.adviceFor(game, club, year, thrifty));
        assertTrue(thr < careful, thr + " v " + careful);
        // the captain takes two sessions a week
        judges(club, 12, 10, 0.5, 0.0, 20);
        TrainingProfiles.refresh(game, club);
        assertEquals(thrifty, TrainingProfiles.of(club));
        assertTrue(club.getTraining().isCaptainDay(1) && club.getTraining().isCaptainDay(3));
        assertEquals(2, club.getTraining().getCaptainDays().size());
    }

    @Test
    void awayPickFollowsTheProfile() {
        club.setClubBalance(BigDecimal.valueOf(100000));
        com.rndmodgames.futtoboru.data.Match tie = new com.rndmodgames.futtoboru.data.Match();
        tie.setId(77L);
        tie.setHomeClubId(club.getId());
        tie.setAwayClubId(game.getCurrentClub().getId());
        tie.setMatchDateTime(game.getGameDate().plusDays(5));
        tie.setMatchType(com.rndmodgames.futtoboru.data.Match.CUP_MATCH);
        String plain = AwayVenues.aiPick(club, tie, 4, 4);
        assertEquals(plain, AwayVenues.aiPick(club, tie, 4, 4, null));
        assertEquals(AwayVenues.INN, AwayVenues.aiPick(club, tie, 4, 4, TrainingProfiles.THRIFTY));
        String careful = AwayVenues.aiPick(club, tie, 4, 4, TrainingProfiles.CAREFUL);
        assertTrue(AwayVenues.tiers().indexOf(AwayVenues.tier(careful)) >= AwayVenues.tiers().indexOf(AwayVenues.tier(plain)));
    }

    private static long cost(Map<String, String> regime) {
        long pence = 0;
        for (String id : regime.values()) {
            pence += TrainingMethods.byId(id).costPence();
        }
        return pence;
    }

    @Test
    void theProfileAndTheSpendSurviveTheSave() {
        ClubTraining t = Training.of(club);
        t.setProfile(TrainingProfiles.CAREFUL, 4242L);
        t.addSpentPence(1234);
        LoadResult back = SaveCodec.decode(SaveCodec.encode(game, "TR6a", LocalDateTime.of(2000, 1, 1, 0, 0)));
        Club c = back.getGame().getClubById(club.getId());
        assertEquals(TrainingProfiles.CAREFUL, c.getTraining().getProfile());
        assertEquals(4242L, c.getTraining().getProfileTrainer());
        assertEquals(1234L, c.getTraining().getSpentPence());
    }

    @Test
    void theBotsVariantIsChosenByName() {
        assertEquals(PlayerBot.TrainingStyle.BALANCED, PlayerBot.TrainingStyle.of(null));
        assertEquals(PlayerBot.TrainingStyle.BALANCED, PlayerBot.TrainingStyle.of("nonsense"));
        assertEquals(PlayerBot.TrainingStyle.LIGHT, PlayerBot.TrainingStyle.of("light"));
        assertEquals(PlayerBot.TrainingStyle.HARD, PlayerBot.TrainingStyle.of(" Hard "));
        String before = System.getProperty("bot.training");
        try {
            System.setProperty("bot.training", "hard");
            assertEquals(PlayerBot.TrainingStyle.HARD, new PlayerBot.Strategy().training);
        } finally {
            if (before == null) {
                System.clearProperty("bot.training");
            } else {
                System.setProperty("bot.training", before);
            }
        }
        assertEquals(PlayerBot.TrainingStyle.BALANCED.days, List.of("rest", "walking", "sprints", "ball-practice", "walking", "rest"));
        assertNotEquals(PlayerBot.TrainingStyle.HARD.intensity, PlayerBot.TrainingStyle.LIGHT.intensity);
    }
}
