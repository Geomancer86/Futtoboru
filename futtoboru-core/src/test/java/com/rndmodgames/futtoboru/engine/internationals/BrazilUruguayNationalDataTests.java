package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;

/** NAT-D-BR-URU (D88): Brazil and Uruguay are national sides for 1965-72: selection, posts, windows, 1967 Sudamericano. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class BrazilUruguayNationalDataTests extends BaseTest {

    private static GameData DATA = GameData.loadDefault();
    private static final NationalData N = NationalData.of(DATA);

    @Test
    void bothHaveASelectionRowAndAPostAndWindowsForEveryYear() {
        for (String country : new String[] { "brazil", "uruguay" }) {
            for (int y = 1965; y <= 1972; y++) {
                LocalDate d = LocalDate.of(y, 6, 15);
                assertNotNull(N.selection(country, d), country + " selection " + y);
            }
        }
        for (String body : new String[] { "cbd", "auf" }) {
            assertNotNull(N.posts(body, LocalDate.of(1967, 5, 1)), body + " post");
            for (int y = 1965; y <= 1972; y++) {
                // NAT-D-BRURU2: windows are drawn round printed match dates, so one fixed day may lie between two of them
                final int year = y;
                assertTrue(LocalDate.of(year, 1, 1).datesUntil(LocalDate.of(year + 1, 1, 1)).anyMatch(d -> !N.windows(body, d).isEmpty()),
                        body + " window " + y);
            }
        }
        assertEquals("Joao Saldanha", N.selection("brazil", LocalDate.of(1969, 8, 1)).person());
        assertEquals("Mario Zagallo", N.selection("brazil", LocalDate.of(1970, 6, 1)).person());
    }

    @Test
    void theBodiesMapToTheirCountriesSoTheJobBoardAndAiWindowsFindThem() {
        AwayWindows w = AwayWindows.of(DATA);
        assertEquals("brazil", w.bodyCountry().get("cbd"));
        assertEquals("uruguay", w.bodyCountry().get("auf"));
    }

    @Test
    void theSudamericano1967HasAllFifteenMatches() {
        long n = CallUps.from(DATA).stream().filter(f -> "Campeonato Sudamericano 1967".equals(f.competition())).count();
        assertEquals(15, n);
        long uruguay = CallUps.from(DATA).stream().filter(f -> "Campeonato Sudamericano 1967".equals(f.competition())
                && (f.home().equals("uruguay") || f.away().equals("uruguay"))).count();
        assertEquals(5, uruguay);
    }

    @Test
    void aUruguayanAndABrazilianInAGameClubAreCalledUpForTheirFixtures() {
        CallUps.Fixture uru = CallUps.from(DATA).stream().filter(f -> f.date().equals(LocalDate.of(1967, 1, 17))).findFirst()
                .orElseThrow();
        Club club = new Club("Test");
        club.setId(1L);
        Player u = man(10, "Uru", "uruguay");
        Player b = man(11, "Bra", "brazil");
        club.getPlayers().add(u);
        club.getPlayers().add(b);
        List<Club> clubs = new ArrayList<>(List.of(club));
        assertTrue(CallUps.choose(clubs, uru, "uruguay", N).stream().anyMatch(p -> p.player() == u));
        CallUps.Fixture bra = CallUps.from(DATA).stream().filter(f -> f.date().equals(LocalDate.of(1970, 3, 4))).findFirst()
                .orElseThrow();
        assertTrue(CallUps.choose(clubs, bra, "brazil", N).stream().anyMatch(p -> p.player() == b));
    }

    private static Player man(long id, String last, String country) {
        Country c = new Country();
        c.setDataId(country);
        Person person = new Person();
        person.setId(id);
        person.setName("P" + id);
        person.setLastname(last);
        person.setCountry(c);
        Player p = new Player();
        p.setId(id);
        p.setPerson(person);
        p.setPosition(Position.CENTRE_FORWARD);
        Float r = 16f;
        p.setShotStopping(r); p.setAreaControl(r); p.setHandToHand(r); p.setRushingOut(r); p.setPunching(r);
        p.setAreaPositioning(r); p.setConcentration(r); p.setCourage(r); p.setAcceleration(r); p.setSpeed(r);
        p.setStamina(r); p.setStrength(r); p.setPassing(r); p.setKicking(r); p.setDribbling(r); p.setTackling(r);
        p.setHeading(r); p.setPositioning(r); p.setTeamwork(r); p.setDetermination(r); p.setMarking(r);
        p.setEndurance(r);
        return p;
    }
}
