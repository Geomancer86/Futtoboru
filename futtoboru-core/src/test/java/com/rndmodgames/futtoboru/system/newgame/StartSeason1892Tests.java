package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.history.HistoryEntry;
import com.rndmodgames.futtoboru.history.HistoryProvider;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * PACK-92 (D61 Q-6 B, D68): New Game offers 1892-93 and 1893-94 (the {@code season-1892-93} and
 * {@code season-1893-94} start packs). A career started in either has the season's two League divisions (16 + 12 in
 * 1892-93, 16 + 15 in 1893-94) with every member able to field eleven, its League fixtures from the first Saturday of
 * the pack's calendar, and the season before it as finished history.
 */
@Tag("slow")
class StartSeason1892Tests extends BaseTest {

    private static final long SEED = 1892L;

    /** What one start leaves behind for the assertions (the loader is a singleton: one world at a time). */
    record Start(String season, List<String> startable, LocalDateTime gameStart, Map<String, Integer> divisionSizes,
            Map<String, Integer> shortSquads, LocalDateTime firstLeagueMatch, String previousChampion,
            HistoryEntry.Source previousSource) {
    }

    static Start s1892;
    static Start s1893;

    @BeforeAll
    static void startBoth() {
        s1892 = start("1892-93", "sunderland");
        s1893 = start("1893-94", "small-heath");
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    static Start start(String seasonId, String clubId) {
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame();
        NewCareerBuilder builder = new NewCareerBuilder(app);
        Season preview = null;
        for (NewCareerBuilder.SeasonOption o : builder.seasons()) {
            if (seasonId.equals(o.season().getDataId())) {
                preview = o.season();
            }
        }
        assertNotNull(preview, seasonId + " is offered");
        Season season = builder.useSeason(preview);
        DatabaseLoader db = DatabaseLoader.getInstance();
        assertEquals(seasonId, db.getStartSeason(), "the world is built for " + seasonId);
        List<String> startable = new ArrayList<>(db.getGameData().startableSeasons());
        Country england = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1855, 7, 14, 0, 0));
        owner.setCountry(england);
        List<Country> selected = new ArrayList<>();
        selected.add(england);
        SaveGame game = builder.start(new NewCareerChoices().season(season).manager(owner).countries(selected)
                .startingCountry(england).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId(clubId)).seed(SEED));

        Map<String, Integer> sizes = new LinkedHashMap<>();
        Map<String, Integer> shortSquads = new LinkedHashMap<>();
        java.util.Set<Long> members = new java.util.HashSet<>();
        for (Competition c : game.getAllLeagues()) {
            for (CompetitionEdition e : c.getEditions()) {
                if (e.getDataId() != null && e.getDataId().endsWith(seasonId)
                        && e.getDataId().startsWith("football-league")) {
                    sizes.put(e.getDataId(), e.getParticipantClubsIds().size());
                    members.addAll(e.getParticipantClubsIds());
                    for (Long id : e.getParticipantClubsIds()) {
                        Club club = game.getClubById(id);
                        if (club == null || club.getPlayers().size() < 11) {
                            shortSquads.put(club == null ? "#" + id : club.getDataId(),
                                    club == null ? 0 : club.getPlayers().size());
                        }
                    }
                }
            }
        }

        FuttoboruGameEngine engine = app.getGameEngine();
        LocalDateTime first = null;
        for (int step = 0; step < 400 && first == null; step++) {
            for (Message m : game.getAllMessages()) {
                if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                    m.setIsRead(true);
                    m.setIsMandatory(false);
                }
            }
            if (engine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                engine.playMatchAndContinue();
            } else {
                engine.continueGame();
            }
            first = firstLeagueMatch(game, members);
        }

        String previous = (Integer.parseInt(seasonId.substring(0, 4)) - 1) + "-" + seasonId.substring(2, 4);
        GameData data = db.getGameData();
        HistoryEntry champions = null;
        for (HistoryEntry e : HistoryProvider.winners(HistoryProvider.forGame(game, data))) {
            if (previous.equals(e.season) && !e.cup && champions == null) {
                champions = e;
            }
        }
        return new Start(seasonId, startable, game.getGameStartDate(), sizes, shortSquads, first,
                champions == null ? null : champions.winner, champions == null ? null : champions.source);
    }

    /** the first Football League match (either division; the Scottish League opens earlier) */
    private static LocalDateTime firstLeagueMatch(SaveGame game, java.util.Set<Long> members) {
        LocalDateTime first = null;
        for (Club c : game.getAllClubs()) {
            for (List<Match> list : List.of(c.getScheduledMatches(), c.getPlayedMatches())) {
                for (Match m : list) {
                    if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                            && members.contains(m.getHomeClubId())
                            && (first == null || m.getMatchDateTime().isBefore(first))) {
                        first = m.getMatchDateTime();
                    }
                }
            }
        }
        return first;
    }

    @Test
    void newGameOffersEveryStartSeason() {
        assertEquals(List.of("1888-89", "1889-90", "1890-91", "1892-93", "1893-94", "1898-99", "1905-06", "1919-20", "1925-26", "1965-66", "1893", "1891", "1965", "1890"), s1892.startable()); // PACK-98, PACK-05, PACK-19, PACK-25, PACK-AR93
    }

    @Test
    void bothCareersStartOnTheirSeasonsFirstOfApril() {
        assertEquals(LocalDateTime.of(1892, 4, 1, 4, 0), s1892.gameStart());
        assertEquals(LocalDateTime.of(1893, 4, 1, 4, 0), s1893.gameStart());
    }

    @Test
    void twoDivisionsOfTheRightSize() {
        assertEquals(Map.of("football-league-1892-93", 16, "football-league-second-1892-93", 12),
                s1892.divisionSizes());
        assertEquals(Map.of("football-league-1893-94", 16, "football-league-second-1893-94", 15),
                s1893.divisionSizes());
    }

    @Test
    void everyLeagueClubFieldsEleven() {
        assertTrue(s1892.shortSquads().isEmpty(), "short in 1892-93: " + s1892.shortSquads());
        assertTrue(s1893.shortSquads().isEmpty(), "short in 1893-94: " + s1893.shortSquads());
    }

    @Test
    void theLeagueOpensOnThePacksFirstSaturday() {
        assertNotNull(s1892.firstLeagueMatch(), "1892-93 League fixtures");
        assertEquals(LocalDate.of(1892, 9, 3), s1892.firstLeagueMatch().toLocalDate());
        assertEquals(DayOfWeek.SATURDAY, s1892.firstLeagueMatch().getDayOfWeek());
        assertNotNull(s1893.firstLeagueMatch(), "1893-94 League fixtures");
        assertEquals(LocalDate.of(1893, 9, 2), s1893.firstLeagueMatch().toLocalDate());
    }

    @Test
    void theSeasonBeforeIsHistory() {
        assertEquals("Sunderland", s1892.previousChampion(), "1891-92 champions");
        assertEquals(HistoryEntry.Source.REFERENCE, s1892.previousSource());
        assertEquals("Sunderland", s1893.previousChampion(), "1892-93 champions");
        assertEquals(HistoryEntry.Source.REFERENCE, s1893.previousSource());
    }
}
