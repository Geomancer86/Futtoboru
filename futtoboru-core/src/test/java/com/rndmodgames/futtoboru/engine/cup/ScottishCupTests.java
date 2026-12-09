package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.autotest.PlayerBot;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.season.LeagueFoundingDay;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.CupFormat;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SCO-CUP: the Scottish Cup beside the FA Cup. Its data (competition, dated editions with their formats, Scotland's
 * cup calendar), its joining the game with Scotland's clubs on 30 April 1890, its entry by rule (Scottish clubs only,
 * AI and all alike), its 1890-91 draw on Scotland's calendar with one letter per round for a secretary in England, the
 * why line of an English club, a save round trip and an older save, and the FA Cup's entry unchanged by the Scots.
 */
@Tag("slow") // a new 1888 game and a founding: over 2 s
class ScottishCupTests extends BaseTest {

    static final String CUP = "scottish-cup";
    static final LocalDateTime FOUNDED = LocalDateTime.of(1890, 4, 30, 0, 0);

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static PlayerBot newGame() {
        PlayerBot.Strategy s = new PlayerBot.Strategy();
        s.alsoCountries = java.util.List.of("scotland", "ireland"); // DC-03c: the career ticks them
        s.clubDataId = "nottingham-forest";
        return PlayerBot.newGame(1888L, s);
    }

    private static Competition cup(SaveGame g, String dataId) {
        for (Competition c : g.getAllCups()) {
            if (c != null && dataId.equals(c.getDataId())) {
                return c;
            }
        }
        return null;
    }

    private static boolean scot(Club c) {
        return c != null && c.getCountry() != null && "scotland".equals(c.getCountry().getDataId());
    }

    private static void found(PlayerBot bot) {
        SaveGame g = bot.game();
        g.setGameDate(FOUNDED);
        LeagueFoundingDay.daily(new LeagueFoundingDay.Context(g, DatabaseLoader.getInstance(), bot.app.random(),
                null), FOUNDED);
    }

    @Test
    void theDataHasTheCupItsDatedEditionsAndScotlandsCalendar() {
        newGame();
        DatabaseLoader db = DatabaseLoader.getInstance();
        Competition data = db.getCompetitionByDataId(CUP);
        assertNotNull(data, "the scottish-cup competition");
        assertEquals(Competition.COMPETITION_CUP, data.getCompetitionType());
        assertEquals("scotland", NationalCups.countryOf(data));
        assertTrue(NationalCups.ownCalendar(data), "on Scotland's calendar");
        assertFalse(NationalCups.ownCalendar(db.getCompetitionByDataId("fa-cup")), "the FA Cup stays England's");

        CupFormat f90 = db.getGameData().cupFormat(CUP, "1890-91");
        assertNotNull(f90, "the 1890-91 edition's format");
        assertEquals(0, f90.qualifyingRounds());
        assertEquals(32, f90.properClubs());
        assertEquals(0, f90.exemptCount());
        CupFormat f91 = db.getGameData().cupFormat(CUP, "1891-92");
        assertEquals(4, f91.qualifyingRounds(), "four preliminary rounds in 1891-92 (sourced)");
        assertEquals(32, f91.properClubs());

        SeasonCalendar c = NationalCups.calendar(data, 1890);
        assertEquals(LocalDate.of(1890, 8, 2), c.cupOpens());
        assertEquals(LocalDate.of(1890, 10, 20), c.cupFirstDraw());
        assertEquals(LocalDate.of(1891, 2, 7), c.cupFinal(), "the real 1891 final day");
        List<LocalDate> rounds = new ArrayList<>();
        c.cupRoundDates(5).forEach(d -> rounds.add(d.toLocalDate()));
        assertEquals(List.of(LocalDate.of(1890, 11, 15), LocalDate.of(1890, 12, 6), LocalDate.of(1890, 12, 27),
                LocalDate.of(1891, 1, 17), LocalDate.of(1891, 2, 7)), rounds);
        assertEquals(LocalDate.of(1892, 3, 12), NationalCups.calendar(data, 1891).cupFinal(), "1891-92's own rules");
        assertEquals(1890, NationalCups.seasonOf(data, LocalDate.of(1891, 5, 31)), "Scotland turns on 1 June");
        // England's FA Cup calendar is the one it was
        assertEquals(LocalDate.of(1891, 3, 21), SeasonCalendar.forSeason(1890).withCup("fa-cup").cupFinal());
        assertEquals(SeasonCalendar.forCupDate(LocalDate.of(1890, 10, 20)).withCup("fa-cup").cupFirstDraw(),
                NationalCups.calendarOf(db.getCompetitionByDataId("fa-cup"), LocalDate.of(1890, 10, 20))
                        .cupFirstDraw());
    }

    @Test
    void theCupJoinsWithScotlandsClubsEntersScotsOnlyAndLeavesTheFaCupEntryAsItWas() {
        PlayerBot bot = newGame();
        SaveGame g = bot.game();
        assertNull(cup(g, CUP), "no Scottish Cup in an 1888 world (no Scottish club in it)");
        assertTrue(NationalCups.join(g, DatabaseLoader.getInstance()).isEmpty());
        Competition fa = cup(g, "fa-cup");
        assertNotNull(fa);

        found(bot);
        Competition sc = cup(g, CUP);
        assertNotNull(sc, "joined with Scotland's clubs on 30 April 1890");
        assertTrue(sc.getEditions().isEmpty(), "the real editions stay reference (D17)");

        CupFormat format = DatabaseLoader.getInstance().getGameData().cupFormat(CUP, "1890-91");
        CupEntry.Entry entry = CupEntry.next(g, sc, null, List.of(), 0, format);
        assertEquals(30, entry.entrants().size(), "the 11 League founders and the 19 clubs outside it");
        for (Long id : entry.entrants()) {
            assertTrue(scot(g.getClubById(id)), "a Scot: " + g.getClubById(id).getName());
        }
        assertTrue(entry.exempt().isEmpty());
        assertEquals(0, entry.qualifyingRounds());

        CupEntry.Entry faAfter = CupEntry.next(g, fa, null, List.of(), 4, null);
        List<Club> all = new ArrayList<>(g.getAllClubs());
        g.getAllClubs().removeIf(ScottishCupTests::scot);
        CupEntry.Entry faWithoutScots = CupEntry.next(g, fa, null, List.of(), 4, null);
        g.getAllClubs().clear();
        g.getAllClubs().addAll(all);
        assertEquals(faWithoutScots, faAfter, "the FA Cup's entry is bit-identical with or without the Scots");
        for (Long id : faAfter.entrants()) {
            assertFalse(scot(g.getClubById(id)), "no Scot in the FA Cup");
        }
        assertEquals(faAfter, CupEntry.next(g, null, null, List.of(), 4, null), "the cup-less rule is the FA Cup's");

        Club forest = g.getCurrentClub();
        assertEquals(CupEntry.Reason.NOT_MEMBER, CupEntry.reasonFor(sc, null, forest));
        assertTrue(com.rndmodgames.futtoboru.tables.competitions.CupDetailScreenTable.whyNotEntered(sc, null, forest)
                .contains("Scotland"));
        Club rangers = g.getAllClubs().stream().filter(c -> "rangers".equals(c.getDataId())).findFirst()
                .orElseThrow();
        assertTrue(NationalCups.member(sc, rangers));
        // FIX-CUP-MEMBER (D31, re-pinned): a Scot whose own cup is in the game is no FA member (was: open to all)
        assertFalse(NationalCups.member(g, fa, rangers), "a Scot enters the Scottish Cup, never the FA Cup");
    }

    @Test
    void theNineteenNinetyOneCupOpensInAugustAndIsDrawnInOctoberOnScotlandsCalendar() {
        PlayerBot bot = newGame();
        SaveGame g = bot.game();
        found(bot);
        Competition sc = cup(g, CUP);
        com.rndmodgames.futtoboru.engine.AuthorityManager am = bot.app.getGameEngine().getAuthorityManager();

        g.setGameDate(LocalDateTime.of(1890, 5, 15, 9, 0));
        am.checkCompetitionsSchedule();
        assertTrue(sc.getEditions().isEmpty(), "no 1889-90 edition after its season");
        g.setGameDate(LocalDateTime.of(1890, 8, 2, 9, 0));
        am.checkCompetitionsSchedule();
        assertEquals(1, sc.getEditions().size(), "the 1890-91 edition opens with the cup");
        CompetitionEdition e = sc.getEditions().get(0);
        assertEquals("Scottish Cup 1890-91", e.getName());
        assertEquals(30, e.getParticipantClubsIds().size());
        assertTrue(e.getParticipantClubsIds().stream().allMatch(id -> scot(g.getClubById(id))));
        assertTrue(hasLetter(bot, "CUP_OPENS_ABROAD"), "the secretary in England hears why Forest is not in it");

        g.setGameDate(LocalDateTime.of(1890, 10, 19, 9, 0));
        am.checkCompetitionsSchedule();
        assertTrue(ties(g, e).isEmpty(), "not drawn before its first draw day");
        g.setGameDate(LocalDateTime.of(1890, 10, 20, 9, 0));
        am.checkCompetitionsSchedule();
        List<Match> round1 = new ArrayList<>();
        for (Match m : ties(g, e)) {
            if (m.getRound() != null && m.getRound() == 1) {
                round1.add(m);
            }
        }
        assertFalse(round1.isEmpty(), "the first round is drawn");
        for (Match m : round1) {
            assertEquals(LocalDate.of(1890, 11, 15), m.getMatchDateTime().toLocalDate());
            assertTrue(scot(g.getClubById(m.getHomeClubId())) && scot(g.getClubById(m.getAwayClubId())));
        }
        assertTrue(hasLetter(bot, "CUP_ROUND_DRAWN"), "one letter for the round");
        assertFalse(hasLetter(bot, "CUP_DRAW_RESULT"), "no letter per Scottish tie");
    }

    @Test
    void noScottishCupIsStagedInTheWarSeasonsAndItResumesAfter() {
        PlayerBot bot = newGame();
        SaveGame g = bot.game();
        found(bot);
        Competition sc = cup(g, CUP);
        Competition fa = cup(g, "fa-cup");
        for (int y = 1913; y <= 1919; y++) {
            boolean war = y >= 1914 && y <= 1918;
            assertEquals(war, NationalCups.suspended(sc, y), "scottish cup suspended in " + y);
            assertFalse(NationalCups.suspended(fa, y), "the FA Cup is not suspended by data in " + y);
        }
        com.rndmodgames.futtoboru.engine.AuthorityManager am = bot.app.getGameEngine().getAuthorityManager();
        for (int y = 1914; y <= 1918; y++) {
            g.setGameDate(LocalDateTime.of(y, 8, 2, 9, 0));
            am.checkCompetitionsSchedule();
            assertTrue(sc.getEditions().isEmpty(), "no Scottish Cup edition in " + y);
            assertFalse(hasLetter(bot, "CUP_OPENS_ABROAD"), "no entry letter in " + y);
        }
        g.setGameDate(LocalDateTime.of(1919, 8, 2, 9, 0));
        am.checkCompetitionsSchedule();
        assertEquals(1, sc.getEditions().size(), "the cup resumes in 1919-20");
        assertEquals("Scottish Cup 1919-20", sc.getEditions().get(0).getName());
    }

    @Test
    void aSaveKeepsTheCupAndAnOlderSaveGetsItOnItsNextDay() {
        PlayerBot bot = newGame();
        SaveGame g = bot.game();
        found(bot);
        com.rndmodgames.futtoboru.system.generators.LanguageGenerator.fillMissing(g.getAllPersons(),
                DatabaseLoader.getInstance().getLanguageData(), DatabaseLoader.getInstance().getGameData(),
                DatabaseLoader.getRandom());
        String text = SaveCodec.encode(g, "SCO-CUP", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        assertNotNull(cup(loaded.getGame(), CUP), "the cup round-trips");

        // a save made after the founding by a build without the Scottish Cup
        g.getAllCups().removeIf(c -> CUP.equals(c.getDataId()));
        LoadResult old = SaveCodec.decode(SaveCodec.encode(g, "SCO-CUP", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertTrue(old.isLoaded(), old.toString());
        SaveGame o = old.getGame();
        assertNull(cup(o, CUP));
        LeagueFoundingDay.daily(new LeagueFoundingDay.Context(o, DatabaseLoader.getInstance(), bot.app.random(), null),
                LocalDateTime.of(1890, 5, 1, 0, 0));
        assertNotNull(cup(o, CUP), "an older save gets the cup on its next day");
        assertEquals(1, o.getAllCups().stream().filter(c -> CUP.equals(c.getDataId())).count(), "once");
        assertFalse(LanguageModLoader.getValue("cup_why_not_member").isEmpty());
    }

    private static boolean hasLetter(PlayerBot bot, String type) {
        List<Message> all = new ArrayList<>(bot.game().getAllMessages());
        all.addAll(bot.game().getScheduledMessages());
        return all.stream().anyMatch(m -> type.equals(m.getMessageType()));
    }

    private static List<Match> ties(SaveGame g, CompetitionEdition e) {
        List<Match> out = new ArrayList<>();
        for (Club c : g.getAllClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (m != null && e.getId().equals(m.getCompetitionEditionId()) && !out.contains(m)) {
                    out.add(m);
                }
            }
        }
        return out;
    }
}
