package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * POST-01: a frozen or flooded ground postpones the match by the seeded weather; the League match is rearranged on a
 * day both clubs are free before the closing, a cup tie on the next free day, a friendly cancelled; the letters; a
 * whole winter keeps every pairing (n(n-1) fixtures) and puts off only a few.
 */
class PostponementsTests extends BaseTest {

    private static final long SEED = 1890L;
    private static final LocalDate FROSTY_SATURDAY = LocalDate.of(1889, 1, 12);
    private static final LocalTime KICK_OFF = LocalTime.of(15, 0);

    private long nextId = 100;

    /** A ground key whose seeded weather on {@code day} calls the match off (or keeps it fit). */
    private static String ground(RandomSource root, LocalDate day, boolean unfit) {
        for (int i = 0; i < 5000; i++) {
            String g = "ground-" + i;
            if ((Postponements.calledOff(root, day, g) != null) == unfit) {
                return g;
            }
        }
        throw new AssertionError("no ground found");
    }

    private Club club(SaveGame game, String name, String ground) {
        Club c = new Club(name);
        c.setId(nextId++);
        Stadium s = new Stadium();
        s.setName(name + " Park");
        s.setDataId(ground);
        s.setCapacity(5000);
        c.setStadium(s);
        game.getAllClubs().add(c);
        return c;
    }

    private Match match(int type, Club home, Club away, LocalDate day) {
        Match m = new Match();
        m.setId(nextId++);
        m.setMatchType(type);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(day.atTime(KICK_OFF));
        m.setIsAccepted(true);
        home.getScheduledMatches().add(m);
        away.getScheduledMatches().add(m);
        return m;
    }

    private static void playerManages(SaveGame game, Club club) {
        Person owner = new Person();
        owner.setCurrentClubId(club.getId());
        game.setOwner(owner);
    }

    @Test
    void onlyAFrozenOrWaterloggedGroundIsCalledOff() {
        RandomSource always = RandomSource.seeded(1);
        int frost = 0;
        int flood = 0;
        for (int i = 0; i < 2000; i++) {
            RandomSource r = always.fork("t" + i);
            assertNull(Postponements.verdict(MatchWeather.DRY, r));
            assertNull(Postponements.verdict(new MatchWeather(Surface.WET, PitchConditions.RAIN), r));
            frost += Postponements.verdict(new MatchWeather(Surface.FROZEN, PitchConditions.DRY), r) != null ? 1 : 0;
            flood += Postponements.verdict(new MatchWeather(Surface.MUDDY, PitchConditions.WATERLOGGED), r) != null
                    ? 1 : 0;
        }
        assertTrue(frost > 800 && frost < 1200, "half the frozen grounds: " + frost);
        assertTrue(flood > 450 && flood < 750, "three in ten waterlogged grounds: " + flood);
        // September: no frost, no call-off on any ground
        RandomSource root = RandomSource.seeded(SEED);
        for (int i = 0; i < 500; i++) {
            Postponements.CallOff c = Postponements.calledOff(root, LocalDate.of(1888, 9, 15), "ground-" + i);
            assertTrue(c == null || c.cause() == Postponements.Cause.FLOOD, "no frost in September");
        }
        // the same seed, day and ground: the same verdict
        String g = ground(root, FROSTY_SATURDAY, true);
        assertEquals(Postponements.calledOff(root, FROSTY_SATURDAY, g),
                Postponements.calledOff(RandomSource.seeded(SEED), FROSTY_SATURDAY, g));
    }

    @Test
    void aLeagueMatchOnAnUnfitGroundIsRearrangedOnAFreeDayBeforeTheClosing() {
        RandomSource root = RandomSource.seeded(SEED);
        SaveGame game = new SaveGame();
        Club home = club(game, "Preston", ground(root, FROSTY_SATURDAY, true));
        Club away = club(game, "Bolton", ground(root, FROSTY_SATURDAY, false));
        Club other = club(game, "Stoke", ground(root, FROSTY_SATURDAY, false));
        playerManages(game, away);
        Match m = match(Match.LEAGUE_MATCH, home, away, FROSTY_SATURDAY);
        // the clubs' own next fixtures block the first candidate days
        LocalDate monday = FROSTY_SATURDAY.plusDays(2);
        match(Match.FRIENDLY_MATCH, home, other, monday);
        match(Match.LEAGUE_MATCH, other, away, monday.plusDays(2)); // Wednesday

        List<Message> letters = new ArrayList<>();
        List<Postponements.Postponed> out = Postponements.daily(game, FROSTY_SATURDAY, root, letters::add);

        assertEquals(1, out.size());
        LocalDate d = m.getMatchDateTime().toLocalDate();
        assertNotEquals(FROSTY_SATURDAY, d);
        assertEquals(FROSTY_SATURDAY.atTime(KICK_OFF), m.getPostponedFrom());
        assertEquals(1, m.getPostponements());
        assertNotNull(m.getPostponedWhy());
        assertFalse(d.isBefore(FROSTY_SATURDAY.plusDays(Postponements.NOTICE_DAYS)));
        assertFalse(d.isAfter(SeasonCalendar.forDate(FROSTY_SATURDAY).leagueClosing()), "before the closing");
        assertNotEquals(DayOfWeek.SUNDAY, d.getDayOfWeek());
        assertNotEquals(DayOfWeek.FRIDAY, d.getDayOfWeek());
        for (Club c : List.of(home, away)) {
            for (Match x : c.getScheduledMatches()) {
                if (x != m) {
                    LocalDate xd = x.getMatchDateTime().toLocalDate();
                    assertTrue(Math.abs(xd.toEpochDay() - d.toEpochDay()) > 1,
                            c.getName() + " is free and rested on " + d + " (other match " + xd + ")");
                }
            }
        }
        assertTrue(home.getScheduledMatches().contains(m) && away.getScheduledMatches().contains(m), "kept");
        assertFalse(Boolean.TRUE.equals(m.getIsPlayed()));

        // the player's (away) club gets the letter with the why line and the new day
        assertEquals(1, letters.size());
        Message letter = letters.get(0);
        assertEquals(Postponements.MSG_POSTPONED, letter.getMessageType());
        assertTrue(letter.getTitle().contains("Preston") && letter.getTitle().contains("Bolton"), letter.getTitle());
        String text = letter.getPlainTextMessage();
        assertTrue(text.contains("Preston Park"), text);
        assertTrue(text.contains("frost") || text.contains("frozen") || text.contains("water"), text);
        assertTrue(text.contains("League"), text);

        // the next morning the match is not on the old day any more: nothing to put off again
        assertTrue(Postponements.daily(game, FROSTY_SATURDAY, root, letters::add).isEmpty());
    }

    @Test
    void aCupTieIsPlayedOnTheNextFreeDayAndAFriendlyIsCancelled() {
        RandomSource root = RandomSource.seeded(SEED);
        SaveGame game = new SaveGame();
        String frozen = ground(root, FROSTY_SATURDAY, true);
        Club a = club(game, "Villa", frozen);
        Club b = club(game, "Derby", "elsewhere");
        Club c = club(game, "Wolves", frozen);
        Club d = club(game, "Notts", "elsewhere-2");
        playerManages(game, d); // WEATHER-01: away at the frozen friendly, so the call-off is the old rule
        Match tie = match(Match.CUP_MATCH, a, b, FROSTY_SATURDAY);
        match(Match.FRIENDLY_MATCH, a, d, FROSTY_SATURDAY.plusDays(1 + 1)); // Monday: not free
        Match nextRound = new Match();
        nextRound.setId(nextId++);
        nextRound.setMatchType(Match.CUP_MATCH);
        nextRound.setParentMatch1Id(tie.getId());
        nextRound.setMatchDateTime(FROSTY_SATURDAY.plusDays(14).atTime(KICK_OFF));
        a.getScheduledMatches().add(nextRound);
        Match friendly = match(Match.FRIENDLY_MATCH, c, d, FROSTY_SATURDAY);

        List<Message> letters = new ArrayList<>();
        List<Postponements.Postponed> out = Postponements.daily(game, FROSTY_SATURDAY, root, letters::add);
        assertEquals(2, out.size(), "both matches on the frozen ground");

        LocalDate tieDay = tie.getMatchDateTime().toLocalDate();
        assertEquals(FROSTY_SATURDAY.plusDays(3), tieDay, "Monday is taken: Tuesday, before the next round");
        assertTrue(tieDay.isBefore(nextRound.getMatchDateTime().toLocalDate()));
        assertEquals(1, tie.getPostponements());

        assertFalse(c.getScheduledMatches().contains(friendly), "the friendly is cancelled");
        assertFalse(d.getScheduledMatches().contains(friendly));
        assertEquals(1, letters.size(), "the player club (Notts, the visitors) only");
        assertTrue(letters.get(0).getPlainTextMessage().contains("cancelled"), letters.get(0).getPlainTextMessage());
    }

    /**
     * ECS-CAREER2 (seed 1888 ECS career, 1 Feb 1890): a qualifying replay called off on the Friday went to the Saturday
     * of the next round, which was then played before its open draw. A replay's next round is the one its first tie
     * feeds; a tie with no free day before that round is played on the day whatever the ground.
     */
    @Test
    void aCupReplayThatTheNextRoundCannotWaitForIsPlayedOnTheDay() {
        RandomSource root = RandomSource.seeded(SEED);
        SaveGame game = new SaveGame();
        Club a = club(game, "South Shore", ground(root, FROSTY_SATURDAY, true));
        Club b = club(game, "Derby", "elsewhere");
        Match first = match(Match.CUP_MATCH, b, a, FROSTY_SATURDAY.minusDays(3));
        first.setBracketPath("R1M1");
        b.getScheduledMatches().remove(first);
        a.getScheduledMatches().remove(first);
        first.setIsPlayed(true);
        a.getPlayedMatches().add(first);
        b.getPlayedMatches().add(first);
        Match replay = match(Match.CUP_MATCH, a, b, FROSTY_SATURDAY);
        replay.setBracketPath("R1M1R");
        replay.setParentMatch1Id(first.getId());
        Match nextRound = new Match();
        nextRound.setId(nextId++);
        nextRound.setMatchType(Match.CUP_MATCH);
        nextRound.setParentMatch1Id(first.getId()); // the next round names the first tie, not the replay
        nextRound.setMatchDateTime(FROSTY_SATURDAY.plusDays(1).atTime(KICK_OFF));
        club(game, "Bye", "x").getScheduledMatches().add(nextRound);

        assertEquals(FROSTY_SATURDAY.plusDays(1), Postponements.nextRoundDay(game, replay), "found through the first tie");
        assertTrue(Postponements.daily(game, FROSTY_SATURDAY, root, null).isEmpty(), "played whatever the ground");
        assertEquals(FROSTY_SATURDAY, replay.getMatchDateTime().toLocalDate());

        // with a fortnight to the next round the replay is put off to a free day before it
        nextRound.setMatchDateTime(FROSTY_SATURDAY.plusDays(14).atTime(KICK_OFF));
        assertEquals(1, Postponements.daily(game, FROSTY_SATURDAY, root, null).size());
        assertTrue(replay.getMatchDateTime().toLocalDate().isBefore(FROSTY_SATURDAY.plusDays(14)));
    }

    @Test
    void aMatchPutOffTwiceIsPlayedOnTheThird() {
        RandomSource root = RandomSource.seeded(SEED);
        SaveGame game = new SaveGame();
        Club home = club(game, "Accrington", ground(root, FROSTY_SATURDAY, true));
        Club away = club(game, "Everton", "x");
        Match m = match(Match.LEAGUE_MATCH, home, away, FROSTY_SATURDAY);
        m.setPostponements(Postponements.MAX_POSTPONEMENTS);
        assertTrue(Postponements.daily(game, FROSTY_SATURDAY, root, null).isEmpty());
        assertEquals(FROSTY_SATURDAY, m.getMatchDateTime().toLocalDate());
    }

    /**
     * A winter of a four-club league (12 fixtures, two a Saturday from November to April) walked day by day: every
     * pairing still meets once at each ground, no club has two matches a day, all before the closing, and only a few
     * are put off.
     */
    @Test
    void aWinterKeepsEveryPairingAndPutsOffAFew() {
        int totalPostponed = 0;
        int seeds = 20;
        for (long seed = 1; seed <= seeds; seed++) {
            RandomSource root = RandomSource.seeded(seed);
            SaveGame game = new SaveGame();
            List<Club> clubs = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                clubs.add(club(game, "Club" + i, "seed" + seed + "-ground" + i));
            }
            List<Match> all = new ArrayList<>();
            LocalDate saturday = LocalDate.of(1888, 11, 3);
            int[][] rounds = { { 0, 1, 2, 3 }, { 0, 2, 1, 3 }, { 0, 3, 1, 2 }, { 1, 0, 3, 2 }, { 2, 0, 3, 1 },
                    { 3, 0, 2, 1 } };
            for (int[] r : rounds) {
                all.add(match(Match.LEAGUE_MATCH, clubs.get(r[0]), clubs.get(r[1]), saturday));
                all.add(match(Match.LEAGUE_MATCH, clubs.get(r[2]), clubs.get(r[3]), saturday));
                saturday = saturday.plusWeeks(3);
            }
            LocalDate closing = SeasonCalendar.forDate(LocalDate.of(1888, 11, 3)).leagueClosing();
            for (LocalDate day = LocalDate.of(1888, 11, 1); !day.isAfter(closing); day = day.plusDays(1)) {
                totalPostponed += Postponements.daily(game, day, root, null).size();
            }
            assertEquals(12, all.size());
            Set<String> pairs = new HashSet<>();
            Map<String, Integer> perClubDay = new HashMap<>();
            for (Match m : all) {
                assertTrue(pairs.add(m.getHomeClubId() + "v" + m.getAwayClubId()), "each pairing once");
                LocalDate d = m.getMatchDateTime().toLocalDate();
                assertFalse(d.isAfter(closing), "before the closing: " + d);
                for (Long id : new Long[] { m.getHomeClubId(), m.getAwayClubId() }) {
                    assertEquals(1, perClubDay.merge(id + "@" + d, 1, Integer::sum), "one match a day: " + id + " " + d);
                }
                assertTrue(game.getClubById(m.getHomeClubId()).getScheduledMatches().contains(m));
            }
            assertEquals(12, pairs.size(), "n(n-1) fixtures");
        }
        double perSeason = (double) totalPostponed / seeds;
        // 12 winter fixtures; about 6% of a Dec-Feb Saturday's grounds unfit, less in Nov and Mar: well under two
        assertTrue(totalPostponed > 0, "some winter postponements over " + seeds + " seasons");
        assertTrue(perSeason < 2.0, "few postponements: " + perSeason + " a season");
    }

    private static int frostCalls(LocalDate day, double share) {
        Postponements.frostShare = d -> share;
        try {
            RandomSource root = RandomSource.seeded(SEED);
            int n = 0;
            for (int i = 0; i < 4000; i++) {
                Postponements.CallOff c = Postponements.calledOff(root, day, "ground-" + i);
                n += c != null && c.cause() == Postponements.Cause.FROST ? 1 : 0;
            }
            return n;
        } finally {
            Postponements.frostShare = com.rndmodgames.futtoboru.engine.era.EraRules::frostShare;
        }
    }

    /** FROST-01: the era multiplier makes frost call-offs about three times likelier; share 1 leaves the draw alone. */
    @Test
    void aHardWinterTriplesTheFrostCallOffsAndOffIsUnchanged() {
        LocalDate day = LocalDate.of(1890, 12, 20);
        int normal = frostCalls(day, 1.0);
        int hard = frostCalls(day, 3.0);
        assertTrue(hard > normal * 2.4 && hard < normal * 3.6, "about x3: " + normal + " -> " + hard);
        // the default (no era param in core yet) is the same draw as share 1
        assertEquals(normal, frostCalls(day, 1.0));
        Postponements.frostShare = d -> 1.0;
        try {
            RandomSource root = RandomSource.seeded(SEED);
            for (int i = 0; i < 300; i++) {
                Postponements.CallOff c = Postponements.calledOff(root, day, "ground-" + i);
                assertTrue(c == null || !c.hardFrost(), "no hard-frost flag when the era is off");
            }
        } finally {
            Postponements.frostShare = com.rndmodgames.futtoboru.engine.era.EraRules::frostShare;
        }
        // summer: the multiplier never freezes a ground
        assertEquals(0, frostCalls(LocalDate.of(1890, 9, 20), 3.0));
    }

    /** FROST-01: the multiplier follows the date: only inside the window. */
    @Test
    void theMultiplierAppliesOnlyInsideTheWindow() {
        Postponements.frostShare = d -> !d.isBefore(LocalDate.of(1890, 11, 25)) && d.isBefore(LocalDate.of(1891, 1, 22))
                ? 3.0 : 1.0;
        try {
            RandomSource root = RandomSource.seeded(SEED);
            LocalDate outside = LocalDate.of(1891, 2, 7);
            LocalDate inside = LocalDate.of(1890, 12, 20);
            int in = 0;
            int out = 0;
            for (int i = 0; i < 3000; i++) {
                Postponements.CallOff a = Postponements.calledOff(root, inside, "ground-" + i);
                Postponements.CallOff b = Postponements.calledOff(root, outside, "ground-" + i);
                in += a != null && a.hardFrost() ? 1 : 0;
                out += b != null && b.hardFrost() ? 1 : 0;
            }
            assertTrue(in > 0, "hard-frost call-offs inside the window");
            assertEquals(0, out, "none outside it");
        } finally {
            Postponements.frostShare = com.rndmodgames.futtoboru.engine.era.EraRules::frostShare;
        }
    }

    /** FROST-01: the player's letter names the hard frost; an ordinary frost letter does not. */
    @Test
    void theLetterNamesTheHardFrost() {
        SaveGame game = new SaveGame();
        Club home = club(game, "Preston", "g1");
        Club away = club(game, "Bolton", "g2");
        Match m = match(Match.LEAGUE_MATCH, home, away, FROSTY_SATURDAY);
        LocalDateTime nd = FROSTY_SATURDAY.plusDays(10).atTime(KICK_OFF);
        Message hard = Postponements.letter(game, new Postponements.Postponed(m,
                new Postponements.CallOff(Postponements.Cause.FROST, false, true), FROSTY_SATURDAY, nd), home, away);
        Message plain = Postponements.letter(game, new Postponements.Postponed(m,
                new Postponements.CallOff(Postponements.Cause.FROST, false, false), FROSTY_SATURDAY, nd), home, away);
        assertTrue(hard.getPlainTextMessage().contains("great frost of this winter"), hard.getPlainTextMessage());
        assertFalse(plain.getPlainTextMessage().contains("great frost of this winter"));
    }

    /** FIX-RED: a League match rearranged past the closing stays in its season: the edition's end follows it. */
    @Test
    void aLeagueMatchRearrangedPastTheClosingStretchesItsSeason() {
        SaveGame game = new SaveGame();
        Club home = club(game, "Preston", "g1");
        Club away = club(game, "Bolton", "g2");
        Club other = club(game, "Derby", "g3");
        com.rndmodgames.futtoboru.data.CompetitionEdition season = new com.rndmodgames.futtoboru.data.CompetitionEdition();
        season.setStartDate(LocalDate.of(1888, 9, 1).atStartOfDay());
        season.setEndDate(LocalDate.of(1889, 4, 20).atTime(23, 59));
        com.rndmodgames.futtoboru.data.League league = new com.rndmodgames.futtoboru.data.League();
        league.setLeagueClubs(new ArrayList<>(List.of(home, away)));
        league.setEditions(new ArrayList<>(List.of(season)));
        com.rndmodgames.futtoboru.data.Authority fa = new com.rndmodgames.futtoboru.data.Authority();
        fa.setLeagues(new ArrayList<>(List.of(league)));
        game.setMainAuthority(fa);
        Match m = match(Match.LEAGUE_MATCH, home, away, LocalDate.of(1889, 4, 20));
        LocalDateTime from = m.getMatchDateTime();
        Postponements.stretchSeason(game, m, from, LocalDate.of(1889, 4, 22).atTime(KICK_OFF));
        assertEquals(LocalDate.of(1889, 4, 22).atTime(23, 59), season.getEndDate(), "the season ends with the match");
        Postponements.stretchSeason(game, m, from, LocalDate.of(1889, 4, 10).atTime(KICK_OFF));
        assertEquals(LocalDate.of(1889, 4, 22).atTime(23, 59), season.getEndDate(), "never shortened");
        Match notLeague = match(Match.LEAGUE_MATCH, home, other, LocalDate.of(1889, 4, 20));
        Postponements.stretchSeason(game, notLeague, notLeague.getMatchDateTime(),
                LocalDate.of(1889, 5, 1).atTime(KICK_OFF));
        assertEquals(LocalDate.of(1889, 4, 22).atTime(23, 59), season.getEndDate(), "a club outside the league: no");
    }
}
