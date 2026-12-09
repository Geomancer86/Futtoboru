package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter.OutputType;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.internationals.NationalDesk;
import com.rndmodgames.futtoboru.engine.internationals.NationalJob;
import com.rndmodgames.futtoboru.engine.internationals.NationalManagers;
import com.rndmodgames.futtoboru.engine.internationals.NationalPost;
import com.rndmodgames.futtoboru.system.save.GameFingerprint;
import com.rndmodgames.futtoboru.engine.internationals.NationalRecord;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * NAT-14a: a 1965-66 career whose manager takes the Scotland post on his first day and leaves his club goes on with no
 * club for 30 days the way the Continue button goes: no crash, the squad called up for a (test pack's) friendly and the
 * match played into the national record; a save on day 20 (the squad called up, the match to come) loads back to the same state (his post, his side's manager
 * state held by the loaded owner himself); a save of the format before (v15) loads unchanged, with no post.
 */
@Tag("slow")
class NationalDeskCareerTest extends BaseTest {

    static final String FIXTURE = "natdesk-1965-04-24-scotland-v-england";
    static final LocalDateTime STAMP = LocalDateTime.of(2026, 12, 9, 12, 0);
    static final int DAYS = 30;
    /** the day saved: after the call-up (seven days ahead), before the match */
    static final int MID_DAY = 20;

    static File modsBefore;
    static Career1965 run;
    static LocalDate start;
    /** the save before the appointment, as a v15 save */
    static String beforePost;
    /** the save on day 15, and the same game loaded back and saved again */
    static String mid;
    static String midAgain;
    static String midLive;
    static SaveGame midLoaded;
    static final List<String> problems = new ArrayList<>();
    static int moved;

    @BeforeAll
    static void play() throws Exception {
        modsBefore = GameData.getModsFolder();
        GameData.setModsFolder(new File(NationalDeskCareerTest.class.getClassLoader().getResource("natdesk/data").toURI()));
        run = Career1965.start();
        start = run.today();
        beforePost = SaveCodec.encode(run.game, "NAT-14a before", STAMP);
        NationalJob.appoint(run.game, "scotland", start, true, run.engine.getMessageManager());
        for (int day = 0; day < DAYS && problems.isEmpty(); day++) {
            if (day == MID_DAY) {
                mid = SaveCodec.encode(run.game, "NAT-14a mid", STAMP);
                LoadResult back = SaveCodec.decode(mid);
                SaveCodec.rebind(run.game); // the live game plays on (FIX-CLUBREF)
                assertTrue(back.isLoaded(), back.toString());
                midLoaded = back.getGame();
                midLive = national(run.game);
                midAgain = national(midLoaded);
                SaveCodec.rebind(run.game);
            }
            try {
                playDay(run.game, run.engine);
            } catch (RuntimeException | AssertionError e) {
                problems.add(run.today() + ": " + e);
                e.printStackTrace();
            }
        }
    }

    @AfterAll
    static void finish() {
        GameData.setModsFolder(modsBefore);
        Career1965.finish();
    }

    /** presses the main button until the date moves on (mandatory letters read, as the player does) */
    static void playDay(SaveGame game, FuttoboruGameEngine engine) {
        LocalDateTime before = game.getGameDate();
        for (int press = 0; press < 8; press++) {
            for (Message m : game.getAllMessages()) {
                if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                    m.setIsRead(true);
                    m.setIsMandatory(false);
                }
            }
            if (engine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                engine.playMatchAndContinue();
            } else if (engine.getNextGameAction() == FuttoboruGameEngine.NATIONAL_MATCH_ACTION) {
                // NAT-19: the player's own international is a match day; he plays it from the national screen
                engine.playNational();
                engine.continueGame();
            } else {
                engine.continueGame();
            }
            if (game.getGameDate().isAfter(before)) {
                moved++;
                return;
            }
        }
        problems.add(before.toLocalDate() + ": the day did not move (action " + engine.getNextGameAction() + ")");
    }

    @Test
    void theCareerRunsThirtyDaysWithNoClubAndTheSidePlays() {
        assertTrue(problems.isEmpty(), problems.toString());
        assertEquals(DAYS, moved);
        assertEquals(start.plusDays(DAYS), run.today());
        assertNull(run.game.getCurrentClub(), "he has no club");
        assertTrue(NationalJob.deskOnly(run.game));
        assertTrue(NationalRecord.has(run.game, FIXTURE), "the friendly was played");
        assertTrue(letter(run.game, NationalJob.MSG_SQUAD), "the desk got the squad letter");
        assertTrue(letter(run.game, NationalJob.MSG_APPOINTED), "the appointment letter");
        NationalManagers.Post side = NationalManagers.post(run.game, "scotland");
        assertNotNull(side);
        assertTrue(side.player());
        assertSame(run.game.getOwner(), side.person());
        assertEquals(1, side.played(), "one match in charge");
        NationalDesk desk = NationalDesk.of(run.game, run.today());
        assertNotNull(desk);
        assertEquals(FIXTURE, desk.results().get(0).fixtureId(), "the desk shows the result");
        assertNull(run.game.getOwner().getJoblessSince(), "a national manager is not out of work");
    }

    @Test
    void aSaveMidWayLoadsToTheSameState() {
        assertNotNull(mid);
        assertEquals(midLive, midAgain, "the loaded game is the saved one");
        assertEquals("scotland", midLoaded.getNationalPost().country());
        assertEquals(start, midLoaded.getNationalPost().since());
        assertNull(midLoaded.getCurrentClub());
        NationalManagers.Post side = NationalManagers.post(midLoaded, "scotland");
        assertNotNull(side);
        assertSame(midLoaded.getOwner(), side.person(), "the loaded post is the loaded owner's");
    }

    @Test
    void aVersion15SaveLoadsUnchangedWithNoPost() {
        JsonValue root = new JsonReader().parse(beforePost);
        root.get("saveVersion").set(15, null);
        root.get("game").remove("nationalPost");
        LoadResult loaded = SaveCodec.decode(root.toJson(OutputType.json));
        SaveCodec.rebind(run.game);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame old = loaded.getGame();
        assertNull(old.getNationalPost());
        assertNotNull(old.getCurrentClub(), "his club is his");
        assertEquals(start, old.getGameDate().toLocalDate());
    }

    /**
     * the game's state as the round trip compares it: the {@link GameFingerprint} (clubs, squads, fixtures, tables,
     * letters...) plus the national state this card adds (his post, every side's manager state, the record, call-ups)
     */
    static String national(SaveGame game) {
        StringBuilder out = new StringBuilder(GameFingerprint.of(game).toString());
        NationalPost post = game.getNationalPost();
        out.append("\npost ").append(post == null ? null : post.country() + " since " + post.since());
        for (NationalManagers.Post p : game.getNationalManagers()) {
            out.append("\nmanager ").append(p.country()).append(' ').append(p.fullName()).append(" player=")
                    .append(p.player()).append(" conf=").append(p.confidence()).append(" played=").append(p.played());
        }
        for (NationalManagers.News n : game.getNationalManagerNews()) {
            out.append("\nnews ").append(n.day()).append(' ').append(n.kind()).append(' ').append(n.country());
        }
        out.append("\nrecord ").append(game.getNationalRecord().size());
        for (com.rndmodgames.futtoboru.data.Club c : game.getAllClubs()) {
            for (com.rndmodgames.futtoboru.data.Player p : c.getPlayers()) {
                if (p != null && p.getCallUpMatch() != null) {
                    out.append("\ncalled ").append(p.getId()).append(' ').append(p.getCallUpMatch());
                }
            }
        }
        return out.toString();
    }

    private static boolean letter(SaveGame game, String type) {
        for (Message m : game.getAllMessages()) {
            if (m != null && type.equals(m.getMessageType())) {
                return true;
            }
        }
        return false;
    }
}
