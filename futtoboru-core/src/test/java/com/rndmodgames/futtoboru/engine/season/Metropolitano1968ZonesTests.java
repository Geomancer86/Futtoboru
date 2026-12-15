package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;
import com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * PACK-ARG68 (ARG68-13, D85): a 1967 career (Boca Juniors) rolled to 1968 plays the 1968 Metropolitano in its two printed
 * zones (the split data's zones {@code members}, staged RB3-ARG67R tables: a club the career's own moves brought up goes
 * to the smaller zone) from the printed opening, and the Nacional 1968 opens from those zones (the first six of each,
 * qualification.json) on its printed day. Every match is scored by id through the one result path (D17: no real
 * result is read); no season is simulated.
 */
@Tag("slow")
class Metropolitano1968ZonesTests extends BaseTest {

    private static final long SEED = 1967L;
    private static final String ARG = ForeignLeagues.ARGENTINA;

    static Futtoboru app;
    static SaveGame game;
    static MatchResultRecorder recorder;
    static CompetitionEdition metro68;
    static List<List<Long>> zones68 = new ArrayList<>();
    static LocalDate firstZoneDay68;
    static CompetitionEdition nacional68;
    static LocalDate nacionalOpening68;

    @BeforeAll
    static void run() {
        app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, "1967");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(argentina);
        List<Country> selected = new ArrayList<>();
        selected.add(argentina);
        game = new NewCareerBuilder(app).start(new NewCareerChoices().season(db.getSeasonByDataId("1967")).manager(owner)
                .countries(selected).startingCountry(argentina).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId("boca-juniors")).seed(SEED));
        recorder = new MatchResultRecorder(app, app.getGameEngine().getMessageManager());
        app.getScriptsManager().checkGameScripts();
        playMetropolitano(1967);
        playNacional(1967);
        finishLowerLevels(1967);
        // the Reclasificatorio is played before the roll (FIX-NAC67-E), then the year turns
        game.setGameDate(LocalDateTime.of(1967, 12, 20, 0, 0));
        app.getGameEngine().getAuthorityManager().checkCompetitionsSchedule();
        List<Match> reclass = play(LocalDate.of(1968, 12, 31), ReclassificationStage.PATH);
        if (!reclass.isEmpty()) {
            day(last(reclass));
        }
        game.setGameDate(LocalDateTime.of(1968, 1, 2, 0, 0));
        for (int i = 0; i < 3; i++) {
            app.getGameEngine().getAuthorityManager().checkCompetitionsSchedule();
        }
        metro68 = SplitYear.metropolitanoOf(game, ARG, 1968);
        assertNotNull(metro68, "the 1968 Primera opens as the Metropolitano");
        for (CupSection s : metro68.getSections()) {
            zones68.add(new ArrayList<>(s.getClubIds()));
        }
        List<Match> zone = playMetropolitano(1968);
        firstZoneDay68 = zone.stream().map(m -> m.getMatchDateTime().toLocalDate()).min(LocalDate::compareTo).get();
        nacional68 = SplitYear.nacionalOf(game, ARG, 1968);
        assertNotNull(nacional68, "the Nacional 1968 opens after the Metropolitano's final");
        nacionalOpening68 = scheduled(SplitYear.NAC).stream().map(m -> m.getMatchDateTime().toLocalDate())
                .min(LocalDate::compareTo).orElse(null);
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void the1968MetropolitanoIsPlayedInItsTwoPrintedZonesFromThePrintedOpening() {
        assertEquals(2, zones68.size(), "two zones");
        assertEquals(22, zones68.get(0).size() + zones68.get(1).size(), "the Primera's 22 clubs");
        assertTrue(Math.abs(zones68.get(0).size() - zones68.get(1).size()) <= 1, "zones of 11 (a newcomer fills the smaller)");
        ForeignLeagues.Split.Stage stage = ForeignLeagues.split(ARG, 1968).first(1968, ForeignLeagues.Split.ZONES);
        assertEquals(2, stage.members().size(), "the printed zone lists are data");
        int placed = 0;
        for (int z = 0; z < 2; z++) {
            for (String dataId : stage.members().get(z)) {
                Club c = DatabaseLoader.getInstance().getClubByDataId(dataId);
                Long id = c != null ? c.getId() : null;
                if (id == null || !(zones68.get(0).contains(id) || zones68.get(1).contains(id))) {
                    continue; // relegated (or not up) in this career: the game's own moves (D17)
                }
                assertTrue(zones68.get(z).contains(id), dataId + " plays in its printed zone " + (z + 1));
                placed++;
            }
        }
        assertTrue(placed >= 15, "most of the 22 printed clubs are in the career's Primera and in their zones: " + placed);
        assertTrue(zones68.get(0).contains(id("san-lorenzo-de-almagro")) || !inPrimera("san-lorenzo-de-almagro"));
        assertEquals(LocalDate.of(1968, 3, 3), firstZoneDay68, "1 March 1968 printed -> the first Sunday, 3 March");
    }

    @Test
    void theNacional1968OpensFromTheZonesFirstSixOnItsPrintedDay() {
        assertEquals(16, nacional68.getParticipantClubsIds().size(), "16 clubs");
        Set<Long> fromZones = new HashSet<>();
        for (Long c : nacional68.getParticipantClubsIds()) {
            if (zones68.get(0).contains(c) || zones68.get(1).contains(c)) {
                fromZones.add(c);
            }
        }
        assertTrue(fromZones.size() >= 12, "the first six of each zone (+ a fill for an interior club outside the world)");
        int z = 0;
        for (CupSection s : metro68.getSections()) {
            z++;
            List<LeagueStandingRow> rows = new ArrayList<>(s.getRows());
            rows.sort(java.util.Comparator.comparing(LeagueStandingRow::getPosition));
            for (int i = 0; i < 6; i++) {
                assertTrue(nacional68.getParticipantClubsIds().contains(rows.get(i).getClubId()),
                        "zone " + z + " place " + (i + 1) + " goes to the Nacional");
            }
        }
        assertEquals(LocalDate.of(1968, 9, 8), nacionalOpening68, "6 September 1968 printed -> the first Sunday, 8 September");
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static boolean inPrimera(String dataId) {
        Long id = id(dataId);
        return id != null && (zones68.get(0).contains(id) || zones68.get(1).contains(id));
    }

    private static Long id(String dataId) {
        Club c = DatabaseLoader.getInstance().getClubByDataId(dataId);
        return c != null ? c.getId() : null;
    }

    /** the year's zones, the Torneo Regional, the semi-finals and the final, each scored by id and recorded */
    private static List<Match> playMetropolitano(int year) {
        List<Match> zone = play(LocalDate.of(year, 12, 31), SplitYear.ZONE);
        LocalDate last = last(zone);
        day(last);
        List<Match> semis = play(LocalDate.of(year, 12, 31), SplitYear.SEMI);
        day(semis.isEmpty() ? last : last(semis));
        List<Match> fin = play(LocalDate.of(year, 12, 31), SplitYear.FINAL);
        day(fin.isEmpty() ? last : last(fin));
        // the Torneo Regional's stages come one after another; the Nacional opens once its groups are played
        // (and from the stage's qualification day, the data's 08-24 in 1968)
        // (a regional group can wait for its own league's season and play-offs: every match up to the day is played)
        LocalDate d = last;
        for (int i = 0; i < 40 && SplitYear.nacionalOf(game, ARG, year) == null; i++) {
            d = d.plusDays(3);
            play(d, null);
            day(d);
        }
        return zone;
    }

    private static void playNacional(int year) {
        List<Match> nac = play(LocalDate.of(year, 12, 31), SplitYear.NAC);
        day(last(nac));
        List<Match> po = play(LocalDate.of(year, 12, 31), SplitYear.PLAYOFF);
        if (!po.isEmpty()) {
            day(last(po));
        }
    }

    /** every lower level's edition of the year gets a final table (zones keep their own), as SplitYearCareerTests */
    private static void finishLowerLevels(int year) {
        for (String division : List.of("argentine-primera-b", "argentine-primera-c", "argentine-primera-d")) {
            League l = Leagues.byDataId(game, division);
            CompetitionEdition ed = null;
            for (CompetitionEdition e : l.getEditions()) {
                if (e.getName() != null && e.getName().contains(String.valueOf(year))) {
                    ed = e;
                }
            }
            assertNotNull(ed, division + " " + year);
            List<LeagueStandingRow> rows = new ArrayList<>();
            List<Club> clubs = new ArrayList<>(l.getLeagueClubs());
            for (int i = 0; i < clubs.size(); i++) {
                rows.add(LeagueStandingRow.of(i + 1, clubs.get(i).getId(), 30, 0, 0, 0, 0, 0, clubs.size() - i));
            }
            ed.setFinalStandings(rows);
            for (CupSection zone : ed.getSections()) {
                List<LeagueStandingRow> zoneRows = new ArrayList<>();
                for (Long id : zone.getClubIds()) {
                    zoneRows.add(LeagueStandingRow.of(zoneRows.size() + 1, id, 30, 0, 0, 0, 0, 0,
                            zone.getClubIds().size() - zoneRows.size()));
                }
                zone.setRows(zoneRows);
            }
        }
    }

    private static void day(LocalDate d) {
        game.setGameDate(d.atTime(23, 0));
        app.getGameEngine().getAuthorityManager().checkCompetitionsSchedule();
    }

    private static LocalDate last(List<Match> list) {
        return list.stream().map(m -> m.getMatchDateTime().toLocalDate()).max(LocalDate::compareTo).get();
    }

    /** the unplayed matches whose bracket path starts with {@code prefix} (null: every unplayed match) */
    private static List<Match> scheduled(String prefix) {
        List<Match> out = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (Club c : game.getAllClubs()) {
            for (Match m : c.getScheduledMatches() != null ? c.getScheduledMatches() : List.<Match>of()) {
                if ((prefix == null || m.getBracketPath() != null && m.getBracketPath().startsWith(prefix)) && seen.add(m.getId())
                        && !Boolean.TRUE.equals(m.getIsPlayed())) {
                    out.add(m);
                }
            }
        }
        return out;
    }

    /** gives every unplayed match of the path on or before {@code until} a score fixed by its id and records it */
    private static List<Match> play(LocalDate until, String prefix) {
        List<Match> played = new ArrayList<>();
        for (Match m : scheduled(prefix)) {
            if (m.getMatchDateTime().toLocalDate().isAfter(until)) {
                continue;
            }
            m.setHomeGoals((int) Math.floorMod(m.getId() * 7919L + m.getHomeClubId(), 5L));
            m.setAwayGoals((int) Math.floorMod(m.getId() * 104729L + m.getAwayClubId(), 4L));
            m.setIsPlayed(true);
            recorder.record(m);
            played.add(m);
        }
        return played;
    }
}
