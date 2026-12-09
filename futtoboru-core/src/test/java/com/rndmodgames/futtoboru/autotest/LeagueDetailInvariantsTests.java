package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.AiSquad;
import com.rndmodgames.futtoboru.data.AiSquadMan;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.DetailChange;
import com.rndmodgames.futtoboru.data.DetailUpgrade;
import com.rndmodgames.futtoboru.data.DormantMan;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Detail;
import com.rndmodgames.futtoboru.system.newgame.DetailPresets;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * LD-14: {@link LeagueDetailInvariants} on small hand-built mixed worlds: a home league of the game at Full (one club
 * raised from Squads, so it has a Full upgrade row), Argentina raised to Squads (two clubs with squads, one with men in
 * the dormant pool), Uruguay at its Scores baseline; a ledger with Argentina's applied rise and the home league's
 * pending change. The sound world passes; each broken world fails with its own line.
 */
class LeagueDetailInvariantsTests {

    private static final String ARG = ForeignLeagues.ARGENTINA;
    private static final String URU = "uruguayan-primera-division";
    private static final String HOME = "test-home-league";
    private static final LocalDate TODAY = LocalDate.of(1896, 6, 1);

    private static AiSquadMan man(String personId, String last, Position pos) {
        return new AiSquadMan(personId, "Juan", last, "1870", pos, 0.5, personId == null);
    }

    private static AiSquad squad(String club, String league, AiSquadMan... men) {
        AiSquad s = new AiSquad(club, league, "1895");
        s.getMen().addAll(List.of(men));
        return s;
    }

    /** the sound mixed world */
    private static SaveGame world() {
        SaveGame game = new SaveGame();
        game.setGameDate(TODAY.atStartOfDay());
        game.setSeed(7L);
        WorldOptions.recordLeagueDetail(game, DetailPresets.TIERS, Map.of(ARG, Detail.SQUADS));

        League home = new League();
        home.setId(1L);
        home.setName("Home League");
        home.setDataId(HOME);
        List<Club> clubs = new ArrayList<>();
        for (long i = 10; i < 13; i++) {
            Club club = new Club();
            club.setId(i);
            club.setDataId("club-" + i);
            club.setName("Club " + i);
            clubs.add(club);
            game.getAllClubs().add(club);
        }
        home.setLeagueClubs(clubs);
        CompetitionEdition e = new CompetitionEdition();
        e.setStartDate(LocalDateTime.of(1895, 9, 7, 0, 0));
        e.setEndDate(LocalDateTime.of(1896, 4, 30, 0, 0));
        home.getEditions().add(e);
        game.setMainAuthority(new Authority());
        game.getMainAuthority().getLeagues().add(home);

        // club-10 was raised to Full: a ground, books, one generated man and one generated staff man
        Club raised = clubs.get(0);
        Stadium ground = new Stadium();
        ground.setName("Club 10 Ground");
        raised.setStadium(ground);
        raised.setClubBalance(new BigDecimal("120.00"));
        Person player = new Person();
        player.setId(100L);
        player.setCurrentClubId(10L);
        Person trainer = new Person();
        trainer.setId(101L);
        trainer.setCurrentClubId(10L);
        game.getAllPersons().add(player);
        game.getAllPersons().add(trainer);
        raised.setStaffId(5L, 101L);
        DetailUpgrade row = new DetailUpgrade("club-10", 10L, HOME, "1895", "full", LocalDate.of(1895, 7, 1));
        row.getGeneratedMen().add(100L);
        row.getGeneratedStaff().add(101L);
        row.setGeneratedGround(true);
        game.getDetailUpgrades().add(row);
        game.getAiSquads().add(squad("club-10", HOME, man(null, "Rocha", Position.GOALKEEPER)));

        // Argentina at Squads: two squads (one with a man kept live), a third club's men dormant
        AiSquadMan kept = man("arg-star", "Silva", Position.CENTRE_FORWARD);
        kept.setLiveId(102L);
        Person keptMan = new Person();
        keptMan.setId(102L);
        game.getAllPersons().add(keptMan);
        game.getAiSquads().add(squad("arg-a", ARG, man(null, "Cortes", Position.GOALKEEPER), kept));
        game.getAiSquads().add(squad("arg-b", ARG, man("arg-other", "Lezcano", Position.GOALKEEPER)));
        game.getDormantMen().add(new DormantMan(ARG, "1894", "arg-c", man("arg-old", "Paz", Position.FULL_BACK)));

        // the ledger: Argentina's applied rise; the home league's change for its next season
        DetailChange rise = new DetailChange(ARG, "Argentine League", "scores", "squads", 1895, "1895",
                LocalDate.of(1894, 8, 1), DetailChange.BY_PLAYER);
        rise.setApplied(LocalDate.of(1895, 4, 1));
        game.getDetailLedger().add(rise);
        game.getDetailLedger().add(new DetailChange(HOME, "Home League", "full", "quick", 1896, "1896-97",
                LocalDate.of(1896, 5, 1), DetailChange.BY_PLAYER));
        return game;
    }

    private static List<String> broken(Consumer<SaveGame> breakIt) {
        SaveGame game = world();
        breakIt.accept(game);
        return LeagueDetailInvariants.problems(game, TODAY);
    }

    private static void failsWith(String words, Consumer<SaveGame> breakIt) {
        List<String> found = broken(breakIt);
        assertEquals(1, found.size(), "one breach expected: " + found);
        assertTrue(found.get(0).contains(words), "\"" + words + "\" expected in: " + found.get(0));
    }

    @Test
    void theSoundMixedWorldPasses() {
        SaveGame game = world();
        assertEquals(List.of(), LeagueDetailInvariants.problems(game, TODAY));
        LeagueDetailInvariants.check("sound", game, TODAY);
    }

    @Test
    void checkNamesWhereAndEveryBreach() {
        SaveGame game = world();
        game.getAiSquads().add(squad("uru-a", URU, man(null, "Gomez", Position.GOALKEEPER)));
        game.getAllClubs().get(0).setStadium(null);
        AssertionError e = assertThrows(AssertionError.class, () -> LeagueDetailInvariants.check("seed 7", game, TODAY));
        assertTrue(e.getMessage().startsWith("seed 7: league detail: "), e.getMessage());
        assertTrue(e.getMessage().contains("uru-a") && e.getMessage().contains("no ground"), e.getMessage());
    }

    @Test
    void aLiveSquadBelowSquadsFails() {
        failsWith("a level below Squads keeps no men",
                g -> g.getAiSquads().add(squad("uru-a", URU, man(null, "Gomez", Position.GOALKEEPER))));
    }

    @Test
    void aCompactedSquadBelowSquadsHoldsItsKeptMenButNeverNone() {
        assertEquals(List.of(), broken(g -> {
            AiSquad s = squad("uru-a", URU, man("uru-kept", "Gomez", Position.GOALKEEPER));
            s.setCompacted(true);
            g.getAiSquads().add(s);
        }), "kept men may stay in a compacted squad below Squads");
        failsWith("holds no kept man", g -> {
            AiSquad s = squad("uru-a", URU);
            s.setCompacted(true);
            g.getAiSquads().add(s);
        });
    }

    @Test
    void aPersonTwiceFails() {
        failsWith("is twice", g -> g.getDormantMen()
                .add(new DormantMan(ARG, "1894", "arg-c", man("arg-other", "Lezcano", Position.GOALKEEPER))));
        failsWith("is twice", g -> {
            AiSquadMan again = man(null, "Silva", Position.CENTRE_FORWARD);
            again.setLiveId(102L);
            g.getAiSquads().get(2).getMen().add(again);
        });
    }

    @Test
    void aLiveManWithoutARecordFails() {
        failsWith("has no record", g -> g.getAiSquads().get(1).getMen().get(1).setLiveId(999L));
    }

    @Test
    void aDormantManOfAClubWithALiveSquadFails() {
        failsWith("should have been drawn back",
                g -> g.getDormantMen().add(new DormantMan(ARG, "1894", "arg-a", man("arg-gone", "Paz", Position.HALF_BACK))));
    }

    @Test
    void aFullClubWithoutGroundBooksOrStaffRecordFails() {
        failsWith("has no ground", g -> g.getAllClubs().get(0).setStadium(null));
        failsWith("has no books", g -> g.getAllClubs().get(0).setClubBalance(null));
        failsWith("employs generated staff man 101", g -> g.getAllPersons().removeIf(p -> p.getId() == 101L));
    }

    @Test
    void fullRecordsBelowQuickOrTwiceOrForNoClubFail() {
        failsWith("a level below Quick", g -> {
            Club c = new Club();
            c.setId(20L);
            c.setDataId("arg-b");
            c.setStadium(new Stadium());
            c.setClubBalance(BigDecimal.ONE);
            g.getAllClubs().add(c);
            g.getDetailUpgrades().add(new DetailUpgrade("arg-b", 20L, ARG, "1895", "full", TODAY));
        });
        failsWith("two Full upgrade rows",
                g -> g.getDetailUpgrades().add(new DetailUpgrade("club-10", 10L, HOME, "1895", "full", TODAY)));
        failsWith("names no club", g -> g.getDetailUpgrades().add(new DetailUpgrade("nowhere", 99L, HOME, "1895",
                "full", TODAY)));
    }

    @Test
    void aLedgerThatDisagreesWithTheWorldFails() {
        failsWith("but it runs at SQUADS", g -> {
            DetailChange later = new DetailChange(ARG, "Argentine League", "squads", "full", 1896, "1896",
                    LocalDate.of(1895, 8, 1), DetailChange.BY_PLAYER);
            later.setApplied(LocalDate.of(1896, 4, 1));
            g.getDetailLedger().add(later);
        });
        failsWith("applied after today", g -> {
            DetailChange tomorrow = new DetailChange(URU, "Uruguay", "squads", "scores", 1896, "1896",
                    LocalDate.of(1895, 8, 1), DetailChange.BY_PLAYER);
            tomorrow.setApplied(TODAY.plusDays(1));
            g.getDetailLedger().add(tomorrow);
        });
        failsWith("does not name two different details", g -> g.getDetailLedger()
                .add(new DetailChange(URU, "Uruguay", "scores", "scores", 1897, "1897", TODAY, DetailChange.BY_PLAYER)));
    }

    @Test
    void pendingChangesAreOneALeagueFromTheDetailNowAndForAFutureSeason() {
        failsWith("two pending detail changes", g -> g.getDetailLedger()
                .add(new DetailChange(HOME, "Home League", "full", "squads", 1896, "1896-97", TODAY,
                        DetailChange.BY_PLAYER)));
        failsWith("starts from SQUADS but it runs at SCORES", g -> g.getDetailLedger()
                .add(new DetailChange(URU, "Uruguay", "squads", "full", 1900, "1900", TODAY, DetailChange.BY_PLAYER)));
        failsWith("its 1895 season is already made", g -> {
            g.getDetailLedger().removeIf(DetailChange::isPending);
            g.getDetailLedger().add(new DetailChange(HOME, "Home League", "full", "quick", 1895, "1895-96",
                    TODAY, DetailChange.BY_PLAYER));
        });
        failsWith("it opened on", g -> g.getDetailLedger()
                .add(new DetailChange(URU, "Uruguay", "scores", "squads", 1890, "1890", TODAY, DetailChange.BY_PLAYER)));
        assertEquals(List.of(), broken(g -> g.getDetailLedger()
                .add(new DetailChange(URU, "Uruguay", "scores", "squads", 1900, "1900", TODAY,
                        DetailChange.BY_PLAYER))), "a background league's change for a season still to open");
    }

    @Test
    void aClubIsJudgedByTheLeagueOfTheGameItPlaysInNow() {
        // a club whose squad was made for Argentina but which now plays in the home league (Full): sound
        assertEquals(List.of(), broken(g -> {
            Club moved = new Club();
            moved.setId(13L);
            moved.setDataId("uru-moved");
            g.getAllClubs().add(moved);
            g.getMainAuthority().getLeagues().get(0).getLeagueClubs().add(moved);
            g.getAiSquads().add(squad("uru-moved", URU, man(null, "Gomez", Position.GOALKEEPER)));
        }));
    }
}
