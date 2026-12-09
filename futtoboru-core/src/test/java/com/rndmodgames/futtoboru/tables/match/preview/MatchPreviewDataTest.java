package com.rndmodgames.futtoboru.tables.match.preview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;

/** F-08: the headless lookups of the Match Preview. */
class MatchPreviewDataTest {

    private static Match played(long day, long home, long away, int hg, int ag) {
        Match m = new Match();
        m.setHomeClubId(home);
        m.setAwayClubId(away);
        m.setHomeGoals(hg);
        m.setAwayGoals(ag);
        m.setMatchDateTime(LocalDateTime.of(1888, 9, 1, 15, 0).plusDays(day));
        return m;
    }

    /** BUG-03: a click on a future fixture shows that fixture (read-only), not "no upcoming match". */
    @Test
    void previewOfChosenFutureMatch() {
        Club c = new Club();
        c.setId(1L);
        Match next = new Match();
        next.setHomeClubId(1L);
        next.setAwayClubId(2L);
        next.setMatchDateTime(LocalDateTime.of(1888, 10, 6, 15, 0));
        Match later = new Match();
        later.setHomeClubId(3L);
        later.setAwayClubId(1L);
        later.setMatchDateTime(LocalDateTime.of(1888, 11, 3, 15, 0));
        c.setScheduledMatches(new ArrayList<>(List.of(next, later)));
        LocalDate today = LocalDate.of(1888, 10, 1);

        assertNull(MatchPreviewData.previewMatch(c, today, null), "nothing playable today");
        assertSame(later, MatchPreviewData.previewMatch(c, today, later), "the clicked match");
        assertTrue(MatchPreviewData.isFuture(later, today), "read-only: no Play, no Watch");

        LocalDate matchDay = LocalDate.of(1888, 10, 6);
        assertSame(next, MatchPreviewData.previewMatch(c, matchDay, null), "the day's match without a click");
        assertFalse(MatchPreviewData.isFuture(next, matchDay));
        assertSame(later, MatchPreviewData.previewMatch(c, matchDay, later), "a click still wins on a match day");

        later.setIsPlayed(true);
        assertSame(next, MatchPreviewData.previewMatch(c, matchDay, later), "a played match is not previewed");
    }

    @Test
    void formIsLastFiveOldestFirst() {
        Club c = new Club();
        c.setId(1L);
        List<Match> ms = new ArrayList<>();
        ms.add(played(6, 1, 2, 0, 3)); // L (oldest, dropped)
        ms.add(played(5, 2, 1, 0, 3)); // W away
        ms.add(played(4, 1, 2, 1, 1)); // D
        ms.add(played(3, 1, 2, 0, 1)); // L
        ms.add(played(2, 1, 2, 2, 0)); // W
        ms.add(played(1, 2, 1, 2, 2)); // D
        ms.add(played(0, 1, 2, 0, 2)); // L
        c.setPlayedMatches(ms);
        // by date: day0 L, day1 D, day2 W, day3 L, day4 D, day5 W, day6 L -> last five
        assertEquals(List.of('W', 'L', 'D', 'W', 'L'), MatchPreviewData.recentForm(c));
        assertEquals(List.of(), MatchPreviewData.recentForm(new Club()));
    }

    @Test
    void forecastNamesSkyAndGround() {
        var heavy = MatchPreviewData.forecast(new MatchWeather(Surface.MUDDY, PitchConditions.WATERLOGGED));
        assertEquals("weather_heavy_rain", heavy.skyKey());
        assertEquals("weather_ground_heavy", heavy.groundKey());
        var rain = MatchPreviewData.forecast(new MatchWeather(Surface.WET, PitchConditions.RAIN));
        assertEquals("weather_rain", rain.skyKey());
        assertEquals("weather_ground_soft", rain.groundKey());
        assertEquals("weather_fair", MatchPreviewData.forecast(MatchWeather.DRY).skyKey());
        assertEquals("weather_ground_frozen",
                MatchPreviewData.forecast(new MatchWeather(Surface.FROZEN, 0)).groundKey());
    }

    @Test
    void elevenFollowsTheShapeWithEmptyPlaces() {
        Club c = new Club();
        c.setId(1L);
        Player p = new Player();
        p.setId(7L);
        c.setPlayers(new ArrayList<>(List.of(p)));
        TeamSheet sheet = new TeamSheet(1L, TeamShape.TWO_THREE_FIVE, null);
        sheet.setPlayerId(0, 7L);
        var lines = MatchPreviewData.eleven(sheet, c);
        assertEquals(11, lines.size());
        assertEquals(p, lines.get(0).player());
        assertNull(lines.get(1).player());
        assertEquals(TeamShape.TWO_THREE_FIVE.slots().get(0), lines.get(0).slot());
    }

    @Test
    void seasonAndKitPath() {
        assertEquals("1888-89", MatchPreviewData.seasonOf(LocalDate.of(1888, 9, 8)));
        assertEquals("1888-89", MatchPreviewData.seasonOf(LocalDate.of(1889, 3, 2)));
        assertEquals("1899-00", MatchPreviewData.seasonOf(LocalDate.of(1899, 10, 2)));
        Club c = new Club();
        c.setDataId("accrington");
        assertEquals("art/match/kits/1888-89/accrington_1x.png",
                MatchPreviewData.kitPath(c, LocalDate.of(1888, 10, 1)));
        assertNull(MatchPreviewData.kitPath(new Club(), LocalDate.of(1888, 10, 1)));
    }

    @Test
    void dominantColourIgnoresTransparent() {
        int red = 0xff0000ff;
        int blue = 0x0000ffff;
        assertEquals(red, MatchPreviewData.dominantColour(new int[] {0, 0, 0, blue, red, red, 0x12345600}));
        assertEquals(0, MatchPreviewData.dominantColour(new int[] {0, 0}));
    }

    /** PT-C01-3: the strength in words and the committee's view of who is stronger. */
    @Test
    void strengthLine() {
        assertEquals("preview_strength_weak", MatchPreviewData.strengthKey(7.0));
        assertEquals("preview_strength_ordinary", MatchPreviewData.strengthKey(10.0));
        assertEquals("preview_strength_good", MatchPreviewData.strengthKey(11.0));
        assertEquals("preview_strength_strong", MatchPreviewData.strengthKey(14.0));

        assertEquals("preview_strength_great", MatchPreviewData.strengthKey(16.0));

        // STARS-02: the committee compares its views of the sides, not their true strength
        com.rndmodgames.futtoboru.engine.recruitment.Perception.Range strong =
                com.rndmodgames.futtoboru.engine.recruitment.Perception.exact(13f);
        com.rndmodgames.futtoboru.engine.recruitment.Perception.Range weak =
                com.rndmodgames.futtoboru.engine.recruitment.Perception.seen(9f, 11f, 10f);
        com.rndmodgames.futtoboru.engine.recruitment.Perception.Range close =
                com.rndmodgames.futtoboru.engine.recruitment.Perception.seen(12f, 14f, 12.85f);
        assertEquals(MatchPreviewData.Favourite.HOME, MatchPreviewData.favourite(strong, weak));
        assertEquals(MatchPreviewData.Favourite.AWAY, MatchPreviewData.favourite(weak, strong));
        assertEquals(MatchPreviewData.Favourite.EVEN, MatchPreviewData.favourite(strong, close));
        assertEquals(MatchPreviewData.Favourite.UNKNOWN, MatchPreviewData.favourite(null, null));
        assertEquals(MatchPreviewData.Favourite.UNKNOWN, MatchPreviewData.favourite(strong,
                com.rndmodgames.futtoboru.engine.recruitment.Perception.UNSEEN));
    }
}
