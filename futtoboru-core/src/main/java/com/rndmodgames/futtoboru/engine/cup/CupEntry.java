package com.rndmodgames.futtoboru.engine.cup;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.CupFormat;

/**
 * CUP-02: the entry of a cup's next edition, decided by rule from this save's world, never a copy of last year's list
 * nor the real entry of a later season (D17; the start season's data edition is the only list read, LOAD-02).
 * <ul>
 * <li><b>Who enters</b>: every club of the save that can field a side (eleven men) and has a ground, in the countries
 * of the cup's last edition and of the Football League: League, Alliance and every other club alike, the player's
 * club too (AI parity, D31).</li>
 * <li><b>Exempt</b>: the clubs that reached the last {@link #EXEMPT_LAST} of last season's edition in this save go
 * straight to the first round proper, furthest run first, at most {@link #EXEMPT_COUNT}; topped up by the Football
 * League's last final table.</li>
 * <li><b>Qualifying rounds</b>: the other entrants play off for the remaining places of the first round proper
 * ({@link #PROPER_CLUBS}); as many rounds as the entry needs, at most what the season calendar fits after the first
 * draw and {@link #MAX_QUALIFYING_ROUNDS}. An entry larger than that is cut, League clubs and the player's club last.</li>
 * </ul>
 */
public final class CupEntry {

    /** Clubs in the first round proper (1888-89: 32). (D30: placeholder) */
    public static final int PROPER_CLUBS = 32;
    /** Clubs exempt from the qualifying rounds, at most (D30: placeholder) */
    public static final int EXEMPT_COUNT = 16;
    /** Reaching the last this-many clubs of last season's edition exempts a club (D30: placeholder) */
    public static final int EXEMPT_LAST = 16;
    /** Qualifying rounds at most (1888-89 had four). (D30: placeholder) */
    public static final int MAX_QUALIFYING_ROUNDS = 4;

    /** Why the player's club is (not) in, for its letter */
    public enum Reason { EXEMPT, QUALIFYING, DIRECT, NO_SIDE, CUT, NOT_MEMBER }

    /**
     * SCO-CUP: why a club is (not) in a cup's edition, for the "why" line of the cup's page: not a member of the
     * cup's association (an English club and the Scottish Cup), else in, else no eleven or ground, else cut.
     */
    public static Reason reasonFor(com.rndmodgames.futtoboru.data.Competition cup, CompetitionEdition edition,
            Club club) {
        if (club == null || club.getId() == null) {
            return Reason.NO_SIDE;
        }
        if (!NationalCups.member(cup, club)) {
            return Reason.NOT_MEMBER;
        }
        if (edition == null || !edition.getParticipantClubsIds().contains(club.getId())) {
            return eligible(club) ? Reason.CUT : Reason.NO_SIDE;
        }
        if (edition.getExemptClubsIds().contains(club.getId())) {
            return edition.getQualifyingRounds() > 0 ? Reason.EXEMPT : Reason.DIRECT;
        }
        return edition.getQualifyingRounds() > 0 ? Reason.QUALIFYING : Reason.DIRECT;
    }

    /**
     * The entry of one edition.
     *
     * @param entrants every entrant, by club id (ascending)
     * @param exempt the entrants that skip the qualifying rounds, furthest run last season first
     * @param qualifyingRounds rounds before the first round proper (0: every entrant goes into one bracket)
     * @param places the places of the first round proper the qualifying rounds fill
     */
    public record Entry(List<Long> entrants, List<Long> exempt, int qualifyingRounds, int places) {

        /** @return why the club is in or out */
        public Reason reasonFor(Club club) {
            if (club == null || club.getId() == null) {
                return Reason.NO_SIDE;
            }
            if (!entrants.contains(club.getId())) {
                return eligible(club) ? Reason.CUT : Reason.NO_SIDE;
            }
            if (exempt.contains(club.getId())) {
                return qualifyingRounds > 0 ? Reason.EXEMPT : Reason.DIRECT;
            }
            return qualifyingRounds > 0 ? Reason.QUALIFYING : Reason.DIRECT;
        }
    }

    private CupEntry() {
    }

    /** A club that can enter: eleven men and a ground */
    public static boolean eligible(Club club) {
        return club != null && club.getId() != null && club.getPlayers() != null && club.getPlayers().size() >= 11
                && club.getStadium() != null;
    }

    /**
     * @param game the save
     * @param last the cup's last edition (null: none)
     * @param lastMatches every match of the last edition (its run, this save's results)
     * @param calendarRounds the qualifying rounds the season calendar fits after the first draw
     */
    public static Entry next(SaveGame game, CompetitionEdition last, Collection<Match> lastMatches,
            int calendarRounds) {
        return next(game, last, lastMatches, calendarRounds, null);
    }

    /**
     * GD-PACK: as {@link #next(SaveGame, CompetitionEdition, Collection, int)} with the entry rule of the season pack
     * (edition {@code format}); its first round proper size, exempt count and qualifying rounds replace the
     * placeholders {@link #PROPER_CLUBS}, {@link #EXEMPT_COUNT} and {@link #MAX_QUALIFYING_ROUNDS}. Null: the
     * placeholders. GD-PACK2: AuthorityManager passes the new season edition format (null while core has none).
     */
    public static Entry next(SaveGame game, CompetitionEdition last, Collection<Match> lastMatches,
            int calendarRounds, CupFormat format) {
        return next(game, null, last, lastMatches, calendarRounds, format);
    }

    /**
     * SCO-CUP: as above for one cup. A cup on its own country's calendar ({@link NationalCups#ownCalendar}: the
     * Scottish Cup) takes its own country's clubs only, its exempt clubs topped up by that country's top league; any
     * other cup (the FA Cup, {@code cup} null) is entered exactly as before.
     */
    public static Entry next(SaveGame game, com.rndmodgames.futtoboru.data.Competition cup, CompetitionEdition last,
            Collection<Match> lastMatches, int calendarRounds, CupFormat format) {
        int properClubs = format != null && format.properClubs() > 0 ? format.properClubs() : PROPER_CLUBS;
        int exemptCount = format != null ? Math.max(0, format.exemptCount()) : EXEMPT_COUNT;
        int maxQualifying = format != null ? Math.max(0, format.qualifyingRounds()) : MAX_QUALIFYING_ROUNDS;
        League league = leagueOf(game, cup);
        List<Club> eligible = eligibleClubs(game, cup, last);
        Set<Long> eligibleIds = new LinkedHashSet<>();
        for (Club c : eligible) {
            eligibleIds.add(c.getId());
        }

        List<Long> exempt = exempt(last, lastMatches, league, eligibleIds, exemptCount);
        List<Long> others = new ArrayList<>();
        for (Long id : eligibleIds) {
            if (!exempt.contains(id)) {
                others.add(id);
            }
        }
        int places = properClubs - exempt.size();
        int maxRounds = Math.max(0, Math.min(maxQualifying, calendarRounds));
        int rounds = 0;
        while (rounds < maxRounds && (long) places << rounds < others.size()) {
            rounds++;
        }
        if (rounds == 0 && exempt.size() + others.size() > properClubs) {
            // no qualifying round fits: the first round proper takes the exempt clubs and the first others
            others = cut(game, others, league, properClubs - exempt.size());
        } else if (rounds > 0 && others.size() > (long) places << rounds) {
            others = cut(game, others, league, places << rounds);
        }
        List<Long> entrants = new ArrayList<>(exempt);
        entrants.addAll(others);
        entrants.sort(Comparator.naturalOrder());
        return new Entry(entrants, exempt, rounds, rounds > 0 ? places : 0);
    }

    /** SCO-CUP: the league that tops up a cup's exempt clubs (the cup's own country's, else the top of England's) */
    private static League leagueOf(SaveGame game, com.rndmodgames.futtoboru.data.Competition cup) {
        return NationalCups.ownCalendar(cup) ? NationalCups.leagueOf(game, cup) : Leagues.topOf(game, Leagues.ENGLAND_FL);
    }

    /**
     * C2-11: the clubs that may enter the next edition, by id: every club with an XI and a ground, a cup on its own
     * country's calendar its members only, any other cup the countries of its last edition and of the top league
     * (a club whose country plays its own cup never enters it).
     */
    public static List<Club> eligibleClubs(SaveGame game, com.rndmodgames.futtoboru.data.Competition cup,
            CompetitionEdition last) {
        boolean national = NationalCups.ownCalendar(cup);
        League league = leagueOf(game, cup);
        Set<Long> countries = national ? Set.of() : countries(game, last, league);
        // SCO-CUP: a club whose country plays its own cup (a Scot) enters that cup only, never the FA Cup
        Set<Long> ownCup = national ? Set.of() : NationalCups.countriesWithOwnCup(game);
        List<Club> eligible = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (Club c : game.getAllClubs()) {
            if (eligible(c) && seen.add(c.getId()) && (national ? NationalCups.member(cup, c)
                    : inCountries(c, countries) && !(c.getCountry() != null && ownCup.contains(c.getCountry().getId())))) {
                eligible.add(c);
            }
        }
        eligible.sort(Comparator.comparing(Club::getId));
        return eligible;
    }

    /**
     * FIX-CUPBOT: the start season's entry. The data edition lists the 32 clubs of the real first round proper, so a
     * Football League club that entered the real qualifying rounds and went out there (1888-89: Bolton, Stoke; Everton
     * scratched) would never play a tie: the real qualifying results would decide the player's season (D17). Every
     * League club of the save missing from the list enters one qualifying round instead, against as many of the
     * list's non-League clubs (drawn), for as many places; the rest of the list is exempt. AI clubs the same (D31).
     *
     * @return the entry, or null when every League club is already in the list (the edition stays as the data has it)
     */
    public static Entry startSeason(SaveGame game, List<Long> dataEntrants,
            com.rndmodgames.futtoboru.engine.random.RandomSource rng) {
        League league = Leagues.topOf(game, Leagues.ENGLAND_FL);
        if (game == null || dataEntrants == null || league == null || league.getLeagueClubs() == null) {
            return null;
        }
        List<Long> missing = new ArrayList<>();
        for (Club c : league.getLeagueClubs()) {
            if (eligible(c) && !dataEntrants.contains(c.getId()) && !missing.contains(c.getId())) {
                missing.add(c.getId());
            }
        }
        List<Long> pool = new ArrayList<>();
        for (Long id : dataEntrants) {
            Club c = game.getClubById(id);
            if (id != null && (c == null || !Leagues.lists(league, c))) {
                pool.add(id);
            }
        }
        if (missing.isEmpty() || pool.size() < missing.size()) {
            return null;
        }
        missing.sort(Comparator.naturalOrder());
        pool.sort(Comparator.naturalOrder());
        List<Long> qualifiers = new ArrayList<>();
        for (int i = 0; i < missing.size(); i++) {
            qualifiers.add(pool.remove(rng.nextInt(pool.size())));
        }
        List<Long> exempt = new ArrayList<>();
        for (Long id : dataEntrants) {
            if (id != null && !qualifiers.contains(id) && !exempt.contains(id)) {
                exempt.add(id);
            }
        }
        List<Long> entrants = new ArrayList<>(exempt);
        entrants.addAll(qualifiers);
        entrants.addAll(missing);
        entrants.sort(Comparator.naturalOrder());
        return new Entry(entrants, exempt, 1, missing.size());
    }

    /** Keeps {@code keep} clubs: League clubs and the player's club first, then by id */
    private static List<Long> cut(SaveGame game, List<Long> others, League league, int keep) {
        Club player = game.getCurrentClub();
        List<Long> ordered = new ArrayList<>(others);
        ordered.sort(Comparator.comparing((Long id) -> {
            if (player != null && id.equals(player.getId())) {
                return 0;
            }
            Club c = game.getClubById(id);
            return c != null && Leagues.lists(league, c) ? 1 : c != null && Leagues.of(game, c) != null ? 2 : 3;
        }).thenComparing(Comparator.naturalOrder()));
        List<Long> kept = new ArrayList<>(ordered.subList(0, Math.max(0, Math.min(keep, ordered.size()))));
        kept.sort(Comparator.naturalOrder());
        return kept;
    }

    /** The clubs that reached the last {@link #EXEMPT_LAST} of last season, furthest first, topped up by the table */
    static List<Long> exempt(CompetitionEdition last, Collection<Match> lastMatches, League league,
            Set<Long> eligible) {
        return exempt(last, lastMatches, league, eligible, EXEMPT_COUNT);
    }

    /** As above with the exempt count of the entry rule (the {@link #EXEMPT_LAST} reach stays the placeholder) */
    static List<Long> exempt(CompetitionEdition last, Collection<Match> lastMatches, League league,
            Set<Long> eligible, int exemptCount) {
        Map<Long, Integer> furthest = new HashMap<>();
        int finalRound = 0;
        if (lastMatches != null) {
            for (Match m : lastMatches) {
                if (m != null && m.getRound() != null) {
                    finalRound = Math.max(finalRound, m.getRound());
                }
            }
            for (Match m : lastMatches) {
                if (m == null || m.getRound() == null) {
                    continue;
                }
                for (Long id : new Long[] { m.getHomeClubId(), m.getAwayClubId() }) {
                    if (id != null) {
                        furthest.merge(id, m.getRound(), Math::max);
                    }
                }
            }
        }
        if (last != null && last.getChampionsId() != null) {
            furthest.merge(last.getChampionsId(), finalRound + 1, Math::max); // the holders went furthest
        }
        // the round with EXEMPT_LAST clubs: that many rounds before the final's two
        int fromFinal = Integer.numberOfTrailingZeros(Integer.highestOneBit(Math.max(2, EXEMPT_LAST))) - 1;
        int reached = Math.max(1, finalRound - fromFinal);
        List<Long> out = new ArrayList<>();
        furthest.entrySet().stream()
                .filter(e -> e.getValue() >= reached && eligible.contains(e.getKey()))
                .sorted(Map.Entry.<Long, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .limit(exemptCount)
                .forEach(e -> out.add(e.getKey()));
        if (league != null && out.size() < exemptCount) {
            for (Long id : lastTable(league)) {
                if (out.size() >= exemptCount) {
                    break;
                }
                if (eligible.contains(id) && !out.contains(id)) {
                    out.add(id);
                }
            }
        }
        return out;
    }

    /** The Football League's last final table, top first (empty before a season completes) */
    private static List<Long> lastTable(League league) {
        List<Long> out = new ArrayList<>();
        if (league.getEditions() == null) {
            return out;
        }
        for (int i = league.getEditions().size() - 1; i >= 0; i--) {
            CompetitionEdition e = league.getEditions().get(i);
            if (e != null && !e.getFinalStandings().isEmpty()) {
                List<LeagueStandingRow> rows = new ArrayList<>(e.getFinalStandings());
                rows.sort(Comparator.comparing(r -> r.getPosition() == null ? Integer.MAX_VALUE : r.getPosition()));
                for (LeagueStandingRow r : rows) {
                    if (r.getClubId() != null) {
                        out.add(r.getClubId());
                    }
                }
                return out;
            }
        }
        return out;
    }

    /** The countries of the last edition's entrants and of the League's clubs (empty: any country) */
    private static Set<Long> countries(SaveGame game, CompetitionEdition last, League league) {
        Set<Long> out = new HashSet<>();
        if (last != null) {
            for (Long id : last.getParticipantClubsIds()) {
                Club c = game.getClubById(id);
                if (c != null && c.getCountry() != null && c.getCountry().getId() != null) {
                    out.add(c.getCountry().getId());
                }
            }
        }
        if (league != null && league.getLeagueClubs() != null) {
            for (Club c : league.getLeagueClubs()) {
                if (c != null && c.getCountry() != null && c.getCountry().getId() != null) {
                    out.add(c.getCountry().getId());
                }
            }
        }
        return out;
    }

    private static boolean inCountries(Club c, Set<Long> countries) {
        return countries.isEmpty() || (c.getCountry() != null && countries.contains(c.getCountry().getId()));
    }
}
