package com.rndmodgames.futtoboru.tables.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/** HIST-01: the career table's rows and stars, headless. */
class PlayerCareerTest {

    static Player man(long id) {
        Person person = new Person();
        person.setId(id);
        Player p = new Player();
        p.setId(id);
        p.setPerson(person);
        return p;
    }

    static Club club(long id, String name) {
        Club c = new Club(name);
        c.setId(id);
        c.setPlayedMatches(new ArrayList<>());
        return c;
    }

    /** A played match of {@code club} against club 99, the man in slot 2 rated {@code tenths}, scoring {@code goals}. */
    static Match play(Club club, Player p, LocalDateTime when, boolean home, int tenths, int goals) {
        Match m = new Match();
        m.setId((long) (club.getPlayedMatches().size() + 1) * 1000 + club.getId());
        m.setMatchDateTime(when);
        m.setHomeClubId(home ? club.getId() : 99L);
        m.setAwayClubId(home ? 99L : club.getId());
        m.setHomeGoals(1);
        m.setAwayGoals(1);
        TeamSheet sheet = new TeamSheet();
        sheet.setPlayerId(2, p.getId());
        if (home) {
            m.setHomeSheet(sheet);
        } else {
            m.setAwaySheet(sheet);
        }
        StringBuilder r = new StringBuilder();
        for (int i = 0; i < 22; i++) {
            r.append(i == 0 ? "" : ",").append(i == (home ? 2 : 13) ? tenths : 0);
        }
        m.setRatings(r + ";-1");
        List<Long> scorers = new ArrayList<>();
        for (int g = 0; g < goals; g++) {
            scorers.add(p.getPerson().getId());
        }
        if (home) {
            m.setHomeScorerIds(scorers);
        } else {
            m.setAwayScorerIds(scorers);
        }
        m.setIsPlayed(true);
        club.getPlayedMatches().add(m);
        return m;
    }

    @Test
    void aRowPerSeasonAndClubOldestFirstWithTheLiveSeasonLast() {
        Player p = man(7);
        Club preston = club(1, "Preston");
        Club villa = club(2, "Villa");
        // 1888-89 at Villa: two matches (one in April, before the 1 May rollover)
        play(villa, p, LocalDateTime.of(1888, 10, 6, 15, 0), true, 60, 1);
        play(villa, p, LocalDateTime.of(1889, 4, 20, 15, 0), false, 80, 0);
        // 1889-90 at Preston: a May friendly (the new engagements' season) and an autumn match
        play(preston, p, LocalDateTime.of(1889, 5, 11, 15, 0), true, 70, 2);
        play(preston, p, LocalDateTime.of(1889, 9, 14, 15, 0), true, 0, 0); // unrated
        List<Club> clubs = List.of(preston, villa);

        List<PlayerDetailData.CareerRow> rows = PlayerDetailData.career(clubs, p, preston, LocalDate.of(1889, 10, 1),
                id -> id == 1L ? "Preston" : "Villa");
        assertEquals(2, rows.size(), "two seasons, one club each");
        PlayerDetailData.CareerRow first = rows.get(0);
        assertEquals("1888-89", first.seasonName());
        assertEquals("Villa", first.club);
        assertEquals(2, first.apps);
        assertEquals(1, first.goals);
        assertEquals(7.0, first.average, 1e-9);
        assertFalse(first.current);
        PlayerDetailData.CareerRow now = rows.get(1);
        assertEquals("1889-90", now.seasonName());
        assertEquals("Preston", now.club);
        assertEquals(2, now.apps);
        assertEquals(2, now.goals);
        assertEquals(7.0, now.average, 1e-9, "an unrated match counts as an app, not in the average");
        assertTrue(now.current, "the season running today at his club is live");

        // live: one more match today and the row moves
        play(preston, p, LocalDateTime.of(1889, 10, 5, 15, 0), false, 90, 1);
        PlayerDetailData.CareerRow later = PlayerDetailData.career(clubs, p, preston, LocalDate.of(1889, 10, 6),
                id -> "x").get(1);
        assertEquals(3, later.apps);
        assertEquals(3, later.goals);
        assertEquals(8.0, later.average, 1e-9);
    }

    @Test
    void anAiManANewcomerAndAFreeAgentGetTheSameTable() {
        Player ai = man(8);
        Club villa = club(2, "Villa");
        Club wolves = club(3, "Wolves");
        play(wolves, ai, LocalDateTime.of(1888, 9, 8, 15, 0), true, 65, 0);
        play(villa, ai, LocalDateTime.of(1889, 1, 12, 15, 0), true, 75, 1); // moved mid-season
        List<PlayerDetailData.CareerRow> rows = PlayerDetailData.career(List.of(villa, wolves), ai, villa,
                LocalDate.of(1889, 2, 1), id -> id == 2L ? "Villa" : "Wolves");
        assertEquals(2, rows.size(), "a season at two clubs is two rows");
        assertEquals("Wolves", rows.get(0).club);
        assertEquals("Villa", rows.get(1).club, "the present club closes the season");
        assertTrue(rows.get(1).current);

        Player newcomer = man(9);
        List<PlayerDetailData.CareerRow> fresh = PlayerDetailData.career(List.of(villa), newcomer, villa,
                LocalDate.of(1889, 2, 1), id -> "Villa");
        assertEquals(1, fresh.size(), "a man with no match has his live season");
        assertEquals(0, fresh.get(0).apps);
        assertEquals(0.0, fresh.get(0).average);

        assertTrue(PlayerDetailData.career(List.of(villa), newcomer, null, LocalDate.of(1889, 2, 1), id -> "")
                .isEmpty(), "a free agent with no match has no row");
        assertEquals(2, PlayerDetailData.career(List.of(villa, wolves), ai, null, LocalDate.of(1889, 2, 1),
                id -> "").size(), "a free agent keeps his past seasons");
    }

    @Test
    void theStarsSpreadWithTheClubsDoubt() {
        double good = 7.0;
        PerceptionStars.Rating known = PlayerDetailData.careerStars(good, 0);
        assertTrue(known.exact(), "our own man: exact stars");
        assertEquals(PlayerDetailData.markStars(good), known, "the same stars as his match marks");

        PerceptionStars.Rating watched = PlayerDetailData.careerStars(good, 2.5);
        PerceptionStars.Rating unseen = PlayerDetailData.careerStars(good, PlayerDetailData.UNSEEN_SPREAD);
        assertFalse(unseen.exact(), "a man nobody has seen: a range");
        assertTrue(unseen.hi() - unseen.lo() > watched.hi() - watched.lo(),
                "more doubt, wider stars: " + watched + " vs " + unseen);
        assertTrue(unseen.lo() <= known.lo() && known.hi() <= unseen.hi(), "the range holds the truth");
        assertFalse(PlayerDetailData.careerStars(0, 0).seen(), "no mark, no stars");

        assertEquals(PlayerDetailData.UNSEEN_SPREAD, PlayerDetailData.markSpread(null));
    }
}
