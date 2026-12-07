package com.rndmodgames.futtoboru.engine.foreign;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.newgame.Detail;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail;

/**
 * LD-10 (D73, docs/design/LEAGUE_DETAIL.md section 4): promotion across detail. A club that moves between levels of
 * different detail (the pyramid links, C2-07 {@code PyramidSeason}, applied through {@link Leagues#join}) changes
 * detail with its new league at the rollover, alone, by the same steps a whole league takes:
 * <ul>
 * <li>up into Quick/Full: {@link DetailMaterialiser#raiseToFull} for that club (Squads first when it came from
 * below; forks named by its new league);</li>
 * <li>up into Squads (from Scores or less): {@link DetailMaterialiser#materialise}, the one squads path;</li>
 * <li>down: {@link DetailMaterialiser#lowerLeague} for that club, the kept-men rule (the player's signed, sold and
 * watched men stay live).</li>
 * </ul>
 * A move between levels of the same detail does nothing, so an England-only career (all Full) is unchanged.
 */
public final class DetailCrossing {

    private DetailCrossing() {
    }

    /** what the crossing did to one club */
    public enum Step {
        NONE, SQUADS, FULL, LOWERED
    }

    /** what a crossing needs from the world: the seed, the data (stars), the Full step's world and the kept men */
    public record Env(RandomSource root, GameData data, DetailMaterialiser.FullWorld world,
            DetailMaterialiser.KeptMen kept) {

        /** the loaded game's: its root source, data, professions and dated staff posts, the player's club's men */
        public static Env live(SaveGame game, RandomSource root, LocalDate day) {
            DatabaseLoader db = DatabaseLoader.loadedOrNull();
            GameData data = db != null ? db.getGameData() : null;
            Club mine = game.getCurrentClub();
            return new Env(root, data, DetailMaterialiser.FullWorld.live(day, DetailCrossing::namesOf),
                    DetailMaterialiser.keptBy(game, mine != null ? mine.getId() : null));
        }
    }

    /**
     * One club moved from a league at {@code from} detail to {@code toLeague} at {@code to} detail.
     *
     * @param fromLeague the data id of the league it left (the dormant pool remembers it)
     * @param toLeague   the data id of the league it joined (the rises' forks are named by it)
     * @param season     the new season (its start year)
     */
    public static Step onMove(SaveGame game, Env env, Club club, String fromLeague, Detail from, String toLeague,
            Detail to, String season) {
        if (game == null || club == null || club.getDataId() == null || from == null || to == null
                || from.stars() == to.stars()) {
            return Step.NONE;
        }
        if (to.stars() > from.stars()) {
            if (to.canBePlayable()) {
                return DetailMaterialiser.raiseToFull(game, env.root(), env.data(), toLeague, season, from, to,
                        List.of(club), env.world()).isEmpty() ? Step.NONE : Step.FULL;
            }
            if (DetailMaterialiser.crossesUp(from, to)) {
                DetailMaterialiser.materialise(game, env.root(), env.data(), toLeague, season, club.getDataId(),
                        env.world().names().apply(club.getDataId()));
                return Step.SQUADS;
            }
            return Step.NONE;
        }
        if (!DetailMaterialiser.crossesDownFromFull(from, to) && !DetailMaterialiser.crossesDown(from, to)) {
            return Step.NONE; // Full to Quick, Names to Off: no records or squads change
        }
        DetailMaterialiser.lowerLeague(game, fromLeague, season, from, to, List.of(club), env.kept(), env.world());
        return Step.LOWERED;
    }

    /**
     * The rollover hook, called when {@code league}'s next season is made (after the pyramid moves are applied): each
     * club of it that played last season in another league of the game changes detail with its new league.
     *
     * @param detailOf a league's detail in this game ({@link LeagueDetail#of}); tests pass their own
     * @param env      the world, asked for only when a club crosses
     * @return the clubs that changed, with their step (empty when every level has the same detail)
     */
    public static List<Club> atRollover(SaveGame game, League league, int startYear, Function<League, Detail> detailOf,
            Supplier<Env> env) {
        List<Club> changed = new ArrayList<>();
        if (game == null || league == null || league.getLeagueClubs() == null) {
            return changed;
        }
        Detail to = detailOf.apply(league);
        if (to == null) {
            return changed;
        }
        String toId = Leagues.dataIdOf(game, league);
        String season = String.valueOf(startYear);
        Env made = null;
        for (Club club : new ArrayList<>(league.getLeagueClubs())) {
            League before = club == null ? null : leagueOf(game, club, league, startYear - 1);
            if (before == null) {
                continue;
            }
            Detail from = detailOf.apply(before);
            if (from == null || from.stars() == to.stars()) {
                continue; // same detail (every England-only move): nothing
            }
            if (made == null) {
                made = env.get(); // read the world only when a club crosses (never in an England-only career)
            }
            if (onMove(game, made, club, Leagues.dataIdOf(game, before), from, toId, to, season) != Step.NONE) {
                changed.add(club);
            }
        }
        return changed;
    }

    /** the live game's hook: {@link LeagueDetail#of} for each league, the game's own seed and the player's men */
    public static List<Club> atRollover(SaveGame game, League league, int startYear, RandomSource root,
            LocalDate day) {
        return atRollover(game, league, startYear, l -> LeagueDetail.of(game, l).detail(), () -> Env.live(game, root, day));
    }

    /** the other league of the game whose {@code year} edition listed the club, or null */
    static League leagueOf(SaveGame game, Club club, League not, int year) {
        for (League l : Leagues.all(game)) {
            if (l == not || l.getEditions() == null) {
                continue;
            }
            for (CompetitionEdition e : l.getEditions()) {
                if (e != null && e.getStartDate() != null && e.getStartDate().getYear() == year
                        && e.getParticipantClubsIds() != null && e.getParticipantClubsIds().contains(club.getId())) {
                    return l;
                }
            }
        }
        return null;
    }

    /** a club's name lists: its country's, England's when its country has too few */
    static AiSquads.Names namesOf(String clubDataId) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        Club club = db.getClubByDataId(clubDataId);
        Country country = club != null ? club.getCountry() : null;
        com.rndmodgames.futtoboru.system.generators.NamePool pool = db.getNamePool(country); // RG-1b (England's fallback)
        if (pool != null) {
            return AiSquads.Names.of(pool);
        }
        if (country == null || db.getFirstNames(country).size() < 2 || db.getLastNames(country).size() < 2) {
            country = db.getCountryByDataId("england");
        }
        return new AiSquads.Names(db.getFirstNames(country), db.getLastNames(country));
    }
}
