package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * TEST-NAT66C: the paths FIX-NAT66C merged without tests: the named XI plays and a swap letter says who and why
 * (NationalPool.withNamed, NationalMatchDay.swapLetter), withdrawals through CallUps.daily (NationalWithdrawals),
 * the desk's next window, and generated men with full names.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class TestNat66CTests extends BaseTest {

    private static final LocalDate OVAL = LocalDate.of(1889, 4, 13);
    private static final CallUps.Fixture ENG_SCO = new CallUps.Fixture("hc-1889-04-13-england-v-scotland", OVAL,
            "england", "scotland", "Kennington Oval, London", "British Home Championship 1888-89");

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

    private static void hurt(Player p) {
        p.setInjury(new PlayerInjury(InjuryKind.KNOCK, OVAL.minusDays(3).atStartOfDay(), 30, null));
    }

    /** England: club 1 ten plain men (101..110), club 2 five stars (201..205); the player manages England. */
    private static SaveGame england(boolean withPlain) {
        Club plain = new Club("Plain");
        plain.setId(1L);
        if (withPlain) {
            for (int i = 1; i <= 10; i++) {
                plain.getPlayers().add(man(100 + i, "england", i == 1 ? Position.GOALKEEPER : Position.HALF_BACK, 10f));
            }
        }
        Club stars = new Club("Stars");
        stars.setId(2L);
        for (int i = 1; i <= 5; i++) {
            stars.getPlayers().add(man(200 + i, "england", Position.CENTRE_FORWARD, 16f));
        }
        SaveGame game = new SaveGame();
        Person owner = new Person();
        owner.setId(1L);
        game.setOwner(owner);
        game.setAllClubs(new ArrayList<>(List.of(plain, stars)));
        game.setGameDate(OVAL.minusDays(CallUps.NOTICE_DAYS + 3).atStartOfDay());
        game.setNationalPost(new NationalPost("england", OVAL.minusDays(40)));
        return game;
    }

    private static Player find(SaveGame g, long id) {
        return com.rndmodgames.futtoboru.engine.recruitment.Registrations.findMan(g, id);
    }

    private static List<Long> ids(NationalSelection.Squad s) {
        return s.men().stream().map(c -> c.player().getId()).toList();
    }

    private static NationalSelection.Squad squadOf(SaveGame g, long... ids) {
        List<NationalSelection.Chosen> men = new ArrayList<>();
        for (long id : ids) {
            men.add(new NationalSelection.Chosen(find(g, id), null));
        }
        return new NationalSelection.Squad(men);
    }

    @Test
    void theNamedMenJoinTheSquadUnlessHurtAndOtherSidesAreLeftAlone() {
        SaveGame g = england(true);
        for (long id : new long[] { 108, 107, 109 }) {
            assertTrue(NationalPool.toggleSquad(g, "england", id, 11));
        }
        hurt(find(g, 108));
        NationalSelection.Squad selectors = squadOf(g, 201, 202, 203);
        NationalSelection.Squad plays = NationalPool.withNamed(g, "england", OVAL, selectors);
        assertTrue(ids(plays).containsAll(List.of(201L, 202L, 203L, 107L, 109L)), ids(plays).toString());
        assertFalse(ids(plays).contains(108L), "a hurt named man does not play");
        assertSame(selectors, NationalPool.withNamed(g, "scotland", OVAL, selectors), "another side keeps the selectors' men");
        SaveGame none = england(true);
        assertSame(selectors, NationalPool.withNamed(none, "england", OVAL, selectors), "no named squad: unchanged");
    }

    @Test
    void theSwapLetterNamesWhoIsOutWhyAndWhoTakesHisPlace() {
        SaveGame g = england(true);
        for (long id : new long[] { 108, 107, 109 }) {
            NationalPool.toggleSquad(g, "england", id, 11);
        }
        long[] xi = { 107, 109, 201, 202, 203, 204, 205, 101, 102, 103, 104 };
        NationalMatchDay.Sides asNamed = new NationalMatchDay.Sides(squadOf(g, 108, 107, 109), squadOf(g, 105), null, null);
        assertNull(NationalMatchDay.swapLetter(g, ENG_SCO, asNamed), "the XI is as he named it");

        NationalMatchDay.Sides hurtSide = new NationalMatchDay.Sides(squadOf(g, xi), squadOf(g, 105), null, null);
        hurt(find(g, 108));
        Message m = NationalMatchDay.swapLetter(g, ENG_SCO, hurtSide);
        assertNotNull(m);
        String text = m.getPlainTextMessage();
        assertTrue(text.contains("P108 Man108 does not play (he is hurt)"), text);
        assertTrue(text.contains("P201 Man201 takes his place"), text);

        find(g, 108).setInjury(null);
        String fit = NationalMatchDay.swapLetter(g, ENG_SCO, hurtSide).getPlainTextMessage();
        assertTrue(fit.contains("P108 Man108 does not play (he was not called up)"), fit);
        assertNull(NationalMatchDay.swapLetter(england(true), ENG_SCO, hurtSide), "no named squad: no letter");
    }

    @Test
    void aHurtCalledUpManWithdrawsAndTheNamedMenAreCalledFirst() {
        SaveGame g = england(true);
        NationalPool.toggleSquad(g, "england", 109L, 11);
        Player out = find(g, 201);
        out.setCallUp(OVAL.atStartOfDay(), ENG_SCO.id());
        hurt(out);
        g.setGameDate(OVAL.minusDays(3).atStartOfDay());
        Letters letters = new Letters();
        List<NationalWithdrawals.Withdrawal> w = NationalWithdrawals.daily(g, g.getGameDate(), letters, List.of(ENG_SCO),
                g.getAllClubs(), AwayWindows.NONE, CallUps::countryName);
        assertEquals(1, w.size());
        assertNull(out.getCallUpMatch());
        assertEquals(109L, w.get(0).replacement().getId(), "the named man is called first");
        assertEquals(ENG_SCO.id(), find(g, 109).getCallUpMatch());
        assertEquals(1, letters.got.size());
        String text = letters.got.get(0).getPlainTextMessage();
        assertTrue(text.contains("P201 Man201 has withdrawn") && text.contains("P109 Man109 is called up in his place"), text);
    }

    @Test
    void withNoOneToReplaceHimTheLetterSaysSoAndAnAiSideReplacesSilently() {
        SaveGame g = england(false);
        for (int i = 202; i <= 205; i++) {
            find(g, i).setInjury(null);
            g.getAllClubs().get(1).getPlayers().remove(find(g, i));
        }
        Player out = find(g, 201);
        out.setCallUp(OVAL.atStartOfDay(), ENG_SCO.id());
        hurt(out);
        Letters letters = new Letters();
        List<NationalWithdrawals.Withdrawal> w = NationalWithdrawals.daily(g, OVAL.minusDays(3).atStartOfDay(), letters,
                List.of(ENG_SCO), g.getAllClubs(), AwayWindows.NONE, CallUps::countryName);
        assertEquals(1, w.size());
        assertNull(w.get(0).replacement());
        assertTrue(letters.got.get(0).getPlainTextMessage().contains("No other man could be found"));

        SaveGame ai = england(true);
        Club scots = new Club("Scots");
        scots.setId(3L);
        for (int i = 1; i <= 14; i++) {
            scots.getPlayers().add(man(300 + i, "scotland", i == 1 ? Position.GOALKEEPER : Position.HALF_BACK, 16f));
        }
        ai.getAllClubs().add(scots);
        Player scot = find(ai, 301);
        scot.setCallUp(OVAL.atStartOfDay(), ENG_SCO.id());
        hurt(scot);
        Letters quiet = new Letters();
        List<NationalWithdrawals.Withdrawal> aiOut = NationalWithdrawals.daily(ai, OVAL.minusDays(3).atStartOfDay(), quiet,
                List.of(ENG_SCO), ai.getAllClubs(), AwayWindows.NONE, CallUps::countryName);
        assertEquals(1, aiOut.size());
        assertNotNull(aiOut.get(0).replacement(), "the AI side calls another man");
        assertTrue(quiet.got.isEmpty(), "no letter for a side the player does not manage");
    }

    @Test
    void theDeskNamesTheNextWindowAndTheNameTheMenCardUsesIt() {
        GameData data = windowData();
        SaveGame g = new SaveGame();
        g.setNationalPost(new NationalPost("scotland", OVAL.minusYears(1)));
        try {
            AwayWindows.override(AwayWindows.of(data));
            LocalDate early = LocalDate.of(1889, 3, 20);
            assertEquals(LocalDate.of(1889, 4, 1), NationalDesk.nextWindow(g, early));
            assertEquals(LocalDate.of(1889, 4, 12), NationalDesk.nextWindow(g, LocalDate.of(1889, 4, 5)), "NATARG-15: the notice days count");
            assertNull(NationalDesk.nextWindow(new SaveGame(), early), "no post: no window");

            NationalDesk bare = NationalDesk.of(g, early, List.of());
            assertEquals(LocalDate.of(1889, 4, 1), bare.windowBeforeFixtures(g, early), "no fixture at all");
            assertEquals("No fixture is set yet for the window that opens on " + com.rndmodgames.localization.GameFormat
                    .mediumDate(LocalDate.of(1889, 4, 1)) + ".", NationalDesk.windowLine(LocalDate.of(1889, 4, 1), early));
            assertTrue(NationalDesk.windowLine(early, early).startsWith("A window is open now"));

            NationalDesk later = NationalDesk.of(g, early, List.of(ENG_SCO));
            assertEquals(LocalDate.of(1889, 4, 1), later.windowBeforeFixtures(g, early), "the window opens before the fixture");
            CallUps.Fixture sooner = new CallUps.Fixture("x-1889-03-25", LocalDate.of(1889, 3, 25), "scotland", "wales", "",
                    "friendly");
            assertNull(NationalDesk.of(g, early, List.of(sooner)).windowBeforeFixtures(g, early),
                    "a fixture before the window: the fixture shows, no window line");
        } finally {
            AwayWindows.override(null);
        }
    }

    @Test
    void generatedInternationalMenCarryFullNames() {
        SaveGame g = england(true);
        NationalSelection.Squad made = NationalGenerated.topUp(g, "scotland", LocalDate.of(1965, 5, 25),
                new NationalSelection.Squad(List.of()));
        assertTrue(made.men().size() >= CallUps.SIDE);
        for (NationalSelection.Chosen c : made.men()) {
            Person p = c.player().getPerson();
            assertTrue(p.getName() != null && !p.getName().isBlank(), "no given name: " + p.getLastname());
            assertTrue(p.getLastname() != null && !p.getLastname().isBlank(), "no surname: " + p.getName());
        }
    }

    private static GameData windowData() {
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        String src = "\"confidence\": \"placeholder\", \"sources\": []";
        Map<String, String> files = new HashMap<>();
        files.put("core/internationals/windows.json", "[{\"id\": \"win-sfa-april\", \"body\": \"scottish-fa\","
                + " \"from\": \"1888-09-01\", \"kind\": \"friendly\", \"months\": [4], \"assembleDays\": 2,"
                + " \"releaseDays\": 1, " + src + "}, {\"id\": \"win-wales-april\", \"body\": \"fa-wales\","
                + " \"from\": \"1888-09-01\", \"kind\": \"friendly\", \"months\": [4], \"assembleDays\": 2,"
                + " \"releaseDays\": 1, " + src + "}]");
        files.put("core/pack.json", base.read("core/pack.json").replace("\"internationals/sides.json\",",
                "\"internationals/sides.json\", \"internationals/windows.json\","));
        return GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                return files.containsKey(path) ? files.get(path) : base.read(path);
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
}
