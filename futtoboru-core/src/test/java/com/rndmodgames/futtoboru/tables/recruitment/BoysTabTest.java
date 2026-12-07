package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Boy;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.RegenProfile;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.regen.BoyWatch;
import com.rndmodgames.futtoboru.engine.regen.RegenProfiles;
import com.rndmodgames.futtoboru.engine.regen.Regens;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * RG-16: the three actions on a boy (state, the bonus stored once, idempotent), the promise as a word and stars from the
 * club's judge, and the "Boys worth watching" tab headless at 1280x720 and 960x540 (full list, empty states, actions).
 */
@Tag("slow")
class BoysTabTest extends ScreenHarness {

    private static final float[][] WINDOWS = { { 1280, 720, 1 }, { 960, 540, 1 } };
    private static final LocalDateTime MAY_1905 = LocalDateTime.of(1905, 5, 2, 9, 0);

    private SaveGame save;
    private Club mine;
    private PoolRegion home;

    private static RegenProfile template(String id) {
        RegenProfile r = new RegenProfile();
        r.setId(id);
        r.setSource(RegenProfile.RECORD);
        r.setLabel("Template " + id);
        r.setCountry("england");
        r.setBirthArea("lancashire");
        r.setEra(1880);
        r.setPosition(Position.RIGHT_WING.name());
        TreeMap<String, Double> shape = new TreeMap<>();
        String[] attrs = RegenProfiles.SHAPE_ATTRIBUTES;
        for (int i = 0; i < attrs.length; i++) {
            shape.put(attrs[i], (double) ((i * 7) % 11 - 5));
        }
        r.setShape(shape);
        r.setPeakR(0.8);
        r.setPeakAge(26);
        r.setTemperament(80.0);
        r.setConstitution(20.0);
        r.setFame(50);
        r.setPersonDataId("old-" + id);
        return r;
    }

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        List<RegenProfile> pool = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            pool.add(template("A:" + i));
        }
        save.setRegenProfiles(pool);
        save.setGameDate(MAY_1905);
        home = CandidatePools.homeRegionOf(mine);
        assertNotNull(home, "Preston has a home region");
    }

    private void addBoys(int n) {
        Regens.Door door = Regens.Door.of(save);
        assertNotNull(door);
        for (int i = 0; i < n; i++) {
            Boy b = door.boy(save, home.country(), home.area(), 1905, MAY_1905, RandomSource.seeded(100 + i));
            assertNotNull(b);
            save.getBoys().add(b);
        }
    }

    private static List<Actor> named(Actor root, String name) {
        List<Actor> out = new ArrayList<>();
        for (Actor a : collect(root, Actor.class)) {
            if (name.equals(a.getName())) {
                out.add(a);
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ the actions

    @Test
    void theThreeActionsChangeOurStateAndTheBonusIsStoredOnce() {
        addBoys(1);
        Boy b = save.getBoys().get(0);
        RandomSource root = RandomSource.seeded(7);
        assertEquals(Boy.NONE, b.getStatus());
        assertFalse(BoyWatch.leave(mine, b), "leaving an unfollowed boy changes nothing");

        assertTrue(BoyWatch.keepAnEye(mine, b));
        assertEquals(Boy.NOTED, b.getStatus());
        assertTrue(b.getFollowedBy().contains(mine.getId()));
        assertFalse(BoyWatch.keepAnEye(mine, b), "idempotent");
        assertEquals(1, b.getFollowedBy().stream().filter(mine.getId()::equals).count());
        assertEquals(0.0, b.getSchoolmasterBonus(), "no bonus yet");

        assertTrue(BoyWatch.writeToSchoolmaster(mine, b, root));
        assertEquals(Boy.WRITTEN, b.getStatus());
        double bonus = b.getSchoolmasterBonus();
        assertTrue(bonus >= BoyWatch.BONUS_MIN && bonus <= BoyWatch.BONUS_MIN + BoyWatch.BONUS_SPAN, "a small bonus " + bonus);
        assertFalse(BoyWatch.writeToSchoolmaster(mine, b, RandomSource.seeded(99)), "written once, not again");
        assertEquals(bonus, b.getSchoolmasterBonus(), "stored once");
        assertEquals(1, b.getFollowedBy().stream().filter(mine.getId()::equals).count());
        assertFalse(BoyWatch.keepAnEye(mine, b), "a letter is not downgraded to an eye");

        assertTrue(BoyWatch.leave(mine, b));
        assertEquals(Boy.NONE, b.getStatus());
        assertFalse(b.getFollowedBy().contains(mine.getId()));
        assertEquals(0.0, b.getSchoolmasterBonus());
        assertFalse(BoyWatch.leave(mine, b), "idempotent");

        // the same seed and boy give the same bonus again (deterministic)
        BoyWatch.writeToSchoolmaster(mine, b, root);
        assertEquals(bonus, b.getSchoolmasterBonus());
    }

    @Test
    void leavingKeepsAnAiClubsFollowing() {
        addBoys(1);
        Boy b = save.getBoys().get(0);
        b.getFollowedBy().add(-5L);
        BoyWatch.keepAnEye(mine, b);
        BoyWatch.leave(mine, b);
        assertTrue(b.getFollowedBy().contains(-5L), "only our club leaves his list");
    }

    @Test
    void thePromiseIsAWordAndStarsFromTheClubsJudgeAndIsSteady() {
        addBoys(3);
        RandomSource root = RandomSource.seeded(7);
        for (Boy b : save.getBoys()) {
            Perception.Range r = BoyWatch.promise(save, mine, b, root);
            assertTrue(r.seen());
            assertEquals(r.centre(), BoyWatch.promise(save, mine, b, root).centre(), "the judge says the same twice");
            assertTrue(PerceptionStars.of(r).seen());
            assertNotNull(Perception.bandKey(r));
        }
        assertEquals(3, BoyWatch.ranked(save, mine, root).size());
    }

    @Test
    void regensOffAndTheEraGateGiveEmptyStates() {
        assertEquals(BoyWatch.State.NONE, BoyWatch.state(save, mine, 1905));
        assertEquals(BoyWatch.State.NOT_YET, BoyWatch.state(save, mine, 1880), "before the region's first year");
        addBoys(1);
        assertEquals(BoyWatch.State.LISTED, BoyWatch.state(save, mine, 1905));
        save.getWorld().put("regens", "off");
        assertEquals(BoyWatch.State.OFF, BoyWatch.state(save, mine, 1905));
        assertTrue(BoyWatch.visible(save, mine).isEmpty());
    }

    // ------------------------------------------------------------------------------------------------ the tab

    /** RG-19: a boy whose region's date is a placeholder carries the small note; a sourced one does not; it fits */
    @Test
    void aPlaceholderDateBoyShowsTheNoteAndFits() {
        addBoys(3);
        save.getBoys().get(0).setPlaceholderDate(true);
        save.getBoys().get(1).setPlaceholderDate(true);
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                CandidatesScreenTable screen = new CandidatesScreenTable(application);
                screen.setCurrentClub(mine);
                screen.showBoys(true);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("boys tab note", size);
                List<Actor> notes = named(screen, BoysCard.DATE_NOTE);
                assertEquals(2, notes.size(), where + ": a note for each placeholder-date boy");
                assertEquals("(date not sourced)", ((Label) notes.get(0)).getText().toString());
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theTabFitsFullListAndActionsFollow() {
        addBoys(8);
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                CandidatesScreenTable screen = new CandidatesScreenTable(application);
                screen.setCurrentClub(mine);
                screen.showBoys(true);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("boys tab", size);
                assertNotNull(screen.findActor(BoysCard.ROOT), where + ": the card");
                assertNotNull(screen.findActor(CandidatesScreenTable.TAB_BOYS), where + ": the tab");
                assertEquals(8, named(screen, BoysCard.ROW).size(), where + ": one row a boy");
                assertFalse(collect(screen, StarRating.class).isEmpty(), where + ": stars beside the words");
                for (Actor s : named(screen, BoysCard.STATUS)) {
                    assertFalse(((Label) s).getText().toString().startsWith("rg16"), where + ": a bundle key");
                }
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
            } finally {
                stage.dispose();
            }
        }
        CandidatesScreenTable screen = new CandidatesScreenTable(application);
        screen.setCurrentClub(mine);
        screen.showBoys(true);
        screen.updateDynamicComponents();
        Boy first = BoyWatch.ranked(save, mine, com.rndmodgames.futtoboru.game.Futtoboru.randomOf(application)).get(0);
        press((Button) named(screen, BoysCard.EYE_BUTTON).get(0));
        assertEquals(Boy.NOTED, first.getStatus(), "the first row's boy is noted");
        assertTrue(first.getFollowedBy().contains(mine.getId()));
        press((Button) named(screen, BoysCard.LETTER_BUTTON).get(0));
        assertEquals(Boy.WRITTEN, first.getStatus());
        assertTrue(first.getSchoolmasterBonus() > 0);
        assertTrue(text(screen).contains("written to his schoolmaster"), "the status line follows");
        press((Button) named(screen, BoysCard.LEAVE_BUTTON).get(0));
        assertEquals(Boy.NONE, first.getStatus());
        press((Button) screen.findActor(CandidatesScreenTable.TAB_CANDIDATES));
        assertNull(screen.findActor(BoysCard.ROOT), "the candidates tab shows the pools");
    }

    /** RG-18: a stored claim about a boy shows on his card as the man page shows it (the voice, the likeness, word + stars) */
    @Test
    void aHypedBoysCardShowsHisClaimAndFits() {
        addBoys(3);
        Boy hyped = save.getBoys().get(0);
        com.rndmodgames.futtoboru.data.HypeClaim c = new com.rndmodgames.futtoboru.data.HypeClaim();
        c.setSubject(hyped.getId());
        c.setKind(com.rndmodgames.futtoboru.data.HypeClaim.NEXT);
        c.setComparedTo("A:1");
        c.setComparedLabel("Goodall");
        c.setBy("paper:england");
        c.setByKind(com.rndmodgames.futtoboru.data.HypeClaim.BY_PRESS);
        c.setDate(MAY_1905.toLocalDate());
        c.setSeason(1904);
        c.setLo(0.65);
        c.setSize(0.75);
        c.setHi(0.85);
        c.setConfidence(0.5);
        save.getHypeClaims().add(c);
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                CandidatesScreenTable screen = new CandidatesScreenTable(application);
                screen.setCurrentClub(mine);
                screen.showBoys(true);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("boys tab with a claim", size);
                List<Actor> lines = named(screen, com.rndmodgames.futtoboru.tables.player.HypeCard.LINE);
                assertEquals(1, lines.size(), where + ": one claim line, for the hyped boy only");
                assertTrue(((Label) lines.get(0)).getText().toString().contains("Goodall"), where);
                assertFalse(((Label) lines.get(0)).getText().toString().contains("hype_"), where + ": a bundle key");
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theEmptyStatesFit() {
        for (float[] size : WINDOWS) {
            for (int year : new int[] { 1880, 1905 }) {
                save.setGameDate(LocalDateTime.of(year, 5, 2, 9, 0));
                Stage stage = stage();
                try {
                    CandidatesScreenTable screen = new CandidatesScreenTable(application);
                    screen.setCurrentClub(mine);
                    screen.showBoys(true);
                    screen.updateDynamicComponents();
                    place(stage, size, screen);
                    String where = where("boys empty " + year, size);
                    Label empty = screen.findActor(BoysCard.EMPTY);
                    assertNotNull(empty, where + ": the empty line");
                    assertFalse(empty.getText().toString().startsWith("rg16"), where + ": a bundle key");
                    assertFits(stage, screen, where);
                } finally {
                    stage.dispose();
                }
            }
        }
        save.getWorld().put("regens", "off");
        CandidatesScreenTable screen = new CandidatesScreenTable(application);
        screen.setCurrentClub(mine);
        screen.showBoys(true);
        screen.updateDynamicComponents();
        assertNull(screen.findActor(CandidatesScreenTable.TAB_BOYS), "no tab with regens off");
        assertNull(screen.findActor(BoysCard.ROOT));
    }
}
