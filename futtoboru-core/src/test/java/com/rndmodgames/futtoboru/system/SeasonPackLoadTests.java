package com.rndmodgames.futtoboru.system;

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
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.CalendarRules;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.SeasonPackFixture;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * LOAD-02 (docs/design/SEASON_PACKS.md §1.5, §4): loading is per start season. With a later season pack in core (a
 * test fixture, {@link SeasonPackFixture}) the 1888-89 database and new career are the same as with the shipped
 * data, the later season gives rules only (its calendar) and none of its start state (squads, editions, League
 * members) reaches play (D17).
 */
class SeasonPackLoadTests extends BaseTest {

    private static final long SEED = 1888L;

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance(); // the next class loads the shipped data again
    }

    @Test
    void theFixturePackReadsCleanAndOnlyItsStartSeasonIsOffered() {
        GameData data = SeasonPackFixture.load();
        assertEquals(List.of(), data.getReport().getErrors(), "the fixture pack is valid data");
        assertNotNull(data.get(GameData.SEASON, SeasonPackFixture.SEASON));
        assertEquals(List.of("1888-89"), data.getStartSeasons());
        assertEquals("1888-89", data.startSeason());
        assertEquals("1888-89", data.squadOf("preston-north-end").season(), "a club's squad is its start-season one");
        GameData shipped = GameData.loadDefault();
        // START-89 (producer 4 Dec, D-2 B for 1889-90): the season-1889-90 pack adds its start season after core's
        assertEquals(List.of("1888-89", "1889-90", "1890-91", "1892-93", "1893-94", "1898-99", "1905-06", "1919-20", "1925-26", "1965-66", "1893", "1891", "1965", "1890", "1967"), shipped.getStartSeasons(),
                "core + the season-1889-90, season-1892-93, season-1893-94, season-1898-99, season-1905-06, season-1919-20, season-1925-26, season-1965-66 (START65-07, listed since START65-UNHIDE), season-1893, season-1891, season-1965, season-1890 and season-1967 (ARG67-08) startSeasons (PACK-92, PACK-98, PACK-05, PACK-19, PACK-25, PACK-AR93, ARG-PLAY-7, ARG-PLAY-8)");
        assertEquals("1888-89", shipped.startSeason(), "the default start season stays 1888-89");
    }

    @Test
    void theDatabaseIsTheSameWithALaterSeasonPack() {
        String shipped = fingerprint(GameData.loadDefault());
        String withPack = fingerprint(SeasonPackFixture.load());
        assertTrue(shipped.length() > 10_000, "the fingerprint covers the squads");
        assertEquals(shipped, withPack, "an 1888-89 database is unchanged by a later season in core");
    }

    @Test
    void aLaterSeasonGivesRulesOnly() {
        DatabaseLoader.load(SeasonPackFixture.load(), RandomSource.seeded(SEED));
        DatabaseLoader db = DatabaseLoader.getInstance();
        assertEquals(1, db.getSeasons().size());
        assertNull(db.getSeasonByDataId(SeasonPackFixture.SEASON), "no start state of 1889-90");
        for (Competition c : db.getCompetitions()) {
            for (CompetitionEdition e : c.getEditions()) {
                assertTrue(e.getDataId().endsWith("1888-89"), "only start-season editions: " + e.getDataId());
                assertTrue(db.isPlayEdition(e));
            }
        }
        CompetitionEdition later = new CompetitionEdition();
        later.setDataId(SeasonPackFixture.LEAGUE_EDITION);
        assertFalse(db.isPlayEdition(later), "a later season's data edition is reference");
        assertTrue(db.isPlayEdition(new CompetitionEdition()), "a generated edition is played");
        // standing before the League forms: the start season's real members, never a later season's
        assertTrue(db.getSeasonLeagueClubs(1889).contains("stoke"));
        assertFalse(db.getSeasonLeagueClubs(1889).contains("sunderland-albion"));
        // the rules of 1889-90 apply: its own calendar
        assertTrue(CalendarRules.declares(1889));
        assertEquals(LocalDate.of(1889, 9, 7), SeasonCalendar.forSeason(1889).leagueOpening());
        assertEquals(LocalDate.of(1888, 9, 8), SeasonCalendar.forSeason(1888).leagueOpening());
    }

    @Test
    void aNewCareerIsTheSameWithALaterSeasonPack() {
        String shipped = newCareer(GameData.loadDefault());
        String withPack = newCareer(SeasonPackFixture.load());
        assertTrue(shipped.contains("preston-north-end") && shipped.contains("stoke"));
        assertFalse(withPack.contains(SeasonPackFixture.LEAGUE_EDITION));
        // PACK-92: the shipped season-1892-93 pack brings the Second Division's competition record (LG-1892a's record,
        // used by SecondDivision.create when the game forms it in 1892); an 1888-89 game lists it without editions
        assertTrue(shipped.contains("\nfootball-league-second:\n"), "the record is listed, with no edition");
        // PACK-AR93: likewise the season-1893 pack's Argentine league record (no edition in an 1888-89 game)
        assertTrue(shipped.contains("\nargentine-primera-division:\n"), "the Argentine record is listed, with no edition");
        // ARG-PLAY-7: and the season-1891 pack's 1891 league record
        assertTrue(shipped.contains("\nargentine-first-league:\n"), "the 1891 record is listed, with no edition");
        // C2-03 moved football-league-second into core (D68), so both games list it now
        assertEquals(shipped.replace("\nargentine-primera-division:\n", "\n")
                .replace("\nargentine-first-league:\n", "\n")
                // PACK-94: the season-1894-95 pack's Southern League and test-match records (no edition in 1888-89)
                .replace("\nsouthern-league:\n", "\n").replace("\nsouthern-league-second:\n", "\n")
                .replace("\nfootball-league-test-matches:\n", "\n")
                // C2-18c: the season-1893 pack's Argentine Primera B/C/D records (from 1965; no edition in 1888-89)
                .replace("\nargentine-primera-b:\n", "\n").replace("\nargentine-primera-c:\n", "\n")
                .replace("\nargentine-primera-d:\n", "\n")
                // ER66-06: the season-1893 pack's two 1967 Primera tournament records (no edition in 1888-89)
                .replace("\nargentine-metropolitano:\n", "\n").replace("\nargentine-nacional:\n", "\n")
                // ARG-RECON: the season-1893 pack's Torneo Regional record (no edition in 1888-89)
                .replace("\nargentine-torneo-regional:\n", "\n")
                // ARG67-08: the season-1893 pack's nine regional first-division records (from 1965; no edition in 1888-89)
                .replace("\nasociacion-rosarina-primera:\n", "\n").replace("\nfederacion-tucumana-primera:\n", "\n")
                .replace("\nliga-cordobesa-primera:\n", "\n").replace("\nliga-del-sur-primera:\n", "\n")
                .replace("\nliga-marplatense-primera:\n", "\n").replace("\nliga-mendocina-primera:\n", "\n")
                .replace("\nliga-saltena-primera:\n", "\n").replace("\nliga-sanjuanina-primera:\n", "\n")
                .replace("\nliga-santafesina-primera:\n", "\n"), withPack,
                "same clubs, squads, competitions and editions in the new 1888-89 game");
    }

    /** A new 1888-89 career managing Preston on {@code data}: its clubs, squads and competitions. */
    private static String newCareer(GameData data) {
        DatabaseLoader.load(data, RandomSource.seeded(SEED));
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame();
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country england = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1850, 7, 14, 0, 0));
        owner.setCountry(england);
        List<Country> selected = new ArrayList<>();
        selected.add(england);
        Season season = db.getSeasonByDataId("1888-89");
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(england).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId("preston-north-end")));
        StringBuilder sb = new StringBuilder(String.valueOf(game.getGameDate())).append('\n');
        for (Club club : game.getAllClubs()) {
            club(sb, club);
        }
        for (List<? extends Competition> list : List.of(game.getAllLeagues(), game.getAllCups())) {
            for (Competition c : list) {
                sb.append(c.getDataId()).append(':');
                for (CompetitionEdition e : c.getEditions()) {
                    sb.append(e.getDataId()).append(e.getParticipantClubsIds()).append(';');
                }
                sb.append('\n');
            }
        }
        return sb.toString();
    }

    /** Seasons, clubs, squads (attributes, contracts), editions and start-state League clubs of a database. */
    private static String fingerprint(GameData data) {
        DatabaseLoader.load(data, RandomSource.seeded(SEED));
        DatabaseLoader db = DatabaseLoader.getInstance();
        StringBuilder sb = new StringBuilder();
        for (Season s : db.getSeasons()) {
            sb.append(s.getDataId()).append(' ').append(s.getId()).append(' ').append(s.getStartDate()).append('\n');
        }
        for (Club club : db.getClubs()) {
            // PACK-90: the shipped season-1890-91 pack founds the Irish League (14 March 1890); its founders who enter
            // later are built after every start object (no start id moves) and the fixture pack has no such league
            if (db.entersLater(club.getDataId()) && club.getCountry() != null
                    && "ireland".equals(club.getCountry().getDataId())) {
                continue;
            }
            // PACK-90: a club that enters later (the Scottish founders, 30 April 1890) is engaged on its first season's
            // wage bands, which the shipped season-1890-91 pack sets (the fixture has none): its wages are left out
            club(sb, club, !db.entersLater(club.getDataId()));
        }
        for (Competition c : db.getCompetitions()) {
            for (CompetitionEdition e : c.getEditions()) {
                sb.append(e.getDataId()).append(e.getId()).append(e.getParticipantClubsIds()).append('\n');
            }
        }
        sb.append(db.getSeasonLeagueClubs(1888)).append(db.getPersonCopies()).append('\n');
        sb.append(db.getContractBands(1889).size()).append(db.getEconomies(1889).size()).append('\n');
        return sb.toString();
    }

    private static void club(StringBuilder sb, Club club) {
        club(sb, club, true);
    }

    private static void club(StringBuilder sb, Club club, boolean wages) {
        sb.append(club.getDataId()).append('#').append(club.getId()).append(' ').append(club.getClubBalance())
                .append(' ').append(club.getStadium() != null ? club.getStadium().getId() : null).append(':');
        for (Player p : club.getPlayers()) {
            sb.append(p.getId()).append('/').append(p.getPosition()).append('/').append(p.getAcceleration())
                    .append(',').append(p.getPassing()).append(',').append(p.getShotStopping()).append(',')
                    .append(p.getCourage()).append(';');
        }
        for (PlayerContract c : club.getPlayerContracts()) {
            sb.append(c.getId()).append('/').append(c.getPlayerId()).append('/').append(c.getContractType())
                    .append('/').append(wages ? c.getWeeklyWage() : null).append(';');
        }
        sb.append('\n');
    }
}
