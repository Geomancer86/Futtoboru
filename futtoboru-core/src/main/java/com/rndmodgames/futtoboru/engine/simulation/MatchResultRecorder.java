package com.rndmodgames.futtoboru.engine.simulation;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.cup.CupBracketManager;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.Log;

/**
 * The single match-result path (P2-2).
 *
 * {@link MatchSimulator#simulateMatch(Match)} only decides the result and writes it into the {@link Match}
 * (goals, scorers, attendance). Everything that follows from a result goes through {@link #record(Match)}:
 * league table (played, won, drawn, lost, goals, points from the league rules), cup advancement / replays /
 * completion, moving the match to both clubs' played lists and the result message.
 *
 * {@link #play(Match, MatchSimulator)} is the one entry point used for every match (the player's match and the
 * day's other matches): it refuses league matches while a mandatory draw message is pending.
 */
public class MatchResultRecorder {

    private final Futtoboru gameInstance;
    private final MessageManager messageManager;

    public MatchResultRecorder(Futtoboru gameInstance, MessageManager messageManager) {
        this.gameInstance = gameInstance;
        this.messageManager = messageManager;
    }

    private SaveGame game() {
        return gameInstance.getCurrentGame();
    }

    /**
     * True when a mandatory, unread draw message (league, cup or fixture draw) is delivered or scheduled.
     * League matches must not be played until the draw has been shown on the draw screen.
     */
    public static boolean hasMandatoryDrawBlocker(SaveGame game) {
        if (game == null) {
            return false;
        }
        if (game.getAllMessages() != null) {
            for (Message message : game.getAllMessages()) {
                if (message == null) {
                    continue;
                }
                boolean isMandatory = message.getIsMandatory() != null && message.getIsMandatory();
                boolean isUnread = message.getIsRead() == null || !message.getIsRead();
                boolean isNotDeleted = message.getIsDeleted() == null || !message.getIsDeleted();
                if (isMandatory && isUnread && isNotDeleted && isDrawMessage(message)) {
                    return true;
                }
            }
        }
        // Scheduled (not yet delivered) mandatory draws block too, whatever their date
        if (game.getScheduledMessages() != null) {
            for (Message message : game.getScheduledMessages()) {
                if (message != null && message.getIsMandatory() != null && message.getIsMandatory()
                        && isDrawMessage(message)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isDrawMessage(Message message) {
        String type = message.getMessageType();
        return "LEAGUE_DRAW".equals(type) || "CUP_DRAW".equals(type) || "FIXTURE_DRAW".equals(type);
    }

    /**
     * True when the match can be played now: both clubs known, not played yet, and (for a league match)
     * no mandatory draw message pending.
     */
    public boolean isPlayable(Match match) {
        if (match == null || match.getHomeClubId() == null || match.getAwayClubId() == null) {
            return false;
        }
        if (match.getIsPlayed() != null && match.getIsPlayed()) {
            return false;
        }
        if (isLeagueMatch(match) && hasMandatoryDrawBlocker(game())) {
            Log.info(Log.ENGINE_MATCH, "MatchResultRecorder",
                "Not playing league match " + match.getId() + ": a mandatory draw message is pending");
            return false;
        }
        return true;
    }

    /**
     * Simulate and record one match: the one result path for every match.
     *
     * @return true if the match was played and recorded
     */
    public boolean play(Match match, MatchSimulator simulator) {
        if (!isPlayable(match)) {
            return false;
        }
        if (!simulator.simulateMatch(match)) {
            Log.error(Log.ENGINE_MATCH, "MatchResultRecorder",
                "Failed to simulate match " + match.getId());
            return false;
        }
        record(match);
        return true;
    }

    /**
     * Apply a played match to the game state. Recording the same match twice has no effect
     * (a match already in both clubs' played lists is not counted again).
     */
    public void record(Match match) {
        if (match == null || match.getIsPlayed() == null || !match.getIsPlayed()
                || match.getHomeGoals() == null || match.getAwayGoals() == null) {
            return;
        }
        SaveGame game = game();
        Club homeClub = game.getClubById(match.getHomeClubId());
        Club awayClub = game.getClubById(match.getAwayClubId());
        if (homeClub == null || awayClub == null) {
            Log.error(Log.ENGINE_MATCH, "MatchResultRecorder",
                "Cannot record match " + match.getId() + ": club not found");
            return;
        }
        if (isRecorded(match, homeClub) && isRecorded(match, awayClub)) {
            return; // already recorded
        }
        // ENG-DARKSTOP: stopped for bad light before the competition lets the score stand: it does not count, the
        // fixture is replayed (every club alike; the player's club gets the why letter)
        if (DarkStops.replayDue(game, match)) {
            // POL-DARKGATE: the stopped meeting's gate, read before the void clears the crowd; the home club chooses
            com.rndmodgames.futtoboru.data.DarkGate gate =
                    com.rndmodgames.futtoboru.engine.finances.DarkGates.snapshot(match, homeClub);
            java.time.LocalDate stopDay = match.getMatchDateTime().toLocalDate();
            DarkStops.voidAndReplay(game, match, homeClub, awayClub,
                    messageManager != null ? messageManager::deliverMessage : null);
            com.rndmodgames.futtoboru.engine.finances.DarkGates.open(game, match, homeClub, gate, stopDay,
                    messageManager);
            return;
        }

        // PT-C02b: why it went so, for both sides, read from the frozen sheets before injuries and condition change
        com.rndmodgames.futtoboru.engine.report.MatchWhy.store(match, homeClub, awayClub);

        updateLeagueTable(match, homeClub, awayClub);

        boolean cup = match.getMatchType() != null && match.getMatchType() == Match.CUP_MATCH
                && match.getCompetitionEditionId() != null;
        com.rndmodgames.futtoboru.data.CompetitionEdition cupEdition = cup ? cupEdition(game, match) : null;
        Long championBefore = cupEdition != null ? cupEdition.getChampionsId() : null;
        if (cup && com.rndmodgames.futtoboru.engine.cup.CupGroupStage.isSectionMatch(match)) {
            // SLC-65: a section match counts in its section's table; no winner to advance, never replayed
            com.rndmodgames.futtoboru.engine.cup.CupGroupStage.record(game, cupOf(game, cupEdition), cupEdition, match);
        } else if (cup) {
            Match next = new CupBracketManager(game, gameInstance).advanceWinner(match);
            Log.info(Log.ENGINE_CUP, "MatchResultRecorder",
                "Cup match " + match.getBracketPath() + " recorded"
                + (next != null ? ", winner goes to " + next.getBracketPath() : ""));
        }

        moveToPlayed(match, homeClub);
        moveToPlayed(match, awayClub);
        wearTurf(match, homeClub);
        // TAC-10: the tactics ledger takes the match, before cohesion moves (data only, no draw: results unchanged)
        com.rndmodgames.futtoboru.engine.report.TacticLedger.afterMatch(game, match,
                com.rndmodgames.futtoboru.engine.report.TacticLedger.weatherOf(Futtoboru.randomOf(gameInstance), match,
                        homeClub));
        // GP-05a: results per shape and book, both clubs (data only)
        com.rndmodgames.futtoboru.engine.report.ShapeRecords.afterMatch(game, match);
        // TAC66-18: results per instruction step, both clubs (data only)
        com.rndmodgames.futtoboru.engine.report.StepRecords.afterMatch(game, match);
        // TAC-07: both sides' men learn each other (data only, no draw: results unchanged)
        com.rndmodgames.futtoboru.engine.team.Cohesion.afterMatch(game, match);
        // TAC-06: both clubs learn the tactics they played, by minutes in force (data only, no draw)
        com.rndmodgames.futtoboru.engine.team.Familiarity.afterMatch(game, match);
        // AN-02: both clubs' record books, and the secretary's cups
        com.rndmodgames.futtoboru.engine.records.RecordBook.afterMatch(game, match, messageManager);
        if (cupEdition != null && championBefore == null && cupEdition.getChampionsId() != null) {
            com.rndmodgames.futtoboru.engine.records.Career.cupWon(game, game.getClubById(cupEdition.getChampionsId()));
            com.rndmodgames.futtoboru.engine.career.Honours.cupWon(game, game.getClubById(cupEdition.getChampionsId())); // CAREER-10, every club's man
        }
        // A-01: a later cup round is listed by every entrant until its clubs are known (AuthorityManager
        // generateCupDraw); once played it leaves every list, not only its two clubs'
        for (Club other : game.getAllClubs()) {
            if (other != null && other != homeClub && other != awayClub && other.getScheduledMatches() != null) {
                other.getScheduledMatches().removeIf(m -> m == match
                        || (m != null && m.getId() != null && m.getId().equals(match.getId())));
            }
        }

        // G-13: the visitors of a friendly get their guarantee or share of the gate (booked once, on the match)
        com.rndmodgames.futtoboru.engine.finances.FriendlyGuarantee.book(game, match, homeClub, awayClub);
        // SUB-06: a man named as substitute who did not come on is paid his fee (both clubs, D31; none before 1965)
        com.rndmodgames.futtoboru.engine.finances.SubstituteFees.book(match, homeClub, awayClub);
        // SUB-06: the first substitute in the country's game, and a club's first, are news (once each)
        com.rndmodgames.futtoboru.engine.era.FirstSubstitutes.afterMatch(game, match, messageManager);

        Club manager = game.getCurrentClub();
        // CHARITY-01: a charity cup tie: the home club pays its own costs, the gate went to the charity
        com.rndmodgames.futtoboru.engine.cup.CharityCups.afterMatch(game,
                gameInstance.getSession().database().getGameData(), messageManager, match, homeClub, awayClub);
        // D36-8b: a place the committee changed at kick-off is named in a letter (before the result's own letters)
        if (messageManager != null && manager != null) {
            Message night = com.rndmodgames.futtoboru.engine.team.TeamSheets.committeeNightLetter(game, match, manager);
            if (night != null) {
                messageManager.deliverMessage(night);
            }
        }

        // G-13: a friendly between two AI clubs sends no result letter (dozens a week would bury the inbox)
        boolean aiFriendly = match.getMatchType() != null
                && (match.getMatchType() == Match.FRIENDLY_MATCH
                        || com.rndmodgames.futtoboru.engine.cup.CharityCups.isCharityMatch(match)) // CHARITY-01
                && (manager == null || manager.getId() == null
                        || (!manager.getId().equals(homeClub.getId()) && !manager.getId().equals(awayClub.getId())));
        if (messageManager != null && !aiFriendly
                && com.rndmodgames.futtoboru.engine.messages.ResultsDigest.files(game, match)) {
            // QOL-INBOX: another ground's result goes into the week's "Back numbers" digest, not a letter of its own
            com.rndmodgames.futtoboru.engine.messages.ResultsDigest.file(game, match, homeClub, awayClub);
        } else if (messageManager != null && !aiFriendly) {
            Message resultMessage = messageManager.createMatchResultMessage(match, homeClub, awayClub);
            if (resultMessage != null) {
                messageManager.deliverMessage(resultMessage);
            }
        }

        // CONT-15: after an away leg abroad, the home paper's line about the player's club (once per match)
        com.rndmodgames.futtoboru.engine.cup.ContinentalPress.afterMatch(game, match);

        // BUG-02: men of the player's sheet who could not play were replaced at kick-off: a letter names both men
        // (asked before this match's injuries change anyone's availability)
        if (messageManager != null && manager != null) {
            Message swap = com.rndmodgames.futtoboru.engine.team.TeamSheets.swapLetter(game, match, manager);
            if (swap != null) {
                messageManager.deliverMessage(swap);
            }
        }

        // E-05 S11: a night under the lamps: the rest of the hire is paid, the lamps and the night are reported
        if (match.getExhibition() != null) {
            com.rndmodgames.futtoboru.engine.temporal.ExhibitionLetters.afterMatch(game,
                    com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getGameData(), messageManager,
                    match, homeClub, awayClub);
        }

        // GALA-01: what a gala's bonus brought at the gate stays on the match for the gate book
        if (match.getGalaKind() != null) {
            com.rndmodgames.futtoboru.engine.temporal.GalaArranger.afterMatch(
                    com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getGameData(), match);
        }

        // G-02: the men hurt in the match get their days out (every club), the player's club its injury letter
        com.rndmodgames.futtoboru.engine.injuries.InjuryManager.applyAfterMatch(game, match, messageManager,
                Futtoboru.randomOf(gameInstance));

        // DIS-02: a rare offence leads to a complaint to the FA; the result above is never touched
        com.rndmodgames.futtoboru.engine.discipline.FaCommissions.afterMatch(game, match,
                Futtoboru.randomOf(gameInstance), messageManager);

        // G-10: both clubs' fans think again about the men who played (and those left out); cup runs count extra
        Long champion = cupEdition != null && championBefore == null ? cupEdition.getChampionsId() : null;
        boolean homeTie = cup && match.getHomeGoals() > match.getAwayGoals();
        boolean awayTie = cup && match.getAwayGoals() > match.getHomeGoals();
        com.rndmodgames.futtoboru.engine.fans.FanMeter.applyAfterMatch(game, match, Futtoboru.randomOf(gameInstance),
                homeTie, awayTie, homeClub.getId().equals(champion), awayClub.getId().equals(champion));
        // SUCC-08: a derby won or lost moves the top-post man's standing with his club's fans (every club, D31)
        com.rndmodgames.futtoboru.engine.career.ManagerStanding.afterMatch(game, match,
                com.rndmodgames.futtoboru.engine.country.CountryContext.of(homeClub),
                match.getMatchDateTime() != null ? match.getMatchDateTime().getYear() : 0);
        // G-09: the match costs every man on the sheets some condition
        com.rndmodgames.futtoboru.engine.training.Training.afterMatch(game, match,
                com.rndmodgames.futtoboru.engine.training.TrainingRules.of(gameInstance.getSession().database()));

        // R-04: the player's club's observers who were there saw the other side
        com.rndmodgames.futtoboru.engine.recruitment.Perception.afterMatch(game, match);
        // SCT-02: the trialists of a practice match played, and the judges there saw them
        com.rndmodgames.futtoboru.engine.recruitment.Trials.afterMatch(game, match, Futtoboru.randomOf(gameInstance));

        Log.info(Log.ENGINE_MATCH, "MatchResultRecorder",
            "Recorded " + homeClub.getName() + " " + match.getHomeGoals() + " - " + match.getAwayGoals()
            + " " + awayClub.getName());
    }

    /** SLC-65: the cup an edition belongs to, or null */
    private static com.rndmodgames.futtoboru.data.Competition cupOf(SaveGame game,
            com.rndmodgames.futtoboru.data.CompetitionEdition edition) {
        if (edition == null || game.getAllCups() == null) {
            return null;
        }
        for (com.rndmodgames.futtoboru.data.Competition c : game.getAllCups()) {
            if (c != null && c.getEditions() != null && c.getEditions().contains(edition)) {
                return c;
            }
        }
        return null;
    }

    /** G-10: the cup edition a cup match belongs to (null when not found). */
    private static com.rndmodgames.futtoboru.data.CompetitionEdition cupEdition(SaveGame game, Match match) {
        if (game.getAllCups() == null) {
            return null;
        }
        for (com.rndmodgames.futtoboru.data.Competition c : game.getAllCups()) {
            if (c == null || c.getEditions() == null) {
                continue;
            }
            for (com.rndmodgames.futtoboru.data.CompetitionEdition e : c.getEditions()) {
                if (e != null && match.getCompetitionEditionId().equals(e.getId())) {
                    return e;
                }
            }
        }
        return null;
    }

    /**
     * FIX-LINDEBT3: a cup tie one club scratched ({@code engine.cup.CupScratch}): not played (no sheets, gate, fares,
     * injuries or result letter), recorded as a walkover to {@code winner}, who goes into the next round. The score
     * stays 0-0 on the record with {@link Match#getWalkoverClubId()} naming the club that went through.
     *
     * @return true when the walkover was recorded
     */
    public boolean recordWalkover(Match match, Club winner) {
        SaveGame game = game();
        if (game == null || match == null || winner == null || Boolean.TRUE.equals(match.getIsPlayed())) {
            return false;
        }
        Club homeClub = game.getClubById(match.getHomeClubId());
        Club awayClub = game.getClubById(match.getAwayClubId());
        if (homeClub == null || awayClub == null
                || (!winner.getId().equals(homeClub.getId()) && !winner.getId().equals(awayClub.getId()))) {
            return false;
        }
        match.setWalkoverClubId(winner.getId());
        match.setHomeGoals(0);
        match.setAwayGoals(0);
        match.setIsPlayed(Boolean.TRUE);
        if (match.getCompetitionEditionId() != null) {
            new CupBracketManager(game, gameInstance).advanceWinner(match);
        }
        moveToPlayed(match, homeClub);
        moveToPlayed(match, awayClub);
        for (Club other : game.getAllClubs()) {
            if (other != null && other != homeClub && other != awayClub && other.getScheduledMatches() != null) {
                other.getScheduledMatches().removeIf(m -> m == match
                        || (m != null && m.getId() != null && m.getId().equals(match.getId())));
            }
        }
        Log.info(Log.ENGINE_CUP, "MatchResultRecorder", "Walkover: " + homeClub.getName() + " v " + awayClub.getName()
                + ", " + winner.getName() + " through");
        return true;
    }

    private static boolean isRecorded(Match match, Club club) {
        if (club.getPlayedMatches() == null) {
            return false;
        }
        for (Match m : club.getPlayedMatches()) {
            if (m == match || (m != null && m.getId() != null && m.getId().equals(match.getId()))) {
                return true;
            }
        }
        return false;
    }

    /**
     * WEAR-01: a match played at the home club's own ground wears its turf (view and screens only; the engine's
     * input is unchanged). The weather is the one the match was played in (a pure draw from the same root); a neutral
     * venue is not a club's ground and keeps no turf.
     */
    private void wearTurf(Match match, Club homeClub) {
        if (com.rndmodgames.futtoboru.engine.cup.NeutralVenues.isNeutral(match) || homeClub == null
                || homeClub.getStadium() == null) {
            return;
        }
        MatchWeather weather = MatchWeather.of(Futtoboru.randomOf(gameInstance),
                match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null,
                MatchWeather.groundOf(homeClub));
        com.rndmodgames.futtoboru.engine.grounds.Turf.afterMatch(homeClub.getStadium(), weather.surface(),
                weather.wetness());
    }

    private static void moveToPlayed(Match match, Club club) {
        if (club.getScheduledMatches() != null) {
            club.getScheduledMatches().remove(match);
        }
        if (!isRecorded(match, club)) {
            club.getPlayedMatches().add(match);
        }
    }

    private static boolean isLeagueMatch(Match match) {
        return match.getMatchType() != null && match.getMatchType() == Match.LEAGUE_MATCH;
    }

    /**
     * The Club statistics are the league table: only league matches count (cup ties and friendlies
     * used to add goals and wins/draws/losses, so W+D+L did not add up to P). Points come from the league rules.
     */
    private void updateLeagueTable(Match match, Club homeClub, Club awayClub) {
        if (!isLeagueMatch(match)) {
            return;
        }
        int homeScore = match.getHomeGoals();
        int awayScore = match.getAwayGoals();

        League league = findLeagueForMatch(match, homeClub, awayClub);
        // LD-13: a Sandbox row for the league's country or body comes first
        CompetitionRules rules = league != null
                ? com.rndmodgames.futtoboru.engine.era.SandboxScope.rules(game(), league)
                : CompetitionRules.createDefaultRules();

        // FIX-NAC67-E (D31): each side's row counts only a match of its own league (a Torneo Regional group match
        // is never the Liga Cordobesa's, nor the Nacional the Liga Mendocina's)
        SaveGame game = game();
        if (countsInRow(game, match, homeClub)) {
            addToRow(homeClub, homeScore, awayScore, rules);
        }
        if (countsInRow(game, match, awayClub)) {
            addToRow(awayClub, awayScore, homeScore, rules);
        }
    }

    private static void addToRow(Club club, int scored, int conceded, CompetitionRules rules) {
        club.setMatchesPlayed(club.getMatchesPlayed() + 1);
        club.setGoalsScored(club.getGoalsScored() + scored);
        club.setGoalsConceded(club.getGoalsConceded() + conceded);
        if (scored > conceded) {
            club.setMatchesWon(club.getMatchesWon() + 1);
            club.setPoints(club.getPoints() + rules.getPointsForWin());
        } else if (scored < conceded) {
            club.setMatchesLost(club.getMatchesLost() + 1);
            club.setPoints(club.getPoints() + rules.getPointsForLoss());
        } else {
            club.setMatchesDrawn(club.getMatchesDrawn() + 1);
            club.setPoints(club.getPoints() + rules.getPointsForDraw());
        }
    }

    /**
     * FIX-NAC67-E (D31): whether a league match goes into the club's table row: a match of the club's own league's
     * competition, or of a tournament its league's year is split into (the Metropolitano, the Nacional:
     * {@link com.rndmodgames.futtoboru.engine.season.SplitYear}). A match of another competition the club plays as a
     * league (a Torneo Regional group, a Nacional for an interior club) keeps its own table and never enters the row
     * of the club's league. A match with no competition id (saved before ALL-01a), or a club in no league, counts as
     * before.
     */
    public static boolean countsInRow(SaveGame game, Match match, Club club) {
        Long id = match.getCompetitionId();
        com.rndmodgames.futtoboru.data.League own = game != null
                ? com.rndmodgames.futtoboru.engine.season.Leagues.of(game, club) : null;
        if (id == null || own == null) {
            return true;
        }
        if (id.equals(own.getId()) || id.equals(com.rndmodgames.futtoboru.engine.season.Leagues.competitionIdOf(game, own))) {
            return true;
        }
        String competition = competitionDataId(game, id);
        String league = com.rndmodgames.futtoboru.engine.season.Leagues.dataIdOf(game, own);
        if (competition == null || league == null || match.getMatchDateTime() == null) {
            return competition == null; // an id the game does not hold: as before
        }
        int year = match.getMatchDateTime().getYear();
        return competition.equals(com.rndmodgames.futtoboru.engine.season.SplitYear.metroId(league, year))
                || competition.equals(com.rndmodgames.futtoboru.engine.season.SplitYear.nacionalId(league, year));
    }

    /** the data id of the game's competition (league or cup record) with this id, or null */
    private static String competitionDataId(SaveGame game, Long id) {
        for (java.util.List<com.rndmodgames.futtoboru.data.Competition> list : java.util.Arrays.asList(
                game.getAllLeagues(), game.getAllCups())) {
            for (com.rndmodgames.futtoboru.data.Competition c : list != null ? list
                    : java.util.List.<com.rndmodgames.futtoboru.data.Competition>of()) {
                if (c != null && id.equals(c.getId())) {
                    return c.getDataId();
                }
            }
        }
        return null;
    }

    /**
     * The match's league: the one its competition id names (ALL-01a) when that lists both clubs, else the league that
     * has both clubs (a match saved before ALL-01a carries no id); null if none
     */
    private League findLeagueForMatch(Match match, Club homeClub, Club awayClub) {
        SaveGame game = game();
        if (game.getMainAuthority() == null || game.getMainAuthority().getLeagues() == null) {
            return null;
        }
        if (match.getCompetitionId() != null) {
            League named = com.rndmodgames.futtoboru.engine.season.Leagues.ofMatchCompetition(game,
                    match.getCompetitionId());
            if (named != null && com.rndmodgames.futtoboru.engine.season.Leagues.lists(named, homeClub)
                    && com.rndmodgames.futtoboru.engine.season.Leagues.lists(named, awayClub)) {
                return named;
            }
        }
        for (League league : com.rndmodgames.futtoboru.engine.season.Leagues.all(game)) {
            if (league == null || league.getLeagueClubs() == null) {
                continue;
            }
            boolean hasHome = false;
            boolean hasAway = false;
            for (Club club : league.getLeagueClubs()) {
                if (club != null && club.getId() != null) {
                    hasHome |= club.getId().equals(homeClub.getId());
                    hasAway |= club.getId().equals(awayClub.getId());
                }
            }
            if (hasHome && hasAway) {
                return league;
            }
        }
        return null;
    }
}
