package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CONT-15: the continental letters to the player's club (entry with its why line, draw with the opponent's card,
 * the report line, the foreign press line after an away leg), each once on its trigger; no letter for AI clubs; the
 * news-only competitions as dated press events every career gets.
 */
public class ContinentalPressTests {

    private ContinentalCompetitions data;

    @BeforeEach
    void setUp() throws Exception {
        data = ContinentalCupsTests.fullData();
        Qualification.testRules(ContinentalCupsTests.resource("/gamedata/core/qualification.json"));
        ContinentalCups.testData = data;
    }

    @AfterEach
    void clear() {
        Qualification.testRules(null);
        ContinentalCups.testData = null;
    }

    static SaveGame game(String playerClub) {
        SaveGame game = ContinentalCupsTests.world(new SaveGame(), ContinentalCupsTests.OPENS);
        if (playerClub != null) {
            Person owner = new Person();
            owner.setCurrentClubId(ContinentalCupsTests.id(game, playerClub));
            game.setOwner(owner);
        }
        return game;
    }

    static List<Message> letters(SaveGame game, String type) {
        return game.getAllMessages().stream().filter(m -> type.equals(m.getMessageType())).collect(Collectors.toList());
    }

    @Test
    void theEntryLetterSaysWhyAndComesOnce() {
        SaveGame game = game("liverpool");
        ContinentalCups.daily(game, ContinentalCupsTests.OPENS, RandomSource.seeded(3), data, null);
        List<Message> entry = letters(game, ContinentalPress.MSG_ENTRY);
        assertEquals(1, entry.size(), "Liverpool enter the Cup Winners' Cup only");
        assertTrue(entry.get(0).getTitle().contains("Cup Winners"), entry.get(0).getTitle());
        String why = ContinentalPress.whyOf(entry.get(0));
        assertEquals(LanguageModLoader.format("cont15_why_cup_winners", "fa-cup"), why, "the cup-winner edge");
        assertTrue(entry.get(0).getPlainTextMessage().contains(why));
        assertNotNull(ContinentalPress.editionOf(game, entry.get(0)));

        ContinentalCups.daily(game, ContinentalCupsTests.OPENS.plusDays(1), RandomSource.seeded(3), data, null);
        assertEquals(1, letters(game, ContinentalPress.MSG_ENTRY).size(), "once");
        assertEquals(1, letters(game, ContinentalPress.MSG_DRAW).size(), "one draw letter for round one");
    }

    @Test
    void theChampionsWhyLine() {
        SaveGame game = game("newton-heath");
        ContinentalCups.daily(game, ContinentalCupsTests.OPENS, RandomSource.seeded(3), data, null);
        Message entry = letters(game, ContinentalPress.MSG_ENTRY).get(0);
        assertEquals(LanguageModLoader.format("cont15_why_champions", "football-league"), ContinentalPress.whyOf(entry));
    }

    @Test
    void aiClubsGetNoLettersButTheNewsOnlyLinesAreThere() {
        SaveGame game = game(null);
        ContinentalCups.daily(game, ContinentalCupsTests.OPENS, RandomSource.seeded(3), data, null);
        assertNotNull(ContinentalCups.edition(game, "european-cup", "1965-66"), "the cups are played all the same");
        assertTrue(game.getAllMessages().isEmpty(), "no inbox for AI clubs");

        EraProfile era = EraProfile.loadDefault();
        List<String> ids = era.announcedBetween(LocalDate.of(1965, 11, 30), LocalDate.of(1966, 12, 31)).stream()
                .map(EraProfile.Event::id).collect(Collectors.toList());
        assertTrue(ids.contains("press-1965-1201-concacaf-champions-cup-1965-void"), ids.toString());
        assertTrue(ids.contains("press-1966-1225-african-champions-cup-1966-final"), ids.toString());
        for (String id : List.of("press-1965-1201-concacaf-champions-cup-1965-void",
                "press-1966-1225-african-champions-cup-1966-final")) {
            String body = LanguageModLoader.getValue("era." + id + ".body");
            assertFalse(body.startsWith("era."), id);
        }
    }

    @Test
    void theDrawLetterKeepsTheStrengthAndLastSeasonOnTheirOwnLines() {
        SaveGame game = foreignTie();
        Message draw = letters(game, ContinentalPress.MSG_DRAW).get(0);
        ContinentalPress.Opponent o = ContinentalPress.opponent(game, ContinentalPress.tieOf(game, draw),
                data.get("european-cup"));
        String body = draw.getPlainTextMessage();
        assertTrue(body.contains(LanguageModLoader.format("cont15_card_strength_line", o.word(),
                com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.text(o.stars()))), body);
        assertTrue(body.contains("\nLast season: "), body);
        assertFalse(body.matches("(?s).*stars\\s+not known here.*"), body);
    }

    @Test
    void theDrawLetterCarriesTheOpponentsCard() {
        SaveGame game = foreignTie();
        Message draw = letters(game, ContinentalPress.MSG_DRAW).get(0);
        Match first = ContinentalPress.tieOf(game, draw);
        assertNotNull(first, "the letter points at its tie");
        ContinentalCompetitions.Competition ec = data.get("european-cup");
        ContinentalPress.Opponent o = ContinentalPress.opponent(game, first, ec);
        assertFalse(o.club().getName().equals("Manchester United"));
        assertTrue(o.stars().seen() && o.stars().lo() >= 2 && o.stars().hi() <= 10, o.stars().toString());
        assertEquals(com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.around(o.rating(),
                ContinentalPress.STRENGTH_CUTS, ContinentalPress.SPREAD_FOREIGN), o.stars(),
                "a side nobody here has watched: the foreign observer's doubt (D46)");
        assertFalse(o.country().isEmpty());
        assertFalse(o.honours().isEmpty());
        assertTrue(draw.getPlainTextMessage().contains(o.club().getName()));
        assertTrue(draw.getPlainTextMessage().contains(o.word()));
    }

    @Test
    void theReportLineAndTheForeignPressLineAfterTheAwayLeg() {
        SaveGame game = foreignTie();
        Club me = game.getCurrentClub();
        Match first = ContinentalPress.tieOf(game, letters(game, ContinentalPress.MSG_DRAW).get(0));
        CompetitionEdition e = ContinentalCups.edition(game, "european-cup", "1965-66");
        Match second = ContinentalPress.secondLeg(game, e, first);
        assertNotNull(second);
        RandomSource r = RandomSource.seeded(9);
        play(first, me.getId().equals(first.getHomeClubId()) ? 3 : 0, me.getId().equals(first.getHomeClubId()) ? 0 : 3);
        ContinentalCups.afterMatch(game, first, r, data);
        String line1 = ContinentalPress.reportLine(game, first);
        assertTrue(line1.contains(LanguageModLoader.getValue("cont15_leg_first")), line1);
        play(second, 1, 1);
        ContinentalCups.afterMatch(game, second, r, data);
        String line2 = ContinentalPress.reportLine(game, second);
        assertTrue(line2.contains(LanguageModLoader.getValue("cont15_leg_second")), line2);
        assertTrue(line2.contains(LanguageModLoader.format("cont15_report_through", me.getName())), line2);

        Match away = me.getId().equals(first.getAwayClubId()) ? first : second;
        Match home = away == first ? second : first;
        assertNull(ContinentalPress.afterMatch(game, home), "no foreign press after a home leg");
        Message press = ContinentalPress.afterMatch(game, away);
        assertNotNull(press, "the home paper's line after the away leg");
        assertEquals(ContinentalPress.SENDER_PRESS, press.getSender());
        assertNull(ContinentalPress.afterMatch(game, away), "once per match");
        assertEquals(1, letters(game, ContinentalPress.MSG_FOREIGN_PRESS).size());

        Match domestic = new Match();
        domestic.setId(1L);
        assertNull(ContinentalPress.reportLine(game, domestic), "no line on a domestic match");
    }

    /**
     * For the inbox layout test (another package): a 1965-66 career at Manchester United whose European Cup draw
     * letter names a foreign side; the shipped continental data stays the day loop's until {@link #release()}.
     */
    public static SaveGame foreignTieCareer() throws Exception {
        ContinentalPressTests t = new ContinentalPressTests();
        t.setUp();
        return t.foreignTie();
    }

    /** Undoes {@link #foreignTieCareer()}'s hooks. */
    public static void release() {
        Qualification.testRules(null);
        ContinentalCups.testData = null;
    }

    /** The message types of the two letters with a card, for the layout test. */
    public static final List<String> CARD_LETTERS = List.of(ContinentalPress.MSG_ENTRY, ContinentalPress.MSG_DRAW);

    /** A 1965-66 European Cup where Manchester United (the player's) meet a foreign side in round one. */
    private SaveGame foreignTie() {
        for (long seed = 1; seed < 60; seed++) {
            SaveGame game = game("newton-heath");
            ContinentalCups.daily(game, ContinentalCupsTests.OPENS, RandomSource.seeded(seed), data, null);
            List<Message> draws = letters(game, ContinentalPress.MSG_DRAW);
            Match first = draws.isEmpty() ? null : ContinentalPress.tieOf(game, draws.get(0));
            if (first == null) {
                continue;
            }
            Club me = game.getCurrentClub();
            Club other = game.getClubById(me.getId().equals(first.getHomeClubId()) ? first.getAwayClubId()
                    : first.getHomeClubId());
            if (other != null && Leagues.of(game, other) == null) {
                return game;
            }
        }
        throw new AssertionError("no seed draws a foreign side against the player");
    }

    private static void play(Match m, int home, int away) {
        m.setHomeGoals(home);
        m.setAwayGoals(away);
        m.setIsPlayed(true);
    }
}
