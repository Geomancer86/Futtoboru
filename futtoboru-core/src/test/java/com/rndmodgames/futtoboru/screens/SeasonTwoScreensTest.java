package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.tables.club.ClubInfoScreenTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.PlayerBot;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.season.AnnualMeeting;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * S2-READY (D46): the screens and letters a second season shows the player. The autumn save is played once by the bot
 * through the end of 1888-89 and the summer; three snapshots are kept (the close of the season, the summer, the first
 * weeks of 1889-90) and each screen of the season-two path is built headless on the right one: it fits the window,
 * logs no error, shows no raw key and, from July 1889, no 1888-89 text where 1889-90 belongs.
 */
@Tag("slow")
class SeasonTwoScreensTest extends SaveScreenHarness {

    private static final LocalDate[] STOPS = { LocalDate.of(1889, 4, 29), LocalDate.of(1889, 6, 20),
            LocalDate.of(1889, 9, 21) };
    private static final String[] NAMES = { "close", "summer", "autumn" };
    private static final Map<String, String> SNAPSHOTS = new LinkedHashMap<>();
    private static final Pattern KEY_LIKE = Pattern.compile("[a-z][a-z0-9]*(_[a-z0-9]+)+");

    @BeforeAll
    static void playToSeasonTwo() throws Exception {
        Path folder = Files.createTempDirectory("s2ready");
        SaveLoadSystem.setGameFolder(folder.toFile());
        SaveGame game;
        try (InputStream raw = SeasonTwoScreensTest.class.getClassLoader().getResourceAsStream(SAVE);
                InputStream in = new GZIPInputStream(raw)) {
            LoadResult r = SaveCodec.decode(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            assertTrue(r.isLoaded(), r.toString());
            game = r.getGame();
        }
        PlayerBot bot = PlayerBot.loaded(application, game, 1888);
        int next = 0;
        while (next < STOPS.length) {
            bot.playDay();
            if (!bot.game().getGameDate().toLocalDate().isBefore(STOPS[next])) {
                SNAPSHOTS.put(NAMES[next], SaveCodec.encode(bot.game(), "s2", LocalDateTime.of(2000, 1, 1, 0, 0)));
                next++;
            }
        }
        application.getGameEngine().getAutosave().setEnabled(false);
        application.awaitAutosave();
        SaveLoadSystem.setGameFolder(null);
    }

    private void at(String name) {
        LoadResult r = SaveCodec.decode(SNAPSHOTS.get(name));
        assertTrue(r.isLoaded(), r.toString());
        game = r.getGame();
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
        openScreen(SIZES[0][0], SIZES[0][1]);
    }

    /** a screen of the season-two path, opened with what it needs selected */
    private void show(GameScreenId id, String where, boolean stale) {
        if (id == GameScreenId.LEAGUE_DETAIL) {
            screen.menuManager.setSelectedLeague(game.getMainAuthority().getLeagues().get(0));
        }
        screen.menuManager.openMenuEntry(id);
        frame();
        assertEquals(id, current(), where);
        soundButMainButton(where);
        String shown = text(stage().getRoot());
        List<String> bad = new ArrayList<>();
        for (Label l : visible(stage().getRoot(), Label.class)) {
            String t = l.getText().toString().trim();
            if (t.contains("???") || KEY_LIKE.matcher(t).matches()) {
                bad.add(t);
            }
        }
        if (!bad.isEmpty()) {
            fail(where + ": raw keys " + bad);
        }
        // a tenure that began then ("2 season(s), 1888-89 to now", the committee's members) names it by design
        String live = liveText(stage().getRoot()).replace("1888-89 to now", "");
        if (stale && live.contains("1888-89") && id != GameScreenId.HISTORY && id != GameScreenId.SEASON_PAGE
                && id != GameScreenId.INBOX && id != GameScreenId.LEAGUE_DETAIL /* its Past champions rows name 1888-89 by design */) {
            stale1888.add(where + ": 1888-89 text in season two:\n" + lines(live, "1888-89"));
        }
    }

    /** assertSound, but the Match Preview button of the shell listens through a capture listener (not counted) */
    private void soundButMainButton(String where) {
        assertFits(where);
        noErrors(where);
    }

    /** the visible text without the club's history cards (ground story, history, records), which name past seasons by design */
    private static String liveText(Actor a) {
        if (!a.isVisible() || ClubInfoScreenTable.HISTORY_CARD.equals(a.getName())) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        if (a instanceof Label) {
            sb.append(((Label) a).getText()).append('\n');
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                sb.append(liveText(c));
            }
        }
        return sb.toString();
    }

    @Test
    void theStaleCheckSkipsHistoryCardsButCatchesLiveText() {
        Table root = new Table();
        Table history = new Table();
        history.setName(ClubInfoScreenTable.HISTORY_CARD);
        history.add(new VisLabel("54 in 1888-89"));
        Table live = new Table();
        live.add(new VisLabel("Played in 1888-89 table"));
        root.add(history);
        root.add(live);
        String shown = liveText(root);
        assertTrue(shown.contains("Played in 1888-89 table"), "live text is checked");
        assertTrue(!shown.contains("54 in"), "history cards are skipped");
    }

    private final List<String> stale1888 = new ArrayList<>();

    private static String lines(String shown, String needle) {
        StringBuilder sb = new StringBuilder();
        for (String l : shown.split("\n")) {
            if (l.contains(needle)) {
                sb.append("  ").append(l).append('\n');
            }
        }
        return sb.toString();
    }

    @Test
    void theCloseOfTheSeasonShowsTheFinalTableAndTheMeeting() {
        at("close");
        for (GameScreenId id : new GameScreenId[] { GameScreenId.HOME, GameScreenId.INBOX, GameScreenId.COMPETITIONS,
                GameScreenId.LEAGUE_DETAIL, GameScreenId.HISTORY, GameScreenId.SCHEDULE, GameScreenId.FINANCES,
                GameScreenId.AUTHORITY }) {
            show(id, "close " + id, false);
        }
        Club mine = game.getCurrentClub();
        AnnualMeetingRecord meeting = AnnualMeeting.latestOf(game, mine);
        assertNotNull(meeting, "the club's annual meeting is held by 29 April");
        screen.menuManager.openSeasonPage(1888);
        frame();
        assertEquals(GameScreenId.SEASON_PAGE, current());
        assertSound("season page 1888");
        assertTrue(text(stage().getRoot()).contains("1888"), "the season page names its season");
        show(GameScreenId.ANNUAL_MEETING, "annual meeting", false);
    }

    @Test
    void theSummerShowsTheRetainedListRegistrationsAndTheLettersOfReElection() {
        at("summer");
        for (GameScreenId id : new GameScreenId[] { GameScreenId.HOME, GameScreenId.INBOX, GameScreenId.RETAINED_LIST,
                GameScreenId.REGISTRATIONS, GameScreenId.FINANCES, GameScreenId.MAIN_SQUAD, GameScreenId.AUTHORITY,
                GameScreenId.COMPETITIONS, GameScreenId.HISTORY, GameScreenId.SCHEDULE }) { // QOL2-U4: CALENDAR opens the merged Fixtures (SCHEDULE)
            show(id, "summer " + id, false);
        }
        for (Message m : new ArrayList<>(game.getAllMessages())) {
            if (m == null || Boolean.TRUE.equals(m.getIsDeleted()) || m.getMessageTime() == null
                    || m.getMessageTime().isBefore(LocalDateTime.of(1889, 5, 1, 0, 0))) {
                continue;
            }
            screen.menuManager.openMenuEntry(GameScreenId.INBOX);
            screen.menuManager.getInboxScreenTable().openLetter(m);
            frame();
            assertSound("letter " + m.getMessageType() + " of " + m.getMessageTime().toLocalDate());
        }
    }

    @Test
    void theFirstWeeksOfSeasonTwoAreInOrder() {
        at("autumn");
        for (GameScreenId id : new GameScreenId[] { GameScreenId.HOME, GameScreenId.SCHEDULE, // QOL2-U4: no separate CALENDAR screen
                GameScreenId.COMPETITIONS, GameScreenId.LEAGUE_DETAIL, GameScreenId.MAIN_SQUAD, GameScreenId.FINANCES,
                GameScreenId.INBOX, GameScreenId.RETAINED_LIST, GameScreenId.REGISTRATIONS, GameScreenId.AUTHORITY,
                GameScreenId.COMMITTEE, GameScreenId.CLUB_INFO }) {
            show(id, "autumn " + id, true);
        }
        assertTrue(stale1888.isEmpty(), String.join(System.lineSeparator(), stale1888));
    }
}
