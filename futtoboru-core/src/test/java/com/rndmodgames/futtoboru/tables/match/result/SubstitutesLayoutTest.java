package com.rndmodgames.futtoboru.tables.match.result;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.player.PlayerDetailScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SUB-06, headless at 1280x720 and 960x540: a 1965 match whose sides named a substitute shows the Substitutes block on
 * the result screen (who came on for whom and the minute, the named man who did not) and the report's sentence; a
 * match with no bench shows no block; the substitute's player page counts his game as a substitute apart. Each fits.
 */
class SubstitutesLayoutTest extends ScreenHarness {

    private static final float[][] SUB_SIZES = { { 1280, 720, 1 }, { 960, 540, 1 } };

    private EngineTestWorld world;
    private Club home;
    private Club away;
    private Match match;

    @BeforeEach
    void world() {
        GameOptions.reset();
        application.setSeed(1965L);
        world = new EngineTestWorld(application, 2);
        world.game.setSeed(1965L);
        world.game.setGameDate(LocalDateTime.of(1965, 9, 1, 9, 0));
        home = world.club(0);
        away = world.club(1);
        home.setName("Bolton Wanderers");
        away.setName("Charlton Athletic");
        name(home, "Hill");
        name(away, "Peacock");
        match = world.leagueMatch(home, away);
        match.setMatchDateTime(LocalDateTime.of(1965, 8, 21, 15, 0));
        EngineTestWorld.score(match, 2, 0);
        home.getScheduledMatches().remove(match);
        away.getScheduledMatches().remove(match);
        home.getPlayedMatches().add(match);
        away.getPlayedMatches().add(match);
    }

    /** gives every man an id and a surname; the last man of the eleven built is the reserve, {@code reserve} */
    private void name(Club club, String reserve) {
        int n = 0;
        for (Player p : club.getPlayers()) {
            p.setId(world.game.getIdAllocator().nextId());
            p.getPerson().setName("Man");
            p.getPerson().setLastname("Surname" + (char) ('A' + n++));
        }
        Player extra = new Player();
        extra.setId(world.game.getIdAllocator().nextId());
        com.rndmodgames.futtoboru.data.Person person = new com.rndmodgames.futtoboru.data.Person();
        person.setId(world.game.getIdAllocator().nextId());
        person.setName("Keith");
        person.setLastname(reserve);
        extra.setPerson(person);
        club.getPlayers().add(extra);
    }

    private static TeamSheet sheet(Club club, boolean bench) {
        TeamSheet s = new TeamSheet(club.getId(), null, null);
        for (int i = 0; i < 11; i++) {
            s.setPlayerId(i, club.getPlayers().get(i).getId());
        }
        s.setBench(bench ? List.of(club.getPlayers().get(11).getId()) : null);
        return s;
    }

    private void benches() {
        match.setHomeSheet(sheet(home, true));
        match.setAwaySheet(sheet(away, true));
        match.addSubstitution(new Substitution(away.getId(), 11, away.getPlayers().get(0).getId(),
                away.getPlayers().get(11).getId(), Substitution.Reason.INJURY));
    }

    private MatchResultScreenTable result(Stage stage, float[] size) {
        MatchResultScreenTable screen = new MatchResultScreenTable(application);
        screen.setSelectedMatch(match);
        screen.updateDynamicComponents();
        place(stage, size, screen);
        return screen;
    }

    @Test
    void theSubstitutesBlockShowsWhoCameOnAndFits() {
        benches();
        for (float[] size : SUB_SIZES) {
            Stage stage = stage();
            try {
                String where = where("result", size);
                MatchResultScreenTable screen = result(stage, size);
                Group subs = screen.findActor(MatchResultScreenTable.SUBSTITUTES_NAME);
                assertNotNull(subs, where + ": the substitutes block");
                String t = text(subs);
                assertTrue(t.contains("Peacock for SurnameA 11'"), where + ": " + t);
                assertTrue(t.contains("Sub: Hill"), where + ": the unused man " + t);
                assertTrue(text(screen).contains(LanguageModLoader.getValue("match_sub_heading")), where);
                assertTrue(text(screen).contains("Peacock came on in his place"), where + ": the report's sentence");
                assertNoRawKeys(screen, where);
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    /** SUB-05d: a keeper replaced by an outfield substitute: the block and the report name the man in goal. */
    @Test
    void theManWhoWentInGoalIsNamedAndFits() {
        match.setHomeSheet(sheet(home, true));
        match.setAwaySheet(sheet(away, true));
        match.addSubstitution(new Substitution(away.getId(), 43, away.getPlayers().get(0).getId(),
                away.getPlayers().get(11).getId(), Substitution.Reason.INJURY, away.getPlayers().get(8).getId()));
        for (float[] size : SUB_SIZES) {
            Stage stage = stage();
            try {
                String where = where("result", size);
                MatchResultScreenTable screen = result(stage, size);
                Group subs = screen.findActor(MatchResultScreenTable.SUBSTITUTES_NAME);
                assertNotNull(subs, where + ": the substitutes block");
                String t = text(subs);
                assertTrue(t.contains("SurnameI went in goal; Peacock came on for SurnameA 43'"), where + ": " + t);
                assertTrue(text(screen).contains("SurnameI went in goal for Charlton Athletic"),
                        where + ": the report's sentence");
                assertNoRawKeys(screen, where);
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    /** FIX-UI65: a man whose substitute the foreigners-per-sheet limit refused gets his line in the report. */
    @Test
    void theManKeptOnByTheForeignersLimitIsNamedInTheReportAndFits() {
        benches();
        Player kept = away.getPlayers().get(3);
        kept.getPerson().setId(world.game.getIdAllocator().nextId());
        match.setSubsRefused(List.of(kept.getPerson().getId()));
        for (float[] size : SUB_SIZES) {
            Stage stage = stage();
            try {
                String where = where("result", size);
                MatchResultScreenTable screen = result(stage, size);
                String t = text(screen);
                assertTrue(t.contains("SurnameD of Charlton Athletic had to stay on"), where + ": " + t);
                assertNoRawKeys(screen, where);
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void aMatchWithoutABenchShowsNoBlock() {
        match.setHomeSheet(sheet(home, false));
        match.setAwaySheet(sheet(away, false));
        for (float[] size : SUB_SIZES) {
            Stage stage = stage();
            try {
                String where = where("result", size);
                MatchResultScreenTable screen = result(stage, size);
                assertNull(screen.findActor(MatchResultScreenTable.SUBSTITUTES_NAME), where);
                assertFalse(text(screen).contains(LanguageModLoader.getValue("match_sub_heading")), where);
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theSubstitutesPageCountsHisGameApartAndFits() {
        benches();
        // his own club's secretary reads the page (another club's man is seen through the observers' card)
        com.rndmodgames.futtoboru.data.Person owner = new com.rndmodgames.futtoboru.data.Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(away.getId());
        world.game.setOwner(owner);
        Player peacock = away.getPlayers().get(11);
        String expected = LanguageModLoader.getValue("player_sub_apps").replace("{0}", "0").replace("{1}", "1");
        for (float[] size : SUB_SIZES) {
            Stage stage = stage();
            try {
                String where = where("player page", size);
                PlayerDetailScreenTable screen = new PlayerDetailScreenTable(application);
                screen.updateDynamicComponents(peacock);
                place(stage, size, screen);
                assertTrue(text(screen).contains(expected), where + ": " + expected);
                assertNoRawKeys(screen, where);
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    private static void assertNoRawKeys(Group root, String where) {
        for (Label l : collect(root, Label.class)) {
            String t = l.getText().toString();
            assertFalse(t.startsWith("match_sub") || t.startsWith("player_sub") || t.contains("{0}")
                    || t.contains("{1}"), where + ": raw key " + t);
        }
    }
}
