package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** CAREER-07: the five backgrounds, their start values, the clerk default, old saves and the AI's secretaries. */
@Tag("slow") // D111: 16 s, over the 2 s of a per-merge test
class BackgroundsTests extends BaseTest {

    private static final LocalDateTime START = LocalDateTime.of(1888, 9, 1, 0, 0);

    private static Person manager(String background) {
        NewManagerForm form = new NewManagerForm("W", "Sudell", "14/07/1850", null, null);
        if (background != null) {
            form.background = background;
        }
        return NewCareerBuilder.buildManager(form, START);
    }

    @Test
    void fiveBackgroundsClerkFirst() {
        List<String> ids = Backgrounds.forStart("england", java.time.LocalDate.of(1888, 9, 8)).stream()
                .map(Backgrounds.Background::id).toList();
        assertEquals(List.of("clerk", "schoolmaster", "old-player", "tradesman", "gentleman-amateur"), ids);
        assertEquals("clerk", Backgrounds.DEFAULT);
        assertEquals(ids, Backgrounds.forStart(null, null).stream().map(Backgrounds.Background::id).toList());
    }

    /** REV65-05: a 1965 manager start offers the modern list and its default; the AI secretaries never draw from it */
    @Test
    void manager1965OffersTheModernList() {
        List<Backgrounds.Background> list = Backgrounds.forStart("england", java.time.LocalDate.of(1965, 8, 21));
        assertEquals(List.of("ex-professional", "ex-international", "schoolmaster-coach", "badge-holder"),
                list.stream().map(Backgrounds.Background::id).toList());
        assertEquals("ex-professional", Backgrounds.defaultOf(list));
        assertEquals("clerk", Backgrounds.defaultOf(Backgrounds.forStart("england", java.time.LocalDate.of(1888, 9, 8))));
        for (Backgrounds.Background b : list) {
            assertNotNull(Backgrounds.name(b));
            assertTrue(!Backgrounds.description(b).startsWith("career_bg_"), b.id());
            assertEquals(6, Backgrounds.effectLines(b).size());
        }
        for (int i = 0; i < 50; i++) {
            assertTrue(Backgrounds.forStart(null, null).stream()
                    .anyMatch(b -> b.id().equals(Backgrounds.draw(RandomSource.seeded(1)))));
        }
    }

    @Test
    void startFameIsAFewPointsEitherSideOf50() {
        for (Backgrounds.Background b : Backgrounds.all()) {
            Person p = manager(b.id());
            assertEquals(b.id(), p.getBackgroundId());
            assertEquals(50 + b.fame(), p.getReputation());
            assertTrue(Math.abs(p.getReputation() - 50) <= 8, b.id());
        }
        assertEquals(50, manager("clerk").getReputation());
        assertEquals(54, manager("old-player").getReputation());
        assertEquals(48, manager("tradesman").getReputation());
        assertEquals(55, manager("gentleman-amateur").getReputation());
    }

    @Test
    void defaultAndUnknownAreClerk() {
        assertEquals("clerk", manager(null).getBackgroundId());
        assertEquals("clerk", manager("no-such").getBackgroundId());
        assertEquals("clerk", Backgrounds.of(new Person()).id());
    }

    @Test
    void judgingStartValuesFollowTheBackground() {
        StaffJudgement base = new StaffJudgement(10, 10, 10, 10, StaffJudgement.BIAS_LOCAL, List.of("x"));
        StaffJudgement oldPlayer = Backgrounds.apply(base, Backgrounds.get("old-player"));
        assertEquals(12, oldPlayer.getPhysical());
        assertEquals(12, oldPlayer.getTechnical());
        assertEquals(8, oldPlayer.getMental());
        assertEquals(10, oldPlayer.getKeeper());
        assertEquals(List.of("x", "lancashire", "scotland-west"), oldPlayer.getNetwork());
        StaffJudgement clerk = Backgrounds.apply(base, Backgrounds.get("clerk"));
        assertEquals(11, clerk.getMental());
        assertEquals(List.of("x"), clerk.getNetwork());
        StaffJudgement low = Backgrounds.apply(new StaffJudgement(3, 3, 3, 3, "local", List.of()),
                Backgrounds.get("old-player"));
        assertEquals(StaffJudgement.MIN, low.getMental());
    }

    @Test
    void oldPlayerKnowsTheMenButNotTheBooks() {
        Backgrounds.Background old = Backgrounds.get("old-player");
        Backgrounds.Background clerk = Backgrounds.get("clerk");
        assertTrue(old.playersStars() > clerk.playersStars());
        assertTrue(old.committeeStars() < clerk.committeeStars());
        assertTrue(old.networkStars() > clerk.networkStars());
        for (Backgrounds.Background b : Backgrounds.all()) {
            assertEquals(6, Backgrounds.effectLines(b).size());
            assertTrue(b.fameStars() >= 1 && b.fameStars() <= 5);
        }
    }

    @Test
    void playersBackgroundShapesHisJudgementAndCommittee() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Person owner = game.getOwner();
        assertNotNull(owner.getJudgement());
        assertNotNull(owner.getBackgroundId());
        assertEquals("clerk", Backgrounds.of(owner).id());
    }

    @Test
    void anOldSaveLoadsAsClerk() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        game.getOwner().setBackgroundId(null);
        LoadResult result = SaveCodec.decode(SaveCodec.encode(game, "bg", START));
        assertTrue(result.isLoaded(), result.toString());
        Person owner = result.getGame().getOwner();
        assertNull(owner.getBackgroundId());
        assertEquals("clerk", Backgrounds.of(owner).id());
    }

    @Test
    void aPickedBackgroundSurvivesASave() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        game.getOwner().setBackgroundId("schoolmaster");
        LoadResult result = SaveCodec.decode(SaveCodec.encode(game, "bg2", START));
        assertTrue(result.isLoaded(), result.toString());
        assertEquals("schoolmaster", result.getGame().getOwner().getBackgroundId());
    }

    @Test
    void aiSecretariesGetASeededBackground() {
        RandomSource root = RandomSource.seeded(1888);
        Set<String> seen = new HashSet<>();
        for (long id = 1; id <= 200; id++) {
            Person a = new Person();
            a.setId(id);
            StaffRoles.judgementOf(a, Profession.SECRETARY, List.of(), root);
            Person b = new Person();
            b.setId(id);
            StaffRoles.judgementOf(b, Profession.SECRETARY, List.of(), RandomSource.seeded(1888));
            assertNotNull(a.getBackgroundId());
            assertEquals(a.getBackgroundId(), b.getBackgroundId());
            seen.add(a.getBackgroundId());
        }
        assertEquals(5, seen.size());
        Person trainer = new Person();
        trainer.setId(9L);
        StaffRoles.judgementOf(trainer, Profession.TRAINER, List.of(), root);
        assertNull(trainer.getBackgroundId());
    }

    @Test
    void anAiSecretaryStartsWithHisBackgroundsFame() {
        for (long id = 1; id <= 60; id++) {
            Person p = new Person();
            p.setId(id);
            StaffRoles.judgementOf(p, Profession.SECRETARY, List.of(), RandomSource.seeded(1888));
            assertEquals(50 + Backgrounds.of(p).fame(), p.getReputation(), p.getBackgroundId());
        }
        Person high = new Person();
        high.setId(7L);
        high.setReputation(99);
        high.setBackgroundId(null);
        StaffRoles.judgementOf(high, Profession.SECRETARY, List.of(), RandomSource.seeded(1888));
        assertTrue(high.getReputation() <= 100);
    }
}
