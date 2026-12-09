package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.IdAllocator;

/**
 * FIX-CUPBOT: the start season's data edition lists the real first round proper, which left Bolton and Stoke (out in
 * the real 1888-89 qualifying rounds) without a single tie in every career. A League club missing from that list now
 * plays one qualifying round for a place, the player's club and AI clubs alike (D17, D31).
 */
class CupStartEntryTests {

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
        league.setLeagueClubs(new ArrayList<>(clubs.subList(0, 12)));
        Authority authority = new Authority();
        authority.getLeagues().add(league);
        game.setMainAuthority(authority);
    }

    /** The data list: League clubs 0-9 (10 and 11 out, as Bolton and Stoke) and 22 others, 32 in all */
    private List<Long> dataList() {
        List<Long> ids = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            ids.add(clubs.get(i).getId());
        }
        for (int i = 12; i < 34; i++) {
            ids.add(clubs.get(i).getId());
        }
        return ids;
    }

    @Test
    void leagueClubsLeftOutOfTheDataListPlayAQualifyingRound() {
        world(40);
        Club bolton = clubs.get(10);
        Club stoke = clubs.get(11);

        CupEntry.Entry entry = CupEntry.startSeason(game, dataList(), RandomSource.seeded(1888));

        assertEquals(34, entry.entrants().size(), "the 32 of the list and the two League clubs");
        assertEquals(30, entry.exempt().size(), "two of the list's non-League clubs give up their exemption");
        assertEquals(1, entry.qualifyingRounds());
        assertEquals(2, entry.places());
        assertEquals(CupEntry.Reason.QUALIFYING, entry.reasonFor(bolton), "the player's club is in");
        assertEquals(CupEntry.Reason.QUALIFYING, entry.reasonFor(stoke), "the AI club too");
        for (int i = 0; i < 10; i++) {
            assertTrue(entry.exempt().contains(clubs.get(i).getId()), "a League club of the list stays exempt");
        }

        CupBracketGenerator generator = new CupBracketGenerator(new IdAllocator(IdAllocator.GAME_START),
                RandomSource.seeded(1888));
        List<Match> bracket = generator.generateEntryBracket(entry.entrants(), entry.exempt(), entry.qualifyingRounds(),
                CupEntry.PROPER_CLUBS - entry.exempt().size(), 1L, 2L, SeasonCalendar.forSeason(1888)::cupRoundDates);
        Map<Integer, Integer> ties = new HashMap<>();
        boolean boltonPlays = false;
        boolean stokePlays = false;
        for (Match m : bracket) {
            ties.merge(m.getRound(), 1, Integer::sum);
            if (m.getRound() == 1) {
                boltonPlays |= bolton.getId().equals(m.getHomeClubId()) || bolton.getId().equals(m.getAwayClubId());
                stokePlays |= stoke.getId().equals(m.getHomeClubId()) || stoke.getId().equals(m.getAwayClubId());
                assertTrue(m.getMatchDateTime().toLocalDate().isAfter(SeasonCalendar.forSeason(1888).cupFirstDraw()));
            }
        }
        assertEquals(2, ties.get(1), "two qualifying ties");
        assertEquals(16, ties.get(2), "the first round proper: 30 exempt and 2 qualifiers");
        assertTrue(boltonPlays, "Bolton has a tie to play");
        assertTrue(stokePlays, "Stoke has a tie to play");
    }

    @Test
    void aListWithEveryLeagueClubStaysAsTheDataHasIt() {
        world(40);
        List<Long> ids = new ArrayList<>();
        for (int i = 0; i < 32; i++) {
            ids.add(clubs.get(i).getId());
        }
        assertNull(CupEntry.startSeason(game, ids, RandomSource.seeded(1888)));
    }

    @Test
    void theDrawOfQualifiersIsSeeded() {
        world(40);
        CupEntry.Entry a = CupEntry.startSeason(game, dataList(), RandomSource.seeded(7));
        CupEntry.Entry b = CupEntry.startSeason(game, dataList(), RandomSource.seeded(7));
        assertEquals(a.exempt(), b.exempt());
        assertFalse(a.exempt().contains(clubs.get(10).getId()));
    }

    @Test
    void anotherCountrysCupNeverTakesTheLeaguesClubs() {
        world(40);
        com.rndmodgames.futtoboru.data.Country england = new com.rndmodgames.futtoboru.data.Country();
        england.setId(1L);
        league.setCountry(england);
        com.rndmodgames.futtoboru.data.Competition slc = new com.rndmodgames.futtoboru.data.Competition();
        slc.setDataId("scottish-league-cup");
        slc.setCountryId(2L);
        assertFalse(CupEntry.leagueClubsPlayIn(game, slc, 1965), "PLAY65-01: the Scottish League Cup is the Scots'");
        assertTrue(CupEntry.leagueClubsPlayIn(game, new com.rndmodgames.futtoboru.data.Competition(), 1888),
                "a cup with no data id is the FA Cup's case");
    }
}
