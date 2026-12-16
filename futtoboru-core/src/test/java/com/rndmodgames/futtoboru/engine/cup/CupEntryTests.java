package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.IdAllocator;

/**
 * CUP-02: a cup's next edition is entered by rule from this save's world: every club with an XI and a ground, the
 * clubs that went furthest in this save's last edition exempt, qualifying rounds sized to the rest.
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class CupEntryTests {

    private final SaveGame game = new SaveGame();
    private final League league = new League();
    private final List<Club> clubs = new ArrayList<>();

    /** n clubs with an XI and a ground; the first 12 are the League */
    private void world(int n) {
        for (int i = 0; i < n; i++) {
            Club club = new Club("Club " + i);
            club.setId(game.getIdAllocator().nextId());
            club.setStadium(new Stadium());
            for (int p = 0; p < 11; p++) {
                Player player = new Player();
                player.setPerson(new Person());
                club.getPlayers().add(player);
            }
            clubs.add(club);
            game.getAllClubs().add(club);
        }
        league.setName("Test League");
        league.setLeagueClubs(new ArrayList<>(clubs.subList(0, Math.min(12, n))));
        Authority authority = new Authority();
        authority.getLeagues().add(league);
        game.setMainAuthority(authority);
    }

    /** A played bracket over the given clubs: the lower id always wins */
    private static List<Match> playedBracket(List<Club> entrants) {
        return playedBracket(entrants, true);
    }

    private static List<Match> playedBracket(List<Club> entrants, boolean lowerWins) {
        List<Long> ids = new ArrayList<>();
        for (Club c : entrants) {
            ids.add(c.getId());
        }
        List<Match> all = new ArrayList<>();
        int round = 1;
        long matchId = 1_000_000;
        while (ids.size() > 1) {
            List<Long> next = new ArrayList<>();
            for (int i = 0; i + 1 < ids.size(); i += 2) {
                Match m = new Match();
                m.setId(matchId++);
                m.setRound(round);
                m.setHomeClubId(ids.get(i));
                m.setAwayClubId(ids.get(i + 1));
                m.setIsPlayed(true);
                all.add(m);
                next.add(lowerWins ? Math.min(ids.get(i), ids.get(i + 1)) : Math.max(ids.get(i), ids.get(i + 1)));
            }
            ids = next;
            round++;
        }
        return all;
    }

    private static CompetitionEdition edition(List<Club> entrants) {
        CompetitionEdition e = new CompetitionEdition();
        for (Club c : entrants) {
            e.getParticipantClubsIds().add(c.getId());
        }
        return e;
    }

    @Test
    void everyClubWithAnXiAndAGroundEntersByRuleNotLastYearsList() {
        world(60);
        Club noGround = clubs.get(40);
        noGround.setStadium(null);
        Club shortSquad = clubs.get(41);
        shortSquad.getPlayers().remove(0);
        CompetitionEdition last = edition(clubs.subList(0, 32));

        CupEntry.Entry entry = CupEntry.next(game, last, playedBracket(clubs.subList(0, 32)), 2);

        assertEquals(58, entry.entrants().size(), "60 clubs, one without a ground, one short of an XI");
        assertFalse(entry.entrants().contains(noGround.getId()));
        assertFalse(entry.entrants().contains(shortSquad.getId()));
        assertTrue(entry.entrants().contains(clubs.get(59).getId()), "a club outside last year's list enters");
        assertEquals(CupEntry.Reason.NO_SIDE, entry.reasonFor(noGround));
    }

    @Test
    void exemptionsFollowThisSavesLastRun() {
        world(60);
        List<Club> lastEntrants = new ArrayList<>(clubs.subList(20, 52)); // the League mostly outside last year's cup
        List<Match> run = playedBracket(lastEntrants);
        CompetitionEdition last = edition(lastEntrants);
        last.setChampionsId(lastEntrants.get(0).getId());
        CupEntry.Entry entry = CupEntry.next(game, last, run, 2);

        // the last sixteen of the run: the winners of its first round (the lower id of each pair)
        Set<Long> lastSixteen = new HashSet<>();
        for (Match m : run) {
            if (m.getRound() == 2) {
                lastSixteen.add(m.getHomeClubId());
                lastSixteen.add(m.getAwayClubId());
            }
        }
        assertEquals(CupEntry.EXEMPT_COUNT, entry.exempt().size());
        assertEquals(lastSixteen, new HashSet<>(entry.exempt()), "exempt = this save's last sixteen");
        assertEquals(lastEntrants.get(0).getId(), entry.exempt().get(0), "the holders first");

        // another save, another run (the higher id wins every tie): other exempt clubs
        List<Match> otherRun = playedBracket(lastEntrants, false);
        CupEntry.Entry other = CupEntry.next(game, edition(lastEntrants), otherRun, 2);
        assertFalse(new HashSet<>(entry.exempt()).equals(new HashSet<>(other.exempt())),
                "a different run in the save gives different exempt clubs");
    }

    @Test
    void exemptionsAreToppedUpByTheLeagueTable() {
        world(40);
        CompetitionEdition table = new CompetitionEdition();
        for (int i = 0; i < 12; i++) {
            LeagueStandingRow row = LeagueStandingRow.of(12 - i, clubs.get(i)); // club 11 top
            table.getFinalStandings().add(row);
        }
        league.getEditions().add(table);

        CupEntry.Entry entry = CupEntry.next(game, null, List.of(), 2); // no run to go on
        assertEquals(12, entry.exempt().size(), "only the League's twelve have a record");
        assertEquals(clubs.get(11).getId(), entry.exempt().get(0), "top of the table first");
    }

    /** GD-PACK: an edition's format replaces the placeholders; no format is the same entry as before */
    @Test
    void theSeasonPacksFormatSteersTheEntry() {
        world(60);
        List<Club> lastEntrants = clubs.subList(0, 32);
        List<Match> run = playedBracket(lastEntrants);
        CompetitionEdition last = edition(lastEntrants);
        CupEntry.Entry plain = CupEntry.next(game, last, run, 4);
        CupEntry.Entry same = CupEntry.next(game, last, run, 4, null);
        assertEquals(plain.entrants(), same.entrants());
        assertEquals(plain.qualifyingRounds(), same.qualifyingRounds());

        // 8 exempt, a first round proper of 16, at most one qualifying round: 8 places, 16 slots for the others
        com.rndmodgames.futtoboru.system.data.CupFormat format = new com.rndmodgames.futtoboru.system.data.CupFormat(1,
                16, "previous-run", "R2", true, 8, "placeholder");
        CupEntry.Entry e = CupEntry.next(game, last, run, 4, format);
        assertEquals(8, e.exempt().size());
        assertEquals(1, e.qualifyingRounds());
        assertEquals(8, e.places());
        assertEquals(24, e.entrants().size(), "8 exempt + the 16 slots of one qualifying round for 8 places");
    }

    @Test
    void qualifyingRoundsFitTheEntry() {
        world(60);
        List<Club> lastEntrants = clubs.subList(0, 32);
        CupEntry.Entry big = CupEntry.next(game, edition(lastEntrants), playedBracket(lastEntrants), 4);
        // 60 entrants: 16 exempt, 44 others for 16 places: 44 > 32 so two rounds (64 slots)
        assertEquals(2, big.qualifyingRounds());
        assertEquals(16, big.places());

        SaveGame small = game;
        for (int i = 59; i >= 40; i--) {
            small.getAllClubs().remove(clubs.get(i));
        }
        CupEntry.Entry mid = CupEntry.next(small, edition(lastEntrants), playedBracket(lastEntrants), 4);
        // 40 entrants: 24 others for 16 places: one round
        assertEquals(40, mid.entrants().size());
        assertEquals(1, mid.qualifyingRounds());

        for (int i = 39; i >= 30; i--) {
            small.getAllClubs().remove(clubs.get(i));
        }
        CupEntry.Entry few = CupEntry.next(small, edition(lastEntrants), playedBracket(lastEntrants), 4);
        assertEquals(0, few.qualifyingRounds(), "30 clubs fit the first round proper");
        assertEquals(CupEntry.Reason.DIRECT, few.reasonFor(clubs.get(20)));
    }

    @Test
    void theCalendarCapsTheRoundsAndTheEntryIsCutLeagueAndPlayerLast() {
        world(100);
        Person owner = new Person();
        owner.setCurrentClubId(clubs.get(99).getId());
        game.setOwner(owner);
        List<Club> lastEntrants = clubs.subList(0, 32);
        CupEntry.Entry entry = CupEntry.next(game, edition(lastEntrants), playedBracket(lastEntrants), 1);
        assertEquals(1, entry.qualifyingRounds(), "one round fits the calendar");
        assertEquals(16 + 32, entry.entrants().size(), "16 exempt + 32 for one qualifying round");
        assertTrue(entry.entrants().contains(clubs.get(99).getId()), "the player's club is kept");
        for (Club c : league.getLeagueClubs()) {
            assertTrue(entry.entrants().contains(c.getId()), "League clubs are kept");
        }
        assertEquals(CupEntry.Reason.CUT, entry.reasonFor(clubs.get(98)));
    }

    @Test
    void theEntryBracketPlaysQualifyingRoundsThenTheExemptJoin() {
        world(60);
        List<Club> lastEntrants = clubs.subList(0, 32);
        CupEntry.Entry entry = CupEntry.next(game, edition(lastEntrants), playedBracket(lastEntrants), 2);
        CupBracketGenerator generator = new CupBracketGenerator(new IdAllocator(IdAllocator.GAME_START),
                RandomSource.seeded(1889));
        List<Match> bracket = generator.generateEntryBracket(entry.entrants(), entry.exempt(), entry.qualifyingRounds(),
                entry.places(), 1L, 2L, SeasonCalendar.forSeason(1889)::cupRoundDates);

        Map<Integer, Integer> ties = new HashMap<>();
        Map<Long, Integer> firstRound = new HashMap<>();
        for (Match m : bracket) {
            ties.merge(m.getRound(), 1, Integer::sum);
            for (Long id : new Long[] { m.getHomeClubId(), m.getAwayClubId() }) {
                if (id != null) {
                    firstRound.merge(id, m.getRound(), Math::min);
                }
            }
        }
        // 44 others for 16 places in two rounds: 64 slots, 20 byes, 12 first-round ties
        assertEquals(12, ties.get(1));
        assertEquals(16, ties.get(2), "second qualifying round: 12 winners + 20 byes");
        assertEquals(16, ties.get(3), "first round proper: 16 qualifiers + 16 exempt");
        assertEquals(1, ties.get(7), "the final");
        for (Long id : entry.exempt()) {
            assertEquals(3, firstRound.get(id), "an exempt club starts in the first round proper");
        }
        for (Match m : bracket) {
            if (m.getRound() == 1) {
                assertFalse(entry.exempt().contains(m.getHomeClubId()) || entry.exempt().contains(m.getAwayClubId()));
            }
        }
        LocalDateTime firstTie = null;
        for (Match m : bracket) {
            if (m.getRound() == 1) {
                firstTie = m.getMatchDateTime();
            }
        }
        assertTrue(firstTie.toLocalDate().isAfter(SeasonCalendar.forSeason(1889).cupFirstDraw()),
                "the qualifying rounds are played after the first draw");
    }
}
