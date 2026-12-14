package com.rndmodgames.futtoboru.engine.finances;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.engine.club.ClubStature;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * CAL-GATE88-B (D31): a club's own League crowd as club state, carried from season to season. A start season may give
 * it from data (a squad's {@code leagueCrowdAverage}: the 1888-89 founders' fit to their gate means, the 1965-66 sourced
 * averages); every season rollover then moves it by the season's place, a title and the club's stature, and the level it
 * was carried at is kept so a promotion or relegation moves it by {@link ClubEconomy#CARRIED_LEVEL_STEP}. A season whose
 * economy row has a crowd curve or {@code leagueCrowdCarry} reads it ({@link ClubEconomy#leagueCrowdOf}); a club of such
 * a season with none of its own (a newly elected club) starts from {@link #newcomer}: its league's carried crowds, by
 * its stature, never above its ground's sale. Before it the 1888-89 crowds fell back to the ground's share (about 58%)
 * at the first season turn, about twice the fitted crowds. Every club alike; no dice.
 */
public final class CarriedCrowd {

    /** the move a season's place makes, top (+) to bottom (-) (placeholder, D30) */
    public static final double FORM_SWING = 0.08;
    /** the lift a title adds on top of first place (placeholder, D30) */
    public static final double TITLE_LIFT = 0.06;
    /** the move per point of stature gained or lost at the rollover (placeholder, D30) */
    public static final double STATURE_PULL = 0.02;
    /** one season's move is held between these factors (placeholder, D30) */
    public static final double MOVE_MIN = 0.8;
    public static final double MOVE_MAX = 1.25;
    /** a newcomer of the smallest stature starts at this share of its league's middle crowd (placeholder, D30) */
    public static final double NEWCOMER_MIN = 0.5;

    private CarriedCrowd() {
    }

    /**
     * The League crowd {@code club} draws at a division of {@code level} under {@code economy}: its own carried crowd or
     * its members' curve ({@link ClubEconomy#leagueCrowdOf}); in a row that carries crowds, a club with neither starts
     * from {@link #newcomer}. 0 = the older rule (the ground's share) stands.
     */
    public static double of(SaveGame game, Club club, ClubEconomy economy, int level) {
        if (club == null || economy == null) {
            return 0;
        }
        double own = economy.leagueCrowdOf(club, level);
        if (own > 0 || !economy.carriesCrowd()) {
            return own;
        }
        return newcomer(game, club);
    }

    /**
     * A club without a crowd of its own in a league whose members mostly carry one: the middle (median) of their crowds
     * at the league's level, times its stature against theirs (between {@link #NEWCOMER_MIN} and 1: a newcomer never
     * starts above the middle), never above what its ground sells. 0 when its league has no such majority (a league
     * whose clubs keep the ground's share, as the Alliance or Scotland of the 1890s).
     */
    public static double newcomer(SaveGame game, Club club) {
        League league = game != null && club != null ? Leagues.of(game, club) : null;
        if (league == null || league.getLeagueClubs() == null) {
            return 0;
        }
        int level = Leagues.effectiveLevelOf(game, league);
        List<Double> crowds = new ArrayList<>();
        List<Double> statures = new ArrayList<>();
        int members = 0;
        for (Club peer : league.getLeagueClubs()) {
            if (peer == null || peer == club || (club.getId() != null && club.getId().equals(peer.getId()))) {
                continue;
            }
            members++;
            double c = ClubEconomy.carriedAt(peer, level);
            if (c > 0) {
                crowds.add(c);
                statures.add(ClubStature.points(peer));
            }
        }
        if (crowds.isEmpty() || crowds.size() * 2 < members) {
            return 0;
        }
        double middle = median(crowds);
        double peerStature = median(statures);
        double factor = peerStature > 0 ? ClubStature.points(club) / peerStature : 1.0;
        double crowd = middle * Math.max(NEWCOMER_MIN, Math.min(1.0, factor));
        if (club.getStadium() != null && club.getStadium().getCapacity() != null && club.getStadium().getCapacity() > 0) {
            crowd = Math.min(crowd, LeagueGate.expectedSale(club.getStadium().getCapacity()));
        }
        return crowd;
    }

    /**
     * One season's move of a carried crowd: {@link #FORM_SWING} from the top place (+) to the bottom (-), {@link
     * #TITLE_LIFT} more for the champions, {@link #STATURE_PULL} a point of stature moved; held between {@link
     * #MOVE_MIN} and {@link #MOVE_MAX}. {@code place} 1 = top of {@code size}.
     */
    public static double moved(double crowd, int place, int size, boolean champion, double statureDelta) {
        double frac = size <= 1 ? 1 : Math.max(0, Math.min(1, (double) (size - place) / (size - 1)));
        double f = (1 + FORM_SWING * (2 * frac - 1)) * (champion ? 1 + TITLE_LIFT : 1) * (1 + STATURE_PULL * statureDelta);
        return crowd * Math.max(MOVE_MIN, Math.min(MOVE_MAX, f));
    }

    /**
     * At the rollover of {@code season} (the season that ended), after the stature moved ({@code stature}: each club's
     * change): every club with a crowd of its own that finished a league season moves it ({@link #moved}) and keeps the
     * level it played at; a club with none whose next season's row carries crowds gets its {@link #newcomer} figure at
     * its present level. A club that played no league season keeps its crowd.
     */
    public static void rollover(SaveGame game, int season, List<ClubStature.Change> stature) {
        if (game == null || game.getAllClubs() == null) {
            return;
        }
        Map<Long, Double> moves = new HashMap<>();
        if (stature != null) {
            for (ClubStature.Change c : stature) {
                if (c != null && c.club() != null && c.club().getId() != null) {
                    moves.put(c.club().getId(), c.after() - c.before());
                }
            }
        }
        // newcomers read their league's crowds as they stood before this rollover moved them
        Map<Club, Double> newcomers = new java.util.LinkedHashMap<>();
        Set<Long> seen = new HashSet<>();
        List<Club> clubs = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            if (c != null && (c.getId() == null || seen.add(c.getId()))) {
                clubs.add(c);
            }
        }
        for (Club club : clubs) {
            if (club.getLeagueCrowdAverage() != null && club.getLeagueCrowdAverage() > 0) {
                continue;
            }
            ClubEconomy next = ClubEconomies.ofSeason(club, season + 1, ContractManager.standingOf(game, club, season + 1));
            double n = next.carriesCrowd() && next.leagueCrowd(club.getSubscriptions(), 1) <= 0 ? newcomer(game, club) : 0;
            if (n > 0) {
                newcomers.put(club, n);
            }
        }
        for (Club club : clubs) {
            if (club.getLeagueCrowdAverage() == null || club.getLeagueCrowdAverage() <= 0) {
                continue;
            }
            Played p = played(game, club, season);
            if (p == null) {
                continue;
            }
            double now = ClubEconomy.carriedAt(club, p.level());
            double statureDelta = club.getId() != null ? moves.getOrDefault(club.getId(), 0.0) : 0.0;
            club.setLeagueCrowdAverage((int) Math.round(moved(now, p.place(), p.size(), p.champion(), statureDelta)));
            club.setLeagueCrowdLevel(p.level());
        }
        for (Map.Entry<Club, Double> e : newcomers.entrySet()) {
            Club club = e.getKey();
            League league = Leagues.of(game, club);
            club.setLeagueCrowdAverage((int) Math.round(e.getValue()));
            club.setLeagueCrowdLevel(league != null ? Leagues.effectiveLevelOf(game, league) : null);
        }
    }

    /** a club's finish in a league season: place of size, champions, and the league's effective level */
    record Played(int place, int size, boolean champion, int level) {
    }

    /** the league season of {@code season} {@code club} finished (any league that has its final row), else null */
    static Played played(SaveGame game, Club club, int season) {
        if (club.getId() == null) {
            return null;
        }
        for (League league : Leagues.all(game)) {
            if (league.getEditions() == null) {
                continue;
            }
            for (CompetitionEdition e : league.getEditions()) {
                if (e == null || e.getStartDate() == null || e.getFinalStandings() == null
                        || CommitteeManager.footballYear(e.getStartDate()) != season) {
                    continue;
                }
                for (LeagueStandingRow row : e.getFinalStandings()) {
                    if (row != null && club.getId().equals(row.getClubId()) && row.getPosition() != null) {
                        return new Played(row.getPosition(), e.getFinalStandings().size(),
                                club.getId().equals(e.getChampionsId()), Leagues.effectiveLevelOf(game, league));
                    }
                }
            }
        }
        return null;
    }

    private static double median(List<Double> xs) {
        List<Double> s = new ArrayList<>(xs);
        s.sort(Double::compare);
        int n = s.size();
        return n % 2 == 1 ? s.get(n / 2) : (s.get(n / 2 - 1) + s.get(n / 2)) / 2.0;
    }
}
