package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.data.TestMatchSeries;
import com.rndmodgames.futtoboru.data.TestMatchTie;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.random.SplittableRandomSource;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * C2-02 parity harness (docs/design/COMPETITIONS_V2.md §4.2): two seeded headless careers, 1888-89 to August 1900 and
 * 1919-20 to August 1926 (England + Scotland, instant result, mandatory letters read, no other choice made), written
 * season by season as text: league tables, league members, test matches, re-elections, cup brackets and winners, the
 * competition letters of the inbox (the weekly papers left out) and the competition RNG streams forked. The text must equal the committed
 * baseline in {@code src/test/resources/parity/}; a C2 card that swaps a class for the generic path keeps it
 * identical. A lane whose change rightly moves results re-pins with {@code -Dparity.update=true} (the fresh text is
 * also left in {@code target/parity/} on a mismatch).
 */
@Tag("slow")
class CompetitionParityTests extends BaseTest {

    static final Path BASELINE = Paths.get("src", "test", "resources", "parity");
    static final Path ACTUAL = Paths.get("target", "parity");

    /** The stream prefixes of competition draws (cup draws, replays, venues, votes, foundings, foreign digests). */
    static final String[] STREAMS = { "cup-draw", "cup-entry", "charity-draw", "replay-decider:", "venue:",
            "testmatch:", "foreign:", "draw:", "reelection:", "elect92:", "alliance:", "arrival:", "meetings" };

    @AfterEach
    void finish() {
        SplittableRandomSource.setForkProbe(null);
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void from1888To1900() throws IOException {
        check("c2-1888-1900", 1888L, "1888-89", "preston-north-end", Profession.SECRETARY, 1888, 1900);
    }

    @Test
    void from1919To1926() throws IOException {
        check("c2-1919-1926", 1919L, "1919-20", "huddersfield-town", Profession.MANAGER, 1919, 1926);
    }

    private static void check(String name, long seed, String seasonId, String clubId, String profession, int from,
            int to) throws IOException {
        // one line end on every machine, so the baseline diffs the same on Windows and Linux
        String actual = run(seed, seasonId, clubId, profession, from, to).replace("\r\n", "\n");
        Path base = BASELINE.resolve(name + ".txt");
        if (Boolean.getBoolean("parity.update")) {
            Files.createDirectories(BASELINE);
            Files.writeString(base, actual, StandardCharsets.UTF_8);
            return;
        }
        assertFalse(!Files.exists(base), "no baseline " + base + ": run once with -Dparity.update=true");
        String expected = Files.readString(base, StandardCharsets.UTF_8).replace("\r\n", "\n");
        if (!expected.equals(actual)) {
            Files.createDirectories(ACTUAL);
            Path out = ACTUAL.resolve(name + ".txt");
            Files.writeString(out, actual, StandardCharsets.UTF_8);
            fail(name + " differs from its baseline at " + firstDifference(expected, actual) + " (fresh run in " + out
                    + "; diff it, re-pin with -Dparity.update=true only when the change is meant)");
        }
    }

    static String firstDifference(String expected, String actual) {
        String[] e = expected.split("\n", -1);
        String[] a = actual.split("\n", -1);
        for (int i = 0; i < Math.max(e.length, a.length); i++) {
            String el = i < e.length ? e[i] : "<end>";
            String al = i < a.length ? a[i] : "<end>";
            if (!el.equals(al)) {
                return "line " + (i + 1) + ": expected [" + el + "] but was [" + al + "]";
            }
        }
        return "?";
    }

    // ------------------------------------------------------------------------------------------------ the run

    private static String run(long seed, String seasonId, String clubId, String profession, int from, int to) {
        Map<String, AtomicInteger> forks = new ConcurrentHashMap<>();
        SplittableRandomSource.setForkProbe(stream -> {
            for (String p : STREAMS) {
                if (stream.startsWith(p)) {
                    forks.computeIfAbsent(stream, k -> new AtomicInteger()).incrementAndGet();
                    return;
                }
            }
        });
        Futtoboru app = new Futtoboru(seed);
        SaveGame game = start(app, seed, seasonId, clubId, profession);
        StringBuilder out = new StringBuilder();
        out.append("# C2-02 parity: seed ").append(seed).append(", start ").append(seasonId).append(", ")
                .append(clubId).append(", England + Scotland, instant result\n");
        java.util.Set<Long> lettersSeen = new java.util.HashSet<>();
        for (int year = from; year < to; year++) {
            runTo(app, game, LocalDateTime.of(year + 1, 8, 1, 0, 0));
            out.append("\n== season ").append(year).append('-').append(String.format("%02d", (year + 1) % 100))
                    .append(" (on ").append(game.getGameDate().toLocalDate()).append(")\n");
            leagues(game, year, out);
            cups(game, year, out);
            letters(game, lettersSeen, out);
            out.append("-- streams\n");
            Map<String, AtomicInteger> sorted = new TreeMap<>(forks);
            forks.clear();
            for (Map.Entry<String, AtomicInteger> f : sorted.entrySet()) {
                out.append("  ").append(f.getKey()).append(" x").append(f.getValue().get()).append('\n');
            }
        }
        return out.toString();
    }

    private static SaveGame start(Futtoboru app, long seed, String seasonId, String clubId, String profession) {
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
        Country england = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Parity");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(Integer.parseInt(seasonId.substring(0, 4)) - 35, 3, 1, 0, 0));
        owner.setCountry(england);
        List<Country> selected = new ArrayList<>();
        selected.add(england);
        selected.add(db.getCountryByDataId("scotland"));
        return builder.start(new NewCareerChoices().season(season).manager(owner).countries(selected)
                .startingCountry(england).profession(db.getProfessionByDataId(profession))
                .club(db.getClubByDataId(clubId)).seed(seed).ecsEngine(false));
    }

    private static void runTo(Futtoboru app, SaveGame game, LocalDateTime stop) {
        FuttoboruGameEngine engine = app.getGameEngine();
        for (int step = 0; step < 1000 && game.getGameDate().isBefore(stop); step++) {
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
        }
        assertFalse(game.getGameDate().isBefore(stop), "reached " + game.getGameDate() + ", not " + stop);
    }

    // ------------------------------------------------------------------------------------------------ the snapshot

    private static String club(SaveGame game, Long id) {
        if (id == null) {
            return "-";
        }
        Club c = game.getClubById(id);
        if (c == null) {
            return "#" + id;
        }
        return c.getDataId() != null ? c.getDataId() : c.getName();
    }

    private static String clubs(SaveGame game, List<Long> ids) {
        List<String> out = new ArrayList<>();
        if (ids != null) {
            for (Long id : ids) {
                out.add(club(game, id));
            }
        }
        return String.join(", ", out);
    }

    private static boolean ofYear(CompetitionEdition e, int year) {
        return e != null && e.getStartDate() != null && e.getStartDate().getYear() == year;
    }

    private static void leagues(SaveGame game, int year, StringBuilder out) {
        List<League> all = new ArrayList<>(Leagues.all(game));
        all.sort(Comparator.comparing(l -> String.valueOf(Leagues.declaredIdOf(game, l))));
        for (League l : all) {
            String id = Leagues.declaredIdOf(game, l);
            out.append("-- league ").append(id).append(" level ").append(Leagues.levelOf(game, l))
                    .append(l.getLapsedYear() != null ? " lapsed " + l.getLapsedYear() : "").append('\n');
            List<String> members = new ArrayList<>();
            if (l.getLeagueClubs() != null) {
                for (Club c : l.getLeagueClubs()) {
                    members.add(c == null ? "null" : club(game, c.getId()));
                }
            }
            members.sort(null);
            out.append("  members (").append(members.size()).append("): ").append(String.join(", ", members))
                    .append('\n');
            for (CompetitionEdition e : l.getEditions()) {
                if (!ofYear(e, year)) {
                    continue;
                }
                edition(game, e, out);
            }
        }
    }

    private static void edition(SaveGame game, CompetitionEdition e, StringBuilder out) {
        out.append("  edition ").append(e.getDataId() != null ? e.getDataId() : e.getName()).append(" ")
                .append(e.getStartDate().toLocalDate()).append(" clubs ")
                .append(e.getParticipantClubsIds() == null ? 0 : e.getParticipantClubsIds().size())
                .append(" champions ").append(club(game, e.getChampionsId())).append(" runners-up ")
                .append(club(game, e.getRunnersUpId())).append('\n');
        for (LeagueStandingRow r : e.getFinalStandings()) {
            out.append(String.format("    %2d %-28s %2d %2d %2d %2d %3d-%-3d %3d\n", r.getPosition(),
                    club(game, r.getClubId()), r.getPlayed(), r.getWon(), r.getDrawn(), r.getLost(), r.getGoalsFor(),
                    r.getGoalsAgainst(), r.getPoints()));
        }
        TestMatchSeries t = e.getTestMatches();
        if (t != null) {
            out.append("    moves ").append(t.isAutomatic() ? "automatic" : "test matches").append(" applied ")
                    .append(t.isApplied()).append('\n');
            for (TestMatchTie tie : t.getTies()) {
                out.append("      ").append(club(game, tie.getFirstClubId())).append(" (").append(tie.getFirstPlace())
                        .append(") v ").append(club(game, tie.getSecondClubId())).append(" (")
                        .append(tie.getSecondPlace()).append(") at ").append(tie.getVenue()).append(" -> ")
                        .append(club(game, tie.getWinnerId()))
                        .append(tie.isDecidedByCommittee() ? " by committee" : "")
                        .append(" matches ").append(tie.getMatchIds() == null ? 0 : tie.getMatchIds().size())
                        .append('\n');
            }
        }
        ReElection v = e.getReElection();
        if (v != null) {
            out.append("    re-election held ").append(v.isHeld()).append(" places ").append(v.getPlaces())
                    .append(" meeting ").append(v.getMeeting() == null ? "-" : v.getMeeting().toLocalDate())
                    .append('\n');
            out.append("      retiring: ").append(clubs(game, v.getRetiringIds())).append('\n');
            out.append("      applicants: ").append(clubs(game, v.getApplicantIds())).append('\n');
            out.append("      votes: ").append(v.getVotes()).append('\n');
            out.append("      elected: ").append(clubs(game, v.getElectedIds())).append('\n');
            if (v.getSecondElectedIds() != null) {
                out.append("      second candidates: ").append(clubs(game, v.getSecondCandidateIds()))
                        .append(" votes ").append(v.getSecondVotes()).append(" elected ")
                        .append(clubs(game, v.getSecondElectedIds())).append('\n');
            }
        }
    }

    private static void cups(SaveGame game, int year, StringBuilder out) {
        Map<Long, List<Match>> byEdition = new TreeMap<>();
        java.util.Set<Long> seen = new java.util.HashSet<>();
        for (Club c : game.getAllClubs()) {
            if (c == null) {
                continue;
            }
            List<Match> both = new ArrayList<>();
            if (c.getPlayedMatches() != null) {
                both.addAll(c.getPlayedMatches());
            }
            if (c.getScheduledMatches() != null) {
                both.addAll(c.getScheduledMatches());
            }
            for (Match m : both) {
                if (m != null && m.getMatchType() != null && m.getMatchType() == Match.CUP_MATCH
                        && m.getCompetitionEditionId() != null && seen.add(m.getId())) {
                    byEdition.computeIfAbsent(m.getCompetitionEditionId(), k -> new ArrayList<>()).add(m);
                }
            }
        }
        List<Competition> cups = new ArrayList<>(game.getAllCups());
        cups.sort(Comparator.comparing(c -> String.valueOf(c.getDataId() != null ? c.getDataId() : c.getName())));
        for (Competition cup : cups) {
            for (CompetitionEdition e : cup.getEditions()) {
                if (!ofYear(e, year)) {
                    continue;
                }
                out.append("-- cup ").append(cup.getDataId() != null ? cup.getDataId() : cup.getName()).append(" ")
                        .append(e.getStartDate().toLocalDate()).append(" entrants ")
                        .append(e.getParticipantClubsIds() == null ? 0 : e.getParticipantClubsIds().size())
                        .append(" winner ").append(club(game, e.getChampionsId())).append(" runner-up ")
                        .append(club(game, e.getRunnersUpId())).append('\n');
                List<Match> ms = byEdition.getOrDefault(e.getId(), List.of());
                ms.sort(Comparator.comparing((Match m) -> m.getRound() == null ? 0 : m.getRound())
                        .thenComparing(m -> String.valueOf(m.getMatchDateTime()))
                        .thenComparing(m -> String.valueOf(m.getBracketPath())).thenComparing(Match::getId));
                for (Match m : ms) {
                    out.append("    R").append(m.getRound()).append(' ').append(m.getBracketPath()).append(' ')
                            .append(m.getMatchDateTime() == null ? "-" : m.getMatchDateTime().toLocalDate())
                            .append(' ').append(club(game, m.getHomeClubId())).append(' ')
                            .append(Boolean.TRUE.equals(m.getIsPlayed()) ? m.getHomeGoals() + "-" + m.getAwayGoals()
                                    : "v")
                            .append(' ').append(club(game, m.getAwayClubId()))
                            .append(m.getVenue() != null ? " at " + m.getVenue() : "").append('\n');
                }
            }
        }
    }

    private static void letters(SaveGame game, java.util.Set<Long> seen, StringBuilder out) {
        out.append("-- letters\n");
        List<Message> fresh = new ArrayList<>();
        for (Message m : game.getAllMessages()) {
            if (m == null || m.getCategory() == null || m.getId() == null) {
                continue;
            }
            MessageCategory c = m.getCategory();
            if ((c == MessageCategory.LEAGUE || c == MessageCategory.CUP || c == MessageCategory.AUTHORITY)
                    && !"NEWSPAPER".equals(m.getMessageType()) && seen.add(m.getId())) {
                fresh.add(m);
            }
        }
        fresh.sort(Comparator.comparing((Message m) -> String.valueOf(m.getMessageTime())).thenComparing(Message::getId));
        for (Message m : fresh) {
            out.append("  ").append(m.getMessageTime() == null ? "-" : m.getMessageTime().toLocalDate()).append(' ')
                    .append(m.getCategory()).append(' ').append(m.getMessageType()).append(": ").append(m.getTitle())
                    .append('\n');
        }
    }
}
