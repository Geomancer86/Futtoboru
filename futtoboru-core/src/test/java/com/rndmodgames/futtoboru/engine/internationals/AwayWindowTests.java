package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * NAT-05 AWAY-WINDOW (NATIONAL_SIDES 3, D88): a called-up man is away from his window's assemble day to its release
 * day (a {@code windows.json} row of his country's body), back after; a league whose selection row stops for an
 * international keeps those days free; a country with no stopping row schedules exactly as before.
 */
@Tag("slow") // D111: 13 s, over the 2 s of a per-merge test
class AwayWindowTests extends BaseTest {

    private static final LocalDate OVAL = LocalDate.of(1889, 4, 13);
    private static final CallUps.Fixture ENG_SCO = new CallUps.Fixture("hc-1889-04-13-england-v-scotland", OVAL,
            "england", "scotland", "Kennington Oval, London", "British Home Championship 1888-89");
    private static final Function<String, String> NAMES = id -> id;

    private static final GameData.Source BASE = new GameData.ClasspathSource("gamedata");
    private static final String SRC = "\"confidence\": \"placeholder\", \"sources\": []";

    /** Scotland's body: away two days before an April international and one day after. */
    private static final String WINDOWS = "[{\"id\": \"win-sfa-april\", \"body\": \"scottish-fa\","
            + " \"from\": \"1888-09-01\", \"kind\": \"friendly\", \"months\": [4], \"assembleDays\": 2,"
            + " \"releaseDays\": 1, " + SRC + "}]";

    /** Scotland's league stops for its side's internationals; England's plays on. */
    private static final String SELECTION = "[{\"id\": \"sel-sco\", \"country\": \"scotland\", \"from\": \"1888-09-01\","
            + " \"mode\": \"committee\", \"clubMustRelease\": false, \"leagueStops\": true, \"picksAbroad\": true, "
            + SRC + "}, {\"id\": \"sel-eng\", \"country\": \"england\", \"from\": \"1888-09-01\", \"mode\": \"committee\","
            + " \"clubMustRelease\": false, \"leagueStops\": false, \"picksAbroad\": true, " + SRC + "}]";

    private static GameData sample() {
        Map<String, String> files = new HashMap<>();
        files.put("core/internationals/windows.json", WINDOWS);
        files.put("core/internationals/selection.json", SELECTION);
        files.put("core/pack.json", BASE.read("core/pack.json").replace("\"internationals/sides.json\",",
                "\"internationals/sides.json\", \"internationals/windows.json\","));
        GameData data = GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                return files.containsKey(path) ? files.get(path) : BASE.read(path);
            }

            @Override
            public List<String> listJson(String folder) {
                return BASE.listJson(folder);
            }

            @Override
            public List<String> listFolders() {
                return BASE.listFolders();
            }
        });
        assertTrue(data.getReport().getErrors().isEmpty(), data.getReport().getErrors().toString());
        return data;
    }

    private static Player scot(long id) {
        Country c = new Country();
        c.setDataId("scotland");
        c.setCommonName("Scotland");
        Person person = new Person();
        person.setId(id);
        person.setName("P" + id);
        person.setLastname("Ross");
        person.setCountry(c);
        Player p = new Player();
        p.setId(id);
        p.setPerson(person);
        p.setPosition(Position.HALF_BACK);
        Float r = 15f;
        p.setShotStopping(r); p.setAreaControl(r); p.setHandToHand(r); p.setRushingOut(r); p.setPunching(r);
        p.setAreaPositioning(r); p.setConcentration(r); p.setCourage(r); p.setAcceleration(r); p.setSpeed(r);
        p.setStamina(r); p.setStrength(r); p.setPassing(r); p.setKicking(r); p.setDribbling(r); p.setTackling(r);
        p.setHeading(r); p.setPositioning(r); p.setTeamwork(r); p.setDetermination(r); p.setMarking(r);
        p.setEndurance(r);
        return p;
    }

    @Test
    void theWindowRowNamesTheAwayDaysAndAnUnwindowedSideKeepsTheMatchDay() {
        AwayWindows w = AwayWindows.of(sample());
        assertEquals(new AwayWindows.Span(OVAL.minusDays(2), OVAL.plusDays(1)), w.span(ENG_SCO, "scotland"));
        assertEquals(new AwayWindows.Span(OVAL, OVAL), w.span(ENG_SCO, "england"),
                "no window row: the placeholder default, the match day alone");
    }

    @Test
    void aCalledUpManIsAwayExactlyForTheWindowDaysThenBack() {
        AwayWindows w = AwayWindows.of(sample());
        Club club = new Club("Club 1");
        club.setId(1L);
        Player ross = scot(150);
        club.getPlayers().add(ross);
        SaveGame game = new SaveGame();
        Person owner = new Person();
        owner.setId(1L);
        owner.setCurrentClubId(1L);
        game.setOwner(owner);
        List<Club> clubs = new ArrayList<>();
        clubs.add(club);
        game.setAllClubs(clubs);
        int before = ross.getPerson().getReputation();

        LocalDate assemble = OVAL.minusDays(2);
        LocalDate release = OVAL.plusDays(1);
        for (LocalDate d = assemble.minusDays(CallUps.NOTICE_DAYS); !d.isAfter(release.plusDays(1)); d = d.plusDays(1)) {
            LocalDateTime t = d.atStartOfDay();
            game.setGameDate(t);
            CallUps.daily(game, t, null, List.of(ENG_SCO), NAMES, w);
            boolean away = !d.isBefore(assemble) && !d.isAfter(release);
            assertEquals(!away, Availability.isAvailable(ross), "team sheet availability on " + d);
            assertEquals(!away, Availability.isAvailable(ross, t), "dated availability (AI selector) on " + d);
            assertEquals(away ? Availability.Reason.CALLED_UP : Availability.Reason.AVAILABLE,
                    TeamSheets.reasonOut(ross), "reason on " + d);
        }
        assertNull(ross.getCallUpDate(), "the call-up is cleared the day after the release day");
        assertEquals(before + CallUps.REPUTATION_GAIN, ross.getPerson().getReputation(), "one gain per cap");
    }

    @Test
    void aStoppingLeagueKeepsTheAwayDaysFreeAndANonStoppingOneDoesNot() {
        AwayWindows w = AwayWindows.of(sample());
        Set<LocalDate> scotland = w.leagueStops("scotland");
        for (LocalDate d = OVAL.minusDays(2); !d.isAfter(OVAL.plusDays(1)); d = d.plusDays(1)) {
            assertTrue(scotland.contains(d), "Scotland's league stops on " + d);
        }
        assertFalse(scotland.contains(OVAL.minusDays(3)));
        // Wales v Scotland two days later (15 April 1889) is away 13 to 16 April: the stop runs on to the 16th
        assertTrue(scotland.contains(OVAL.plusDays(3)));
        assertFalse(scotland.contains(OVAL.plusDays(4)));
        assertTrue(w.leagueStops("england").isEmpty(), "England's row plays on: no stop day");
    }

    @Test
    void theSchedulerPutsNoLeagueFixtureOnAStopDayAndANonStoppingSeasonIsUnchanged() {
        AwayWindows w = AwayWindows.of(sample());
        LocalDateTime oval = OVAL.atTime(SeasonCalendar.KICK_OFF);
        try {
            AwayWindows.override(AwayWindows.NONE);
            List<LocalDateTime> scoBefore = SeasonCalendar.forSeason(1888, "scotland").leagueMatchDays(40, null);
            List<LocalDateTime> engBefore = SeasonCalendar.forSeason(1888, "england").leagueMatchDays(22, null);
            assertTrue(scoBefore.contains(oval), "without stops the day is a league day: " + scoBefore);

            AwayWindows.override(w);
            List<LocalDateTime> scoAfter = SeasonCalendar.forSeason(1888, "scotland").leagueMatchDays(40, null);
            List<LocalDateTime> engAfter = SeasonCalendar.forSeason(1888, "england").leagueMatchDays(22, null);
            for (LocalDateTime d : scoAfter) {
                assertFalse(w.leagueStops("scotland").contains(d.toLocalDate()), "a league fixture on stop day " + d);
            }
            assertEquals(40, scoAfter.size());
            assertEquals(engBefore, engAfter, "a league with no stopping row schedules exactly as before");
        } finally {
            AwayWindows.override(null);
        }
    }
}
