package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonWriter.OutputType;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.CupFormat;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * C2-13 before/after: the FA Cup's entrants and exempt clubs read through the qualification graph are the ones the
 * code chose before it (a frozen copy of {@code CupEntry.exempt} from develop 6985d98a8 below), for 1888-89-shaped
 * worlds (the shipped 1888-1926 record and the built-in default, with and without a season pack's format) and for
 * 1927-28 (the shipped structure block and record: the holders the graph names are last season's winners).
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class QualificationParityTests {

    private static List<Qualification.Rule> shipped;
    private static String faCupStructure;

    @BeforeAll
    static void readData() {
        GameData data = GameData.loadDefault();
        assertEquals("", data.getReport().errorsText());
        shipped = new ArrayList<>();
        for (DataRecord rec : data.records("qualification", null)) {
            shipped.add(Qualification.parse(rec::raw));
        }
        faCupStructure = data.get(GameData.COMPETITION, "fa-cup").raw("structure").toJson(OutputType.json);
    }

    @AfterEach
    void clear() {
        Qualification.testRules = null;
        CupStructure.testBlocks(null, null);
    }

    // ------------------------------------------------------------------------------------------------ worlds

    private SaveGame game;
    private League league;
    private List<Club> clubs;

    private void world(int n, int leagueSize, Random rng) {
        game = new SaveGame();
        clubs = new ArrayList<>();
        league = new League();
        for (int i = 0; i < n; i++) {
            Club club = new Club("Club " + i);
            club.setId(game.getIdAllocator().nextId());
            if (rng.nextInt(20) > 0) {
                club.setStadium(new Stadium()); // one in twenty has no ground
            }
            for (int p = 0; p < 11; p++) {
                Player player = new Player();
                player.setPerson(new Person());
                club.getPlayers().add(player);
            }
            clubs.add(club);
            game.getAllClubs().add(club);
        }
        league.setName("Test League");
        league.setLeagueClubs(new ArrayList<>(clubs.subList(0, Math.min(leagueSize, n))));
        Authority authority = new Authority();
        authority.getLeagues().add(league);
        game.setMainAuthority(authority);
    }

    /** A random played bracket over the entrants (byes for odd counts), the winner kept as the champion. */
    private static List<Match> bracket(List<Long> ids, Random rng, CompetitionEdition edition) {
        List<Long> left = new ArrayList<>(ids);
        java.util.Collections.shuffle(left, rng);
        List<Match> all = new ArrayList<>();
        int round = 1;
        long matchId = 1_000_000;
        while (left.size() > 1) {
            List<Long> next = new ArrayList<>();
            for (int i = 0; i + 1 < left.size(); i += 2) {
                Match m = new Match();
                m.setId(matchId++);
                m.setRound(round);
                m.setHomeClubId(left.get(i));
                m.setAwayClubId(left.get(i + 1));
                all.add(m);
                next.add(rng.nextBoolean() ? left.get(i) : left.get(i + 1));
            }
            if (left.size() % 2 == 1) {
                next.add(left.get(left.size() - 1));
            }
            left = next;
            round++;
        }
        if (!left.isEmpty() && rng.nextInt(8) > 0) {
            edition.setChampionsId(left.get(0));
        }
        return all;
    }

    private void table(Random rng) {
        if (rng.nextInt(6) == 0) {
            return; // before the first season completes
        }
        List<Club> order = new ArrayList<>(league.getLeagueClubs());
        java.util.Collections.shuffle(order, rng);
        CompetitionEdition e = new CompetitionEdition();
        for (int i = 0; i < order.size(); i++) {
            e.getFinalStandings().add(LeagueStandingRow.of(i + 1, order.get(i)));
        }
        league.getEditions().add(e);
        league.getEditions().add(new CompetitionEdition()); // this season's, no table yet
    }

    // ------------------------------------------------------------------------------------------------ 1888-89

    @Test
    void faCupEntrants1888ShapeAreIdenticalThroughTheGraph() {
        Qualification.testRules = shipped;
        Qualification.Rule rule = Qualification.at("fa-cup", 1888);
        assertNotNull(rule);
        Competition faCup = new Competition();
        faCup.setDataId("fa-cup");
        Random rng = new Random(188889);
        CupFormat[] formats = { null, new CupFormat(4, 32, "previous-run", "R2", true, 22, "placeholder"),
                new CupFormat(1, 16, "previous-run", "R2", true, 8, "placeholder"),
                new CupFormat(2, 32, "previous-run", "R2", true, 0, "placeholder") };
        int compared = 0;
        int exemptSeen = 0;
        for (int w = 0; w < 120; w++) {
            int n = 20 + rng.nextInt(140);
            world(n, w % 3 == 0 ? 12 : 12 + rng.nextInt(10), rng);
            table(rng);
            CompetitionEdition last = null;
            List<Match> run = List.of();
            if (rng.nextInt(10) > 0) {
                last = new CompetitionEdition();
                List<Long> lastIds = new ArrayList<>();
                int start = rng.nextInt(Math.max(1, n - 32));
                for (Club c : clubs.subList(start, Math.min(n, start + 32))) {
                    lastIds.add(c.getId());
                }
                last.getParticipantClubsIds().addAll(lastIds);
                run = bracket(lastIds, rng, last);
            }
            for (CupFormat format : formats) {
                int rounds = rng.nextInt(5);
                CupEntry.Entry before = OldEntry.next(game, last, run, rounds, format);
                for (CupEntry.Entry after : new CupEntry.Entry[] {
                        CupEntry.next(game, null, last, run, rounds, format, rule, 1888),
                        CupEntry.next(game, null, last, run, rounds, format, null, 1888),
                        CupEntry.next(game, faCup, last, run, rounds, format, rule, 1888),
                        CupEntry.next(game, last, run, rounds, format) }) {
                    assertEquals(before, after, "world " + w + ", format " + format);
                    compared++;
                }
                exemptSeen += before.exempt().size();
            }
        }
        assertEquals(120 * 4 * 4, compared);
        assertTrue(exemptSeen > 1000, "the worlds exempt clubs: " + exemptSeen);
    }

    // ------------------------------------------------------------------------------------------------ 1927-28

    @Test
    void faCupEntrants1927AreIdenticalThroughTheGraph() {
        Qualification.testRules = shipped;
        CupStructure.testBlocks("fa-cup", faCupStructure);
        CupStructure s = CupStructure.at(1927, "fa-cup");
        assertNotNull(s);
        assertNotNull(Qualification.at("fa-cup", 1927));
        Competition faCup = new Competition();
        faCup.setDataId("fa-cup");
        Random rng = new Random(192728);
        int holdersOutside = 0;
        for (int w = 0; w < 60; w++) {
            world(40 + rng.nextInt(120), 22, rng);
            CompetitionEdition last = new CompetitionEdition();
            if (rng.nextInt(6) > 0) {
                Club holder = clubs.get(rng.nextInt(clubs.size()));
                last.setChampionsId(holder.getId());
                holdersOutside += league.getLeagueClubs().contains(holder) ? 0 : 1;
            }
            // before: the holders are the last edition's winners (CupStructure.entry at develop 6985d98a8)
            Map<Long, String> tokens = new LinkedHashMap<>();
            for (Club c : CupEntry.eligibleClubs(game, faCup, last)) {
                tokens.put(c.getId(), s.entryToken(s.levelOf(game, c), null, c.getId().equals(last.getChampionsId())));
            }
            CupEntry.Entry before = s.entry(tokens);
            assertEquals(before, s.entry(game, faCup, last), "world " + w);
            assertEquals(before, s.entry(game, faCup, last, null), "no record: the same");
        }
        assertTrue(holdersOutside > 10, "non-League holders exempt by the holder edge: " + holdersOutside);
    }

    // ------------------------------------------------------------------------------------------------ frozen copy

    /** {@code CupEntry.next} and {@code exempt} as they were before C2-13 (develop 6985d98a8), the FA Cup only. */
    static final class OldEntry {

        static CupEntry.Entry next(SaveGame game, CompetitionEdition last, Collection<Match> lastMatches,
                int calendarRounds, CupFormat format) {
            int properClubs = format != null && format.properClubs() > 0 ? format.properClubs() : CupEntry.PROPER_CLUBS;
            int exemptCount = format != null ? Math.max(0, format.exemptCount()) : CupEntry.EXEMPT_COUNT;
            int maxQualifying = format != null ? Math.max(0, format.qualifyingRounds()) : CupEntry.MAX_QUALIFYING_ROUNDS;
            League league = com.rndmodgames.futtoboru.engine.season.Leagues.topOf(game,
                    "england-fl");
            Set<Long> eligibleIds = new LinkedHashSet<>();
            for (Club c : CupEntry.eligibleClubs(game, null, last)) {
                eligibleIds.add(c.getId());
            }
            List<Long> exempt = exempt(last, lastMatches, league, eligibleIds, exemptCount);
            List<Long> others = new ArrayList<>();
            for (Long id : eligibleIds) {
                if (!exempt.contains(id)) {
                    others.add(id);
                }
            }
            int places = properClubs - exempt.size();
            int maxRounds = Math.max(0, Math.min(maxQualifying, calendarRounds));
            int rounds = 0;
            while (rounds < maxRounds && (long) places << rounds < others.size()) {
                rounds++;
            }
            if (rounds == 0 && exempt.size() + others.size() > properClubs) {
                others = cut(game, others, league, properClubs - exempt.size());
            } else if (rounds > 0 && others.size() > (long) places << rounds) {
                others = cut(game, others, league, places << rounds);
            }
            List<Long> entrants = new ArrayList<>(exempt);
            entrants.addAll(others);
            entrants.sort(Comparator.naturalOrder());
            return new CupEntry.Entry(entrants, exempt, rounds, rounds > 0 ? places : 0);
        }

        private static List<Long> cut(SaveGame game, List<Long> others, League league, int keep) {
            Club player = game.getCurrentClub();
            List<Long> ordered = new ArrayList<>(others);
            ordered.sort(Comparator.comparing((Long id) -> {
                if (player != null && id.equals(player.getId())) {
                    return 0;
                }
                Club c = game.getClubById(id);
                return c != null && com.rndmodgames.futtoboru.engine.season.Leagues.lists(league, c) ? 1
                        : c != null && com.rndmodgames.futtoboru.engine.season.Leagues.of(game, c) != null ? 2 : 3;
            }).thenComparing(Comparator.naturalOrder()));
            List<Long> kept = new ArrayList<>(ordered.subList(0, Math.max(0, Math.min(keep, ordered.size()))));
            kept.sort(Comparator.naturalOrder());
            return kept;
        }

        static List<Long> exempt(CompetitionEdition last, Collection<Match> lastMatches, League league,
                Set<Long> eligible, int exemptCount) {
            Map<Long, Integer> furthest = new HashMap<>();
            int finalRound = 0;
            if (lastMatches != null) {
                for (Match m : lastMatches) {
                    if (m != null && m.getRound() != null) {
                        finalRound = Math.max(finalRound, m.getRound());
                    }
                }
                for (Match m : lastMatches) {
                    if (m == null || m.getRound() == null) {
                        continue;
                    }
                    for (Long id : new Long[] { m.getHomeClubId(), m.getAwayClubId() }) {
                        if (id != null) {
                            furthest.merge(id, m.getRound(), Math::max);
                        }
                    }
                }
            }
            if (last != null && last.getChampionsId() != null) {
                furthest.merge(last.getChampionsId(), finalRound + 1, Math::max);
            }
            int fromFinal = Integer.numberOfTrailingZeros(Integer.highestOneBit(Math.max(2, CupEntry.EXEMPT_LAST))) - 1;
            int reached = Math.max(1, finalRound - fromFinal);
            List<Long> out = new ArrayList<>();
            furthest.entrySet().stream()
                    .filter(e -> e.getValue() >= reached && eligible.contains(e.getKey()))
                    .sorted(Map.Entry.<Long, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                    .limit(exemptCount)
                    .forEach(e -> out.add(e.getKey()));
            if (league != null && out.size() < exemptCount) {
                for (Long id : lastTable(league)) {
                    if (out.size() >= exemptCount) {
                        break;
                    }
                    if (eligible.contains(id) && !out.contains(id)) {
                        out.add(id);
                    }
                }
            }
            assertFalse(out.size() > exemptCount);
            return out;
        }

        private static List<Long> lastTable(League league) {
            List<Long> out = new ArrayList<>();
            if (league.getEditions() == null) {
                return out;
            }
            for (int i = league.getEditions().size() - 1; i >= 0; i--) {
                CompetitionEdition e = league.getEditions().get(i);
                if (e != null && !e.getFinalStandings().isEmpty()) {
                    List<LeagueStandingRow> rows = new ArrayList<>(e.getFinalStandings());
                    rows.sort(Comparator.comparing(r -> r.getPosition() == null ? Integer.MAX_VALUE : r.getPosition()));
                    for (LeagueStandingRow r : rows) {
                        if (r.getClubId() != null) {
                            out.add(r.getClubId());
                        }
                    }
                    return out;
                }
            }
            return out;
        }
    }
}
