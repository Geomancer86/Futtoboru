package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/** H-14b: the best Englishman of the player's club and of an AI club go to the World Cup, are away, and return with a name. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class WorldCupCallUpsTests extends BaseTest {

    private static final class Letters extends MessageManager {
        final List<Message> got = new ArrayList<>();

        Letters() {
            super(null);
        }

        @Override
        public void deliverMessage(Message message) {
            got.add(message);
        }
    }

    private static Player man(long id, String country, Position pos, float level) {
        Person person = new Person();
        person.setId(id);
        person.setName("P" + id);
        person.setLastname("Man" + id);
        Country c = new Country();
        c.setDataId(country);
        c.setCommonName(country);
        person.setCountry(c);
        Player p = new Player();
        p.setId(id);
        p.setPerson(person);
        p.setPosition(pos);
        Float r = level;
        p.setShotStopping(r); p.setAreaControl(r); p.setHandToHand(r); p.setRushingOut(r); p.setPunching(r);
        p.setAreaPositioning(r); p.setConcentration(r); p.setCourage(r); p.setAcceleration(r); p.setSpeed(r);
        p.setStamina(r); p.setStrength(r); p.setPassing(r); p.setKicking(r); p.setDribbling(r); p.setTackling(r);
        p.setHeading(r); p.setPositioning(r); p.setTeamwork(r); p.setDetermination(r); p.setMarking(r);
        p.setEndurance(r);
        return p;
    }

    private static Club club(long id, Player... men) {
        Club club = new Club("Club " + id);
        club.setId(id);
        for (Player p : men) {
            club.getPlayers().add(p);
        }
        return club;
    }

    @Test
    void theBestEnglishmenAreAwayDuringTheCupAndComeBackFamous() {
        Tournament.Result cup = Tournament.play(GameData.loadDefault(), 1966L);
        Player mineStar = man(101, "england", Position.CENTRE_FORWARD, 18f);
        Player mineOrdinary = man(102, "england", Position.HALF_BACK, 4f);
        Player aiStar = man(201, "england", Position.GOALKEEPER, 17f);
        Club mine = club(1, mineStar, mineOrdinary);
        Club other = club(2, aiStar);
        SaveGame game = new SaveGame();
        Person owner = new Person();
        owner.setId(1L);
        owner.setCurrentClubId(1L);
        game.setOwner(owner);
        game.setAllClubs(List.of(mine, other));
        Letters letters = new Letters();
        int before = mineStar.getPerson().getReputation();

        LocalDate selection = cup.opens().minusDays(TournamentCallUps.NOTICE_DAYS);
        TournamentCallUps.daily(game, selection.atStartOfDay(), letters, cup, id -> id);
        assertEquals("england", mineStar.getWorldCupSide());
        assertEquals("england", aiStar.getWorldCupSide(), "an AI club's man is called up too");
        assertEquals(1, letters.got.size(), "one letter naming the player's men");
        assertTrue(letters.got.get(0).getPlainTextMessage().contains("Man101"));

        TournamentCallUps.daily(game, cup.opens().atStartOfDay(), letters, cup, id -> id);
        assertFalse(Availability.of(mineStar, cup.opens().atStartOfDay()).isAvailable(), "away from the first day");
        assertFalse(Availability.of(aiStar, cup.opens().atStartOfDay()).isAvailable());

        LocalDate out = TournamentCallUps.exit(cup, "england");
        TournamentCallUps.daily(game, out.atStartOfDay(), letters, cup, id -> id);
        assertEquals("england", mineStar.getWorldCupSide(), "still with his country on the day it goes out");
        TournamentCallUps.daily(game, out.plusDays(1).atStartOfDay(), letters, cup, id -> id);
        assertNull(mineStar.getWorldCupSide());
        assertNull(mineStar.getAwayUntil());
        assertTrue(mineStar.getPerson().getReputation() > before, "fame higher on return");
        assertTrue(letters.got.size() >= 2, "a news line for the player's man");
    }
}
