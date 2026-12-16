package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MenuEntries;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * NAT-14a: the player's national post, held with or without a club: appointment (leaving the club or not), his post
 * as the side's manager state, giving it up, the menus, and the desk's view of fixtures and results.
 */
@Tag("slow") // D111: 6 s, over the 2 s of a per-merge test
class NationalJobTests {

    private static final LocalDate DAY = LocalDate.of(1966, 9, 1);

    /** a game whose owner (id 7) runs club 100 as its secretary and holds its post 3 */
    private static SaveGame game() {
        SaveGame g = new SaveGame();
        g.setSeed(14L);
        Person me = new Person();
        me.setId(7L);
        me.setName("Bot");
        me.setLastname("Manager");
        Club club = new Club();
        club.setId(100L);
        club.setName("Some Club");
        club.setStaffId(3L, 7L);
        ClubCommittee c = new ClubCommittee();
        c.setSecretaryId(7L);
        club.setCommittee(c);
        g.addClub(club);
        me.setCurrentClubId(100L);
        g.setOwner(me);
        return g;
    }

    @Test
    void takingThePostAndLeavingTheClubLeavesHimWithTheDeskAlone() {
        SaveGame g = game();
        Club club = g.getClubById(100L);
        assertNotNull(g.getCurrentClub());
        NationalPost post = NationalJob.appoint(g, "scotland", DAY, true, null);
        assertEquals("scotland", post.country());
        assertEquals(DAY, post.since());
        assertNull(g.getCurrentClub(), "he has left his club");
        assertNull(g.getOwner().getCurrentClubId());
        assertEquals(100L, g.getOwner().getPreviousClubId());
        assertNull(club.getStaffId(3L), "his post at the club is vacant");
        assertNull(club.getCommittee().getSecretaryId(), "the committee's book drops him");
        assertTrue(club.getCommittee().getDismissedIds().isEmpty(), "he left: no dismissal");
        assertTrue(NationalJob.deskOnly(g));
        NationalManagers.Post side = NationalManagers.post(g, "scotland");
        assertNotNull(side);
        assertTrue(side.player());
        assertSame(g.getOwner(), side.person());
        assertNull(side.trait());
        assertNull(NationalManagers.nudge(side, "scotland"), "his side is picked on the selectors' measure");
        assertEquals(1, NationalManagers.newsBetween(g, DAY, DAY.plusDays(1)).size(), "the paper reports it");
    }

    @Test
    void withHisClubKeptHeHoldsBoth() {
        SaveGame g = game();
        NationalJob.appoint(g, "scotland", DAY, false, null);
        assertNotNull(g.getCurrentClub());
        assertTrue(NationalJob.holds(g));
        assertFalse(NationalJob.deskOnly(g));
    }

    @Test
    void hisPostIsKeptOnEveryLaterDayAndGivenBackWhenHeLeavesIt() {
        SaveGame g = game();
        NationalJob.appoint(g, "scotland", DAY, true, null);
        NationalManagers.Post mine = NationalManagers.post(g, "scotland");
        // no data row: an AI side would get a generated man, his stays his
        assertSame(mine, NationalManagers.ensure(g, null, "scotland", DAY.plusDays(40)));
        NationalJob.relinquish(g);
        assertFalse(NationalJob.holds(g));
        assertNull(NationalManagers.post(g, "scotland"), "his post is gone: the side's next day gives it a man");
    }

    @Test
    void theMenuShowsTheDeskBesideOrInPlaceOfTheClub() {
        List<GameScreenId> both = MenuEntries.forPosts(true, true).stream().map(MenuEntries.MenuEntry::screen).toList();
        assertTrue(both.contains(GameScreenId.NATIONAL_DESK));
        assertTrue(both.contains(GameScreenId.MAIN_SQUAD), "with a club, both menus show");
        List<GameScreenId> desk = MenuEntries.forPosts(false, true).stream().map(MenuEntries.MenuEntry::screen).toList();
        assertTrue(desk.contains(GameScreenId.NATIONAL_DESK));
        assertFalse(desk.contains(GameScreenId.MAIN_SQUAD), "no club menus without a club");
        assertFalse(desk.contains(GameScreenId.FINANCES));
        assertFalse(MenuEntries.forProfession(true).stream().anyMatch(e -> e.screen() == GameScreenId.NATIONAL_DESK));
        SaveGame g = game();
        assertFalse(MenuEntries.hasNationalPost(g));
        NationalJob.appoint(g, "scotland", DAY, true, null);
        assertTrue(MenuEntries.hasNationalPost(g));
        assertFalse(MenuEntries.hasClub(g));
    }

    @Test
    void theDeskShowsTheSidesComingFixturesAndItsResultsNewestFirst() {
        SaveGame g = game();
        assertNull(NationalDesk.of(g, DAY, List.of()), "no post, no desk");
        NationalJob.appoint(g, "scotland", DAY, true, null);
        List<CallUps.Fixture> fixtures = List.of(
                new CallUps.Fixture("f-past", DAY.minusDays(3), "scotland", "wales", "", "friendly"),
                new CallUps.Fixture("f-other", DAY.plusDays(4), "england", "wales", "", "friendly"),
                new CallUps.Fixture("f-later", DAY.plusDays(20), "ireland", "scotland", "", "friendly"),
                new CallUps.Fixture("f-next", DAY.plusDays(6), "scotland", "england", "", "friendly"));
        g.getNationalRecord().add(new NationalRecord.Entry("r1", DAY.minusDays(30).toString(), "friendly", "",
                "scotland", "wales", 2, 1, List.of(), List.of(), List.of(), List.of(), "instant"));
        g.getNationalRecord().add(new NationalRecord.Entry("r2", DAY.minusDays(20).toString(), "friendly", "",
                "england", "wales", 0, 0, List.of(), List.of(), List.of(), List.of(), "instant"));
        g.getNationalRecord().add(new NationalRecord.Entry("r3", DAY.minusDays(10).toString(), "friendly", "",
                "ireland", "scotland", 1, 3, List.of(), List.of(), List.of(), List.of(), "instant"));
        NationalDesk desk = NationalDesk.of(g, DAY, fixtures);
        assertEquals("scotland", desk.country());
        assertEquals(List.of("f-next", "f-later"), desk.fixtures().stream().map(CallUps.Fixture::id).toList());
        assertEquals("f-next", desk.next().id());
        assertTrue(desk.squad().stream().noneMatch(m -> m.player().getCallUpMatch() != null), "nobody called up yet");
        assertEquals(!desk.squad().isEmpty(), desk.provisional(), "FIX-NATARG-A: any man shown is the provisional squad");
        assertEquals(List.of("r3", "r1"), desk.results().stream().map(NationalRecord.Entry::fixtureId).toList());
        assertEquals(3, desk.score(desk.results().get(0))[0], "the side's own goals first");
        assertEquals("ireland", desk.opponent("ireland", "scotland"));
        assertEquals(DAY, desk.since());
        assertEquals(NationalManagers.START_CONFIDENCE, desk.confidence());
    }
}
