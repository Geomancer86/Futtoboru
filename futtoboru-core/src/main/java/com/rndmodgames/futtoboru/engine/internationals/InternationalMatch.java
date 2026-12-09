package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.InstantMatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.engine.simulation.MatchFixture;
import com.rndmodgames.futtoboru.engine.simulation.MatchOutcome;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * NAT-06 (D88): plays one international on the game's engine (ECS by default, the instant result when the world
 * plays it) through two {@link NationalStandIn} clubs made for the match alone. Nothing is written to the save: the
 * stand-ins are never added to it and are emptied after the whistle, no injury is rolled (NAT-07 decides what an
 * international does to the men), and the score, scorers and minutes come back as a {@link Result} that the caller
 * records (a {@link Tournament.Played} through {@link Result#toPlayed}). The match draws only from its own stream,
 * {@code root.fork("match:intl:" + key)}, so no club match's draws move.
 */
public final class InternationalMatch {

    /** Placeholder (D30): the kick-off time of an international whose data names only the day. */
    static final LocalTime KICK_OFF = LocalTime.of(15, 0);

    private InternationalMatch() {
    }

    /** One side: country data id, name shown (null: the country id), the selectors' squad, its tactic (null: era). */
    public record Side(String country, String name, NationalSelection.Squad squad, Tactic tactic) {
    }

    /** What the match decided: country ids, goals, scorers (person ids) and their minutes, and the engine that played. */
    public record Result(String key, String home, String away, int homeGoals, int awayGoals, List<Long> homeScorerIds,
            List<Long> awayScorerIds, List<Integer> homeGoalMinutes, List<Integer> awayGoalMinutes, String engine) {

        /** The winner's country id, null for a draw. */
        public String winner() {
            return homeGoals > awayGoals ? home : awayGoals > homeGoals ? away : null;
        }

        /** As a tournament's played match (90 minutes, no extra time): what the paper and the views read today. */
        public Tournament.Played toPlayed(Tournament.Fixture fixture) {
            return new Tournament.Played(fixture, home, away, homeGoals, awayGoals, homeGoals, awayGoals, false, false,
                    false, winner());
        }
    }

    /** A Home Championship (or any {@link CallUps.Fixture}) match on its day, on its named ground. */
    public static Result play(SaveGame game, RandomSource root, MatchEngine engine, CallUps.Fixture f,
            NationalSelection.Squad home, NationalSelection.Squad away) {
        return play(game, root, engine, f.id(), f.date().atTime(KICK_OFF),
                new Side(f.home(), CallUps.countryName(f.home()), home, null),
                new Side(f.away(), CallUps.countryName(f.away()), away, null), f.venue(), false);
    }

    /** NAT-13: as above, each side with its manager's tactic (null: the era's committee pick). */
    public static Result play(SaveGame game, RandomSource root, MatchEngine engine, CallUps.Fixture f,
            NationalSelection.Squad home, NationalSelection.Squad away, Tactic homeTactic, Tactic awayTactic) {
        return play(game, root, engine, f.id(), f.date().atTime(KICK_OFF),
                new Side(f.home(), CallUps.countryName(f.home()), home, homeTactic),
                new Side(f.away(), CallUps.countryName(f.away()), away, awayTactic), f.venue(), false);
    }

    /**
     * @param engine  the engine to play on; null for the game's ({@link MatchEngines#forGame})
     * @param key     the match's stable key (the fixture's data id)
     * @param venue   the ground's data id (null: none known); the home side's ground, or a neutral one when
     *                {@code neutral}
     */
    public static Result play(SaveGame game, RandomSource root, MatchEngine engine, String key, LocalDateTime kickOff,
            Side home, Side away, String venue, boolean neutral) {
        MatchEngine e = engine != null ? engine : MatchEngines.forGame(game);
        Staged staged = stage(game, root, key, kickOff, home, away, venue, neutral);
        try {
            MatchOutcome o = play(e, staged.fixture(), root, "match:" + staged.fixture().matchKey());
            return resultOf(key, home.country(), away.country(), o, e.id());
        } finally {
            staged.vanish();
        }
    }

    /** What the engine decided, as a {@link Result} (the key, the two country ids and the engine that played). */
    public static Result resultOf(String key, String home, String away, MatchOutcome o, String engineId) {
        return new Result(key, home, away, o.homeGoals(), o.awayGoals(), List.copyOf(o.homeScorerIds()),
                List.copyOf(o.awayScorerIds()),
                o.homeGoalMinutes() != null ? List.copyOf(o.homeGoalMinutes()) : List.of(),
                o.awayGoalMinutes() != null ? List.copyOf(o.awayGoalMinutes()) : List.of(), engineId);
    }

    /** NAT-19: a match made ready: the two stand-in clubs and the fixture, to play now or to watch; {@link #vanish} after. */
    public record Staged(Club home, Club away, MatchFixture fixture) {

        /** The stand-ins hold no men and no sheet after the match: nothing can reach them again. */
        public void vanish() {
            InternationalMatch.vanish(home);
            InternationalMatch.vanish(away);
        }
    }

    /** The two stand-ins and the fixture of a match (nothing is played or written). */
    public static Staged stage(SaveGame game, RandomSource root, String key, LocalDateTime kickOff, Side home, Side away,
            String venue, boolean neutral) {
        Stadium ground = ground(venue);
        Club h = NationalStandIn.of(home.country(), country(home.country()), home.name(), home.squad(), home.tactic(),
                neutral ? null : ground, kickOff);
        Club a = NationalStandIn.of(away.country(), country(away.country()), away.name(), away.squad(), away.tactic(),
                null, kickOff);
        String matchKey = "intl:" + key;
        String groundKey = venue != null && !venue.isBlank() ? venue : "intl:" + home.country();
        MatchWeather weather = MatchWeather.of(root, kickOff != null ? kickOff.toLocalDate() : null, groundKey);
        MatchFixture fixture = new MatchFixture(matchKey, h, a, kickOff, weather, neutral, h.getTeamSheet().copy(),
                a.getTeamSheet().copy(), List.of(), List.of(), InjuryRules.current(), null, null, 0)
                .withAnachronism(WorldOptions.anachronism(game)).withVenue(neutral ? venue : null);
        return new Staged(h, a, fixture);
    }

    /** The engine's outcome; a match the ECS engine cannot play is played by the instant result on the same stream. */
    private static MatchOutcome play(MatchEngine engine, MatchFixture fixture, RandomSource root, String stream) {
        if (engine instanceof InstantMatchEngine) {
            return engine.play(fixture, root.fork(stream));
        }
        try {
            return engine.play(fixture, root.fork(stream));
        } catch (RuntimeException | AssertionError | StackOverflowError ex) {
            Log.warn(Log.ENGINE_MATCH, "InternationalMatch", "Engine " + engine.id() + " failed on international "
                    + fixture.matchKey() + " (" + ex + "), playing the instant result");
            return new InstantMatchEngine().play(fixture, root.fork(stream));
        }
    }

    /** The stand-in holds no men and no sheet after the match: nothing can reach it again. */
    static void vanish(Club standIn) {
        standIn.setPlayers(new java.util.ArrayList<>());
        standIn.setTeamSheet(null);
        standIn.setStadium(null);
    }

    private static Stadium ground(String venue) {
        if (venue == null || venue.isBlank()) {
            return null;
        }
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        try {
            return db != null ? db.getGroundByDataId(venue) : null;
        } catch (RuntimeException noGrounds) {
            return null;
        }
    }

    private static Country country(String id) {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        try {
            return db != null ? db.getCountryByDataId(id) : null;
        } catch (RuntimeException noCountries) {
            return null;
        }
    }
}
