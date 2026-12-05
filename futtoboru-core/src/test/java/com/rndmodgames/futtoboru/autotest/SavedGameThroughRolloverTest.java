package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * S2-SHAKE: the producer's weekend playtest is season 2 from a season-1 save. The v0.6.1 autumn save is loaded as the
 * player's Load does, played by the bot to 15 October 1889 (through the 1889 rollover) with the per-day invariants,
 * and the season-2 state is checked: finances start, history, the squad of the player's club, the League's fixtures.
 */
@Tag("slow")
class SavedGameThroughRolloverTest {

    static final String FIXTURE = "/saves/v0.6.1_1888-89_autumn.json.gz";
    static final LocalDate STOP = LocalDate.of(1889, 10, 15);

    @TempDir
    static Path folder;

    private static Futtoboru app;

    @BeforeAll
    static void preload() {
        SaveLoadSystem.setGameFolder(folder.toFile());
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        app = new Futtoboru(1888);
        new HeadlessApplication(app, config);
        BaseTest.awaitHeadlessCreate();
    }

    @AfterAll
    static void restore() {
        SaveLoadSystem.setGameFolder(null);
    }

    static SaveGame load() throws Exception {
        try (InputStream raw = SavedGameThroughRolloverTest.class.getResourceAsStream(FIXTURE);
                InputStream in = new GZIPInputStream(raw)) {
            LoadResult r = SaveCodec.decode(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            assertTrue(r.isLoaded(), r.toString());
            return r.getGame();
        }
    }

    @Test
    void aSeasonOneSavePlaysThroughTheRolloverToOctober1889() throws Exception {
        SaveGame game = load();
        Club own = game.getCurrentClub();
        assertNotNull(own);
        Map<Long, Integer> ageBefore = new HashMap<>();
        for (Player p : own.getPlayers()) {
            ageBefore.put(p.getId(), (int) java.time.temporal.ChronoUnit.YEARS.between(p.getPerson().getBirthDate(), game.getGameDate()));
        }
        int squadBefore = own.getPlayers().size();
        PlayerBot bot = PlayerBot.loaded(app, game, 1888);
        List<String> errors = new ArrayList<>();
        Log.ErrorListener listener = (category, tag, message, error) -> errors
                .add(category + "/" + tag + ": " + message + (error != null ? " (" + error + ")" : ""));
        Log.addErrorListener(listener);
        try {
            while (bot.today().isBefore(STOP)) {
                LocalDate today = bot.today();
                String w = "saved game, " + today;
                SaveGame before = bot.game();
                Map<String, Integer> fit = bot.playDay();
                assertTrue(errors.isEmpty(), w + " errors logged: " + errors);
                assertTrue(bot.game() == before, w + " the game object changed");
                assertEquals(today.plusDays(1), bot.today(), w);
                SaveGame g = bot.game();
                GameInvariants.oneClubPerMan(w, g);
                GameInvariants.oneLeaguePerClub(w, g);
                GameInvariants.todaysSides(w, g, fit, today);
                GameInvariants.noDeadEnd(w, g, app.getGameEngine().getNextGameAction());
                GameInvariants.wayForward(w, g, GameInvariants.Stop.of(app.getGameEngine(), g));
                if (bot.today().getDayOfWeek() == DayOfWeek.MONDAY) {
                    GameInvariants.matchesPlayedOnce(w, g, bot.today());
                    GameInvariants.tables(w, g);
                    GameInvariants.oneEditionPerSeason(w, g);
                    GameInvariants.finishedCupsLeaveNoTies(w, g);
                    GameInvariants.values(w, g, bot.today());
                    GameInvariants.injuriesHeal(w, g, bot.today());
                    GameInvariants.shortlistsAreSound(w, g);
                    GameInvariants.signingsAreSound(w, g);
                    GameInvariants.training(w, g);
                    GameInvariants.contracts(w, g, app.getGameEngine().getContractManager().runningSeason(g));
                }
                if (bot.today().getMonthValue() == 9 && bot.today().getDayOfMonth() == 1) {
                    GameInvariants.reElectionFillsPlaces(w, g);
                }
            }
        } finally {
            Log.removeErrorListener(listener);
            app.getGameEngine().getAutosave().setEnabled(false);
            app.awaitAutosave();
        }
        SaveGame g = bot.game();
        Club mine = g.getCurrentClub();
        assertNotNull(mine, "the player still has his club");
        SeasonTwo.check(g, mine, ageBefore, squadBefore);
    }
}
