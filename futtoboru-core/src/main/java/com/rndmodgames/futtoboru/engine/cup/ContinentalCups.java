package com.rndmodgames.futtoboru.engine.cup;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Month;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CompetitionKind;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.temporal.ContinentalCalendar;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;
import com.rndmodgames.futtoboru.system.data.ContinentalSeasonKeys;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * CONT-09 (CONTINENTAL_CUPS 2.2, 3, 4, 5): the European Cup and the Cup Winners' Cup played in a career.
 *
 * <ul>
 * <li><b>Edition at season start</b> ({@link #daily}): from 1 July of the edition's first year until its first tie day,
 * each playable UEFA cup of {@link ContinentalEntry#UEFA} with round windows gets its edition, entrants from the
 * qualification graph ({@link ContinentalEntry#resolve}) read in this save ({@link SaveHistory}): its finished league
 * tables and cup finals, the holders from the save or the competition's history rows. Before a competition's first
 * season (every 1888 career) nothing is read or made.</li>
 * <li><b>The draw</b>: open, no seeding (CONTINENTAL_CUPS 2.2), seeded per round ({@code cont:<id>:<edition>:draw:<n>});
 * the edition starts in the calendar round that leaves just enough rounds for its entrants, byes into the next round.</li>
 * <li><b>Ties</b>: two legs dated in the round's reserved weeks ({@link ContinentalCalendar#roundDays}), then
 * {@link ContinentalCalendar#refixClashes} moves a domestic game off the tie's day. Each leg is a cup match played by
 * the instant result like a domestic tie; {@link CupBracketManager} hands a continental match to {@link #afterMatch},
 * which settles the tie with the competition's own {@code ties} blocks ({@link TieRules#fromBlocks}: aggregate, away
 * goals in the Cup Winners' Cup from 1965-66, a play-off, the coin; placeholder D30) through {@link TieResolver}.</li>
 * <li><b>Foreign entrants</b> not in the world get a squad at a placeholder strength ({@link #FOREIGN_LEVEL}, D30) when
 * drawn against a club of the world, so the instant result can play them (CONTINENTAL_CUPS 5).</li>
 * <li><b>CONT-11, the whole bracket</b>: the field is filled past the graph's entrants from the edition's staged
 * {@code entries}, then one placeholder entrant per country slot ({@link #field}), so 1965-66 starts in round one; a
 * tie between two foreign entrants is settled in the background ({@link ContinentalBackground}).</li>
 * </ul>
 * The player's club and AI clubs pass the same path (D31): nothing here asks which club is the player's.
 */
public final class ContinentalCups {

    /** The prefix of every random stream of a continental edition. */
    public static final String STREAM = "cont:";

    /** Placeholder (D30): a foreign entrant's attribute level (3d6 mean 10.5; champions sit above it). */
    public static final double FOREIGN_LEVEL = 13.0;

    /** Placeholder (D30): each attribute of a foreign entrant's man within this much of the level. */
    public static final double FOREIGN_SPREAD = 1.5;

    /** Placeholder (D30): a foreign entrant's ground. */
    public static final int FOREIGN_CAPACITY = 40000;

    /** Placeholder (D30): an evening kick-off under lights. */
    public static final LocalTime KICK_OFF = LocalTime.of(19, 30);

    /** A foreign entrant's squad by place: two keepers, three backs, four halves, seven forwards. */
    static final Position[] SQUAD = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK, Position.HALF_BACK,
            Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
            Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING, Position.GOALKEEPER,
            Position.FULL_BACK, Position.HALF_BACK, Position.INSIDE_RIGHT, Position.CENTRE_FORWARD };

    private ContinentalCups() {
    }

    // ------------------------------------------------------------------------------------------ the day loop

    /**
     * The day loop's step: makes every edition due today (see the class comment), with the loaded game data.
     *
     * @return the editions made today (empty on most days, always in 1888)
     */
    public static List<CompetitionEdition> daily(SaveGame game, LocalDate date, RandomSource random) {
        if (game == null || date == null || date.getYear() < 1955) {
            return List.of(); // no continental club cup before 1955-56: never touch the database
        }
        if (testData != null) {
            return daily(game, date, random, testData, null);
        }
        DatabaseLoader db = DatabaseLoader.getInstance();
        GameData data = db != null ? db.getGameData() : null;
        return daily(game, date, random, data != null ? data.continental() : null, data);
    }

    /** Test hook: the continental competitions the day loop's calls read instead of the database (null: off). */
    static volatile ContinentalCompetitions testData;

    /** CONT-15: the continental competitions in play (the test hook, else the loaded game data), or null. */
    public static ContinentalCompetitions data() {
        if (testData != null) {
            return testData;
        }
        DatabaseLoader db = DatabaseLoader.getInstance();
        GameData data = db != null ? db.getGameData() : null;
        return data != null ? data.continental() : null;
    }

    /**
     * Makes every edition due on {@code date}.
     *
     * @param data the continental competitions (null: none)
     * @param gameData club records for names and foreign entrants (null: names as printed)
     */
    public static List<CompetitionEdition> daily(SaveGame game, LocalDate date, RandomSource random,
            ContinentalCompetitions data, GameData gameData) {
        List<CompetitionEdition> made = new ArrayList<>();
        if (game == null || date == null || data == null) {
            return made;
        }
        // CONT-16a: each confederation's cups resolve their entry together (UEFA's collision order; CONMEBOL's own)
        Map<String, List<ContinentalCompetitions.Competition>> due = new LinkedHashMap<>();
        Map<String, List<String>> family = new HashMap<>();
        for (List<String> fam : ContinentalEntry.FAMILIES) {
        for (String id : fam) {
            ContinentalCompetitions.Competition c = data.get(id);
            if (!playable(c)) {
                continue;
            }
            int start = startYearOf(date, c.seasonKey());
            if (start < ContinentalSeasonKeys.startYear(c.from())) {
                continue;
            }
            String key = ContinentalSeasonKeys.key(start, c.seasonKey());
            if (edition(game, id, key) != null) {
                continue;
            }
            List<LocalDate> days = ContinentalCalendar.tieDays(c, start);
            LocalDate opens = seasonOpens(c.seasonKey(), start);
            if (date.isBefore(opens) || days.isEmpty() || !date.isBefore(days.get(0))) {
                continue;
            }
            due.computeIfAbsent(fam.get(0) + "@" + key, k -> new ArrayList<>()).add(c);
            family.put(fam.get(0) + "@" + key, fam);
        }
        }
        for (Map.Entry<String, List<ContinentalCompetitions.Competition>> e : due.entrySet()) {
            String key = e.getKey().substring(e.getKey().indexOf('@') + 1);
            List<Qualification.Rule> rules = ContinentalEntry.rules(key, family.get(e.getKey()));
            if (rules.isEmpty()) {
                continue;
            }
            SaveHistory history = new SaveHistory(game, data, gameData);
            Map<String, List<ContinentalEntry.Entry>> entries = ContinentalEntry.resolve(rules, key, data, history,
                    null);
            for (ContinentalCompetitions.Competition c : e.getValue()) {
                List<Long> clubs = new ArrayList<>();
                Map<Long, Qualification.Edge> edges = new HashMap<>();
                for (ContinentalEntry.Entry en : entries.get(c.id()) != null ? entries.get(c.id())
                        : List.<ContinentalEntry.Entry>of()) {
                    Club entrant = history.club(en.club(), date, random);
                    if (entrant != null && !clubs.contains(entrant.getId())) {
                        clubs.add(entrant.getId());
                        edges.put(entrant.getId(), en.edge());
                    }
                }
                // ARG67-10b: the board's route objective to this competition is settled by the entry just made
                com.rndmodgames.futtoboru.engine.committee.RouteGoals.settle(game, c.id(),
                        ContinentalSeasonKeys.startYear(key), edges, date.atStartOfDay());
                field(game, c, key, clubs, history, date, random, gameData);
                made.add(create(game, c, key, clubs, date, random, data, edges));
            }
        }
        // CONT-11: the day's ties between two foreign entrants, settled in the background (no squad, no instant result)
        ContinentalBackground.settle(game, date, random, data);
        return made;
    }

    /**
     * CONT-11: the rest of the field after the qualification graph's entrants: the edition's staged {@code entries}
     * (names as printed, matched like history rows), then one placeholder entrant per country slot of the field block
     * that no staged entrant fills (D30), so the edition starts from its first round. Appended to {@code clubs}.
     */
    static void field(SaveGame game, ContinentalCompetitions.Competition c, String key, List<Long> clubs,
            SaveHistory history, LocalDate date, RandomSource random, GameData gameData) {
        java.util.Set<String> covered = new java.util.HashSet<>();
        ContinentalCompetitions.Edition row = c.edition(key);
        for (ContinentalCompetitions.Entrant en : row != null ? row.entries()
                : List.<ContinentalCompetitions.Entrant>of()) {
            Club entrant = history.club(history.byName(en.club(), en.country()), date, random);
            if (entrant != null && !clubs.contains(entrant.getId())) {
                clubs.add(entrant.getId());
            }
            if (en.country() != null) {
                covered.add(en.country());
            }
        }
        ContinentalCompetitions.Field f = c.field(ContinentalSeasonKeys.startYear(key));
        if (f == null) {
            return;
        }
        for (ContinentalCompetitions.Slot s : f.slots()) {
            if (covered.contains(s.country())) {
                continue;
            }
            String id = slotId(c.id(), s.country());
            Club entrant = history.clubOf(id);
            if (entrant == null) {
                entrant = foreignClub(game, id, f.placeholderName().replace("{0}", countryName(gameData, s.country())),
                        date, random);
                entrant.setPlaceholderEntrant(true); // NAC67-30: no rival news, digest or friendly for it
            }
            if (!clubs.contains(entrant.getId())) {
                clubs.add(entrant.getId());
            }
        }
    }

    /** CONT-11: the data id of competition {@code competition}'s placeholder entrant for {@code country}. */
    public static String slotId(String competition, String country) {
        return competition + "-" + country;
    }

    /** A country's name from the records, else its id in title case. */
    public static String countryName(GameData gameData, String country) {
        DataRecord rec = gameData != null ? gameData.get(GameData.COUNTRY, country) : null;
        if (rec != null && rec.str("name") != null) {
            return rec.str("name");
        }
        StringBuilder out = new StringBuilder();
        for (String w : country.split("-")) {
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(w.isEmpty() ? w : Character.toUpperCase(w.charAt(0)) + w.substring(1));
        }
        return out.toString();
    }

    /** True for a competition the engine plays: kind playable, with round windows. */
    static boolean playable(ContinentalCompetitions.Competition c) {
        return c != null && "playable".equals(c.kind()) && c.calendar() != null && !c.calendar().rounds().isEmpty();
    }

    /** The start year of the edition {@code date} belongs to (a split edition turns on 1 July). */
    static int startYearOf(LocalDate date, ContinentalSeasonKeys.Kind kind) {
        if (kind == ContinentalSeasonKeys.Kind.CALENDAR) {
            return date.getYear();
        }
        return date.getMonth().compareTo(Month.JULY) >= 0 ? date.getYear() : date.getYear() - 1;
    }

    // ------------------------------------------------------------------------------------------ editions

    /** The save's edition {@code key} of continental competition {@code id}, or null. */
    public static CompetitionEdition edition(SaveGame game, String id, String key) {
        Competition comp = competition(game, id);
        if (comp == null || comp.getEditions() == null) {
            return null;
        }
        for (CompetitionEdition e : comp.getEditions()) {
            if (e != null && editionDataId(id, key).equals(e.getDataId())) {
                return e;
            }
        }
        return null;
    }

    /** The save's continental competition with data id {@code id}, or null. */
    public static Competition competition(SaveGame game, String id) {
        if (game == null || game.getAllCups() == null || id == null) {
            return null;
        }
        for (Competition c : game.getAllCups()) {
            if (c != null && c.isContinental() && id.equals(c.getDataId())) {
                return c;
            }
        }
        return null;
    }

    static String editionDataId(String id, String key) {
        return id + "-" + key;
    }

    /**
     * Makes edition {@code key} of {@code c} with {@code clubs} (save ids, entry order) and draws its first round
     * (two clubs or more). The competition joins the save's cups on its first edition.
     */
    public static CompetitionEdition create(SaveGame game, ContinentalCompetitions.Competition c, String key,
            List<Long> clubs, LocalDate today, RandomSource random, ContinentalCompetitions data) {
        return create(game, c, key, clubs, today, random, data, Map.of());
    }

    /**
     * {@link #create(SaveGame, ContinentalCompetitions.Competition, String, List, LocalDate, RandomSource,
     * ContinentalCompetitions)} with the qualification edge of each graph entrant (save id), for the player's entry
     * letter's why line (CONT-15).
     */
    public static CompetitionEdition create(SaveGame game, ContinentalCompetitions.Competition c, String key,
            List<Long> clubs, LocalDate today, RandomSource random, ContinentalCompetitions data,
            Map<Long, Qualification.Edge> edges) {
        c = c.at(key); // ER66-04: the name and organiser of this edition's season
        Competition comp = competition(game, c.id());
        if (comp != null && c.name() != null) {
            comp.setName(c.name());
        }
        if (comp == null) {
            comp = new Competition();
            comp.setId(game.getIdAllocator().nextId());
            comp.setDataId(c.id());
            comp.setName(c.name());
            comp.setCompetitionType(Competition.COMPETITION_CUP);
            comp.setKind(CompetitionKind.CONTINENTAL);
            game.getAllCups().add(comp);
        }
        int start = ContinentalSeasonKeys.startYear(key);
        List<LocalDate> days = ContinentalCalendar.tieDays(c, start);
        CompetitionEdition e = new CompetitionEdition();
        e.setId(game.getIdAllocator().nextId());
        e.setDataId(editionDataId(c.id(), key));
        e.setName(c.name() + " " + key);
        e.setStartDate(seasonOpens(c.seasonKey(), start).atStartOfDay());
        e.setEndDate(days.get(days.size() - 1).atTime(23, 59));
        e.setParticipantClubsIds(new ArrayList<>(clubs));
        e.setParticipantClubs(clubs.size());
        comp.getEditions().add(e);
        Club mine = game.getCurrentClub();
        ContinentalPress.entered(game, c, e, mine != null && edges != null ? edges.get(mine.getId()) : null, today);
        int rounds = c.calendar().rounds().size();
        int needed = clubs.size() < 2 ? 0 : 32 - Integer.numberOfLeadingZeros(clubs.size() - 1); // ceil(log2 n)
        Log.info(Log.ENGINE_CUP, "ContinentalCups", e.getName() + ": " + clubs.size() + " entrants");
        if (needed > 0 && ContinentalGroups.opensWithGroups(c, start)) {
            // CONT-16a: a groups format (the Libertadores): the holders wait for their stage, the rest are drawn in groups
            java.util.Set<Long> holders = new java.util.HashSet<>();
            for (Map.Entry<Long, Qualification.Edge> en : edges != null ? edges.entrySet()
                    : java.util.Set.<Map.Entry<Long, Qualification.Edge>>of()) {
                if (en.getValue() != null && Qualification.HOLDER.equals(en.getValue().source())) {
                    holders.add(en.getKey());
                }
            }
            ContinentalGroups.start(game, comp, e, c, clubs, holders, today, random, data);
            return e;
        }
        if (needed == 0) {
            return e; // one entrant or none: nothing to play
        }
        List<Long> pool = new ArrayList<>(clubs);
        int first = Math.max(1, rounds - needed + 1);
        if (needed > rounds) {
            pool = new ArrayList<>(pool.subList(0, 1 << rounds)); // more than the bracket holds: the first entrants
            Log.warn(Log.ENGINE_CUP, "ContinentalCups", e.getName() + ": " + clubs.size() + " entrants for "
                    + (1 << rounds) + " places, the rest left out");
        }
        draw(game, comp, e, c, first, pool, today, random, data);
        return e;
    }

    /**
     * Draws round {@code round} (1-based in the competition's calendar) of {@code e} over {@code pool}: an open draw
     * seeded per round, byes (the last-round count's surplus) into the next round's pool, each tie dated in the round's
     * reserved weeks (moved a week at a time past {@code today} when a play-off held the round up), domestic games of
     * the tie's day re-fixed.
     *
     * @return the ties' first matches, draw order
     */
    static List<Match> draw(SaveGame game, Competition comp, CompetitionEdition e, ContinentalCompetitions.Competition c,
            int round, List<Long> pool, LocalDate today, RandomSource random, ContinentalCompetitions data) {
        int rounds = c.calendar().rounds().size();
        int start = startYearOf(e.getStartDate().toLocalDate(), c.seasonKey());
        String key = e.getDataId().substring(c.id().length() + 1);
        List<Long> order = new ArrayList<>(pool);
        RandomSource r = random.fork(STREAM + c.id() + ":" + key + ":draw:" + round);
        for (int i = order.size() - 1; i > 0; i--) { // Fisher-Yates on the round's own stream
            int j = r.nextInt(i + 1);
            Long t = order.get(i);
            order.set(i, order.get(j));
            order.set(j, t);
        }
        int slots = 1 << (rounds - round + 1);
        int byes = Math.max(0, slots - order.size());
        e.setDrawnRounds(round);
        e.getDrawPool().clear();
        e.getExemptClubsIds().clear();
        for (int i = 0; i < byes; i++) {
            e.getDrawPool().add(order.get(i));
            e.getExemptClubsIds().add(order.get(i));
        }
        List<LocalDate> legs = legDays(c, start, round, today);
        TieRules rules = tieRules(c, start, TieRules.roundToken(round, rounds));
        List<Match> ties = new ArrayList<>();
        ContinentalCalendar.Reservations reserved = ContinentalCalendar.reservations(game, data);
        int position = 1;
        for (int i = byes; i + 1 < order.size(); i += 2) {
            Long home = order.get(i);
            Long away = order.get(i + 1);
            Club homeClub = game.getClubById(home);
            Club awayClub = game.getClubById(away);
            if (ContinentalBackground.held(game, homeClub) || ContinentalBackground.held(game, awayClub)) {
                // CONT-11: a club of the world in the tie: the instant result plays it, so a foreign entrant needs men
                LocalDate squadDay = e.getStartDate() != null ? e.getStartDate().toLocalDate() : legs.get(0);
                ensureSquad(game, homeClub, squadDay, random);
                ensureSquad(game, awayClub, squadDay, random);
            }
            Match first = match(game, comp, e, round, position, home, away, legs.get(0), "C" + round + "M" + position);
            ties.add(first);
            if (round == rounds && rules.legs() == 1) {
                // CUP65-11: a single-leg final is played on neutral ground, never a finalist's (placeholder, D30)
                String ground = NeutralVenues.thirdCountryGround(game, first, matches(game, e), random);
                if (ground != null) {
                    first.setVenue(ground);
                }
            }
            schedule(game, first);
            ContinentalCalendar.refixClashes(game, first, reserved);
            if (rules.legs() == 2) {
                LocalDate second = legs.size() > 1 ? legs.get(1) : legs.get(0).plusWeeks(2);
                Match leg2 = match(game, comp, e, round, position, away, home, second, first.getBracketPath() + "L2");
                leg2.setParentMatch1Id(first.getId());
                schedule(game, leg2);
                ContinentalCalendar.refixClashes(game, leg2, reserved);
            }
            position++;
        }
        ContinentalPress.drawn(game, c, e, round, ties, new ArrayList<>(e.getExemptClubsIds()), today); // CONT-15
        Log.info(Log.ENGINE_CUP, "ContinentalCups", e.getName() + ": round " + round + " (" + roundName(c, round)
                + ") drawn, " + ties.size() + " ties, " + byes + " byes, " + rules);
        return ties;
    }

    /** The round's leg days; a round whose first day is already past (a late play-off) moves on whole weeks. */
    static List<LocalDate> legDays(ContinentalCompetitions.Competition c, int start, int round, LocalDate today) {
        List<LocalDate> days = new ArrayList<>(
                new ArrayList<>(ContinentalCalendar.roundDays(c, start).values()).get(round - 1));
        while (today != null && !days.get(0).isAfter(today)) {
            for (int i = 0; i < days.size(); i++) {
                days.set(i, days.get(i).plusWeeks(1));
            }
        }
        return days;
    }

    static String roundName(ContinentalCompetitions.Competition c, int round) {
        return c.calendar().rounds().get(round - 1).round();
    }

    /** The tie rules of round token {@code round} of an edition starting in {@code start} (data; legacy when none). */
    public static TieRules tieRules(ContinentalCompetitions.Competition c, int start, String round) {
        TieRules t = c != null ? TieRules.fromBlocks(c.ties(), start, round) : null;
        // ER66-09: the era's decider for the season (a shoot-out from 1970-71), read on the edition's first day
        return t != null ? t.withShootout(PenaltyShootout.inForce(editionOpens(c, start), c.id()))
                : TieRules.LEGACY;
    }

    /** The edition's own first day: the first leg day of its first round (the calendar data, not a fixed date). */
    static LocalDate editionOpens(ContinentalCompetitions.Competition c, int start) {
        for (List<LocalDate> days : ContinentalCalendar.roundDays(c, start).values()) {
            if (!days.isEmpty()) {
                return days.get(0);
            }
        }
        return seasonOpens(ContinentalSeasonKeys.Kind.SPLIT, start);
    }

    static Match match(SaveGame game, Competition comp, CompetitionEdition e, int round, int position,
            Long home, Long away, LocalDate day, String path) {
        Match m = new Match();
        m.setId(game.getIdAllocator().nextId());
        m.setMatchType(Match.CUP_MATCH);
        m.setCompetitionKind(CompetitionKind.CONTINENTAL);
        m.setCompetitionId(comp.getId());
        m.setCompetitionEditionId(e.getId());
        m.setRound(round);
        m.setBracketPosition(position);
        m.setBracketPath(path);
        m.setHomeClubId(home);
        m.setAwayClubId(away);
        m.setMatchDateTime(day.atTime(KICK_OFF));
        m.setProposeDateTime(m.getMatchDateTime());
        m.setIsProposed(false);
        m.setIsAccepted(true);
        m.setIsPlayed(false);
        return m;
    }

    static void schedule(SaveGame game, Match m) {
        for (Long id : new Long[] { m.getHomeClubId(), m.getAwayClubId() }) {
            Club club = game.getClubById(id);
            if (club != null) {
                if (club.getScheduledMatches() == null) {
                    club.setScheduledMatches(new ArrayList<>());
                }
                club.getScheduledMatches().add(m);
            }
        }
        com.rndmodgames.futtoboru.engine.travel.AirTravel.dated(game, m); // CONT-13: the player's travel-choice letter
    }

    // ------------------------------------------------------------------------------------------ ties

    /** True when {@code m} is a tie of a continental competition (the match's kind, else its competition's). */
    public static boolean isContinentalTie(SaveGame game, Match m) {
        return m != null && (m.isContinental() || ContinentalCalendar.competitionOf(game, m.getCompetitionId()) != null);
    }

    /** {@link #afterMatch(SaveGame, Match, RandomSource, ContinentalCompetitions)} with the loaded game data. */
    public static Long afterMatch(SaveGame game, Match match, RandomSource random) {
        if (testData != null) {
            return afterMatch(game, match, random, testData);
        }
        DatabaseLoader db = DatabaseLoader.getInstance();
        GameData data = db != null ? db.getGameData() : null;
        return afterMatch(game, match, random, data != null ? data.continental() : null);
    }

    /**
     * A continental match was played: the tie goes on (the second leg is already fixed; extra time; a play-off a week
     * on) or is decided, its winner into the next round's pool; a full pool draws the next round, a pool of one wins
     * the cup. Lots and coins draw from {@link TieResolver#DECIDER_STREAM}.
     *
     * @return the tie's winner (save id) once decided, else null
     */
    public static Long afterMatch(SaveGame game, Match match, RandomSource random, ContinentalCompetitions data) {
        Competition comp = ContinentalCalendar.competitionOf(game, match != null ? match.getCompetitionId() : null);
        CompetitionEdition e = comp != null ? editionById(comp, match.getCompetitionEditionId()) : null;
        ContinentalCompetitions.Competition c = data != null && comp != null ? data.get(comp.getDataId()) : null;
        if (e == null || c == null || !playable(c) || !Boolean.TRUE.equals(match.getIsPlayed())) {
            Log.warn(Log.ENGINE_CUP, "ContinentalCups", "Continental match " + (match != null ? match.getId() : null)
                    + " has no playable edition: not settled");
            return null;
        }
        int start = startYearOf(e.getStartDate().toLocalDate(), c.seasonKey());
        int rounds = c.calendar().rounds().size();
        if (ContinentalGroups.isGroupMatch(match)) {
            return ContinentalGroups.afterMatch(game, comp, e, c, match, random, data); // CONT-16a
        }
        List<Match> chain = tieChain(game, match);
        Match root = chain.get(0);
        int round = root.getRound() != null ? root.getRound() : rounds;
        TieRules rules = tieRules(c, start, TieRules.roundToken(round, rounds));
        while (true) {
            ContinentalGroups.Stage stage = ContinentalGroups.stage(c, start, round);
            List<TieResolver.Played> legs = played(chain);
            if (stage != null && !stage.groups() && stage.byPoints() && rules.legs() == 2) {
                legs = ContinentalGroups.pointsView(legs); // CONT-16a: a final on points, not goals
            }
            TieResolver.Decision d = TieResolver.resolve(rules, legs, null, start, random);
            Log.info(Log.ENGINE_CUP, "ContinentalCups", "Tie " + root.getBracketPath() + " of " + e.getName() + " ("
                    + rules + "): " + d);
            Match last = chain.get(chain.size() - 1);
            switch (d.kind) {
            case NEXT_LEG:
                if (followUp(game, e, last, "L2") == null) {
                    Match leg2 = followMatch(game, comp, e, last, true, "L2", c);
                    ContinentalCalendar.refixClashes(game, leg2, ContinentalCalendar.reservations(game, data));
                }
                return null;
            case EXTRA_TIME:
                extraTime(game, last, random);
                continue;
            case SHOOTOUT:
                PenaltyShootout.record(last, PenaltyShootout.playAfter(game, last, random)); // ER66-09
                continue;
            case REPLAY:
                if (followUp(game, e, last, "R") == null) {
                    Match replay = followMatch(game, comp, e, last, d.venue == TieRules.Venue.SWAP, "R", c);
                    ContinentalCalendar.refixClashes(game, replay, ContinentalCalendar.reservations(game, data));
                }
                return null;
            default:
                boolean aWins = d.kind == TieResolver.Kind.SHARED || d.aWins;
                Long winner = aWins ? root.getHomeClubId() : root.getAwayClubId();
                Long loser = aWins ? root.getAwayClubId() : root.getHomeClubId();
                advance(game, comp, e, c, round, winner, loser, match.getMatchDateTime() != null
                        ? match.getMatchDateTime().toLocalDate() : game.getGameDate().toLocalDate(), random, data);
                return winner;
            }
        }
    }

    /** The winner joins the next round's pool; the round complete, the next is drawn, or the cup is won. */
    private static void advance(SaveGame game, Competition comp, CompetitionEdition e,
            ContinentalCompetitions.Competition c, int round, Long winner, Long loser, LocalDate today,
            RandomSource random, ContinentalCompetitions data) {
        if (e.getDrawnRounds() == null || e.getDrawnRounds() != round || e.getDrawPool().contains(winner)) {
            return; // an older round's tie settled again, or the winner is already through
        }
        e.getDrawPool().add(winner);
        int ties = 0;
        for (Match m : matches(game, e)) {
            if (m.getRound() != null && m.getRound() == round && !CupBracketManager.isFollowUp(m)) {
                ties++;
            }
        }
        if (e.getDrawPool().size() < ties + e.getExemptClubsIds().size()) {
            return;
        }
        if (e.getDrawPool().size() == 1) {
            e.setChampionsId(winner);
            e.setRunnersUpId(loser);
            Club w = game.getClubById(winner);
            Log.info(Log.ENGINE_CUP, "ContinentalCups", e.getName() + " won by " + (w != null ? w.getName() : winner));
            return;
        }
        int rounds = c.calendar().rounds().size();
        if (round >= rounds) {
            Log.error(Log.ENGINE_CUP, "ContinentalCups", e.getName() + ": the last round left " + e.getDrawPool().size()
                    + " clubs");
            return;
        }
        draw(game, comp, e, c, round + 1, new ArrayList<>(e.getDrawPool()), today, random, data);
    }

    /** CAL-ET: thirty more minutes at the match's own rate, as {@link CupBracketManager#playExtraTime}. */
    static void extraTime(SaveGame game, Match m, RandomSource random) {
        CupBracketManager.playExtraTime(game, m, random);
    }

    /**
     * The next match of a tie after {@code last}: home and away swapped when {@code swap}, on the competition's tie
     * weekday at least a week on, when both clubs are free. A play-off on a neutral ground is played at the first-named
     * club's ground until neutral grounds abroad exist (placeholder, CONTINENTAL_CUPS 2.2).
     */
    private static Match followMatch(SaveGame game, Competition comp, CompetitionEdition e, Match last, boolean swap,
            String suffix, ContinentalCompetitions.Competition c) {
        Long home = swap ? last.getAwayClubId() : last.getHomeClubId();
        Long away = swap ? last.getHomeClubId() : last.getAwayClubId();
        LocalDate from = last.getMatchDateTime() != null ? last.getMatchDateTime().toLocalDate()
                : game.getGameDate().toLocalDate();
        if (game.getGameDate() != null && game.getGameDate().toLocalDate().isAfter(from)) {
            from = game.getGameDate().toLocalDate();
        }
        DayOfWeek weekday = c.calendar().weekday();
        LocalDate day = from.plusDays(7).with(TemporalAdjusters.nextOrSame(weekday));
        while (!SeasonCalendar.isFree(game, home, day) || !SeasonCalendar.isFree(game, away, day)) {
            day = day.plusWeeks(1);
        }
        Match m = match(game, comp, e, last.getRound(), last.getBracketPosition() != null ? last.getBracketPosition() : 1,
                home, away, day, last.getBracketPath() + suffix);
        m.setParentMatch1Id(last.getId());
        schedule(game, m);
        Log.info(Log.ENGINE_CUP, "ContinentalCups", m.getBracketPath() + " of " + e.getName() + " on " + day);
        return m;
    }

    /** The match of edition {@code e} that follows {@code last} with {@code suffix}, or null. */
    private static Match followUp(SaveGame game, CompetitionEdition e, Match last, String suffix) {
        String path = last.getBracketPath() + suffix;
        for (Match m : matches(game, e)) {
            if (path.equals(m.getBracketPath()) && last.getId().equals(m.getParentMatch1Id())) {
                return m;
            }
        }
        return null;
    }

    /** The matches of the tie {@code last} belongs to, first match first. */
    static List<Match> tieChain(SaveGame game, Match last) {
        Map<Long, Match> byId = new HashMap<>();
        for (Match m : allMatches(game)) {
            byId.put(m.getId(), m);
        }
        java.util.LinkedList<Match> chain = new java.util.LinkedList<>();
        Match m = last;
        while (m != null) {
            chain.addFirst(m);
            if (!CupBracketManager.isFollowUp(m) || m.getParentMatch1Id() == null) {
                break;
            }
            m = byId.get(m.getParentMatch1Id());
        }
        return new ArrayList<>(chain);
    }

    /** POL-11: the rules, the season and the chain of the tie {@code match} belongs to, or null when it has none. */
    static TieState.Setting tieSetting(SaveGame game, Match match) {
        if (game == null || match == null) {
            return null;
        }
        Competition comp = ContinentalCalendar.competitionOf(game, match.getCompetitionId());
        CompetitionEdition e = comp != null ? editionById(comp, match.getCompetitionEditionId()) : null;
        ContinentalCompetitions data = data();
        ContinentalCompetitions.Competition c = data != null && comp != null ? data.get(comp.getDataId()) : null;
        if (e == null || c == null || !playable(c) || e.getStartDate() == null) {
            return null;
        }
        int start = startYearOf(e.getStartDate().toLocalDate(), c.seasonKey());
        int rounds = c.calendar().rounds().size();
        List<Match> chain = tieChain(game, match);
        Match root = chain.get(0);
        int round = root.getRound() != null ? root.getRound() : rounds;
        return new TieState.Setting(tieRules(c, start, TieRules.roundToken(round, rounds)), start, chain);
    }

    /** The tie's matches from side A's (the first match's home side's) point of view. */
    static List<TieResolver.Played> played(List<Match> chain) {
        Long a = chain.get(0).getHomeClubId();
        List<TieResolver.Played> out = new ArrayList<>();
        for (Match m : chain) {
            out.add(TieResolver.Played.of(m, a)); // ER66-09: its shoot-out too
        }
        return out;
    }

    private static CompetitionEdition editionById(Competition comp, Long id) {
        for (CompetitionEdition e : comp.getEditions()) {
            if (e != null && id != null && id.equals(e.getId())) {
                return e;
            }
        }
        return null;
    }

    /** Every match of edition {@code e} in the clubs' lists, by id, ordered by id. */
    public static List<Match> matches(SaveGame game, CompetitionEdition e) {
        List<Match> out = new ArrayList<>();
        for (Match m : allMatches(game)) {
            if (e.getId().equals(m.getCompetitionEditionId())) {
                out.add(m);
            }
        }
        return out;
    }

    private static List<Match> allMatches(SaveGame game) {
        Map<Long, Match> byId = new LinkedHashMap<>();
        for (Club club : game.getAllClubs() != null ? game.getAllClubs() : List.<Club>of()) {
            if (club == null) {
                continue;
            }
            for (List<Match> list : java.util.Arrays.asList(club.getScheduledMatches(), club.getPlayedMatches())) {
                for (Match m : list != null ? list : List.<Match>of()) {
                    if (m != null && m.getId() != null) {
                        byId.putIfAbsent(m.getId(), m);
                    }
                }
            }
        }
        List<Match> out = new ArrayList<>(byId.values());
        out.sort(Comparator.comparing(Match::getId));
        return out;
    }

    // ------------------------------------------------------------------------------------------ foreign clubs

    /**
     * CONTINENTAL_CUPS 5: a foreign entrant the world does not hold yet, made once at entry: its name from the club
     * records (else as printed) and a ground. CONT-11: no squad at entry; its ties with another foreign entrant are
     * settled in the background ({@link ContinentalBackground}); it gets one ({@link #ensureSquad}) when drawn against
     * a club of the world, whose tie the instant result plays.
     */
    public static Club foreignClub(SaveGame game, String dataId, String name, LocalDate today, RandomSource random) {
        Club club = new Club(name != null ? name : dataId);
        club.setId(game.getIdAllocator().nextId());
        club.setDataId(dataId);
        Stadium ground = new Stadium();
        ground.setName(club.getName());
        ground.setCapacity(FOREIGN_CAPACITY);
        club.setStadium(ground);
        // PLAY65-01 (D31): the world keeps no books for a foreign club; it starts at nothing, so a gate share or a
        // travel bill lands on a number, never on null
        club.setClubBalance(java.math.BigDecimal.ZERO);
        game.addClub(club);
        Log.info(Log.ENGINE_CUP, "ContinentalCups", club.getName() + " (" + dataId + ") joins for a continental cup");
        return club;
    }

    /**
     * A foreign entrant's squad, made once when it first meets a club of the world: {@link #SQUAD} at
     * {@link #FOREIGN_LEVEL} (placeholder, D30; the D65 generated fill until WORLD_1965 squads land), seeded per club
     * ({@code cont:squad:<data id>}). A club with men already is left alone.
     */
    public static void ensureSquad(SaveGame game, Club club, LocalDate today, RandomSource random) {
        ensureSquad(game, club, today, random, club == null ? List.of() : starsOf(club, today));
    }

    /**
     * REV65-08: the books of a club the world holds no ledger for are at the game's money scale. Its men are engaged at
     * the mean weekly wage of the clubs the world does hold (their own contracts, in pounds, so the season's scale
     * comes from the data and not from a year; placeholder, D30), and its opening balance is a year of that bill.
     * Nothing is paid when the world holds no contracted club yet (the club keeps what it had).
     */
    static void paySquad(SaveGame game, Club club, LocalDate today) {
        java.math.BigDecimal wage = referenceWage(game, today);
        if (wage.signum() <= 0 || club.getPlayers().isEmpty()) {
            return;
        }
        for (Player player : club.getPlayers()) {
            com.rndmodgames.futtoboru.data.PlayerContract c = new com.rndmodgames.futtoboru.data.PlayerContract();
            c.setId(game.getIdAllocator().nextId());
            c.setPlayerId(player.getId());
            c.setClubId(club.getId());
            c.setStartDate(today.atStartOfDay());
            c.setWeeklyWage(wage);
            c.setSummerWage(wage);
            club.addPlayerContract(c);
        }
        club.setClubBalance(wage.multiply(java.math.BigDecimal.valueOf(club.getPlayers().size()))
                .multiply(java.math.BigDecimal.valueOf(52)));
    }

    /** @return the mean weekly wage in pounds of the contracts of the clubs the world holds; zero when it holds none */
    static java.math.BigDecimal referenceWage(SaveGame game, LocalDate today) {
        java.math.BigDecimal sum = java.math.BigDecimal.ZERO;
        int n = 0;
        for (Club c : game.getAllClubs()) {
            if (c == null || c.getPlayerContracts().isEmpty() || !ContinentalBackground.held(game, c)) {
                continue;
            }
            for (com.rndmodgames.futtoboru.data.PlayerContract pc : c.getPlayerContracts()) {
                java.math.BigDecimal pay = com.rndmodgames.futtoboru.engine.contracts.ContractTerms.weeklyPay(c, pc,
                        today);
                if (pay.signum() > 0) {
                    sum = sum.add(com.rndmodgames.futtoboru.engine.finances.BookMoney.toPounds(c, pay, today));
                    n++;
                }
            }
        }
        return n == 0 ? java.math.BigDecimal.ZERO
                : sum.divide(java.math.BigDecimal.valueOf(n), 2, java.math.RoundingMode.HALF_UP);
    }

    /** {@link #ensureSquad(SaveGame, Club, LocalDate, RandomSource)} with given named stars (GP-12). */
    public static void ensureSquad(SaveGame game, Club club, LocalDate today, RandomSource random,
            List<ContinentalCompetitions.Star> stars) {
        if (club == null || (club.getPlayers() != null && !club.getPlayers().isEmpty())) {
            return;
        }
        String dataId = club.getDataId() != null ? club.getDataId() : "#" + club.getId();
        RandomSource r = random.fork(STREAM + "squad:" + dataId);
        for (int i = 0; i < SQUAD.length; i++) {
            Person person = new Person();
            person.setId(game.getIdAllocator().nextId());
            person.setName("No. " + (i + 1));
            person.setLastname(club.getName());
            person.setBirthDate(today.minusYears(19 + r.nextInt(14)).minusDays(r.nextInt(365)).atStartOfDay());
            person.setCurrentClubId(club.getId());
            Player player = new Player();
            player.setId(game.getIdAllocator().nextId());
            player.setPerson(person);
            player.setPosition(SQUAD[i]);
            for (BiConsumer<Player, Float> attribute : ATTRIBUTES) {
                double v = FOREIGN_LEVEL + (r.nextDouble() * 2 - 1) * FOREIGN_SPREAD;
                attribute.accept(player, (float) Math.round(v));
            }
            club.getPlayers().add(player);
        }
        paySquad(game, club, today);
        int named = namedStars(club, stars, r);
        Log.info(Log.ENGINE_CUP, "ContinentalCups", club.getName() + " (" + dataId + ") meets a club of the world: "
                + (SQUAD.length - named) + " generated men at level " + FOREIGN_LEVEL + " (placeholder) and " + named
                + " named stars");
    }

    /** GP-12: how far above the generated level a sourced star stands (placeholder, D30). */
    public static final double STAR_BONUS = 3.0;

    /** GP-12: the season key of a day ("1965-66" for any day from July 1965 to June 1966). */
    static String seasonKeyOf(LocalDate day) {
        int y = day.getMonthValue() >= 7 ? day.getYear() : day.getYear() - 1; // SEASON-WINDOW-OK: the continental data keys July-June in every career
        return y + "-" + String.format("%02d", (y + 1) % 100);
    }

    /** GP-12: the club's named stars from the continental data, by data id then by the slug of its name. */
    static List<ContinentalCompetitions.Star> starsOf(Club club, LocalDate today) {
        com.rndmodgames.futtoboru.system.DatabaseLoader db = com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance();
        if (db == null || db.getGameData() == null || club == null) {
            return List.of();
        }
        return starsOf(db.getGameData().continental(), club, today);
    }

    /** {@link #starsOf(Club, LocalDate)} over given data. */
    public static List<ContinentalCompetitions.Star> starsOf(ContinentalCompetitions data, Club club, LocalDate today) {
        String key = seasonKeyOf(today);
        List<ContinentalCompetitions.Star> out = club.getDataId() == null ? List.of() : data.stars(club.getDataId(), key);
        if (out.isEmpty() && club.getName() != null) {
            out = data.stars(club.getName().trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-")
                    .replaceAll("^-|-$", ""), key);
        }
        return out;
    }

    /**
     * GP-12: puts the sourced stars of a foreign entrant into its generated squad, each in the place of a generated man
     * of his position (a place beyond the squad's is added); the men left are the generated ones ({@code No. n}).
     *
     * @return how many named men the squad holds
     */
    private static int namedStars(Club club, List<ContinentalCompetitions.Star> stars, RandomSource r) {
        int n = 0;
        for (ContinentalCompetitions.Star s : stars) {
            Position pos;
            try {
                pos = Position.valueOf(s.position());
            } catch (IllegalArgumentException e) {
                continue;
            }
            Player target = null;
            for (Player p : club.getPlayers()) {
                if (p.getPosition() == pos && p.getPerson() != null && p.getPerson().getName() != null
                        && p.getPerson().getName().startsWith("No. ")) {
                    target = p;
                    break;
                }
            }
            if (target == null) {
                continue;
            }
            target.getPerson().setName(s.name());
            target.getPerson().setLastname(s.lastname());
            target.getPerson().setBirthDate(s.born().atStartOfDay());
            for (BiConsumer<Player, Float> attribute : ATTRIBUTES) {
                double v = FOREIGN_LEVEL + STAR_BONUS + (r.nextDouble() * 2 - 1) * FOREIGN_SPREAD;
                attribute.accept(target, (float) Math.round(v));
            }
            n++;
        }
        return n;
    }

    /** Every attribute a foreign entrant's man gets at the level. */
    private static final List<BiConsumer<Player, Float>> ATTRIBUTES = List.of(Player::setAcceleration,
            Player::setDexterity, Player::setEndurance, Player::setJumping, Player::setStamina, Player::setStrength,
            Player::setSpeed, Player::setConcentration, Player::setCourage, Player::setDetermination,
            Player::setLeadership, Player::setPerception, Player::setPositioning, Player::setTeamwork,
            Player::setPassing, Player::setKicking, Player::setLongShots, Player::setTrickShots, Player::setHeading,
            Player::setOneTwos, Player::setFreeKicks, Player::setCornerKicks, Player::setPenaltyKicks,
            Player::setThrowIns, Player::setMarking, Player::setTackling, Player::setShotStopping,
            Player::setAreaControl, Player::setPunching, Player::setHandToHand, Player::setRushingOut,
            Player::setAreaPositioning, Player::setDribbling, Player::setFootballIq);

    // ------------------------------------------------------------------------------------------ the save's history

    /**
     * What the qualification graph reads in this save: a league's final table and a cup's finalists of the feeding
     * season (its edition starting that season), a continental edition's finalists from the save, else from the
     * competition's history rows (names as printed, matched to clubs by name). Clubs are named by data id ({@code #id}
     * for a club without one).
     */
    public static final class SaveHistory implements ContinentalEntry.History {
        private final SaveGame game;
        private final ContinentalCompetitions data;
        private final GameData gameData;
        /** A data id read from a history row, to its printed name (a foreign entrant's name). */
        private final Map<String, String> printed = new HashMap<>();

        public SaveHistory(SaveGame game, ContinentalCompetitions data, GameData gameData) {
            this.game = game;
            this.data = data != null ? data : ContinentalCompetitions.EMPTY;
            this.gameData = gameData;
        }

        @Override
        public List<String> table(String competition, String seasonKey) {
            League league = Leagues.byDataId(game, competition);
            List<String> out = new ArrayList<>();
            if (league == null) {
                return splitTournamentTable(competition, seasonKey);
            }
            if (league.getEditions() == null) {
                return beforeStart(competition, seasonKey, false);
            }
            for (int i = league.getEditions().size() - 1; i >= 0; i--) {
                CompetitionEdition e = league.getEditions().get(i);
                if (e != null && !e.getFinalStandings().isEmpty() && inSeason(e, seasonKey, league.getCountryDataId())) {
                    List<LeagueStandingRow> rows = new ArrayList<>(e.getFinalStandings());
                    rows.sort(Comparator.comparing(r -> r.getPosition() == null ? Integer.MAX_VALUE : r.getPosition()));
                    for (LeagueStandingRow r : rows) {
                        if (r.getClubId() != null) {
                            out.add(name(r.getClubId()));
                        }
                    }
                    return out;
                }
            }
            return beforeStart(competition, seasonKey, false);
        }

        /**
         * FIX-SCO65-A (SCO65-03): a season the save never played because it is before the start (1964-65 for a
         * 1965-66 career): its sourced table or finalists (history before the start season, D17), so the champions
         * and cup winners of the feeding season enter. Empty for any season the save itself plays.
         */
        private List<String> beforeStart(String competition, String seasonKey, boolean cup) {
            if (gameData == null || game.getGameStartDate() == null || competition == null) {
                return new ArrayList<>();
            }
            int year = ContinentalSeasonKeys.startYear(seasonKey);
            // NAC67-03: the start's season on the competition's own country calendar (a calendar-year league's 1 Jan 1967
            // start is season 1967, not the split reckoning's 1966)
            League own = Leagues.byDataId(game, competition);
            String country = own != null ? own.getCountryDataId() : null;
            if (year >= SeasonCalendar.startYearOf(game.getGameStartDate().toLocalDate(), country)) {
                return new ArrayList<>();
            }
            return new ArrayList<>(cup ? com.rndmodgames.futtoboru.history.SeasonHonours.finalists(gameData, competition, year)
                    : com.rndmodgames.futtoboru.history.SeasonHonours.table(gameData, competition, year));
        }

        @Override
        public List<String> finalists(String competition, String seasonKey) {
            List<String> out = new ArrayList<>();
            Competition cup = cup(competition);
            if (cup != null && cup.getEditions() != null) {
                for (CompetitionEdition e : cup.getEditions()) {
                    boolean match = cup.isContinental() ? editionDataId(competition, seasonKey).equals(e.getDataId())
                            : inSeason(e, seasonKey);
                    if (e != null && match && e.getChampionsId() != null) {
                        out.add(name(e.getChampionsId()));
                        if (e.getRunnersUpId() != null) {
                            out.add(name(e.getRunnersUpId()));
                        }
                        return out;
                    }
                }
            }
            ContinentalCompetitions.Competition c = data.get(competition);
            ContinentalCompetitions.Edition row = c != null ? c.edition(seasonKey) : null;
            if (row != null && row.fin() != null) {
                out.add(byName(row.fin().winner(), countryOf(c, row.fin().winner())));
                out.add(byName(row.fin().runnerUp(), countryOf(c, row.fin().runnerUp())));
            }
            return out.isEmpty() && c == null ? beforeStart(competition, seasonKey, true) : out;
        }

        /**
         * CONT-16a: a league of a country whose season is the calendar year (Argentina, the Nordics) keys its seasons
         * {@code 1965}; every other competition is split.
         */
        @Override
        public ContinentalSeasonKeys.Kind kind(String competition) {
            League league = Leagues.byDataId(game, competition);
            if (league == null) {
                // ARGD-09: a split year's second tournament is a competition record, not a league: its country's calendar
                Competition record = record(competition);
                DatabaseLoader db = DatabaseLoader.getInstance();
                com.rndmodgames.futtoboru.data.Country country = record != null && record.getCountryId() != null
                        && db != null ? db.getCountryById(record.getCountryId()) : null;
                return country != null && calendarYear(country.getDataId()) ? ContinentalSeasonKeys.Kind.CALENDAR
                        : ContinentalSeasonKeys.Kind.SPLIT;
            }
            return calendarYear(league.getCountryDataId()) ? ContinentalSeasonKeys.Kind.CALENDAR
                    : ContinentalSeasonKeys.Kind.SPLIT;
        }

        /** ARGD-09: a competition record of the save that is not a league object (a split year's second tournament) */
        private Competition record(String dataId) {
            for (Competition c : game.getAllLeagues() != null ? game.getAllLeagues() : List.<Competition>of()) {
                if (c != null && dataId != null && dataId.equals(c.getDataId())) {
                    return c;
                }
            }
            return null;
        }

        /** ARGD-09: that record's edition starting in the key's year: its champion, then its runner-up (empty: none) */
        private List<String> splitTournamentTable(String competition, String seasonKey) {
            List<String> out = new ArrayList<>();
            Competition record = record(competition);
            for (CompetitionEdition e : record != null && record.getEditions() != null ? record.getEditions()
                    : List.<CompetitionEdition>of()) {
                if (e != null && e.getStartDate() != null && e.getChampionsId() != null
                        && e.getStartDate().getYear() == ContinentalSeasonKeys.startYear(seasonKey)) {
                    out.add(name(e.getChampionsId()));
                    if (e.getRunnersUpId() != null) {
                        out.add(name(e.getRunnersUpId()));
                    }
                    return out;
                }
            }
            return out;
        }

        /** True when the country's own calendar puts mid-February in the season of that year. */
        static boolean calendarYear(String country) {
            return country != null && com.rndmodgames.futtoboru.engine.temporal.CalendarRules.hasOwn(country)
                    && SeasonCalendar.startYearOf(LocalDate.of(1965, 2, 15), country) == 1965;
        }

        @Override
        public String town(String club) {
            Club c = clubOf(club);
            return c != null && c.getPlace() != null ? c.getPlace().getDataId() : null;
        }

        /** The edition belongs to the season starting in the key's start year (England's reckoning, 1 April). */
        private static boolean inSeason(CompetitionEdition e, String seasonKey) {
            return inSeason(e, seasonKey, null);
        }

        /** CONT-16a: as {@link #inSeason(CompetitionEdition, String)} on the league country's own calendar. */
        private static boolean inSeason(CompetitionEdition e, String seasonKey, String country) {
            LocalDateTime when = e.getStartDate() != null ? e.getStartDate() : e.getEndDate();
            return when != null && SeasonCalendar.startYearOf(when.toLocalDate(), country)
                    == ContinentalSeasonKeys.startYear(seasonKey);
        }

        private Competition cup(String dataId) {
            for (Competition c : game.getAllCups() != null ? game.getAllCups() : List.<Competition>of()) {
                if (c != null && dataId != null && dataId.equals(c.getDataId())) {
                    return c;
                }
            }
            return null;
        }

        private String name(Long id) {
            Club c = game.getClubById(id);
            return c != null && c.getDataId() != null ? c.getDataId() : "#" + id;
        }

        /**
         * FIX-NAC67-C: the country a printed finalist belongs to, read from the competition's own entrant rows (the
         * same printed name, any edition); null when no row names it (then the name alone decides, as before).
         */
        private static String countryOf(ContinentalCompetitions.Competition c, String printedName) {
            if (c == null || printedName == null || c.editions() == null) {
                return null;
            }
            for (ContinentalCompetitions.Edition e : c.editions()) {
                for (ContinentalCompetitions.Entrant en : e.entries() != null ? e.entries()
                        : List.<ContinentalCompetitions.Entrant>of()) {
                    if (en.country() != null && en.club() != null && en.club().trim().equalsIgnoreCase(printedName.trim())) {
                        return en.country();
                    }
                }
            }
            return null;
        }

        /** A printed club name to a data id: a club in the save, a club record, else a slug. */
        String byName(String printedName) {
            return byName(printedName, null);
        }

        /**
         * As {@link #byName(String)}; with a country, only a club of that country matches (never a same-named club
         * of another country: Uruguay's Penarol is not San Juan's), else the slug of a foreign entrant.
         */
        String byName(String printedName, String country) {
            String n = printedName.trim();
            for (Club c : game.getAllClubs() != null ? game.getAllClubs() : List.<Club>of()) {
                if (c != null && c.getDataId() != null && (n.equalsIgnoreCase(c.getName())
                        || n.equalsIgnoreCase(c.getFullName()))
                        && (country == null || c.getCountry() == null || c.getCountry().getDataId() == null
                                || country.equals(c.getCountry().getDataId()))) {
                    return c.getDataId();
                }
            }
            String id = null;
            if (gameData != null) {
                for (DataRecord r : gameData.all(GameData.CLUB)) {
                    if ((n.equalsIgnoreCase(r.str("name", "")) || n.equalsIgnoreCase(r.str("fullName", "")))
                            && (country == null || r.str("country") == null || country.equals(r.str("country")))) {
                        id = r.id();
                        break;
                    }
                }
            }
            if (id == null) {
                id = n.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
            }
            printed.putIfAbsent(id, n);
            return id;
        }

        Club clubOf(String dataId) {
            if (dataId == null) {
                return null;
            }
            if (dataId.startsWith("#")) {
                try {
                    return game.getClubById(Long.parseLong(dataId.substring(1)));
                } catch (NumberFormatException ex) {
                    return null;
                }
            }
            for (Club c : game.getAllClubs() != null ? game.getAllClubs() : List.<Club>of()) {
                if (c != null && dataId.equals(c.getDataId())) {
                    return c;
                }
            }
            return null;
        }

        /** The save's club of an entrant, made as a foreign entrant when the world does not hold it. */
        Club club(String dataId, LocalDate today, RandomSource random) {
            Club c = clubOf(dataId);
            if (c != null || dataId == null || dataId.startsWith("#")) {
                return c;
            }
            String name = printed.get(dataId);
            DataRecord rec = gameData != null ? gameData.get(GameData.CLUB, dataId) : null;
            if (rec != null && rec.str("name") != null) {
                name = rec.str("name");
            }
            return foreignClub(game, dataId, name, today, random);
        }
    }

    /**
     * The first day of a continental competition's season {@code start}: 1 January for a calendar-year key, else
     * 1 July (the governing body's own season, the same in every member country; not the career's window)
     */
    static LocalDate seasonOpens(ContinentalSeasonKeys.Kind key, int start) {
        if (key == ContinentalSeasonKeys.Kind.CALENDAR) {
            return LocalDate.of(start, 1, 1); // SEASON-WINDOW-OK: the competition's calendar-year key
        }
        return LocalDate.of(start, Month.JULY, 1); // SEASON-WINDOW-OK: the competition's own split-year key
    }
}
