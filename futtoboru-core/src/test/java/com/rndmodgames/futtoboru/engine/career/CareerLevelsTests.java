package com.rndmodgames.futtoboru.engine.career;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.SecretaryCraft;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SUCC-17 (D83 Q-11): the XP/level model of the player's man. The curve is the placeholder rows of
 * {@code succession.json} (levels start at 3, 4, 5, 6, 8, 10, 12, 14, 17, 20, 23 points; 100 XP a point). The country
 * and year below only pick succession rows (test data, not game code).
 */
class CareerLevelsTests {

    private static final Inheritance.Rules RULES = new Inheritance.Rules("england", 1888, "retired", 10, 2, "english",
            6);

    @Test
    void levelsAndXpFollowTheCurveAtItsThresholds() {
        assertEquals(11, CareerLevels.maxLevel());
        assertEquals(100, CareerLevels.perPoint(), 1e-9);
        assertEquals(1, CareerLevels.levelOf(3));
        assertEquals(2, CareerLevels.levelOf(4));
        assertEquals(4, CareerLevels.levelOf(7), "7 is still level 4 (5 starts at 8)");
        assertEquals(5, CareerLevels.levelOf(8));
        assertEquals(8, CareerLevels.levelOf(16));
        assertEquals(9, CareerLevels.levelOf(17));
        assertEquals(10, CareerLevels.levelOf(22));
        assertEquals(11, CareerLevels.levelOf(23));

        CareerLevels.SkillLevel s = CareerLevels.of("press", 8, 0.5);
        assertEquals(5, s.level());
        assertEquals(550, s.xp(), "(8 - 3 + 0.5) x 100");
        assertEquals(500, s.levelXp());
        assertEquals(700, s.nextXp(), "level 6 at 10 points");
        assertEquals(50, s.into());
        assertEquals(150, s.toNext());
        assertEquals(0.25, s.fraction(), 1e-9);

        CareerLevels.SkillLevel just = CareerLevels.of("press", 7, 0.99);
        assertEquals(4, just.level(), "the part of a point never crosses a level");
        assertEquals(1, just.toNext());

        CareerLevels.SkillLevel top = CareerLevels.of("press", 23, 0.7);
        assertTrue(top.top());
        assertEquals(2000, top.xp(), "no part of a point at the top");
        assertEquals(0, top.toNext());
        assertEquals(1, top.fraction(), 1e-9);
    }

    @Test
    void managerXpSumsTheSkillsHeHas() {
        Person p = new Person();
        p.craft(); // negotiating 6, administration 8, press 6, tactics 6
        assertEquals(300 + 500 + 300 + 300, CareerLevels.managerXp(p), "no judgement: the desk only");
        p.setJudgement(new StaffJudgement(5, 5, 5, 5, null, List.of()));
        p.craft().getProgress().put(CraftLearning.PRESS, 0.25);
        assertEquals(1400 + 25 + 4 * 200, CareerLevels.managerXp(p));
        assertEquals(8, CareerLevels.levels(p).size());
    }

    @Test
    void aLevelUpWritesOneInboxLineForThePlayerAndNoneForAnAiMan() {
        SaveGame game = new SaveGame();
        Person me = crossing(1L);
        Person ai = crossing(2L);
        Person slow = crossing(3L);
        slow.craft().setNegotiating(8); // 8 -> 9 stays level 5
        game.setOwner(me);
        game.setAllPersons(new ArrayList<>(List.of(me, ai)));
        List<Message> sent = new ArrayList<>();
        MessageManager inbox = new MessageManager(null) {
            @Override
            public void deliverMessage(Message message) {
                sent.add(message);
            }
        };
        LocalDate monday = LocalDate.of(1888, 9, 3);
        assertEquals(DayOfWeek.MONDAY, monday.getDayOfWeek());
        CraftLearning.weekly(game, monday, inbox);
        assertEquals(8, me.craft().getNegotiating());
        assertEquals(8, ai.craft().getNegotiating(), "the AI man grows by the same numbers");
        assertEquals(1, sent.size(), "one line, the player's man only");
        assertEquals(CareerLevels.MSG_LEVEL_UP, sent.get(0).getMessageType());

        sent.clear();
        game.setOwner(slow);
        game.setAllPersons(new ArrayList<>(List.of(slow)));
        CraftLearning.weekly(game, monday.plusWeeks(1), inbox);
        assertEquals(9, slow.craft().getNegotiating());
        assertTrue(sent.isEmpty(), "a point inside a level is no level-up");
    }

    /** a man one push short of 8 negotiating (level 4 to 5) */
    private static Person crossing(long id) {
        Person p = new Person();
        p.setId(id);
        SecretaryCraft c = p.craft();
        c.setNegotiating(7);
        c.getProgress().put(CraftLearning.NEGOTIATING, 0.95);
        c.getPractice().put(CraftLearning.NEGOTIATING, 10.0);
        return p;
    }

    @Test
    void previewShowsTheLevelsAndXpAnHeirKeepsAndAStrangerLoses() {
        Person old = new Person();
        old.setReputation(80);
        old.craft().setNegotiating(18); // level 9, 1500 XP
        old.craft().getProgress().put(CraftLearning.NEGOTIATING, 0.8); // 1580 XP

        Inheritance.Preview heir = Inheritance.preview(old, fresh(), Inheritance.HEIR, RULES);
        CareerLevels.LevelPass h = heir.level(CraftLearning.NEGOTIATING);
        assertEquals(9, h.oldLevel());
        assertEquals(4, h.ownLevel(), "6 points");
        assertEquals(5, h.keptLevel(), "6 + floor(0.3 x 12) = 9 points");
        assertEquals(4, h.levelsLost());
        assertEquals(1580, h.oldXp());
        assertEquals(624, h.keptXp(), "9 points and 0.24 of the next");
        assertEquals(956, h.lostXp());
        assertEquals(900, h.relearnXp(), "nine points in the pool");
        assertEquals(56, h.goneXp());

        Inheritance.Preview stranger = Inheritance.preview(old, fresh(), Inheritance.STRANGER, RULES);
        CareerLevels.LevelPass s = stranger.level(CraftLearning.NEGOTIATING);
        assertEquals(4, s.keptLevel(), "his own level only");
        assertEquals(5, s.levelsLost());
        assertEquals(300, s.keptXp());
        assertEquals(1280, s.lostXp());
        assertEquals(0, s.relearnXp(), "no pool");
        assertEquals(1280, s.goneXp());
    }

    private static Person fresh() {
        Person p = new Person();
        p.setReputation(40);
        p.craft();
        return p;
    }
}
