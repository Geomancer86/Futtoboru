package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.team.AiTactics;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * SHEET-ECS (D31 AI parity): on the ECS engine (the default) an untouched player's club plays like its AI self. A
 * 1965-66 Scotland career at Kilmarnock plays a seeded double round of matches among eight Division One clubs, once
 * with Kilmarnock the player's (his sheet left alone) and once with the same club run by the AI (the committee in
 * charge, its identity made as at a new game). The same seed and match ids give both runs the same streams; the two
 * places may differ by at most {@link #PARITY_BAND}. Band and size {@code placeholder} (D30).
 */
@Tag("slow")
class SheetEcsParityTest {

    private static final long SEED = 1965L;
    /** placeholder (D30): places the same club may finish apart, as the player's (untouched) and as AI */
    static final int PARITY_BAND = 3;
    /** placeholder (D30): the clubs of the mini-league (Kilmarnock and the first others of its League by id) */
    static final int CLUBS = 8;

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void anUntouchedKilmarnockFinishesNearItsAiSelfOnEcs() {
        int[] asPlayer = run(false);
        int[] asAi = run(true);
        String line = String.format(Locale.ROOT, "SHEET-ECS: Kilmarnock %d clubs x %d rounds on ECS: untouched sheet "
                + "place %d (%d pts), as AI place %d (%d pts)", CLUBS, 2 * (CLUBS - 1), asPlayer[0], asPlayer[1],
                asAi[0], asAi[1]);
        System.out.println(line);
        assertTrue(Math.abs(asPlayer[0] - asAi[0]) <= PARITY_BAND, line);
    }

    /** {place, points} of Kilmarnock after the double round. */
    private static int[] run(boolean ai) {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, "1965-66");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId("1965-66");
        Country home = db.getCountryByDataId("scotland");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        owner.setCountry(home);
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(new ArrayList<>(List.of(home, db.getCountryByDataId("england")))).startingCountry(home)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("kilmarnock"))
                .ecsEngine(true).seed(SEED));
        Club killie = game.getCurrentClub();
        assertNotNull(killie, "Kilmarnock is the player's club");
        if (ai) {
            game.setCommitteeInCharge(true); // the AI runs the club as every other
            AiTactics.ensureAll(game); // its identity, as a new game gives every AI club
        }
        List<Club> clubs = clubs(game, killie);
        MatchSimulator sim = new MatchSimulator(app, Futtoboru.randomOf(app), new EcsMatchEngineAdapter());
        int n = clubs.size();
        int[] pts = new int[n];
        int[] gd = new int[n];
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            order.add(i);
        }
        LocalDateTime first = game.getGameDate().plusDays(7).withHour(15).withMinute(0);
        long id = 997_000L;
        TeamSheet lastSheet = null;
        for (int round = 0; round < 2 * (n - 1); round++) {
            for (int k = 0; k < n / 2; k++) {
                int a = order.get(k);
                int b = order.get(n - 1 - k);
                boolean swap = (round >= n - 1) ^ (k == 0 && round % 2 == 1);
                int h = swap ? b : a;
                int w = swap ? a : b;
                Match m = new Match();
                m.setId(id++);
                m.setMatchType(Match.FRIENDLY_MATCH);
                m.setHomeClubId(clubs.get(h).getId());
                m.setAwayClubId(clubs.get(w).getId());
                m.setMatchDateTime(first.plusDays(4L * round));
                assertTrue(sim.simulateMatch(m), "played");
                int hg = m.getHomeGoals();
                int ag = m.getAwayGoals();
                pts[h] += hg > ag ? 2 : hg == ag ? 1 : 0;
                pts[w] += ag > hg ? 2 : hg == ag ? 1 : 0;
                gd[h] += hg - ag;
                gd[w] += ag - hg;
                if (clubs.get(h) == killie) {
                    lastSheet = m.getHomeSheet();
                } else if (clubs.get(w) == killie) {
                    lastSheet = m.getAwaySheet();
                }
            }
            order.add(1, order.remove(n - 1));
        }
        int me = clubs.indexOf(killie);
        int place = 1;
        StringBuilder table = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (pts[i] > pts[me] || (pts[i] == pts[me] && gd[i] > gd[me])) {
                place++;
            }
            table.append(clubs.get(i).getName()).append(' ').append(pts[i]).append('/').append(gd[i]).append("; ");
        }
        System.out.println("SHEET-ECS " + (ai ? "AI" : "player") + ": " + table);
        System.out.println("SHEET-ECS " + (ai ? "AI" : "player") + " last sheet: "
                + (lastSheet == null ? "-" : lastSheet.getShape() + " " + lastSheet.getTactic()));
        return new int[] { place, pts[me] };
    }

    /** Kilmarnock and the first {@link #CLUBS} - 1 other clubs of its League by data id. */
    private static List<Club> clubs(SaveGame game, Club killie) {
        League league = null;
        for (League l : Leagues.all(game)) {
            if (l.getLeagueClubs() != null && l.getLeagueClubs().contains(killie)) {
                league = l;
                break;
            }
        }
        assertNotNull(league, "Kilmarnock's League");
        List<Club> others = new ArrayList<>(league.getLeagueClubs());
        others.remove(killie);
        others.sort(Comparator.comparing(Club::getDataId));
        List<Club> out = new ArrayList<>();
        out.add(killie);
        out.addAll(others.subList(0, CLUBS - 1));
        return out;
    }
}
