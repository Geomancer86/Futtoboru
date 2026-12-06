package com.rndmodgames.futtoboru.engine.club;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.Ladder;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;

/**
 * MGR-02 (D73, MANAGER_CAREER §2.4, §3, §5): {@link ClubRoles} gives a club's rung by date (sourced club dates exact in
 * Historical, the country's date plus a seeded delay otherwise), who holds each power, and the world-mode rules.
 */
class ClubRolesTests {

    private static final Ladder SHIPPED = Ladder.parse(Arrays.asList(new JsonReader()
            .parse(new GameData.ClasspathSource("gamedata").read("core/roles/ladder.json")).child));

    private static Club club(String id, String country, Double stature) {
        Club c = new Club(id);
        c.setId((long) id.hashCode());
        c.setDataId(id);
        Country k = new Country();
        k.setDataId(country);
        c.setCountry(k);
        c.setStature(stature);
        return c;
    }

    private static Club ground(Club c, int capacity) {
        com.rndmodgames.futtoboru.data.Stadium s = new com.rndmodgames.futtoboru.data.Stadium();
        s.setCapacity(capacity);
        c.setStadium(s);
        return c;
    }

    @Test
    void theSizeIsTheGroundAndNotTheStature() {
        // FIX-STARTPOST: the New Game card reads the size before any stature exists; the game reads the same
        assertEquals(3, ClubRoles.sizeBand(club("no-ground", "england", 95.0)));
        assertEquals(1, ClubRoles.sizeBand(ground(club("a", "england", null), 1500)));
        assertEquals(3, ClubRoles.sizeBand(ground(club("b", "england", null), 8000)));
        assertEquals(5, ClubRoles.sizeBand(ground(club("c", "england", null), 25000)));
        Club c = ground(club("d", "england", null), 12000);
        ClubRoles r = roles(WorldMode.HISTORICAL, 9L);
        LocalDate before = r.rungFrom(c, "manager");
        c.setStature(90.0);
        assertEquals(before, r.rungFrom(c, "manager"), "a stature set at the start moves no date");
    }

    private static ClubRoles roles(WorldMode mode, long seed) {
        return roles(SHIPPED, mode, new HashMap<>(), seed);
    }

    private static ClubRoles roles(Ladder ladder, WorldMode mode, Map<String, String> world, long seed) {
        return new ClubRoles(ladder, mode, world, RandomSource.seeded(seed));
    }

    @Test
    void aSourcedClubTakesItsRungOnItsOwnDate() {
        ClubRoles r = roles(WorldMode.HISTORICAL, 1L);
        Club wolves = club("wolverhampton-wanderers", "england", 50.0);
        assertEquals(LocalDate.of(1885, 8, 1), r.rungFrom(wolves, "secretary-manager"));
        assertEquals("secretary", r.rungOf(wolves, LocalDate.of(1885, 7, 31)));
        assertEquals("secretary-manager", r.rungOf(wolves, LocalDate.of(1885, 8, 1)));
        assertEquals("secretary-manager", r.rungOf(wolves, LocalDate.of(1888, 9, 8)));
        Club stoke = club("stoke", "england", 50.0);
        assertEquals("secretary-manager", r.rungOf(stoke, LocalDate.of(1884, 1, 1)));
        assertEquals("secretary", r.rungOf(stoke, LocalDate.of(1883, 12, 31)));
        // no sourced manager date: the country's 1921 plus his delay, never before it
        LocalDate manager = r.rungFrom(wolves, "manager");
        assertFalse(manager.isBefore(LocalDate.of(1921, 1, 1)));
        assertEquals("manager", r.rungOf(wolves, manager));
        assertEquals("secretary-manager", r.rungOf(wolves, manager.minusDays(1)));
    }

    @Test
    void anUnsourcedClubLagsItsCountryBySeededDelayStableAcrossRuns() {
        Club villa = club("aston-villa", "england", 50.0);
        LocalDate a = roles(WorldMode.HISTORICAL, 42L).rungFrom(villa, "secretary-manager");
        LocalDate b = roles(WorldMode.HISTORICAL, 42L).rungFrom(villa, "secretary-manager");
        assertEquals(a, b);
        LocalDate country = LocalDate.of(1884, 1, 1);
        assertFalse(a.isBefore(country));
        assertTrue(a.isBefore(country.plusYears(31)), a.toString()); // at most 2 x 10 x 1.5 years
        assertEquals("secretary", roles(WorldMode.HISTORICAL, 42L).rungOf(villa, a.minusDays(1)));
        assertEquals("secretary-manager", roles(WorldMode.HISTORICAL, 42L).rungOf(villa, a));
        // the base rung has no delay; the seed moves the date
        assertEquals(LocalDate.of(1863, 10, 26), roles(WorldMode.HISTORICAL, 42L).rungFrom(villa, "secretary"));
        boolean moved = false;
        for (long seed = 1; seed < 6; seed++) {
            moved |= !a.equals(roles(WorldMode.HISTORICAL, seed).rungFrom(villa, "secretary-manager"));
        }
        assertTrue(moved);
    }

    @Test
    void biggerClubsReachTheRungEarlierOnAverage() {
        long great = 0;
        long parish = 0;
        for (int i = 0; i < 200; i++) {
            ClubRoles r = roles(WorldMode.HISTORICAL, i);
            great += r.rungFrom(ground(club("big-" + i, "england", 50.0), 30000), "manager").toEpochDay();
            parish += r.rungFrom(ground(club("small-" + i, "england", 50.0), 1000), "manager").toEpochDay();
        }
        assertTrue(great < parish);
    }

    @Test
    void theHolderOfEachPowerFollowsTheRung() {
        ClubRoles r = roles(WorldMode.HISTORICAL, 7L);
        Club wolves = club("wolverhampton-wanderers", "england", 50.0);
        LocalDate secretary = LocalDate.of(1885, 1, 1);
        assertEquals("committee", r.holderOf(wolves, "select", secretary));
        assertEquals("committee", r.holderOf(wolves, "fee", secretary));
        assertEquals("captain", r.holderOf(wolves, "tactics", secretary));
        LocalDate sm = LocalDate.of(1889, 1, 1);
        assertEquals("top-post", r.holderOf(wolves, "sign", sm));
        assertEquals("top-post", r.holderOf(wolves, "tactics", sm));
        assertEquals("committee", r.holderOf(wolves, "staff", sm));
        String select = r.holderOf(wolves, "select", sm);
        assertTrue("committee".equals(select) || "top-post".equals(select), select);
        assertEquals(select, roles(WorldMode.HISTORICAL, 7L).holderOf(wolves, "select", sm)); // stable
        LocalDate manager = r.rungFrom(wolves, "manager");
        assertEquals("top-post", r.holderOf(wolves, "select", manager));
        assertEquals("chairman", r.holderOf(wolves, "appoint", manager));
        assertEquals("committee", r.holderOf(wolves, "fee", manager));
        assertNull(r.holderOf(wolves, "no-such-power", manager));
        // the club-by-club choice is seeded per club: across clubs both sides occur
        boolean committee = false;
        boolean top = false;
        for (int i = 0; i < 40; i++) {
            String h = r.holderOf(club("c-" + i, "england", 50.0), "select", LocalDate.of(1920, 1, 1));
            committee |= "committee".equals(h);
            top |= "top-post".equals(h);
        }
        assertTrue(committee && top);
    }

    @Test
    void aSourcedSelectWins() {
        String json = "[{\"id\": \"ladder\", \"rungs\": [" + rung("secretary", 1, null) + ","
                + rung("secretary-manager", 2, "top-post") + "], \"countries\": [{\"country\": \"england\","
                + " \"rungs\": [{\"of\": \"secretary\", \"from\": \"1863\"}, {\"of\": \"secretary-manager\","
                + " \"from\": \"1884\"}], \"labels\": [], \"clubs\": [{\"club\": \"stoke\", \"select\": \"top-post\","
                + " \"rungs\": [{\"of\": \"secretary-manager\", \"from\": \"1884\"}]},"
                + " {\"club\": \"wolverhampton-wanderers\", \"select\": \"committee\","
                + " \"rungs\": [{\"of\": \"secretary-manager\", \"from\": \"1885-08\"}]}]}]}]";
        Ladder l = Ladder.parse(Arrays.asList(new JsonReader().parse(json).child));
        LocalDate d = LocalDate.of(1890, 1, 1);
        for (long seed = 0; seed < 5; seed++) {
            ClubRoles r = roles(l, WorldMode.HISTORICAL, new HashMap<>(), seed);
            assertEquals("top-post", r.holderOf(club("stoke", "england", 50.0), "select", d));
            assertEquals("committee", r.holderOf(club("wolverhampton-wanderers", "england", 50.0), "select", d));
        }
    }

    private static String rung(String id, int rank, String or) {
        StringBuilder b = new StringBuilder("{\"id\": \"" + id + "\", \"rank\": " + rank + ", \"name\": \"" + id
                + "\", \"powers\": [");
        List<String> ps = new ArrayList<>(Ladder.POWERS);
        for (int i = 0; i < ps.size(); i++) {
            b.append(i > 0 ? "," : "").append("{\"power\": \"").append(ps.get(i)).append("\", \"holder\": \"committee\"");
            if (or != null && "select".equals(ps.get(i))) {
                b.append(", \"or\": \"").append(or).append("\"");
            }
            b.append("}");
        }
        return b.append("]}").toString();
    }

    @Test
    void livingMovesSourcedDatesALittleAndSandboxIsFree() {
        Club wolves = club("wolverhampton-wanderers", "england", 50.0);
        LocalDate sourced = LocalDate.of(1885, 8, 1);
        boolean moved = false;
        for (long seed = 0; seed < 10; seed++) {
            LocalDate living = roles(WorldMode.LIVING_HISTORY, seed).rungFrom(wolves, "secretary-manager");
            assertEquals(living, roles(WorldMode.LIVING_HISTORY, seed).rungFrom(wolves, "secretary-manager"));
            assertFalse(living.isBefore(sourced.minusMonths(ClubRoles.LIVING_JITTER_MONTHS)));
            assertFalse(living.isAfter(sourced.plusMonths(ClubRoles.LIVING_JITTER_MONTHS)));
            assertEquals(sourced, roles(WorldMode.HISTORICAL, seed).rungFrom(wolves, "secretary-manager"));
            moved |= !living.equals(sourced);
        }
        assertTrue(moved);
        // Sandbox: the player's choice on any date; without one, the Living dates
        Map<String, String> world = new HashMap<>();
        world.put(ClubRoles.SANDBOX_RUNG_KEY + "wolverhampton-wanderers", "manager");
        ClubRoles sandbox = roles(SHIPPED, WorldMode.SANDBOX, world, 3L);
        assertEquals("manager", sandbox.rungOf(wolves, LocalDate.of(1880, 1, 1)));
        assertEquals("top-post", sandbox.holderOf(wolves, "select", LocalDate.of(1880, 1, 1)));
        assertEquals(roles(WorldMode.LIVING_HISTORY, 3L).rungFrom(wolves, "secretary-manager"),
                roles(SHIPPED, WorldMode.SANDBOX, new HashMap<>(), 3L).rungFrom(wolves, "secretary-manager"));
    }

    @Test
    void aClubOutsideTheLadderIsASecretaryClub() {
        ClubRoles r = roles(WorldMode.HISTORICAL, 1L);
        Club nowhere = club("nowhere-fc", "atlantis", 50.0);
        assertEquals("secretary", r.rungOf(nowhere, LocalDate.of(1965, 8, 1)));
        assertNull(r.rungFrom(nowhere, "manager"));
        assertEquals("committee", r.holderOf(nowhere, "select", LocalDate.of(1965, 8, 1)));
        Club early = club("aston-villa", "england", 50.0);
        assertEquals("secretary", r.rungOf(early, LocalDate.of(1850, 1, 1)));
        assertNotNull(r.rungFrom(early, "manager"));
    }
}
