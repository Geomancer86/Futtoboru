package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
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
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.tables.person.PersonDisplay;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SAVE-01: a career saved by the last release still loads. Each fixture under {@code saves/} was written by the
 * tagged build (a throw-away test on the tag, seed 1888, Preston North End) and is never rewritten; a later format
 * change adds a migration step instead. Slow tier: a headless start plus a 15 MB decode is about 2 s.
 */
@Tag("slow")
class SaveFixtureTests {

    /**
     * v0.6.1-alpha (saveVersion 3), new game played 200 days to 18 October 1888. Stored gzipped (15 MB of JSON, most
     * of it weekly attribute snapshots; 1 MB on disk): the test unzips it and feeds the text to the normal load path.
     */
    static final String V061 = "saves/v0.6.1_1888-89_autumn.json.gz";

    @TempDir
    static Path folder;

    @BeforeAll
    static void preload() {
        SaveLoadSystem.setGameFolder(folder.toFile());
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(new Futtoboru(SeasonMemo.SEED), config);
        BaseTest.awaitHeadlessCreate();
    }

    @AfterAll
    static void restore() {
        SaveLoadSystem.setGameFolder(null);
    }

    private LoadResult decodeV061() throws IOException {
        String text;
        try (InputStream raw = getClass().getClassLoader().getResourceAsStream(V061)) {
            assertNotNull(raw, V061 + " is missing");
            try (InputStream in = new GZIPInputStream(raw)) {
                text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        return SaveCodec.decode(text);
    }

    /** D36-9b: the save began as a manager; the player's page reads "Secretary". */
    @Test
    void v061RoleShownAsSecretary() throws IOException {
        SaveGame game = decodeV061().getGame();
        assertEquals(LanguageModLoader.getValue("role_secretary_display"),
                PersonDisplay.postName(game.getOwner(), game.getOwner()));
    }

    @Test
    void v061Loads() throws IOException {
        LoadResult result = decodeV061();

        assertTrue(result.isLoaded(), result.toString());
        SaveGame game = result.getGame();
        assertEquals(LocalDateTime.of(1888, 10, 18, 4, 0), game.getGameDate());
        Club club = game.getCurrentClub();
        assertSame(club, DatabaseLoader.getInstance().getClubByDataId("preston-north-end"));
        assertEquals(0, new BigDecimal("-87.23666660454").compareTo(club.getClubBalance()), "balance " + club.getClubBalance());
        // E06-FLIP (D53 C-6): the 96 letters of the file, plus the one saying the club's matches now use the ECS engine
        assertEquals(97, game.getAllMessages().size(), "inbox");
        assertEquals(com.rndmodgames.futtoboru.engine.simulation.MatchEngine.ECS,
                com.rndmodgames.futtoboru.engine.simulation.MatchEngines.idFor(game), "an older career plays on ECS");

        TeamSheet sheet = club.getTeamSheet();
        assertNotNull(sheet, "the standing team sheet");
        List<Long> eleven = Arrays.asList(377L, 370L, 369L, 373L, 375L, 367L, 366L, 361L, 365L, 374L, 376L);
        assertEquals(eleven, sheet.getPlayerIds());
        assertEquals(Long.valueOf(361L), sheet.getCaptainId());
    }

    /**
     * ALL-01a: a save made before league data ids has a league without one and league matches without a competition
     * id; it still has its Football League (by name), Preston is a League club, its matches count as the League's.
     */
    @Test
    void v061LeagueIsTheFootballLeague() throws IOException {
        SaveGame game = decodeV061().getGame();
        com.rndmodgames.futtoboru.data.League league = game.getMainAuthority().getLeagues().get(0);
        assertEquals(null, league.getDataId(), "the old save has no league data id");
        assertSame(league, com.rndmodgames.futtoboru.engine.season.Leagues.topOf(game, com.rndmodgames.futtoboru.engine.season.Leagues.ENGLAND_FL));
        assertEquals(com.rndmodgames.futtoboru.engine.season.Leagues.FOOTBALL_LEAGUE,
                com.rndmodgames.futtoboru.engine.season.Leagues.dataIdOf(game, league));
        assertTrue(com.rndmodgames.futtoboru.engine.contracts.ContractManager.isLeagueClub(game, game.getCurrentClub()));
        assertSame(league, com.rndmodgames.futtoboru.engine.season.Leagues.ofMatchCompetition(game, null),
                "a league match without a competition id is the Football League's");
        assertTrue(com.rndmodgames.futtoboru.engine.season.Leagues.inTwoLeagues(game).isEmpty());
    }
}
