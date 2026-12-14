package com.rndmodgames.futtoboru.engine.report;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.cup.CupBracketManager;
import com.rndmodgames.futtoboru.engine.simulation.GoalMinutes;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * What a match report is written from (G-03): read from a played {@link Match} and the game, never stored. Old matches
 * (no goal minutes) and other clubs' matches give facts too.
 *
 * @param goals in minute order when {@code minutesKnown}, else the home goals then the away goals (minute 0)
 * @param competition the league's or cup's name, null for a friendly or when not found
 * @param round the cup round number (0 when not a cup match); {@code roundTies} the ties drawn in that round
 * @param ground the name of the ground played at (P2-14: a neutral venue, else the home club's), or null
 * @param attendance 0 when unknown
 * @param date null when unknown
 * @param play what the match's stored events add (E-17): weather, shots, saves, incidents; null when it has none
 * @param motm surname of the man of the match (F-06), null when unrated or unknown
 * @param competitionId ER65-01b: data id of the competition for scoped era reads, null for a friendly or unknown
 * @param homeCountry POL-01: data id of the home club's country, the era scope of a friendly; null when unknown
 */
public record MatchFacts(String matchKey, long seed, String home, String away, int homeGoals, int awayGoals,
        List<Goal> goals, boolean minutesKnown, int matchType, String competition, int round, int roundTies,
        boolean replay, boolean cupFinal, String ground, int attendance, LocalDate date, Play play, String motm,
        String competitionId, String homeCountry) {

    /** The facts without the home club's country (POL-01: a friendly then reads no country-scoped rule). */
    public MatchFacts(String matchKey, long seed, String home, String away, int homeGoals, int awayGoals,
            List<Goal> goals, boolean minutesKnown, int matchType, String competition, int round, int roundTies,
            boolean replay, boolean cupFinal, String ground, int attendance, LocalDate date, Play play, String motm,
            String competitionId) {
        this(matchKey, seed, home, away, homeGoals, awayGoals, goals, minutesKnown, matchType, competition, round,
                roundTies, replay, cupFinal, ground, attendance, date, play, motm, competitionId, null);
    }

    /** The facts without a competition data id (ER65-01b: era reads then take no competition scope). */
    public MatchFacts(String matchKey, long seed, String home, String away, int homeGoals, int awayGoals,
            List<Goal> goals, boolean minutesKnown, int matchType, String competition, int round, int roundTies,
            boolean replay, boolean cupFinal, String ground, int attendance, LocalDate date, Play play, String motm) {
        this(matchKey, seed, home, away, homeGoals, awayGoals, goals, minutesKnown, matchType, competition, round,
                roundTies, replay, cupFinal, ground, attendance, date, play, motm, null, null);
    }

    /** One goal: its minute (0 when unknown), its side and its scorer (null when not recorded). */
    public record Goal(int minute, boolean home, String scorer) {
    }

    /** Shots in the opening minutes that count as pressing from the kick-off. */
    static final int OPENING_MINUTES = 10;

    /**
     * E-17: the facts the ECS events add to a report.
     *
     * @param surface     {@code Surface.ordinal()} of the ground, -1 unknown
     * @param wetness     0..1
     * @param homeShots   shots by the home side
     * @param homeSaves   saves by the home keeper
     * @param homeKeeper  surname of the home man with the most saves (null when none or unknown)
     * @param openingHome home shots in the first {@link #OPENING_MINUTES} minutes
     * @param incidents   the notable incidents in match order (disputed goals, sendings-off, men carried off or
     *                    hurt, lace cuts, the woodwork struck, the ball grown heavy)
     */
    public record Play(int surface, double wetness, int homeShots, int awayShots, int homeSaves, int awaySaves,
            String homeKeeper, String awayKeeper, int openingHome, int openingAway, List<Incident> incidents) {
    }

    /**
     * One notable incident.
     *
     * @param home   the side it belongs to: the hurt, cut or sent-off man's; for a disputed goal the attacking side
     * @param name   the man's surname, null when unknown or none
     * @param detail INJURY: severity (2 passenger, 3 carried off); DISPUTED_GOAL: 1 when the goal stood; B-19
     *               OFFSIDE_APPEAL / FOUL (a decision the lean decided): 1 the home umpire's lean, 2 the crowd; WOODWORK:
     *               the FrameMember ordinal (2 the bar); HEAVY_BALL:
     *               the ball's mass in grams
     */
    public record Incident(MatchEventType type, int minute, boolean home, String name, int detail) {
    }

    /**
     * MATCH-05: a penalty kick as the report and the feed tell it.
     *
     * @param taker the taker's surname, null when unknown
     */
    public record Penalty(int minute, boolean home, String taker,
            com.rndmodgames.futtoboru.engine.simulation.PenaltyKicks.Result result) {
    }

    /** MATCH-05: the penalty kicks of a played match in minute order, empty when none (before the 1891 laws). */
    public static List<Penalty> penalties(SaveGame game, Match match) {
        List<Penalty> out = new ArrayList<>();
        Club homeClub = game.getClubById(match.getHomeClubId());
        Club awayClub = game.getClubById(match.getAwayClubId());
        for (com.rndmodgames.futtoboru.engine.simulation.PenaltyKicks.Kick k
                : com.rndmodgames.futtoboru.engine.simulation.PenaltyKicks.decode(match.getPenalties())) {
            Club own = k.home() ? homeClub : awayClub;
            Club other = k.home() ? awayClub : homeClub;
            out.add(new Penalty(k.minute(), k.home(), surname(game, k.takerId(), own, other), k.result()));
        }
        return Collections.unmodifiableList(out);
    }

    /** @return the facts of a played match of {@code game} */
    public static MatchFacts of(SaveGame game, Match match) {
        Club homeClub = game.getClubById(match.getHomeClubId());
        Club awayClub = game.getClubById(match.getAwayClubId());
        String home = homeClub != null && homeClub.getName() != null ? homeClub.getName() : "?";
        String away = awayClub != null && awayClub.getName() != null ? awayClub.getName() : "?";
        int hg = match.getHomeGoals() != null ? match.getHomeGoals() : 0;
        int ag = match.getAwayGoals() != null ? match.getAwayGoals() : 0;

        boolean known = GoalMinutes.hasMinutes(match);
        List<Goal> goals = new ArrayList<>();
        MatchEventLog events = MatchEvents.of(match);
        if (events != null && goalsFromEvents(goals, events, game, match, hg, ag)) {
            known = true;
        } else {
            goals.clear();
            addSide(goals, game, match, true, hg, known, homeClub, awayClub);
            addSide(goals, game, match, false, ag, known, homeClub, awayClub);
            if (known) {
                goals.sort((x, y) -> Integer.compare(x.minute(), y.minute()));
            }
        }

        int type = match.getMatchType() != null ? match.getMatchType() : Match.FRIENDLY_MATCH;
        String competition = null;
        int round = 0;
        int roundTies = 0;
        boolean replay = false;
        boolean cupFinal = false;
        if (type == Match.LEAGUE_MATCH) {
            League league = leagueOf(game, match);
            competition = league != null ? league.getName() : null;
        } else if (type == Match.CUP_MATCH) {
            Competition cup = cupOf(game, match);
            competition = cup != null ? cup.getName() : null;
            if (match.isTestMatch()) {
                competition = com.rndmodgames.localization.LanguageModLoader.getValue("test_match_name"); // LG-1892f
            }
            replay = isReplay(match);
            Match tie = replay ? matchById(game, match.getParentMatch1Id()) : match;
            if (tie == null) {
                tie = match;
            }
            cupFinal = new CupBracketManager(game).isBracketFinal(tie);
            round = match.getRound() != null ? match.getRound() : 0;
            roundTies = tiesInRound(game, match);
        }
        // P2-14: the ground played at: the match's neutral venue (a cup semi-final or final), else the home club's
        com.rndmodgames.futtoboru.data.Stadium venue =
                com.rndmodgames.futtoboru.engine.cup.NeutralVenues.stadiumOf(match, game);
        if (venue == null && homeClub != null) {
            venue = homeClub.getStadium();
        }
        String ground = venue != null ? venue.getName() : null;
        if (ground != null && ground.isBlank()) {
            ground = null;
        }
        int attendance = match.getAttendance() != null ? Math.max(0, match.getAttendance()) : 0;
        LocalDate date = match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null;
        long seed = game.getSeed() != null ? game.getSeed() : 0L;
        return new MatchFacts(key(match), seed, home, away, hg, ag, Collections.unmodifiableList(goals), known, type,
                competition, round, roundTies, replay, cupFinal, ground, attendance, date,
                events != null ? play(events, game, match) : null, motm(game, match),
                com.rndmodgames.futtoboru.engine.era.EraRules.competitionOf(game, match),
                com.rndmodgames.futtoboru.engine.era.EraRules.homeCountryOf(game, match));
    }

    /** F-06: the surname of the man of the match, null when the match has no ratings or he is unknown. */
    static String motm(SaveGame game, Match match) {
        MatchRatings r = MatchRatings.of(match);
        if (r == null || r.motm() < 0) {
            return null;
        }
        int n = com.rndmodgames.futtoboru.data.TeamShape.SLOTS;
        return MatchEvents.surname(game, match, MatchEvent.ref(r.motm() / n, r.motm() % n));
    }

    /**
     * E-17: the goals from the GOAL events, in match order, each with its minute and scorer (none for an own goal);
     * false when the log does not hold the match's goals.
     */
    private static boolean goalsFromEvents(List<Goal> goals, MatchEventLog events, SaveGame game, Match match,
            int hg, int ag) {
        int h = 0;
        int a = 0;
        for (MatchEvent e : events.of(MatchEventType.GOAL)) {
            boolean home = e.side() == Team.HOME;
            if (home) {
                h++;
            } else {
                a++;
            }
            String scorer = e.ownGoal() ? null : MatchEvents.surname(game, match, e.actor());
            goals.add(new Goal(e.minute(), home, scorer));
        }
        if (h == hg && a == ag) {
            return true;
        }
        // CUP65-04: extra time's goals (instant, after the ninety minutes) are the record's scorers and minutes, 91-120
        if (h <= hg && a <= ag && com.rndmodgames.futtoboru.engine.cup.ExtraTimeScore.played(match)) {
            Club homeClub = game.getClubById(match.getHomeClubId());
            Club awayClub = game.getClubById(match.getAwayClubId());
            for (com.rndmodgames.futtoboru.engine.cup.ExtraTimeScorers.Goal g
                    : com.rndmodgames.futtoboru.engine.cup.ExtraTimeScorers.of(match, h, a)) {
                goals.add(new Goal(g.minute(), g.home(), surname(game, g.scorerId(), g.home() ? homeClub : awayClub,
                        g.home() ? awayClub : homeClub)));
            }
            return goals.size() == hg + ag;
        }
        return false;
    }

    /** E-17: weather, shots, saves and incidents from the events. */
    static Play play(MatchEventLog events, SaveGame game, Match match) {
        int[] shots = new int[2];
        int[] saves = new int[2];
        int[] opening = new int[2];
        int[][] keeperSaves = new int[2][16];
        List<Incident> incidents = new ArrayList<>();
        boolean leanTold = false;
        for (MatchEvent e : events.events()) {
            int side = e.side() == null ? -1 : e.side().ordinal();
            switch (e.type()) {
                case SHOT:
                    if (side >= 0) {
                        shots[side]++;
                        if (e.minute() <= OPENING_MINUTES) {
                            opening[side]++;
                        }
                    }
                    break;
                case SAVE:
                    if (side >= 0) {
                        saves[side]++;
                        if (MatchEvent.refSlot(e.actor()) >= 0) {
                            keeperSaves[side][MatchEvent.refSlot(e.actor())]++;
                        }
                    }
                    break;
                case DISPUTED_GOAL:
                    if (e.side() != null) {
                        Team attackers = e.goalStood() == e.given() ? e.side() : e.side().other();
                        incidents.add(new Incident(e.type(), e.minute(), attackers == Team.HOME, null,
                                e.goalStood() ? 1 : 0));
                    }
                    break;
                case INJURY:
                    if (e.severity() >= MatchEvent.PASSENGER && e.side() != null) {
                        incidents.add(new Incident(e.type(), e.minute(), e.side() == Team.HOME,
                                MatchEvents.surname(game, match, e.actor()), e.severity()));
                    }
                    break;
                case LACE_CUT:
                case SENDING_OFF:
                    if (e.side() != null) {
                        incidents.add(new Incident(e.type(), e.minute(), e.side() == Team.HOME,
                                MatchEvents.surname(game, match, e.actor()), 0));
                    }
                    break;
                case WOODWORK: // EV-POST: detail = FrameMember ordinal (2 the bar)
                    if (e.side() != null) {
                        incidents.add(new Incident(e.type(), e.minute(), e.side() == Team.HOME,
                                e.actor() >= 0 ? MatchEvents.surname(game, match, e.actor()) : null, e.data()));
                    }
                    break;
                case HEAVY_BALL:
                    incidents.add(new Incident(e.type(), e.minute(), true, null, e.data()));
                    break;
                case OFFSIDE_APPEAL:
                case FOUL: // B-19 (MATCH_VOICES 5.1): the first decision the umpires' lean or the crowd decided
                    if (e.leanDecided() && !leanTold) {
                        leanTold = true;
                        if (!e.crowdSwayed() && e.flagLean()) {
                            // ENG-LINESMEN: a linesman's flag carried it, for his club: the side the decision favoured
                            boolean appealHome = e.type() == MatchEventType.FOUL ? e.side() == Team.AWAY
                                    : e.side() == Team.HOME;
                            incidents.add(new Incident(e.type(), e.minute(), appealHome == e.given(), null, 3));
                        } else {
                            incidents.add(new Incident(e.type(), e.minute(), true, null, e.crowdSwayed() ? 2 : 1));
                        }
                    }
                    break;
                default:
                    break;
            }
        }
        return new Play(events.surface(), events.wetness(), shots[0], shots[1], saves[0], saves[1],
                keeper(game, match, Team.HOME, keeperSaves[0]), keeper(game, match, Team.AWAY, keeperSaves[1]),
                opening[0], opening[1], Collections.unmodifiableList(incidents));
    }

    /** The surname of the man of {@code team} with the most saves (lowest slot on a tie), null when none. */
    private static String keeper(SaveGame game, Match match, Team team, int[] savesBySlot) {
        int best = -1;
        for (int s = 0; s < savesBySlot.length; s++) {
            if (savesBySlot[s] > 0 && (best < 0 || savesBySlot[s] > savesBySlot[best])) {
                best = s;
            }
        }
        return best < 0 ? null : MatchEvents.surname(game, match, MatchEvent.ref(team.ordinal(), best));
    }

    /** Number of ties (replays left out) of the match's round: its round name needs it. */
    static int tiesInRound(SaveGame game, Match match) {
        if (match.getCompetitionEditionId() == null || match.getRound() == null) {
            return 0;
        }
        int ties = 0;
        for (Match m : editionMatches(game, match.getCompetitionEditionId())) {
            if (match.getRound().equals(m.getRound()) && !isReplay(m)) {
                ties++;
            }
        }
        return ties;
    }

    /** The key a match's random streams are named by (the one {@code MatchSimulator} uses). */
    public static String key(Match match) {
        return match.getId() != null ? String.valueOf(match.getId())
                : match.getHomeClubId() + "-" + match.getAwayClubId() + "@" + match.getMatchDateTime();
    }

    private static void addSide(List<Goal> goals, SaveGame game, Match match, boolean home, int count, boolean known,
            Club homeClub, Club awayClub) {
        List<Long> scorers = home ? match.getHomeScorerIds() : match.getAwayScorerIds();
        List<Integer> minutes = home ? match.getHomeGoalMinutes() : match.getAwayGoalMinutes();
        Club own = home ? homeClub : awayClub;
        Club other = home ? awayClub : homeClub;
        for (int i = 0; i < count; i++) {
            Long id = scorers != null && i < scorers.size() ? scorers.get(i) : null;
            int minute = known && i < minutes.size() && minutes.get(i) != null ? minutes.get(i) : 0;
            goals.add(new Goal(minute, home, surname(game, id, own, other)));
        }
    }

    /** The scorer's surname: his club's players first, then every club, then the game's people. */
    private static String surname(SaveGame game, Long personId, Club own, Club other) {
        if (personId == null) {
            return null;
        }
        Person person = findIn(own, personId);
        if (person == null) {
            person = findIn(other, personId);
        }
        if (person == null && game.getAllClubs() != null) {
            for (Club club : game.getAllClubs()) {
                person = findIn(club, personId);
                if (person != null) {
                    break;
                }
            }
        }
        if (person == null && game.getAllPersons() != null) {
            for (Person p : game.getAllPersons()) {
                if (p != null && personId.equals(p.getId())) {
                    person = p;
                    break;
                }
            }
        }
        if (person == null) {
            return null;
        }
        if (person.getLastname() != null && !person.getLastname().isBlank()) {
            return person.getLastname().trim();
        }
        return person.getName() != null && !person.getName().isBlank() ? person.getName().trim() : null;
    }

    private static Person findIn(Club club, Long personId) {
        if (club == null || club.getPlayers() == null) {
            return null;
        }
        for (Player player : club.getPlayers()) {
            if (player != null && player.getPerson() != null && personId.equals(player.getPerson().getId())) {
                return player.getPerson();
            }
        }
        return null;
    }

    private static League leagueOf(SaveGame game, Match match) {
        if (game.getMainAuthority() == null || game.getMainAuthority().getLeagues() == null) {
            return null;
        }
        for (League league : com.rndmodgames.futtoboru.engine.season.Leagues.all(game)) {
            if (league == null || league.getLeagueClubs() == null) {
                continue;
            }
            boolean hasHome = false;
            boolean hasAway = false;
            for (Club club : league.getLeagueClubs()) {
                if (club != null && club.getId() != null) {
                    hasHome |= club.getId().equals(match.getHomeClubId());
                    hasAway |= club.getId().equals(match.getAwayClubId());
                }
            }
            if (hasHome && hasAway) {
                return league;
            }
        }
        return null;
    }

    private static Competition cupOf(SaveGame game, Match match) {
        if (match.getCompetitionId() == null || game.getAllCups() == null) {
            return null;
        }
        for (Competition cup : game.getAllCups()) {
            if (cup != null && match.getCompetitionId().equals(cup.getId())) {
                return cup;
            }
        }
        return null;
    }

    static boolean isReplay(Match m) {
        return m.getParentMatch1Id() != null && m.getBracketPath() != null && m.getBracketPath().endsWith("R");
    }

    private static Match matchById(SaveGame game, Long id) {
        if (id == null || game.getAllClubs() == null) {
            return null;
        }
        for (Club club : game.getAllClubs()) {
            if (club == null) {
                continue;
            }
            for (List<Match> list : java.util.Arrays.asList(club.getPlayedMatches(), club.getScheduledMatches())) {
                if (list == null) {
                    continue;
                }
                for (Match m : list) {
                    if (m != null && id.equals(m.getId())) {
                        return m;
                    }
                }
            }
        }
        return null;
    }

    private static List<Match> editionMatches(SaveGame game, Long editionId) {
        List<Match> out = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        if (game.getAllClubs() == null) {
            return out;
        }
        for (Club club : game.getAllClubs()) {
            if (club == null) {
                continue;
            }
            for (List<Match> list : java.util.Arrays.asList(club.getPlayedMatches(), club.getScheduledMatches())) {
                if (list == null) {
                    continue;
                }
                for (Match m : list) {
                    if (m != null && m.getId() != null && editionId.equals(m.getCompetitionEditionId())
                            && seen.add(m.getId())) {
                        out.add(m);
                    }
                }
            }
        }
        return out;
    }
}
