package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * NAT-06: an international is played by both engines through transient stand-in clubs made from the selectors' squads;
 * the save gains no club, no man moves, and the stand-ins hold nothing after the whistle.
 */
@Tag("slow")
class InternationalMatchTests extends BaseTest {

    private static SaveGame game;
    private static String home;
    private static String away;
    private static NationalSelection.Squad homeSquad;
    private static NationalSelection.Squad awaySquad;

    @BeforeAll
    static void world() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        List<Club> clubs = ContractManager.uniqueClubs(game);
        Map<String, Integer> men = new LinkedHashMap<>();
        for (Club c : clubs) {
            for (Player p : c.getPlayers()) {
                String n = NationalSelection.nationality(p);
                if (n != null) {
                    men.merge(n, 1, Integer::sum);
                }
            }
        }
        List<String> big = new ArrayList<>();
        men.entrySet().stream().filter(e -> e.getValue() >= 16)
                .sorted((a, b) -> b.getValue() - a.getValue()).forEach(e -> big.add(e.getKey()));
        assertTrue(big.size() >= 2, "the world holds two nations of 16 men: " + men);
        home = big.get(0);
        away = big.get(1);
        NationalSelection.Params params = new NationalSelection.Params(16, 0, null, 0, null);
        homeSquad = NationalSelection.choose(clubs, home, day().toLocalDate(), params, x -> false);
        awaySquad = NationalSelection.choose(clubs, away, day().toLocalDate(), params, x -> false);
    }

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static LocalDateTime day() {
        return game.getGameDate().toLocalDate().plusDays(10).atTime(InternationalMatch.KICK_OFF);
    }

    private static InternationalMatch.Result play(String engine) {
        return InternationalMatch.play(game, RandomSource.seeded(42L), MatchEngines.create(engine), "nat06-test",
                day(), new InternationalMatch.Side(home, null, homeSquad, null),
                new InternationalMatch.Side(away, null, awaySquad, null), null, false);
    }

    private static Set<Long> personIds(NationalSelection.Squad s) {
        Set<Long> out = new HashSet<>();
        s.men().forEach(c -> out.add(c.player().getPerson().getId()));
        return out;
    }

    @Test
    void anInternationalPlaysOnBothEnginesAndYieldsAResult() {
        for (String engine : List.of(MatchEngine.INSTANT, MatchEngine.ECS)) {
            InternationalMatch.Result r = play(engine);
            assertEquals(engine, r.engine());
            assertEquals(home, r.home());
            assertEquals(away, r.away());
            assertTrue(r.homeGoals() >= 0 && r.awayGoals() >= 0);
            assertTrue(r.homeScorerIds().size() <= r.homeGoals() && r.awayScorerIds().size() <= r.awayGoals());
            assertTrue(personIds(homeSquad).containsAll(r.homeScorerIds()), engine + ": home scorers are home men");
            assertTrue(personIds(awaySquad).containsAll(r.awayScorerIds()), engine + ": away scorers are away men");
            assertEquals(r, play(engine), engine + ": the same seed gives the same international");
            Tournament.Played p = r.toPlayed(null);
            assertEquals(r.winner(), p.winner());
        }
    }

    @Test
    void theSaveHasNoExtraClubAndTheStandInVanishes() {
        int before = game.getAllClubs().size();
        Map<Player, Club> owner = new LinkedHashMap<>();
        for (Club c : ContractManager.uniqueClubs(game)) {
            for (Player p : c.getPlayers()) {
                owner.put(p, c);
            }
        }
        // a warm-up match first: traits a man gets from his id the first time an engine reads them (drink habit,
        // constitution) are kept as at any club match; after that a second international must write nothing
        play(MatchEngine.ECS);
        play(MatchEngine.INSTANT);
        String saveBefore = SaveCodec.encode(game, "nat06", game.getGameDate());
        play(MatchEngine.ECS);
        play(MatchEngine.INSTANT);
        assertEquals(before, game.getAllClubs().size(), "no club joins the save");
        assertNull(game.getClubById(NationalStandIn.idOf(home)));
        assertNull(game.getClubById(NationalStandIn.idOf(away)));
        for (Club c : game.getAllClubs()) {
            assertFalse(NationalStandIn.isStandIn(c.getId()), "no stand-in among the save's clubs");
        }
        owner.forEach((p, c) -> assertTrue(c.getPlayers().contains(p), "every man stays with his club"));
        String saveAfter = SaveCodec.encode(game, "nat06", game.getGameDate());
        assertTrue(saveBefore.equals(saveAfter), () -> "the save is untouched; first change: " + diff(saveBefore, saveAfter));
    }

    private static String diff(String a, String b) {
        int i = 0;
        while (i < a.length() && i < b.length() && a.charAt(i) == b.charAt(i)) {
            i++;
        }
        int from = Math.max(0, i - 300);
        return "@" + i + " before[" + a.substring(from, Math.min(a.length(), i + 200)) + "] after["
                + b.substring(from, Math.min(b.length(), i + 200)) + "]";
    }

    @Test
    void theStandInIsMadeFromTheSquadAndItsXi() {
        Club side = NationalStandIn.of(home, null, null, homeSquad, null, null, day());
        assertTrue(NationalStandIn.isStandIn(side.getId()));
        assertEquals(NationalStandIn.idOf(home), side.getId(), "stable per country");
        assertEquals(homeSquad.men().size(), side.getPlayers().size());
        assertNotNull(side.getTeamSheet());
        for (NationalSelection.Chosen c : homeSquad.xi(11)) {
            assertTrue(side.getTeamSheet().isSelected(c.player().getId()), "the selectors' XI plays");
        }
        assertNotNull(side.getCountry(), "the side's country comes from its men");
        assertEquals(home, side.getCountry().getDataId());
    }
}
