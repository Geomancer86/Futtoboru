package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * H-14d (D80): a tournament is data. A fictional one, defined only here (its fixtures, its dated name and its call-up
 * rules), plays and calls men up beside the shipped 1966 World Cup, which shows its period name.
 */
@Tag("slow") // D111: 11 s, over the 2 s of a per-merge test
class TournamentDataTests extends BaseTest {

    private static final String ID = "test-cup-2001";
    private static final String[] A = { "england", "france", "mexico", "uruguay" };
    private static final String[] B = { "west-germany", "argentina", "spain", "switzerland" };

    private static String fixture(String id, String stage, String group, String date, String home, String away,
            String homeSlot, String awaySlot) {
        return "{\"id\": \"" + id + "\", \"competition\": \"" + ID + "\", \"stage\": \"" + stage + "\""
                + (group == null ? "" : ", \"group\": \"" + group + "\"") + ", \"date\": \"" + date + "\""
                + (home == null ? "" : ", \"home\": \"" + home + "\", \"away\": \"" + away + "\"")
                + (homeSlot == null ? "" : ", \"homeSlot\": \"" + homeSlot + "\", \"awaySlot\": \"" + awaySlot + "\"")
                + ", \"venue\": \"Test Park\", \"confidence\": \"placeholder\", \"sources\": [\"https://example.org/test-cup\"]}";
    }

    private static String fixtures() {
        List<String> out = new ArrayList<>();
        String[][] groups = { A, B };
        String[] names = { "a", "b" };
        int day = 1;
        for (int g = 0; g < 2; g++) {
            String[] s = groups[g];
            for (int i = 0; i < 4; i++) {
                for (int j = i + 1; j < 4; j++) {
                    out.add(fixture("tc-" + names[g] + "-" + s[i] + "-v-" + s[j], "group", names[g].toUpperCase(),
                            String.format("2001-06-%02d", day++ % 9 + 1), s[i], s[j], null, null));
                }
            }
        }
        out.add(fixture("tc-sf1", "semi-final", null, "2001-06-20", null, null, "1:A", "2:B"));
        out.add(fixture("tc-sf2", "semi-final", null, "2001-06-21", null, null, "1:B", "2:A"));
        out.add(fixture("tc-final", "final", null, "2001-06-25", null, null, "W:sf1", "W:sf2"));
        return "[" + String.join(",", out) + "]";
    }

    private static final String COMPETITION = "{\"id\": \"" + ID + "\", \"name\": \"Modern Cup 2001\","
            + " \"nameHistory\": [{\"from\": \"2000\", \"until\": \"2005\", \"name\": \"Test Challenge Cup 2001\","
            + " \"sources\": [\"https://example.org/test-cup\"]}],"
            + " \"kind\": \"tournament\", \"from\": 2001, \"until\": 2001, \"sides\": 8, \"groups\": 2,"
            + " \"noticeDays\": 3, \"squad\": 3, \"players\": 2, \"quota\": [1, 1, 1, 0], \"gain\": [9, 7, 5, 3, 1],"
            + " \"confidence\": \"placeholder\", \"sources\": [\"https://example.org/test-cup\"]}";

    /** The shipped pack plus the fictional tournament: a fixtures file and a competition record, nothing else. */
    private static GameData withTestCup() {
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        return GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                if (path.equals("core/internationals/tournament_test_cup.json")) {
                    return fixtures();
                }
                String text = base.read(path);
                if (path.equals("core/pack.json")) {
                    return text.replace("\"internationals/competitions.json\",",
                            "\"internationals/competitions.json\", \"internationals/tournament_test_cup.json\",");
                }
                if (path.equals("core/internationals/competitions.json")) {
                    return text.replaceFirst("\\]\\s*$", "," + COMPETITION + "]");
                }
                return text;
            }

            @Override
            public List<String> listJson(String folder) {
                return base.listJson(folder);
            }

            @Override
            public List<String> listFolders() {
                return base.listFolders();
            }
        });
    }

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

    private static Player man(long id, String country, Position pos, float level) {
        Person person = new Person();
        person.setId(id);
        person.setName("P" + id);
        person.setLastname("Man" + id);
        Country c = new Country();
        c.setDataId(country);
        c.setCommonName(country);
        person.setCountry(c);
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

    @Test
    void aFictionalTournamentPlaysFromDataAlone() {
        GameData data = withTestCup();
        List<Tournament.Result> all = Tournament.playAll(data, 5L);
        List<String> got = all.stream().map(Tournament.Result::competition).toList();
        assertTrue(got.containsAll(List.of("british-home-championship", "world-cup-1966", ID)),
                "the shipped Home Championship and 1966 cup and the test cup, each by its own competition id (NAT-11 adds generated editions)");
        Tournament.Result cup = Tournament.play(data, ID, 5L);
        assertNotNull(cup);
        assertEquals(ID, cup.competition());
        assertEquals(2, cup.tables().size());
        assertEquals(12, cup.stage("group").size());
        assertEquals(1, cup.stage("final").size());
        assertEquals(8, cup.sides().size());
        assertTrue(cup.sides().contains(cup.winner()));
        assertEquals(LocalDate.of(2001, 6, 1), cup.opens());
        assertEquals(cup.winner(), Tournament.play(data, ID, 5L).winner(), "seeded: the same career, the same winner");
        assertFalse(cup.rules().finalReplay(), "no replay unless the record says so");
        Tournament.Result first = all.stream().filter(x -> !x.roundRobin()).findFirst().orElseThrow();
        assertTrue(first.sides().contains("north-korea"), "the 1966 cup is untouched by the test cup's fixtures");
        assertEquals(24, first.stage("group").size());
    }

    @Test
    void thePeriodNameShowsByDate() {
        GameData data = withTestCup();
        Tournament.Result cup = Tournament.play(data, ID, 5L);
        assertEquals("Test Challenge Cup 2001", cup.name(LocalDate.of(2001, 6, 1)));
        assertEquals("Modern Cup 2001", cup.name(LocalDate.of(2010, 1, 1)), "no dated name covers it: the record's name");
        Tournament.Result wc = Tournament.play(data, "world-cup-1966", 5L);
        assertEquals("World Championship for the Jules Rimet Cup 1966", wc.name(LocalDate.of(1966, 7, 11)),
                "1966 shows the period name, not today's FIFA World Cup");
        assertEquals("FIFA World Cup 1966", wc.name(LocalDate.of(1990, 1, 1)));
        assertTrue(wc.rules().finalReplay());
        assertEquals(22, wc.rules().squad());
    }

    @Test
    void theFictionalTournamentCallsMenUpByItsOwnRules() {
        Tournament.Result cup = Tournament.play(withTestCup(), ID, 5L);
        Player star = man(101, "england", Position.CENTRE_FORWARD, 18f);
        Player keeper = man(102, "england", Position.GOALKEEPER, 12f);
        Player half = man(103, "england", Position.HALF_BACK, 10f);
        Player spare = man(104, "england", Position.CENTRE_FORWARD, 3f);
        Club mine = new Club("Mine");
        mine.setId(1L);
        mine.getPlayers().addAll(List.of(star, keeper, half, spare));
        SaveGame game = new SaveGame();
        Person owner = new Person();
        owner.setId(1L);
        owner.setCurrentClubId(1L);
        game.setOwner(owner);
        game.setAllClubs(List.of(mine));
        Letters letters = new Letters();

        LocalDate notice = cup.opens().minusDays(cup.rules().noticeDays());
        TournamentCallUps.daily(game, notice.minusDays(1).atStartOfDay(), letters, cup, id -> id);
        assertNull(star.getWorldCupSide(), "before the notice nobody is named");
        TournamentCallUps.daily(game, notice.atStartOfDay(), letters, cup, id -> id);
        assertEquals("england", star.getWorldCupSide());
        assertEquals("england", keeper.getWorldCupSide());
        assertEquals("england", half.getWorldCupSide());
        assertNull(spare.getWorldCupSide(), "a squad of three: the quota and the squad size are the record's");
        assertTrue(star.isWorldCupPlayed());
        assertTrue(keeper.isWorldCupPlayed());
        assertFalse(half.isWorldCupPlayed(), "two men play, the third sits");
        assertEquals(1, letters.got.size());

        TournamentCallUps.daily(game, cup.opens().atStartOfDay(), letters, cup, id -> id);
        assertFalse(Availability.of(star, cup.opens().atStartOfDay()).isAvailable(), "away from the first day");

        int before = star.getPerson().getReputation();
        LocalDate out = TournamentCallUps.exit(cup, "england");
        TournamentCallUps.daily(game, out.plusDays(1).atStartOfDay(), letters, cup, id -> id);
        assertNull(star.getWorldCupSide());
        assertTrue(star.getPerson().getReputation() > before, "back with a name");
    }
}
