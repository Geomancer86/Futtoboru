package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewData;

/**
 * CALL-UP (D44): the Home Championship days from data, the right men called up (nationality, ability, standing, the
 * English amateur's favour) and a weak man not, an AI club's man alike, away on the match day only, the letter with
 * its why line, the team sheet naming why, and the same world giving the same men.
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class CallUpsTests extends BaseTest {

    private static final LocalDate OVAL = LocalDate.of(1889, 4, 13);
    private static final CallUps.Fixture ENG_SCO = new CallUps.Fixture("hc-1889-04-13-england-v-scotland", OVAL,
            "england", "scotland", "Kennington Oval, London", "British Home Championship 1888-89");
    private static final Function<String, String> NAMES = id -> Map.of("england", "England", "scotland", "Scotland",
            "wales", "Wales", "ireland", "Ireland").getOrDefault(id, id);

    private static final Position[] SHAPE = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK,
            Position.HALF_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
            Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING, Position.FULL_BACK, Position.HALF_BACK,
            Position.CENTRE_FORWARD };

    /** Letters the engine delivers, kept in a list (no game needed). */
    private static final class Letters extends MessageManager {
        final List<Message> got = new ArrayList<>();

        Letters() {
            super(null);
        }

        @Override
        public void deliverMessage(Message message) {
            got.add(message);
        }
    }

    private static Country country(String id) {
        Country c = new Country();
        c.setDataId(id);
        c.setCommonName(NAMES.apply(id));
        return c;
    }

    /** A man of {@code country} whose every attribute is {@code level} (ability = (level - 3) / 20). */
    private static Player man(long id, String last, String country, Position pos, float level) {
        Person person = new Person();
        person.setId(id);
        person.setName("P" + id);
        person.setLastname(last);
        person.setCountry(country(country));
        Player p = new Player();
        p.setId(id);
        p.setPerson(person);
        p.setPosition(pos);
        Float r = level;
        p.setShotStopping(r); p.setAreaControl(r); p.setHandToHand(r); p.setRushingOut(r); p.setPunching(r);
        p.setAreaPositioning(r); p.setConcentration(r); p.setCourage(r); p.setAcceleration(r); p.setSpeed(r);
        p.setStamina(r); p.setStrength(r); p.setPassing(r); p.setKicking(r); p.setDribbling(r); p.setTackling(r);
        p.setHeading(r); p.setPositioning(r); p.setTeamwork(r); p.setDetermination(r); p.setMarking(r);
        p.setEndurance(r);
        return p;
    }

    /** A club of fourteen ordinary Englishmen (level 10: never chosen). */
    private static Club club(long id) {
        Club club = new Club("Club " + id);
        club.setId(id);
        for (int i = 0; i < SHAPE.length; i++) {
            club.getPlayers().add(man(id * 100 + i, "Plain" + i, "england", SHAPE[i], 10f));
        }
        return club;
    }

    private static SaveGame game(Club mine, Club... others) {
        SaveGame game = new SaveGame();
        Person owner = new Person();
        owner.setId(1L);
        owner.setCurrentClubId(mine.getId());
        game.setOwner(owner);
        List<Club> clubs = new ArrayList<>();
        clubs.add(mine);
        clubs.addAll(List.of(others));
        game.setAllClubs(clubs);
        game.setGameDate(OVAL.minusDays(CallUps.NOTICE_DAYS).atStartOfDay());
        return game;
    }

    private static List<CallUps.Pick> day(SaveGame game, LocalDate d, MessageManager letters) {
        game.setGameDate(d.atStartOfDay());
        return CallUps.daily(game, d.atStartOfDay(), letters, List.of(ENG_SCO), NAMES);
    }

    @Test
    void theShippedDaysAreTheHomeChampionshipFrom1889To1892() {
        GameData data = GameData.loadDefault();
        assertTrue(data.getReport().getErrors().isEmpty(), data.getReport().getErrors().toString());
        List<CallUps.Fixture> fixtures = CallUps.from(data);
        assertEquals(250, fixtures.size()); // NAT66C-01b: + 68 of the other European groups, less 3 moved there; NAT66C-01b: + 12 of Uruguay's and Chile's groups; NAT66C-01b: + Paraguay v Bolivia twice; NAT66C-01: + the 12 of World Cup qualifying Group 8 (a tournament file); NATREV-02: + 23 of England and Scotland 1965-66; NAT66B-07: + the 6 Home Championship 1965-66 days of the tournament file; NAT-D-ARG (63) + NAT-D-ROI (38) + NAT-D-BR-URU (10 Sudamericano 1967) join the 24 Home Championship days
        assertEquals(LocalDate.of(1889, 2, 23), fixtures.get(0).date(), "England v Wales at Stoke opens 1888-89");
        assertEquals(LocalDate.of(1892, 4, 2), fixtures.get(23).date());
        assertTrue(fixtures.stream().anyMatch(f -> f.date().equals(OVAL) && f.home().equals("england")
                && f.away().equals("scotland") && f.venue().startsWith("Kennington Oval")));
        long englandOn15March1890 = fixtures.stream().filter(f -> f.date().equals(LocalDate.of(1890, 3, 15))
                && (f.home().equals("england") || f.away().equals("england"))).count();
        assertEquals(2, englandOn15March1890, "two England sides on one day (Wrexham and Belfast)");
    }

    @Test
    void theGoodManIsCalledUpAndTheWeakManIsNot() {
        Club mine = club(1);
        Player ross = man(150, "Ross", "scotland", Position.HALF_BACK, 15f);
        Player weak = man(151, "Weak", "scotland", Position.HALF_BACK, 11f);
        Player english = man(152, "Brodie", "england", Position.CENTRE_FORWARD, 15f);
        mine.getPlayers().add(ross);
        mine.getPlayers().add(weak);
        mine.getPlayers().add(english);
        SaveGame game = game(mine);

        List<CallUps.Pick> picks = day(game, OVAL.minusDays(CallUps.NOTICE_DAYS), null);

        assertEquals(2, picks.size(), picks.toString());
        assertEquals(OVAL.atStartOfDay(), ross.getCallUpDate());
        assertEquals(ENG_SCO.id(), ross.getCallUpMatch());
        assertEquals(ENG_SCO.id(), english.getCallUpMatch(), "each side has its selectors");
        assertNull(weak.getCallUpDate(), "a weak Scot stays with his club");
        assertTrue(mine.getPlayers().stream().filter(p -> p.getPerson().getLastname().startsWith("Plain"))
                .allMatch(p -> p.getCallUpDate() == null), "ordinary men are not chosen");
    }

    @Test
    void anAiClubsManIsCalledUpTooButOnlyThePlayersClubGetsALetter() {
        Club mine = club(1);
        Club other = club(2);
        Player mineScot = man(150, "Ross", "scotland", Position.HALF_BACK, 15f);
        Player aiScot = man(250, "Kelly", "scotland", Position.HALF_BACK, 16f);
        mine.getPlayers().add(mineScot);
        other.getPlayers().add(aiScot);
        Letters letters = new Letters();

        day(game(mine, other), OVAL.minusDays(CallUps.NOTICE_DAYS), letters);

        assertEquals(ENG_SCO.id(), aiScot.getCallUpMatch(), "an AI club's man is called up alike (D31)");
        assertEquals(ENG_SCO.id(), mineScot.getCallUpMatch());
        assertEquals(1, letters.got.size(), "only the player's secretary gets a letter");
    }

    @Test
    void heIsAwayOnTheMatchDayOnlyAndGainsStanding() {
        Club mine = club(1);
        Player ross = man(150, "Ross", "scotland", Position.HALF_BACK, 15f);
        mine.getPlayers().add(ross);
        SaveGame game = game(mine);
        int before = ross.getPerson().getReputation();

        for (LocalDate d = OVAL.minusDays(CallUps.NOTICE_DAYS); d.isBefore(OVAL); d = d.plusDays(1)) {
            day(game, d, null);
            assertTrue(Availability.isAvailable(ross), "still with his club on " + d);
            assertEquals(Availability.Reason.AVAILABLE, TeamSheets.reasonOut(ross));
        }
        assertTrue(Availability.isAvailable(ross, OVAL.minusDays(1).atStartOfDay()));
        assertEquals(Availability.Reason.CALLED_UP, Availability.of(ross, OVAL.atStartOfDay()).getReason(),
                "the dated question already knows the day");

        day(game, OVAL, null);
        assertFalse(Availability.isAvailable(ross), "away with Scotland on the day");
        assertEquals(Availability.Reason.CALLED_UP, TeamSheets.reasonOut(ross));
        assertEquals(before + CallUps.REPUTATION_GAIN, ross.getPerson().getReputation());

        day(game, OVAL.plusDays(1), null);
        assertTrue(Availability.isAvailable(ross), "back the day after");
        assertTrue(Availability.isAvailable(ross, OVAL.plusDays(1).atStartOfDay()));
        assertNull(ross.getCallUpDate());
        assertEquals(before + CallUps.REPUTATION_GAIN, ross.getPerson().getReputation(), "one gain per cap");
    }

    @Test
    void theLetterNamesTheMatchTheDayAndWhy() {
        Club mine = club(1);
        mine.getPlayers().add(man(150, "Ross", "scotland", Position.HALF_BACK, 15f));
        Letters letters = new Letters();

        day(game(mine), OVAL.minusDays(CallUps.NOTICE_DAYS), letters);

        assertEquals(1, letters.got.size());
        Message m = letters.got.get(0);
        assertEquals(CallUps.MSG_CALL_UP, m.getMessageType());
        assertTrue(m.getTitle().contains("P150 Ross") && m.getTitle().contains("Scotland"), m.getTitle());
        assertTrue(m.getTitle().contains("1889"), "the day is named: " + m.getTitle());
        assertTrue(m.getPlainTextMessage().contains("British Home Championship 1888-89"), m.getPlainTextMessage());
        assertTrue(m.getPlainTextMessage().endsWith(
                "Ross is wanted for Scotland against England at Kennington Oval, London."), m.getPlainTextMessage());
    }

    @Test
    void theEnglishSelectorsFavourAGentlemanAmateur() {
        Club mine = club(1);
        // ability 0.52: under the bar alone, over it with the amateur's favour
        Player gent = man(150, "Walters", "england", Position.FULL_BACK, 13.4f);
        gent.setGentlemanAmateur(true);
        Player pro = man(151, "Howarth", "england", Position.FULL_BACK, 13.4f);
        Player scotGent = man(152, "Arnott", "scotland", Position.FULL_BACK, 13.4f);
        scotGent.setGentlemanAmateur(true);
        mine.getPlayers().addAll(List.of(gent, pro, scotGent));

        day(game(mine), OVAL.minusDays(CallUps.NOTICE_DAYS), null);

        assertEquals(ENG_SCO.id(), gent.getCallUpMatch());
        assertNull(pro.getCallUpMatch());
        assertNull(scotGent.getCallUpMatch(), "the favour is England's");
    }

    @Test
    void aClubLosesAtMostThreeMenOnADayAndNoManPlaysTwice() {
        Club mine = club(1);
        for (int i = 0; i < 6; i++) {
            mine.getPlayers().add(man(150 + i, "Star" + i, "england", Position.HALF_BACK, 15f + i * 0.1f));
        }
        SaveGame game = game(mine);
        CallUps.Fixture wrexham = new CallUps.Fixture("w", OVAL, "wales", "england", "Racecourse Ground, Wrexham", "c");
        CallUps.Fixture belfast = new CallUps.Fixture("b", OVAL, "ireland", "england", "Solitude, Belfast", "c");

        List<CallUps.Pick> picks = CallUps.daily(game, OVAL.minusDays(2).atStartOfDay(), null,
                List.of(wrexham, belfast), NAMES);

        assertEquals(CallUps.PER_CLUB, picks.size(), picks.toString());
        assertEquals(CallUps.PER_CLUB, picks.stream().map(p -> p.player().getId()).distinct().count());
        assertEquals("Star5", picks.get(0).player().getPerson().getLastname(), "the best man first");
    }

    @Test
    void theTeamSheetNamesWhyHeIsMissing() {
        Club mine = club(1);
        Player ross = man(150, "Ross", "scotland", Position.HALF_BACK, 15f);
        mine.getPlayers().add(3, ross);
        TeamSheet sheet = TeamSheets.standing(mine);
        int slot = -1;
        for (int s = 0; s < 11; s++) {
            if (ross.getId().equals(sheet.getPlayerId(s))) {
                slot = s;
            }
        }
        assertTrue(slot >= 0, "the best half-back is in the eleven");
        SaveGame game = game(mine);
        day(game, OVAL.minusDays(1), null);
        day(game, OVAL, null);

        TeamSheets.Check check = TeamSheets.check(sheet, mine);
        assertEquals(1, check.unavailable().size());
        assertEquals(Availability.Reason.CALLED_UP, check.unavailable().get(0).reason());
        MatchPreviewData.Line line = MatchPreviewData.eleven(sheet, mine).get(slot);
        assertTrue(line.unavailable());
        assertEquals(Availability.Reason.CALLED_UP, line.out());
        assertEquals("availability_called_up", line.out().labelKey());
    }

    @Test
    void theSameWorldGivesTheSameMen() {
        List<Long> first = picks();
        List<Long> second = picks();
        assertEquals(first, second);
        assertFalse(first.isEmpty());
    }

    private static List<Long> picks() {
        Club a = club(1);
        Club b = club(2);
        for (int i = 0; i < 8; i++) {
            a.getPlayers().add(man(150 + i, "Scot" + i, "scotland", Position.HALF_BACK, 14f + (i % 3)));
            b.getPlayers().add(man(250 + i, "Eng" + i, "england", Position.INSIDE_LEFT, 14f + (i % 4)));
        }
        List<Long> out = new ArrayList<>();
        for (CallUps.Pick p : day(game(a, b), OVAL.minusDays(CallUps.NOTICE_DAYS), null)) {
            out.add(p.player().getId());
        }
        return out;
    }
    /** FIX-CALLUP: a letter shows names, never a data id: the 1889 and the 1965-and-later shipped days read as prose */
    @Test
    void everyShippedLetterReadsAsProseWithNoDataId() {
        List<CallUps.Fixture> fixtures = CallUps.from(GameData.loadDefault());
        int checked = 0;
        for (CallUps.Fixture f : fixtures) {
            int year = f.date().getYear();
            if (year != 1889 && year != 1965 && year != 1967) {
                continue;
            }
            for (String side : new String[] { f.home(), f.away() }) {
                Player p = man(1, "Ross", side, Position.HALF_BACK, 15f);
                CallUps.Pick pick = new CallUps.Pick(p, club(1), f, side);
                String text = CallUps.letter(pick, NAMES).getPlainTextMessage();
                assertFalse(text.matches("(?s).*\b[a-z]+(_[a-z0-9]+)+\b.*"), text);
                assertFalse(text.contains("selection selection"), text);
                assertFalse(text.contains("null") || text.contains("{"), text);
                assertTrue(f.competition().isBlank() || text.contains(f.competition()) || !text.contains("for the ."), text);
                checked++;
            }
        }
        assertTrue(checked > 10, "the 1889 and 1965 days are checked: " + checked);
    }
}
