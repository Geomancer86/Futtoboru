package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.PressBook;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.career.CraftLearning;
import com.rndmodgames.futtoboru.engine.career.CraftRates;
import com.rndmodgames.futtoboru.engine.career.DressingRoom;
import com.rndmodgames.futtoboru.engine.records.Career;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.system.save.SaveSummary;

/** DIFF-04 (D67 Q5): the RPG picks: each wired benefit and cost, fixed, Custom only, milestones, the record, saves. */
@Tag("slow") // D111: 54 s, over the 2 s of a per-merge test
class RpgPicksTests extends BaseTest {

    private static final LocalDateTime AT = LocalDateTime.of(1888, 9, 1, 0, 0);
    private SaveGame game;
    private Person owner;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        owner = game.getOwner();
        owner.setReputation(50);
        owner.setJudgement(new StaffJudgement(10, 10, 10, 10, StaffJudgement.BIAS_LOCAL, List.of()));
    }

    private void custom(String... picks) {
        DifficultyOptions.record(game, Difficulty.CUSTOM, null);
        RpgPicks.applyAtStart(game, List.of(picks));
    }

    private static SaveGame roundTrip(SaveGame g) {
        LoadResult result = SaveCodec.decode(SaveCodec.encode(g, "rpg", AT));
        assertTrue(result.isLoaded(), result.toString());
        return result.getGame();
    }

    @Test
    void bornLinguistDoublesLanguageLearningAndCostsPhysicalJudging() {
        assertEquals(1.0, owner.craft().getLanguageRate());
        custom(RpgPicks.BORN_LINGUIST);
        assertEquals(2.0, owner.craft().getLanguageRate());
        assertEquals(8, owner.getJudgement().getPhysical());
        assertEquals(10, owner.getJudgement().getTechnical());
    }

    @Test
    void oldProsEyeJudgesBetterAndStartsWeakerAtTheDesk() {
        int admin = owner.craft().getAdministration();
        custom(RpgPicks.OLD_PROS_EYE);
        assertEquals(13, owner.getJudgement().getTechnical());
        assertEquals(13, owner.getJudgement().getMental());
        assertEquals(10, owner.getJudgement().getPhysical());
        assertEquals(admin - 2, owner.craft().getAdministration());
    }

    @Test
    void silverTongueHelpsContractsAndCoolsThePress() {
        custom(RpgPicks.SILVER_TONGUE);
        assertEquals(0.03, RpgPicks.acceptTerm(owner), 1e-9);
        assertEquals(-10, RpgPicks.pressStart(owner));
        PressBook book = new PressBook();
        book.setBaseline(RpgPicks.pressStart(owner));
        assertEquals(-10, book.entry("any-paper").getRelation());
        assertEquals(0, RpgPicks.acceptTerm(new Person()), "no pick, no term");
    }

    @Test
    void patronsFriendBringsConfidenceAndCostsFame() {
        custom(RpgPicks.PATRONS_FRIEND);
        assertEquals(10, RpgPicks.committeeStart(owner));
        assertEquals(45, owner.getReputation());
    }

    @Test
    void thickSkinDelaysWarningsAndSlowsLearning() {
        double normal = CraftRates.forMan(game, owner).rate();
        custom(RpgPicks.THICK_SKIN);
        assertEquals(7, RpgPicks.warningDelay(owner));
        assertEquals(normal * 0.9, CraftRates.forMan(game, owner).rate(), 1e-9);
        assertEquals(1.0, CraftRates.normal().rate(), 1e-9, "everyone else learns by the Normal numbers");
    }

    @Test
    void quickStudyBoostsOneSkillAndCostsAnother() {
        custom(RpgPicks.quickStudy(CraftLearning.NEGOTIATING, CraftLearning.PRESS));
        assertEquals(1.25, RpgPicks.growthFactor(owner, CraftLearning.NEGOTIATING), 1e-9);
        assertEquals(0.9, RpgPicks.growthFactor(owner, CraftLearning.PRESS), 1e-9);
        assertEquals(1.0, RpgPicks.growthFactor(owner, CraftLearning.TACTICS), 1e-9);
        // the same skill named twice is repaired to a valid pair
        assertEquals(List.of(RpgPicks.quickStudy("negotiating", "press")),
                RpgPicks.valid(Difficulty.CUSTOM, List.of(RpgPicks.quickStudy("tactics", "tactics")), 0));
    }

    @Test
    void shortTemperSwingsTheDressingRoomHalfAgainAsFar() {
        Person other = new Person();
        DressingRoom.move(other, DressingRoom.PROMISE_KEPT, 4, LocalDate.of(1888, 10, 1));
        assertEquals(4, DressingRoom.of(other), 1e-9);
        custom(RpgPicks.SHORT_TEMPER, RpgPicks.THICK_SKIN);
        DressingRoom.move(owner, DressingRoom.PROMISE_KEPT, 4, LocalDate.of(1888, 10, 1));
        assertEquals(6, DressingRoom.of(owner), 1e-9);
    }

    @Test
    void poorHandIsUnavailableBecauseItsSystemIsNotBuilt() {
        assertFalse(RpgPicks.available(RpgPicks.POOR_HAND));
        assertFalse(RpgPicks.canTake(Difficulty.CUSTOM, List.of(), RpgPicks.POOR_HAND, 0));
        custom(RpgPicks.POOR_HAND);
        assertTrue(RpgPicks.of(game).isEmpty());
    }

    @Test
    void picksAreFixedAndAreOnePlusOneForAFlaw() {
        custom(RpgPicks.BORN_LINGUIST, RpgPicks.THICK_SKIN);
        assertEquals(List.of(RpgPicks.BORN_LINGUIST), RpgPicks.of(game), "a second pick needs a flaw");
        custom(RpgPicks.THICK_SKIN, RpgPicks.SHORT_TEMPER, RpgPicks.BORN_LINGUIST, RpgPicks.PATRONS_FRIEND);
        assertEquals(List.of(RpgPicks.SHORT_TEMPER, RpgPicks.THICK_SKIN, RpgPicks.BORN_LINGUIST), RpgPicks.of(game));
        assertFalse(RpgPicks.canTake(Difficulty.CUSTOM, RpgPicks.of(game), RpgPicks.THICK_SKIN, 0), "never twice");
        assertFalse(RpgPicks.canTake(Difficulty.CUSTOM, RpgPicks.of(game), RpgPicks.PATRONS_FRIEND, 0), "no third pick");
        assertFalse(RpgPicks.takeMilestone(game, RpgPicks.PATRONS_FRIEND), "no milestone yet");
    }

    @Test
    void noOtherLevelOffersOrAppliesAPickAndAiNeverHasOne() {
        for (Difficulty level : new Difficulty[] { Difficulty.NORMAL, Difficulty.EASY, Difficulty.HARD }) {
            assertFalse(RpgPicks.offered(level));
            assertTrue(RpgPicks.valid(level, List.of(RpgPicks.BORN_LINGUIST), 3).isEmpty(), level.id());
            assertFalse(RpgPicks.canTake(level, List.of(), RpgPicks.THICK_SKIN, 0));
            DifficultyOptions.record(game, level, null);
            RpgPicks.applyAtStart(game, List.of(RpgPicks.BORN_LINGUIST, RpgPicks.PATRONS_FRIEND));
            assertTrue(RpgPicks.of(game).isEmpty());
            assertNull(game.getWorld().get(DifficultyOptions.RPG_PICKS));
            assertFalse(owner.craft().hasPicks());
            assertEquals(1.0, owner.craft().getLanguageRate());
            assertFalse(RpgPicks.milestone(game, "title"), "no milestone off Custom");
            assertEquals(0, RpgPicks.pending(game));
        }
        // a stale key in a Normal save is not read
        game.getWorld().put(DifficultyOptions.RPG_PICKS, RpgPicks.BORN_LINGUIST);
        assertTrue(RpgPicks.of(game).isEmpty());
        // an AI man has no picks, whatever the player took
        custom(RpgPicks.PATRONS_FRIEND);
        Person ai = new Person();
        assertEquals(0, RpgPicks.committeeStart(ai));
        assertEquals(1.0, RpgPicks.rateFactor(ai));
        assertEquals(1.0, RpgPicks.swingFactor(ai));
        assertEquals(1.0, RpgPicks.growthFactor(ai, CraftLearning.PRESS));
    }

    @Test
    void aMilestoneAllowsOneMorePickWithAWhyLine() {
        custom(RpgPicks.BORN_LINGUIST);
        assertEquals(0, RpgPicks.pending(game));
        assertTrue(RpgPicks.milestone(game, "title"));
        assertEquals(1, RpgPicks.pending(game));
        assertEquals("title", RpgPicks.lastMilestone(game));
        assertFalse(RpgPicks.takeMilestone(game, RpgPicks.BORN_LINGUIST), "never twice");
        assertFalse(RpgPicks.takeMilestone(game, RpgPicks.SHORT_TEMPER), "a flaw is not a milestone pick");
        assertTrue(RpgPicks.takeMilestone(game, RpgPicks.PATRONS_FRIEND));
        assertEquals(0, RpgPicks.pending(game));
        assertEquals(List.of(RpgPicks.BORN_LINGUIST, RpgPicks.PATRONS_FRIEND), RpgPicks.of(game));
        assertEquals(10, RpgPicks.committeeStart(owner));
        assertEquals(45, owner.getReputation());
        assertEquals(8, owner.getJudgement().getPhysical(), "the earlier pick's cost is not applied twice");
        assertFalse(RpgPicks.takeMilestone(game, RpgPicks.THICK_SKIN), "none waiting");
        assertTrue(RpgPicks.fifthSeason(5));
        assertTrue(RpgPicks.fifthSeason(10));
        assertFalse(RpgPicks.fifthSeason(4));
        assertFalse(RpgPicks.fifthSeason(0));
    }

    @Test
    void aCupWonAndTheFifthSeasonEarnAMilestoneOnCustomOnly() {
        custom(RpgPicks.THICK_SKIN);
        Career.cupWon(game, game.getCurrentClub());
        assertEquals(1, RpgPicks.milestonesEarned(game));
        assertEquals("cup", RpgPicks.lastMilestone(game));
        for (int i = 0; i < 5; i++) {
            Career.seasonServed(game, game.getCurrentClub());
        }
        assertEquals(2, RpgPicks.milestonesEarned(game));
        DifficultyOptions.record(game, Difficulty.NORMAL, null);
        Career.cupWon(game, game.getCurrentClub());
        assertEquals(0, RpgPicks.milestonesEarned(game), "Normal reads none");
    }

    @Test
    void theRecordLabelAndTheSaveRoundTrip() {
        custom(RpgPicks.BORN_LINGUIST);
        assertEquals("Game aid: Born linguist", RpgPicks.recordLine(RpgPicks.of(game)));
        assertEquals("", RpgPicks.recordLine(List.of()));
        assertEquals("Game aid: Quick study, Short temper", RpgPicks.recordLine(
                List.of(RpgPicks.quickStudy("press", "tactics"), RpgPicks.SHORT_TEMPER)));

        SaveGame loaded = roundTrip(game);
        assertEquals(List.of(RpgPicks.BORN_LINGUIST), RpgPicks.of(loaded));
        assertEquals(2.0, loaded.getOwner().craft().getLanguageRate());
        assertTrue(RpgPicks.has(loaded.getOwner(), RpgPicks.BORN_LINGUIST));

        SaveSummary summary = SaveLoadSystem.readSummary(new File("a.json"), SaveCodec.encode(game, "a", AT));
        assertEquals(RpgPicks.BORN_LINGUIST, summary.getRpgPicks());
        DifficultyOptions.record(game, Difficulty.NORMAL, null);
        SaveSummary plain = SaveLoadSystem.readSummary(new File("b.json"), SaveCodec.encode(game, "b", AT));
        assertNull(plain.getRpgPicks(), "a Normal save has no game aid line");
    }
}
