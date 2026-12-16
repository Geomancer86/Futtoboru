package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Detail;
import com.rndmodgames.futtoboru.system.newgame.DetailPresets;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * LD-12 (LEAGUE_DETAIL 3.6, cups row): a cup's entry reads the detail of each club's level: a club of a Full or
 * Squads level enters; a club of a Scores (or Names) level has no squad in this world and is skipped, its place
 * falling to the others.
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class CupEntryDetailTests {

    private long next = 1;

    private Club club(SaveGame game, String name, String country) {
        Club c = new Club(name);
        c.setId(next++);
        Country k = new Country();
        k.setId(country.hashCode() & 0xffffL);
        k.setDataId(country);
        c.setCountry(k);
        Stadium s = new Stadium();
        s.setName(name + " ground");
        c.setStadium(s);
        for (int i = 0; i < 11; i++) {
            Person person = new Person();
            person.setId(next * 1000 + i);
            Player p = new Player();
            p.setId(next * 1000 + i);
            p.setPerson(person);
            c.getPlayers().add(p);
        }
        game.getAllClubs().add(c);
        return c;
    }

    private List<Club> eligible(Detail wales) {
        SaveGame game = new SaveGame();
        game.setAllClubs(new ArrayList<>());
        club(game, "Blackburn Rovers", "england");
        club(game, "Wrexham", "wales");
        WorldOptions.recordLeagueDetail(game, DetailPresets.TIERS, Map.of("england", Detail.FULL, "wales", wales));
        return CupEntry.eligibleClubs(game, null, null);
    }

    @Test
    void aFullOrSquadsClubEnters() {
        for (Detail d : List.of(Detail.FULL, Detail.SQUADS)) {
            List<Club> in = eligible(d);
            assertEquals(2, in.size(), d + ": " + in);
            assertTrue(in.stream().anyMatch(c -> "Wrexham".equals(c.getName())), d.id());
        }
    }

    @Test
    void aScoresClubIsSkippedAndTheOthersStillEnter() {
        for (Detail d : List.of(Detail.SCORES, Detail.NAMES)) {
            List<Club> in = eligible(d);
            assertFalse(in.stream().anyMatch(c -> "Wrexham".equals(c.getName())), d + ": skipped");
            assertTrue(in.stream().anyMatch(c -> "Blackburn Rovers".equals(c.getName())), d + ": England still in");
        }
    }
}
