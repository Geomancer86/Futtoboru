package com.rndmodgames.futtoboru.engine.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.PlayerBot;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * TR-6b: the hard week is a fair trade, not a cliff (placeholder bounds, D30): its injury risk and fatigue sit within
 * a plausible band of the balanced week's, light is the freshest, and the hard bot really spends on its regime.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class TrainingTradeOffTests extends BaseTest {

    private static TrainingRules rules() {
        return TrainingRules.of(DatabaseLoader.getInstance());
    }

    /** a man's fatigue after {@code weeks} of the era plan (Mon rest, Tue walk, Wed sprints, Thu ball, Fri walk, Sat match) */
    private static double steadyFatigue(String intensity, int weeks) {
        double strain = rules().intensity(intensity).injury();
        Player p = new Player();
        LocalDate day = LocalDate.of(1888, 9, 3); // a Monday
        for (int w = 0; w < weeks; w++) {
            Fatigue.restDay(p, day);
            Fatigue.trainingDay(p, day, strain);
            Fatigue.trainingDay(p, day, strain * Fatigue.SPRINT_LOAD);
            Fatigue.trainingDay(p, day, strain);
            Fatigue.trainingDay(p, day, strain);
            Fatigue.afterMatch(null, p, day);
            Fatigue.restDay(p, day);
            day = day.plusDays(7);
        }
        return Fatigue.of(p);
    }

    @Test
    void hardInjuryRiskStaysNearBalanced() {
        TrainingRules r = rules();
        double hard = r.intensity("hard").injury();
        double normal = r.intensity("normal").injury();
        double light = r.intensity("light").injury();
        assertTrue(light < normal && normal < hard, "light < normal < hard");
        assertTrue(hard <= 1.7 * normal, "hard risk " + hard + " v normal " + normal);
        assertTrue(hard > 1.2 * normal, "hard still costs: " + hard);
    }

    @Test
    void hardFatigueIsWornButNotNearTheCeiling() {
        double light = steadyFatigue("light", 20);
        double normal = steadyFatigue("normal", 20);
        double hard = steadyFatigue("hard", 20);
        System.out.println("TR-6b steady fatigue light " + light + " normal " + normal + " hard " + hard);
        assertTrue(light < normal && normal < hard, "ordered: " + light + " " + normal + " " + hard);
        assertTrue(hard < 60, "hard fatigue " + hard);
        assertTrue(hard >= Fatigue.CUTS[1], "hard still tires the men: " + hard);
    }

    @Test
    void hardGainsMoreThanLight() {
        TrainingRules r = rules();
        assertTrue(r.intensity("hard").condition() > r.intensity("normal").condition());
        assertTrue(r.intensity("light").condition() < r.intensity("normal").condition());
        assertTrue(r.intensity("hard").trainedShare() > r.intensity("normal").trainedShare());
    }

    @Test
    void theHardBotFollowsTheKindsThatCostMoney() {
        PlayerBot.TrainingStyle hard = PlayerBot.TrainingStyle.HARD;
        assertTrue(hard.methods.contains(TrainingMethods.BATHS) && hard.methods.contains(TrainingMethods.TABLE),
                "" + hard.methods);
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        StaffRoles.ensure(game, game.getGameDate(), application.random());
        Club club = game.getCurrentClub();
        club.setClubBalance(BigDecimal.valueOf(800));
        int year = game.getGameDate().getYear();
        long pence = 0;
        for (Map.Entry<String, String> e : TrainingMethods.adviceFor(game, club, year).entrySet()) {
            if (hard.methods.contains(e.getKey())) {
                pence += (long) TrainingMethods.byId(e.getValue()).costPence() * TrainingMethods.squadSize(club);
            }
        }
        assertTrue(pence > 0, "the hard bot's regime costs something when the purse allows it");
        assertEquals("spa", hard.week);
    }
}
