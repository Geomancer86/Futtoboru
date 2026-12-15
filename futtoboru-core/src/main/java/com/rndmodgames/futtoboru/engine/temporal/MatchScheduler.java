package com.rndmodgames.futtoboru.engine.temporal;

import java.math.BigDecimal;
import com.rndmodgames.futtoboru.engine.finances.Money;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Comparator;

import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.engine.cup.NeutralVenues;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;

/**
 * Match Scheduler v1
 * 
 *  - Solve the friendly match requests
 *  - Put a time to the scheduled matches
 *  - Make sure the league matches are scheduled on free stadiums and timeslots to maximize attendance/etc.
 *  
 * NOTE:
 *  - as the matches are played by two teams we need to make sure we only simulate once, for example only take care of the HOME teams,
 *      and after the match is played, attach the match result to the AWAY team and call it done
 * 
 * 
 * @author Geomancer86
 */
public class MatchScheduler {

    //
    private Futtoboru game;
    
    /**
     * G-12a: the admission a club charges, by its standing and the kind of match (economy.json; before, a fixed 1d
     * friendly, 2d League, 2.5d Cup for every club).
     */
    BigDecimal ticketPrice(Club seller, Match match) {
        // FIX-ECORATE: one price for the sale and the gate book's forecast (GatePrice.salePounds)
        return com.rndmodgames.futtoboru.engine.finances.GatePrice.salePounds(game.getCurrentGame(), seller,
                economyOf(seller, match), match, matchDay(match));
    }

    private java.time.LocalDate matchDay(Match match) {
        return match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate()
                : game.getCurrentGame().getGameDate().toLocalDate();
    }

    private com.rndmodgames.futtoboru.data.ClubEconomy economyOf(Club seller, Match match) {
        java.time.LocalDate day = matchDay(match);
        return com.rndmodgames.futtoboru.engine.finances.ClubEconomies.of(game.getCurrentGame(), seller, day);
    }

    //
    public MatchScheduler(Futtoboru parent) {
        
        //
        this.game = parent;
    }
    
    /**
     * Returns true if the Club has a Match TODAY (save game current game date)
     */
    public boolean checkClubMatchDay(Club club) {
        
        // Null check: unemployed players don't have a club
        if (club == null) {
            return false;
        }
        
        Log.info(Log.ENGINE_SCHEDULING, "CHECKING IF TODAY IS A MATCH DAY!");
        
        // Null check: club might not have scheduled matches initialized
        if (club.getScheduledMatches() == null) {
            return false;
        }
        
        // TODO: do not recreate the comparator every time
        Comparator<Match> comparatorChronological = (match1, match2) -> match1.getMatchDateTime()
                                                             .compareTo(match2.getMatchDateTime());
        
        // TODO: not required to do on every turn, only on insert new scheduled match
        // Sort
        Collections.sort(club.getScheduledMatches(), comparatorChronological);
        
        // Check we have at least one match
        if (!club.getScheduledMatches().isEmpty()) {
            
            // Find the next match that is ready to play (both teams determined and date matches)
            LocalDateTime today = game.getCurrentGame().getGameDate();
            
            for (Match match : club.getScheduledMatches()) {
                // Skip matches that aren't ready (teams not determined)
                if (match.getHomeClubId() == null || match.getAwayClubId() == null) {
                    continue; // Future round match, teams not yet determined
                }
                
                // Skip matches already played
                if (match.getIsPlayed() != null && match.getIsPlayed()) {
                    continue;
                }

                // A-01: a cup tie of a later round, listed by every entrant, is the club's only when it plays in it
                if (!club.getId().equals(match.getHomeClubId()) && !club.getId().equals(match.getAwayClubId())) {
                    continue;
                }
                
                // Check if match date is today
                if (match.getMatchDateTime() != null && match.getMatchDateTime().toLocalDate().equals(today.toLocalDate())) {
                    Log.info(Log.ENGINE_SCHEDULING, "MATCH DAY! " + match.getBracketPath() + " on " + today);
                    return true;
                }
            }
        }
        
        return false;
    }
    
    /**
     * Check Club Scheduled Matches
     * 
     *  - Sell tickets for upcoming matches
     *  - Only sell tickets for matches that haven't been played
     *  - Only sell tickets within a reasonable time window before the match (7 days)
     */
    /** ENG65C-03 (placeholder, D30): an aimed sale's day sells its even share give or take this much */
    static final double AIM_SPREAD = 0.25;

    public void checkClubSheduledMatches(Club club) {
        
        // DAY-PERF: no line per club per day here (every club, every day: noise and a share of the day's cost)
        // Get current game date
        java.time.LocalDateTime currentDate = game.getCurrentGame().getGameDate();
        
        /**
         * Iterate all scheduled matches
         * 
         *  - add money to the club balance depending on the tickets sold
         *  - random tickets by day
         *  - randomize by club reputation TODO
         *  - sales should stop if the stadium is full
         *  
         *  TODO: all club stadiums
         *  P2-12: only the home club sells tickets (no gate share in 1888-89; see below)
         *  TODO: friendly match fees
         *  TODO: differentiate between match and league matches so the ticket values are different
         */
        for (Match scheduled : club.getScheduledMatches()) {
            
            // BUG FIX: Skip matches that have already been played
            if (scheduled.getIsPlayed() != null && scheduled.getIsPlayed()) {
                continue;
            }
            
            // P2-3: only the two clubs of a match sell tickets for it. A cup tie of a later round sits in every
            // entrant's list until its clubs are known: it logged a "cannot find club" error every day, and once
            // its clubs were known every other entrant sold tickets for it too.
            if (club.getId() == null || !(club.getId().equals(scheduled.getHomeClubId())
                    || club.getId().equals(scheduled.getAwayClubId()))) {
                continue;
            }
            if (scheduled.getHomeClubId() == null || scheduled.getAwayClubId() == null) {
                continue; // the opponent is not decided yet: no tickets until it is
            }
            if (com.rndmodgames.futtoboru.engine.cup.CupRounds.undrawn(game.getCurrentGame(), scheduled)) {
                continue; // FIX-CUPBOT: a bye placed by the first draw is paired again at its round's draw
            }
            // U-08 / P2-12: only the home club sells tickets and books the gate, for friendlies, league and cup
            // matches alike: the visitors play at its ground. Before P2-12 the away club of a league or cup match
            // sold tickets too (against its own ground's capacity), so each gate was booked twice and the away club
            // was paid for it. No gate share or visitors' guarantee is modelled for 1888-89 (none sourced for that
            // season). The FA required a gate share for the visitors in cup ties only after Chatham's open-ground
            // run of 1888-89 (docs/data/history/GROUNDS_1888-89.md, "Chatham: the Great Lines"; Wikipedia,
            // Chatham Town F.C.): a later season's rule, to come from data when seasons after 1888-89 need it.
            // P2-14: at a neutral ground the club drawn at home runs the sale; the gate follows the season's rule.
            if (!club.getId().equals(scheduled.getHomeClubId())) {
                continue;
            }
            
            // BUG FIX: Only sell tickets for matches scheduled in the future
            if (scheduled.getMatchDateTime() == null) {
                Log.warn(Log.ENGINE_SCHEDULING, "MatchScheduler: Skipping match with no date");
                continue;
            }
            
            // BUG FIX: Only sell tickets starting 7 days before the match
            // This prevents selling tickets for matches scheduled months in advance
            java.time.temporal.ChronoUnit daysUnit = java.time.temporal.ChronoUnit.DAYS;
            long daysUntilMatch = daysUnit.between(currentDate, scheduled.getMatchDateTime());
            
            if (daysUntilMatch > 7) {
                // Match is more than 7 days away, don't sell tickets yet
                continue;
            }
            
            if (daysUntilMatch < 0) {
                // Match date has passed but hasn't been marked as played yet
                // This shouldn't happen, but skip it to be safe
                Log.warn(Log.ENGINE_SCHEDULING, "MatchScheduler: Match date has passed but not marked as played, skipping");
                continue;
            }
            
            /**
             * RANDOM TICKETS:
             * 
             *  - number of max random tickets should be less or equal to the number of available tickets for sale
             *  - we need all the stadiums to compare or this wont work
             */
            // Handle null attendance (should default to 0)
            Integer currentAttendance = scheduled.getAttendance();
            if (currentAttendance == null) {
                currentAttendance = 0;
                scheduled.setAttendance(0);
            }
            
            // P2-14: the ground the match is played at: a neutral venue (cup semi-final, final) or the home club's.
            // At a neutral ground the club drawn at home still runs the sale (once per match and day), and the gate
            // goes where the cup season's rule says (1888-89: to the Football Association, NeutralVenues.Gate).
            com.rndmodgames.futtoboru.data.Stadium ground = NeutralVenues.stadiumOf(scheduled, game.getCurrentGame());
            if (ground == null || ground.getCapacity() == null) {
                ground = club.getStadium();
            }
            NeutralVenues.Gate gateRule = NeutralVenues.gateOf(scheduled, game.getCurrentGame());
            // START-89: a club without a ground (or a ground without a capacity) sells to the placeholder default
            int capacity = ground != null && ground.getCapacity() != null ? ground.getCapacity()
                    : com.rndmodgames.futtoboru.engine.finances.FinanceRules.rules()
                            .get(com.rndmodgames.futtoboru.engine.finances.FinanceRules.DEFAULT_GROUND_CAPACITY).intValue();
            int maxTickets = capacity - currentAttendance;
            if (scheduled.getMatchType() != null && scheduled.getMatchType() == Match.FRIENDLY_MATCH) {
                // G-12a: a friendly draws its local following, not a full ground (economy.json friendlyCrowdMax)
                int most = economyOf(club, scheduled).getFriendlyCrowdMax();
                if (most > 0) {
                    maxTickets = Math.min(maxTickets, most - currentAttendance);
                }
                int leagueAverage = com.rndmodgames.futtoboru.engine.finances.FriendlyDraw.cap(game.getCurrentGame(),
                        scheduled); // FIX-L4-MISC (L4-07): never above the host's League average
                if (leagueAverage > 0) {
                    maxTickets = Math.min(maxTickets, leagueAverage - currentAttendance);
                }
            }

            // CRITICAL FIX: Add null checks to prevent NullPointerException
            Club homeClub = game.getCurrentGame().getClubById(scheduled.getHomeClubId());
            Club awayClub = game.getCurrentGame().getClubById(scheduled.getAwayClubId());
            
            if (homeClub == null || awayClub == null) {
                Log.error(Log.ENGINE_SCHEDULING, "MatchScheduler", 
                    "CRITICAL: Cannot find club(s) for match. HomeClubId: " + scheduled.getHomeClubId() + 
                    ", AwayClubId: " + scheduled.getAwayClubId() + ", Match ID: " + scheduled.getId());
                continue; // Skip this match to prevent crash
            }
            
            Log.info(Log.ENGINE_SCHEDULING, "MATCH            : " + homeClub.getName() + " vs " + awayClub.getName());
            Log.info(Log.ENGINE_SCHEDULING, "STADIUM NAME     : " + (ground != null ? ground.getName() : null));
            Log.info(Log.ENGINE_SCHEDULING, "STADIUM CAPACITY : " + capacity);
            Log.info(Log.ENGINE_SCHEDULING, "TICKETS SOLD     : " + currentAttendance);
            Log.info(Log.ENGINE_SCHEDULING, "TICKETS AVAILABLE: " + maxTickets);
            
            if (maxTickets > 0) {
                
                /**
                 * Calculate base ticket sales per day
                 * Friendly matches have drastically reduced attendance (15% of league matches)
                 * Based on historical research: 1888-89 friendlies had 500-700 vs much higher league attendance
                 */
                int baseMaxPerDay = capacity / 7; // sell out on 7 days
                
                // Apply match type modifier
                double attendanceMultiplier = 1.0;
                int baseMinPerDay = 20;
                
                if (scheduled.getMatchType() != null && scheduled.getMatchType() == Match.FRIENDLY_MATCH) {
                    // Friendly matches: a share of a league match's sale, by the club's standing (G-12a, economy.json)
                    attendanceMultiplier = economyOf(club, scheduled).getFriendlyCrowd()
                            * com.rndmodgames.futtoboru.engine.finances.FriendlyDraw.factor(game.getCurrentGame(), scheduled); // ARGMD-06
                    baseMinPerDay = 5; // Lower minimum for friendlies
                }
                // League and Cup matches use full multiplier (1.0); ALL-01e: an Alliance match its league's share
                attendanceMultiplier *= com.rndmodgames.futtoboru.engine.finances.LeagueGate
                        .crowdFactor(game.getCurrentGame(), scheduled);
                
                // GATE-01: the crowd's answer to the club's price (1.0 at the data price)
                attendanceMultiplier *= com.rndmodgames.futtoboru.engine.finances.GatePrice.crowd(game.getCurrentGame(), club,
                        scheduled, economyOf(club, scheduled));
                // E-05: the curiosity of a night under the lamps (1.0 on any other match)
                attendanceMultiplier *= com.rndmodgames.futtoboru.engine.finances.ExhibitionGate
                        .crowdFactorOf(game.getCurrentGame(), scheduled, false);
                
                // WEATHER-01: a ground the secretary chose to play on while frozen or sodden keeps some of the crowd away
                attendanceMultiplier *= GroundCalls.crowdFactor(scheduled);
                // POL-KICKOFF-LIGHT: an earlier friendly kick-off beats the dusk but the works are not out
                attendanceMultiplier *= com.rndmodgames.futtoboru.engine.grounds.KickOffLight.crowdFactor(scheduled);

                int maxPerDay = (int)(baseMaxPerDay * attendanceMultiplier);
                
                // Ensure maxPerDay is at least 1 for friendlies (even if capacity is small)
                if (maxPerDay < 1) {
                    maxPerDay = 1;
                }
                
                // R88-05: a neutral cup tie sells to the crowd the ground will hold, at the day's cup admission
                int neutralFloor = Math.max(com.rndmodgames.futtoboru.engine.simulation.MatchSimulator.neutralCupDailyFloor(scheduled,
                        capacity), com.rndmodgames.futtoboru.engine.simulation.MatchSimulator.cupDailyFloor(
                                game.getCurrentGame(), scheduled, homeClub, currentAttendance, daysUntilMatch)); // ENG65M-04
                if (neutralFloor > 0) {
                    maxPerDay = Math.max(maxPerDay, neutralFloor);
                }
                // Cap it at max capacity just in case
                if (maxPerDay > maxTickets) {
                    maxPerDay = maxTickets;
                }
                
                int minPerDay = Math.max((int)(baseMinPerDay * attendanceMultiplier), 1); // At least 1 ticket
                minPerDay = Math.max(minPerDay, Math.min(neutralFloor, maxPerDay));
                
                // ENG65C-03 (D31): a League match or cup tie at the home ground sells its aim, the crowd the day's
                // sale brings on average, spread evenly over the days left; before it the floor raised each day's least
                // to an even share of 0.75 of the ground while the most stayed a seventh of it: 1.3-1.4 times the aim
                int aimed = com.rndmodgames.futtoboru.engine.simulation.MatchSimulator.aimedDaily(game.getCurrentGame(),
                        scheduled, homeClub, currentAttendance, daysUntilMatch, capacity, attendanceMultiplier);
                if (aimed >= 0) {
                    minPerDay = daysUntilMatch == 0 ? aimed : (int) (aimed * (1 - AIM_SPREAD));
                    maxPerDay = daysUntilMatch == 0 ? aimed : (int) Math.ceil(aimed * (1 + AIM_SPREAD));
                    maxPerDay = Math.max(0, Math.min(maxPerDay, maxTickets));
                }

                // Ensure minPerDay doesn't exceed maxPerDay
                if (minPerDay > maxPerDay) {
                    minPerDay = maxPerDay;
                }
                
                //
                Log.info(Log.ENGINE_SCHEDULING, "MATCH TYPE: " + (scheduled.getMatchType() == Match.FRIENDLY_MATCH ? "FRIENDLY" : 
                                                   scheduled.getMatchType() == Match.LEAGUE_MATCH ? "LEAGUE" : "CUP"));
                Log.info(Log.ENGINE_SCHEDULING, "ATTENDANCE MULTIPLIER: " + attendanceMultiplier);
                Log.info(Log.ENGINE_SCHEDULING, "TICKETS TO SELL TODAY: min: " + minPerDay + ", max: " + maxPerDay);
                
                int randomTickets;
                
                // Sell tickets: if range is valid, use random; otherwise sell what's available
                if (minPerDay < maxPerDay) {
                    // ECO88-01 (D31): the day's draw is a share of the day's range, so a crowd factor a shade higher
                    // sells a shade more. Before it nextInt(min, max + 1) mapped the same draw to an unrelated count
                    // when the range moved by one ticket: a friendly's result on another engine moved the supporters'
                    // mood by 0.2% and Preston's 8 Sep 1888 gate from 101 to 117 pounds
                    double share = Futtoboru.randomOf(game).fork("tickets:" + scheduled.getId() + ":" + currentDate.toLocalDate())
                            .nextDouble();
                    randomTickets = Math.min(maxPerDay, minPerDay + (int) (share * (maxPerDay - minPerDay + 1)));
                } else {
                    // min equals max, sell that amount
                    randomTickets = maxPerDay;
                }
                
                /**
                 * Add to Match Attendance
                 * 
                 * TODO: we can make the attendance go slightly over stadium capacity depending on the stadium type, original stadiums
                 *          were open and the limits aren set in stone (standing people)
                 */
                // GATE-02: the season-ticket holders would have bought on these days; they come free on the day
                // POL-DARKGATE: the stopped meeting's crowd come back to its replay on their pass-out checks, free
                int holders = com.rndmodgames.futtoboru.engine.finances.SeasonTickets.holdersAt(club, scheduled)
                        + com.rndmodgames.futtoboru.engine.finances.DarkGates.checksAt(club, scheduled);
                if (holders > 0) {
                    randomTickets = com.rndmodgames.futtoboru.engine.finances.SeasonTickets.payingToday(randomTickets,
                            holders, daysUntilMatch);
                    if (daysUntilMatch == 0) {
                        scheduled.setAttendance(Math.min(capacity, scheduled.getAttendance() + holders));
                        randomTickets = Math.max(0, Math.min(randomTickets, capacity - scheduled.getAttendance()));
                    }
                }
                // REV3-09: the days' sales never take the gate past the ground's capacity
                randomTickets = Math.max(0, Math.min(randomTickets, capacity - scheduled.getAttendance()));
                scheduled.setAttendance(scheduled.getAttendance() + randomTickets);
                
                // Get ticket price based on match type (v1.0)
                BigDecimal ticketPrice = ticketPrice(club, scheduled);
                BigDecimal dayCash = new BigDecimal(randomTickets).multiply(ticketPrice);
                // GRD-02: after the price, the share lost at the gate (gatemen, climbers) is never counted
                dayCash = com.rndmodgames.futtoboru.engine.grounds.GateLeakage.count(club, scheduled, dayCash, Futtoboru.randomOf(game));
                scheduled.setAdmissionCharged(ticketPrice); // GATE-01: the gate book shows the price charged
                
                Log.info(Log.ENGINE_SCHEDULING, "SOLD TICKETS: " + randomTickets);
                Log.info(Log.ENGINE_SCHEDULING, "MATCH DAY CASH IS: " + Money.format(dayCash));
                
                // Record match revenue on Match object (v1.0)
                BigDecimal currentRevenue = scheduled.getMatchRevenue();
                scheduled.setMatchRevenue(currentRevenue.add(dayCash));
                
                // CHARITY-01: the takings of a charity cup tie go to its charity: no club books them
                if (com.rndmodgames.futtoboru.engine.cup.CharityCups.takeGate(game.getCurrentGame(), scheduled, dayCash)) {
                    Log.info(Log.ENGINE_SCHEDULING, "GATE TO THE CHARITY: " + Money.format(dayCash));
                } else if (scheduled.isContinental()) {
                    // CONT-14: a continental tie: home gate kept, neutral split and organiser levy, shares in each
                    // club's money at the dated rate (every club alike, D31)
                    BigDecimal kept = com.rndmodgames.futtoboru.engine.cup.ContinentalGate.book(game.getCurrentGame(),
                            scheduled, club, awayClub, randomTickets, dayCash, currentDate.toLocalDate());
                    com.rndmodgames.futtoboru.engine.grounds.GroundWorks.repayFromGate(club, kept, currentDate); // GRD-01b
                } else
                // P2-14: who books the day's gate (home ground: the home club; neutral ground: the season's rule)
                switch (gateRule) {
                case ASSOCIATION:
                    // the Football Association takes the gate of its semi-finals and final: no club books it
                    Log.info(Log.ENGINE_SCHEDULING, "GATE TO THE ASSOCIATION: " + Money.format(dayCash));
                    break;
                case SHARED: {
                    BigDecimal half = dayCash.divide(new BigDecimal(2), dayCash.scale(), java.math.RoundingMode.DOWN);
                    book(scheduled, club, randomTickets, half);
                    com.rndmodgames.futtoboru.engine.grounds.GroundWorks.repayFromGate(club, half, currentDate); // GRD-01b
                    book(scheduled, awayClub, 0, dayCash.subtract(half));
                    break;
                }
                default: {
                    BigDecimal kept = bookGateShares(scheduled, club, awayClub, dayCash);
                    book(scheduled, club, randomTickets, kept);
                    com.rndmodgames.futtoboru.engine.grounds.GroundWorks.repayFromGate(club, kept, currentDate); // GRD-01b
                    break;
                }
                }

            } else {
                
                //
                Log.info(Log.ENGINE_SCHEDULING, "NOT SELLING TICKETS FOR MATCH, SOLD OUT!");
            }
        }
    }
    
    /**
     * Friendlies (U-08): call off a club's friendlies that clash with a league or cup match, then let the other
     * clubs answer its invitations ({@link FriendlyArranger}).
     */
    public void checkClubProposedMatches(Club club) {
        if (club == null) {
            return;
        }
        FriendlyArranger friendlies = new FriendlyArranger(game);
        friendlies.cancelClashes(club);
        friendlies.answerProposals(club);
    }
    
    /**
     * ECO-12: the rule money off a League gate at the home ground (from 1946, finances/gate_shares.json): the
     * league's levy goes to its pool (no club books it until ECO-13 pays the pool out) and the visitors' share is
     * booked to the away club. Both are kept as ledger records on the match's gate entries, in each club's book
     * money: the home club's {@code leagueLevy} and {@code visitorsShare} (negative, paid), the visitors'
     * {@code visitorsShare} (positive, received, also in its gate takings). Every club alike (D31).
     *
     * @return what the home club keeps (the whole gate when no rule applies)
     */
    BigDecimal bookGateShares(Match match, Club home, Club away, BigDecimal gate) {
        boolean league = match.getMatchType() != null && match.getMatchType() == Match.LEAGUE_MATCH;
        boolean cup = match.getMatchType() != null && match.getMatchType() == Match.CUP_MATCH;
        if (!(league || cup) || away == null) {
            return gate;
        }
        com.rndmodgames.futtoboru.engine.finances.AdmissionTables.Share rule =
                com.rndmodgames.futtoboru.engine.finances.AdmissionTables.shareOn(home, matchDay(match));
        if (rule != null && cup) {
            // GATE65-01: a cup tie at the home ground: the gate split between the clubs after expenses (cup columns)
            rule = rule.hasCupRule() ? rule.forCup() : null;
        }
        if (rule == null) {
            return gate;
        }
        com.rndmodgames.futtoboru.engine.finances.AdmissionTables.Split split =
                com.rndmodgames.futtoboru.engine.finances.AdmissionTables.split(rule, gate);
        MatchIncome homeEntry = findOrCreateMatchIncome(match, home);
        homeEntry.setLeagueLevy(homeEntry.getLeagueLevy()
                .add(com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(home, split.levy())));
        homeEntry.setVisitorsShare(homeEntry.getVisitorsShare()
                .subtract(com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(home, split.visitors())));
        if (split.visitors().signum() > 0) {
            book(match, away, 0, split.visitors());
            MatchIncome awayEntry = findOrCreateMatchIncome(match, away);
            awayEntry.setVisitorsShare(awayEntry.getVisitorsShare()
                    .add(com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(away, split.visitors())));
        }
        return split.kept();
    }

    /** Books a share of a match's gate to a club: its gate entry, balance and period income (P2-12: once a day). */
    private void book(Match match, Club club, int tickets, BigDecimal pounds) {
        // ECO-06: the match keeps engine pounds; the club books its share in its own money
        BigDecimal cash = com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, pounds);
        recordMatchIncome(match, club, tickets, cash);
        club.setClubBalance(club.getClubBalance().add(cash));
        club.setSeasonIncome(club.getSeasonIncome().add(cash));
        club.setMonthIncome(club.getMonthIncome().add(cash));
    }

    /**
     * Record match income for financial tracking (v1.0)
     * 
     * Creates or updates a MatchIncome object for the match.
     * Since tickets are sold over multiple days, we need to aggregate the data
     * into a single MatchIncome record per match.
     */
    private void recordMatchIncome(Match match, Club homeClub, int ticketsSold, BigDecimal revenue) {
        if (match == null || homeClub == null || revenue == null || match.getId() == null) {
            return;
        }
        
        // Find existing MatchIncome for this match, or create new one
        MatchIncome income = findOrCreateMatchIncome(match, homeClub);
        
        // Accumulate ticket sales and revenue (tickets sold over multiple days)
        income.setTicketRevenue(income.getTicketRevenue().add(revenue));
        
        // Accumulate attendance (tickets sold today added to total)
        int currentAttendance = income.getAttendance() != null ? income.getAttendance() : 0;
        income.setAttendance(currentAttendance + ticketsSold);
        
        // Set match date and type (should be same for all days)
        if (match.getMatchDateTime() != null) {
            income.setMatchDate(match.getMatchDateTime());
        }
        if (match.getMatchType() != null) {
            income.setMatchType(match.getMatchType());
        }
    }
    
    /**
     * Find existing MatchIncome for a match, or create a new one if it doesn't exist
     */
    private MatchIncome findOrCreateMatchIncome(Match match, Club homeClub) {
        List<MatchIncome> matchIncomes = homeClub.getMatchIncomes();
        
        // Search for existing MatchIncome with this match ID
        if (matchIncomes != null) {
            for (MatchIncome existing : matchIncomes) {
                if (existing.getMatchId() != null && existing.getMatchId().equals(match.getId())) {
                    // Found existing record, return it to update
                    return existing;
                }
            }
        }
        
        // No existing record found, create new one
        MatchIncome income = new MatchIncome();
        income.setMatchId(match.getId());
        income.setClubId(homeClub.getId());
        income.setTicketRevenue(BigDecimal.ZERO);
        income.setAttendance(0);
        income.setMatchDate(match.getMatchDateTime() != null ? match.getMatchDateTime() : LocalDateTime.now());
        income.setMatchType(match.getMatchType());
        
        // Add to club's match income list
        homeClub.addMatchIncome(income);
        
        return income;
    }
}