package com.rndmodgames.futtoboru.engine.career;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.language.LanguageSkill;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * MGR-11 (D73): a post abroad. Fame discounted by distance (full at home and where he held a post, less in his
 * continent, half in another), months to settle by the language he lacks, the foreign-coach era rule (absent =
 * allowed), and AI men judged by the same rules as the player (D31).
 */
@Tag("slow") // D111: 30 s, over the 2 s of a per-merge test
class AbroadMovesTests extends BaseTest {

    private SaveGame game;
    private Person me;
    private Club home;
    private Club near;
    private Club far;
    private Country nearWas;
    private Country farWas;

    private static Country country(String id) {
        Country c = DatabaseLoader.getInstance().getCountryByDataId(id);
        assertNotNull(c, id);
        return c;
    }

    private static void speaks(Person p, String language, int level) {
        List<LanguageSkill> list = new ArrayList<>(p.getLanguages());
        list.removeIf(s -> language.equals(s.getLanguage()));
        list.add(new LanguageSkill(language, level, level, 0));
        p.setLanguages(list);
    }

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        me = game.getOwner();
        me.setCountry(country("england"));
        me.setReputation(60);
        home = DatabaseLoader.getInstance().getClubByDataId("wolverhampton-wanderers");
        near = DatabaseLoader.getInstance().getClubByDataId("bolton-wanderers");
        far = DatabaseLoader.getInstance().getClubByDataId("everton");
        nearWas = near.getCountry();
        farWas = far.getCountry();
        near.setCountry(country("germany"));
        far.setCountry(country("argentina"));
    }

    @AfterEach
    void restore() {
        near.setCountry(nearWas);
        far.setCountry(farWas);
    }

    @Test
    void fameIsDiscountedByDistance() {
        assertEquals(1.0, AbroadMoves.distanceFactor(game, me, home), "at home in full");
        assertEquals(0.8, AbroadMoves.distanceFactor(game, me, near), 1e-9, "another country of his continent");
        assertEquals(0.5, AbroadMoves.distanceFactor(game, me, far), 1e-9, "another continent");
        assertEquals(60, AbroadMoves.fameAbroad(game, me, home));
        assertEquals(48, AbroadMoves.fameAbroad(game, me, near));
        assertEquals(30, AbroadMoves.fameAbroad(game, me, far));
        assertEquals(30, AbroadMoves.fameShort(game, me, far));
        assertFalse(AbroadMoves.isAbroad(game, me, home));
        assertTrue(AbroadMoves.isAbroad(game, me, far));
    }

    @Test
    void aSpellInTheCountryMakesHisNameKnownThere() {
        Spells.observe(near, me, java.time.LocalDate.of(1888, 9, 8));
        Spells.observe(home, me, java.time.LocalDate.of(1890, 9, 8));
        assertEquals(1.0, AbroadMoves.distanceFactor(game, me, near), "he held a post in Germany");
        // and his spell in Europe brings no nearer a club in South America
        assertEquals(0.5, AbroadMoves.distanceFactor(game, me, far), 1e-9);
    }

    @Test
    void theLanguageHeLacksGivesMonthsToSettle() {
        me.setLanguages(new ArrayList<>());
        assertEquals(0, AbroadMoves.settleMonths(me, home), "English at an English club");
        assertEquals(9, AbroadMoves.settleMonths(me, near), "no German: three levels short of the target, 3 months each");
        speaks(me, "german", 2);
        assertEquals(3, AbroadMoves.settleMonths(me, near), "a little German: one level short");
        speaks(me, "german", 3);
        assertEquals(0, AbroadMoves.settleMonths(me, near), "German enough: settled at once");
    }

    @Test
    void theWhyLineSaysNameAndMonthsAbroadAndNothingAtHome() {
        me.setLanguages(new ArrayList<>());
        assertNull(AbroadMoves.line(game, me, home), "nothing to say at home");
        String line = AbroadMoves.line(game, me, near);
        assertNotNull(line);
        assertTrue(line.contains("Germany"), line);
        assertTrue(line.contains("German"), line);
        assertTrue(line.contains("9"), "months to settle: " + line);
        assertFalse(line.contains("mgr11_"), "no raw key: " + line);
    }

    @Test
    void theForeignCoachRuleAllowsWhenAbsentAndRefusesWhenSetOff() {
        String base = "{\"date\":\"1888-09-08\",\"parameters\":{\"league\":{\"foreignCoaches\":true}}}";
        String events = "[{\"id\":\"test-no-foreign-coaches\",\"kind\":\"rule\",\"authority\":\"test\","
                + "\"announced\":\"1900-01-01\",\"effective\":\"1900-06-01\",\"scope\":{\"countries\":[\"germany\"]},"
                + "\"effects\":[{\"param\":\"league.foreignCoaches\",\"op\":\"set\",\"value\":false}],"
                + "\"message\":{\"key\":\"era.test-no-foreign-coaches\"}}]";
        EraProfile p = EraProfile.parse(base, List.of(events));
        java.time.LocalDate after = java.time.LocalDate.of(1901, 1, 1);
        assertFalse(AbroadMoves.foreignCoachesAllowed(p.scoped(after, "germany", null, null)), "Germany bars them");
        assertTrue(AbroadMoves.foreignCoachesAllowed(p.scoped(after, "italy", null, null)), "Italy does not");
        assertTrue(AbroadMoves.foreignCoachesAllowed(p.scoped(java.time.LocalDate.of(1899, 1, 1), "germany", null,
                null)), "before the rule");
        EraProfile none = EraProfile.parse("{\"date\":\"1888-09-08\",\"parameters\":{\"league\":{}}}", List.of());
        assertTrue(AbroadMoves.foreignCoachesAllowed(none.baseline()), "rule absent = allowed");
        assertTrue(AbroadMoves.foreignCoachesAllowed(null));
        // with the shipped data no country has the rule: a foreign man may be appointed anywhere
        assertTrue(AbroadMoves.isForeign(me, near));
        assertFalse(AbroadMoves.isForeign(me, home));
        assertTrue(AbroadMoves.mayAppoint(game, me, near));
    }

    @Test
    void anAiManIsJudgedByTheSameRules() {
        Person ai = new Person();
        ai.setCountry(country("england"));
        ai.setReputation(60);
        ai.setCurrentClubId(home.getId());
        assertEquals(AbroadMoves.fameAbroad(game, me, far), AbroadMoves.fameAbroad(game, ai, far));
        assertEquals(AbroadMoves.settleMonths(me, near), AbroadMoves.settleMonths(ai, near));
        // an AI man serving in Germany is known there, and heard less in England
        Person german = new Person();
        german.setCountry(country("germany"));
        german.setReputation(60);
        german.setCurrentClubId(near.getId());
        assertEquals(60, AbroadMoves.fameAbroad(game, german, near));
        assertEquals(48, AbroadMoves.fameAbroad(game, german, home));
        assertTrue(AbroadMoves.isForeign(german, home));
    }
}
