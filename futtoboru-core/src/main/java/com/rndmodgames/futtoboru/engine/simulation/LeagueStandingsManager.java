package com.rndmodgames.futtoboru.engine.simulation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker;
import com.rndmodgames.futtoboru.engine.era.TableRules;

/**
 * League Standings Manager v1.0
 * 
 * Manages league standings calculation and sorting based on competition rules.
 * Handles tie-breaking criteria including points, goal difference, goal average, etc.
 * 
 * @author Geomancer86
 */
public class LeagueStandingsManager {
    
    /**
     * Recalculate and sort league standings based on competition rules
     * 
     * @param league The league to calculate standings for
     * @return Sorted list of clubs (first place to last place)
     */
    public List<Club> calculateStandings(League league) {
        if (league == null || league.getLeagueClubs() == null) {
            return new ArrayList<>();
        }
        
        CompetitionRules rules = league.getRulesOrDefault();
        List<Club> clubs = new ArrayList<>(league.getLeagueClubs());
        
        // Remove null clubs
        clubs.removeIf(club -> club == null);
        
        // Create comparator based on rules
        Comparator<Club> comparator = createStandingsComparator(clubs, rules);
        
        // Sort clubs
        clubs.sort(comparator);
        
        return clubs;
    }
    
    /**
     * Create comparator for standings based on competition rules
     * 
     * @param allClubs All clubs in the league (needed for head-to-head calculations)
     * @param rules Competition rules to use
     * @return Comparator for sorting clubs
     */
    private Comparator<Club> createStandingsComparator(List<Club> allClubs, CompetitionRules rules) {
        Comparator<Club> comparator = null;
        
        for (TieBreaker breaker : rules.getTieBreakingOrder()) {
            Comparator<Club> nextComparator = getTieBreakerComparator(breaker, allClubs);
            
            if (comparator == null) {
                comparator = nextComparator;
            } else {
                comparator = comparator.thenComparing(nextComparator);
            }
        }
        
        // If no tie-breakers defined, use default
        if (comparator == null) {
            comparator = Comparator.comparing((Club c) -> c.getPoints() != null ? c.getPoints() : 0).reversed();
        }
        
        return comparator;
    }
    
    /**
     * Get comparator for a specific tie-breaking criterion
     * 
     * @param breaker The tie-breaking criterion
     * @param allClubs All clubs (for head-to-head calculations)
     * @return Comparator for that criterion
     */
    private Comparator<Club> getTieBreakerComparator(TieBreaker breaker, List<Club> allClubs) {
        switch (breaker) {
            case POINTS:
                return Comparator.comparing((Club c) -> c.getPoints() != null ? c.getPoints() : 0).reversed();
                
            case GOAL_DIFFERENCE:
                return Comparator.comparing((Club c) -> c.getGoalDifference() != null ? c.getGoalDifference() : 0).reversed();
                
            case GOAL_AVERAGE:
                return Comparator.comparing((Club c) -> calculateGoalAverage(c)).reversed();
                
            case GOALS_SCORED:
                return Comparator.comparing((Club c) -> c.getGoalsScored() != null ? c.getGoalsScored() : 0).reversed();
                
            case GOALS_CONCEDED:
                // Ascending order (fewer goals conceded is better)
                return Comparator.comparing((Club c) -> c.getGoalsConceded() != null ? c.getGoalsConceded() : 0);
                
            case WINS:
                return Comparator.comparing((Club c) -> c.getMatchesWon() != null ? c.getMatchesWon() : 0).reversed();

            case LOTS:
                // C2-06 placeholder: lots drawn in a fixed order (club id), so a table never depends on a draw
                return Comparator.comparing((Club c) -> c.getId() != null ? c.getId() : Long.MAX_VALUE);

            case HEAD_TO_HEAD_GOALS:
            case HEAD_TO_HEAD:
                // Complex: would need to compare head-to-head records between tied teams
                // For v1.0, fall back to alphabetical as head-to-head requires match history lookup
                // TODO: Implement proper head-to-head comparison in v1.1
                return Comparator.comparing((Club c) -> c.getName() != null ? c.getName() : "");
                
            case ALPHABETICAL:
            default:
                return Comparator.comparing((Club c) -> c.getName() != null ? c.getName() : "");
        }
    }
    
    /**
     * Calculate goal average (goals for / goals against)
     * Returns 0.0 if no goals conceded (perfect defense = very high average)
     * 
     * @param club The club to calculate goal average for
     * @return Goal average (goals for divided by goals against)
     */
    private double calculateGoalAverage(Club club) {
        int goalsFor = club.getGoalsScored() != null ? club.getGoalsScored() : 0;
        int goalsAgainst = club.getGoalsConceded() != null ? club.getGoalsConceded() : 0;
        
        if (goalsAgainst == 0) {
            // Perfect defense: return a very high number if goals scored, 0 if none
            return goalsFor > 0 ? Double.MAX_VALUE : 0.0;
        }
        
        return (double) goalsFor / (double) goalsAgainst;
    }

    /**
     * C2-06 {@code tableTie} hook: the clubs level on points across the line below {@code place} (1 = the title line,
     * between first and second) when {@code rules} say that line's tie is played off ({@link TableRules#decider});
     * empty when the table's order decides, the line has no club below it or the two clubs on it differ on points.
     * The decider itself (a neutral match, two legs) is C2-08's: this only names who plays it.
     *
     * @param standings the table in order (from {@link #calculateStandings})
     */
    public List<Club> tableTie(List<Club> standings, int place, TableRules rules, TableRules.Zone zone) {
        List<Club> out = new ArrayList<>();
        if (standings == null || rules == null || zone == null || !rules.decider(zone) || place < 1
                || place >= standings.size()) {
            return out;
        }
        int line = points(standings.get(place - 1));
        if (points(standings.get(place)) != line) {
            return out;
        }
        for (Club c : standings) {
            if (points(c) == line) {
                out.add(c);
            }
        }
        return out;
    }

    private static int points(Club c) {
        return c != null && c.getPoints() != null ? c.getPoints() : 0;
    }

    /**
     * Check if league season is complete (all matches played)
     * 
     * @param league The league to check
     * @return true if all matches in the league have been played
     */
    public boolean isLeagueComplete(League league) {
        return isLeagueComplete(league, null);
    }

    /**
     * RS-01: as {@link #isLeagueComplete(League)}, a division in sections on {@code now} (null: its first open
     * edition) being complete when every section has played its own round robin.
     */
    public boolean isLeagueComplete(League league, java.time.LocalDateTime now) {
        return isLeagueComplete(league, now, null);
    }

    /**
     * FIX-SECTION-VOTE (D31): as {@link #isLeagueComplete(League, java.time.LocalDateTime)}, the league's own fixtures
     * known by {@code competitionId} (the id its league matches carry; null: by the table's counts only, as before):
     * not complete while one of them is left to play this season, complete once all are played even when the count
     * is short, so a season never hangs on an orphan fixture or a club that joined after the fixtures were made.
     */
    public boolean isLeagueComplete(League league, java.time.LocalDateTime now, Long competitionId) {
        if (league == null || league.getLeagueClubs() == null) {
            return false;
        }
        Window window = competitionId != null ? Window.of(league, now, competitionId) : null;
        List<League> parts = com.rndmodgames.futtoboru.engine.season.LeagueSections.parts(league, now);
        if (!parts.isEmpty()) {
            for (League part : parts) {
                if (!isComplete(part, window)) {
                    return false;
                }
            }
            return true;
        }
        return isComplete(league, window);
    }

    /**
     * FIX-SECTION-VOTE (D31): the season being played, from its opening to the next season's (fixtures already drawn
     * for the next season are not this one's), and today: an unplayed fixture dated before today is never played.
     */
    record Window(java.time.LocalDateTime from, java.time.LocalDateTime to, java.time.LocalDateTime now,
            Long competitionId) {

        static Window of(League league, java.time.LocalDateTime now, Long competitionId) {
            com.rndmodgames.futtoboru.data.CompetitionEdition e =
                    com.rndmodgames.futtoboru.engine.season.LeagueSections.playing(league, now);
            if (e == null) {
                return null;
            }
            java.time.LocalDateTime from = e.getStartDate();
            java.time.LocalDateTime to = null;
            for (com.rndmodgames.futtoboru.data.CompetitionEdition other : league.getEditions()) {
                if (other != null && other != e && other.getStartDate() != null && from != null
                        && other.getStartDate().isAfter(from) && (to == null || other.getStartDate().isBefore(to))) {
                    to = other.getStartDate();
                }
            }
            return new Window(from, to, now, competitionId);
        }

        boolean holds(java.time.LocalDateTime day) {
            return day == null || ((from == null || !day.isBefore(from)) && (to == null || day.isBefore(to)));
        }
    }

    /**
     * One table's completion: every club has played its round robin (by the clubs listed now) and, when the season
     * is known ({@code window}), no fixture between two of its clubs is left to play; or, the clubs' own fixtures
     * being all played, the season is over even when the count is short (a club that joined after the fixtures were
     * made, or a fixture expunged): a season never hangs on an orphan fixture (FIX-SECTION-VOTE, D31).
     */
    private boolean isComplete(League league, Window window) {
        CompetitionRules rules = league.getRulesOrDefault();
        int numberOfClubs = league.getLeagueClubs().size();
        
        if (numberOfClubs < 2) {
            return false; // Need at least 2 clubs for a league
        }
        
        // Calculate expected matches per club based on format
        int expectedMatchesPerClub;
        if (rules.getMatchFormat() == CompetitionRules.MatchFormat.DOUBLE_ROUND_ROBIN) {
            // Each club plays each other club twice (home and away)
            expectedMatchesPerClub = (numberOfClubs - 1) * 2;
        } else {
            // Single round-robin: each club plays each other club once
            expectedMatchesPerClub = numberOfClubs - 1;
        }
        
        // Check if all clubs have played expected number of matches
        boolean counted = true;
        for (Club club : league.getLeagueClubs()) {
            if (club == null) continue;
            
            int matchesPlayed = club.getMatchesPlayed() != null ? club.getMatchesPlayed() : 0;
            if (matchesPlayed < expectedMatchesPerClub) {
                counted = false;
                break;
            }
        }
        if (window == null) {
            return counted;
        }
        java.util.Set<Long> members = new java.util.HashSet<>();
        for (Club c : league.getLeagueClubs()) {
            if (c != null && c.getId() != null) {
                members.add(c.getId());
            }
        }
        boolean played = false;
        for (Club club : league.getLeagueClubs()) {
            if (club == null) {
                continue;
            }
            for (com.rndmodgames.futtoboru.data.Match m : nn(club.getScheduledMatches())) {
                if (between(m, club, members, window) && !Boolean.TRUE.equals(m.getIsPlayed()) && window.holds(m.getMatchDateTime())
                        && (window.now() == null || m.getMatchDateTime() == null
                                || !m.getMatchDateTime().toLocalDate().isBefore(window.now().toLocalDate()))) {
                    return false; // still to be played this season
                }
            }
            if (!played) {
                for (com.rndmodgames.futtoboru.data.Match m : nn(club.getPlayedMatches())) {
                    if (between(m, club, members, window) && Boolean.TRUE.equals(m.getIsPlayed())
                            && m.getMatchDateTime() != null && window.holds(m.getMatchDateTime())) {
                        played = true;
                        break;
                    }
                }
            }
        }
        return counted || played;
    }

    /** a league match of the window's competition between {@code club} and another of {@code members} */
    private static boolean between(com.rndmodgames.futtoboru.data.Match m, Club club, java.util.Set<Long> members,
            Window window) {
        if (m == null || m.getMatchType() == null || m.getMatchType() != com.rndmodgames.futtoboru.data.Match.LEAGUE_MATCH
                || !window.competitionId().equals(m.getCompetitionId())) {
            return false;
        }
        Long id = club.getId();
        Long other = id != null && id.equals(m.getHomeClubId()) ? m.getAwayClubId()
                : id != null && id.equals(m.getAwayClubId()) ? m.getHomeClubId() : null;
        return other != null && members.contains(other);
    }

    private static List<com.rndmodgames.futtoboru.data.Match> nn(List<com.rndmodgames.futtoboru.data.Match> l) {
        return l == null ? List.of() : l;
    }
    
    /**
     * Get the champion of the league (first place club)
     * 
     * @param league The league
     * @return The champion club, or null if league is incomplete or empty
     */
    public Club getChampion(League league) {
        if (league == null || !isLeagueComplete(league)) {
            return null;
        }
        
        List<Club> standings = calculateStandings(league);
        if (standings.isEmpty()) {
            return null;
        }
        
        return standings.get(0);
    }
}




