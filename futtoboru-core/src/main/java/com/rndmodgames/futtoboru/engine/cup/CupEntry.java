package com.rndmodgames.futtoboru.engine.cup;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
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
 * League's last final table. C2-13: these are the edges of the cup's qualification record ({@link Qualification}).</li>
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
    public enum Reason { EXEMPT, QUALIFYING, DIRECT, NO_SIDE, CUT, NOT_MEMBER,
        /** FIX-SCO65-A: a continental cup the club did not qualify for (its places go by last season's results) */
        NOT_QUALIFIED,
        /** FIX-SCO65-A: an invitation cup (a charity cup) that did not ask the club */
        NOT_INVITED }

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
            if (cup != null && cup.isContinental()) {
                return Reason.NOT_QUALIFIED; // FIX-SCO65-A: entry by qualification, never a full entry
            }
            if (CharityCups.isCharity(cup)) {
                return Reason.NOT_INVITED;
            }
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
        return next(game, cup, last, lastMatches, calendarRounds, format, null, 0);
    }

    /**
     * C2-13: as above with the cup's qualification record for the season ({@link Qualification#at}): its edges name
     * the exempt clubs (the FA Cup: the holders, last season's last sixteen, the League's table). Null: the rule the
     * code had before the graph ({@link Qualification#defaultExemptions}), the same edges.
     *
     * @param startYear the edition's start year (the record's qualification day)
     */
    public static Entry next(SaveGame game, com.rndmodgames.futtoboru.data.Competition cup, CompetitionEdition last,
            Collection<Match> lastMatches, int calendarRounds, CupFormat format, Qualification.Rule rule,
            int startYear) {
        int properClubs = format != null && format.properClubs() > 0 ? format.properClubs() : PROPER_CLUBS;
        Qualification.Rule exemptions = rule != null ? rule : Qualification.defaultExemptions();
        int exemptCount = format != null ? Math.max(0, format.exemptCount())
                : exemptions.count() != null ? exemptions.count() : EXEMPT_COUNT;
        int maxQualifying = format != null ? Math.max(0, format.qualifyingRounds()) : MAX_QUALIFYING_ROUNDS;
        League league = leagueOf(game, cup);
        List<Club> eligible = eligibleClubs(game, cup, last);
        Set<Long> eligibleIds = new LinkedHashSet<>();
        for (Club c : eligible) {
            eligibleIds.add(c.getId());
        }

        List<Long> exempt = exemptCount <= 0 ? new ArrayList<>()
                : Qualification.resolve(exemptions,
                        new QualificationWorld(game, cup != null ? cup.getDataId() : null, last,
                                lastMatches != null ? lastMatches : List.of(), league),
                        startYear, eligibleIds::contains, exemptCount).clubs();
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
        return NationalCups.ownCalendar(cup) ? NationalCups.leagueOf(game, cup) : Leagues.topOf(game, Leagues.legacyPyramid());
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
            // LD-12 (LEAGUE_DETAIL 3.6): a club whose level holds no squads (Scores, Names, Off) is skipped; the
            // qualification edges that would name it fall back to the next eligible club
            if (eligible(c) && seen.add(c.getId())
                    && com.rndmodgames.futtoboru.system.newgame.LeagueDetail.hasMen(game, c) && (national ? NationalCups.member(cup, c)
                    : inCountries(c, countries) && !(c.getCountry() != null && ownCup.contains(c.getCountry().getId()))
                            && NationalCups.member(game, cup, c))) { // FIX-CUP-MEMBER: its association's clubs only
                eligible.add(c);
            }
        }
        eligible.sort(Comparator.comparing(Club::getId));
        return eligible;
    }

    /**
     * PLAY65-01 (D17, D31): whether {@link #startSeason} may add the League clubs a data edition leaves out. Only a cup
     * of the League's own country that a League club neither declines nor reaches by a closed qualification (the FA
     * Cup): never another country's cup (the 1965-66 Scottish League Cup drew twenty English First Division clubs
     * into its sections), an opt-in cup whose absentees declined (the League Cup) or a cup of named clubs (the Charity
     * Shield). A cup with no data id or country (tests, legacy) is the FA Cup's case.
     */
    public static boolean leagueClubsPlayIn(SaveGame game, Competition cup, int startYear) {
        if (cup == null || cup.getDataId() == null) {
            return true;
        }
        League league = Leagues.topOf(game, Leagues.legacyPyramid());
        Long leagueCountry = league != null && league.getCountry() != null ? league.getCountry().getId() : null;
        if (cup.getCountryId() != null && leagueCountry != null && !cup.getCountryId().equals(leagueCountry)) {
            return false;
        }
        CupStructure structure = CupStructure.at(startYear, cup.getDataId());
        if (structure != null && structure.optIn()) {
            return false;
        }
        Qualification.Rule rule = Qualification.at(cup.getDataId(), startYear);
        return rule == null || !rule.closed();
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
        League league = Leagues.topOf(game, Leagues.legacyPyramid());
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
