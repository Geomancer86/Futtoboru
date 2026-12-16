package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;

/** NAT-14b: national posts on the job board: vacancies, the invitation and its why line, accepting, sourced terms. */
@Tag("slow") // D111: 18 s, over the 2 s of a per-merge test
class NationalOffersTests extends BaseTest {

    private static final LocalDate DAY = LocalDate.of(1966, 6, 1);

    private static NationalData data() {
        return NationalData.of(GameData.loadDefault());
    }

    /** a game whose owner (id 7, reputation {@code rep}, of {@code home}) runs club 100 */
    private static SaveGame game(int rep, String home) {
        SaveGame g = new SaveGame();
        g.setSeed(14L);
        Person me = new Person();
        me.setId(7L);
        me.setName("Bot");
        me.setLastname("Manager");
        me.setReputation(rep);
        Country c = new Country();
        c.setDataId(home);
        me.setCountry(c);
        Club club = new Club();
        club.setId(100L);
        club.setName("Some Club");
        club.setStaffId(3L, 7L);
        ClubCommittee cc = new ClubCommittee();
        cc.setSecretaryId(7L);
        club.setCommittee(cc);
        g.addClub(club);
        me.setCurrentClubId(100L);
        g.setOwner(me);
        return g;
    }

    /** a generated side's manager, dismissed by four defeats */
    private static void dismiss(SaveGame g, NationalData d, String side) {
        NationalManagers.ensure(g, d, side, DAY);
        for (int i = 0; i < 4; i++) {
            NationalRecord.Entry e = new NationalRecord.Entry("m" + i, DAY.plusDays(i).toString(), "Friendly", "",
                    side, "england", 0, 3, List.of(), List.of(), List.of(), List.of(), "x");
            NationalManagers.result(g, d, e);
        }
    }

    @Test
    void aVacancyAppearsWhenAGeneratedManagerIsDismissedAndTheSideWaitsForTheBody() {
        SaveGame g = game(50, "elsewhere");
        NationalData d = data();
        dismiss(g, d, "nowhere");
        assertNull(NationalManagers.post(g, "nowhere"));
        NationalOffers.Vacancy v = NationalOffers.vacancy(g, "nowhere");
        assertNotNull(v, "the post is on the job board");
        assertEquals("dismissed", v.reason());
        assertNull(NationalManagers.ensure(g, d, "nowhere", v.opened()), "no man is made while it is open");
        assertNotNull(NationalManagers.ensure(g, d, "nowhere", v.deadline()), "the body has picked by the deadline");
    }

    @Test
    void aHighReputationManagerGetsTheInvitationWithAWhyLine() {
        SaveGame g = game(80, "nowhere");
        NationalData d = data();
        dismiss(g, d, "nowhere");
        NationalOffers.Vacancy v = NationalOffers.vacancy(g, "nowhere");
        NationalOffers.daily(g, d, Map.of(), v.opened(), null);
        assertTrue(v.invited(), "the Association writes to him");
        Message m = NationalOffers.inviteLetter(g.getOwner(), "nowhere");
        assertTrue(m.getTitle().startsWith("An invitation: manager of"), m.getTitle());
        assertTrue(m.getPlainTextMessage().contains("invites you to manage"), m.getPlainTextMessage());
        assertTrue(m.getPlainTextMessage().contains("Why you: your name stands very high"), m.getPlainTextMessage());
        assertTrue(m.getPlainTextMessage().contains("own man"), "his own country is named in the why line");
        SaveGame small = game(40, "elsewhere");
        dismiss(small, d, "nowhere");
        NationalOffers.daily(small, d, Map.of(), DAY, null);
        assertFalse(NationalOffers.vacancy(small, "nowhere").invited(), "a modest name is not written to");
        assertTrue(NationalOffers.apply(small, "nowhere", DAY.plusDays(4)), "but he may apply");
    }

    @Test
    void acceptingWithNoDualRoleLeavesTheClubAndAppointsHim() {
        SaveGame g = game(80, "elsewhere");
        NationalData d = data();
        dismiss(g, d, "nowhere");
        NationalOffers.Vacancy v = NationalOffers.vacancy(g, "nowhere");
        assertFalse(NationalOffers.accept(g, d, Map.of(), "nowhere", DAY.plusDays(5), null), "not written to yet");
        NationalOffers.daily(g, d, Map.of(), DAY.plusDays(5), null);
        assertTrue(v.invited());
        assertFalse(NationalOffers.mayHoldBoth(d, Map.of(), "nowhere", DAY), "no dualRole row: placeholder says no");
        assertTrue(NationalOffers.accept(g, d, Map.of(), "nowhere", DAY.plusDays(5), null));
        assertTrue(NationalJob.holds(g, "nowhere"));
        assertNull(g.getCurrentClub(), "he left his club");
        assertNull(NationalOffers.vacancy(g, "nowhere"), "the post is filled");
        assertTrue(NationalManagers.post(g, "nowhere").player());
    }

    @Test
    void anApplicantOfStandingIsPickedAtTheDeadlineAndALightOneIsNot() {
        SaveGame g = game(95, "elsewhere");
        NationalData d = data();
        dismiss(g, d, "nowhere");
        NationalOffers.Vacancy v = NationalOffers.vacancy(g, "nowhere");
        assertTrue(NationalOffers.apply(g, "nowhere", DAY.plusDays(4)));
        NationalOffers.daily(g, d, Map.of(), v.deadline(), null);
        assertTrue(NationalJob.holds(g, "nowhere"), "the heaviest name wins");
        SaveGame weak = game(20, "elsewhere");
        dismiss(weak, d, "nowhere");
        NationalOffers.apply(weak, "nowhere", DAY.plusDays(4));
        NationalOffers.daily(weak, d, Map.of(), NationalOffers.vacancy(weak, "nowhere").deadline(), null);
        assertFalse(NationalJob.holds(weak), "a rival of the AI weighs more");
        assertNotNull(weak.getCurrentClub());
        assertTrue(NationalOffers.vacancies(weak).isEmpty());
    }

    @Test
    void noVacancyForASourcedManagerInHisTerm() {
        SaveGame g = game(90, "england");
        NationalData d = data();
        NationalManagers.Post ramsey = NationalManagers.ensure(g, d, "england", DAY);
        assertFalse(ramsey.generated());
        for (int i = 0; i < 6; i++) {
            NationalRecord.Entry e = new NationalRecord.Entry("m" + i, DAY.plusDays(i).toString(), "Friendly", "",
                    "england", "nowhere", 0, 3, List.of(), List.of(), List.of(), List.of(), "x");
            NationalManagers.result(g, d, e);
        }
        NationalOffers.daily(g, d, Map.of(), DAY.plusDays(8), null);
        assertTrue(NationalOffers.vacancies(g).isEmpty(), "Ramsey is not displaced");
        assertEquals(ramsey, NationalManagers.ensure(g, d, "england", DAY.plusDays(9)));
    }
}
