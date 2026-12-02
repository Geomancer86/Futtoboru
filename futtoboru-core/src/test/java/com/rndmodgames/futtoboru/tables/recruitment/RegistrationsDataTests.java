package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.data.recruitment.WatchTrip;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.RegistrationsData.Row;
import com.rndmodgames.futtoboru.tables.recruitment.RegistrationsData.Section;
import com.rndmodgames.futtoboru.tables.recruitment.RegistrationsData.Target;

/** UI-REG: the four blocks of the Registrations and approaches screen read what the engine keeps. */
@Tag("slow")
class RegistrationsDataTests extends BaseTest {

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void everyBlockListsItsRowsAndTheLinks() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        LocalDateTime now = game.getGameDate();
        Player a = club.getPlayers().get(0);
        Player b = club.getPlayers().get(1);
        Player c = club.getPlayers().get(2);
        Player d = club.getPlayers().get(3);

        for (Section s : Section.values()) {
            assertTrue(RegistrationsData.rows(game, club, s, now).isEmpty(), "nothing yet: " + s);
        }

        Registration reg = new Registration(a.getId(), club.getId(), 1888, now);
        reg.setApproval(now.plusDays(7));
        reg.setResidence(true);
        game.getRegistrations().add(reg);
        List<Row> regs = RegistrationsData.rows(game, club, Section.REGISTRATIONS, now);
        assertEquals(1, regs.size());
        assertEquals("regs_state_residence", regs.get(0).stateKey());
        assertEquals(now.plusDays(7).toLocalDate(), regs.get(0).date());
        assertEquals(Target.PLAYER, regs.get(0).target());
        assertEquals(a, regs.get(0).player());

        Approach open = new Approach(club.getId(), club.getId(), b.getId(), 600, now, now.plusDays(7));
        Approach countered = new Approach(club.getId(), club.getId(), c.getId(), 600, now, now.plusDays(5));
        countered.setCounterPence(900);
        Approach stayed = new Approach(club.getId(), club.getId(), d.getId(), 600, now.minusDays(10), now.minusDays(3));
        stayed.setStatus(Approach.STAYED);
        Approach old = new Approach(club.getId(), club.getId(), a.getId(), 600, now.minusDays(400), now.minusDays(390));
        old.setStatus(Approach.LEFT);
        game.getApproaches().add(stayed);
        game.getApproaches().add(old);
        game.getApproaches().add(open);
        game.getApproaches().add(countered);
        List<Row> aps = RegistrationsData.rows(game, club, Section.APPROACHES, now);
        assertEquals(3, aps.size(), "an old settled approach is not listed");
        assertEquals("regs_ap_open", aps.get(0).stateKey());
        assertEquals("regs_ap_countered", aps.get(1).stateKey());
        assertEquals(900, aps.get(1).pence());
        assertEquals("regs_ap_stayed", aps.get(2).stateKey(), "open ones first");
        assertEquals(Target.PLAYER, aps.get(0).target(), "no letter: his card");

        // offers and trips are to men of the pools (candidates), not of the squad
        Player x = game.getCandidates().get(0).getPlayer();
        Player y = game.getCandidates().get(1).getPlayer();
        Offer first = new Offer(club.getId(), x.getId(), Offer.PROFESSIONAL);
        first.setMade(now.minusDays(3));
        first.setStatus(Offer.REFUSED);
        Offer second = new Offer(club.getId(), x.getId(), Offer.PROFESSIONAL);
        second.setMade(now);
        second.setWeeklyPence(540);
        second.setDue(now.plusDays(2));
        Offer withdrawn = new Offer(club.getId(), y.getId(), Offer.AMATEUR);
        withdrawn.setMade(now.minusDays(2));
        withdrawn.setStatus(Offer.WITHDRAWN);
        game.getOffers().add(first);
        game.getOffers().add(withdrawn);
        game.getOffers().add(second);
        List<Row> offers = RegistrationsData.rows(game, club, Section.OFFERS, now);
        assertEquals(2, offers.size(), "his last offer only");
        assertEquals("regs_of_sent", offers.get(0).stateKey());
        assertEquals(540, offers.get(0).pence());
        assertEquals("regs_of_withdrawn", offers.get(1).stateKey());
        assertEquals(Target.SHORTLIST, offers.get(0).target());

        WatchTrip out = new WatchTrip(club.getId(), x.getId(), "trainer", "Trainer", "Mr Smith", now, now.plusDays(5), 72);
        WatchTrip done = new WatchTrip(club.getId(), y.getId(), "trainer", "Trainer", "Mr Smith", now, now.plusDays(5), 72);
        done.setDone(true);
        game.getWatchTrips().add(out);
        game.getWatchTrips().add(done);
        List<Row> trips = RegistrationsData.rows(game, club, Section.TRIPS, now);
        assertEquals(1, trips.size(), "a trip back is not out");
        assertEquals(72, trips.get(0).pence());
        assertEquals("Trainer Mr Smith", trips.get(0).other());
        assertNotNull(trips.get(0).man());
    }

    @Test
    void anotherClubsRowsAndNoClubAreNotListed() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        LocalDateTime now = game.getGameDate();
        Player a = club.getPlayers().get(0);
        game.getOffers().add(new Offer(club.getId() + 1, a.getId(), Offer.PROFESSIONAL));
        game.getApproaches().add(new Approach(club.getId(), club.getId() + 1, a.getId(), 600, now, now.plusDays(7)));
        for (Section s : Section.values()) {
            assertTrue(RegistrationsData.rows(game, club, s, now).isEmpty(), "not our rows: " + s);
            assertTrue(RegistrationsData.rows(game, null, s, now).isEmpty(), "no club: " + s);
        }
    }
}
