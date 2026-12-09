package com.rndmodgames.futtoboru.engine.foreign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.DetailChange;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Detail;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** LD-11: a league detail change in a running game: pending, applied at the league's rollover, kept in the ledger. */
class DetailChangesTests {

    private static final AiSquads.Names NAMES = new AiSquads.Names(List.of("Juan", "Pedro", "Luis", "Carlos"),
            List.of("Rocha", "Silva", "Cortes", "Lezcano"));
    private static final String ARG = ForeignLeagues.ARGENTINA;
    private static final String HOME = "test-home-league";

    private static Supplier<DetailCrossing.Env> env(int year) {
        return () -> new DetailCrossing.Env(RandomSource.seeded(year), null,
                new DetailMaterialiser.FullWorld(LocalDate.of(year, 7, 1), c -> NAMES, id -> null, (c, p) -> false),
                DetailMaterialiser.NOBODY);
    }

    private static SaveGame game(LocalDate day) {
        SaveGame game = new SaveGame();
        game.setGameDate(day.atStartOfDay());
        game.setSeed(7L);
        return game;
    }

    @Test
    void aChangeIsPendingForTheNextSeasonAndCanBeMovedOrDropped() {
        LocalDate day = LocalDate.of(1895, 6, 1);
        SaveGame game = game(day);
        Detail now = DetailChanges.current(game, ARG);
        assertEquals(Detail.SCORES, now, "Argentina is a background league at Scores");
        DetailChange c = DetailChanges.request(game, ARG, Detail.SQUADS, day, DetailChange.BY_PLAYER);
        assertNotNull(c);
        assertTrue(c.isPending());
        assertEquals(1896, c.getSeason(), "the 1895 season has opened: the next is 1896");
        assertEquals("1896", c.getSeasonLabel(), "a calendar-year league");
        assertEquals(Detail.SCORES, DetailChanges.current(game, ARG), "nothing changes until the rollover");

        assertSame(c, DetailChanges.request(game, ARG, Detail.FULL, day, DetailChange.BY_PLAYER), "moved, not added");
        assertEquals("full", c.getTo());
        assertEquals(1, game.getDetailLedger().size());

        assertNull(DetailChanges.request(game, ARG, Detail.SCORES, day, DetailChange.BY_PLAYER), "back: dropped");
        assertTrue(game.getDetailLedger().isEmpty());
    }

    @Test
    void stepsGoOneWordAtATime() {
        assertEquals(Detail.SQUADS, DetailChanges.step(Detail.SCORES, 1));
        assertEquals(Detail.NAMES, DetailChanges.step(Detail.SCORES, -1));
        assertNull(DetailChanges.step(Detail.FULL, 1));
        assertNull(DetailChanges.step(Detail.OFF, -1));
    }

    @Test
    void aBackgroundLeagueAppliesOnTheOpeningDayOfItsNextSeason() {
        LocalDate day = LocalDate.of(1895, 6, 1);
        SaveGame game = game(day);
        DetailChange c = DetailChanges.request(game, ARG, Detail.SQUADS, day, DetailChange.BY_PLAYER);
        LocalDate opening = ForeignLeagueManifest.entry(ARG).rules().opening(1896);
        assertTrue(opening.isAfter(day));

        assertTrue(DetailChanges.daily(game, opening.minusDays(1), env(1896)).isEmpty(), "not the day before");
        assertTrue(c.isPending());
        assertEquals(Detail.SCORES, DetailChanges.current(game, ARG));

        List<DetailChange> done = DetailChanges.daily(game, opening, env(1896));
        assertEquals(List.of(c), done);
        assertEquals(opening, c.getApplied());
        assertEquals(Detail.SQUADS, DetailChanges.current(game, ARG), "the world now runs it at Squads");
        assertEquals(Detail.SQUADS, WorldOptions.leagueDetailOverrides(game).get(ARG));
        assertFalse(game.getAiSquads().isEmpty(), "its clubs have squads");
        int squads = game.getAiSquads().size();
        assertTrue(DetailChanges.daily(game, opening.plusDays(1), env(1896)).isEmpty(), "applied once");
        assertEquals(squads, game.getAiSquads().size());
    }

    @Test
    void aLeagueOfTheGameAppliesAtTheRolloverOfItsNextSeasonOnly() {
        LocalDate day = LocalDate.of(1888, 10, 1);
        SaveGame game = game(day);
        League home = new League();
        home.setId(1L);
        home.setName("Home League");
        home.setDataId(HOME);
        List<Club> clubs = new ArrayList<>();
        for (long i = 10; i < 14; i++) {
            Club club = new Club();
            club.setId(i);
            club.setDataId("club-" + i);
            club.setName("Club " + i);
            clubs.add(club);
        }
        home.setLeagueClubs(clubs);
        CompetitionEdition e = new CompetitionEdition();
        e.setStartDate(LocalDateTime.of(1888, 9, 8, 0, 0));
        e.setEndDate(LocalDateTime.of(1889, 4, 15, 0, 0));
        home.getEditions().add(e);
        game.setMainAuthority(new Authority());
        game.getMainAuthority().getLeagues().add(home);

        assertEquals(Detail.FULL, DetailChanges.current(game, HOME));
        DetailChange c = DetailChanges.request(game, HOME, Detail.QUICK, day, DetailChange.BY_PLAYER);
        assertEquals(1889, c.getSeason());
        assertEquals("1889-90", c.getSeasonLabel());
        assertTrue(DetailChanges.daily(game, LocalDate.of(1889, 9, 1), env(1889)).isEmpty(),
                "a league of the game waits for its rollover, never the day loop");
        assertTrue(DetailChanges.atRollover(game, home, 1888, env(1888), day).isEmpty(), "not this season");
        LocalDate roll = LocalDate.of(1889, 5, 1);
        assertEquals(List.of(c), DetailChanges.atRollover(game, home, 1889, env(1889), roll));
        assertEquals(roll, c.getApplied());
        assertEquals(Detail.QUICK, LeagueDetail.of(game, home).detail());
    }

    @Test
    void theLedgerSurvivesASaveAndLoad() {
        LocalDate day = LocalDate.of(1895, 6, 1);
        SaveGame game = game(day);
        DetailChange applied = DetailChanges.request(game, ARG, Detail.NAMES, day, DetailChange.BY_PLAYER);
        DetailChanges.daily(game, ForeignLeagueManifest.entry(ARG).rules().opening(1896), env(1896));
        assertFalse(applied.isPending());
        DetailChanges.request(game, ARG, Detail.SCORES, LocalDate.of(1896, 8, 1), DetailChange.BY_AUTO);

        game.setGameDate(null); // no load-time day steps (recruitment pool): the text must read back as written
        String text = SaveCodec.encode(game, "ledger", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult back = SaveCodec.decode(text);
        assertNotNull(back.getGame(), String.valueOf(back.getMessage()));
        SaveGame loaded = back.getGame();
        assertEquals(game.getDetailLedger().toString(), loaded.getDetailLedger().toString());
        assertEquals(2, loaded.getDetailLedger().size());
        assertTrue(DetailChanges.pending(loaded, ARG) != null, "the pending change is still pending");
        assertEquals(text, SaveCodec.encode(loaded, "ledger", LocalDateTime.of(2000, 1, 1, 0, 0)));
    }
}
