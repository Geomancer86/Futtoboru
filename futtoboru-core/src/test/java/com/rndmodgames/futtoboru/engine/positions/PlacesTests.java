package com.rndmodgames.futtoboru.engine.positions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;

/**
 * POS-a (D31, D80): a man's place is read through the day and his club's country: River Plate 1965 and Manchester
 * United 1965-66 show the modern places (back four, midfield, wingers, striker), an 1888 squad keeps the old words
 * exactly, and the set follows the country, not England.
 */
class PlacesTests {

    @Test
    void riverPlate1965ShowsModernPlaces() throws IOException {
        Club river = club("argentina", squad("gamedata/season-1965/seasons/1965/squads.json", "river-plate-buenos-aires"));
        assertModernSquad(river, LocalDate.of(1965, 4, 4));
    }

    @Test
    void manchesterUnited1965_66ShowsModernPlaces() throws IOException {
        Club united = club("england", squad("gamedata/season-1965-66/seasons/1965-66/squads.json",
                "newton-heath")); // Manchester United keeps its founding club id (stable ids, renamed by date)
        assertModernSquad(united, LocalDate.of(1965, 8, 21));
    }

    @Test
    void an1888SquadKeepsTheOldPlacesExactly() throws IOException {
        Club preston = club("england", squad("gamedata/core/seasons/1888-89/squads.json", "preston-north-end"));
        LocalDate day = LocalDate.of(1888, 9, 8);
        assertFalse(Places.modernAt(day, "england"));
        for (Player p : preston.getPlayers()) {
            Place place = Places.of(p, preston, day);
            assertEquals(p.getPosition(), place.position(), "an old place is the stored position itself");
            assertEquals(p.getPosition().labelKey(day), place.labelKey(day));
            assertEquals("position_abbr_" + p.getPosition().name().toLowerCase(java.util.Locale.ROOT),
                    place.abbreviationKey());
        }
    }

    @Test
    void theSetFollowsTheCountryAndSidesAreShared() {
        LocalDate day = LocalDate.of(1962, 9, 1);
        assertTrue(Places.modernAt(day, "argentina"), "Argentina has its own earlier row");
        assertFalse(Places.modernAt(day, "england"), "England reads the rows with no country, like any other");
        assertFalse(Places.modernAt(day, null));
        // the libero is a place only where the era has it
        Player libero = man(Position.SWEEPER, 10f);
        assertEquals("sw", Places.of(libero, "italy", LocalDate.of(1965, 9, 1)).id());
        assertEquals("cb", Places.of(libero, "england", LocalDate.of(1965, 9, 1)).id());
        // two full backs of one natural side: one right back, one left back
        Player a = man(Position.FULL_BACK, 10f);
        Player b = man(Position.FULL_BACK, 10f);
        Map<Player, Place> squad = Places.ofSquad(List.of(a, b), "england", LocalDate.of(1965, 9, 1));
        assertEquals("rb", squad.get(a).id());
        assertEquals("lb", squad.get(b).id());
        // a third full back strong in the air is read as a centre back; the two wide men keep the sides
        Player stopper = man(Position.FULL_BACK, 10f);
        stopper.setHeading(18f);
        squad = Places.ofSquad(List.of(stopper, a, b), "england", LocalDate.of(1965, 9, 1));
        assertEquals("cb", squad.get(stopper).id());
        assertEquals(Set.of("rb", "lb"), Set.of(squad.get(a).id(), squad.get(b).id()));
        assertEquals(Position.FULL_BACK, stopper.getPosition(), "the stored position is never changed");
        // a half back's skills choose: a tackler holds, a passer runs the middle
        Player tackler = man(Position.HALF_BACK, 10f);
        tackler.setTackling(18f);
        Player passer = man(Position.HALF_BACK, 10f);
        passer.setPassing(18f);
        assertEquals("dm", Places.of(tackler, "england", LocalDate.of(1965, 9, 1)).id());
        assertEquals("cm", Places.of(passer, "england", LocalDate.of(1965, 9, 1)).id());
        assertEquals(Place.Line.MIDFIELD, Places.of(passer, "england", LocalDate.of(1965, 9, 1)).line());
    }

    private static void assertModernSquad(Club club, LocalDate day) {
        assertTrue(club.getPlayers().size() >= 11, "a squad of " + club.getPlayers().size());
        Set<String> ids = new TreeSet<>();
        for (Player p : club.getPlayers()) {
            Place place = Places.of(p, club, day);
            assertNotNull(place);
            assertTrue(place.modern(), p.getPosition() + " reads as a modern place, got " + place.id());
            assertTrue(place.labelKey(day).startsWith("position_place_"));
            assertTrue(place.from().contains(p.getPosition()), "the stored position is only read");
            ids.add(place.id());
        }
        assertTrue(ids.contains("gk"), ids.toString());
        assertTrue(ids.contains("rb") && ids.contains("lb") || ids.contains("cb"), "a back line: " + ids);
        assertTrue(ids.contains("dm") || ids.contains("cm") || ids.contains("am"), "a midfield: " + ids);
        assertTrue(ids.contains("st") || ids.contains("rw") || ids.contains("lw"), "an attack: " + ids);
        Set<Place.Line> lines = new TreeSet<>();
        for (Place p : Places.ofSquad(club.getPlayers(), com.rndmodgames.futtoboru.engine.country.CountryContext.of(club),
                day).values()) {
            lines.add(p.line());
        }
        assertEquals(Set.of(Place.Line.values()), lines, "every line is filled");
    }

    private static Player man(Position position, float dexterity) {
        Player p = new Player();
        p.setPosition(position);
        p.setDexterity(dexterity);
        return p;
    }

    private static Club club(String country, List<Player> players) {
        Country c = new Country();
        c.setDataId(country);
        Club club = new Club("test");
        club.setCountry(c);
        club.setPlayers(players);
        return club;
    }

    /** The squad's men with a stored position (a "forward" line word gives no slot here; GameData gives it one). */
    private static List<Player> squad(String path, String clubId) throws IOException {
        JsonValue root;
        try (InputStream in = PlacesTests.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, path);
            root = new JsonReader().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        JsonValue list = root.isArray() ? root : root.get("records");
        List<Player> out = new ArrayList<>();
        for (JsonValue sq = list.child; sq != null; sq = sq.next) {
            if (!clubId.equals(sq.getString("club", ""))) {
                continue;
            }
            JsonValue positions = sq.get("positions");
            for (JsonValue e = positions == null ? null : positions.child; e != null; e = e.next) {
                String word = e.getString("position", null);
                Position pos = "forward".equals(word) ? Position.CENTRE_FORWARD : Position.fromDataId(word);
                if (pos != null) {
                    out.add(man(pos, out.size()));
                }
            }
        }
        return out;
    }
}
