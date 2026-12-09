package com.rndmodgames.futtoboru.guard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.era.FormatProposal;
import com.rndmodgames.futtoboru.engine.era.Meetings;
import com.rndmodgames.futtoboru.engine.era.OfficeHolders;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * DC-01 (D80): "a new country is data only". Testland is a fictional country that exists only as a data pack
 * ({@code src/test/resources/testland/data/fixture.testland}: authority, two leagues, a cup, its own calendar and
 * currency, eight clubs with squads, wages, money, a recruiting pool). A career is started in it from data alone and
 * its League is played to the end headlessly. Each thing that still needs Java to work for a new country is a named
 * gap; the gaps that may stay are listed one per line in {@code testland-allowlist.txt} (test resources). The test
 * fails when a gap appears that is not listed (a regression) and when a listed gap is gone (shrink the list): the
 * allowlist can only get shorter.
 */
class TestlandSeasonTest {

    private static final long SEED = 1900L;
    private static final String SEASON = "1900";
    private static final String LEAGUE = "testland-league";
    private static final String AUTHORITY = "testland-fa-body";
    private static final int CLUBS = 4;
    /** a double round robin of four clubs: six matches each */
    private static final int MATCHES_EACH = 2 * (CLUBS - 1);
    private static final int DAYS_MAX = 330;

    private final Set<String> gaps = new TreeSet<>();
    private final List<String> notes = new ArrayList<>();

    @Test
    void aSeasonOfAFictionalCountryRunsFromDataOnly() throws Exception {
        File mods = new File(TestlandSeasonTest.class.getClassLoader().getResource("testland/data").toURI());
        GameData.setModsFolder(mods);
        try {
            run();
        } finally {
            GameData.setModsFolder(null);
            DatabaseLoader.chooseStartSeason(null);
            DatabaseLoader.resetDatabaseLoaderInstance();
        }
        System.out.println("TESTLAND gaps " + gaps + " " + notes);
        Set<String> allowed = allowlist();
        Set<String> fresh = new TreeSet<>(gaps);
        fresh.removeAll(allowed);
        Set<String> gone = new TreeSet<>(allowed);
        gone.removeAll(gaps);
        assertTrue(fresh.isEmpty(), "Testland needs Java where it did not (D80: make it data, do not extend the "
                + "allowlist): " + fresh + "\n" + String.join("\n", notes));
        assertTrue(gone.isEmpty(), "Good: these Testland gaps are closed. Delete their lines from "
                + "src/test/resources/testland-allowlist.txt: " + gone);
    }

    private void run() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, SEASON);
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId(SEASON);
        assertNotNull(season, "the pack's start season 1900 loads from data");
        Country home = db.getCountryByDataId("testland");
        assertNotNull(home, "the pack's country loads from data");
        assertNotNull(db.getClubByDataId("testland-ashby"));
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(java.time.LocalDateTime.of(1860, 7, 14, 0, 0));
        owner.setCountry(home);
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(List.of(home)).startingCountry(home)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("testland-ashby"))
                .ecsEngine(false).seed(SEED));
        FuttoboruGameEngine engine = app.getGameEngine();

        Competition comp = findLeague(game);
        List<Club> members = comp == null ? List.of() : membersOf(game, comp);
        gap("league-in-world", comp != null);
        if (comp == null) {
            return;
        }
        gap("league-has-its-clubs", members.size() == CLUBS);
        gap("fixtures-made", fixtures(members));

        LocalDate start = game.getGameDate().toLocalDate();
        int days = 0;
        try {
            while (days < DAYS_MAX && !allPlayed(members)) {
                playDay(game, engine);
                days++;
            }
        } catch (RuntimeException | AssertionError e) {
            notes.add("play stopped on " + game.getGameDate().toLocalDate() + ": " + e);
            gaps.add("play-throws");
        }
        notes.add("started " + start + ", " + days + " days, to " + game.getGameDate().toLocalDate());
        gap("league-played-to-the-end", allPlayed(members));
        if (allPlayed(members)) {
            List<Club> table = new ArrayList<>(members);
            table.sort(Comparator.comparing((Club c) -> c.getPoints() == null ? 0 : c.getPoints()).reversed());
            long played = table.stream().mapToLong(c -> leagueMatches(c)).sum();
            assertEquals((long) CLUBS * MATCHES_EACH, played, "every club played its matches");
            assertNotNull(table.get(0).getName(), "a champion");
        }
        Competition two = findCompetition(game, "testland-league-two");
        gap("league-two-played", two != null && allPlayed(membersOf(game, two)));
        gap("cup-played", findCompetition(game, "testland-cup") != null && game.getAllClubs().stream()
                .anyMatch(c -> c.getPlayedMatches().stream()
                        .anyMatch(m -> m.getMatchType() != null && m.getMatchType() == Match.CUP_MATCH)));
        authority(game);
        gap("currency-is-testlands", home.getCurrency() != null && "TLD".equals(home.getCurrency().code()));
        game.getAllClubs().stream().filter(c -> c.getCountry() == null || !"testland".equals(c.getCountry().getDataId()))
                .limit(3).forEach(c -> notes.add("outside Testland: " + c.getDataId()));
        gap("world-is-only-testland", game.getAllClubs().stream().allMatch(
                c -> c.getCountry() != null && "testland".equals(c.getCountry().getDataId())));
        gap("player-club-is-in-testland", game.getCurrentClub() != null
                && game.getCurrentClub().getCountry() != null
                && "testland".equals(game.getCurrentClub().getCountry().getDataId()));
    }

    /**
     * ASM-25 (D80): Testland's authority is data only ({@code era/bodies.json}): its president is elected on the bloc
     * vote and its yearly meeting votes a league format, both seen in the season just played.
     */
    private void authority(SaveGame game) {
        LivingHistoryData.Body body = Meetings.data().body(AUTHORITY);
        gap("authority-in-world", body != null);
        if (body == null) {
            return;
        }
        long elections = game.getAllMessages().stream()
                .filter(m -> m != null && OfficeHolders.MSG_ELECTION.equals(m.getMessageType())).count();
        long formats = game.getAllMessages().stream()
                .filter(m -> m != null && FormatProposal.MSG_RESULT.equals(m.getMessageType())).count();
        notes.add("authority letters: " + elections + " election(s), " + formats + " format vote(s)");
        gap("president-elected", elections > 0);
        gap("format-voted", formats > 0);
    }

    private static List<Club> membersOf(SaveGame game, Competition comp) {
        List<Club> out = new ArrayList<>();
        for (CompetitionEdition e : comp.getEditions()) {
            for (Club c : game.getAllClubs()) {
                if (e.getParticipantClubsIds() != null && e.getParticipantClubsIds().contains(c.getId())
                        && !out.contains(c)) {
                    out.add(c);
                }
            }
        }
        return out;
    }

    private static Competition findLeague(SaveGame game) {
        return findCompetition(game, LEAGUE);
    }

    private static Competition findCompetition(SaveGame game, String dataId) {
        List<Competition> all = new ArrayList<>(game.getAllLeagues());
        all.addAll(game.getAllCups());
        for (Competition l : all) {
            if (dataId.equals(l.getDataId())) {
                return l;
            }
        }
        return null;
    }

    private static boolean fixtures(List<Club> members) {
        return members.stream().allMatch(c -> c.getScheduledMatches().stream()
                .anyMatch(m -> m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH)
                || leagueMatches(c) > 0);
    }

    private static long leagueMatches(Club c) {
        return c.getPlayedMatches().stream()
                .filter(m -> m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH).count();
    }

    private static boolean allPlayed(List<Club> members) {
        return !members.isEmpty()
                && members.stream().allMatch(c -> leagueMatches(c) >= MATCHES_EACH);
    }

    /** A named gap is recorded when {@code ok} is false. */
    private void gap(String name, boolean ok) {
        if (!ok) {
            gaps.add(name);
        }
    }

    private static void playDay(SaveGame game, FuttoboruGameEngine engine) {
        LocalDate before = game.getGameDate().toLocalDate();
        for (int press = 0; press < 8; press++) {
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
            if (game.getGameDate().toLocalDate().isAfter(before)) {
                return;
            }
        }
        throw new IllegalStateException(before + ": the day did not move");
    }

    private static Set<String> allowlist() throws IOException {
        Path p;
        try {
            p = new File(TestlandSeasonTest.class.getClassLoader().getResource("testland-allowlist.txt").toURI())
                    .toPath();
        } catch (URISyntaxException e) {
            throw new IOException(e);
        }
        Set<String> out = new TreeSet<>();
        for (String line : Files.readAllLines(p, StandardCharsets.UTF_8)) {
            String t = line.trim();
            if (!t.isEmpty() && !t.startsWith("#")) {
                out.add(t.split("\\s+", 2)[0]);
            }
        }
        return out;
    }
}
