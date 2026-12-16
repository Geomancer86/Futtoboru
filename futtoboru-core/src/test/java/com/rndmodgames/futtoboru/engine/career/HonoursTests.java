package com.rndmodgames.futtoboru.engine.career;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.jobs.FameLog;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * CAREER-10: the secretary's legacy: honours accrue (titles, cups, promotions) for any secretary, the longest-serving
 * order at a club and in the game, the testimonial once after N seasons (the player's letter, the AI man's honour),
 * and an old save with no honours loads.
 */
@Tag("slow") // D111: 16 s, over the 2 s of a per-merge test
class HonoursTests extends BaseTest {

    private SaveGame game;
    private Club club;
    private ClubCommittee committee;
    private final List<Person> men = new ArrayList<>();
    private long nextId = 9_000_001L;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        game.setGameDate(LocalDateTime.of(1892, 12, 1, 4, 0)); // football year 1892
        club = game.getCurrentClub();
        committee = club.getCommittee();
        assertNotNull(committee);
    }

    private Person man(String last, int since) {
        Person p = new Person();
        p.setId(nextId++);
        p.setName("Harry");
        p.setLastname(last);
        p.setCurrentClubId(club.getId());
        Spells.observe(club, p, LocalDate.of(since, 10, 1));
        game.getAllPersons().add(p);
        men.add(p);
        return p;
    }

    private static MessageManager inbox(List<Message> out) {
        return new MessageManager(null) {
            @Override
            public void deliverMessage(Message message) {
                out.add(message);
            }
        };
    }

    @Test
    void honoursAccrueOncePerYearKindAndClubForAnySecretary() {
        Person man = man("Jones", 1888);
        FameLog.add(man, 1889, 8, List.of(FameLog.FINISH_MET, FameLog.TITLE));
        FameLog.add(man, 1889, 1, List.of(FameLog.TITLE));
        assertEquals(1, Honours.count(man, Honours.TITLE), "a title is kept once for its year");
        committee.setSecretaryId(man.getId());
        Honours.cupWon(game, club);
        Honours.cupWon(game, club);
        Honours.promoted(game, club);
        assertEquals(1, Honours.count(man, Honours.CUP));
        assertEquals(1, Honours.count(man, Honours.PROMOTION));
        List<Honours.Honour> rows = Honours.rows(man);
        assertEquals(3, rows.size());
        assertEquals(1892, rows.get(0).year(), "newest first");
        assertEquals(club.getId(), rows.get(2).clubId());
        assertEquals(club.getName(), rows.get(2).club());
        assertTrue(Honours.rows(null).isEmpty());
    }

    @Test
    void theLongestServingComeFirstAtTheClubAndInTheGame() {
        Person a = man("Short", 1891);
        Person b = man("Long", 1888);
        Person c = man("Middle", 1890);
        List<Honours.Tenure> at = Honours.longestAt(game, club, 3);
        assertEquals(List.of(b, c, a), at.stream().map(Honours.Tenure::man).toList());
        assertEquals(5, at.get(0).seasons(), "1888-89 to 1892-93");
        assertEquals(2, at.get(2).seasons());
        assertTrue(at.get(0).running());
        assertEquals(1, Honours.longestAt(game, club, 1).size());
        List<Honours.Tenure> world = Honours.longestWorld(game, 2);
        assertEquals(2, world.size());
        assertEquals(b, world.get(0).man());
        assertTrue(world.get(0).seasons() >= world.get(1).seasons());
        // a spell that closed counts its years
        Club other = com.rndmodgames.futtoboru.engine.contracts.ContractManager.uniqueClubs(game).stream()
                .filter(x -> x != club).findFirst().orElseThrow();
        Spells.observe(other, a, LocalDate.of(1892, 9, 1));
        a.setCurrentClubId(other.getId());
        Honours.Tenure closed = Honours.tenures(game, a).get(1);
        assertFalse(closed.running());
        assertEquals(1, closed.seasons(), "1891 to 1892: a season");
    }

    @Test
    void theTestimonialComesOnceAfterTheSeasonsAndTheAiManGetsTheHonourAlone() {
        Person fresh = man("Fresh", 1891); // 2 seasons
        Person old = man("Old", 1888); // 5 seasons
        Person ai = man("Rival", 1887); // 6 seasons
        List<Message> sent = new ArrayList<>();
        MessageManager inbox = inbox(sent);
        LocalDateTime today = game.getGameDate();
        assertFalse(Honours.testimonial(game, club, committee, fresh, 1892, true, today, inbox));
        assertTrue(Honours.testimonial(game, club, committee, old, 1892, true, today, inbox));
        assertFalse(Honours.testimonial(game, club, committee, old, 1893, true, today, inbox), "once for this club");
        assertEquals(1, sent.size());
        assertEquals(Honours.MSG_TESTIMONIAL, sent.get(0).getMessageType());
        assertTrue(sent.get(0).getPlainTextMessage().contains("5"), "the why: the seasons kept");
        assertEquals(1, Honours.count(old, Honours.TESTIMONIAL));
        assertTrue(Honours.testimonial(game, club, committee, ai, 1892, false, today, inbox));
        assertEquals(1, sent.size(), "the AI man's committee writes no letter to the player");
        assertEquals(1, Honours.count(ai, Honours.TESTIMONIAL));
        assertEquals(0, Honours.count(fresh, Honours.TESTIMONIAL));
    }

    @Test
    void anOldSaveWithNoHonoursLoadsAndNewOnesRoundTrip() {
        String old = SaveCodec.encode(game, "CAREER-10", LocalDateTime.of(2000, 1, 1, 0, 0));
        assertTrue(SaveCodec.decode(old).getGame().getOwner().getHonours().isEmpty());
        Person owner = game.getOwner();
        Honours.add(owner, 1890, Honours.TITLE, club.getId(), club.getName());
        Honours.add(owner, 1891, Honours.TESTIMONIAL, club.getId(), club.getName());
        String now = SaveCodec.encode(game, "CAREER-10", LocalDateTime.of(2000, 1, 1, 0, 0));
        Person back = SaveCodec.decode(now).getGame().getOwner();
        assertEquals(owner.getHonours(), back.getHonours());
        assertEquals(2, Honours.rows(back).size());
    }
}
