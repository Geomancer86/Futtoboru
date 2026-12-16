package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Kin;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.SuccessionOffer;
import com.rndmodgames.futtoboru.engine.career.CraftLearning;
import com.rndmodgames.futtoboru.engine.career.FamilyLife;
import com.rndmodgames.futtoboru.engine.career.Heirs;
import com.rndmodgames.futtoboru.engine.career.Inheritance;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.generators.NameSex;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SUCC-06 (D83 Q-1, Q-6): the schooling letter of a child seeds his start profile; the owner's family gives heir cards
 * (daughters always, labelled in Historical mode); an heir under the data's minimum age carries a penalty and its why line.
 */
@Tag("slow") // D111: 18 s, over the 2 s of a per-merge test
class HeirCardTests extends JobGameTestBase {

    private RandomSource root;
    private LocalDate today;

    @BeforeEach
    void setUp() {
        root = Futtoboru.randomOf(application);
        game.setGameDate(game.getGameDate().withDayOfMonth(1));
        today = game.getGameDate().toLocalDate();
        owner.setReputation(90);
        owner.setBirthDate(game.getGameDate().minusYears(70).minusDays(10));
    }

    private Kin child(String name, NameSex sex, int age, String path) {
        Kin k = new Kin(Kin.CHILD, name, "Watson", today.minusYears(age).minusDays(30), sex);
        k.setSchooling(path);
        owner.family().getChildren().add(k);
        return k;
    }

    private List<SuccessionChoices.Choice> heirs() {
        Succession.offer(game, SuccessionOffer.RETIRED, false);
        List<SuccessionChoices.Choice> out = new ArrayList<>();
        for (SuccessionChoices.Choice c : SuccessionChoices.all(game, root)) {
            if (Inheritance.HEIR.equals(c.kind())) {
                out.add(c);
            }
        }
        return out;
    }

    @Test
    void theSchoolingLetterComesAtTheLeavingAgeAndTheChoiceIsKept() {
        Kin boy = new Kin(Kin.CHILD, "Harry", "Watson", LocalDate.of(1876, 6, 10), NameSex.MALE);
        owner.family().getChildren().add(boy);
        game.setGameDate(LocalDate.of(1888, 6, 9).atStartOfDay());
        FamilyLife.daily(game, LocalDateTime.of(1888, 6, 9, 0, 0), null);
        assertNull(boy.getSchoolingLetterId(), "eleven: no letter yet");
        FamilyLife.daily(game, LocalDateTime.of(1888, 6, 10, 0, 0), null);
        assertNotNull(boy.getSchoolingLetterId());
        Message letter = null;
        for (Message m : game.getAllMessages()) {
            if (FamilyLife.MSG_SCHOOLING.equals(m.getMessageType())) {
                letter = m;
            }
        }
        assertNotNull(letter);
        assertTrue(letter.getPlainTextMessage().contains("Why:"), "a why line");
        for (String path : Heirs.PATHS) {
            assertTrue(letter.getPlainTextMessage().contains(LanguageModLoader.getValue(FamilyLife.schoolingButtonKey(path))));
        }
        assertFalse(FamilyLife.schoolingAnswered(game, letter));
        assertTrue(FamilyLife.chooseSchooling(game, letter, Heirs.TRADE));
        assertEquals(Heirs.TRADE, boy.getSchooling());
        assertTrue(FamilyLife.schoolingAnswered(game, letter));
        assertFalse(FamilyLife.chooseSchooling(game, letter, Heirs.GRAMMAR), "one answer");
    }

    @Test
    void anUnansweredLetterLapsToTheGroundStaff() {
        Kin boy = new Kin(Kin.CHILD, "Harry", "Watson", LocalDate.of(1876, 6, 10), NameSex.MALE);
        owner.family().getChildren().add(boy);
        FamilyLife.daily(game, LocalDateTime.of(1888, 6, 10, 0, 0), null);
        FamilyLife.daily(game, LocalDateTime.of(1888, 8, 1, 0, 0), null);
        assertEquals(Heirs.GROUND_STAFF, boy.getSchooling());
    }

    @Test
    void theSchoolingChoiceChangesTheChildsStartingSkills() {
        Person club = seeded(Heirs.GROUND_STAFF);
        Person trade = seeded(Heirs.TRADE);
        Person grammar = seeded(Heirs.GRAMMAR);
        assertTrue(CraftLearning.level(club, CraftLearning.PHYSICAL) > CraftLearning.level(trade, CraftLearning.PHYSICAL));
        assertTrue(club.getDressingRoom() > trade.getDressingRoom());
        assertTrue(CraftLearning.level(trade, CraftLearning.NEGOTIATING) > CraftLearning.level(club, CraftLearning.NEGOTIATING));
        assertTrue(CraftLearning.level(grammar, CraftLearning.PRESS) > CraftLearning.level(trade, CraftLearning.PRESS));
        assertTrue(Heirs.trustBonus(club, "england", 1888) > 0);
        assertEquals(0, Heirs.trustBonus(trade, "england", 1888));
    }

    private Person seeded(String path) {
        Person man = new Person();
        Heirs.seed(man, path, "england", 1888);
        return man;
    }

    @Test
    void aMarriedOwnerWithASonAndADaughterGetsTwoHeirCardsTheDaughtersLabelled() {
        owner.family().setSpouse(new Kin(Kin.SPOUSE, "Ann", "Watson", today.minusYears(40), NameSex.FEMALE));
        child("Harry", NameSex.MALE, 25, Heirs.GROUND_STAFF);
        child("Mary", NameSex.FEMALE, 23, Heirs.GRAMMAR);
        List<SuccessionChoices.Choice> cards = heirs();
        assertEquals(2, cards.size());
        String label = LanguageModLoader.getValue("succession_heir_not_historical");
        SuccessionChoices.Choice son = null;
        SuccessionChoices.Choice daughter = null;
        for (SuccessionChoices.Choice c : cards) {
            if (c.man().getName().equals("Mary")) {
                daughter = c;
            } else {
                son = c;
            }
        }
        assertNotNull(son);
        assertNotNull(daughter);
        assertTrue(daughter.title(game).contains(label), daughter.title(game));
        assertFalse(son.title(game).contains(label));
        assertEquals(Heirs.GRAMMAR, daughter.man().getSchooling());
        // Sandbox: the daughter is allowed and not labelled
        game.getWorld().put(WorldOptions.WORLD_MODE, "sandbox");
        game.setSuccession(null);
        for (SuccessionChoices.Choice c : heirs()) {
            assertFalse(c.title(game).contains(label));
        }
    }

    @Test
    void aSixteenYearOldHeirCarriesThePenaltyAndItsWhyLine() {
        Kin boy = child("Tom", NameSex.MALE, 16, null);
        List<SuccessionChoices.Choice> cards = heirs();
        assertEquals(1, cards.size());
        SuccessionChoices.Choice card = cards.get(0);
        Person man = card.man();
        String why = Succession.youngHeirLine(game, man, Inheritance.HEIR);
        assertNotNull(why);
        assertTrue(card.details(game).contains(why), "the card shows the why line");
        Inheritance.Preview plain = Inheritance.preview(owner, man, Inheritance.HEIR, Succession.previewRules(game, man));
        Inheritance.Preview shown = Succession.preview(game, man, Inheritance.HEIR);
        assertEquals(plain.committeeTrust() * 50 / 100 - 5, shown.committeeTrust());
        assertTrue(shown.fans() < plain.fans() || plain.fans() <= 0, "fan standing is lower");
        // an adult heir has none
        owner.family().getChildren().clear();
        child("Tom", NameSex.MALE, 25, null);
        game.setSuccession(null);
        SuccessionChoices.Choice adult = heirs().get(0);
        assertNull(Succession.youngHeirLine(game, adult.man(), Inheritance.HEIR));
        // and no heir card for a child under the youngest age
        owner.family().getChildren().clear();
        child("Baby", NameSex.MALE, 5, null);
        game.setSuccession(null);
        assertTrue(heirs().isEmpty());
        assertNotNull(boy);
    }
}
