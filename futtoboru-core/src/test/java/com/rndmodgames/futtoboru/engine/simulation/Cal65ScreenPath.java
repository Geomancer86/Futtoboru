package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * TAC66-15 (CAL-WATCH advisory): drives the path the watch screen takes for a club's league fixtures. A career is saved
 * on the fixture's day and loaded three times: (1) the day loop (unwatched), (2) {@code startWatch}, the session's
 * world ticked to full time, {@code finishWatch} (the screen's path, no orders), (3) the same with a scripted manager's
 * orders (chase from the 60th minute when behind, keep the ball from the 75th when ahead). Runs (1) and (2) must record
 * the same match; run (3) gives the scored sample. Test code only; {@link Cal65AdvisoryTest} reports the numbers.
 */
final class Cal65ScreenPath {

    private static final long SEED = 1965L;
    private static final LocalDateTime STAMP = LocalDateTime.of(2000, 1, 1, 0, 0);

    /** One league's result: fixtures played, the records that differ, and the scores (home first). */
    record Result(String league, int fixtures, List<String> mismatches, List<int[]> scripted, List<int[]> plain) {
    }

    private Cal65ScreenPath() {
    }

    /** A career of {@code clubId} on {@code seasonId}, played over the club's first {@code fixtures} League matches. */
    static Result league(String label, String seasonId, List<String> countries, String clubId, int fixtures) {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, seasonId);
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId(seasonId);
        Club club = db.getClubByDataId(clubId);
        Person owner = new Person();
        owner.setName("Cal65");
        owner.setLastname("Screen");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        Country home = club.getCountry() != null ? club.getCountry() : db.getCountryByDataId(countries.get(0));
        owner.setCountry(home);
        List<Country> selected = new ArrayList<>();
        for (String c : countries) {
            selected.add(db.getCountryByDataId(c));
        }
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(home).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(club).ecsEngine(false).seed(SEED));
        assertNotNull(game.getCurrentClub(), clubId);
        for (int day = 0; day < 400 && game.getCurrentClub().getScheduledMatches().stream()
                .noneMatch(Cal65ScreenPath::isLeague); day++) {
            readLetters(game);
            app.getGameEngine().continueGame();
        }
        String base = SaveCodec.encode(game, "cal65", STAMP);

        List<String> mismatches = new ArrayList<>();
        List<int[]> scripted = new ArrayList<>();
        List<int[]> plain = new ArrayList<>();
        int played = 0;
        for (int k = 0; k < fixtures; k++) {
            SaveGame g = load(app, base);
            Match target = prepareTarget(g, k);
            if (target == null) {
                break;
            }
            String text = SaveCodec.encode(g, "cal65", STAMP);
            Long id = target.getId();
            played++;

            SaveGame a = load(app, text);
            assertEquals(FuttoboruGameEngine.MATCH_PREVIEW_ACTION, app.getGameEngine().getNextGameAction(), label);
            app.getGameEngine().playMatchAndContinue();
            Match ma = matchOf(a, id);
            assertTrue(Boolean.TRUE.equals(ma.getIsPlayed()), label + ": unwatched match played");

            SaveGame b = load(app, text);
            watch(app, false);
            Match mb = matchOf(b, id);
            assertTrue(Boolean.TRUE.equals(mb.getIsPlayed()), label + ": watched match recorded");
            if (!record(ma).equals(record(mb))) {
                mismatches.add(label + " fixture " + (k + 1) + " (" + mb.getMatchDateTime().toLocalDate() + "): "
                        + ma.getHomeGoals() + "-" + ma.getAwayGoals() + " unwatched, " + mb.getHomeGoals() + "-"
                        + mb.getAwayGoals() + " watched");
            }
            plain.add(new int[] { mb.getHomeGoals(), mb.getAwayGoals() });

            SaveGame c = load(app, text);
            watch(app, true);
            Match mc = matchOf(c, id);
            scripted.add(new int[] { mc.getHomeGoals(), mc.getAwayGoals() });
        }
        return new Result(label, played, mismatches, scripted, plain);
    }

    /** The screen's path: startWatch, the session's world ticked to the whistle, finishWatch (the day left alone). */
    private static void watch(Futtoboru app, boolean orders) {
        FuttoboruGameEngine engine = app.getGameEngine();
        FuttoboruGameEngine.WatchSession session = engine.startWatch();
        assertNotNull(session, "the match can be watched");
        EcsMatchEngine.Live live = session.watched().live();
        Club mine = app.getCurrentGame().getCurrentClub();
        Team side = mine.getId().equals(session.prepared().match().getAwayClubId()) ? Team.AWAY : Team.HOME;
        boolean chased = false;
        boolean kept = false;
        while (!live.finished()) {
            if (orders) {
                int minute = live.events().minuteOf(live.world().tickCount());
                int diff = live.homeGoals() - live.awayGoals();
                if (side == Team.AWAY) {
                    diff = -diff;
                }
                if (!chased && minute >= 60 && diff < 0) {
                    chased = true;
                    live.order(side, MatchCommand.Kind.INSTRUCTION, TeamInstruction.BACKS_UP.ordinal());
                }
                if (!kept && minute >= 75 && diff > 0) {
                    kept = true;
                    live.order(side, MatchCommand.Kind.INSTRUCTION, TeamInstruction.KEEP_TIGHT.ordinal());
                }
            }
            live.tick();
        }
        engine.finishWatch(session);
    }

    /** The match's played fields, compared whole between the two paths. */
    private static String record(Match m) {
        return String.join("|", String.valueOf(m.getHomeGoals()), String.valueOf(m.getAwayGoals()),
                String.valueOf(m.getHomeScorerIds()), String.valueOf(m.getAwayScorerIds()),
                String.valueOf(m.getHomeGoalMinutes()), String.valueOf(m.getAwayGoalMinutes()),
                String.valueOf(m.getEventLog()), String.valueOf(m.getStats()), String.valueOf(m.getOrders()),
                String.valueOf(m.getTickProfile()), String.valueOf(m.getAttendance()),
                Objects.toString(m.getExtraTime()));
    }

    private static boolean isLeague(Match m) {
        return m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH && !Boolean.TRUE.equals(m.getIsPlayed())
                && m.getHomeClubId() != null && m.getAwayClubId() != null;
    }

    /** The club's {@code index}-th League fixture made its next playable match, on its day, ECS world. */
    private static Match prepareTarget(SaveGame game, int index) {
        Club club = game.getCurrentClub();
        List<Match> list = new ArrayList<>(club.getScheduledMatches());
        list.sort(Comparator.comparing(Match::getMatchDateTime));
        List<Match> leagues = list.stream().filter(Cal65ScreenPath::isLeague).toList();
        if (index >= leagues.size()) {
            return null;
        }
        Match target = leagues.get(index);
        List<Match> earlier = new ArrayList<>(club.getScheduledMatches().stream().filter(m -> m != target
                && !Boolean.TRUE.equals(m.getIsPlayed()) && !m.getMatchDateTime().isAfter(target.getMatchDateTime()))
                .toList());
        Long home = target.getHomeClubId();
        Long away = target.getAwayClubId();
        for (Club c : game.getAllClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (m != target && !Boolean.TRUE.equals(m.getIsPlayed()) && m.getMatchDateTime() != null
                        && m.getMatchDateTime().toLocalDate().isBefore(target.getMatchDateTime().toLocalDate())
                        && !home.equals(m.getHomeClubId()) && !home.equals(m.getAwayClubId())
                        && !away.equals(m.getHomeClubId()) && !away.equals(m.getAwayClubId())) {
                    earlier.add(m);
                }
            }
        }
        for (Club c : game.getAllClubs()) {
            c.getScheduledMatches().removeIf(m -> earlier.stream().anyMatch(e -> e == m
                    || (e.getId() != null && e.getId().equals(m.getId()))));
        }
        game.setGameDate(target.getMatchDateTime().toLocalDate().atTime(10, 0));
        if (game.getScheduledMessages() != null) {
            game.getScheduledMessages().removeIf(m -> m != null && m.getScheduledDate() != null
                    && m.getScheduledDate().toLocalDate().isBefore(target.getMatchDateTime().toLocalDate()));
        }
        game.getWorld().put(WorldOptions.MATCH_ENGINE, MatchEngine.ECS);
        readLetters(game);
        return target;
    }

    private static void readLetters(SaveGame game) {
        for (Message m : game.getAllMessages()) {
            if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                m.setIsRead(true);
                m.setIsMandatory(false);
            }
        }
    }

    private static SaveGame load(Futtoboru app, String text) {
        LoadResult r = SaveCodec.decode(text);
        assertTrue(r.isLoaded(), r.toString());
        app.startLoadedGame(r.getGame());
        return r.getGame();
    }

    private static Match matchOf(SaveGame game, Long id) {
        for (Club c : game.getAllClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (id.equals(m.getId())) {
                    return m;
                }
            }
            if (c.getPlayedMatches() != null) {
                for (Match m : c.getPlayedMatches()) {
                    if (id.equals(m.getId())) {
                        return m;
                    }
                }
            }
        }
        throw new AssertionError("match " + id + " not found");
    }
}
