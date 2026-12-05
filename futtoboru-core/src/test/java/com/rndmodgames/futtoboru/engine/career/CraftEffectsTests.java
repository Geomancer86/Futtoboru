package com.rndmodgames.futtoboru.engine.career;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;

/** CAREER-04b: the skills matter, small, centred on the start level, the same for any secretary, nothing drawn. */
class CraftEffectsTests {

    private static Person man(int negotiating, int press, int physical) {
        Person p = new Person();
        p.setName("Tom");
        p.setLastname("Watson");
        p.setBirthDate(LocalDateTime.of(1859, 3, 1, 0, 0));
        p.setJudgement(new StaffJudgement(physical, 6, 6, 6, StaffJudgement.BIAS_LOCAL, List.of()));
        p.craft().setNegotiating(negotiating);
        p.craft().setPress(press);
        return p;
    }

    @Test
    void aBetterHandAtTermsAddsAndAGreenOneTakesAway() {
        assertEquals(0, CraftEffects.handTerm(man(6, 6, 6)), 1e-12, "the start level moves nothing");
        assertEquals(0, CraftEffects.handTerm(null), 1e-12);
        assertTrue(CraftEffects.handTerm(man(15, 6, 6)) > CraftEffects.handTerm(man(10, 6, 6)));
        assertTrue(CraftEffects.handTerm(man(10, 6, 6)) > 0);
        assertTrue(CraftEffects.handTerm(man(3, 6, 6)) < 0);
        assertNull(CraftEffects.handWhy(0.004), "too small to name");
        assertTrue(CraftEffects.handWhy(CraftEffects.handTerm(man(15, 6, 6))).startsWith("craft_effect_hand_good|"));
        assertTrue(CraftEffects.handWhy(CraftEffects.handTerm(man(3, 6, 6))).startsWith("craft_effect_hand_poor|"));
    }

    @Test
    void praiseLandsHarderAndABlowSofterWithPressHandling() {
        assertEquals(1, CraftEffects.pressFactor(man(6, 6, 6), 4), 1e-12);
        assertEquals(1, CraftEffects.pressFactor(null, 4), 1e-12);
        assertTrue(CraftEffects.pressFactor(man(6, 16, 6), 4) > CraftEffects.pressFactor(man(6, 10, 6), 4));
        assertTrue(CraftEffects.pressFactor(man(6, 16, 6), 4) > 1);
        assertTrue(CraftEffects.pressFactor(man(6, 16, 6), -6) < 1, "a blow softens");
        assertTrue(CraftEffects.pressFactor(man(6, 3, 6), -6) > 1, "a green hand makes it worse");
        assertEquals("craft_effect_press_good", CraftEffects.pressWhy(1.3));
        assertNull(CraftEffects.pressWhy(1.0));
    }

    @Test
    void aSecretaryIsTheSameFunctionWhoeverHeIs() {
        // no player-only branch: the same numbers for the same skills, whatever else he is
        assertEquals(CraftEffects.handTerm(man(12, 6, 6)), CraftEffects.handTerm(man(12, 20, 20)), 1e-12);
        assertEquals(CraftEffects.pressFactor(man(3, 12, 6), 4), CraftEffects.pressFactor(man(20, 12, 20), 4), 1e-12);
    }

    @Test
    void aLearnedEyeNarrowsEveryRangeHeGives() {
        Person p = man(6, 6, 6);
        double before = Perception.sigma(Perception.skill(p.getJudgement(), Perception.Group.PHYSICAL),
                Perception.Group.PHYSICAL, false, 90);
        CraftLearning.setLevel(p, CraftLearning.PHYSICAL, 12);
        double after = Perception.sigma(Perception.skill(p.getJudgement(), Perception.Group.PHYSICAL),
                Perception.Group.PHYSICAL, false, 90);
        assertTrue(after < before);
    }

    @Test
    void sayingTheSameLineTwiceKeepsOne() {
        Person p = man(15, 6, 6);
        String line = CraftEffects.handWhy(0.036);
        CraftEffects.say(p, line);
        CraftEffects.say(p, line);
        CraftEffects.say(p, null);
        assertEquals(1, CraftLearning.whyLines(p, 5).size());
    }
}
