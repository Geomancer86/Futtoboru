package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPOutputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * PACK-AR93: an Argentina 1893 career is deterministic (the same seed plays the same first weeks of the league to the
 * same save text) and its save loads back into the 1893 world with the league still on Argentina's calendar. With
 * {@code -Dfixture.write=argentina-1893} it also writes the save fixture {@link #FILE} into
 * {@code src/test/resources/saves/} (then {@code SaveFixturesLoadAllTests} loads it with every other fixture).
 */
@Tag("slow")
class StartSeason1893SaveTests extends BaseTest {

    static final long SEED = 1893L;
    static final LocalDate STOP = LocalDate.of(1893, 5, 8);
    static final LocalDateTime SAVED_AT = LocalDateTime.of(1893, 5, 8, 12, 0);
    static final String FILE = "v0.6.2_1893_argentina_may.json.gz";

    static String first;
    static String second;
    static int leagueMatches;

    @BeforeAll
    static void playTwice() {
        first = play();
        second = play();
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    /** a Lomas Athletic career from 1 January 1893 to {@link #STOP}, saved */
    static String play() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame();
        NewCareerBuilder builder = new NewCareerBuilder(app);
        Season preview = null;
        for (NewCareerBuilder.SeasonOption o : builder.seasons()) {
            if ("1893".equals(o.season().getDataId())) {
                preview = o.season();
            }
        }
        assertNotNull(preview, "1893 is offered");
        Season season = builder.useSeason(preview);
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1860, 7, 14, 0, 0));
        owner.setCountry(argentina);
        List<Country> selected = new ArrayList<>();
        selected.add(argentina);
        SaveGame game = builder.start(new NewCareerChoices().season(season).manager(owner).countries(selected)
                .startingCountry(argentina).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId("lomas-athletic")).seed(SEED));
        FuttoboruGameEngine engine = app.getGameEngine();
        for (int step = 0; step < 200 && game.getGameDate().toLocalDate().isBefore(STOP); step++) {
            for (Message m : game.getAllMessages()) {
                if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                    m.setIsRead(true);
                    m.setIsMandatory(false);
                }
            }
            if (engine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                engine.playMatchAndContinue();
            } else {
                engine.continueGame();
            }
        }
        leagueMatches = 0;
        for (Club c : game.getAllClubs()) {
            for (Match m : c.getPlayedMatches()) {
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                        && c.getId().equals(m.getHomeClubId()) && m.getMatchDateTime().getYear() == 1893) {
                    leagueMatches++;
                }
            }
        }
        return SaveCodec.encode(game, "Argentina 1893 (PACK-AR93)", SAVED_AT);
    }

    @Test
    void theSameSeedPlaysTheSameSeason() {
        assertTrue(leagueMatches >= 2, "the league has opened by " + STOP + ": " + leagueMatches + " matches");
        assertEquals(first, second, "same seed, same save text");
    }

    @Test
    void theSaveLoadsIntoThe1893World() throws IOException {
        LoadResult back = SaveCodec.decode(first);
        assertTrue(back.isLoaded(), back.toString());
        assertEquals("1893", DatabaseLoader.getInstance().getStartSeason(), "the world is rebuilt for 1893");
        SaveGame game = back.getGame();
        assertEquals(LocalDateTime.of(1893, 1, 1, 4, 0), game.getGameStartDate());
        assertEquals("lomas-athletic", game.getCurrentClub().getDataId());
        League argentine = null;
        for (League l : game.getMainAuthority().getLeagues()) {
            if ("argentine-primera-division".equals(l.getDataId())) {
                argentine = l;
            }
        }
        assertNotNull(argentine, "the Argentine league is in the save");
        assertEquals("argentina", argentine.getCountryDataId(), "it stays on Argentina's calendar");
        if ("argentina-1893".equals(System.getProperty("fixture.write"))) {
            Path out = Paths.get("src", "test", "resources", "saves", FILE);
            try (OutputStream raw = Files.newOutputStream(out); GZIPOutputStream z = new GZIPOutputStream(raw)) {
                z.write(first.getBytes(StandardCharsets.UTF_8));
            }
        }
    }
}
