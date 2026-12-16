package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.messages.PressRelations.Stance;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** PRESS-01: what the secretary tells a paper moves its relation, the terraces and the committee; AI clubs the same. */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class PressRelationsTests extends BaseTest {

    /** a Monday, and the first Monday of a month */
    private static final LocalDateTime MONDAY = LocalDateTime.of(1888, 10, 1, 9, 0);

    private EngineTestWorld world;
    private Club mine;
    private Club ai;
    private Press.Paper paper;
    private PressRules rules;

    private static Club withCommittee(Club club, double patience) {
        ClubCommittee c = new ClubCommittee();
        c.setConfidence(50);
        CommitteeMember president = new CommitteeMember();
        president.setName("A.");
        president.setLastname("Chairman");
        president.setRole(CommitteeMember.PRESIDENT);
        president.setPatience(patience);
        president.setGenerosity(0.5);
        c.getMembers().add(president);
        club.setCommittee(c);
        return club;
    }

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 3);
        mine = withCommittee(world.club(0), 0.5);
        ai = withCommittee(world.club(1), 0.2);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
        paper = new Press.Paper("lancashire-post", "The Lancashire Post", "", List.of(), "sober", "newsprint", "heavy",
                "heading", "center", 1, "plain", List.of(), List.of(), 0, List.of(), List.of(), List.of(), List.of(),
                List.of());
        rules = PressRules.defaults();
    }

    @Test
    void aStatementMovesTheRelationTheTerracesAndTheCommittee() {
        assertTrue(PressRelations.give(mine, paper, PressRelations.PRAISE_MEN, MONDAY, rules));
        double attention = 1 + (com.rndmodgames.futtoboru.engine.club.ClubStature.of(mine) - 1) * 0.25;
        int praised = (int) Math.round(4 * attention);
        assertEquals(praised, PressRelations.relation(mine, paper.id()));
        assertEquals(51, mine.getSupporters().getMood());
        assertEquals(50, mine.getCommittee().getConfidence());

        assertTrue(PressRelations.give(mine, paper, PressRelations.BLAME_REFEREE, MONDAY.plusDays(7), rules));
        assertEquals(praised + (int) Math.round(-6 * attention), PressRelations.relation(mine, paper.id()));
        assertEquals(53, mine.getSupporters().getMood());
        assertEquals(49, mine.getCommittee().getConfidence());
        assertEquals(1, PressRelations.needled(mine, paper.id()));
    }

    @Test
    void aPractisedHandMakesPraiseLandHarderAndSaysWhy() {
        world.game.getOwner().craft().setPress(20);
        assertTrue(PressRelations.give(world.game, mine, paper, PressRelations.PRAISE_MEN, MONDAY, rules));
        double attention = 1 + (com.rndmodgames.futtoboru.engine.club.ClubStature.of(mine) - 1) * 0.25;
        assertTrue(PressRelations.relation(mine, paper.id()) >= (int) Math.round(4 * attention));
        assertEquals(1, world.game.getOwner().craft().getWhy().size());
        assertEquals("craft_effect_press_good", world.game.getOwner().craft().getWhy().get(0));
        // the same call with no game is the old behaviour
        assertTrue(PressRelations.give(ai, paper, PressRelations.PRAISE_MEN, MONDAY, rules));
    }

    @Test
    void onceAWeekAtMost() {
        assertNull(PressRelations.whyNot(mine, MONDAY, rules));
        assertTrue(PressRelations.give(mine, paper, PressRelations.PROMISE_BETTER, MONDAY, rules));
        assertEquals("press_this_week", PressRelations.whyNot(mine, MONDAY.plusDays(3), rules));
        int before = PressRelations.relation(mine, paper.id());
        assertFalse(PressRelations.give(mine, paper, PressRelations.PRAISE_MEN, MONDAY.plusDays(3), rules));
        assertEquals(before, PressRelations.relation(mine, paper.id()), "a refused statement changes nothing");
        assertNull(PressRelations.whyNot(mine, MONDAY.plusDays(7), rules));
        assertFalse(PressRelations.give(mine, paper, "shout", MONDAY.plusDays(7), rules), "unknown statement");
    }

    @Test
    void aBiggerClubIsWatchedMoreClosely() {
        mine.setStature(5.0);
        ai.setStature(95.0);
        PressRelations.give(mine, paper, PressRelations.LEAK_RUMOUR, MONDAY, rules);
        PressRelations.give(ai, paper, PressRelations.LEAK_RUMOUR, MONDAY, rules);
        assertTrue(PressRelations.relation(ai, paper.id()) > PressRelations.relation(mine, paper.id()));
        assertEquals(6, PressRelations.relation(mine, paper.id()));
        assertEquals(Math.round(6 * (1 + 4 * 0.25)), PressRelations.relation(ai, paper.id()));
    }

    @Test
    void aPaperPutOutOftenTurnsSharpAndOneWonRoundTurnsSoft() {
        assertEquals(Stance.PLAIN, PressRelations.stance(mine, paper.id(), rules));
        LocalDateTime day = MONDAY;
        for (int i = 0; i < 3; i++) {
            PressRelations.give(mine, paper, PressRelations.NO_COMMENT, day, rules);
            day = day.plusDays(7);
        }
        // three snubs: relation only -4 or so, yet the paper has been put out three times
        assertTrue(PressRelations.relation(mine, paper.id()) > -rules.getInt(PressRules.SHARP_AT));
        assertEquals(Stance.SHARP, PressRelations.stance(mine, paper.id(), rules));
        for (int i = 0; i < 6; i++) {
            PressRelations.give(mine, paper, PressRelations.LEAK_RUMOUR, day, rules);
            day = day.plusDays(7);
        }
        assertEquals(Stance.SOFT, PressRelations.stance(mine, paper.id(), rules));
        assertEquals("press_relation_5", PressRelations.relationKey(100));
        assertEquals("press_relation_1", PressRelations.relationKey(-100));
    }

    @Test
    void aSourPaperWritesSharpLinesAboutADefeatAndAWarmOneGoesEasy() {
        PressRelations.give(mine, paper, PressRelations.BLAME_REFEREE, MONDAY, rules);
        assertEquals(Stance.PLAIN, PressRelations.stance(mine, paper.id(), rules));
        mine.getCommittee().press().entry(paper.id()).setRelation(-40);
        assertEquals(Stance.SHARP, PressRelations.stance(mine, paper.id(), rules));
        mine.getCommittee().press().entry(paper.id()).setRelation(40);
        mine.getCommittee().press().entry(paper.id()).setNeedled(0);
        assertEquals(Stance.SOFT, PressRelations.stance(mine, paper.id(), rules));
    }

    @Test
    void anAiSecretaryFollowsTheCharacterOfHisPresident() {
        assertEquals(PressRelations.BLAME_REFEREE, PressRelations.aiStatement(ai, rules));
        withCommittee(ai, 0.9);
        assertEquals(PressRelations.PRAISE_MEN, PressRelations.aiStatement(ai, rules));
        withCommittee(ai, 0.5);
        assertEquals(PressRelations.PROMISE_BETTER, PressRelations.aiStatement(ai, rules));
    }

    @Test
    void anAiClubSpeaksOnTheFirstMondayUnderTheSameWeekRuleAndTheManagedClubIsLeftAlone() {
        Press press = Press.of(List.of(paper));
        int given = PressRelations.aiWeekly(world.game, press, MONDAY, rules);
        assertTrue(given >= 1);
        assertEquals(0, PressRelations.relation(mine, paper.id()), "the player's club speaks for itself");
        assertTrue(PressRelations.relation(ai, paper.id()) < 0, "a blunt man blames the referee");
        assertEquals(1, PressRelations.needled(ai, paper.id()));
        // not on a Tuesday, not after the first week of the month, not twice in a week
        assertEquals(0, PressRelations.aiWeekly(world.game, press, MONDAY.plusDays(1), rules));
        assertEquals(0, PressRelations.aiWeekly(world.game, press, MONDAY.plusDays(14), rules));
        assertEquals("press_this_week", PressRelations.whyNot(ai, MONDAY.plusDays(3), rules));
        // every Monday a relation drifts a point towards nothing
        int before = PressRelations.relation(ai, paper.id());
        PressRelations.aiWeekly(world.game, press, MONDAY.plusDays(21), rules);
        assertEquals(before + 1, PressRelations.relation(ai, paper.id()));
    }

    @Test
    void theRelationSurvivesASave() {
        PressRelations.give(mine, paper, PressRelations.PRAISE_MEN, MONDAY, rules);
        mine.getCommittee().setAdmissionPercent(120);
        String text = SaveCodec.encode(world.game, "PRESS-01", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        Club back = loaded.getGame().getCurrentClub();
        assertNotNull(back);
        assertEquals(PressRelations.relation(mine, paper.id()), PressRelations.relation(back, paper.id()));
        assertEquals(PressRelations.PRAISE_MEN, back.getCommittee().getPress().getLastStatement());
        assertEquals(MONDAY, back.getCommittee().getPress().getLastOn());
        assertEquals(120, back.getCommittee().getAdmissionPercent());
    }

    @Test
    void anOldSaveWithNoPressBookReadsAsNoStanding() {
        ClubCommittee old = new ClubCommittee();
        assertNull(old.getPress());
        assertEquals(100, old.getAdmissionPercent());
        mine.setCommittee(old);
        assertEquals(0, PressRelations.relation(mine, paper.id()));
        assertEquals(Stance.PLAIN, PressRelations.stance(mine, paper.id(), rules));
    }

    @Test
    void theShippedNumbersArePlaceholdersTheCodeDefaultsMatch() {
        GameData data = GameData.loadDefault();
        PressRules shipped = PressRules.from(data);
        PressRules defaults = PressRules.defaults();
        for (String id : List.of(PressRules.SHARP_AT, PressRules.SOFT_AT, PressRules.NEEDLES_SHARP,
                PressRules.ATTENTION_PER_BAND, PressRules.WEEK_DAYS, PressRules.ADMISSION_STEP,
                PressRules.TRAINER_RISE, PressRules.FAMOUS_GUARANTEE, PressRules.HARD_ADMISSION)) {
            assertEquals(defaults.get(id), shipped.get(id), id);
        }
        for (String s : PressRelations.STATEMENTS) {
            assertEquals(defaults.move(s)[0], shipped.move(s)[0], s);
            assertEquals(defaults.move(s)[2], shipped.move(s)[2], s);
        }
        long tagged = data.all(GameData.COMMITTEE_RULE).stream()
                .filter(r -> r.id().startsWith("press-") || r.id().startsWith("motion-"))
                .filter(r -> "placeholder".equals(r.str("confidence"))).count();
        assertTrue(tagged >= 30, "every press and motion number is tagged placeholder: " + tagged);
    }
}
