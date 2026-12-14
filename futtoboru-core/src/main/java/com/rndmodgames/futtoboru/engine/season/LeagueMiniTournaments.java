package com.rndmodgames.futtoboru.engine.season;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.cup.CupBracketManager;
import com.rndmodgames.futtoboru.engine.cup.CupGroups;
import com.rndmodgames.futtoboru.engine.cup.MiniTournament;
import com.rndmodgames.futtoboru.engine.cup.PenaltyShootout;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ARG67-23 (D85, D80): plays a league's mini-tournament ({@link MiniTournament}: the Liga Mendocina's Torneo de los 4)
 * in the world, AI clubs and the player's alike (D31). Each day, for every block of the year: once the league has played
 * the block's round (or its final table is in), the top clubs of the table bar the reigning champion are drawn into the
 * edition (section 1; the champion waits alone in section 2), their matches are fixed on free midweek days (fixtures and
 * the paper show them under the competition's name), then the final against the champion over its legs; the winner is
 * the edition's champion, which a {@code PLAYOFF} edge of the qualification graph reads. A level knock-out match or a
 * level aggregate goes to extra time, then the kicks from the mark. The matches are cup matches with no cup edition, so
 * they count in no league table.
 */
public final class LeagueMiniTournaments {

    /** bracket path prefix of a mini-tournament match: then {@code SF<n>}, {@code F}, {@code R<n>} or {@code L<n>} */
    static final String PATH = "LMT";
    static final String SEMI = PATH + "SF";
    static final String FINAL = PATH + "F";
    static final String ROUND = PATH + "R";
    static final String LEG = PATH + "L";

    static final int[] POINTS = { 2, 1, 0 };
    static final List<com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker> ORDER = List.of(
            com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker.POINTS,
            com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker.GOAL_DIFFERENCE,
            com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker.GOALS_SCORED,
            com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker.LOTS);

    public static final String MSG_MINI = "LEAGUE_MINI_TOURNAMENT";

    private LeagueMiniTournaments() {
    }

    // ------------------------------------------------------------------------------------------------ the world's read

    /** The winner of the competition's edition of {@code year} (its final against the champion), or null. */
    public static Long winner(SaveGame game, String competition, int year) {
        CompetitionEdition ed = game != null ? editionOf(game, competition, year, false) : null;
        return ed != null ? ed.getChampionsId() : null;
    }

    /**
     * True while the world will still decide the edition of {@code year}: a block covers the year, its league is played
     * in this world and the year is not over, and no winner is known yet.
     */
    public static boolean pending(SaveGame game, String competition, int year) {
        if (game == null || game.getGameDate() == null) {
            return false;
        }
        MiniTournament m = MiniTournament.at(competition, year);
        if (m == null || game.getGameDate().getYear() > year || winner(game, competition, year) != null) {
            return false;
        }
        League league = Leagues.byDataId(game, m.league());
        return league != null && league.getLeagueClubs() != null && league.getLeagueClubs().size() > m.places();
    }

    // ------------------------------------------------------------------------------------------------ the days

    /** Runs every mini-tournament of the game's year one day on. */
    public static void daily(SaveGame game, MessageManager messages, RandomSource random) {
        if (game == null || game.getGameDate() == null || game.getMainAuthority() == null) {
            return;
        }
        int year = game.getGameDate().getYear();
        for (MiniTournament m : MiniTournament.all(year)) {
            try {
                step(game, m, year, messages, random);
            } catch (RuntimeException e) {
                Log.error(Log.ENGINE_AUTHORITY, "LeagueMiniTournaments", m.competition() + " " + year + " failed", e);
            }
        }
    }

    static void step(SaveGame game, MiniTournament m, int year, MessageManager messages, RandomSource random) {
        Competition record = SplitYear.competition(game, m.competition());
        League league = Leagues.byDataId(game, m.league());
        if (record == null || league == null || league.getLeagueClubs() == null) {
            return;
        }
        CompetitionEdition ed = editionOf(game, m.competition(), year, false);
        LocalDate today = game.getGameDate().toLocalDate();
        if (ed == null) {
            List<Long> table = table(game, league, m, year);
            if (table.size() <= m.places()) {
                return; // the round is not reached yet
            }
            open(game, record, league, m, year, table, today);
            return;
        }
        if (ed.getChampionsId() != null) {
            return;
        }
        List<Long> entrants = ed.getSections().get(0).getClubIds();
        Long champion = ed.getSections().size() > 1 && !ed.getSections().get(1).getClubIds().isEmpty()
                ? ed.getSections().get(1).getClubIds().get(0) : null;
        List<Match> all = matches(game, record, ed);
        List<Match> legs = byPrefix(all, LEG);
        if (legs.isEmpty()) {
            Long first = stageWinner(game, m, ed, entrants, all, random);
            if (first == null) {
                return; // the tournament is still being played (or its next round was just fixed)
            }
            if (champion == null || champion.equals(first)) {
                finish(game, record, ed, first, champion, all, messages);
                return;
            }
            fixFinal(game, record, ed, m, first, champion, lastDay(all, today), 0);
            return;
        }
        if (!allPlayed(legs)) {
            return;
        }
        legs.sort(Comparator.comparing(Match::getBracketPath));
        int sets = legs.size() / Math.max(1, m.finalLegs());
        Long b = champion; // a: the tournament's winner, b: the champion who waited
        // ARG67-26: the legs of the last replay (or of the final) are the tie being settled
        List<Match> tie = legs.subList(legs.size() - Math.min(legs.size(), m.finalLegs()), legs.size());
        Long a = b != null && b.equals(tie.get(0).getHomeClubId()) ? tie.get(0).getAwayClubId()
                : tie.get(0).getHomeClubId();
        if (sets <= m.finalReplays() && aggregateLevel(tie, a)) {
            fixFinal(game, record, ed, m, a, b, lastDay(legs, today), legs.size());
            Log.info(Log.ENGINE_AUTHORITY, "LeagueMiniTournaments", ed.getName() + ": level, replay " + sets);
            return;
        }
        Match last = legs.get(legs.size() - 1);
        int[] agg = aggregate(tie, a);
        if (agg[0] == agg[1] && last.getShootoutHome() == null) {
            if (!Boolean.TRUE.equals(last.getExtraTime())) {
                CupBracketManager.playExtraTime(game, last, random);
                agg = aggregate(tie, a);
            }
            if (agg[0] == agg[1]) {
                PenaltyShootout.record(last, PenaltyShootout.playAfter(game, last, random));
            }
        }
        agg = aggregate(tie, a);
        Long w;
        if (agg[0] != agg[1]) {
            w = agg[0] > agg[1] ? a : b;
        } else if (last.getShootoutHome() != null && last.getShootoutAway() != null
                && !last.getShootoutHome().equals(last.getShootoutAway())) {
            w = last.getShootoutHome() > last.getShootoutAway() ? last.getHomeClubId() : last.getAwayClubId();
        } else {
            w = b; // placeholder (D30): a tie no rule settles stays with the champion
        }
        finish(game, record, ed, w, w.equals(a) ? b : a, all, messages);
    }

    /**
     * The table the entrants are read from, top first, once it is there: the live table when every club of the league
     * has played the block's round of the year's season, the season's final table for a block read at the end; empty
     * before.
     */
    static List<Long> table(SaveGame game, League league, MiniTournament m, int year) {
        CompetitionEdition season = null;
        for (CompetitionEdition e : league.getEditions() != null ? league.getEditions() : List.<CompetitionEdition>of()) {
            if (e != null && e.getStartDate() != null
                    && SeasonCalendar.startYearOf(e.getStartDate().toLocalDate(), league.calendarKey()) == year) {
                season = e;
            }
        }
        if (season == null) {
            return List.of();
        }
        List<Long> out = new ArrayList<>();
        if (!m.midSeason()) {
            List<LeagueStandingRow> rows = new ArrayList<>(season.getFinalStandings());
            rows.sort(Comparator.comparing(r -> r.getPosition() == null ? Integer.MAX_VALUE : r.getPosition()));
            for (LeagueStandingRow r : rows) {
                if (r.getClubId() != null) {
                    out.add(r.getClubId());
                }
            }
            return out;
        }
        if (!season.getFinalStandings().isEmpty()) {
            return List.of(); // the season is over: the mid-season round was missed (a world begun later)
        }
        List<Club> clubs = new ArrayList<>();
        for (Club c : league.getLeagueClubs()) {
            if (c == null || c.getId() == null) {
                continue;
            }
            if (n(c.getMatchesPlayed()) < m.afterRound()) {
                return List.of();
            }
            clubs.add(c);
        }
        // points, then goal difference (RB3-ARG-MZA-CBA: Palmira over Huracan LH 1968), then goals scored, then id
        clubs.sort(Comparator.comparingInt((Club c) -> n(c.getPoints())).reversed()
                .thenComparing(Comparator.comparingInt((Club c) -> n(c.getGoalsScored()) - n(c.getGoalsConceded()))
                        .reversed())
                .thenComparing(Comparator.comparingInt((Club c) -> n(c.getGoalsScored())).reversed())
                .thenComparing(Club::getId));
        for (Club c : clubs) {
            out.add(c.getId());
        }
        return out;
    }

    /**
     * ARG67-26: the club that waits for the final of the block's edition of {@code year} when the block names the
     * season before's champion (the world's, else history's holder), or null (no such champion, or the table's top).
     */
    public static Long waiting(SaveGame game, MiniTournament m, int year) {
        League league = game != null && m != null ? Leagues.byDataId(game, m.league()) : null;
        return league != null && m.previousChampion() ? champion(game, league, m, year, List.of()) : null;
    }

    /** the champion who waits for the final: the season before's (history's holder when the world has none) or the table's top */
    static Long champion(SaveGame game, League league, MiniTournament m, int year, List<Long> table) {
        if (!m.previousChampion()) {
            return table.isEmpty() ? null : table.get(0);
        }
        for (CompetitionEdition e : league.getEditions() != null ? league.getEditions() : List.<CompetitionEdition>of()) {
            if (e != null && e.getStartDate() != null && !e.getFinalStandings().isEmpty()
                    && SeasonCalendar.startYearOf(e.getStartDate().toLocalDate(), league.calendarKey()) == year - 1) {
                for (LeagueStandingRow r : e.getFinalStandings()) {
                    if (r.getPosition() != null && r.getPosition() == 1) {
                        return r.getClubId();
                    }
                }
            }
        }
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        Club data = db != null && m.holder() != null ? db.getClubByDataId(m.holder()) : null;
        Club inWorld = data != null && data.getId() != null ? game.getClubById(data.getId()) : null;
        return inWorld != null ? inWorld.getId() : null; // D17: history's champion of the season before
    }

    private static void open(SaveGame game, Competition record, League league, MiniTournament m, int year,
            List<Long> table, LocalDate today) {
        Long champion = champion(game, league, m, year, table);
        List<Long> entrants = new ArrayList<>();
        for (Long c : table) {
            if (entrants.size() < m.places() && !c.equals(champion)) {
                entrants.add(c);
            }
        }
        CompetitionEdition ed = new CompetitionEdition();
        ed.setId(game.getIdAllocator().nextId());
        ed.setName(record.getName() + " " + year);
        List<Long> clubs = new ArrayList<>(entrants);
        if (champion != null) {
            clubs.add(champion);
        }
        ed.getParticipantClubsIds().addAll(clubs);
        ed.setParticipantClubs(clubs.size());
        List<CupSection> sections = new ArrayList<>();
        CupSection four = new CupSection(1, entrants, 1, 1);
        four.setRows(CupGroups.table(entrants, List.of(), POINTS, ORDER, c -> name(game, c)));
        sections.add(four);
        if (champion != null) {
            sections.add(new CupSection(2, List.of(champion), 1, 1));
        }
        ed.setSections(sections);
        if (record.getEditions() == null) {
            record.setEditions(new ArrayList<>());
        }
        record.getEditions().add(ed);
        List<Match> made = new ArrayList<>();
        LocalDate day = freeDay(game, entrants, today.plusDays(3));
        if (MiniTournament.ROUND_ROBIN.equals(m.format())) {
            int n = 1;
            for (List<long[]> matchday : CupGroups.matchdays(four)) {
                for (long[] f : matchday) {
                    made.add(match(game, f[0], f[1], day, record.getId(), ROUND + n++));
                }
                day = freeDay(game, entrants, day.plusDays(4));
            }
        } else if (entrants.size() >= 4) { // 1 v 4, 2 v 3: the better placed at home
            made.add(match(game, entrants.get(0), entrants.get(3), day, record.getId(), SEMI + "1"));
            made.add(match(game, entrants.get(1), entrants.get(2), day, record.getId(), SEMI + "2"));
        } else if (entrants.size() >= 2) {
            made.add(match(game, entrants.get(0), entrants.get(1), day, record.getId(), FINAL));
        }
        ed.setStartDate(day.atStartOfDay());
        schedule(game, made);
        Log.info(Log.ENGINE_AUTHORITY, "LeagueMiniTournaments", ed.getName() + ": " + entrants.size()
                + " clubs from the table, champion " + name(game, champion) + " waits; " + made.size() + " matches");
    }

    /**
     * The tournament's winner once its matches are played (fixing the knock-out final when the semi-finals are in), or
     * null while it is being played.
     */
    private static Long stageWinner(SaveGame game, MiniTournament m, CompetitionEdition ed, List<Long> entrants,
            List<Match> all, RandomSource random) {
        CupSection four = ed.getSections().get(0);
        if (entrants.size() == 1) {
            return entrants.get(0);
        }
        if (MiniTournament.ROUND_ROBIN.equals(m.format())) {
            List<Match> rounds = byPrefix(all, ROUND);
            List<CupGroups.Result> results = results(rounds);
            four.setRows(CupGroups.table(entrants, results, POINTS, ORDER, c -> name(game, c)));
            return allPlayed(rounds) && !four.getRows().isEmpty() ? four.getRows().get(0).getClubId() : null;
        }
        List<Match> semis = byPrefix(all, SEMI);
        List<Match> fin = byPrefix(all, FINAL);
        if (!allPlayed(semis)) {
            return null;
        }
        if (fin.isEmpty()) {
            semis.sort(Comparator.comparing(Match::getBracketPath));
            Long w1 = knockOut(game, semis.get(0), random);
            Long w2 = knockOut(game, semis.get(1), random);
            Long host = entrants.indexOf(w1) <= entrants.indexOf(w2) ? w1 : w2;
            Long away = host.equals(w1) ? w2 : w1;
            LocalDate day = freeDay(game, List.of(w1, w2), lastDay(semis, null).plusDays(3));
            schedule(game, List.of(match(game, host, away, day, competitionIdOf(ed, game, m), FINAL)));
            return null;
        }
        if (!allPlayed(fin)) {
            return null;
        }
        return knockOut(game, fin.get(0), random);
    }

    private static Long competitionIdOf(CompetitionEdition ed, SaveGame game, MiniTournament m) {
        Competition c = SplitYear.competition(game, m.competition());
        return c != null ? c.getId() : null;
    }

    /** a knock-out match's winner: more goals, else extra time, else the kicks from the mark (each played once) */
    static Long knockOut(SaveGame game, Match m, RandomSource random) {
        if (n(m.getHomeGoals()) == n(m.getAwayGoals()) && !Boolean.TRUE.equals(m.getExtraTime())) {
            CupBracketManager.playExtraTime(game, m, random);
        }
        if (n(m.getHomeGoals()) == n(m.getAwayGoals()) && m.getShootoutHome() == null) {
            PenaltyShootout.record(m, PenaltyShootout.playAfter(game, m, random));
        }
        if (n(m.getHomeGoals()) != n(m.getAwayGoals())) {
            return n(m.getHomeGoals()) > n(m.getAwayGoals()) ? m.getHomeClubId() : m.getAwayClubId();
        }
        if (m.getShootoutHome() != null && m.getShootoutAway() != null && !m.getShootoutHome().equals(m.getShootoutAway())) {
            return m.getShootoutHome() > m.getShootoutAway() ? m.getHomeClubId() : m.getAwayClubId();
        }
        return m.getHomeClubId(); // placeholder (D30): the better-placed club hosts and keeps a tie no rule settles
    }

    /** the final against the champion: the first leg at the tournament winner's ground; one leg: at the champion's */
    private static void fixFinal(SaveGame game, Competition record, CompetitionEdition ed, MiniTournament m, Long first,
            Long champion, LocalDate after, int legsPlayed) {
        List<Match> made = new ArrayList<>();
        LocalDate day = freeDay(game, List.of(first, champion), after.plusDays(3));
        for (int leg = 1; leg <= m.finalLegs(); leg++) {
            boolean firstHosts = m.finalLegs() > 1 && leg % 2 == 1;
            made.add(match(game, firstHosts ? first : champion, firstHosts ? champion : first, day, record.getId(),
                    LEG + (legsPlayed + leg)));
            day = freeDay(game, List.of(first, champion), day.plusDays(4));
        }
        schedule(game, made);
    }

    /** true when the tie's legs leave {@code a} and the other club level on aggregate (ARG67-26: a replay is due) */
    static boolean aggregateLevel(List<Match> tie, Long a) {
        int[] agg = aggregate(tie, a);
        return agg[0] == agg[1];
    }

    private static void finish(SaveGame game, Competition record, CompetitionEdition ed, Long winner, Long loser,
            List<Match> all, MessageManager messages) {
        ed.setChampionsId(winner);
        ed.setRunnersUpId(loser);
        LocalDate end = lastDay(matches(game, record, ed), game.getGameDate().toLocalDate());
        ed.setEndDate(end.atTime(23, 0));
        Log.info(Log.ENGINE_AUTHORITY, "LeagueMiniTournaments", ed.getName() + " won by " + name(game, winner));
        if (messages == null) {
            return;
        }
        Message msg = new Message();
        msg.setCategory(MessageCategory.LEAGUE);
        msg.setMessageType(MSG_MINI);
        msg.setPriority(MessagePriority.NORMAL);
        msg.setTitle(LanguageModLoader.format("mini_tournament_won_title", ed.getName(), name(game, winner)));
        msg.setPlainTextMessage(loser == null
                ? LanguageModLoader.format("mini_tournament_won_alone", ed.getName(), name(game, winner))
                : LanguageModLoader.format("mini_tournament_won_text", ed.getName(), name(game, winner), name(game, loser)));
        msg.setIsRead(false);
        msg.setIsDeleted(false);
        messages.deliverMessage(msg);
    }

    // ------------------------------------------------------------------------------------------------ helpers

    /** the competition's edition of {@code year} in this save, or null */
    static CompetitionEdition editionOf(SaveGame game, String competition, int year, boolean create) {
        Competition record = null;
        if (game.getAllLeagues() != null) {
            for (Competition c : game.getAllLeagues()) {
                if (c != null && competition != null && competition.equals(c.getDataId())) {
                    record = c;
                }
            }
        }
        if (record == null || record.getEditions() == null) {
            return null;
        }
        for (CompetitionEdition e : record.getEditions()) {
            if (e != null && e.getStartDate() != null && e.getStartDate().getYear() == year) {
                return e;
            }
        }
        return null;
    }

    /** the first day on or after {@code from}, a Wednesday first, when none of the clubs has a match the day before, on or after */
    static LocalDate freeDay(SaveGame game, List<Long> clubs, LocalDate from) {
        LocalDate day = from.with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.WEDNESDAY));
        for (int tries = 0; tries < 60; tries++, day = day.plusDays(1)) {
            if (free(game, clubs, day)) {
                return day;
            }
        }
        return day;
    }

    private static boolean free(SaveGame game, List<Long> clubs, LocalDate day) {
        for (Long id : clubs) {
            Club c = id != null ? game.getClubById(id) : null;
            for (Match m : c != null && c.getScheduledMatches() != null ? c.getScheduledMatches() : List.<Match>of()) {
                if (m != null && m.getMatchDateTime() != null
                        && Math.abs(java.time.temporal.ChronoUnit.DAYS.between(m.getMatchDateTime().toLocalDate(), day)) <= 1) {
                    return false;
                }
            }
        }
        return true;
    }

    private static Match match(SaveGame game, long home, long away, LocalDate day, Long competitionId, String path) {
        Match m = new Match();
        m.setId(game.getIdAllocator().nextId());
        m.setHomeClubId(home);
        m.setAwayClubId(away);
        m.setCompetitionId(competitionId);
        m.setMatchType(Match.CUP_MATCH); // no cup edition: it counts in no league table and no bracket
        m.setBracketPath(path);
        m.setMatchDateTime(day.atTime(SeasonCalendar.KICK_OFF));
        m.setProposeDateTime(m.getMatchDateTime());
        m.setIsProposed(false);
        m.setIsAccepted(true);
        m.setIsPlayed(false);
        return m;
    }

    private static void schedule(SaveGame game, List<Match> made) {
        for (Match m : made) {
            for (Long id : new Long[] { m.getHomeClubId(), m.getAwayClubId() }) {
                Club c = game.getClubById(id);
                if (c != null) {
                    if (c.getScheduledMatches() == null) {
                        c.setScheduledMatches(new ArrayList<>());
                    }
                    c.getScheduledMatches().add(m);
                }
            }
        }
    }

    /** the edition's matches: its clubs' matches of the competition from the edition's start on, each once */
    static List<Match> matches(SaveGame game, Competition record, CompetitionEdition ed) {
        Map<Long, Match> out = new LinkedHashMap<>();
        LocalDate from = ed.getStartDate() != null ? ed.getStartDate().toLocalDate() : LocalDate.MIN;
        for (Long id : ed.getParticipantClubsIds()) {
            Club c = game.getClubById(id);
            if (c == null) {
                continue;
            }
            for (List<Match> list : Arrays.asList(c.getScheduledMatches(), c.getPlayedMatches())) {
                for (Match m : list != null ? list : List.<Match>of()) {
                    if (m != null && m.getId() != null && record.getId() != null
                            && record.getId().equals(m.getCompetitionId()) && m.getBracketPath() != null
                            && m.getBracketPath().startsWith(PATH) && m.getMatchDateTime() != null
                            && !m.getMatchDateTime().toLocalDate().isBefore(from)
                            && m.getMatchDateTime().getYear() == from.getYear()) {
                        out.putIfAbsent(m.getId(), m);
                    }
                }
            }
        }
        return new ArrayList<>(out.values());
    }

    private static List<Match> byPrefix(List<Match> all, String prefix) {
        List<Match> out = new ArrayList<>();
        for (Match m : all) {
            if (m.getBracketPath().startsWith(prefix)) {
                out.add(m);
            }
        }
        return out;
    }

    private static List<CupGroups.Result> results(List<Match> list) {
        List<CupGroups.Result> out = new ArrayList<>();
        for (Match m : list) {
            if (Boolean.TRUE.equals(m.getIsPlayed()) && m.getHomeGoals() != null && m.getAwayGoals() != null) {
                out.add(new CupGroups.Result(m.getHomeClubId(), m.getAwayClubId(), m.getHomeGoals(), m.getAwayGoals()));
            }
        }
        return out;
    }

    /** goals over the legs: {for {@code a}, for the other} */
    private static int[] aggregate(List<Match> legs, Long a) {
        int[] g = new int[2];
        for (Match m : legs) {
            boolean home = a.equals(m.getHomeClubId());
            g[0] += home ? n(m.getHomeGoals()) : n(m.getAwayGoals());
            g[1] += home ? n(m.getAwayGoals()) : n(m.getHomeGoals());
        }
        return g;
    }

    private static boolean allPlayed(List<Match> list) {
        for (Match m : list) {
            if (!Boolean.TRUE.equals(m.getIsPlayed())) {
                return false;
            }
        }
        return !list.isEmpty();
    }

    private static LocalDate lastDay(List<Match> list, LocalDate none) {
        LocalDate last = none;
        for (Match m : list) {
            LocalDate d = m.getMatchDateTime().toLocalDate();
            last = last == null || d.isAfter(last) ? d : last;
        }
        return last;
    }

    private static int n(Integer v) {
        return v != null ? v : 0;
    }

    private static String name(SaveGame game, Long id) {
        Club c = id != null ? game.getClubById(id) : null;
        return c != null ? c.getName() : String.valueOf(id);
    }
}
