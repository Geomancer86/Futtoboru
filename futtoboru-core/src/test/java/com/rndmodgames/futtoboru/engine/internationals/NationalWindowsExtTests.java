package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;

/**
 * NAT-D-WIN-EXT (D88): England, Scotland, Wales, Ireland and Argentina have their own dated international windows
 * and a named selector for 1946-64, 1973-80 (Argentina to 1989); a side's own rows win over its confederation's
 * default on the days they span.
 */
@Tag("slow") // D111: 15 s, over the 2 s of a per-merge test
class NationalWindowsExtTests extends BaseTest {

    private static AwayWindows windows() {
        GameData data = GameData.load(new GameData.ClasspathSource("gamedata"));
        assertTrue(data.getReport().getErrors().isEmpty(), data.getReport().getErrors().toString());
        return AwayWindows.of(data);
    }

    @Test
    void englandHasOwnWindowsAndASelectorIn1955And1978() {
        AwayWindows w = windows();
        NationalData.Window may55 = w.friendlyWindow("england", LocalDate.of(1955, 5, 18));
        assertNotNull(may55, "the May 1955 tour window");
        assertTrue(may55.id().startsWith("win-fa-1955"), "own row wins over the UEFA default: " + may55.id());
        NationalData.Window may78 = w.friendlyWindow("england", LocalDate.of(1978, 5, 15));
        assertNotNull(may78, "the May 1978 Home Championship window");
        assertTrue(may78.id().startsWith("win-fa-1978"), may78.id());
        assertEquals("Walter Winterbottom", w.national().selection("england", LocalDate.of(1955, 5, 18)).person());
        assertEquals("Ron Greenwood", w.national().selection("england", LocalDate.of(1978, 5, 15)).person());
    }

    @Test
    void argentinaHasOwnWindowsAndACoachIn1978And1986() {
        AwayWindows w = windows();
        NationalData.Window mar78 = w.friendlyWindow("argentina", LocalDate.of(1978, 4, 1));
        assertNotNull(mar78, "the spring 1978 friendlies");
        assertTrue(mar78.id().startsWith("win-afa-1978"), mar78.id());
        NationalData.Window mar86 = w.friendlyWindow("argentina", LocalDate.of(1986, 3, 26));
        assertNotNull(mar86);
        assertTrue(mar86.id().startsWith("win-afa-1986"), mar86.id());
        assertEquals("Cesar Luis Menotti", w.national().selection("argentina", LocalDate.of(1978, 6, 25)).person());
        assertEquals("Carlos Bilardo", w.national().selection("argentina", LocalDate.of(1986, 6, 29)).person());
    }

    @Test
    void theOtherBritishBodiesHaveRowsAndSelectors() {
        AwayWindows w = windows();
        assertNotNull(w.national().windows("scottish-fa", LocalDate.of(1978, 5, 14)).stream().findAny().orElse(null));
        assertNotNull(w.national().windows("fa-wales", LocalDate.of(1955, 10, 22)).stream().findAny().orElse(null));
        assertNotNull(w.national().windows("irish-fa", LocalDate.of(1976, 10, 13)).stream().findAny().orElse(null));
        assertEquals("Jock Stein", w.national().selection("scotland", LocalDate.of(1980, 1, 1)).person());
        assertEquals("Mike Smith", w.national().selection("wales", LocalDate.of(1978, 1, 1)).person());
        assertEquals("Danny Blanchflower", w.national().selection("ireland", LocalDate.of(1978, 1, 1)).person());
    }

    /** A friendly or qualifier window of a body keeps players from their clubs: never longer than 21 days (a tour or finals may be). */
    @Test
    void noFriendlyOrQualifierWindowRunsOverThreeWeeks() {
        String json = new GameData.ClasspathSource("gamedata").read("core/internationals/windows.json");
        int checked = 0;
        for (JsonValue r = new JsonReader().parse(json).child; r != null; r = r.next) {
            String kind = r.getString("kind");
            if (r.has("until") && ("friendly".equals(kind) || "qualifier".equals(kind))
                    && r.has("body")) { // every body row (FIX-WIN6572: the 1965-72 month slots too)
                long days = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.parse(r.getString("from")),
                        LocalDate.parse(r.getString("until")));
                assertTrue(days <= 21, r.getString("id") + " runs " + days + " days");
                checked++;
            }
        }
        assertTrue(checked > 400, "the body rows were read: " + checked);
    }
}
