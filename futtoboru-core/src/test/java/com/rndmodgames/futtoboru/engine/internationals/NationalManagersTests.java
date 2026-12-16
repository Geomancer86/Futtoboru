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

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;

/** NAT-13: a manager per side (sourced or generated), his trait in the pick, dismissal by results, the paper's news. */
@Tag("slow") // D111: 32 s, over the 2 s of a per-merge test
class NationalManagersTests extends BaseTest {

    private static NationalData data() {
        return NationalData.of(GameData.loadDefault());
    }

    private static SaveGame game() {
        SaveGame g = new SaveGame();
        g.setSeed(13L);
        return g;
    }

    private static Player man(long id, float level, int rep, double spirits) {
        Person person = new Person();
        person.setId(id);
        person.setName("P" + id);
        person.setLastname("L" + id);
        person.setReputation(rep);
        Country c = new Country();
        c.setDataId("england");
        person.setCountry(c);
        Player p = new Player();
        p.setId(id);
        p.setPerson(person);
        p.setPosition(Position.HALF_BACK);
        p.setSpirits(spirits);
        Float r = level;
        p.setShotStopping(r); p.setAreaControl(r); p.setHandToHand(r); p.setRushingOut(r); p.setPunching(r);
        p.setAreaPositioning(r); p.setConcentration(r); p.setCourage(r); p.setAcceleration(r); p.setSpeed(r);
        p.setStamina(r); p.setStrength(r); p.setPassing(r); p.setKicking(r); p.setDribbling(r); p.setTackling(r);
        p.setHeading(r); p.setPositioning(r); p.setTeamwork(r); p.setDetermination(r); p.setMarking(r);
        p.setEndurance(r);
        return p;
    }

    @Test
    void walesAndNorthernIrelandManagersIn1965AreSourced() {
        SaveGame g = game();
        LocalDate day = LocalDate.of(1965, 8, 14);
        assertEquals("Dave Bowen", NationalManagers.ensure(g, data(), "wales", day).fullName());
        assertEquals("Bertie Peacock", NationalManagers.ensure(g, data(), "ireland", day).fullName());
        assertNull(NationalManagers.ensure(game(), data(), "wales", LocalDate.of(1930, 1, 1)), "a committee picks in 1930");
        assertNull(NationalManagers.ensure(game(), data(), "ireland", LocalDate.of(1950, 1, 1)), "a committee picks in 1950");
    }

    @Test
    void englandsManagerIn1966IsRamseyAndIsSourced() {
        SaveGame g = game();
        NationalManagers.Post p = NationalManagers.ensure(g, data(), "england", LocalDate.of(1966, 7, 30));
        assertNotNull(p);
        assertEquals("Alf Ramsey", p.fullName());
        assertFalse(p.generated());
        assertTrue(g.getNationalManagerNews().isEmpty(), "a side's first manager is no news");
        assertNull(NationalManagers.ensure(g, data(), "england", LocalDate.of(1900, 1, 1)), "a committee picks in 1900");
    }

    @Test
    void aSideWithNoRowGetsAGeneratedManagerAndHisTraitMovesThePick() {
        SaveGame g = game();
        NationalManagers.Post p = NationalManagers.ensure(g, data(), "nowhere", LocalDate.of(1966, 1, 1));
        assertNotNull(p);
        assertTrue(p.generated());
        assertFalse(p.fullName().isBlank());
        assertSame(p, NationalManagers.ensure(g, data(), "nowhere", LocalDate.of(1966, 6, 1)));

        // two men of one ability; the second is in far better spirits
        Player steady = man(1, 15f, 50, 40);
        Player lively = man(2, 15f, 50, 95);
        Club club = new Club("C");
        club.setId(1L);
        club.getPlayers().add(steady);
        club.getPlayers().add(lively);
        NationalSelection.Params one = new NationalSelection.Params(1, 0, null, 0, null);
        LocalDate day = LocalDate.of(1966, 6, 1);
        Player plain = NationalSelection.choose(List.of(club), "england", day, one, x -> false).men().get(0).player();
        assertEquals(steady.getId(), plain.getId(), "ties go by id with no manager");
        NationalManagers.Post form = new NationalManagers.Post("england", p.person(), true, NationalManagers.Trait.FORM,
                day);
        Player picked = NationalSelection.choose(List.of(club), "england", day, one, x -> false,
                NationalManagers.nudge(form, "england")).men().get(0).player();
        assertEquals(lively.getId(), picked.getId(), "a form manager takes the livelier man");
    }

    @Test
    void aRunOfDefeatsDismissesAGeneratedManagerButNotASourcedOneInTerm() {
        SaveGame g = game();
        NationalData d = data();
        LocalDate day = LocalDate.of(1966, 6, 1);
        NationalManagers.ensure(g, d, "nowhere", day);
        NationalManagers.Post ramsey = NationalManagers.ensure(g, d, "england", day);
        for (int i = 0; i < 4; i++) {
            NationalRecord.Entry e = new NationalRecord.Entry("m" + i, day.plusDays(i).toString(), "Friendly", "",
                    "nowhere", "england", 0, 3, List.of(), List.of(), List.of(), List.of(), "x");
            NationalManagers.result(g, d, e);
        }
        assertNull(NationalManagers.post(g, "nowhere"), "dismissed");
        assertNotNull(NationalManagers.post(g, "england"), "Ramsey stays in his term");
        assertTrue(ramsey.confidence() > 60);
        assertEquals("dismissed", g.getNationalManagerNews().get(0).kind());
        assertNotNull(NationalManagers.ensure(g, d, "nowhere", day.plusDays(10)), "another is appointed");
        assertEquals(List.of("dismissed", "appointed"),
                g.getNationalManagerNews().stream().map(NationalManagers.News::kind).toList());
    }

    @Test
    void theRowChangingTheManagerIsNewsAndTheLineReadsAppointedManagerOf() {
        SaveGame g = game();
        NationalData d = data();
        NationalManagers.ensure(g, d, "scotland", LocalDate.of(1965, 6, 1));
        NationalManagers.Post later = NationalManagers.ensure(g, d, "scotland", LocalDate.of(1966, 3, 1));
        assertEquals("John Prentice", later.fullName());
        List<NationalManagers.News> news = NationalManagers.newsBetween(g, LocalDate.of(1966, 2, 1),
                LocalDate.of(1966, 4, 1));
        assertEquals(1, news.size());
        assertEquals("appointed", news.get(0).kind());
        assertEquals("John Prentice", news.get(0).name());
        assertEquals("scotland", news.get(0).country());
    }
}
