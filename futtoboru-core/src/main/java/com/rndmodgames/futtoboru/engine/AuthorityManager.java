package com.rndmodgames.futtoboru.engine;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

import java.util.ArrayList;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.temporal.CompetitionScheduler;
import com.rndmodgames.futtoboru.engine.temporal.LeagueFixtureGenerator;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * Authority Manager v1
 * 
 *  - handle the decisions taken by the Game Authorities (ie: football associations, IFAB, FIFA, etc)
 *  
 *  - TODO:
 *      - iterate all authorities, this should be done in a hierarchical way as we have parent/children authorities
 *          
 *          - authority checks if existing competitions are scheduled/playing/finished
 *              
 *              - if a competition dont have a competition edition for the current season, the authority creates one
 *                  - this needs to take care of (as needed):
 *                      - inviting clubs
 *                      - automatically promoting clubs in case of cups/first round propers
 *                      - scheduling playoffs and rematches
 *                      - scheduling league matches
 *                      - changing the game rules (position table sorting rules, ie: 2 points for win changed to 3 points for win, etc. /offsides/redcards/etc / scripted)
 *                      - awarding prize money to champions/runnersups/participants/etc
 *                      - splitting money for games (setting the ruling)
 *                      - bans/fines
 *                      - 
 * 
 * @author Geomancer86
 */
public class AuthorityManager {

    // League prize money, historical estimate (P2-7: one place, the messages format it with Money)
    public static final java.math.BigDecimal LEAGUE_CHAMPION_PRIZE = new java.math.BigDecimal("500.00");
    public static final java.math.BigDecimal LEAGUE_RUNNER_UP_PRIZE = new java.math.BigDecimal("250.00");

    // P2-14: a cup opens and is drawn on its season calendar's days (season.json `calendar`, SeasonCalendar): the
    // 1888-89 FA Cup opens on 6 Oct 1888 with the qualifying rounds and its proper rounds are drawn from January,
    // each later round after the round before (it was opened and fully drawn in May until then)

    // for quick reference
    Futtoboru game;
    SaveGame currentGame;
    Authority mainAuthority;
    LeagueFixtureGenerator fixtureGenerator;
    CompetitionScheduler competitionScheduler;
    
    //
    public AuthorityManager(Futtoboru parent) {
        
        //
        this.game = parent;
        this.currentGame = game.getCurrentGame();
        this.fixtureGenerator = new LeagueFixtureGenerator(parent);
        this.reElection = new com.rndmodgames.futtoboru.engine.season.ReElectionManager(parent);
        this.testMatches = new com.rndmodgames.futtoboru.engine.season.TestMatches(parent);
        this.reElection.setTestMatchPlaces(testMatches::placesFor); // LG-1892f
        this.thirdDivision = new com.rndmodgames.futtoboru.engine.season.ThirdDivision(parent);
    }

    /** FIX-DIV3: promotion and relegation between the Second Division and the Third Division sections. */
    private final com.rndmodgames.futtoboru.engine.season.ThirdDivision thirdDivision;

    /** @return the Second-Third Division moves (FIX-DIV3) */
    public com.rndmodgames.futtoboru.engine.season.ThirdDivision getThirdDivision() {
        return thirdDivision;
    }

    /** LG-1892f + FIX-DIV3: moves between the divisions still stand between the league's season and its next one. */
    private boolean movesPending(League league) {
        return testMatches.blocks(league) || thirdDivision.blocks(league);
    }

    /** FOUND-DIV3: a league founded this summer will take clubs from this one: its next season waits for it. */
    private boolean foundingDue(League league) {
        return com.rndmodgames.futtoboru.engine.season.LeagueFoundingDay.holdsNextSeason(currentGame,
                DatabaseLoader.getInstance(), league, currentGame != null ? currentGame.getGameDate() : null);
    }

    /** LG-1892f: the test matches between the divisions (era league.testMatchPairs, default none). */
    private final com.rndmodgames.futtoboru.engine.season.TestMatches testMatches;

    /** @return the test matches (LG-1892f) */
    public com.rndmodgames.futtoboru.engine.season.TestMatches getTestMatches() {
        return testMatches;
    }

    /** G-08: the re-election vote after each League season the data's rule covers. */
    private final com.rndmodgames.futtoboru.engine.season.ReElectionManager reElection;

    /** @return the re-election manager (G-08) */
    public com.rndmodgames.futtoboru.engine.season.ReElectionManager getReElectionManager() {
        return reElection;
    }
    
    /**
     * Runtime ids for objects made during play (P2-4), from the current game
     */
    private com.rndmodgames.futtoboru.system.data.IdAllocator ids() {
        return currentGame().getIdAllocator();
    }

    /**
     * The game being played (P2-8). This manager is built in {@code Futtoboru.create()} before any game exists, so
     * the game is read from {@code Futtoboru} on every entry instead of once in the constructor; that copy stayed
     * null and the daily competition check never ran. Falls back to the stored game when none is set (tests that
     * build their own manager).
     */
    SaveGame currentGame() {
        if (game != null && game.getCurrentGame() != null) {
            currentGame = game.getCurrentGame();
        }
        return currentGame;
    }
    
    /**
     * Authorities AI
     * 
     *  - iterates all over the game authorities
     *      - check if cups are without scheduled draws and/or matches
     *          - schedule/draw accordingly
     *          
     *      - check if rounds are finished
     *          - advance rounds
     *          
     *      - check if rematches need to be scheduled
     *          - schedule rematches
     *          
     *      - give match prizes/entry to clubs (cup splits 50/50 and league is 70/30) TODO make it parametrizable
     *      
     *      - give competition prizes for winners/runners up at the end of competition
     *      
     *      - handle re-elections and relegation
     *      
     *      - make sure the competitions are perpetual (ie: they should be played once a year forever as long as no scripts change something).
     *      
     *  TODO: iterate hierarchy of authorities
     *  TODO: draw FA Cup
     *  TODO: play FA Cup
     *  TODO: finish/restart FA Cup
     */
    public void checkCompetitionsSchedule() {

        //
        Log.debug(Log.ENGINE_AUTHORITY, "AuthorityManager", "checkCompetitionsSchedule()");

        if (currentGame() == null || currentGame.getMainAuthority() == null) {
            return;
        }
        
        mainAuthority = currentGame.getMainAuthority();
        
        /**
         * Iterate all over the game current/existing competitions (hierarchical)
         *  - if the season doesnt exist, create one
         *  - if the season exist:
         *      - check if matches are scheduled
         *      - draw matches
         */
        
        // Check leagues and generate fixtures if needed
        checkAndScheduleLeagueFixtures();
        
        // Check cups and generate draws if needed
        checkAndScheduleCupDraws();

        // CHARITY-01: the local charity cups (invitations in the spring, the draw, then the ties as any cup's)
        checkCharityCups();
        
        // Check cup round progression
        checkCupRoundProgression();

        // P2-14: draw the next round of a cup drawn round by round
        checkCupOpenDraws();

        // Check for cup replays (tied matches)
        checkCupReplays();
        
        // Check league completion and awards
        checkLeagueCompletion();
        
        // ARG67-23: a league's mini-tournament and its final against the champion (before the places it feeds)
        com.rndmodgames.futtoboru.engine.season.LeagueMiniTournaments.daily(currentGame,
                game != null && game.getGameEngine() != null ? game.getGameEngine().getMessageManager() : null,
                Futtoboru.randomOf(game));
        // ER66-06b: an Argentine career's split year (Metropolitano zones, semi-finals and final; then the Nacional)
        com.rndmodgames.futtoboru.engine.season.SplitYear.daily(currentGame,
                game != null && game.getGameEngine() != null ? game.getGameEngine().getMessageManager() : null,
                Futtoboru.randomOf(game));
        // FIX-NAC67-E: a pyramid's reclassification stage (the AFA's Reclasificatorio), once both final tables are in
        com.rndmodgames.futtoboru.engine.season.ReclassificationStage.daily(currentGame,
                game != null && game.getGameEngine() != null ? game.getGameEngine().getMessageManager() : null);

        // LG-1892f: the test matches between the divisions, after both tables and before the meetings
        testMatches.daily(currentGame.getGameDate());
        thirdDivision.daily(currentGame.getGameDate()); // FIX-DIV3

        // G-08: annual meetings due today vote on League membership; then the next season can be generated
        // (LG-1892f: not a division's while its test matches are undecided)
        List<League> meeting = new ArrayList<>();
        for (League league : mainAuthority.getLeagues()) {
            if (!movesPending(league)) {
                meeting.add(league);
            }
        }
        List<League> voted = reElection.holdDueMeetings(meeting, currentGame.getGameDate());
        for (League league : voted) {
            checkAndGenerateNextSeasonForLeague(league);
        }

        // Check for new season generation
        checkNewSeasonGeneration();
    }
    
    /**
     * Check all leagues for completion and trigger awards
     */
    private void checkLeagueCompletion() {
        try {
            if (currentGame == null || currentGame.getMainAuthority() == null) {
                return;
            }
            
            List<League> leagues = currentGame.getMainAuthority().getLeagues();
            if (leagues == null || leagues.isEmpty()) {
                return;
            }
            
            com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager standingsManager = 
                new com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager();
            
            for (League league : leagues) {
                if (league == null || league.isLapsed()) continue; // LG-1892e: a lapsed league plays no more
                // NAC67-02: a split year's zones end in semi-finals and a final: SplitYear names that champion
                if (com.rndmodgames.futtoboru.engine.season.SplitYear.ownsCompletion(currentGame, league)) {
                    continue;
                }

                // RS-01: a division in sections waits for its section winners' play-off (scheduled here)
                if (com.rndmodgames.futtoboru.engine.season.LeagueSections.waitsForPlayOff(currentGame, league,
                        standingsManager)) {
                    continue;
                }
                // Check if league is complete
                if (standingsManager.isLeagueComplete(league, currentGame.getGameDate(), // FIX-SECTION-VOTE
                        com.rndmodgames.futtoboru.engine.season.Leagues.competitionIdOf(currentGame, league))) {
                    // Check if already completed (champions declared)
                    // We need a way to check if this specific season is already awarded
                    // For now, let's check if the champion message was already sent
                    if (!isLeagueAlreadyCompleted(league)) {
                        completeLeagueSeason(league, standingsManager);
                        
                        // CRITICAL FIX: After completing a league season, check if next season needs to be generated
                        // This ensures new seasons are created immediately after completion, not just in July
                        checkAndGenerateNextSeasonForLeague(league);
                    }
                }
            }
        } catch (Exception e) {
            Log.error(Log.ENGINE_AUTHORITY, "AuthorityManager", "Error in checkLeagueCompletion()", e);
            Log.error(Log.ENGINE_AUTHORITY, e);
        }
    }
    
    /**
     * Check if league season is already marked as completed
     */
    private boolean isLeagueAlreadyCompleted(League league) {
        // P2-6: by edition, not by message title (a "<league> - Season Complete" message from the first
        // season used to block the completion of every later season)
        return league.getEditions() != null && !league.getEditions().isEmpty()
            && findEditionToComplete(league) == null;
    }

    /**
     * The season being completed: the first edition that has started and has no final table yet
     * (null if there is none). The next season's edition can already exist (it is generated early).
     */
    private com.rndmodgames.futtoboru.data.CompetitionEdition findEditionToComplete(League league) {
        if (league.getEditions() == null) {
            return null;
        }
        LocalDateTime now = currentGame.getGameDate();
        for (com.rndmodgames.futtoboru.data.CompetitionEdition edition : league.getEditions()) {
            if (edition == null || !edition.getFinalStandings().isEmpty()) {
                continue;
            }
            if (edition.getStartDate() == null || now == null || !edition.getStartDate().isAfter(now)) {
                return edition;
            }
        }
        return null;
    }

    /**
     * Get the current active edition for a league
     */
    private com.rndmodgames.futtoboru.data.CompetitionEdition getCurrentLeagueEdition(League league) {
        if (league.getEditions() == null || league.getEditions().isEmpty()) {
            return null;
        }
        
        LocalDateTime currentDate = currentGame.getGameDate();
        for (com.rndmodgames.futtoboru.data.CompetitionEdition edition : league.getEditions()) {
            if (edition.getStartDate() != null && edition.getEndDate() != null) {
                if (!currentDate.isBefore(edition.getStartDate()) && !currentDate.isAfter(edition.getEndDate())) {
                    return edition;
                }
            }
        }
        
        // Fallback: return the last edition if none match current date
        return league.getEditions().get(league.getEditions().size() - 1);
    }
    
    /**
     * Complete the league season and trigger awards
     */
    private void completeLeagueSeason(League league, com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager standingsManager) {
        Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Season complete for league: " + league.getName());
        
        List<Club> standings = standingsManager.calculateStandings(league);
        // RS-01: a division in sections: its final order is each section's table in turn, its champion by its rule
        List<Club> sectioned = com.rndmodgames.futtoboru.engine.season.LeagueSections.finalOrder(league,
                currentGame.getGameDate(), standingsManager);
        Club[] decided = com.rndmodgames.futtoboru.engine.season.LeagueSections.champions(currentGame, league,
                standingsManager);
        if (!sectioned.isEmpty()) {
            standings = sectioned;
            com.rndmodgames.futtoboru.engine.season.LeagueSections.keepTables(league, currentGame.getGameDate(),
                    standingsManager);
        }
        if (standings.isEmpty()) return;

        Club champion = decided != null ? decided[0] : standings.get(0);
        Club runnerUp = decided != null ? decided[1] : standings.size() > 1 ? standings.get(1) : null;
        
        // The season being completed
        com.rndmodgames.futtoboru.data.CompetitionEdition edition = findEditionToComplete(league);
        if (edition == null && league.getEditions() != null && !league.getEditions().isEmpty()) {
            edition = getCurrentLeagueEdition(league);
        }
        
        // Calculate Top Scorer (this season's league goals only)
        com.rndmodgames.futtoboru.data.Person topScorer = calculateTopScorer(league, edition);
        int topScorerGoals = topScorer != null ? getPlayerSeasonGoals(topScorer.getId(), league, edition) : 0;
        
        // Calculate Best Defense
        Club bestDefense = calculateBestDefense(standings);
        
        Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "CHAMPION: " + champion.getName());
        if (topScorer != null) {
            Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "TOP SCORER: " + topScorer.getName() + " " + topScorer.getLastname() + " (" + topScorerGoals + " goals)");
        }
        
        // Update league edition with champions and keep its final table (P2-6)
        if (edition != null) {
            edition.setChampionsId(champion.getId());
            if (runnerUp != null) {
                edition.setRunnersUpId(runnerUp.getId());
            }
            List<com.rndmodgames.futtoboru.data.LeagueStandingRow> table = new ArrayList<>();
            for (int i = 0; i < standings.size(); i++) {
                table.add(com.rndmodgames.futtoboru.data.LeagueStandingRow.of(i + 1, standings.get(i)));
            }
            edition.setFinalStandings(table);
Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Updated league edition " + edition.getName() + " with champions: " + champion.getName());
        }
        
        // Season name in the message titles: MessageManager drops a message whose type and title are already in
        // the inbox, so titles without the season hid every later season's messages
        String seasonName = edition != null && edition.getName() != null ? edition.getName() : league.getName();
        
        // Give prize money (ALL-01a: the league's own, from its competition record; the historical estimate else)
        com.rndmodgames.futtoboru.engine.season.Leagues.Prizes prizes = prizesOf(league);
        java.math.BigDecimal championPrize = prizes.champion();
        java.math.BigDecimal runnerUpPrize = prizes.runnerUp();
        
        // BUG-09: the prize is season income (and the balance), not only a balance entry
        com.rndmodgames.futtoboru.engine.finances.PrizeIncome.book(champion, championPrize);
        com.rndmodgames.futtoboru.engine.finances.PrizeIncome.book(runnerUp, runnerUpPrize);

        // ECO-13: the League's pools (1959-60 on) and TV (1964-65 on) money, equal shares to every member club
        int distSeason = edition != null && edition.getStartDate() != null ? edition.getStartDate().getYear()
                : SeasonCalendar.playedSeasonOf(currentGame.getGameDate().toLocalDate(),
                        com.rndmodgames.futtoboru.engine.season.Leagues.calendarCountry(league)); // C2-15
        List<com.rndmodgames.futtoboru.engine.finances.LeagueDistributions.Payment> shares =
                com.rndmodgames.futtoboru.engine.finances.LeagueDistributions.pay(league, distSeason,
                        edition != null && edition.getStartDate() != null ? edition.getStartDate()
                                : currentGame.getGameDate().minusWeeks(52),
                        currentGame.getGameDate());

        // Create completion and awards messages
        MessageManager messageManager = game.getGameEngine().getMessageManager();
        Message shareLetter = com.rndmodgames.futtoboru.engine.finances.LeagueDistributions.letter(
                currentGame.getCurrentClub(), shares, seasonName, currentGame.getGameDate(),
                com.rndmodgames.futtoboru.engine.finances.LeagueDistributions.language());
        if (shareLetter != null) {
            messageManager.deliverMessage(shareLetter);
        }
        // ALL-01a: the four season letters go to the player for his own league (the Football League for a club in
        // none); another league's season ends with one NORMAL line, its final table
        boolean playersLeague = com.rndmodgames.futtoboru.engine.season.Leagues.isPlayersLeague(currentGame, league);
        
        // 1. Standings Summary
        Message completionMessage = createLeagueCompletionMessage(league, standings, seasonName, edition);
        if (completionMessage != null && com.rndmodgames.futtoboru.engine.season.Leagues.isNewsFor(currentGame, league)) {
            if (!playersLeague) {
                completionMessage.setPriority(MessagePriority.NORMAL);
                // NAC67-39: another league's final table is a line of the week's digest, never a letter of its own
                completionMessage.setTitle(LanguageModLoader.format("msg_league_complete_other_title", seasonName,
                        league.getName()));
            }
            messageManager.deliverMessage(completionMessage);
            if (!playersLeague && completionMessage.getId() != null) {
                com.rndmodgames.futtoboru.engine.messages.InboxBudget.digestOnly(currentGame, completionMessage,
                        currentGame.getGameDate().toLocalDate());
            }
        }
        
        // 2. Champion Announcement
        Message championMessage = playersLeague ? createChampionMessage(league, champion, seasonName, championPrize)
                : null;
        if (championMessage != null) {
            messageManager.deliverMessage(championMessage);
        }
        
        // 3. Top Scorer Announcement
        if (topScorer != null && playersLeague) {
            Message scorerMessage = createTopScorerMessage(league, topScorer, topScorerGoals, seasonName);
            if (scorerMessage != null) {
                messageManager.deliverMessage(scorerMessage);
            }
        }
        
        // 4. Best Defense Announcement
        if (bestDefense != null && playersLeague) {
            Message defenseMessage = createBestDefenseMessage(league, bestDefense, seasonName);
            if (defenseMessage != null) {
                messageManager.deliverMessage(defenseMessage);
            }
        }

        // 5. G-08: the committee's season letter to the player's club, then the re-election (if the rule covers
        // this season: the next season waits for the annual meeting)
        Club ownClub = currentGame.getCurrentClub();
        if (ownClub != null && league.getLeagueClubs() != null && league.getLeagueClubs().contains(ownClub)) {
            Message summary = com.rndmodgames.futtoboru.engine.season.SeasonSummaryLetter.build(ownClub, league,
                    edition, standings, currentGame.getGameDate());
            if (summary != null) {
                // PRESS-FIN: the price line under the World option (engine/season is BOOK3PRO's: added here)
                LetterTokens.append(summary, "\n" // LINK-ALL-03: keeps the spans the summary already has
                        + com.rndmodgames.futtoboru.engine.messages.PriceLine.seasonEnd(currentGame,
                                currentGame.getGameDate().toLocalDate(),
                                com.rndmodgames.localization.LanguageModLoader::getValue));
                messageManager.deliverMessage(summary);
            }
        }
        reElection.open(league, edition, standings, currentGame.getGameDate());

        // 6. Season rollover (P2-6): the final table is kept on the edition, the new season starts from zero
        resetLeagueTable(league);
        // C2-06: the next season's table rules from the competition's dated `table` block (unchanged without one)
        if (currentGame.getGameDate() != null) {
            com.rndmodgames.futtoboru.engine.era.TableRules.refresh(league, java.time.LocalDate.of(
                    SeasonCalendar.playedSeasonOf(currentGame.getGameDate().toLocalDate(),
                        com.rndmodgames.futtoboru.engine.season.Leagues.calendarCountry(league)) + 1, 9, 1));
        }
        // E-01b: whoever joined a squad without a position gets the slot his squad is shortest of
        if (game.getCurrentGame() != null) {
            com.rndmodgames.futtoboru.system.generators.PositionAssigner.fillMissing(
                    game.getCurrentGame().getAllClubs(), "season rollover");
        }
        seasonRollovers++; // U-06: the engine autosaves on a rollover day
    }

    /** U-06: league seasons completed and rolled over by this manager (the autosave watches it change). */
    private int seasonRollovers;

    /** @return how many league seasons this manager has rolled over */
    public int getSeasonRollovers() {
        return seasonRollovers;
    }

    /**
     * Season rollover: reset the league statistics (the league table) of every club in the league
     */
    private void resetLeagueTable(League league) {
        if (league.getLeagueClubs() == null) {
            return;
        }
        for (Club club : league.getLeagueClubs()) {
            if (club == null) {
                continue;
            }
            club.setMatchesPlayed(0);
            club.setMatchesWon(0);
            club.setMatchesDrawn(0);
            club.setMatchesLost(0);
            club.setGoalsScored(0);
            club.setGoalsConceded(0);
            club.setPoints(0);
        }
        Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "League table reset for the new season: " + league.getName());
    }

    /**
     * A played league match of the given season (P2-3: the played lists keep every season's matches, so the
     * top scorer counted all of them): on or after the season's start and before the next season's start.
     * A null season (or start) means no date limit.
     */
    private static boolean isSeasonLeagueMatch(Match match, League league,
            com.rndmodgames.futtoboru.data.CompetitionEdition season) {
        if (match == null || match.getMatchType() == null || match.getMatchType() != Match.LEAGUE_MATCH) {
            return false;
        }
        if (season == null || season.getStartDate() == null || match.getMatchDateTime() == null) {
            return true;
        }
        if (match.getMatchDateTime().isBefore(season.getStartDate())) {
            return false;
        }
        for (com.rndmodgames.futtoboru.data.CompetitionEdition other : league.getEditions()) {
            if (other != null && other.getStartDate() != null && other.getStartDate().isAfter(season.getStartDate())
                    && !match.getMatchDateTime().isBefore(other.getStartDate())) {
                return false; // a later season's match
            }
        }
        return true;
    }

    /**
     * Calculate top scorer for the league season
     */
    com.rndmodgames.futtoboru.data.Person calculateTopScorer(League league,
            com.rndmodgames.futtoboru.data.CompetitionEdition season) {
        java.util.Map<Long, Integer> playerGoals = new java.util.LinkedHashMap<>();
        
        // Iterate all clubs in league
        for (Club club : league.getLeagueClubs()) {
            if (club == null || club.getPlayedMatches() == null) continue;
            
            // Iterate played matches
            for (Match match : club.getPlayedMatches()) {
                if (!isSeasonLeagueMatch(match, league, season)) continue;
                
                // Count home scorers
                if (match.getHomeClubId() != null && match.getHomeClubId().equals(club.getId())) {
                    for (Long scorerId : match.getHomeScorerIds()) {
                        playerGoals.put(scorerId, playerGoals.getOrDefault(scorerId, 0) + 1);
                    }
                }
                
                // Count away scorers
                if (match.getAwayClubId() != null && match.getAwayClubId().equals(club.getId())) {
                    for (Long scorerId : match.getAwayScorerIds()) {
                        playerGoals.put(scorerId, playerGoals.getOrDefault(scorerId, 0) + 1);
                    }
                }
            }
        }
        
        // Find player with most goals
        Long topScorerId = null;
        int maxGoals = -1;
        
        for (java.util.Map.Entry<Long, Integer> entry : playerGoals.entrySet()) {
            if (entry.getValue() > maxGoals) {
                maxGoals = entry.getValue();
                topScorerId = entry.getKey();
            }
        }
        
        if (topScorerId == null) return null;
        
        // Find person by ID: scorers are the league clubs' players (SaveGame.allPersons holds only a few people,
        // so the top scorer was never found there)
        for (Club club : league.getLeagueClubs()) {
            if (club == null || club.getPlayers() == null) continue;
            for (com.rndmodgames.futtoboru.data.Player player : club.getPlayers()) {
                if (player != null && player.getPerson() != null && topScorerId.equals(player.getPerson().getId())) {
                    return player.getPerson();
                }
            }
        }
        for (Person p : currentGame.getAllPersons()) {
            if (p != null && p.getId() != null && p.getId().equals(topScorerId)) {
                return p;
            }
        }
        
        return null;
    }
    
    /**
     * Get total goals scored by a player in a league season
     */
    int getPlayerSeasonGoals(Long playerId, League league,
            com.rndmodgames.futtoboru.data.CompetitionEdition season) {
        int goals = 0;
        for (Club club : league.getLeagueClubs()) {
            if (club == null || club.getPlayedMatches() == null) continue;
            for (Match match : club.getPlayedMatches()) {
                if (!isSeasonLeagueMatch(match, league, season)) continue;
                
                if (match.getHomeClubId() != null && match.getHomeClubId().equals(club.getId())) {
                    for (Long id : match.getHomeScorerIds()) {
                        if (id.equals(playerId)) goals++;
                    }
                }
                if (match.getAwayClubId() != null && match.getAwayClubId().equals(club.getId())) {
                    for (Long id : match.getAwayScorerIds()) {
                        if (id.equals(playerId)) goals++;
                    }
                }
            }
        }
        return goals;
    }
    
    /**
     * Calculate club with best defense (fewest goals conceded)
     */
    private Club calculateBestDefense(List<Club> standings) {
        Club best = null;
        int minGoals = Integer.MAX_VALUE;
        
        for (Club c : standings) {
            int conceded = c.getGoalsConceded() != null ? c.getGoalsConceded() : 0;
            if (conceded < minGoals) {
                minGoals = conceded;
                best = c;
            }
        }
        return best;
    }
    
    /**
     * Create top scorer announcement message
     */
    private Message createTopScorerMessage(League league, Person scorer, int goals, String seasonName) {
        Message message = new Message();
        message.setCategory(MessageCategory.LEAGUE);
        message.setMessageType("LEAGUE_TOP_SCORER");
        message.setPriority(MessagePriority.NORMAL);
        String scorerName = scorer.getName() + " " + scorer.getLastname();
        message.setTitle(LanguageModLoader.format("msg_golden_boot_title", seasonName, scorerName));

        StringBuilder content = new StringBuilder();
        content.append(LanguageModLoader.format("msg_golden_boot_text", LetterTokens.person(scorer, scorerName),
                LetterTokens.league(league, league.getName()), goals))
               .append("\n\n");

        Club club = currentGame.getClubById(scorer.getCurrentClubId());
        if (club != null) {
            content.append(LanguageModLoader.format("msg_golden_boot_club", LetterTokens.club(club)));
        }
        
        LetterTokens.set(message, content.toString()); // LINK-ALL-03
        message.setIsRead(false);
        message.setIsDeleted(false);
        
        return message;
    }
    
    /**
     * Create best defense announcement message
     */
    private Message createBestDefenseMessage(League league, Club club, String seasonName) {
        Message message = new Message();
        message.setCategory(MessageCategory.LEAGUE);
        message.setMessageType("LEAGUE_BEST_DEFENSE");
        message.setPriority(MessagePriority.NORMAL);
        message.setTitle(LanguageModLoader.format("msg_best_defence_title", seasonName, club.getName()));

        StringBuilder content = new StringBuilder();
        content.append(LanguageModLoader.format("msg_best_defence_text", LetterTokens.club(club),
                LetterTokens.league(league, league.getName())))
               .append("\n\n");
        content.append(LanguageModLoader.format("msg_best_defence_conceded", club.getGoalsConceded(),
               club.getMatchesPlayed()));
        
        LetterTokens.set(message, content.toString()); // LINK-ALL-03
        message.setIsRead(false);
        message.setIsDeleted(false);
        
        return message;
    }
    
    /**
     * Create league completion summary message
     */
    private Message createLeagueCompletionMessage(League league, List<Club> standings, String seasonName,
            CompetitionEdition edition) {
        Message message = new Message();
        message.setCategory(MessageCategory.LEAGUE);
        message.setMessageType("LEAGUE_COMPLETE");
        message.setPriority(MessagePriority.URGENT);
        message.setTitle(LanguageModLoader.format("msg_league_complete_title", seasonName));

        StringBuilder content = new StringBuilder();
        content.append(LanguageModLoader.format("msg_league_complete_text",
                LetterTokens.league(league, league.getName()))).append("\n\n");
        content.append(LanguageModLoader.getValue("msg_final_standings")).append("\n");

        // ARG68-15: a division in zones: each zone's winner, its stage places and the reader's own zone place
        int endYear = edition != null && edition.getStartDate() != null ? edition.getStartDate().getYear()
                : currentGame.getGameDate().getYear();
        List<String> zoned = com.rndmodgames.futtoboru.engine.season.ZoneSummary.lines(currentGame, league, edition,
                currentGame.getCurrentClub(), endYear);
        for (String line : zoned) {
            content.append(line).append("\n");
        }
        for (int i = 0; i < Math.min(5, standings.size()) && zoned.isEmpty(); i++) {
            Club c = standings.get(i);
            content.append(LanguageModLoader.format("msg_standings_row", i + 1, LetterTokens.club(c), c.getPoints()))
                   .append("\n");
        }

        if (standings.size() > 5 && zoned.isEmpty()) {
            content.append(LanguageModLoader.format("msg_standings_more", standings.size() - 5)).append("\n");
        }

        content.append("\n").append(LanguageModLoader.format("msg_league_complete_champions",
                LetterTokens.club(standings.get(0))));
        
        LetterTokens.set(message, content.toString()); // LINK-ALL-03
        message.setIsRead(false);
        message.setIsDeleted(false);
        
        return message;
    }
    
    /**
     * Create specific champion announcement message
     */
    private Message createChampionMessage(League league, Club champion, String seasonName,
            java.math.BigDecimal prize) {
        Message message = new Message();
        message.setCategory(MessageCategory.LEAGUE);
        message.setMessageType("LEAGUE_CHAMPION");
        message.setPriority(MessagePriority.URGENT);
        message.setTitle(LanguageModLoader.format("msg_champion_title", champion.getName(), seasonName));

        StringBuilder content = new StringBuilder();
        String dataId = com.rndmodgames.futtoboru.engine.season.Leagues.declaredIdOf(currentGame, league);
        String honour = com.rndmodgames.futtoboru.engine.season.Leagues.honourOf(
                dataId != null ? DatabaseLoader.getInstance().getGameData() : null, dataId);
        if ("flag".equals(honour) && (prize == null || prize.signum() == 0)) {
            // ALL-01c: the Alliance gives no money, its champions a blue silk flag
            content.append(LanguageModLoader.format("msg_champion_flag_text", LetterTokens.club(champion),
                    LetterTokens.league(league, league.getName())));
        } else {
            content.append(LanguageModLoader.format("msg_champion_text", LetterTokens.club(champion),
                    LetterTokens.league(league, league.getName()), Money.format(prize)));
        }

        LetterTokens.set(message, content.toString()); // LINK-ALL-03
        message.setIsRead(false);
        message.setIsDeleted(false);
        
        return message;
    }
    
    /** ALL-01a: a league's season prizes, from its competition record (the Football League's estimate else). */
    com.rndmodgames.futtoboru.engine.season.Leagues.Prizes prizesOf(League league) {
        String dataId = com.rndmodgames.futtoboru.engine.season.Leagues.declaredIdOf(currentGame, league);
        return com.rndmodgames.futtoboru.engine.season.Leagues.prizesOf(
                dataId != null ? DatabaseLoader.getInstance().getGameData() : null, dataId,
                LEAGUE_CHAMPION_PRIZE, LEAGUE_RUNNER_UP_PRIZE);
    }

    /** ARG67-08b: the league's edition still to be played (no final table), or null */
    static CompetitionEdition openEditionOf(League league) {
        if (league != null && league.getEditions() != null) {
            for (CompetitionEdition edition : league.getEditions()) {
                if (edition != null && edition.getFinalStandings().isEmpty() && edition.getStartDate() != null) {
                    return edition;
                }
            }
        }
        return null;
    }

    /**
     * ALL-01a: the day a league's first fixtures start from: the game's start date, or the league's own open season
     * when it starts later (a league founded during the game), never the game's start date for it.
     */
    LocalDateTime seasonStartFor(League league) {
        LocalDateTime gameStart = getSeasonStartDate();
        if (league != null && league.getEditions() != null) {
            for (CompetitionEdition edition : league.getEditions()) {
                if (edition != null && edition.getFinalStandings().isEmpty() && edition.getStartDate() != null) {
                    return edition.getStartDate().isAfter(gameStart) ? edition.getStartDate() : gameStart;
                }
            }
        }
        return gameStart;
    }

    /**
     * Check all leagues and generate fixtures if they don't have any scheduled
     */
    private void checkAndScheduleLeagueFixtures() {
        try {
            Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "checkAndScheduleLeagueFixtures() called");
            
            if (mainAuthority == null) {
                Log.debug(Log.ENGINE_AUTHORITY, "AuthorityManager", "mainAuthority is null - no leagues to check");
                return;
            }
            
            if (mainAuthority.getLeagues() == null) {
                Log.debug(Log.ENGINE_AUTHORITY, "AuthorityManager", "mainAuthority.getLeagues() is null - no leagues to check");
                return;
            }
            
            List<League> leagues = mainAuthority.getLeagues();
            
            Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Found " + leagues.size() + " leagues in main authority");
            
            if (leagues.isEmpty()) {
                Log.debug(Log.ENGINE_AUTHORITY, "AuthorityManager", "No leagues found in main authority");
                return;
            }
            
            for (League league : leagues) {
                if (league == null) {
                    Log.error(Log.ENGINE_AUTHORITY, "AuthorityManager", "Found null league in list");
                    continue;
                }
                if (league.isLapsed()) {
                    continue; // LG-1892e: a lapsed league has no clubs and no fixtures
                }
                
                Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Checking league: " + league.getName());
                
                if (league.getLeagueClubs() == null) {
                    Log.error(Log.ENGINE_AUTHORITY, "AuthorityManager", "League " + league.getName() + " has null leagueClubs list");
                    continue;
                }
                
                if (league.getLeagueClubs().isEmpty()) {
                    Log.error(Log.ENGINE_AUTHORITY, "AuthorityManager", "League " + league.getName() + " has no clubs");
                    continue;
                }
                
                Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "League " + league.getName() + " has " + league.getLeagueClubs().size() + " clubs");
                
                // G-08: between the last League day and the annual meeting there are no fixtures, by design; and a
                // league that has played is scheduled season by season (generateNextSeason), never from the game's
                // start date again (once the 1889-90 season was no longer made in January, the day the last
                // 1888-89 match was played got a second 1888-89 fixture list)
                if (reElection.isPending(league) || hasPlayedLeagueMatches(league)) {
                    continue;
                }

                // Check if fixtures are already scheduled
                boolean hasFixtures = fixtureGenerator.hasFixturesScheduled(league);
                Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "League " + league.getName() + " has fixtures scheduled: " + hasFixtures);
                
                if (!hasFixtures) {
                    Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Generating fixtures for league: " + league.getName());
                    
                    // Generate fixtures (ALL-01a: from the league's own season start)
                    LocalDateTime seasonStart = seasonStartFor(league);
                    LocalDateTime seasonEnd = getSeasonEndDate(league, seasonStart);
                    Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Season dates: " + seasonStart + " to " + seasonEnd);
                    // ARG67-08b (D85, D80): a career that starts in a split year opens it as the rollover does
                    CompetitionEdition opening = openEditionOf(league);
                    int splitYear = opening != null && opening.getStartDate() != null
                            ? opening.getStartDate().getYear() : seasonStart.getYear();
                    List<com.rndmodgames.futtoboru.data.Match> fixtures = opening != null
                            && com.rndmodgames.futtoboru.engine.season.SplitYear.splits(league, splitYear)
                        ? com.rndmodgames.futtoboru.engine.season.SplitYear.open(currentGame, league, opening, splitYear)
                        : fixtureGenerator.generateLeagueFixtures(league, seasonStart, seasonEnd);

                    Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Generated " + fixtures.size() + " fixtures for " + league.getName());
                } else {
                    Log.debug(Log.ENGINE_AUTHORITY, "AuthorityManager", "League " + league.getName() + " already has fixtures scheduled");
                }
            }
        } catch (Exception e) {
            Log.error(Log.ENGINE_AUTHORITY, "AuthorityManager", "Error in checkAndScheduleLeagueFixtures()", e);
            Log.error(Log.ENGINE_AUTHORITY, e);
        }
    }
    
    /**
     * Get season start date
     * Uses game start date or season start date if available
     */
    private LocalDateTime getSeasonStartDate() {
        // Try to get from current season if available
        // For now, use game start date or current game date
        if (currentGame.getGameStartDate() != null) {
            return currentGame.getGameStartDate();
        }
        if (currentGame.getGameDate() != null) {
            return currentGame.getGameDate();
        }
        // Default: September 1st of current year (typical season start)
        LocalDateTime now = LocalDateTime.now();
        return LocalDateTime.of(now.getYear(), 9, 1, 15, 0); // September 1st, 3 PM (SEASON-WINDOW-OK: no game, real clock)
    }
    
    /**
     * Get season end date (typically 9 months after start, around May/June)
     */
    private LocalDateTime getSeasonEndDate(League league, LocalDateTime seasonStart) {
        // P2-11: the league's last match day of the era calendar (mid-April); SCO-1890: its own country's calendar
        return SeasonCalendar.forDate(seasonStart.toLocalDate(), league.calendarKey()).leagueEnd();
    }

    /** SCO-1890: true when the league plays on a calendar of its own country (Scotland), not England's. */
    private static boolean ownCalendar(League league) {
        return league != null
                && com.rndmodgames.futtoboru.engine.temporal.CalendarRules.hasOwn(league.calendarKey()); // ARG67-04
    }

    /**
     * SCO-1890: the season a new edition of the league is generated for today: England's leagues the current year (as
     * before); a league on its own calendar the country's season of today (Scotland turns on 1 June).
     */
    private static int nextSeasonYear(League league, LocalDateTime currentDate) {
        return ownCalendar(league)
                ? SeasonCalendar.startYearOf(currentDate.toLocalDate(), league.calendarKey())
                : currentDate.getYear();
    }

    /** SCO-1890: the name fragment of a season of the league ("1891-92"; a calendar-year country's "1891"). */
    private static String seasonLabel(League league, int startYear) {
        return ownCalendar(league) ? SeasonCalendar.forSeason(startYear, league.calendarKey()).label()
                : com.rndmodgames.futtoboru.data.Season.label(startYear);
    }
    
    /** CHARITY-01: the game data of the session, or null (a test without one). */
    private com.rndmodgames.futtoboru.system.data.GameData charityData() {
        return game != null && game.getSession() != null ? game.getSession().database().getGameData() : null;
    }

    /** CHARITY-01: invites and draws the charity cups of the year (data from the game's database). */
    private void checkCharityCups() {
        try {
            if (currentGame != null && game.getGameEngine() != null) { // DEPTH-TICKETS: a week of the summer sale
                com.rndmodgames.futtoboru.engine.finances.SeasonTickets.weekly(currentGame, currentGame.getGameDate(),
                        game.getGameEngine().getMessageManager());
            }
            com.rndmodgames.futtoboru.system.data.GameData data = charityData();
            if (data == null || currentGame == null || game.getGameEngine() == null) {
                return;
            }
            com.rndmodgames.futtoboru.engine.cup.CharityCups.daily(currentGame, data,
                    game.getGameEngine().getMessageManager(), Futtoboru.randomOf(game));
        } catch (Exception e) {
            Log.error(Log.ENGINE_AUTHORITY, "AuthorityManager", "Error in checkCharityCups()", e);
        }
    }

    /**
     * Check all cups and generate draws if needed (v1.0 - Cup Draw Integration)
     */
    void checkAndScheduleCupDraws() { // package: SLC-65 slice test
        try {
            Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "checkAndScheduleCupDraws() called");
            
            if (currentGame == null) {
                Log.debug(Log.ENGINE_AUTHORITY, "AuthorityManager", "currentGame is null - no cups to check");
                return;
            }
            
            List<Competition> cups = currentGame.getAllCups();
            if (cups == null || cups.isEmpty()) {
                Log.debug(Log.ENGINE_AUTHORITY, "AuthorityManager", "No cups found in current game");
                return;
            }
            
            Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Found " + cups.size() + " cups to check");
            LocalDateTime currentDate = currentGame.getGameDate();
            
            for (Competition cup : cups) {
                if (cup == null) {
                    Log.error(Log.ENGINE_AUTHORITY, "AuthorityManager", "Found null cup in list");
                    continue;
                }
                
                // Only process CUP type competitions (a charity cup is drawn and played by CharityCups)
                if (!Competition.COMPETITION_CUP.equals(cup.getCompetitionType()) || cup.isContinental()
                        || com.rndmodgames.futtoboru.engine.cup.CharityCups.isCharity(cup)) {
                    continue;
                }
                
                Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Checking cup: " + cup.getName());
                
                // Get or create current edition
                CompetitionEdition edition = getCurrentCupEdition(cup, currentDate);
                if (edition == null) {
                    // Check if there's an edition from script that hasn't started yet
                    edition = findUpcomingEdition(cup, currentDate);
                    
                    if (edition == null) {
                        if ((cup.getEditions() != null && !cup.getEditions().isEmpty())
                                || com.rndmodgames.futtoboru.engine.cup.NationalCups.ownCalendar(cup)) {
                            // SCO-CUP: a cup on its country's calendar is opened by rule (generateNextCupStaging)
                            // P2-3: between editions; the next one is staged in May (checkNewSeasonGeneration).
                            // Making one here gave an "FA Cup 1889" of the 12 league clubs in February 1889.
                            continue;
                        }
                        if (!com.rndmodgames.futtoboru.engine.cup.NationalCups.opens(cup,
                                com.rndmodgames.futtoboru.engine.cup.NationalCups.seasonOf(cup, currentDate.toLocalDate()))) {
                            // C2-18a: the test matches (played by the pyramid) and a cup before its first season (the
                            // League Cup in 1888) never get an edition; this gave an empty "test matches 1888"
                            continue;
                        }
                        edition = createNewCupEdition(cup, currentDate);
                    } else {
                        // Activate the upcoming edition on the calendar's opening day (P2-14; the cup creation
                        // script runs that day too)
                        SeasonCalendar opening = com.rndmodgames.futtoboru.engine.cup.NationalCups.calendarOf(cup,
                                currentDate.toLocalDate()); // SCO-CUP: the FA Cup's is forCupDate(date).withCup(id)
                        if (!currentDate.toLocalDate().isBefore(opening.cupOpens())) {
                            edition.setStartDate(currentDate);
                            edition.setEndDate(opening.cupEnd()); // P2-11: past the final
                            Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Activated upcoming cup edition: " + edition.getName());
                        } else {
                            continue; // Not yet time to start this cup
                        }
                    }
                }
                
                // Add league to allLeagues list if it's missing (ensures it shows up in UI)
                if (currentGame.getAllLeagues() != null) {
                    boolean found = false;
                    for (Competition comp : currentGame.getAllLeagues()) {
                        if (comp.getName() != null && comp.getName().equals(cup.getName())) {
                            found = true;
                            break;
                        }
                    }
                    if (!found) {
                        currentGame.getAllLeagues().add(cup);
                    }
                }
                
                // SLC-65 (C2-12b): a cup with a groups stage draws its sections on the first draw day, then its
                // knockout once every section match is played
                if (checkCupGroups(cup, edition, currentDate)) {
                    continue;
                }

                // Check if cup needs initial draw: on or after the calendar's first draw day (P2-14)
                if (needsCupDraw(edition)) {
                    LocalDate drawDay = cupCalendar(cup, edition, currentDate).cupFirstDraw();
                    // FIX-CUPDRAW: the qualifying rounds are drawn when the cup opens and played in the autumn (they
                    // were drawn with the first round proper in January: no tie at all from October to January)
                    List<LocalDateTime> qualifying = currentDate.toLocalDate().isBefore(drawDay)
                            ? earlyQualifyingDates(currentGame, cup, edition, currentDate.toLocalDate()) : null;
                    if (qualifying == null && currentDate.toLocalDate().isBefore(drawDay)) {
                        Log.debug(Log.ENGINE_AUTHORITY, "AuthorityManager", cup.getName() + " is drawn on " + drawDay);
                        continue;
                    }
                    Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Generating cup draw for: " + cup.getName());
                    generateCupDraw(cup, edition, qualifying);
                } else {
                    Log.debug(Log.ENGINE_AUTHORITY, "AuthorityManager", "Cup " + cup.getName() + " already has matches scheduled");
                }
            }
        } catch (Exception e) {
            Log.error(Log.ENGINE_AUTHORITY, "AuthorityManager", "Error in checkAndScheduleCupDraws()", e);
            Log.error(Log.ENGINE_AUTHORITY, e);
        }
    }
    
    /**
     * Find an edition that hasn't started yet
     */
    private CompetitionEdition findUpcomingEdition(Competition cup, LocalDateTime currentDate) {
        if (cup.getEditions() == null) return null;
        
        // LOAD-02: the not yet opened edition of the season the date belongs to (was a match on the name "1888-89");
        // a later season's data edition is reference (D17) and never opens
        String season = com.rndmodgames.futtoboru.data.Season.label(
                SeasonCalendar.defaultStartYearOf(currentDate.toLocalDate())); // ARG-PLAY-2b: the cups' reckoning
        for (CompetitionEdition edition : cup.getEditions()) {
            if (edition.getStartDate() == null && DatabaseLoader.getInstance().isPlayEdition(edition)
                    && edition.getName() != null && edition.getName().contains(season)) {
                return edition;
            }
        }
        return null;
    }
    
    /**
     * Get current cup edition that covers the current date
     */
    private CompetitionEdition getCurrentCupEdition(Competition cup, LocalDateTime currentDate) {
        if (cup.getEditions() == null || cup.getEditions().isEmpty()) {
            return null;
        }
        
        // Find edition that covers current date
        for (CompetitionEdition edition : cup.getEditions()) {
            if (edition.getStartDate() != null && edition.getEndDate() != null) {
                if (!currentDate.isBefore(edition.getStartDate()) && 
                    !currentDate.isAfter(edition.getEndDate())) {
                    return edition;
                }
            }
        }
        
        return null;
    }
    
    /**
     * Create a new cup edition for the current season
     */
    private CompetitionEdition createNewCupEdition(Competition cup, LocalDateTime currentDate) {
        CompetitionEdition edition = new CompetitionEdition();
        edition.setId(ids().nextId());
        edition.setName(cup.getName() + " " + currentDate.getYear());
        edition.setStartDate(currentDate);
        edition.setEndDate(SeasonCalendar.forCupDate(currentDate).cupEnd()); // P2-11: past the final
        
        // Get participant clubs (all clubs from leagues)
        List<Long> participantIds = getCupParticipantClubs();
        edition.setParticipantClubsIds(participantIds);
        edition.setParticipantClubs(participantIds.size());
        
        if (cup.getEditions() == null) {
            cup.setEditions(new ArrayList<>());
        }
        cup.getEditions().add(edition);
        
        Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Created new cup edition: " + edition.getName() + 
            " with " + participantIds.size() + " participants");
        
        return edition;
    }
    
    /**
     * Get list of club IDs that should participate in cups
     * For now, uses all clubs from all leagues
     */
    private List<Long> getCupParticipantClubs() {
        List<Long> clubIds = new ArrayList<>();
        
        if (mainAuthority != null && mainAuthority.getLeagues() != null) {
            for (League league : mainAuthority.getLeagues()) {
                if (league.getLeagueClubs() != null) {
                    for (Club club : league.getLeagueClubs()) {
                        if (club != null && club.getId() != null) {
                            clubIds.add(club.getId());
                        }
                    }
                }
            }
        }
        
        return clubIds;
    }

    /**
     * SLC-65 (C2-12b): the groups stage of a cup that has one this season ({@code CupGroupStage}): the sections are
     * drawn on the calendar's first draw day, their matches on its group days; once every section match is played the
     * section winners are drawn into the knockout on the calendar's round dates. AI clubs and the player's alike.
     *
     * @return true while the groups stage owns the edition (the plain first draw must not run)
     */
    private boolean checkCupGroups(Competition cup, CompetitionEdition edition, LocalDateTime currentDate) {
        com.rndmodgames.futtoboru.engine.cup.CupStructure.Stage stage = com.rndmodgames.futtoboru.engine.cup.CupGroupStage
                .stageOf(currentGame, cup, edition);
        if (stage == null || edition.getChampionsId() != null) {
            return false;
        }
        if (edition.getSections().isEmpty()) {
            SeasonCalendar calendar = cupCalendar(cup, edition, currentDate);
            if (currentDate.toLocalDate().isBefore(calendar.cupFirstDraw())) {
                return true;
            }
            List<Match> made = com.rndmodgames.futtoboru.engine.cup.CupGroupStage.drawSections(currentGame, cup,
                    edition, stage, calendar.cupGroupDays(),
                    Futtoboru.randomOf(game).fork("cup-groups:" + cup.getId() + ":" + edition.getId()));
            sectionsDrawnLetter(cup, edition, made);
            return true;
        }
        for (Match m : getMatchesForEdition(edition)) {
            if (m.getRound() != null) {
                return false; // the knockout is drawn: the bracket path runs it
            }
        }
        if (!com.rndmodgames.futtoboru.engine.cup.CupGroupStage.complete(edition)) {
            return true;
        }
        List<Long> winners = com.rndmodgames.futtoboru.engine.cup.CupGroupStage.qualifiers(edition);
        Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", edition.getName() + ": sections done, " + winners.size()
                + " clubs into the knockout");
        if (winners.size() == 1) {
            completeCupEdition(cup, edition, currentGame.getClubById(winners.get(0)));
        } else {
            generateCupDraw(cup, edition, null, winners);
        }
        return true;
    }

    /** SLC-65: the player's club's section in a letter (its clubs and its match days); none when it is not drawn. */
    private void sectionsDrawnLetter(Competition cup, CompetitionEdition edition, List<Match> made) {
        Club player = currentGame.getCurrentClub();
        MessageManager messages = game.getGameEngine() != null ? game.getGameEngine().getMessageManager() : null;
        com.rndmodgames.futtoboru.data.CupSection section = player != null
                ? com.rndmodgames.futtoboru.engine.cup.CupGroupStage.sectionOf(edition, player.getId()) : null;
        if (messages == null || section == null) {
            return;
        }
        StringBuilder clubs = new StringBuilder();
        for (Long id : section.getClubIds()) {
            Club c = currentGame.getClubById(id);
            clubs.append("\n  ").append(c != null ? c.getName() : "?");
        }
        StringBuilder fixtures = new StringBuilder();
        for (Match m : made) {
            if (player.getId().equals(m.getHomeClubId()) || player.getId().equals(m.getAwayClubId())) {
                Club h = currentGame.getClubById(m.getHomeClubId());
                Club a = currentGame.getClubById(m.getAwayClubId());
                fixtures.append("\n  ").append(m.getMatchDateTime().toLocalDate()).append("  ")
                        .append(h != null ? h.getName() : "?").append(" v ").append(a != null ? a.getName() : "?");
            }
        }
        Message letter = messages.createAuthorityAnnouncement(
                com.rndmodgames.localization.LanguageModLoader.format("msg_cup_sections_title", cup.getName()),
                com.rndmodgames.localization.LanguageModLoader.format("msg_cup_sections_body", cup.getName(),
                        section.getNumber(), clubs.toString(), fixtures.toString(), section.getQualify()));
        messages.deliverMessage(letter);
    }

    /**
     * Check if cup needs an initial draw (no matches scheduled yet)
     */
    boolean needsCupDraw(CompetitionEdition edition) {
        if (edition.getParticipantClubsIds() == null || edition.getParticipantClubsIds().isEmpty()) {
            return false;
        }
        // A-01: a cup already won, or one whose ties are all played (no longer in any club's fixtures, the recorder
        // removes them), was drawn: drawing it again made a second bracket of the same edition, on next season's
        // dates, played alongside the next edition
        if (edition.getChampionsId() != null) {
            return false;
        }
        
        // Check if any matches exist for this edition, to play or played
        for (Club club : currentGame.getAllClubs()) {
            if (club == null) {
                continue;
            }
            for (List<Match> list : java.util.Arrays.asList(club.getScheduledMatches(), club.getPlayedMatches())) {
                if (list == null) {
                    continue;
                }
                for (Match match : list) {
                    if (match != null && match.getCompetitionEditionId() != null
                            && match.getCompetitionEditionId().equals(edition.getId())) {
                        return false; // Matches already scheduled or played
                    }
                }
            }
        }
        
        return true; // No matches found, need draw
    }
    
    /**
     * P2-11: the round dates of a cup drawn today, on the era calendar (proper rounds in February and March, the
     * final on the last Saturday of March). A draw made after the season's first round date plays on the next
     * season's calendar when its final has passed, else from two weeks on, two weeks apart (never in the past).
     */
    static List<LocalDateTime> cupRoundDates(int rounds, LocalDateTime today) {
        return cupRoundDates((String) null, rounds, today);
    }

    /** {@link #cupRoundDates(int, LocalDateTime)} on the calendar of one cup competition (data id, P2-14) */
    static List<LocalDateTime> cupRoundDates(String competition, int rounds, LocalDateTime today) {
        Competition cup = new Competition();
        cup.setDataId(competition);
        return cupRoundDates(cup, rounds, today);
    }

    /** SCO-CUP: the same on the cup's own calendar (the Scottish Cup on Scotland's; the FA Cup as before) */
    static List<LocalDateTime> cupRoundDates(Competition cup, int rounds, LocalDateTime today) {
        SeasonCalendar calendar = com.rndmodgames.futtoboru.engine.cup.NationalCups.calendarOf(cup, today.toLocalDate());
        List<LocalDateTime> dates = calendar.cupRoundDates(rounds);
        if (dates.get(0).toLocalDate().isAfter(today.toLocalDate())) {
            return dates;
        }
        if (!calendar.cupFinal().isAfter(today.toLocalDate())) {
            return com.rndmodgames.futtoboru.engine.cup.NationalCups.calendar(cup, calendar.getStartYear() + 1).cupRoundDates(rounds);
        }
        Log.warn(Log.ENGINE_SCHEDULING, "AuthorityManager", "Cup drawn on " + today
                + " after the season's first round date; rounds two weeks apart from two weeks on");
        List<LocalDateTime> late = new ArrayList<>();
        LocalDateTime first = today.toLocalDate().plusWeeks(2)
                .with(java.time.temporal.TemporalAdjusters.nextOrSame(java.time.DayOfWeek.SATURDAY))
                .atTime(SeasonCalendar.KICK_OFF);
        for (int r = 0; r < rounds; r++) {
            late.add(first.plusWeeks(2L * r));
        }
        return late;
    }

    /** P2-14: the calendar of a cup edition's season (its start date's season, else today's), on that cup's rules */
    static SeasonCalendar cupCalendar(Competition cup, CompetitionEdition edition, LocalDateTime today) {
        LocalDateTime when = edition != null && edition.getStartDate() != null ? edition.getStartDate() : today;
        return com.rndmodgames.futtoboru.engine.cup.NationalCups.calendarOf(cup, when.toLocalDate()); // SCO-CUP: the cup's own calendar
    }

    /**
     * P2-14: the open draw of a cup drawn round by round. When every tie of the last drawn round is decided (its
     * winners wait in the edition's draw pool, CupBracketManager) and {@code drawDaysAfterRound} days have passed
     * since that round's date, the next round is drawn: its clubs (the winners and any byes already placed in it)
     * are paired at random from {@code fork("cup-draw:<cup>:<edition>:R<round>")}, first drawn at home, on the
     * round's calendar date. A tie of a neutral round gets its ground. Real pairings are never read (D17).
     */
    void checkCupOpenDraws() { // package: SLC-65 slice test
        try {
            if (currentGame == null || currentGame.getAllCups() == null) {
                return;
            }
            LocalDateTime currentDate = currentGame.getGameDate();
            for (Competition cup : currentGame.getAllCups()) {
                if (cup == null || !Competition.COMPETITION_CUP.equals(cup.getCompetitionType()) || cup.isContinental()
                        || com.rndmodgames.futtoboru.engine.cup.CharityCups.isCharity(cup)) {
                    continue;
                }
                CompetitionEdition edition = getCurrentCupEdition(cup, currentDate);
                if (edition == null || !edition.isOpenDraw() || edition.getChampionsId() != null) {
                    continue;
                }
                drawNextRoundIfReady(cup, edition, currentDate);
            }
        } catch (Exception e) {
            Log.error(Log.ENGINE_AUTHORITY, "AuthorityManager", "Error in checkCupOpenDraws()", e);
        }
    }

    private void drawNextRoundIfReady(Competition cup, CompetitionEdition edition, LocalDateTime currentDate) {
        int round = edition.getDrawnRounds() + 1;
        List<Match> matches = getMatchesForEdition(edition);
        List<Match> ties = new ArrayList<>();
        List<Match> before = new ArrayList<>(); // FIX-L4-CUPS: the round before's ties (not their replays)
        LocalDate previousRoundDay = null;
        int lastRound = 0;
        for (Match m : matches) {
            if (m.getRound() == null || isReplay(m)) {
                continue;
            }
            lastRound = Math.max(lastRound, m.getRound());
            if (m.getRound() == round) {
                ties.add(m);
            } else if (m.getRound() == round - 1) {
                before.add(m);
                if (m.getMatchDateTime() != null) {
                    LocalDate d = m.getMatchDateTime().toLocalDate();
                    previousRoundDay = previousRoundDay == null || d.isAfter(previousRoundDay) ? d : previousRoundDay;
                }
            }
        }
        if (ties.isEmpty()) {
            return; // the final is drawn
        }
        ties.sort(java.util.Comparator.comparing(m -> m.getBracketPosition() != null ? m.getBracketPosition() : 0));
        List<Long> clubs = new ArrayList<>();
        for (Match tie : ties) {
            if (Boolean.TRUE.equals(tie.getIsPlayed())) {
                Log.error(Log.ENGINE_AUTHORITY, "AuthorityManager", "Round " + round + " of " + edition.getName()
                        + " was played before its draw; the open draw stops for this edition");
                edition.setDrawnRounds(lastRound);
                return;
            }
            for (Long id : new Long[] { tie.getHomeClubId(), tie.getAwayClubId() }) {
                if (id != null && !clubs.contains(id)) {
                    clubs.add(id); // a bye placed in this round by the first draw
                }
            }
        }
        for (Long id : edition.getDrawPool()) {
            if (id != null && !clubs.contains(id)) {
                clubs.add(id);
            }
        }
        // FIX-L4-CUPS (L4-03): a tie of the round before still in replays by the time the round must be drawn goes
        // into the draw as "the winner of" that tie (as the FA drew them), so its round is played on its day; waiting
        // for it (a third replay on 19 October) left the first round proper undrawn on its day and the clubs drawn
        // against the qualifiers without a tie. Its slot is filled when the tie is decided (CupBracketManager)
        List<Match> pending = new ArrayList<>();
        if (clubs.size() < 2 * ties.size()) {
            LocalDate roundDay = null;
            for (Match tie : ties) {
                LocalDate d = tie.getMatchDateTime() != null ? tie.getMatchDateTime().toLocalDate() : null;
                roundDay = d != null && (roundDay == null || d.isBefore(roundDay)) ? d : roundDay;
            }
            if (roundDay == null || currentDate.toLocalDate().isBefore(roundDay.minusDays(LATE_DRAW_DAYS))) {
                return; // a tie of the round before is not decided yet, and the round can wait for it
            }
            for (Match m : before) {
                if (!clubs.contains(m.getHomeClubId()) && !clubs.contains(m.getAwayClubId())) {
                    pending.add(m);
                }
            }
            if (clubs.size() + pending.size() != 2 * ties.size()) {
                Log.warn(Log.ENGINE_AUTHORITY, "AuthorityManager", edition.getName() + " round " + round + ": "
                        + clubs.size() + " clubs and " + pending.size() + " undecided ties for " + ties.size()
                        + " ties; the draw waits");
                return;
            }
        }
        SeasonCalendar calendar = cupCalendar(cup, edition, currentDate);
        if (previousRoundDay != null
                && currentDate.toLocalDate().isBefore(previousRoundDay.plusDays(calendar.drawDaysAfterRound()))) {
            return; // drawn a few days after the round before (the Monday after a Saturday round)
        }
        if (round == edition.getQualifyingRounds() + 1 && currentDate.toLocalDate().isBefore(calendar.cupFirstDraw())) {
            return; // FIX-CUPDRAW: the qualifiers wait for the first round proper's draw day (January)
        }
        for (Match m : pending) {
            clubs.add(-m.getId()); // FIX-L4-CUPS: a place for the winner of a tie still undecided
        }
        drawRound(cup, edition, round, ties, clubs, lastRound);
    }

    /**
     * FIX-L4-CUPS: the round's draw goes ahead this many days before its day with a tie of the round before still
     * undecided (in the draw as its winner); the FA Cup's first round proper was drawn on the Monday before the
     * Saturday. Placeholder (D30).
     */
    static final int LATE_DRAW_DAYS = 5;

    /**
     * FIX-CUPDRAW: the dates of the qualifying rounds of an edition drawn on {@code drawDay} (before the first round
     * proper's draw): one early midweek cup date per round, two weeks apart, each the first one on which every club
     * that is not exempt is free (else the first one). Null when the edition has no qualifying rounds or exempt clubs,
     * its cup is not drawn round by round, or the rounds do not fit before the first draw: then the qualifying rounds
     * are drawn with the first round proper, as before.
     */
    static List<LocalDateTime> earlyQualifyingDates(SaveGame game, Competition cup, CompetitionEdition edition,
            LocalDate drawDay) {
        if (edition != null && edition.hasSourcedQualifying()) {
            // FA-QUAL65: the data's qualifying days as printed, when the cup is drawn before the first of them
            List<LocalDateTime> sourced = new ArrayList<>();
            for (String d : edition.getQualifyingDays()) {
                LocalDate day = LocalDate.parse(d);
                if (!day.isAfter(drawDay)) {
                    return null;
                }
                sourced.add(day.atTime(SeasonCalendar.KICK_OFF));
            }
            return sourced;
        }
        if (edition == null || edition.getQualifyingRounds() <= 0 || edition.getExemptClubsIds().isEmpty()) {
            return null;
        }
        SeasonCalendar calendar = cupCalendar(cup, edition, drawDay.atStartOfDay());
        if (!calendar.isOpenDraw()) {
            return null;
        }
        List<Long> others = new ArrayList<>();
        for (Long id : edition.getParticipantClubsIds()) {
            if (id != null && !edition.getExemptClubsIds().contains(id)) {
                others.add(id);
            }
        }
        List<LocalDate> candidates = calendar.qualifyingDateCandidates(drawDay);
        List<LocalDateTime> dates = new ArrayList<>();
        LocalDate notBefore = drawDay;
        for (int round = 0; round < edition.getQualifyingRounds(); round++) {
            LocalDate pick = null;
            for (LocalDate d : candidates) {
                if (d.isBefore(notBefore)) {
                    continue;
                }
                if (pick == null) {
                    pick = d; // the first that fits, if no date has every club free
                }
                boolean free = true;
                for (Long id : others) {
                    free &= SeasonCalendar.isFree(game, id, d);
                }
                if (free) {
                    pick = d;
                    break;
                }
            }
            if (pick == null) {
                return null;
            }
            dates.add(pick.atTime(SeasonCalendar.KICK_OFF));
            notBefore = pick.plusDays(calendar.daysBetweenRounds());
        }
        return dates;
    }

    /**
     * FIX-CUPDRAW: the day a cup edition's next draw is made, for the draw screen's "next draw" line: its first draw
     * (the qualifying draw when the cup opens, else the calendar's first draw day), then each open-draw round a few
     * days after the round before, the first round proper not before the calendar's first draw day. Null when every
     * round is drawn.
     */
    public static LocalDate nextDrawDay(SaveGame game, Competition cup, CompetitionEdition edition, LocalDate today) {
        if (edition == null || edition.getChampionsId() != null) {
            return null;
        }
        SeasonCalendar calendar = cupCalendar(cup, edition, today.atStartOfDay());
        LocalDate firstDraw = calendar.cupFirstDraw();
        if (!edition.isOpenDraw()) {
            if (com.rndmodgames.futtoboru.engine.cup.CupDrawGuard.isDrawn(game, edition)) {
                return null;
            }
            LocalDate opens = calendar.cupOpens();
            if (today.isBefore(firstDraw) && edition.getQualifyingRounds() > 0
                    && !edition.getExemptClubsIds().isEmpty() && calendar.isOpenDraw()) {
                return today.isBefore(opens) ? opens : today;
            }
            return today.isAfter(firstDraw) ? today : firstDraw;
        }
        int round = edition.getDrawnRounds() + 1;
        LocalDate previous = null;
        boolean more = false;
        List<Match> ties = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            for (List<Match> list : c == null ? List.<List<Match>>of()
                    : java.util.Arrays.asList(c.getScheduledMatches(), c.getPlayedMatches())) {
                for (Match m : list == null ? List.<Match>of() : list) {
                    if (m != null && edition.getId() != null && edition.getId().equals(m.getCompetitionEditionId())
                            && !ties.contains(m)) {
                        ties.add(m);
                    }
                }
            }
        }
        for (Match m : ties) {
            if (m.getRound() == null || isReplay(m)) {
                continue;
            }
            more |= m.getRound() == round;
            if (m.getRound() == round - 1 && m.getMatchDateTime() != null) {
                LocalDate d = m.getMatchDateTime().toLocalDate();
                previous = previous == null || d.isAfter(previous) ? d : previous;
            }
        }
        if (!more) {
            return null;
        }
        LocalDate day = previous != null ? previous.plusDays(calendar.drawDaysAfterRound()) : today;
        if (round == edition.getQualifyingRounds() + 1 && day.isBefore(firstDraw)) {
            day = firstDraw;
        }
        return day.isBefore(today) ? today : day;
    }

    /** FIX-CUPBOT: an entry with one qualifying round and exempt clubs draws the first round proper at once */
    static boolean drawsProperWithQualifying(CompetitionEdition edition) {
        return edition != null && edition.getQualifyingRounds() == 1 && !edition.getExemptClubsIds().isEmpty();
    }

    /** FIX-CUPDRAW: true when the club has a tie in the bracket's first round */
    private static boolean playsInRound1(List<Match> bracket, Club club) {
        if (club == null || club.getId() == null) {
            return false;
        }
        for (Match m : bracket) {
            if (m != null && m.getRound() != null && m.getRound() == 1
                    && (club.getId().equals(m.getHomeClubId()) || club.getId().equals(m.getAwayClubId()))) {
                return true;
            }
        }
        return false;
    }

    /**
     * FIX-ARG-WORLD: true when a cup's draw is the player's business, so its letter may stop time: his club is in the
     * edition, or the cup is played in his club's country (his own country without a club). Unknown country on
     * either side: true, as before.
     */
    public static boolean drawConcernsPlayer(SaveGame game, Competition cup, CompetitionEdition edition) {
        if (game == null || cup == null) {
            return true;
        }
        Club club = game.getCurrentClub();
        if (club != null && club.getId() != null && edition != null && edition.getParticipantClubsIds() != null
                && edition.getParticipantClubsIds().contains(club.getId())) {
            return true;
        }
        com.rndmodgames.futtoboru.data.Country country = club != null ? club.getCountry()
                : game.getOwner() != null ? game.getOwner().getCurrentCountry() : null;
        if (country == null || country.getId() == null || cup.getCountryId() == null) {
            return true;
        }
        return country.getId().equals(cup.getCountryId());
    }

    /** The ties of a bracket's first round */
    private static int round1Ties(List<Match> bracket) {
        int n = 0;
        int second = 0;
        for (Match m : bracket) {
            if (m != null && m.getRound() != null && m.getRound() == 1) {
                n++;
            } else if (m != null && m.getRound() != null && m.getRound() == 2 && !isReplay(m)) {
                second++;
            }
        }
        // SLC-65: the round's places, byes included: nine section winners play one first-round tie (the
        // supplementary round) before the quarter-finals; counted by its ties alone it was named the final
        return Math.max(n, 2 * second);
    }

    private static boolean isReplay(Match m) {
        return com.rndmodgames.futtoboru.engine.cup.CupBracketManager.isFollowUp(m); // C2-10: a replay or second leg
    }

    /**
     * SCO-CUP: a cup on its own country's calendar that is not the player's business (the Scottish Cup for a secretary
     * in England) is reported by one letter per round drawn, listing its ties, not a letter per tie. The FA Cup's
     * letters are as they were.
     */
    private boolean roundLetterOnly(Competition cup, CompetitionEdition edition) {
        return (com.rndmodgames.futtoboru.engine.cup.NationalCups.ownCalendar(cup) || foreignCup(cup, edition))
                && !drawConcernsPlayer(currentGame, cup, edition);
    }

    /**
     * FIX-CUP-MEMBER (D31): true for another association's cup on the default calendar (the FA Cup for River Plate's
     * manager) that his club is not in: its draws send him no letter at all, not one per tie nor one per round.
     */
    private boolean foreignCup(Competition cup, CompetitionEdition edition) {
        Club own = currentGame != null ? currentGame.getCurrentClub() : null;
        return own != null && !com.rndmodgames.futtoboru.engine.cup.NationalCups.ownCalendar(cup)
                && !com.rndmodgames.futtoboru.engine.cup.NationalCups.member(currentGame, cup, own)
                && !drawConcernsPlayer(currentGame, cup, edition);
    }

    /** SCO-CUP: the letter of a round drawn, its ties one per line (home first, then the date) */
    private void roundDrawnLetter(Competition cup, CompetitionEdition edition, String roundName, List<Match> ties) {
        MessageManager messageManager = game.getGameEngine() != null ? game.getGameEngine().getMessageManager() : null;
        if (messageManager == null || ties == null || ties.isEmpty() || foreignCup(cup, edition)) {
            return;
        }
        StringBuilder lines = new StringBuilder();
        int n = 0;
        for (Match tie : ties) {
            Club home = currentGame.getClubById(tie.getHomeClubId());
            Club away = currentGame.getClubById(tie.getAwayClubId());
            if (home == null || away == null) {
                continue;
            }
            n++;
            lines.append(LanguageModLoader.format("msg_cup_round_drawn_tie", home.getName(), away.getName(),
                    tie.getMatchDateTime() != null ? MessageManager.formatDay(tie.getMatchDateTime().getDayOfMonth(),
                            tie.getMatchDateTime().getMonthValue(), tie.getMatchDateTime().getYear()) : "")).append('\n');
        }
        if (n == 0) {
            return;
        }
        String name = edition.getName() != null ? edition.getName() : cup.getName();
        Message msg = new Message();
        msg.setCategory(MessageCategory.CUP);
        msg.setMessageType("CUP_ROUND_DRAWN");
        msg.setPriority(MessagePriority.NORMAL);
        msg.setTitle(LanguageModLoader.format("msg_cup_round_drawn_title", name, roundName));
        LetterTokens.set(msg, LanguageModLoader.format("msg_cup_round_drawn_text",
                LetterTokens.cup(cup, name), roundName, n) + "\n\n" + LetterTokens.tidy(lines.toString()));
        msg.setIsRead(false);
        msg.setIsDeleted(false);
        messageManager.deliverMessage(msg);
    }

    /**
     * FIX-L4-CUPS: a drawn tie's two places, a club id or (negative) the winner of an undecided tie of the round before.
     * In a draw with such places every tie's links are the draw's own (a winner fills only the place drawn for it).
     */
    private static void setDrawn(Match tie, Long home, Long away, boolean pendingSlots) {
        tie.setHomeClubId(home != null && home >= 0 ? home : null);
        tie.setAwayClubId(away != null && away >= 0 ? away : null);
        if (pendingSlots) {
            tie.setParentMatch1Id(home != null && home < 0 ? -home : null);
            tie.setParentMatch2Id(away != null && away < 0 ? -away : null);
        }
    }

    private void drawRound(Competition cup, CompetitionEdition edition, int round, List<Match> ties, List<Long> clubs,
            int lastRound) {
        java.util.Collections.sort(clubs); // the draw does not depend on the order the ties finished in
        com.rndmodgames.futtoboru.engine.random.RandomSource rng = Futtoboru.randomOf(game)
                .fork("cup-draw:" + cup.getId() + ":" + edition.getId() + ":R" + round);
        for (int i = clubs.size() - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            Long t = clubs.get(i);
            clubs.set(i, clubs.get(j));
            clubs.set(j, t);
        }
        // C2-11: a round its cup's structure draws regionally or seeded is paired so (same stream, after the shuffle)
        com.rndmodgames.futtoboru.engine.cup.CupStructure structure = com.rndmodgames.futtoboru.engine.cup.CupStructure
                .of(currentGame, cup, edition);
        if (structure != null) {
            String kind = structure.drawFor(com.rndmodgames.futtoboru.engine.cup.CupStructure.token(round, lastRound,
                    edition.getQualifyingRounds()));
            List<Long> paired = com.rndmodgames.futtoboru.engine.cup.CupStructure.pair(kind, clubs,
                    id -> com.rndmodgames.futtoboru.engine.cup.CupStructure.latitude(currentGame, id),
                    id -> structure.strength(currentGame, id), rng);
            clubs.clear();
            clubs.addAll(paired);
        }
        MessageManager messageManager = game.getGameEngine() != null ? game.getGameEngine().getMessageManager() : null;
        String roundName = com.rndmodgames.futtoboru.engine.cup.CupRounds.name(edition, round, ties.size() * 2);
        Club player = currentGame.getCurrentClub();
        boolean playerDrawn = false;
        boolean roundLetter = roundLetterOnly(cup, edition); // SCO-CUP
        // FIX-L4-CUPS: a negative id is the winner of the undecided tie of that id: the slot stays empty, linked to it
        boolean pendingSlots = false;
        for (Long id : clubs) {
            pendingSlots |= id != null && id < 0;
        }
        for (int i = 0; i < ties.size(); i++) {
            setDrawn(ties.get(i), clubs.get(2 * i), clubs.get(2 * i + 1), pendingSlots);
        }
        com.rndmodgames.futtoboru.engine.cup.CupClashes.redateLate(currentGame, ties,
                currentGame.getGameDate() != null ? currentGame.getGameDate().toLocalDate() : null); // FIX-LONG1
        com.rndmodgames.futtoboru.engine.cup.CupClashes.resolve(currentGame, ties); // START65-11: a League day gives way
        // R88-01: the neutral ground is known before the letters that name it
        for (Match tie : ties) {
            com.rndmodgames.futtoboru.engine.cup.NeutralVenues.assign(currentGame, cup, tie, ties, lastRound,
                    Futtoboru.randomOf(game));
        }
        for (int i = 0; i < ties.size(); i++) {
            Match tie = ties.get(i);
            setDrawn(tie, clubs.get(2 * i), clubs.get(2 * i + 1), pendingSlots);
            Club home = currentGame.getClubById(tie.getHomeClubId());
            Club away = currentGame.getClubById(tie.getAwayClubId());
            for (Club c : new Club[] { home, away }) {
                if (c == null) {
                    continue;
                }
                if (c.getScheduledMatches() == null) {
                    c.setScheduledMatches(new ArrayList<>());
                }
                if (!c.getScheduledMatches().contains(tie)) {
                    c.getScheduledMatches().add(tie);
                }
                playerDrawn |= player != null && c == player;
            }
            if (messageManager != null && home != null && away != null && !roundLetter) {
                Message result = messageManager.createCupDrawResultMessage(cup, home, away, tie.getMatchDateTime(),
                        roundName, tie.getVenue());
                if (result != null) {
                    messageManager.deliverMessage(result);
                }
            }
        }
        if (roundLetter) {
            roundDrawnLetter(cup, edition, roundName, ties);
        }
        edition.getDrawPool().clear();
        edition.setDrawnRounds(round);
        // the manager's club in the draw: the draw screen opens as for the first round (time waits for it)
        if (messageManager != null && playerDrawn) {
            Message draw = messageManager.createCupDrawMessage(cup, edition, round, roundName);
            if (draw != null) {
                messageManager.deliverMessage(draw);
            }
        }
        Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Drew " + roundName + " of " + edition.getName() + ": "
                + ties.size() + " ties");
    }

    /**
     * Generate cup draw and schedule matches. FIX-CUPDRAW: with {@code qualifyingDates} (see
     * {@link #earlyQualifyingDates}) only the qualifying rounds are drawn now, on those dates; the first round proper
     * is drawn on the calendar's first draw day by the open draw. Null: every round from the calendar, as before.
     */
    private void generateCupDraw(Competition cup, CompetitionEdition edition, List<LocalDateTime> qualifyingDates) {
        generateCupDraw(cup, edition, qualifyingDates, null);
    }

    /**
     * SLC-65: {@code knockoutClubs} not null: the knockout after a groups stage, of those clubs only (the section
     * winners in section order), a plain bracket on the calendar's round dates (the clubs over the quarter-final
     * places play the first round, the rest have byes).
     */
    private void generateCupDraw(Competition cup, CompetitionEdition edition, List<LocalDateTime> qualifyingDates,
            List<Long> knockoutClubs) {
        List<Long> entrants = knockoutClubs != null ? knockoutClubs : edition.getParticipantClubsIds();
        if (entrants == null || entrants.isEmpty()) {
            Log.error(Log.ENGINE_AUTHORITY, "AuthorityManager", "Cannot generate cup draw: no participants");
            return;
        }

        // Generate COMPLETE bracket (all rounds) using CupBracketGenerator
        LocalDateTime currentDate = currentGame.getGameDate();

        com.rndmodgames.futtoboru.engine.cup.CupBracketGenerator bracketGenerator =
            new com.rndmodgames.futtoboru.engine.cup.CupBracketGenerator(ids(),
                Futtoboru.randomOf(game).fork("cup-draw:" + cup.getId() + ":" + edition.getId()));

        // C2-11: an edition entered by its cup's structure: each club in at its round, the first round on its draw
        com.rndmodgames.futtoboru.engine.cup.CupStructure structure = knockoutClubs != null ? null
                : com.rndmodgames.futtoboru.engine.cup.CupStructure.of(currentGame, cup, edition);
        java.util.Map<Long, Integer> entryRounds = structure != null
                ? structure.entryRounds(currentGame, edition, holderBefore(cup, edition)) : null;
        if (entryRounds != null && edition.hasSourcedQualifying()) {
            // FA-QUAL65: the clubs entering at a round proper are the exempt (their letters and the cup page's "why")
            List<Long> exempt = new ArrayList<>();
            for (java.util.Map.Entry<Long, Integer> en : entryRounds.entrySet()) {
                if (en.getValue() > edition.getQualifyingRounds()) {
                    exempt.add(en.getKey());
                }
            }
            edition.setExemptClubsIds(exempt);
        }
        // FIX-L4-CUPS (L4-02): a start season's data list drawn without its structure gives the byes by level (the
        // 1965-66 League Cup: the Fourth Division in round 1, as sourced; byes were drawn among all 83 clubs)
        com.rndmodgames.futtoboru.engine.cup.CupStructure seasonStructure = structure == null && knockoutClubs == null
                && edition.getStartDate() != null
                ? com.rndmodgames.futtoboru.engine.cup.CupStructure.of(currentGame, cup,
                        com.rndmodgames.futtoboru.engine.cup.NationalCups.seasonOf(cup, edition.getStartDate().toLocalDate()))
                : null;
        List<List<Long>> byeTiers = seasonStructure != null ? seasonStructure.byeTiers(currentGame, entrants)
                : List.of(List.of(), List.of());
        List<Match> allMatches = structure != null
            ? bracketGenerator.generateStructuredBracket(
                entryRounds, cup.getId(), edition.getId(),
                rounds -> {
                    List<LocalDateTime> dates = new ArrayList<>(cupRoundDates(cup, rounds, currentDate));
                    for (int i = 0; qualifyingDates != null && i < qualifyingDates.size() && i < dates.size(); i++) {
                        dates.set(i, qualifyingDates.get(i));
                    }
                    return dates;
                },
                (round, clubs) -> com.rndmodgames.futtoboru.engine.cup.CupStructure.pair(
                    structure.drawFor(com.rndmodgames.futtoboru.engine.cup.CupStructure.token(round, Integer.MAX_VALUE,
                        edition.getQualifyingRounds())), clubs,
                    id -> com.rndmodgames.futtoboru.engine.cup.CupStructure.latitude(currentGame, id),
                    id -> structure.strength(currentGame, id),
                    Futtoboru.randomOf(game).fork("cup-draw:" + cup.getId() + ":" + edition.getId() + ":R" + round)))
        // CUP-02: an edition entered by rule plays its qualifying rounds and gives the exempt clubs their places
            : knockoutClubs != null || edition.getExemptClubsIds().isEmpty()
            ? bracketGenerator.generateCompleteBracket(
                entrants,
                cup.getId(),
                edition.getId(),
                rounds -> cupRoundDates(cup, rounds, currentDate),
                byeTiers.get(0), byeTiers.get(1))
            : bracketGenerator.generateEntryBracket(edition.getParticipantClubsIds(), edition.getExemptClubsIds(),
                edition.getQualifyingRounds(),
                com.rndmodgames.futtoboru.engine.cup.CupEntry.PROPER_CLUBS - edition.getExemptClubsIds().size(),
                cup.getId(), edition.getId(), rounds -> {
                    List<LocalDateTime> dates = new ArrayList<>(cupRoundDates(cup, rounds, currentDate));
                    for (int i = 0; qualifyingDates != null && i < qualifyingDates.size() && i < dates.size(); i++) {
                        dates.set(i, qualifyingDates.get(i));
                    }
                    return dates;
                });

        if (allMatches == null || allMatches.isEmpty()) {
            Log.error(Log.ENGINE_AUTHORITY, "AuthorityManager", "Cup bracket generation produced no matches");
            Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager: ERROR - Bracket generation returned null or empty!");
            return;
        }

        // P2-14: a cup drawn round by round (the calendar's open-draw) keeps only the first round's pairings and the
        // byes; each later round is drawn after the round before (checkCupOpenDraws). Ties of a neutral round get
        // their ground once their clubs are known (here only when the first round is already one, e.g. a final).
        int lastRound = 0;
        for (Match m : allMatches) {
            lastRound = Math.max(lastRound, m.getRound() != null ? m.getRound() : 0);
        }
        if (cupCalendar(cup, edition, currentDate).isOpenDraw()) {
            // FIX-CUPBOT: a single qualifying round before the exempt clubs is drawn with the first round proper (the
            // qualifiers take their tie's place): drawn after it, the first round proper came the day before its date
            edition.setDrawnRounds(qualifyingDates == null && drawsProperWithQualifying(edition) ? 2 : 1);
            edition.getDrawPool().clear();
        }
        for (Match m : allMatches) {
            com.rndmodgames.futtoboru.engine.cup.NeutralVenues.assign(currentGame, cup, m, allMatches, lastRound,
                    Futtoboru.randomOf(game));
        }
        
        Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager: *** BRACKET GENERATION COMPLETE ***");
        Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager: Total matches generated: " + allMatches.size());
        
        // Count matches by round
        Map<Integer, Integer> matchesByRound = new HashMap<>();
        for (Match m : allMatches) {
            if (m != null && m.getRound() != null) {
                matchesByRound.put(m.getRound(), matchesByRound.getOrDefault(m.getRound(), 0) + 1);
            }
        }
        Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager: Matches by round BEFORE adding to clubs: " + matchesByRound);
        
        com.rndmodgames.futtoboru.engine.cup.CupBracketGenerator.applyTieDays(allMatches,
                cupCalendar(cup, edition, currentDate)); // LC65-SF
        com.rndmodgames.futtoboru.engine.cup.CupClashes.resolve(currentGame, allMatches); // START65-11: a League day gives way

        MessageManager messageManager = game.getGameEngine().getMessageManager();

        // Process all matches and add to clubs
        // Strategy: Add ALL matches to ALL participating clubs so they're accessible
        // Round 1 matches: Add to specific clubs (home/away)
        // Future rounds: Add to all participating clubs (will be filtered when teams determined)
        
        int round1Count = 0;
        int round2PlusCount = 0;
        int nullRoundCount = 0;
        boolean roundLetter = roundLetterOnly(cup, edition); // SCO-CUP: one letter for the round, not one per tie
        List<Match> round1 = new ArrayList<>();
        
        Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager: Processing " + allMatches.size() + " matches from bracket generator");
        
        for (Match match : allMatches) {
            if (match == null) {
                Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager: WARNING - Null match in allMatches list!");
                continue;
            }
            
            // Debug: Log match details
            if (match.getRound() == null) {
                nullRoundCount++;
                Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager: WARNING - Match has null round! ID: " + match.getId() + 
                    ", BracketPath: " + match.getBracketPath() + ", Edition: " + match.getCompetitionEditionId());
            }
            
            // Matches already have competition info set by generator
            
            if (match.getRound() != null && match.getRound() == 1) {
                round1Count++;
                // Round 1: Add to specific clubs
                if (match.getHomeClubId() != null && match.getAwayClubId() != null) {
                    Club homeClub = currentGame.getClubById(match.getHomeClubId());
                    Club awayClub = currentGame.getClubById(match.getAwayClubId());
                    
                    if (homeClub != null) {
                        if (homeClub.getScheduledMatches() == null) {
                            homeClub.setScheduledMatches(new ArrayList<>());
                        }
                        if (!homeClub.getScheduledMatches().contains(match)) {
                            homeClub.getScheduledMatches().add(match);
                        }
                    }
                    if (awayClub != null) {
                        if (awayClub.getScheduledMatches() == null) {
                            awayClub.setScheduledMatches(new ArrayList<>());
                        }
                        if (!awayClub.getScheduledMatches().contains(match)) {
                            awayClub.getScheduledMatches().add(match);
                        }
                    }
                    
                    round1.add(match);
                    // Create cup draw result message for Round 1 matches
                    if (homeClub != null && awayClub != null && !roundLetter) {
                        Message drawResultMessage = messageManager.createCupDrawResultMessage(
                            cup, homeClub, awayClub, match.getMatchDateTime(),
                            com.rndmodgames.futtoboru.engine.cup.CupRounds.name(edition, 1, 2 * round1Ties(allMatches)),
                            match.getVenue()
                        );
                        if (drawResultMessage != null) {
                            messageManager.deliverMessage(drawResultMessage);
                        }
                    }
                }
            } else if (match.getRound() != null && match.getRound() > 1) {
                // Future rounds: Add to ALL participating clubs so matches are accessible
                // When teams are determined, they'll already be in the clubs' lists
                round2PlusCount++;
                Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager: *** ADDING FUTURE ROUND MATCH *** " + match.getBracketPath() + 
                    " (Round " + match.getRound() + ", ID: " + match.getId() + 
                    ", Date: " + match.getMatchDateTime() + ") to all " + entrants.size() + " participating clubs");
                
                int addedCount = 0;
                for (Long clubId : entrants) {
                    Club club = currentGame.getClubById(clubId);
                    if (club != null) {
                        if (club.getScheduledMatches() == null) {
                            club.setScheduledMatches(new ArrayList<>());
                        }
                        // Use ID-based check instead of contains() for reliability
                        boolean alreadyAdded = false;
                        for (Match m : club.getScheduledMatches()) {
                            if (m != null && m.getId() != null && m.getId().equals(match.getId())) {
                                alreadyAdded = true;
                                break;
                            }
                        }
                        if (!alreadyAdded) {
                            club.getScheduledMatches().add(match);
                            addedCount++;
                        }
                    }
                }
                Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager: Added match " + match.getBracketPath() + 
                    " (Round " + match.getRound() + ", ID: " + match.getId() + 
                    ", Edition: " + match.getCompetitionEditionId() + 
                    ") to " + addedCount + " clubs");
                
                // CRITICAL VERIFICATION: Check if match is actually in clubs after adding
                if (addedCount > 0) {
                    Club testClub = currentGame.getClubById(entrants.get(0));
                    if (testClub != null && testClub.getScheduledMatches() != null) {
                        boolean found = false;
                        for (Match m : testClub.getScheduledMatches()) {
                            if (m != null && m.getId() != null && m.getId().equals(match.getId())) {
                                found = true;
                                Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager: VERIFIED - Match " + match.getBracketPath() + 
                                    " is in club " + testClub.getName() + "'s scheduled matches");
                                break;
                            }
                        }
                        if (!found) {
                            Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager: ERROR - Match " + match.getBracketPath() + 
                                " was NOT found in club " + testClub.getName() + " after adding!");
                        }
                    }
                }
            } else {
                Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager: WARNING - Match with null or invalid round: " + 
                    (match.getBracketPath() != null ? match.getBracketPath() : "null") + 
                    ", Round: " + match.getRound());
            }
        }
        
        if (roundLetter && messageManager != null) {
            roundDrawnLetter(cup, edition,
                    com.rndmodgames.futtoboru.engine.cup.CupRounds.name(edition, 1, 2 * round1Ties(allMatches)), round1);
        }
        if (edition.isOpenDraw() && edition.getDrawnRounds() >= 2) {
            // FIX-CUPBOT: the first round proper's ties drawn now between two exempt clubs are announced with round 1
            int round2Ties = 0;
            for (Match match : allMatches) {
                round2Ties += match != null && match.getRound() != null && match.getRound() == 2 ? 1 : 0;
            }
            for (Match match : allMatches) {
                if (match == null || match.getRound() == null || match.getRound() != 2 || match.getHomeClubId() == null
                        || match.getAwayClubId() == null) {
                    continue;
                }
                Club home = currentGame.getClubById(match.getHomeClubId());
                Club away = currentGame.getClubById(match.getAwayClubId());
                Message drawn = home != null && away != null && !roundLetter ? messageManager.createCupDrawResultMessage(cup, home,
                        away, match.getMatchDateTime(),
                        com.rndmodgames.futtoboru.engine.cup.CupRounds.name(edition, 2, 2 * round2Ties), match.getVenue()) : null;
                if (drawn != null) {
                    messageManager.deliverMessage(drawn);
                }
            }
        }

        Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager: Processed " + round1Count + " Round 1 matches, " + 
            round2PlusCount + " Round 2+ matches, " + nullRoundCount + " matches with null round");
        
        if (round2PlusCount == 0 && allMatches.size() > round1Count) {
            Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager: CRITICAL ERROR - Expected Round 2+ matches but found none!");
            Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager: Total matches: " + allMatches.size() + ", Round 1: " + round1Count);
            // Debug: List all matches to see what's wrong
            for (Match m : allMatches) {
                if (m != null) {
                    Log.info(Log.ENGINE_AUTHORITY, "  - Match: " + m.getBracketPath() + ", Round: " + m.getRound() + 
                        ", Edition: " + m.getCompetitionEditionId());
                }
            }
        }
        
        // FINAL VERIFICATION: Count matches by round in all clubs after adding
        Map<Integer, Integer> finalMatchesByRoundInClubs = new HashMap<>();
        for (Long clubId : entrants) {
            Club club = currentGame.getClubById(clubId);
            if (club != null && club.getScheduledMatches() != null) {
                for (Match m : club.getScheduledMatches()) {
                    if (m != null && m.getCompetitionEditionId() != null && 
                        m.getCompetitionEditionId().equals(edition.getId()) &&
                        m.getRound() != null) {
                        finalMatchesByRoundInClubs.put(m.getRound(), 
                            finalMatchesByRoundInClubs.getOrDefault(m.getRound(), 0) + 1);
                    }
                }
            }
        }
        Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager: FINAL VERIFICATION - Matches by round in clubs: " + finalMatchesByRoundInClubs);
        
        // Create MANDATORY draw message for the user (to reveal the draw). FIX-DRAW: delivered on the draw day.
        // Continue stops on any mandatory draw, scheduled or not, so a letter scheduled for tomorrow left the
        // player on a "Draw" with nothing in the inbox to open (INV-01 dead end), saved only by the top bar's
        // early delivery.
        // FIX-CUPDRAW: a qualifying draw opens the draw screen only for a club in it; an exempt club sees its draw
        // when it enters (the first round proper, drawRound)
        // FIX-ARG-WORLD: and only for a cup the player's club is in or his own country runs (an English cup's draw
        // stopped time on day one for an Argentine secretary)
        Message mandatoryDrawMessage = drawConcernsPlayer(currentGame, cup, edition)
                && (qualifyingDates == null || playsInRound1(allMatches, currentGame.getCurrentClub()))
                ? messageManager.createCupDrawMessage(cup, edition, 1,
                        com.rndmodgames.futtoboru.engine.cup.CupRounds.name(edition, 1, 2 * round1Ties(allMatches)))
                : null;
        if (mandatoryDrawMessage != null) {
            messageManager.deliverMessage(mandatoryDrawMessage);
            Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Delivered mandatory cup draw message for: " + cup.getName());
        }
        
        // Log summary (already logged above with matchesByRound)
        Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Generated COMPLETE cup bracket: " + allMatches.size() + " total matches");
        // Use the matchesByRound already calculated above
        for (Map.Entry<Integer, Integer> entry : matchesByRound.entrySet()) {
            Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "  Round " + entry.getKey() + ": " + entry.getValue() + " matches");
        }
    }
    
    /**
     * Check if cup rounds need to be advanced (v1.0 - Cup Round Progression)
     */
    private void checkCupRoundProgression() {
        try {
            if (currentGame == null) {
                return;
            }
            
            List<Competition> cups = currentGame.getAllCups();
            if (cups == null || cups.isEmpty()) {
                return;
            }
            
            LocalDateTime currentDate = currentGame.getGameDate();
            
            for (Competition cup : cups) {
                if (cup == null || !Competition.COMPETITION_CUP.equals(cup.getCompetitionType()) || cup.isContinental()
                        || com.rndmodgames.futtoboru.engine.cup.CharityCups.isCharity(cup)) {
                    continue;
                }
                
                CompetitionEdition edition = getCurrentCupEdition(cup, currentDate);
                if (edition == null) {
                    continue; // No active edition
                }
                if (edition.getChampionsId() != null) {
                    continue; // already won (the bracket path completes it when the final is recorded)
                }
                
                // Check if current round is complete
                if (isCupRoundComplete(edition)) {
                    // Get winners from current round
                    List<Club> winners = getRoundWinners(edition);
                    
                    if (winners.isEmpty()) {
                        Log.error(Log.ENGINE_AUTHORITY, "AuthorityManager", "Round complete but no winners found for: " + cup.getName());
                        continue;
                    }
                    
                    if (winners.size() == 1) {
                        // Cup complete!
                        completeCupEdition(cup, edition, winners.get(0));
                    } else {
                        // Advance to next round
                        advanceCupRound(cup, edition, winners);
                    }
                }
            }
        } catch (Exception e) {
            Log.error(Log.ENGINE_AUTHORITY, "AuthorityManager", "Error in checkCupRoundProgression()", e);
            Log.error(Log.ENGINE_AUTHORITY, e);
        }
    }
    
    /**
     * Check if a cup round is complete (all matches played)
     */
    private boolean isCupRoundComplete(CompetitionEdition edition) {
        // Get all matches for this edition
        List<Match> editionMatches = getMatchesForEdition(edition);
        
        if (editionMatches.isEmpty()) {
            return false; // No matches yet
        }
        
        // Get current round number
        Integer currentRound = getCurrentRound(editionMatches);
        if (currentRound == null) {
            return false; // No round started yet
        }
        
        // Get all matches for current round
        List<Match> roundMatches = new ArrayList<>();
        for (Match match : editionMatches) {
            if (match.getRound() != null && match.getRound().equals(currentRound)) {
                roundMatches.add(match);
            }
        }
        
        if (roundMatches.isEmpty()) {
            return false; // No matches for this round
        }
        
        // Check if all round matches are played
        for (Match match : roundMatches) {
            if (match.getIsPlayed() == null || !match.getIsPlayed()) {
                return false; // Round not complete
            }
        }
        
        return true; // All matches played
    }
    
    /**
     * Get all matches for a competition edition
     */
    private List<Match> getMatchesForEdition(CompetitionEdition edition) {
        return getMatchesForEdition(edition, currentGame);
    }
    
    /**
     * Get all matches for a competition edition (with SaveGame parameter)
     */
    private List<Match> getMatchesForEdition(CompetitionEdition edition, SaveGame saveGame) {
        List<Match> matches = new ArrayList<>();
        
        if (edition == null || edition.getId() == null) {
            return matches;
        }
        
        if (saveGame == null || saveGame.getAllClubs() == null) {
            Log.error(Log.ENGINE_AUTHORITY, "AuthorityManager", "Cannot get matches for edition: SaveGame is null");
            return matches;
        }
        
        // Search through all clubs' scheduled and played matches
        for (Club club : saveGame.getAllClubs()) {
            if (club == null) {
                continue;
            }
            
            // Check scheduled matches
            if (club.getScheduledMatches() != null) {
                for (Match match : club.getScheduledMatches()) {
                    if (match != null && match.getCompetitionEditionId() != null &&
                        match.getCompetitionEditionId().equals(edition.getId())) {
                        if (!matches.contains(match)) {
                            matches.add(match);
                        }
                    }
                }
            }
            
            // Check played matches
            if (club.getPlayedMatches() != null) {
                for (Match match : club.getPlayedMatches()) {
                    if (match != null && match.getCompetitionEditionId() != null &&
                        match.getCompetitionEditionId().equals(edition.getId())) {
                        if (!matches.contains(match)) {
                            matches.add(match);
                        }
                    }
                }
            }
        }
        
        return matches;
    }
    
    /**
     * Get current round number from matches
     */
    private Integer getCurrentRound(List<Match> editionMatches) {
        Integer maxRound = null;
        
        for (Match match : editionMatches) {
            if (match.getRound() != null) {
                if (maxRound == null || match.getRound() > maxRound) {
                    maxRound = match.getRound();
                }
            }
        }
        
        return maxRound;
    }
    
    /**
     * Get winners from current round
     */
    private List<Club> getRoundWinners(CompetitionEdition edition) {
        List<Club> winners = new ArrayList<>();
        
        // Get current round
        List<Match> editionMatches = getMatchesForEdition(edition);
        Integer currentRound = getCurrentRound(editionMatches);
        if (currentRound == null) {
            return winners;
        }
        
        // Get all matches for current round
        for (Match match : editionMatches) {
            if (match.getRound() != null && match.getRound().equals(currentRound) &&
                match.getIsPlayed() != null && match.getIsPlayed()) {
                
                // Determine winner
                Club winner = getMatchWinner(match);
                if (winner != null) {
                    winners.add(winner);
                }
            }
        }
        
        return winners;
    }
    
    /**
     * Get winner of a match (or null if draw)
     */
    private Club getMatchWinner(Match match) {
        if (match.getHomeGoals() == null || match.getAwayGoals() == null) {
            return null;
        }
        
        if (match.getHomeGoals() > match.getAwayGoals()) {
            return currentGame.getClubById(match.getHomeClubId());
        } else if (match.getAwayGoals() > match.getHomeGoals()) {
            return currentGame.getClubById(match.getAwayClubId());
        }
        
        // Draw - need replay (handled separately)
        return null;
    }
    
    /**
     * Advance cup to next round
     */
    private static int lastRoundOf(List<Match> matches, int atLeast) {
        int last = atLeast;
        for (Match m : matches) {
            last = Math.max(last, m.getRound() != null ? m.getRound() : 0);
        }
        return last;
    }

    private void advanceCupRound(Competition cup, CompetitionEdition edition, List<Club> winners) {
        if (winners.isEmpty()) {
            Log.error(Log.ENGINE_AUTHORITY, "AuthorityManager", "Cannot advance round: no winners");
            return;
        }
        
        // Get next round number
        List<Match> editionMatches = getMatchesForEdition(edition);
        Integer currentRound = getCurrentRound(editionMatches);
        Integer nextRound = (currentRound != null) ? currentRound + 1 : 1;
        
        // Get winner IDs
        List<Long> winnerIds = new ArrayList<>();
        for (Club winner : winners) {
            if (winner != null && winner.getId() != null) {
                winnerIds.add(winner.getId());
            }
        }
        
        if (winnerIds.isEmpty()) {
            Log.error(Log.ENGINE_AUTHORITY, "AuthorityManager", "Cannot advance round: no valid winner IDs");
            return;
        }
        
        // Generate next round draw
        List<Match> nextRoundMatches = competitionScheduler.competitionDraw(cup, winnerIds);
        
        if (nextRoundMatches == null || nextRoundMatches.isEmpty()) {
            Log.error(Log.ENGINE_AUTHORITY, "AuthorityManager", "Next round draw generated no matches");
            return;
        }
        
        // Schedule next round matches on the next cup date of the era calendar (P2-11), else 2 weeks from now
        LocalDateTime currentDate = currentGame.getGameDate();
        LocalDateTime nextRoundDate = (com.rndmodgames.futtoboru.engine.cup.NationalCups.ownCalendar(cup) ? com.rndmodgames.futtoboru.engine.cup.NationalCups.calendarOf(cup, currentDate.toLocalDate())
                : SeasonCalendar.forCupDate(currentDate)).nextCupDateAfter(currentDate.toLocalDate());
        if (nextRoundDate == null) {
            nextRoundDate = currentDate.toLocalDate().plusWeeks(2)
                    .with(java.time.temporal.TemporalAdjusters.nextOrSame(java.time.DayOfWeek.SATURDAY))
                    .atTime(SeasonCalendar.KICK_OFF);
        }
        
        MessageManager messageManager = game.getGameEngine().getMessageManager();
        String roundName = com.rndmodgames.futtoboru.engine.cup.CupRounds.name(edition, nextRound, winnerIds.size());
        
        for (Match match : nextRoundMatches) {
            match.setMatchType(Match.CUP_MATCH);
            match.setCompetitionId(cup.getId());
            match.setCompetitionEditionId(edition.getId());
            match.setRound(nextRound);
            match.setMatchDateTime(nextRoundDate);
            match.setIsProposed(false);
            match.setIsAccepted(true);
            match.setIsPlayed(false);
            // R88-01b: the neutral ground is known before the letter that names it
            com.rndmodgames.futtoboru.engine.cup.NeutralVenues.assign(currentGame, cup, match, nextRoundMatches,
                    lastRoundOf(editionMatches, nextRound), Futtoboru.randomOf(game));
            
            // Add to clubs' scheduled matches
            Club homeClub = currentGame.getClubById(match.getHomeClubId());
            Club awayClub = currentGame.getClubById(match.getAwayClubId());
            
            if (homeClub != null) {
                if (homeClub.getScheduledMatches() == null) {
                    homeClub.setScheduledMatches(new ArrayList<>());
                }
                homeClub.getScheduledMatches().add(match);
            }
            if (awayClub != null) {
                if (awayClub.getScheduledMatches() == null) {
                    awayClub.setScheduledMatches(new ArrayList<>());
                }
                awayClub.getScheduledMatches().add(match);
            }
            
            // Create cup draw message (FIX-CUP-MEMBER: none for another association's cup)
            if (homeClub != null && awayClub != null && !foreignCup(cup, edition)) {
                Message drawMessage = messageManager.createCupDrawResultMessage(
                    cup, homeClub, awayClub, nextRoundDate, roundName, match.getVenue()
                );
                if (drawMessage != null) {
                    messageManager.deliverMessage(drawMessage);
                }
            }
        }
        
        Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Advanced cup to " + roundName + ": " + 
            nextRoundMatches.size() + " matches for " + cup.getName());
    }
    
    /**
     * Complete cup and declare winner
     * Public method to allow CupBracketManager to trigger completion
     */
    public void completeCupEdition(Competition cup, CompetitionEdition edition, Club winner) {
        completeCupEdition(cup, edition, winner, null);
    }
    
    /**
     * Complete cup and declare winner (with optional SaveGame parameter)
     * Public method to allow CupBracketManager to trigger completion
     * 
     * @param cup The cup competition
     * @param edition The competition edition
     * @param winner The winning club
     * @param saveGame Optional SaveGame instance (if null, uses this.currentGame)
     */
    public void completeCupEdition(Competition cup, CompetitionEdition edition, Club winner, SaveGame saveGame) {
        if (winner == null) {
            Log.error(Log.ENGINE_AUTHORITY, "AuthorityManager", "Cannot complete cup: winner is null");
            return;
        }
        
        // Use provided SaveGame or fall back to currentGame
        SaveGame gameToUse = saveGame != null ? saveGame : currentGame();
        if (gameToUse == null) {
            Log.error(Log.ENGINE_AUTHORITY, "AuthorityManager", "Cannot complete cup: SaveGame is null");
            return;
        }
        
        // Once only: the bracket path (CupBracketManager) and checkCupRoundProgression can both get here
        if (edition.getChampionsId() != null) {
            Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Cup already complete: " + edition.getName());
            return;
        }

        // Store winner
        edition.setChampionsId(winner.getId());

        // Runner-up: the other finalist of the bracket final (P2-7)
        Match finalMatch = findPlayedFinal(edition, winner, gameToUse);
        Club runnerUp = finalMatch != null ? getMatchLoser(finalMatch, winner, gameToUse) : null;
        if (runnerUp != null) {
            edition.setRunnersUpId(runnerUp.getId());
            Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Cup runner-up saved: " + runnerUp.getName() + " (ID: " + runnerUp.getId() + ")");
        }
        
        // Log completion details
        Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Cup completion saved - Champion ID: " + edition.getChampionsId() + 
            ", Runner-up ID: " + edition.getRunnersUpId());
        
        // CHARITY-01: a charity cup has its own ending (stature, supporters' mood, one letter to the clubs in it)
        if (com.rndmodgames.futtoboru.engine.cup.CharityCups.isCharity(cup)) {
            com.rndmodgames.futtoboru.engine.cup.CharityCups.onComplete(gameToUse,
                    charityData(), game.getGameEngine().getMessageManager(), cup, edition, winner);
            return;
        }

        // Create cup completion message
        MessageManager messageManager = game.getGameEngine().getMessageManager();
        String score = com.rndmodgames.futtoboru.engine.cup.CupCeremony.scoreLine(finalMatch, winner, runnerUp);
        Message completionMessage = createCupCompletionMessage(cup, edition, winner, runnerUp, score);
        if (completionMessage != null) {
            messageManager.deliverMessage(completionMessage);
        }
        // CUP65-08: the player's club won it: the winners' letter (the honour itself is entered at the final)
        Club mine = gameToUse.getCurrentClub();
        if (mine != null && mine.getId() != null && mine.getId().equals(winner.getId())
                && !com.rndmodgames.futtoboru.engine.internationals.NationalJob.deskOnly(gameToUse)) {
            messageManager.deliverMessage(com.rndmodgames.futtoboru.engine.cup.CupCeremony.wonLetter(
                    edition.getName() != null ? edition.getName() : cup.getName(), winner, runnerUp, score));
        }
        
        Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Cup complete: " + cup.getName() + " won by " + winner.getName());
    }
    
    /**
     * The played final of a cup edition: the last round of the bracket, the latest played match of that round
     * that the winner took part in (a replay of the final if there was one). Null if not found.
     */
    private Match findPlayedFinal(CompetitionEdition edition, Club winner, SaveGame saveGame) {
        List<Match> matches = getMatchesForEdition(edition, saveGame);
        Integer finalRound = getCurrentRound(matches);
        Match found = null;
        if (finalRound == null) {
            return null;
        }
        for (Match match : matches) {
            if (finalRound.equals(match.getRound()) && match.getIsPlayed() != null && match.getIsPlayed()
                    && (winner.getId().equals(match.getHomeClubId()) || winner.getId().equals(match.getAwayClubId()))) {
                if (found == null || (match.getMatchDateTime() != null && found.getMatchDateTime() != null
                        && match.getMatchDateTime().isAfter(found.getMatchDateTime()))) {
                    found = match;
                }
            }
        }
        return found;
    }

    /**
     * Get loser of a match (opposite of winner)
     */
    private Club getMatchLoser(Match match, Club winner) {
        return getMatchLoser(match, winner, currentGame);
    }
    
    /**
     * Get loser of a match (opposite of winner) with explicit SaveGame
     */
    private Club getMatchLoser(Match match, Club winner, SaveGame saveGame) {
        if (match == null || winner == null || saveGame == null) {
            return null;
        }
        
        Club homeClub = saveGame.getClubById(match.getHomeClubId());
        Club awayClub = saveGame.getClubById(match.getAwayClubId());
        
        if (homeClub != null && homeClub.getId().equals(winner.getId())) {
            return awayClub;
        } else if (awayClub != null && awayClub.getId().equals(winner.getId())) {
            return homeClub;
        }
        
        return null;
    }
    
    /**
     * Create cup completion message
     */
    private Message createCupCompletionMessage(Competition cup, CompetitionEdition edition, Club winner,
            Club runnerUp, String score) {
        Message message = new Message();
        message.setCategory(MessageCategory.CUP);
        message.setMessageType("CUP_COMPLETE");
        message.setPriority(MessagePriority.URGENT);
        // edition name in the title: MessageManager drops a second message with the same type and title
        message.setTitle(LanguageModLoader.format("msg_cup_complete_title",
                edition != null && edition.getName() != null ? edition.getName() : cup.getName()));

        StringBuilder content = new StringBuilder();
        content.append(LanguageModLoader.format("msg_cup_complete_text", LetterTokens.cup(cup, cup.getName()),
                LetterTokens.club(winner)));
        // CUP65-08: the runner-up and the score of the final
        if (score != null) {
            content.append("\n\n").append(score);
        }
        if (runnerUp != null) {
            content.append("\n\n").append(LanguageModLoader.format("msg_cup_complete_runner_up", LetterTokens.club(runnerUp)));
        }
        
        LetterTokens.set(message, content.toString()); // LINK-ALL-03
        message.setIsRead(false);
        message.setIsDeleted(false);
        
        return message;
    }
    
    /**
     * Check for cup matches that ended in draws and schedule replays (v1.0 - Cup Replay Handling)
     */
    private void checkCupReplays() {
        try {
            if (currentGame == null) {
                return;
            }
            
            List<Competition> cups = currentGame.getAllCups();
            if (cups == null || cups.isEmpty()) {
                return;
            }
            
            LocalDateTime currentDate = currentGame.getGameDate();
            
            for (Competition cup : cups) {
                if (cup == null || !Competition.COMPETITION_CUP.equals(cup.getCompetitionType()) || cup.isContinental()
                        || com.rndmodgames.futtoboru.engine.cup.CharityCups.isCharity(cup)) {
                    continue;
                }
                
                CompetitionEdition edition = getCurrentCupEdition(cup, currentDate);
                if (edition == null) {
                    continue;
                }
                
                // Check all matches for this edition
                List<Match> editionMatches = getMatchesForEdition(edition);
                
                for (Match match : editionMatches) {
                    if (match.getBracketPath() != null) {
                        continue; // bracket ties: replays come from the result path (CupBracketManager), not from here
                    }
                    // Check if match is played and ended in a draw
                    if (match.getIsPlayed() != null && match.getIsPlayed() &&
                        match.getHomeGoals() != null && match.getAwayGoals() != null &&
                        match.getHomeGoals().equals(match.getAwayGoals())) {
                        
                        // Check if replay already scheduled
                        if (!isReplayScheduled(match, edition)) {
                            scheduleCupReplay(match, cup, edition);
                        }
                    }
                }
            }
        } catch (Exception e) {
            Log.error(Log.ENGINE_AUTHORITY, "AuthorityManager", "Error in checkCupReplays()", e);
            Log.error(Log.ENGINE_AUTHORITY, e);
        }
    }
    
    /**
     * Check if a replay is already scheduled for a tied match
     */
    private boolean isReplayScheduled(Match originalMatch, CompetitionEdition edition) {
        if (originalMatch == null || edition == null) {
            return false;
        }
        
        // Check if a replay match exists (same clubs, same round, later date)
        List<Match> editionMatches = getMatchesForEdition(edition);
        LocalDateTime originalDate = originalMatch.getMatchDateTime();
        
        for (Match match : editionMatches) {
            if (match == null || match.equals(originalMatch)) {
                continue; // Skip the original match
            }
            
            // Check if this is a replay (same clubs, same round, later date)
            if (match.getHomeClubId() != null && match.getAwayClubId() != null &&
                originalMatch.getHomeClubId() != null && originalMatch.getAwayClubId() != null &&
                match.getRound() != null && originalMatch.getRound() != null &&
                match.getRound().equals(originalMatch.getRound())) {
                
                // Check if clubs match (could be swapped home/away)
                boolean clubsMatch = 
                    (match.getHomeClubId().equals(originalMatch.getHomeClubId()) && 
                     match.getAwayClubId().equals(originalMatch.getAwayClubId())) ||
                    (match.getHomeClubId().equals(originalMatch.getAwayClubId()) && 
                     match.getAwayClubId().equals(originalMatch.getHomeClubId()));
                
                if (clubsMatch && match.getMatchDateTime() != null && originalDate != null &&
                    match.getMatchDateTime().isAfter(originalDate)) {
                    return true; // Replay already scheduled
                }
            }
        }
        
        return false;
    }
    
    /**
     * Schedule a cup replay for a tied match (7 days later)
     */
    private void scheduleCupReplay(Match originalMatch, Competition cup, CompetitionEdition edition) {
        if (originalMatch == null || cup == null || edition == null) {
            return;
        }
        
        // Create replay match (swap home/away)
        Match replay = new Match();
        replay.setHomeClubId(originalMatch.getAwayClubId()); // Swap home/away
        replay.setAwayClubId(originalMatch.getHomeClubId());
        replay.setVenue(originalMatch.getVenue()); // P2-14: a neutral tie is replayed at its ground
        replay.setMatchType(Match.CUP_MATCH);
        replay.setCompetitionId(cup.getId());
        replay.setCompetitionEditionId(edition.getId());
        replay.setRound(originalMatch.getRound());
        // P2-11: the following Saturday, else midweek, when both clubs are free and before the next round
        java.time.LocalDate today = currentGame.getGameDate().toLocalDate();
        LocalDateTime nextRound = com.rndmodgames.futtoboru.engine.cup.NationalCups.calendarOfMatch(currentGame, originalMatch,
                originalMatch.getMatchDateTime().toLocalDate())
                .nextCupDateAfter(originalMatch.getMatchDateTime().toLocalDate()); // SCO-CUP: the cup's own calendar
        replay.setMatchDateTime(SeasonCalendar.replayDate(currentGame, originalMatch, today,
                nextRound != null ? nextRound.toLocalDate() : null));
        replay.setIsProposed(false);
        replay.setIsAccepted(true);
        replay.setIsPlayed(false);
        
        // Add to clubs' scheduled matches
        Club homeClub = currentGame.getClubById(replay.getHomeClubId());
        Club awayClub = currentGame.getClubById(replay.getAwayClubId());
        
        if (homeClub != null) {
            if (homeClub.getScheduledMatches() == null) {
                homeClub.setScheduledMatches(new ArrayList<>());
            }
            homeClub.getScheduledMatches().add(replay);
        }
        if (awayClub != null) {
            if (awayClub.getScheduledMatches() == null) {
                awayClub.setScheduledMatches(new ArrayList<>());
            }
            awayClub.getScheduledMatches().add(replay);
        }
        
        // Create replay message
        MessageManager messageManager = game.getGameEngine().getMessageManager();
        if (homeClub != null && awayClub != null) {
            Message replayMessage = createCupReplayMessage(cup, homeClub, awayClub, replay.getMatchDateTime());
            if (replayMessage != null) {
                messageManager.deliverMessage(replayMessage);
            }
        }
        
        Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Scheduled cup replay: " + 
            (homeClub != null ? homeClub.getName() : "Unknown") + " v " + 
            (awayClub != null ? awayClub.getName() : "Unknown") + 
            " on " + replay.getMatchDateTime());
    }
    
    /**
     * Create cup replay message
     */
    private Message createCupReplayMessage(Competition cup, Club homeClub, Club awayClub, LocalDateTime replayDate) {
        Message message = new Message();
        message.setCategory(MessageCategory.CUP);
        message.setMessageType("CUP_REPLAY");
        message.setPriority(MessagePriority.NORMAL);
        message.setTitle(LanguageModLoader.format("msg_cup_replay_title", cup.getName()));

        StringBuilder content = new StringBuilder();
        content.append(LanguageModLoader.format("msg_cup_replay_text", LetterTokens.cup(cup, cup.getName()),
                LetterTokens.club(homeClub), LetterTokens.club(awayClub), formatDate(replayDate)));
        
        LetterTokens.set(message, content.toString()); // LINK-ALL-03
        message.setIsRead(false);
        message.setIsDeleted(false);
        
        return message;
    }
    
    /**
     * Format date for messages (helper method)
     */
    private String formatDate(LocalDateTime date) {
        if (date == null) {
            return LanguageModLoader.getValue("msg_tba");
        }
        return MessageManager.formatDay(date.getDayOfMonth(), date.getMonthValue(), date.getYear());
    }

    /**
     * Check if any competition needs a new season edition generated
     * CRITICAL FIX: Now checks more frequently (not just July) and also after league completion
     */
    private void checkNewSeasonGeneration() {
        LocalDateTime currentDate = currentGame.getGameDate();
        if (currentDate == null) return;
        
        // Check leagues - now checks every month, not just July
        // This ensures seasons are generated even if league completes outside of July
        if (currentGame.getMainAuthority() != null && currentGame.getMainAuthority().getLeagues() != null) {
            for (League league : com.rndmodgames.futtoboru.engine.season.Leagues.all(currentGame)) {
                // G-08: never while a season is still being played (the 1889-90 season was generated on 1 January
                // 1889 with the old clubs) or while its re-election waits for the annual meeting
                if (league == null || league.isLapsed() || isSeasonRunning(league) || reElection.isPending(league)
                        || movesPending(league) || foundingDue(league)) { // LG-1892f, FIX-DIV3, FOUND-DIV3
                    continue;
                }
                if (dissolvedBy(league, currentDate)) { // ARG-PLAY-7: its body is gone, the league lapses
                    lapseDissolved(league, currentDate);
                    continue;
                }
                if (needsNextSeasonGeneration(league, currentDate) && !rollCallWaits(league, currentDate)
                        && !voteWaits(league, currentDate)) { // FIX-SECTION-VOTE
                    generateNextSeason(league, currentDate);
                }
            }
        }
        
        // Check cups
        if (currentGame.getAllCups() != null) {
            for (Competition cup : currentGame.getAllCups()) {
                if (!com.rndmodgames.futtoboru.engine.cup.CharityCups.isCharity(cup)
                        && needsNextCupStaging(cup, currentDate)) {
                    generateNextCupStaging(cup, currentDate);
                }
            }
        }
    }
    
    /**
     * Check and generate next season for a specific league
     * Called after league completion to ensure new season is created immediately
     */
    private void checkAndGenerateNextSeasonForLeague(League league) {
        if (league == null) return;
        
        LocalDateTime currentDate = currentGame.getGameDate();
        if (currentDate == null) return;
        
        if (!league.isLapsed() && !reElection.isPending(league) && !movesPending(league) // LG-1892f, FIX-DIV3
                && !foundingDue(league) // FOUND-DIV3
                && !dissolvedBy(league, currentDate) // ARG-PLAY-7: checkNewSeasonGeneration lapses it
                && needsNextSeasonGeneration(league, currentDate) && !rollCallWaits(league, currentDate)
                && !voteWaits(league, currentDate)) { // FIX-SECTION-VOTE
            Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Generating next season for " + league.getName() + " after completion");
            generateNextSeason(league, currentDate);
        }
    }

    /**
     * ARG-PLAY-7: true when the league's body (its competition's {@code authority}) was dissolved on or before
     * {@code day}: the 1891 Argentine league, whose association lapsed after its one season (dissolved 1892). Only
     * asked between seasons (never while one is being played), so a season under way is always finished.
     */
    private static boolean dissolvedBy(League league, LocalDateTime day) {
        if (league == null || day == null || league.getDataId() == null || DatabaseLoader.getInstance() == null) {
            return false;
        }
        java.time.LocalDate gone = DatabaseLoader.getInstance().getCompetitionDissolved(league.getDataId());
        return gone != null && !day.toLocalDate().isBefore(gone) && !isSeasonRunning(league);
    }

    /**
     * ARG-PLAY-7: the league lapses (its clubs stay in the world outside any league: friendlies, tours, and a league
     * the data founds later) and the inbox says why the year has no championship.
     */
    private void lapseDissolved(League league, LocalDateTime day) {
        com.rndmodgames.futtoboru.engine.season.SecondDivision.lapse(currentGame, league, day.getYear());
        if (game == null || game.getGameEngine() == null || game.getGameEngine().getMessageManager() == null) {
            return;
        }
        Message msg = new Message();
        msg.setCategory(MessageCategory.AUTHORITY);
        msg.setMessageType(MSG_LEAGUE_DISSOLVED);
        msg.setPriority(MessagePriority.NORMAL);
        msg.setTitle(LanguageModLoader.format("league_dissolved_title", league.getName()));
        LetterTokens.set(msg, LanguageModLoader.format("league_dissolved_text",
                LetterTokens.league(league, league.getName()), String.valueOf(day.getYear())));
        msg.setIsRead(false);
        msg.setIsDeleted(false);
        game.getGameEngine().getMessageManager().deliverMessage(msg);
    }

    /** ARG-PLAY-7: the letter that a league lapsed with its dissolved body */
    public static final String MSG_LEAGUE_DISSOLVED = "LEAGUE_DISSOLVED";

    /** @return true when a club of the league has a played league match */
    private static boolean hasPlayedLeagueMatches(League league) {
        for (Club club : league.getLeagueClubs()) {
            if (club == null || club.getPlayedMatches() == null) {
                continue;
            }
            for (Match m : club.getPlayedMatches()) {
                if (m != null && m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH) {
                    return true;
                }
            }
        }
        return false;
    }

    /** @return true when the league's latest season has no final table yet (it is being played or about to be) */
    private static boolean isSeasonRunning(League league) {
        if (league.getEditions() == null || league.getEditions().isEmpty()) {
            return false;
        }
        CompetitionEdition last = league.getEditions().get(league.getEditions().size() - 1);
        return last != null && last.getFinalStandings().isEmpty();
    }

    /**
     * LOAD-02: the day a generated League season starts: the opening day of the season's own data calendar
     * ({@code season.json} {@code calendar}, a later season pack) when the data has one, else 1 September (the rule
     * before season packs; a season without its own calendar plays on the latest earlier one's dates).
     */
    public static LocalDateTime nextSeasonStart(int startYear) {
        if (com.rndmodgames.futtoboru.engine.temporal.CalendarRules.declares(startYear)) {
            return SeasonCalendar.forSeason(startYear).leagueOpening().atStartOfDay();
        }
        return LocalDateTime.of(startYear, 9, 1, 0, 0); // SEASON-WINDOW-OK: the England League before season packs
    }

    /**
     * FIX-SOUTHERN-ROLL (D31): a data-founded league whose next edition would take a club out of a season still being
     * played (Southern League Division One finishing before Division Two) is made once that season is over.
     */
    private boolean rollCallWaits(League league, LocalDateTime currentDate) {
        return com.rndmodgames.futtoboru.engine.season.LeagueRollCall.waitsForAnotherSeason(currentGame,
                DatabaseLoader.getInstance(), league, nextSeasonYear(league, currentDate), currentDate);
    }

    /**
     * FIX-SECTION-VOTE (D31): placeholder (D30): days before its opening a league's next season is made even while
     * another league's vote may still take one of its clubs (a club elected away later has its fixtures expunged,
     * {@link com.rndmodgames.futtoboru.engine.season.Leagues#leave}).
     */
    static final int VOTE_WAIT_LIMIT_DAYS = 7;

    /**
     * FIX-SECTION-VOTE (D31): the league's next season (its fixtures) waits while another league's annual vote may
     * still elect one of its clubs away; up to {@link #VOTE_WAIT_LIMIT_DAYS} before its opening day.
     */
    private boolean voteWaits(League league, LocalDateTime currentDate) {
        int startYear = nextSeasonYear(league, currentDate);
        LocalDateTime opening = ownCalendar(league)
                ? SeasonCalendar.forSeason(startYear, league.calendarKey()).leagueOpening().atStartOfDay()
                : nextSeasonStart(startYear);
        if (!currentDate.isBefore(opening.minusDays(VOTE_WAIT_LIMIT_DAYS))) {
            return false;
        }
        return reElection.voteMayTakeFrom(league, opening);
    }

    private boolean needsNextSeasonGeneration(League league, LocalDateTime currentDate) {
        // Find if an edition for the upcoming year already exists
        int nextYear = nextSeasonYear(league, currentDate);
        String nextSeasonNameFragment = seasonLabel(league, nextYear); // "1899-00", not "1899-0"
        // SCO-1890: a league on its own calendar rolls over on its own day (Scotland: 1 June), not England's
        if (ownCalendar(league) && currentDate.toLocalDate().isBefore(
                SeasonCalendar.forSeason(nextYear - 1, league.calendarKey()).rolloverDay())) {
            return false;
        }
        // ARG65-07: every level of a promotion-only pyramid has its final table first
        if (!com.rndmodgames.futtoboru.engine.season.PyramidRollCall.ready(currentGame, league, nextYear)) {
            return false;
        }

        for (CompetitionEdition edition : league.getEditions()) {
            // LOAD-02: a data edition of a season other than the start season is reference (D17), never the
            // season of play: the next season is generated from the game's own vote
            if (!DatabaseLoader.getInstance().isPlayEdition(edition)) {
                continue;
            }
            if (edition.getName() != null && edition.getName().contains(nextSeasonNameFragment)) {
                return false; // Already exists
            }
        }
        return true;
    }

    private void generateNextSeason(League league, LocalDateTime currentDate) {
        Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Generating next season for league: " + league.getName());
        
        CompetitionEdition nextEdition = new CompetitionEdition();
        nextEdition.setId(ids().nextId());
        int startYear = nextSeasonYear(league, currentDate);
        nextEdition.setName(league.getName() + " " + seasonLabel(league, startYear));

        if (ownCalendar(league)) { // SCO-1890: the season on its country's calendar (Scotland: August to May)
            SeasonCalendar own = SeasonCalendar.forSeason(startYear, league.calendarKey());
            nextEdition.setStartDate(own.leagueOpening().atStartOfDay());
            nextEdition.setEndDate(own.leagueEnd());
        } else {
            nextEdition.setStartDate(nextSeasonStart(startYear));
            nextEdition.setEndDate(SeasonCalendar.forSeason(startYear).leagueEnd()); // P2-11: mid-April
        }
        // PACK-ARG67Z: a season whose dated format prints its last day ends on it (Primera B 1968: 14 July, not 15 Dec)
        nextEdition.setEndDate(com.rndmodgames.futtoboru.engine.season.LeagueFormat.endOf(league.getDataId(), startYear,
                nextEdition.getStartDate(), nextEdition.getEndDate()));
        // PROMO-91 / FIX-LEAGUE-ENTRY: an AI-only data-founded league (Scottish, Irish, Southern) takes the season's sourced
        // members: newcomers join, movers change division, clubs gone leave; no edition for the season: nothing changes
        com.rndmodgames.futtoboru.engine.season.LeagueRollCall.apply(currentGame, DatabaseLoader.getInstance(),
                league, startYear, currentDate, Futtoboru.randomOf(game));
        // ARG65-07: a pyramid whose links promote without relegating (Argentina 1965: the Primera 18 to 20) moves its clubs
        com.rndmodgames.futtoboru.engine.season.PyramidRollCall.apply(currentGame, league, startYear,
                game != null && game.getGameEngine() != null ? game.getGameEngine().getMessageManager() : null);
        // LD-11: a detail change asked for this league in a running game applies now, before the LD-10 crossing
        com.rndmodgames.futtoboru.engine.foreign.DetailChanges.atRollover(currentGame, league, startYear,
                Futtoboru.randomOf(game), currentDate.toLocalDate());
        // LD-10: a club promoted or relegated into a level of other detail changes with it (all Full: nothing)
        com.rndmodgames.futtoboru.engine.foreign.DetailCrossing.atRollover(currentGame, league, startYear,
                Futtoboru.randomOf(game), currentDate.toLocalDate());
        
        com.rndmodgames.futtoboru.engine.era.ClubDissolution.purge(currentGame, league); // ER66-08: a folded club stays out
        // The League's clubs now (G-08: after the re-election vote, if there was one), not a copy of the last season
        if (league.getLeagueClubs() != null) {
            for (Club club : league.getLeagueClubs()) {
                if (club != null && !nextEdition.getParticipantClubsIds().contains(club.getId())) {
                    nextEdition.getParticipantClubsIds().add(club.getId());
                }
            }
            nextEdition.setParticipantClubs(nextEdition.getParticipantClubsIds().size());
        }

        league.getEditions().add(nextEdition);
        
        // CRITICAL: Generate fixtures for the new season
        // This ensures the league can be played immediately
        // ER66-06b: an Argentine split year opens the Metropolitano's zones instead of one double round robin
        List<com.rndmodgames.futtoboru.data.Match> fixtures = 
            com.rndmodgames.futtoboru.engine.season.SplitYear.splits(league, startYear)
                ? com.rndmodgames.futtoboru.engine.season.SplitYear.open(currentGame, league, nextEdition, startYear)
                : fixtureGenerator.generateLeagueFixtures(league, nextEdition.getStartDate(), nextEdition.getEndDate());
        Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Generated " + fixtures.size() + " fixtures for new season: " + nextEdition.getName());
        
        // The league table is reset when the previous season completes (completeLeagueSeason, P2-6), not here:
        // this edition can be generated while the previous season is still being played.

// Inform user via Inbox
        MessageManager messageManager = game.getGameEngine().getMessageManager();
        Message msg = new Message();
        msg.setCategory(MessageCategory.SYSTEM);
        msg.setMessageType("NEW_SEASON"); // ARG68-05: a type of its own, never null
        msg.setPriority(MessagePriority.NORMAL);
        msg.setTitle(LanguageModLoader.format("msg_new_season_title", nextEdition.getName()));
        msg.setPlainTextMessage(LanguageModLoader.format("msg_new_season_text", nextEdition.getName()));
        msg.setIsRead(false);
        msg.setIsDeleted(false);
        messageManager.deliverMessage(msg);
        welcomeToNewSeason(messageManager, league, nextEdition, fixtures);
    }

    /**
     * ARG68-12 (D31): the league welcome of a rolled-over season, once its fixtures exist, to the player's club when it
     * plays in the league: format, zone, dates and its first fixture (the season opened by the data did the same).
     */
    private void welcomeToNewSeason(MessageManager messageManager, League league, CompetitionEdition edition,
            List<com.rndmodgames.futtoboru.data.Match> fixtures) {
        Club mine = currentGame.getCurrentClub();
        if (mine == null || mine.getId() == null || league.getLeagueClubs() == null || fixtures == null
                || fixtures.isEmpty() || !league.getLeagueClubs().contains(mine)) {
            return;
        }
        LocalDateTime first = null;
        LocalDateTime last = null;
        com.rndmodgames.futtoboru.data.Match firstOwn = null;
        for (com.rndmodgames.futtoboru.data.Match m : fixtures) {
            LocalDateTime at = m == null ? null : m.getMatchDateTime();
            if (at == null) {
                continue;
            }
            first = first == null || at.isBefore(first) ? at : first;
            last = last == null || at.isAfter(last) ? at : last;
            boolean own = mine.getId().equals(m.getHomeClubId()) || mine.getId().equals(m.getAwayClubId());
            if (own && (firstOwn == null || at.isBefore(firstOwn.getMatchDateTime()))) {
                firstOwn = m;
            }
        }
        if (first == null) {
            return;
        }
        last = ScriptsManager.splitSeasonEnd(league, first, last);
        Club opponent = null;
        if (firstOwn != null) {
            Long other = mine.getId().equals(firstOwn.getHomeClubId()) ? firstOwn.getAwayClubId() : firstOwn.getHomeClubId();
            opponent = other != null ? currentGame.getClubById(other) : null;
        }
        Message welcome = messageManager.createLeagueWelcomeMessage(league, mine, first, last, opponent,
                firstOwn != null ? firstOwn.getMatchDateTime() : null);
        if (welcome != null) {
            messageManager.deliverMessage(welcome);
        }
    }

    private boolean needsNextCupStaging(Competition cup, LocalDateTime currentDate) {
        if (cup == null || cup.isContinental()) {
            return false; // CONT-09: a continental cup makes its editions itself (ContinentalCups)
        }
        // P2-3: not on 1 January (a 1889-90 cup was drawn and played in January 1889, alongside the 1888-89
        // season), and not while the edition being played has no winner yet. P2-14: the next edition opens on its
        // season calendar's opening day (October, with the qualifying rounds), like the first one; it is drawn on
        // the calendar's draw day (checkAndScheduleCupDraws), not at once
        boolean national = com.rndmodgames.futtoboru.engine.cup.NationalCups.ownCalendar(cup);
        int nextYear = com.rndmodgames.futtoboru.engine.cup.NationalCups.seasonOf(cup, currentDate.toLocalDate()); // SCO-CUP: England's reckoning for the FA Cup
        SeasonCalendar nextCalendar = com.rndmodgames.futtoboru.engine.cup.NationalCups.calendar(cup, nextYear);
        if (currentDate.toLocalDate().isBefore(nextCalendar.cupOpens())) {
            return false;
        }
        if (com.rndmodgames.futtoboru.engine.cup.NationalCups.suspended(cup, nextYear)) {
            return false; // SCO-CUP2: not played that season (a war): no edition, no draw
        }
        if (!com.rndmodgames.futtoboru.engine.cup.NationalCups.opens(cup, nextYear)) {
            return false; // C2-18a: the test matches (a second FA Cup of 51 clubs in 1889-90), a cup before its first season
        }
        // SCO-CUP: a cup on its country's calendar opens a season only up to its first draw (a cup joining the game in
        // April 1890 waits for 1890-91) and only with two clubs that may enter it
        if (national && (currentDate.toLocalDate().isAfter(nextCalendar.cupFirstDraw())
                || !com.rndmodgames.futtoboru.engine.cup.NationalCups.hasMembers(currentGame, cup, 2))) {
            return false;
        }
        CompetitionEdition current = getCurrentCupEdition(cup, currentDate);
        if (current != null && current.getChampionsId() == null && !current.isAbandoned()) {
            return false;
        }
        String nextSeasonNameFragment = com.rndmodgames.futtoboru.engine.cup.NationalCups.label(cup, nextYear); // "1899-00", not "1899-0"; ARG67-19: "1969" on a calendar-year country's calendar
        
        for (CompetitionEdition edition : cup.getEditions()) {
            if (!DatabaseLoader.getInstance().isPlayEdition(edition)) {
                continue; // LOAD-02: a later season's data edition is reference (D17)
            }
            if (edition.getName() != null && edition.getName().contains(nextSeasonNameFragment)) {
                return false; // Already exists
            }
            if (edition.getStartDate() != null && com.rndmodgames.futtoboru.engine.cup.NationalCups.seasonOf(cup,
                    edition.getStartDate().toLocalDate()) == nextYear) {
                // FIX-L4-CUPS (L4-06): this season's edition already opened under another name ("1965 FA Charity
                // Shield"): once it was played on 14 August a second "FA Charity Shield 1965-66" of no clubs opened
                return false;
            }
        }
        return true;
    }

    private void generateNextCupStaging(Competition cup, LocalDateTime currentDate) {
        Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Generating next season staging for cup: " + cup.getName());
        
        CompetitionEdition nextEdition = new CompetitionEdition();
        nextEdition.setId(ids().nextId());
        int startYear = com.rndmodgames.futtoboru.engine.cup.NationalCups.seasonOf(cup, currentDate.toLocalDate()); // SCO-CUP: the cup's own reckoning
        nextEdition.setName(cup.getName() + " " + com.rndmodgames.futtoboru.engine.cup.NationalCups.label(cup, startYear));

        // Set dates for cup staging (SCO-CUP: on the cup's own calendar; the FA Cup's is forCupDate(date).withCup(id))
        nextEdition.setStartDate(currentDate);
        nextEdition.setEndDate(com.rndmodgames.futtoboru.engine.cup.NationalCups.calendarOf(cup, currentDate.toLocalDate()).cupEnd()); // P2-11
        
        // CUP-02: the entry by rule from this save's world (every club with an XI and a ground; exempt by last
        // season's run here), never a copy of last year's list nor a later season's real entry (D17)
        CompetitionEdition lastEdition = null;
        for (int i = cup.getEditions().size() - 1; i >= 0 && lastEdition == null; i--) {
            CompetitionEdition e = cup.getEditions().get(i);
            if (DatabaseLoader.getInstance().isPlayEdition(e)) {
                lastEdition = e;
            }
        }
        // C2-11: a cup with a dated structure for the season enters its clubs by it (exempt rounds by level, opt-in
        // decliners); without one (the FA Cup before 1927-28, every legacy save) the entry is as before
        com.rndmodgames.futtoboru.engine.cup.CupStructure structure = com.rndmodgames.futtoboru.engine.cup.CupStructure
                .of(currentGame, cup, startYear);
        com.rndmodgames.futtoboru.engine.cup.CupEntry.Entry entry = structure != null
                ? structure.entry(currentGame, cup, lastEdition)
                : com.rndmodgames.futtoboru.engine.cup.CupEntry.next(
                currentGame, cup, lastEdition, getMatchesForEdition(lastEdition),
                com.rndmodgames.futtoboru.engine.cup.NationalCups.calendar(cup, startYear).earlyRoundsAfterFirstDraw(), cupFormatOf(cup, startYear),
                com.rndmodgames.futtoboru.engine.cup.Qualification.at(cup.getDataId(), startYear), startYear); // C2-13: exemptions are edges
        nextEdition.setParticipantClubsIds(new ArrayList<>(entry.entrants()));
        nextEdition.setParticipantClubs(entry.entrants().size());
        nextEdition.setExemptClubsIds(new ArrayList<>(entry.exempt()));
        nextEdition.setQualifyingRounds(entry.qualifyingRounds());

        cup.getEditions().add(nextEdition);
        Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", nextEdition.getName() + ": " + entry.entrants().size()
                + " entrants, " + entry.exempt().size() + " exempt, " + entry.qualifyingRounds()
                + " qualifying rounds for " + entry.places() + " places");
        cupEntryLetter(cup, nextEdition, entry);
        cupOptInLetter(cup, nextEdition);

        // P2-14: drawn on the calendar's draw day by checkAndScheduleCupDraws (January), not on the opening day
        Log.info(Log.ENGINE_AUTHORITY, "AuthorityManager", "Opened the next cup edition: " + nextEdition.getName()
                + ", drawn from " + cupCalendar(cup, nextEdition, currentDate).cupFirstDraw());
    }

    /** C2-11: the winners of the edition before {@code edition} of the cup (the holders), or null */
    private static Long holderBefore(Competition cup, CompetitionEdition edition) {
        Long holder = null;
        for (CompetitionEdition e : cup.getEditions()) {
            if (e == edition) {
                return holder;
            }
            if (e != null && DatabaseLoader.getInstance().isPlayEdition(e)) {
                holder = e.getChampionsId();
            }
        }
        return holder;
    }

    /**
     * GD-PACK2: the season's entry rule (edition {@code format}) when the pack has one for the new edition; null
     * (every edition of the shipped core data, until the 16 Dec pack) keeps the placeholders. A rule, not reference.
     */
    private static com.rndmodgames.futtoboru.system.data.CupFormat cupFormatOf(Competition cup, int startYear) {
        com.rndmodgames.futtoboru.system.data.GameData data = DatabaseLoader.getInstance().getGameData();
        return data == null || cup.getDataId() == null ? null
                : data.cupFormat(cup.getDataId(), com.rndmodgames.futtoboru.data.Season.label(startYear));
    }

    /**
     * START65-12: the player's club is asked whether it enters a cup that has an {@code optIn} structure (the League
     * Cup of 1965-66), before the cup's first draw; any other cup and every legacy save sends nothing.
     */
    public void cupOptInLetter(Competition cup, CompetitionEdition edition) {
        currentGame(); // TAC66-02: called from the scripts, after a Load the stored game was the one before it
        MessageManager messageManager = game.getGameEngine() != null ? game.getGameEngine().getMessageManager() : null;
        if (cup == null || edition == null || edition.getStartDate() == null || messageManager == null) {
            return;
        }
        com.rndmodgames.futtoboru.engine.cup.CupStructure structure = com.rndmodgames.futtoboru.engine.cup.CupStructure
                .of(currentGame, cup, com.rndmodgames.futtoboru.engine.cup.NationalCups.seasonOf(cup,
                        edition.getStartDate().toLocalDate()));
        java.time.LocalDate replyBy = cupCalendar(cup, edition, edition.getStartDate()).cupFirstDraw().minusDays(1);
        com.rndmodgames.futtoboru.engine.cup.CupOptIn.send(currentGame, edition, structure, messageManager, replyBy);
    }

    /** FIX-L4-CUPS: true when the edition's entry is its qualification record's alone (closed: no club applies) */
    static boolean closedEntry(Competition cup, CompetitionEdition edition) {
        if (cup == null || cup.getDataId() == null || edition == null || edition.getStartDate() == null) {
            return false;
        }
        com.rndmodgames.futtoboru.engine.cup.Qualification.Rule rule = com.rndmodgames.futtoboru.engine.cup.Qualification
                .at(cup.getDataId(), com.rndmodgames.futtoboru.engine.cup.NationalCups.seasonOf(cup,
                        edition.getStartDate().toLocalDate()));
        return rule != null && rule.closed();
    }

    /** CUP-02: the player's club hears whether and how it is in the next cup, with the reason (a "why" line) */
    void cupEntryLetter(Competition cup, CompetitionEdition edition,
            com.rndmodgames.futtoboru.engine.cup.CupEntry.Entry entry) {
        Club own = currentGame().getCurrentClub(); // TAC66-02: the game being played (a script calls this)
        MessageManager messageManager = game.getGameEngine() != null ? game.getGameEngine().getMessageManager() : null;
        if (own == null || messageManager == null) {
            return;
        }
        String text;
        boolean member = com.rndmodgames.futtoboru.engine.cup.NationalCups.member(currentGame, cup, own);
        if (!member && !com.rndmodgames.futtoboru.engine.cup.NationalCups.ownCalendar(cup)) {
            return; // FIX-CUP-MEMBER (D31): another association's cup (the FA Cup for River Plate) sends no letter
        }
        if (!entry.entrants().contains(own.getId()) && closedEntry(cup, edition)) {
            return; // FIX-L4-CUPS (L4-06): a cup of qualifiers only (the Charity Shield's two clubs) writes to them alone
        }
        if (!member) {
            // SCO-CUP: the why line of a cup abroad (an English club and the Scottish Cup)
            com.rndmodgames.futtoboru.data.Country country = cup.getCountryId() != null
                    ? DatabaseLoader.getInstance().getCountryById(cup.getCountryId()) : null;
            String where = country != null ? country.getCommonName() : "";
            text = LanguageModLoader.format("msg_cup_entry_other_country", LetterTokens.cup(cup, edition.getName()),
                    entry.entrants().size(), LetterTokens.country(country, where), LetterTokens.club(own));
            Message msg = new Message();
            msg.setCategory(MessageCategory.CUP);
            msg.setMessageType("CUP_OPENS_ABROAD");
            msg.setPriority(MessagePriority.LOW);
            msg.setTitle(LanguageModLoader.format("msg_cup_entry_title", edition.getName()));
            LetterTokens.set(msg, text);
            msg.setIsRead(false);
            msg.setIsDeleted(false);
            messageManager.deliverMessage(msg);
            return;
        }
        switch (entry.reasonFor(own)) {
        case EXEMPT:
            text = LanguageModLoader.format("fix_r88_entry_exempt", LetterTokens.club(own),
                    LetterTokens.cup(cup, edition.getName()), qualifyingPhrase(entry.qualifyingRounds()), entry.entrants().size());
            break;
        case QUALIFYING:
            text = LanguageModLoader.format("fix_r88_entry_qualifying", LetterTokens.club(own),
                    LetterTokens.cup(cup, edition.getName()), qualifyingPhrase(entry.qualifyingRounds()), entry.entrants().size() - entry.exempt().size(), entry.places());
            break;
        case DIRECT:
            text = LanguageModLoader.format("msg_cup_entry_direct", LetterTokens.club(own),
                    LetterTokens.cup(cup, edition.getName()),
                    entry.entrants().size());
            break;
        case CUT:
            text = LanguageModLoader.format("msg_cup_entry_cut", LetterTokens.club(own),
                    LetterTokens.cup(cup, edition.getName()));
            break;
        default:
            text = LanguageModLoader.format("msg_cup_entry_none", LetterTokens.club(own),
                    LetterTokens.cup(cup, edition.getName()));
            break;
        }
        Message msg = new Message();
        msg.setCategory(MessageCategory.CUP);
        msg.setMessageType("CUP_ENTRY"); // R88-03
        msg.setPriority(MessagePriority.NORMAL);
        msg.setTitle(LanguageModLoader.format("msg_cup_entry_title", edition.getName()));
        LetterTokens.set(msg, text);
        msg.setIsRead(false);
        msg.setIsDeleted(false);
        messageManager.deliverMessage(msg);
    }

    /** R88-03: "1 qualifying round" / "2 qualifying rounds" */
    public static String qualifyingPhrase(int rounds) {
        return LanguageModLoader.format(rounds == 1 ? "fix_r88_qualifying_one" : "fix_r88_qualifying_many", rounds);
    }
}
