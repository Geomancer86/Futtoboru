package com.rndmodgames.futtoboru.engine.cup;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.Log;

/**
 * Cup Bracket Generator v1.0
 * 
 * Generates complete tournament bracket (all rounds) upfront.
 * Creates match dependencies so winners can automatically advance.
 * 
 * Structure for 32 teams:
 * - Round 1: 16 matches (32 teams)
 * - Round 2: 8 matches (16 teams)
 * - Round 3: 4 matches (8 teams)
 * - Round 4: 2 matches (4 teams - Semi-Finals)
 * - Round 5: 1 match (2 teams - Final)
 * 
 * Total: 31 matches
 * 
 * @author Geomancer86
 */
public class CupBracketGenerator {
    
    /** Gives every generated match its runtime id (the game's allocator, P2-4) */
    private final com.rndmodgames.futtoboru.system.data.IdAllocator ids;
    
    /** Draws byes and pairings (a fork of the game's random source for this cup edition, P2-0) */
    private final RandomSource rng;
    
    /** Without a game (tests, tools): draws from the database loader's source. Game code passes a fork. */
    public CupBracketGenerator(com.rndmodgames.futtoboru.system.data.IdAllocator ids) {
        this(ids, com.rndmodgames.futtoboru.system.DatabaseLoader.getRandom().fork("cup-draw"));
    }

    public CupBracketGenerator(com.rndmodgames.futtoboru.system.data.IdAllocator ids, RandomSource rng) {
        this.ids = ids;
        this.rng = rng;
    }
    
    /**
     * Generate complete bracket for a cup competition
     * 
     * @param teamIds List of team IDs participating
     * @param competitionId Competition ID
     * @param editionId Edition ID
     * @param firstRoundDate Date for first round matches
     * @param weeksBetweenRounds Weeks between each round
     * @return Complete list of all matches for all rounds
     */
    public List<Match> generateCompleteBracket(
            List<Long> teamIds,
            Long competitionId,
            Long editionId,
            LocalDateTime firstRoundDate,
            int weeksBetweenRounds) {
        return generateCompleteBracket(teamIds, competitionId, editionId, rounds -> {
            List<LocalDateTime> dates = new ArrayList<>();
            for (int r = 0; r < rounds; r++) {
                dates.add(firstRoundDate.plusWeeks((long) r * weeksBetweenRounds));
            }
            return dates;
        });
    }

    /**
     * P2-11: a complete bracket on the era calendar of a season (rounds on the cup dates, final last).
     */
    public List<Match> generateCompleteBracket(List<Long> teamIds, Long competitionId, Long editionId,
            com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar calendar) {
        return generateCompleteBracket(teamIds, competitionId, editionId, calendar::cupRoundDates);
    }

    /**
     * @param roundDates gives the date of every round (first round first) for the number of rounds
     */
    public List<Match> generateCompleteBracket(
            List<Long> teamIds,
            Long competitionId,
            Long editionId,
            java.util.function.IntFunction<List<LocalDateTime>> roundDates) {
        return generateCompleteBracket(teamIds, competitionId, editionId, roundDates, List.of());
    }

    /** @param byesFirst clubs that get the byes before the others (CUP-02: the exempt clubs), drawn among them */
    private List<Match> generateCompleteBracket(
            List<Long> teamIds,
            Long competitionId,
            Long editionId,
            java.util.function.IntFunction<List<LocalDateTime>> roundDates,
            List<Long> byesFirst) {
        return generateCompleteBracket(teamIds, competitionId, editionId, roundDates, byesFirst, List.of());
    }

    /**
     * FIX-L4-CUPS (L4-02): as above, the byes left once {@code byesFirst} have theirs drawn among {@code byesNext}
     * before the rest (the 1965-66 League Cup: the First and Second Division clubs, then Third Division clubs, so the
     * Fourth Division plays round 1 as sourced).
     */
    public List<Match> generateCompleteBracket(
            List<Long> teamIds,
            Long competitionId,
            Long editionId,
            java.util.function.IntFunction<List<LocalDateTime>> roundDates,
            List<Long> byesFirst,
            List<Long> byesNext) {
        
        List<Match> allMatches = new ArrayList<>();
        List<Long> teams = new ArrayList<>(teamIds);
        
        Log.info(Log.ENGINE_CUP, "CupBracketGenerator", "Generating complete bracket for " + teams.size() + " teams");
        
        // P2-3: a bracket of any size. The bracket has the next power of two of slots; the clubs that do not fit
        // in round 1 get a bye straight into round 2 (12 clubs: 4 first-round ties + 4 byes, then 4, 2, 1 ties).
        // The old generator halved the number of ties each round, so with 12 clubs the winner of R2M3 had no
        // next tie and the semi-final and final rounds were forced to the wrong size.
        if (teams.size() < 2) {
            Log.error(Log.ENGINE_CUP, "CupBracketGenerator", "A cup needs at least 2 clubs, got " + teams.size());
            return allMatches;
        }
        int bracketSize = Integer.highestOneBit(teams.size());
        if (bracketSize < teams.size()) {
            bracketSize <<= 1;
        }
        int numRounds = Integer.numberOfTrailingZeros(bracketSize);

        // Draw the byes (none when the number of clubs is a power of two)
        List<Long> byeTeams = new ArrayList<>();
        List<Long> preferred = new ArrayList<>();
        for (Long id : byesFirst) {
            if (teams.contains(id)) {
                preferred.add(id);
            }
        }
        List<Long> next = new ArrayList<>();
        for (Long id : byesNext) {
            if (teams.contains(id) && !preferred.contains(id)) {
                next.add(id);
            }
        }
        for (int i = bracketSize - teams.size(); i > 0; i--) {
            if (!preferred.isEmpty()) {
                Long id = preferred.remove(rng.nextInt(preferred.size()));
                teams.remove(id);
                byeTeams.add(id);
            } else if (!next.isEmpty()) {
                Long id = next.remove(rng.nextInt(next.size()));
                teams.remove(id);
                byeTeams.add(id);
            } else {
                byeTeams.add(teams.remove(rng.nextInt(teams.size())));
            }
        }

        Log.info(Log.ENGINE_CUP, "CupBracketGenerator", "Tournament structure: " + teamIds.size() + " clubs, " + byeTeams.size()
            + " byes, " + numRounds + " rounds");

        List<LocalDateTime> dates = roundDates.apply(numRounds);

        // Round 1: the clubs without a bye, paired at random
        List<Match> round1 = generateFirstRound(teams, competitionId, editionId, dates.get(0), allMatches);

        // The slots of round 2: each first-round tie (its winner) or a club with a bye. They alternate, so each
        // first-round winner meets a club with a bye while there are byes left.
        List<Object> slots = new ArrayList<>();
        int nextTie = 0;
        int nextBye = 0;
        while (nextTie < round1.size() || nextBye < byeTeams.size()) {
            if (nextTie < round1.size()) {
                slots.add(round1.get(nextTie++));
            }
            if (nextBye < byeTeams.size()) {
                slots.add(byeTeams.get(nextBye++));
            }
        }

        for (int round = 2; round <= numRounds; round++) {
            List<Match> roundMatches = generateNextRound(slots, competitionId, editionId, round, dates.get(round - 1),
                allMatches);
            slots = new ArrayList<>(roundMatches);
        }

        Log.info(Log.ENGINE_CUP, "CupBracketGenerator: *** COMPLETE BRACKET GENERATED ***");
        Log.info(Log.ENGINE_CUP, "CupBracketGenerator: Total matches: " + allMatches.size());
        
        // Log all matches by round
        Map<Integer, List<Match>> matchesByRound = new java.util.HashMap<>();
        for (Match m : allMatches) {
            if (m.getRound() != null) {
                matchesByRound.putIfAbsent(m.getRound(), new java.util.ArrayList<>());
                matchesByRound.get(m.getRound()).add(m);
            }
        }
        
        for (Map.Entry<Integer, List<Match>> entry : matchesByRound.entrySet()) {
            Log.info(Log.ENGINE_CUP, "CupBracketGenerator: Round " + entry.getKey() + ": " + entry.getValue().size() + " matches");
            for (Match m : entry.getValue()) {
                Log.info(Log.ENGINE_CUP, "  - " + m.getBracketPath() + " (ID: " + m.getId() + 
                    ", Parent1: " + m.getParentMatch1Id() + ", Parent2: " + m.getParentMatch2Id() + 
                    ", Date: " + m.getMatchDateTime() + ")");
            }
        }
        
        Log.info(Log.ENGINE_CUP, "CupBracketGenerator", "Complete bracket generated: " + allMatches.size() + " total matches");
        
        return allMatches;
    }
    
    /**
     * LC65-SF: moves the ties of a round the calendar splits over days ({@code tieDays}: the League Cup's second
     * semi-final first leg on 20 Dec, not the round's 1 Dec) to their own day, by bracket position.
     */
    public static void applyTieDays(List<Match> matches, com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar calendar) {
        for (Match m : matches) {
            if (m != null && m.getMatchDateTime() != null && m.getBracketPosition() != null) {
                java.time.LocalDate day = m.getMatchDateTime().toLocalDate();
                java.time.LocalDate tieDay = calendar.tieDay(day, m.getBracketPosition());
                if (!tieDay.equals(day)) {
                    m.setMatchDateTime(tieDay.atTime(m.getMatchDateTime().toLocalTime()));
                }
            }
        }
    }

    /**
     * CUP-02: the bracket of an edition entered by rule ({@link CupEntry}). Without qualifying rounds it is
     * {@link #generateCompleteBracket(List, Long, Long, java.util.function.IntFunction)} with the byes given to the
     * exempt clubs first. With them, the clubs that are not exempt play {@code qualifyingRounds} rounds (byes into the
     * second round where the entry is short) for {@code places} places, then the exempt clubs join the winners in the
     * first round proper and the bracket runs to the final.
     */
    public List<Match> generateEntryBracket(List<Long> entrants, List<Long> exempt, int qualifyingRounds, int places,
            Long competitionId, Long editionId, java.util.function.IntFunction<List<LocalDateTime>> roundDates) {
        List<Long> exemptIn = new ArrayList<>();
        List<Long> others = new ArrayList<>();
        for (Long id : entrants) {
            (exempt.contains(id) ? exemptIn : others).add(id);
        }
        if (qualifyingRounds <= 0 || places <= 0 || others.size() <= places) {
            return generateCompleteBracket(entrants, competitionId, editionId, roundDates, exemptIn);
        }
        int properSlots = Integer.highestOneBit(places + exemptIn.size());
        if (properSlots < places + exemptIn.size()) {
            properSlots <<= 1;
        }
        int numRounds = qualifyingRounds + Integer.numberOfTrailingZeros(properSlots);
        List<LocalDateTime> dates = roundDates.apply(numRounds);
        List<Match> allMatches = new ArrayList<>();

        // qualifying round 1: byes (the entry short of the full qualifying bracket) into round 2, the rest paired
        List<Long> teams = new ArrayList<>(others);
        long capacity = (long) places << qualifyingRounds;
        List<Long> byeTeams = new ArrayList<>();
        for (long i = capacity - teams.size(); i > 0 && teams.size() > 2; i--) {
            byeTeams.add(teams.remove(rng.nextInt(teams.size())));
        }
        List<Match> round1 = generateFirstRound(teams, competitionId, editionId, dates.get(0), allMatches);
        List<Object> slots = interleave(new ArrayList<>(round1), byeTeams);
        for (int round = 2; round <= qualifyingRounds; round++) {
            slots = new ArrayList<>(generateNextRound(slots, competitionId, editionId, round, dates.get(round - 1),
                    allMatches));
        }
        // the first round proper: the qualifiers and the exempt clubs (any empty place is a bye for an exempt club)
        slots = interleave(slots, exemptIn);
        for (int round = qualifyingRounds + 1; round <= numRounds; round++) {
            slots = new ArrayList<>(generateNextRound(slots, competitionId, editionId, round, dates.get(round - 1),
                    allMatches));
        }
        Log.info(Log.ENGINE_CUP, "CupBracketGenerator", "Entry bracket: " + others.size() + " in " + qualifyingRounds
                + " qualifying rounds for " + places + " places, " + exemptIn.size() + " exempt, " + allMatches.size()
                + " ties");
        return allMatches;
    }

    /**
     * C2-11: the bracket of an edition entered by a cup's structure ({@link CupStructure}): each club enters at its
     * own round ({@code entryRound}, 1 = the first). Each round's clubs are the winners of the round before and the
     * clubs entering there. A round with an odd number of clubs gives one of its entrants a bye into the next round
     * (none entering: one club of the next entering round comes in a round early); the last entering round gives as
     * many of its entrants byes as make the rest of the bracket a power of two, and when it has too few for that its
     * clubs enter a round earlier. Winners never get byes (the open draw places them from the draw pool).
     *
     * @param pairing orders a round whose slots are all clubs (round, drawn clubs) into ties of its draw kind; null:
     *            the drawn order
     */
    public List<Match> generateStructuredBracket(Map<Long, Integer> entryRound, Long competitionId, Long editionId,
            java.util.function.IntFunction<List<LocalDateTime>> roundDates,
            java.util.function.BiFunction<Integer, List<Long>, List<Long>> pairing) {
        List<Match> allMatches = new ArrayList<>();
        if (entryRound == null || entryRound.size() < 2) {
            Log.error(Log.ENGINE_CUP, "CupBracketGenerator", "A cup needs at least 2 clubs");
            return allMatches;
        }
        List<Long> ids = new ArrayList<>(entryRound.keySet());
        java.util.Collections.sort(ids);
        int first = Integer.MAX_VALUE;
        int last = 1;
        for (Long id : ids) {
            int r = Math.max(1, entryRound.get(id) != null ? entryRound.get(id) : 1);
            first = Math.min(first, r);
            last = Math.max(last, r);
        }
        last = last - first + 1; // no empty rounds before the first entrants
        List<List<Long>> e = new ArrayList<>();
        for (int r = 0; r <= last + 1; r++) {
            e.add(new ArrayList<>());
        }
        for (Long id : ids) {
            int r = Math.max(1, entryRound.get(id) != null ? entryRound.get(id) : 1);
            e.get(r - first + 1).add(id);
        }
        int out;
        int byes;
        while (true) {
            int w = 0;
            for (int r = 1; r < last; r++) {
                int pool = w + e.get(r).size();
                if (pool % 2 == 1) {
                    if (!e.get(r).isEmpty()) {
                        e.get(r + 1).add(e.get(r).remove(rng.nextInt(e.get(r).size()))); // a bye
                    } else {
                        // only winners here: a club of the latest round with entrants takes a bye, then again
                        int i = r - 1;
                        while (i >= 1 && e.get(i).isEmpty()) {
                            i--;
                        }
                        if (i < 1) {
                            w = pool / 2; // cannot happen: winners came from clubs that entered earlier
                            continue;
                        }
                        e.get(i + 1).add(e.get(i).remove(rng.nextInt(e.get(i).size())));
                        w = 0;
                        r = 0;
                        continue;
                    }
                    pool = w + e.get(r).size();
                }
                w = pool / 2;
            }
            int pool = w + e.get(last).size();
            int p = Integer.highestOneBit(Math.max(1, pool));
            out = pool == p ? p / 2 : p;
            byes = 2 * out - pool;
            if (last == 1 || (pool >= 2 && byes <= e.get(last).size())) {
                break;
            }
            e.get(last - 1).addAll(e.get(last)); // too few to fill the last entering round: they come in earlier
            e.get(last).clear();
            last--;
        }
        int numRounds = last + Integer.numberOfTrailingZeros(Math.max(1, out));
        List<LocalDateTime> dates = roundDates.apply(numRounds);
        List<Match> prev = new ArrayList<>();
        List<Long> byeClubs = new ArrayList<>();
        for (int r = 1; r <= last; r++) {
            List<Long> entrants = new ArrayList<>(e.get(r));
            if (r == last) {
                for (int i = 0; i < byes && !entrants.isEmpty(); i++) {
                    byeClubs.add(entrants.remove(rng.nextInt(entrants.size())));
                }
            }
            for (int i = entrants.size() - 1; i > 0; i--) {
                int j = rng.nextInt(i + 1);
                Long t = entrants.get(i);
                entrants.set(i, entrants.get(j));
                entrants.set(j, t);
            }
            List<Object> slots;
            if (prev.isEmpty()) {
                slots = new ArrayList<>(pairing != null ? pairing.apply(r, entrants) : entrants);
            } else {
                slots = interleave(prev, entrants);
            }
            prev = generateNextRound(slots, competitionId, editionId, r, dates.get(r - 1), allMatches);
        }
        List<Object> slots = interleave(prev, byeClubs);
        for (int r = last + 1; r <= numRounds; r++) {
            prev = generateNextRound(slots, competitionId, editionId, r, dates.get(r - 1), allMatches);
            slots = new ArrayList<>(prev);
        }
        Log.info(Log.ENGINE_CUP, "CupBracketGenerator", "Structured bracket: " + ids.size() + " clubs entering over "
                + last + " rounds, " + byeClubs.size() + " byes, " + numRounds + " rounds, " + allMatches.size()
                + " ties");
        return allMatches;
    }

    /** Alternates the two lists (a, b, a, b...), the longer one's rest at the end */
    private static List<Object> interleave(List<?> a, List<?> b) {
        List<Object> out = new ArrayList<>();
        for (int i = 0; i < Math.max(a.size(), b.size()); i++) {
            if (i < a.size()) {
                out.add(a.get(i));
            }
            if (i < b.size()) {
                out.add(b.get(i));
            }
        }
        return out;
    }

    /**
     * Generate first round matches
     */
    private List<Match> generateFirstRound(
            List<Long> teams,
            Long competitionId,
            Long editionId,
            LocalDateTime matchDate,
            List<Match> allMatches) {
        
        List<Match> roundMatches = new ArrayList<>();
        List<Long> remainingTeams = new ArrayList<>(teams);
        int matchNumber = 1;
        
        while (!remainingTeams.isEmpty() && remainingTeams.size() >= 2) {
            Match match = new Match();
            
            // Set match ID
            match.setId(ids.nextId());
            
            // Pick random teams
            int homeIndex = rng.nextInt(remainingTeams.size());
            Long homeTeamId = remainingTeams.remove(homeIndex);
            
            int awayIndex = rng.nextInt(remainingTeams.size());
            Long awayTeamId = remainingTeams.remove(awayIndex);
            
            // Set teams
            match.setHomeClubId(homeTeamId);
            match.setAwayClubId(awayTeamId);
            
            // Set competition info
            match.setCompetitionId(competitionId);
            match.setCompetitionEditionId(editionId);
            match.setMatchType(Match.CUP_MATCH);
            match.setRound(1);
            match.setBracketPosition(matchNumber);
            match.setBracketPath("R1M" + matchNumber);
            
            // First round has no parent matches
            match.setParentMatch1Id(null);
            match.setParentMatch2Id(null);
            
            // Set match date
            match.setMatchDateTime(matchDate);
            match.setIsProposed(false);
            match.setIsAccepted(true);
            match.setIsPlayed(false);
            
            roundMatches.add(match);
            allMatches.add(match);
            
            matchNumber++;
        }
        
        Log.info(Log.ENGINE_CUP, "CupBracketGenerator", "Round 1: Generated " + roundMatches.size() + " matches");
        
        return roundMatches;
    }
    
    /**
     * Generate a round after the first: pairs consecutive slots. A slot is the tie whose winner comes here
     * (parent 1 = home, parent 2 = away, as CupBracketManager.advanceWinner fills them) or a club already known
     * (a bye into round 2).
     */
    private List<Match> generateNextRound(
            List<Object> slots,
            Long competitionId,
            Long editionId,
            int roundNumber,
            LocalDateTime matchDate,
            List<Match> allMatches) {

        List<Match> roundMatches = new ArrayList<>();
        int matchNumber = 1;
        for (int i = 0; i + 1 < slots.size(); i += 2) {
            Match match = new Match();
            match.setId(ids.nextId());

            Object home = slots.get(i);
            Object away = slots.get(i + 1);
            if (home instanceof Match) {
                match.setParentMatch1Id(((Match) home).getId());
            } else {
                match.setHomeClubId((Long) home);
            }
            if (away instanceof Match) {
                match.setParentMatch2Id(((Match) away).getId());
            } else {
                match.setAwayClubId((Long) away);
            }

            match.setCompetitionId(competitionId);
            match.setCompetitionEditionId(editionId);
            match.setMatchType(Match.CUP_MATCH);
            match.setRound(roundNumber);
            match.setBracketPosition(matchNumber);
            match.setBracketPath("R" + roundNumber + "M" + matchNumber);
            match.setMatchDateTime(matchDate);
            match.setIsProposed(false);
            match.setIsAccepted(true);
            match.setIsPlayed(false);

            roundMatches.add(match);
            allMatches.add(match);
            matchNumber++;
        }

        String roundName = getRoundName(roundNumber, roundMatches.size() * 2);
        Log.info(Log.ENGINE_CUP, "CupBracketGenerator", roundName + " (Round " + roundNumber + "): Generated " + roundMatches.size() + " matches");

        return roundMatches;
    }

    /**
     * Get round name (First Round, Second Round, Semi-Final, Final, etc.)
     */
    private String getRoundName(int roundNumber, int participants) {
        if (participants == 2) return "Final";
        if (participants == 4) return "Semi-Final";
        if (participants == 8) return "Quarter-Final";
        
        String[] ordinals = {"", "First", "Second", "Third", "Fourth", "Fifth", "Sixth"};
        if (roundNumber > 0 && roundNumber < ordinals.length) {
            return ordinals[roundNumber] + " Round";
        }
        return "Round " + roundNumber;
    }
}
