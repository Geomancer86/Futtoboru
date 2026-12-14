package com.rndmodgames.futtoboru.engine.season;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
import com.rndmodgames.futtoboru.engine.cup.CupGroups;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIX-NAC67-E (D85 "exactly as sourced", D80, D31): a pyramid link's {@code reclassification} mechanism, the AFA's
 * Reclasificatorio of 1967 and 1968 (RSSSF arg67/arg68): the upper level's {@code upperPlaces} (read in each zone of
 * its edition when it has zones: the Metropolitano's 9th to 11th) and the lower level's {@code lowerPlaces} (Primera
 * B's first four) play one table, home and away ({@code legs}; points and order from the stage's competition record,
 * {@code competition}); its first {@code count} places play in the upper level next season, the rest in the lower.
 * Nothing here names a country, a competition or a year: the data does.
 * <p>
 * The stage opens once both levels' final tables of the season are in, its first round three days on and not before
 * the sourced opening of its competition's dated {@code stages} block ({@code opens}, NAC67-20: 13 August 1967), a
 * round a Sunday when they fit by the sourced {@code closes} (23 December 1967), else Sundays and Wednesdays (the
 * game's Primera B is one table to December, so its first four are known only then: placeholder, D30). Its matches are cup matches of the stage's competition with no cup edition, so they
 * count in no league table. Until it is decided the pyramid's next editions wait ({@link PyramidRollCall#ready}); then
 * {@link PyramidRollCall#members} moves the clubs it sent up and down ({@link #resolve}). The player's club plays it as
 * the AI's do; it gets a letter when it is formed, and (NAC67-22) the result with who goes up and down and their
 * places, to any club of the country.
 */
public final class ReclassificationStage {

    /** the mechanism kind in {@code pyramids.json} */
    public static final String KIND = "reclassification";
    /** bracket path prefix of a stage match: then the season's start year, {@code M} and the match number */
    static final String PATH = "RCL";

    public static final String MSG_STAGE = "RECLASSIFICATION_STAGE";

    private ReclassificationStage() {
    }

    /** the link's reclassification mechanism (in {@code down}, else {@code up}), or null */
    static PyramidSeason.Mechanism of(PyramidSeason.Link link) {
        return link == null ? null : link.mechanism(KIND);
    }

    /** what a decided stage did: the lower level's clubs that go up and the upper level's that go down */
    record Outcome(List<Long> up, List<Long> down) {
    }

    // ------------------------------------------------------------------------------------------------ the days

    /** Opens, keeps and closes every reclassification stage of the world's pyramids (the season just ended and this one). */
    public static void daily(SaveGame game, MessageManager messages) {
        if (game == null || game.getGameDate() == null) {
            return;
        }
        int now = game.getGameDate().getYear();
        for (String pyramid : pyramids(game)) {
            for (PyramidSeason.Link link : Pyramids.links(pyramid)) {
                PyramidSeason.Mechanism m = of(link);
                if (m == null || link.upper() == null || link.lower() == null || m.competition() == null) {
                    continue;
                }
                for (int year = now - 1; year <= now; year++) {
                    if (!link.holdsIn(year)) {
                        continue;
                    }
                    try {
                        step(game, pyramid, link, m, year, messages);
                    } catch (RuntimeException e) {
                        Log.error(Log.ENGINE_AUTHORITY, "ReclassificationStage", m.competition() + " " + year
                                + " failed", e);
                    }
                }
            }
        }
    }

    static void step(SaveGame game, String pyramid, PyramidSeason.Link link, PyramidSeason.Mechanism m, int year,
            MessageManager messages) {
        Levels lv = levels(game, pyramid, link, year);
        if (lv == null) {
            return; // a level not in the world, or its season not over
        }
        Competition record = SplitYear.competition(game, m.competition());
        if (record == null) {
            return;
        }
        CompetitionEdition ed = editionOf(record, lv.upper(), year);
        if (ed == null) {
            open(game, record, lv, m, year, messages);
            return;
        }
        if (!ed.getFinalStandings().isEmpty()) {
            return;
        }
        SplitYear.RegionalStage rules = SplitYear.regionalStage(m.competition(), year);
        List<Match> all = matches(game, record, ed, year);
        CupSection table = ed.getSections().get(0);
        table.setRows(CupGroups.table(table.getClubIds(), results(all), rules.points(), rules.order(),
                c -> name(game, c)));
        if (all.isEmpty() || !all.stream().allMatch(x -> Boolean.TRUE.equals(x.getIsPlayed()))) {
            return;
        }
        List<LeagueStandingRow> rows = table.getRows();
        ed.setFinalStandings(new ArrayList<>(rows));
        ed.setChampionsId(rows.get(0).getClubId());
        ed.setRunnersUpId(rows.size() > 1 ? rows.get(1).getClubId() : null);
        Outcome o = outcome(ed, lv, m);
        Log.info(Log.ENGINE_AUTHORITY, "ReclassificationStage", ed.getName() + " decided: up " + names(game, o.up())
                + ", down " + names(game, o.down()));
        com.rndmodgames.futtoboru.engine.committee.RouteGoals.stageEnded(game, m.competition(), year, rows,
                game.getGameDate(), null, null); // judged here; the verdict line rides the closing letter
        closingLetter(game, ed, lv, m, o, messages, m.competition(), year);
    }

    /** the two levels' leagues and editions of the season, both with their final tables; null otherwise */
    record Levels(League upper, League lower, CompetitionEdition upperEdition, CompetitionEdition lowerEdition) {
    }

    static Levels levels(SaveGame game, String pyramid, PyramidSeason.Link link, int year) {
        League upper = null;
        League lower = null;
        for (League l : Leagues.all(game)) {
            if (!pyramid.equals(Leagues.pyramidOf(game, l)) || l.isLapsed()) {
                continue;
            }
            int level = Leagues.levelOf(game, l);
            if (level == link.upper()) {
                upper = l;
            } else if (level == link.lower()) {
                lower = l;
            }
        }
        CompetitionEdition ue = upper != null ? PyramidRollCall.edition(upper, year) : null;
        CompetitionEdition le = lower != null ? PyramidRollCall.edition(lower, year) : null;
        if (ue == null || le == null || ue.getFinalStandings().isEmpty() || le.getFinalStandings().isEmpty()) {
            return null;
        }
        return new Levels(upper, lower, ue, le);
    }

    /**
     * The entrants, upper level first: the places of each zone of an edition with zones, else of its final table;
     * a place beyond a zone or table is left out
     */
    static List<Long> entrants(CompetitionEdition upper, CompetitionEdition lower, PyramidSeason.Mechanism m) {
        Set<Long> out = new LinkedHashSet<>();
        out.addAll(places(upper, m.upperPlaces()));
        out.addAll(places(lower, m.lowerPlaces()));
        return new ArrayList<>(out);
    }

    private static List<Long> places(CompetitionEdition e, List<Integer> places) {
        List<Long> out = new ArrayList<>();
        List<List<LeagueStandingRow>> tables = new ArrayList<>();
        if (e.getSections() != null && !e.getSections().isEmpty()) {
            List<CupSection> sections = new ArrayList<>(e.getSections());
            sections.sort(Comparator.comparingInt(CupSection::getNumber));
            for (CupSection s : sections) {
                tables.add(s.getRows());
            }
        } else {
            tables.add(e.getFinalStandings());
        }
        for (List<LeagueStandingRow> t : tables) {
            List<LeagueStandingRow> rows = new ArrayList<>(t != null ? t : List.<LeagueStandingRow>of());
            rows.sort(Comparator.comparing(r -> r.getPosition() != null ? r.getPosition() : Integer.MAX_VALUE));
            for (Integer p : places != null ? places : List.<Integer>of()) {
                if (p != null && p >= 1 && p <= rows.size() && rows.get(p - 1).getClubId() != null) {
                    out.add(rows.get(p - 1).getClubId());
                }
            }
        }
        return out;
    }

    private static void open(SaveGame game, Competition record, Levels lv, PyramidSeason.Mechanism m, int year,
            MessageManager messages) {
        List<Long> entrants = new ArrayList<>();
        for (Long id : entrants(lv.upperEdition(), lv.lowerEdition(), m)) {
            if (game.getClubById(id) != null) {
                entrants.add(id);
            }
        }
        if (entrants.size() < 2) {
            return; // nobody to play: nobody moves (resolve)
        }
        SplitYear.RegionalStage rules = SplitYear.regionalStage(m.competition(), year);
        int legs = m.legs() != null ? m.legs() : rules.legs();
        CupSection table = new CupSection(1, entrants, legs == 1 ? 1 : 2, m.count() != null ? m.count() : 0);
        table.setRows(CupGroups.table(entrants, List.of(), rules.points(), rules.order(), c -> name(game, c)));
        CompetitionEdition ed = new CompetitionEdition();
        ed.setId(game.getIdAllocator().nextId());
        ed.setName(record.getName() + " " + label(lv.upper(), year));
        ed.getParticipantClubsIds().addAll(entrants);
        ed.setParticipantClubs(entrants.size());
        ed.setSections(new ArrayList<>(List.of(table)));
        List<Match> made = new ArrayList<>();
        LocalDate today = game.getGameDate().toLocalDate();
        List<List<long[]>> matchdays = CupGroups.matchdays(table);
        List<LocalDate> days = days(game, entrants, today, matchdays.size(), window(m.competition(), year));
        int n = 1;
        for (int d = 0; d < matchdays.size(); d++) {
            for (long[] f : matchdays.get(d)) {
                made.add(match(game, f[0], f[1], days.get(d), record.getId(), PATH + year + "M" + n++));
            }
        }
        LocalDate first = days.isEmpty() ? today : days.get(0);
        LocalDate lastDay = days.isEmpty() ? today : days.get(days.size() - 1);
        ed.setStartDate(first.atStartOfDay());
        ed.setEndDate(lastDay.atTime(23, 0));
        if (record.getEditions() == null) {
            record.setEditions(new ArrayList<>());
        }
        record.getEditions().add(ed);
        for (Match x : made) {
            for (Long id : new Long[] { x.getHomeClubId(), x.getAwayClubId() }) {
                Club c = game.getClubById(id);
                if (c.getScheduledMatches() == null) {
                    c.setScheduledMatches(new ArrayList<>());
                }
                c.getScheduledMatches().add(x);
            }
        }
        Log.info(Log.ENGINE_AUTHORITY, "ReclassificationStage", ed.getName() + ": " + entrants.size() + " clubs ("
                + names(game, entrants) + "), " + made.size() + " matches from " + first);
        // ARG68-12: every club of the stage holds the board's survival aim (a place among the seats); AI clubs too (D31)
        com.rndmodgames.futtoboru.engine.committee.RouteGoals.stageOpened(game, m.competition(), year, entrants,
                game.getGameDate(), m.count() != null && m.count() > 0 ? m.count() : entrants.size() / 2);
        if (messages != null) {
            letter(messages, LanguageModLoader.format("reclass_founded_title", record.getName(), entrants.size()),
                    foundingText(game, ed, lv, m, entrants, first, lastDay));
        }
    }

    /** NAC67-13: the founding letter's text: who plays the stage and why (their places), and its dates */
    static String foundingText(SaveGame game, CompetitionEdition ed, Levels lv, PyramidSeason.Mechanism m,
            List<Long> entrants, LocalDate first, LocalDate last) {
        Club own = game.getCurrentClub();
        String you = own == null ? "" : entrants.contains(own.getId())
                ? LanguageModLoader.format("reclass_founded_in", own.getName())
                : LanguageModLoader.format("reclass_founded_out", own.getName());
        return LanguageModLoader.format("reclass_founded_text", ed.getName(), entrants.size(),
                lv.upper().getName(), placesText(m.upperPlaces()), lv.lower().getName(), placesText(m.lowerPlaces()),
                names(game, entrants), String.valueOf(first), String.valueOf(last),
                m.count() != null ? m.count() : 0, you);
    }

    private static String placesText(List<Integer> places) {
        List<String> out = new ArrayList<>();
        for (Integer p : places != null ? places : List.<Integer>of()) {
            out.add(String.valueOf(p));
        }
        return String.join(", ", out);
    }

    /** the first Sunday or Wednesday on or after {@code from} when none of the clubs plays the day before, on or after */
    static LocalDate nextDay(SaveGame game, List<Long> clubs, LocalDate from) {
        return nextDay(game, clubs, from, false);
    }

    /** as {@link #nextDay(SaveGame, List, LocalDate)}; {@code sundays}: a Sunday only */
    static LocalDate nextDay(SaveGame game, List<Long> clubs, LocalDate from, boolean sundays) {
        for (LocalDate d = from; d.isBefore(from.plusDays(60)); d = d.plusDays(1)) {
            if ((d.getDayOfWeek() == DayOfWeek.SUNDAY || (!sundays && d.getDayOfWeek() == DayOfWeek.WEDNESDAY))
                    && free(game, clubs, d)) {
                return d;
            }
        }
        return from;
    }

    /**
     * NAC67-20: the stage's sourced days of season {@code year}, from its competition's dated {@code stages} block
     * ({@code opens}, {@code closes}: MM-DD of the season's year); nulls where the data has none.
     */
    record Window(LocalDate opens, LocalDate closes) {
        static final Window NONE = new Window(null, null);
    }

    static Window window(String competition, int year) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        return window(db != null ? db.getGameData() : null, competition, year);
    }

    static Window window(GameData data, String competition, int year) {
        DataRecord c = data != null && competition != null ? data.get(GameData.COMPETITION, competition) : null;
        JsonValue blocks = c != null ? c.raw("stages") : null;
        Window out = Window.NONE;
        for (JsonValue b = blocks != null ? blocks.child : null; b != null; b = b.next) {
            if (!"groups".equals(b.getString("kind", null)) || year < seasonYear(b.getString("from", null), Integer.MIN_VALUE)
                    || year > seasonYear(b.getString("until", null), Integer.MAX_VALUE)) {
                continue;
            }
            out = new Window(day(b.getString("opens", null), year), day(b.getString("closes", null), year));
        }
        return out;
    }

    private static LocalDate day(String monthDay, int year) {
        try {
            return monthDay == null ? null : java.time.MonthDay.parse("--" + monthDay).atYear(year);
        } catch (java.time.format.DateTimeParseException e) {
            return null;
        }
    }

    private static int seasonYear(String key, int none) {
        try {
            return key != null && key.length() >= 4 ? Integer.parseInt(key.substring(0, 4)) : none;
        } catch (NumberFormatException e) {
            return none;
        }
    }

    /**
     * NAC67-20: the stage's {@code rounds} match days. They start three days after it is formed (its levels' final
     * tables are in), and not before the sourced opening of the year ({@link Window#opens}); one round a Sunday when
     * the rounds fit by the sourced closing day (1967: 13 August to 23 December, 18 rounds), else Sundays and
     * Wednesdays (a stage formed late, after a level that in the game ends later than it did: placeholder, D30).
     */
    static List<LocalDate> days(SaveGame game, List<Long> clubs, LocalDate today, int rounds, Window window) {
        LocalDate from = today.plusDays(3);
        if (window != null && window.opens() != null && window.opens().isAfter(from)) {
            from = window.opens();
        }
        if (window != null && window.closes() != null) {
            List<LocalDate> weekly = schedule(game, clubs, from, rounds, true);
            if (!weekly.isEmpty() && !weekly.get(weekly.size() - 1).isAfter(window.closes())) {
                return weekly;
            }
        }
        return schedule(game, clubs, from, rounds, false);
    }

    private static List<LocalDate> schedule(SaveGame game, List<Long> clubs, LocalDate from, int rounds,
            boolean sundays) {
        List<LocalDate> out = new ArrayList<>();
        LocalDate day = from;
        for (int r = 0; r < rounds; r++) {
            day = nextDay(game, clubs, day, sundays);
            out.add(day);
            day = day.plusDays(3);
        }
        return out;
    }

    private static boolean free(SaveGame game, List<Long> clubs, LocalDate day) {
        for (Long id : clubs) {
            Club c = game.getClubById(id);
            for (Match x : c != null && c.getScheduledMatches() != null ? c.getScheduledMatches() : List.<Match>of()) {
                if (x != null && x.getMatchDateTime() != null && Math.abs(java.time.temporal.ChronoUnit.DAYS
                        .between(x.getMatchDateTime().toLocalDate(), day)) <= 1) {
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

    // ------------------------------------------------------------------------------------------------ the roll

    /**
     * @return true while a reclassification stage of the pyramid's season {@code year} is to be played or decided (its
     *         levels' final tables are in and it has clubs to play): the next editions wait for it
     */
    public static boolean pending(SaveGame game, String pyramid, int year) {
        if (game == null || pyramid == null) {
            return false;
        }
        for (PyramidSeason.Link link : Pyramids.links(pyramid)) {
            PyramidSeason.Mechanism m = of(link);
            if (m == null || m.competition() == null || !link.holdsIn(year) || link.upper() == null) {
                continue;
            }
            Levels lv = levels(game, pyramid, link, year);
            if (lv == null) {
                continue; // a level still playing waits by itself (PyramidRollCall.ready); a missing one plays nothing
            }
            Competition record = SplitYear.competition(game, m.competition());
            CompetitionEdition ed = record != null ? editionOf(record, lv.upper(), year) : null;
            if (ed == null) {
                long inWorld = entrants(lv.upperEdition(), lv.lowerEdition(), m).stream()
                        .filter(id -> game.getClubById(id) != null).count();
                if (record != null && inWorld >= 2) {
                    return true; // opens on the next day's step
                }
            } else if (ed.getFinalStandings().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /**
     * The links with each decided reclassification of season {@code year} turned into the plain moves it made: the
     * clubs it sent down go to the foot of the upper level's table and those it sent up to the top of the lower one's,
     * and the link moves that many each way. A stage not played (a level missing from the world) moves nobody.
     */
    static List<PyramidSeason.Link> resolve(SaveGame game, String pyramid, List<PyramidSeason.Link> links, int year,
            Map<Integer, List<Long>> tables) {
        List<PyramidSeason.Link> out = new ArrayList<>();
        for (PyramidSeason.Link l : links) {
            PyramidSeason.Mechanism m = of(l);
            if (m == null || !l.holdsIn(year) || l.upper() == null || l.lower() == null) {
                out.add(l);
                continue;
            }
            Outcome o = outcome(game, pyramid, l, m, year);
            if (o == null || !tables.containsKey(l.upper()) || !tables.containsKey(l.lower())) {
                out.add(new PyramidSeason.Link(l.from(), l.until(), l.upper(), l.lower(), List.of(), List.of(),
                        l.exit()));
                continue;
            }
            out.add(moves(l, o, tables));
        }
        return out;
    }

    /**
     * A decided stage as the link's plain moves: the clubs it sent down go to the foot of the upper level's table and
     * those it sent up to the top of the lower one's ({@code tables} is changed), and the link moves that many each way.
     */
    static PyramidSeason.Link moves(PyramidSeason.Link l, Outcome o, Map<Integer, List<Long>> tables) {
        List<Long> upper = new ArrayList<>(tables.get(l.upper()));
        upper.removeAll(o.down());
        upper.addAll(o.down());
        tables.put(l.upper(), upper);
        List<Long> lower = new ArrayList<>(o.up());
        for (Long id : tables.get(l.lower())) {
            if (!lower.contains(id)) {
                lower.add(id);
            }
        }
        tables.put(l.lower(), lower);
        return new PyramidSeason.Link(l.from(), l.until(), l.upper(), l.lower(),
                List.of(new PyramidSeason.Mechanism("auto", o.up().size(), null, null)),
                List.of(new PyramidSeason.Mechanism("auto", o.down().size(), null, null)), l.exit());
    }

    /** the decided stage's moves for the link's season, or null when it was not played or is not decided */
    static Outcome outcome(SaveGame game, String pyramid, PyramidSeason.Link link, PyramidSeason.Mechanism m,
            int year) {
        Levels lv = levels(game, pyramid, link, year);
        Competition record = lv != null && m.competition() != null ? SplitYear.competition(game, m.competition())
                : null;
        CompetitionEdition ed = record != null ? editionOf(record, lv.upper(), year) : null;
        return ed == null || ed.getFinalStandings().isEmpty() ? null : outcome(ed, lv, m);
    }

    static Outcome outcome(CompetitionEdition ed, Levels lv, PyramidSeason.Mechanism m) {
        int seats = m.count() != null ? m.count() : 0;
        Set<Long> upperClubs = new LinkedHashSet<>(lv.upperEdition().getParticipantClubsIds());
        for (LeagueStandingRow r : lv.upperEdition().getFinalStandings()) {
            upperClubs.add(r.getClubId());
        }
        List<LeagueStandingRow> rows = new ArrayList<>(ed.getFinalStandings());
        rows.sort(Comparator.comparing(r -> r.getPosition() != null ? r.getPosition() : Integer.MAX_VALUE));
        List<Long> up = new ArrayList<>();
        List<Long> down = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            Long id = rows.get(i).getClubId();
            boolean fromUpper = upperClubs.contains(id);
            if (i < seats && !fromUpper) {
                up.add(id);
            } else if (i >= seats && fromUpper) {
                down.add(id);
            }
        }
        return new Outcome(up, down);
    }

    /**
     * The player's club's place in a decided stage that moved it from {@code fromLevel} to {@code toLevel}, as the
     * why line of its move letter; empty when the club did not move through a stage.
     */
    static String why(SaveGame game, String pyramid, List<PyramidSeason.Link> links, int year, Club own) {
        for (PyramidSeason.Link l : links) {
            PyramidSeason.Mechanism m = of(l);
            if (m == null || !l.holdsIn(year) || m.competition() == null) {
                continue;
            }
            Levels lv = levels(game, pyramid, l, year);
            Competition record = lv != null ? SplitYear.competition(game, m.competition()) : null;
            CompetitionEdition ed = record != null ? editionOf(record, lv.upper(), year) : null;
            if (ed == null || ed.getFinalStandings().isEmpty()) {
                continue;
            }
            for (LeagueStandingRow r : ed.getFinalStandings()) {
                if (own.getId().equals(r.getClubId())) {
                    return MoveWhy.line("move_why_reclass", m.count() != null ? m.count() : 0,
                            r.getPosition() != null ? r.getPosition() : 0, ed.getFinalStandings().size(),
                            record.getName(), lv.upper().getName());
                }
            }
        }
        return "";
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static Set<String> pyramids(SaveGame game) {
        Set<String> out = new LinkedHashSet<>();
        for (League l : Leagues.all(game)) {
            String p = Leagues.pyramidOf(game, l);
            if (p != null) {
                out.add(p);
            }
        }
        return out;
    }

    private static String label(League league, int year) {
        return SeasonCalendar.forSeason(year, league.getCountryDataId()).label();
    }

    /** the stage's edition of season {@code year} (named by the season's label), or null */
    static CompetitionEdition editionOf(Competition record, League upper, int year) {
        String name = record.getName() + " " + label(upper, year);
        for (CompetitionEdition e : record.getEditions() != null ? record.getEditions()
                : List.<CompetitionEdition>of()) {
            if (e != null && name.equals(e.getName())) {
                return e;
            }
        }
        return null;
    }

    /** the edition's matches: its clubs' matches of the stage's competition and season, each once */
    static List<Match> matches(SaveGame game, Competition record, CompetitionEdition ed, int year) {
        Map<Long, Match> out = new LinkedHashMap<>();
        String prefix = PATH + year + "M";
        for (Long id : ed.getParticipantClubsIds()) {
            Club c = game.getClubById(id);
            if (c == null) {
                continue;
            }
            for (List<Match> list : java.util.Arrays.asList(c.getScheduledMatches(), c.getPlayedMatches())) {
                for (Match m : list != null ? list : List.<Match>of()) {
                    if (m != null && m.getId() != null && record.getId().equals(m.getCompetitionId())
                            && m.getBracketPath() != null && m.getBracketPath().startsWith(prefix)) {
                        out.putIfAbsent(m.getId(), m);
                    }
                }
            }
        }
        return new ArrayList<>(out.values());
    }

    private static List<CupGroups.Result> results(List<Match> all) {
        List<CupGroups.Result> out = new ArrayList<>();
        for (Match m : all) {
            if (Boolean.TRUE.equals(m.getIsPlayed()) && m.getHomeGoals() != null && m.getAwayGoals() != null) {
                out.add(new CupGroups.Result(m.getHomeClubId(), m.getAwayClubId(), m.getHomeGoals(), m.getAwayGoals()));
            }
        }
        return out;
    }

    private static String name(SaveGame game, Long id) {
        Club c = id != null ? game.getClubById(id) : null;
        return c != null ? c.getName() : String.valueOf(id);
    }

    private static String names(SaveGame game, List<Long> ids) {
        List<String> out = new ArrayList<>();
        for (Long id : ids) {
            out.add(name(game, id));
        }
        return out.isEmpty() ? "-" : String.join(", ", out);
    }

    /**
     * NAC67-22: the decided stage's letter, to the secretary of any club of the stage's country (and of a club in it
     * or its two levels): who goes up and who goes down, each with its place in the stage's table, why (its first
     * {@code count} play in the upper level), and the player's club's own place when it played.
     */
    private static void closingLetter(SaveGame game, CompetitionEdition ed, Levels lv, PyramidSeason.Mechanism m,
            Outcome o, MessageManager messages, String stageId, int year) {
        Club own = game.getCurrentClub();
        if (messages == null || own == null || !concerns(game, own, ed, lv)) {
            return;
        }
        letter(messages, LanguageModLoader.format("reclass_decided_title", ed.getName(), name(game, ed.getChampionsId())),
                decidedText(game, ed, lv, m, o, own) + verdict(own, stageId, year));
    }

    /** ARG68-12: the board's verdict on the club's survival aim, a line after the letter; "" for a club with none */
    private static String verdict(Club own, String stageId, int year) {
        String line = com.rndmodgames.futtoboru.engine.committee.RouteGoals.stageVerdictLine(own, stageId, year);
        return line.isEmpty() ? "" : "\n\n" + line;
    }

    /** the letter goes to a club in the stage or its levels, or of the upper level's country */
    static boolean concerns(SaveGame game, Club own, CompetitionEdition ed, Levels lv) {
        if (Leagues.lists(lv.upper(), own) || Leagues.lists(lv.lower(), own)
                || ed.getParticipantClubsIds().contains(own.getId())) {
            return true;
        }
        String country = lv.upper().getCountry() != null ? lv.upper().getCountry().getDataId()
                : lv.upper().getCountryDataId();
        return country != null && own.getCountry() != null && country.equals(own.getCountry().getDataId());
    }

    /** NAC67-22: the decided letter's text */
    static String decidedText(SaveGame game, CompetitionEdition ed, Levels lv, PyramidSeason.Mechanism m, Outcome o,
            Club own) {
        int seats = m.count() != null ? m.count() : 0;
        int size = ed.getFinalStandings().size();
        String you;
        Integer place = placeOf(ed, own.getId());
        if (place == null) {
            you = LanguageModLoader.format("reclass_decided_you_out", own.getName());
        } else if (o.up().contains(own.getId())) {
            you = LanguageModLoader.format("reclass_decided_you_up", own.getName(), MoveWhy.ordinal(place), size,
                    lv.upper().getName());
        } else if (o.down().contains(own.getId())) {
            you = LanguageModLoader.format("reclass_decided_you_down", own.getName(), MoveWhy.ordinal(place), size,
                    lv.lower().getName());
        } else {
            you = LanguageModLoader.format("reclass_decided_you_stay", own.getName(), MoveWhy.ordinal(place), size,
                    place <= seats ? lv.upper().getName() : lv.lower().getName());
        }
        return LanguageModLoader.format("reclass_decided_text", ed.getName(), name(game, ed.getChampionsId()), seats,
                lv.upper().getName(), placed(game, ed, o.up()), placed(game, ed, o.down()), lv.lower().getName(), size,
                you);
    }

    private static Integer placeOf(CompetitionEdition ed, Long club) {
        for (LeagueStandingRow r : ed.getFinalStandings()) {
            if (club != null && club.equals(r.getClubId())) {
                return r.getPosition();
            }
        }
        return null;
    }

    /** "Tigre (second), Los Andes (fourth)"; "nobody" for none */
    private static String placed(SaveGame game, CompetitionEdition ed, List<Long> ids) {
        List<String> out = new ArrayList<>();
        for (Long id : ids) {
            Integer p = placeOf(ed, id);
            out.add(p == null ? name(game, id)
                    : LanguageModLoader.format("reclass_decided_placed", name(game, id), MoveWhy.ordinal(p)));
        }
        return out.isEmpty() ? LanguageModLoader.getValue("reclass_decided_nobody") : String.join(", ", out);
    }

    private static void letter(MessageManager messages, String title, String text) {
        Message msg = new Message();
        msg.setCategory(MessageCategory.LEAGUE);
        msg.setMessageType(MSG_STAGE);
        msg.setPriority(MessagePriority.NORMAL);
        msg.setTitle(title);
        msg.setPlainTextMessage(text);
        msg.setIsRead(false);
        msg.setIsDeleted(false);
        messages.deliverMessage(msg);
    }
}
