package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/** REV-SCO65: the Football League's August 1965 substitute news is for English clubs, not a Scottish career's inbox. */
class EraEventReachTests {

    private static SaveGame gameOf(String country) {
        Country c = new Country();
        c.setDataId(country);
        Club club = new Club();
        club.setId(7L);
        club.setCountry(c);
        SaveGame game = new SaveGame();
        game.setAllClubs(new java.util.ArrayList<>(List.of(club)));
        com.rndmodgames.futtoboru.data.Person owner = new com.rndmodgames.futtoboru.data.Person();
        owner.setCurrentClubId(7L);
        game.setOwner(owner);
        return game;
    }

    @Test
    void footballLeagueRuleReachesEnglandNotScotland() throws IOException {
        EraProfile p;
        try (InputStream b = getClass().getClassLoader().getResourceAsStream("gamedata/core/era/baseline.json");
                InputStream e = getClass().getClassLoader().getResourceAsStream("gamedata/core/era/events.json")) {
            p = EraProfile.parse(new String(b.readAllBytes(), StandardCharsets.UTF_8),
                    List.of(new String(e.readAllBytes(), StandardCharsets.UTF_8)));
        }
        EraProfile.Event sub = p.announcedBetween(LocalDate.of(1965, 8, 20), LocalDate.of(1965, 8, 21)).stream()
                .filter(x -> x.id().equals("league-1965-one-substitute-injury")).findFirst().orElseThrow();
        assertTrue(EraEventScheduler.reachesClub(gameOf("england"), sub));
        assertFalse(EraEventScheduler.reachesClub(gameOf("scotland"), sub));
    }
}
