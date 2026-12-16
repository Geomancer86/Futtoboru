package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * NAT-18 (D88): the player's offer needs a window of his body and of the opponent's, a side that exists on the day,
 * notice, a free day and room in the window; the answer is deterministic; an accepted match joins the fixtures the
 * desk lists and InternationalPlay plays.
 */
@Tag("slow") // D111: 11 s, over the 2 s of a per-merge test
class NationalFriendliesTests extends BaseTest {

    private static final GameData.Source BASE = new GameData.ClasspathSource("gamedata");
    private static final String SRC = "\"confidence\": \"placeholder\", \"sources\": []";
    private static final String WINDOWS = "[{\"id\": \"win-fa-may\", \"body\": \"football-association\","
            + " \"from\": \"1888-09-01\", \"kind\": \"friendly\", \"months\": [5], \"maxMatches\": 2, \"assembleDays\": 0, \"releaseDays\": 0, " + SRC + "},"
            + " {\"id\": \"win-sfa-may\", \"body\": \"scottish-fa\", \"from\": \"1888-09-01\", \"kind\": \"friendly\","
            + " \"months\": [5, 6], \"maxMatches\": 2, \"assembleDays\": 0, \"releaseDays\": 0, " + SRC + "}]";

    private static AwayWindows windows() {
        Map<String, String> files = new HashMap<>();
        files.put("core/internationals/windows.json", WINDOWS);
        return AwayWindows.of(GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                return files.containsKey(path) ? files.get(path) : BASE.read(path);
            }

            @Override
            public List<String> listJson(String folder) {
                return BASE.listJson(folder);
            }

            @Override
            public List<String> listFolders() {
                return BASE.listFolders();
            }
        }));
    }

    private static SaveGame manager() {
        SaveGame g = new SaveGame();
        g.setSeed(21L);
        Person me = new Person();
        me.setId(7L);
        g.setOwner(me);
        NationalJob.appoint(g, "england", LocalDate.of(1889, 1, 1), true, null);
        return g;
    }

    private static NationalFriendlies.Reply offer(SaveGame g, LocalDate d, String opp, AwayWindows w) {
        return NationalFriendlies.offer(g, LocalDate.of(1889, 4, 1), d, opp, true, w, (c, day) -> !c.equals("ghost"),
                c -> "europe");
    }

    @Test
    void theOfferFollowsTheWindowsAndJoinsTheFixtures() {
        AwayWindows w = windows();
        SaveGame g = manager();
        assertEquals(NationalFriendlies.R_NO_WINDOW, offer(g, LocalDate.of(1889, 7, 10), "scotland", w).reason());
        assertEquals(NationalFriendlies.R_NO_SIDE, offer(g, LocalDate.of(1889, 5, 10), "ghost", w).reason());
        assertEquals(NationalFriendlies.R_NOTICE,
                NationalFriendlies.offer(g, LocalDate.of(1889, 5, 8), LocalDate.of(1889, 5, 10), "scotland", true, w,
                        (c, day) -> true, c -> "europe").reason());
        LocalDate accepted = null;
        for (int d = 5; d <= 28 && accepted == null; d++) {
            LocalDate day = LocalDate.of(1889, 5, d);
            NationalFriendlies.Reply r = offer(g, day, "scotland", w);
            assertEquals(r.accepted(), r.fixture() != null);
            if (r.accepted()) {
                accepted = day;
                assertEquals("england", r.fixture().home());
                assertTrue(CallUps.withAi(g, LocalDate.of(1889, 4, 1), List.of()).contains(r.fixture()));
                assertEquals(NationalFriendlies.R_BUSY, offer(g, day, "scotland", w).reason());
            } else {
                assertEquals(NationalFriendlies.R_DECLINED, r.reason());
            }
        }
        assertFalse(accepted == null, "some day of May is accepted");
        assertEquals(1, g.getArrangedFriendlies().size());
    }

    @Test
    void theAnswerIsDeterministicAndTheWindowHoldsTwo() {
        AwayWindows w = windows();
        int taken = 0;
        SaveGame g = manager();
        SaveGame h = manager();
        for (int d = 5; d <= 30; d++) {
            LocalDate day = LocalDate.of(1889, 5, d);
            NationalFriendlies.Reply a = offer(g, day, "scotland", w);
            NationalFriendlies.Reply b = offer(h, day, "scotland", w);
            assertEquals(a.accepted(), b.accepted(), "same seed, same answer");
            if (a.accepted()) {
                taken++;
            }
        }
        assertEquals(2, taken, "maxMatches 2 in the window: the third offer finds no room");
    }
}
