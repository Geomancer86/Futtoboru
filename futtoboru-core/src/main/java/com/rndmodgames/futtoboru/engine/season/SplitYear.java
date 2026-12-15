package com.rndmodgames.futtoboru.engine.season;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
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
import com.rndmodgames.futtoboru.engine.cup.PenaltyShootout;
import com.rndmodgames.futtoboru.engine.cup.Qualification;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagueManifest;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.engine.era.FormatProposal;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker;
import com.rndmodgames.futtoboru.engine.career.Honours;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ER66-06b (ERA_RULES_1966_1972 5, Q-ER66-7: two competition ids a year): the playable Argentine career's split year.
 * From 1967 the Primera's year is two tournaments, each with its own table and champion, the player's club and the AI
 * clubs alike (D31), every match played by the instant result (D17: no real 1967+ result is read):
 * <ol>
 * <li><b>Metropolitano</b> ({@code argentine-metropolitano}): the Primera's clubs in two zones (seeded snake from the
 * year before's final table: placeholder, the 1967 zone lists are of the real 22 clubs, D30), home and away in the zone
 * on Sundays from the first Sunday on or after the year's printed opening (ER66-06c: 3 March 1967, 1 March 1968, 21
 * February 1969, 20 March 1970, 5 March 1971, 25 February 1972), plus one interzonal match a round between the two
 * clubs their zones rest (RSSSF arg67, counted in both zone tables; pairs by the schedule, the real derbies are not
 * modelled: placeholder); the top two of each zone to semi-finals (first v the other
 * zone's second, at the first's ground, the Wednesday after) and a one-match final on a neutral ground the Sunday
 * after (6 August 1967 at El Gasometro, San Lorenzo's ground: sourced for 1967, later years reuse it). A drawn semi or
 * final goes to the club placed higher in the Metropolitano table (the tie rule is not printed: placeholder). The
 * Primera league's edition of the year holds it: its zones ({@link CompetitionEdition#getSections()}), its final table
 * (finalists first, then the zone tables merged) for the pyramid's moves, and its champion.</li>
 * <li><b>Nacional</b> ({@code argentine-nacional}): its clubs come from the year's {@code qualification.json} row
 * (ARG67-01b, {@link #nacionalRule}): the first six of each zone (12, the sourced count) and the interior's clubs the
 * year's page prints (ER66-06c; 1969: 13 + 5), the next best of the Metropolitano for one missing from the world; one round, all against all, on Sundays from the year's printed opening
 * (8 September 1967 ... 13 October 1972; Sunday and Wednesday when Sundays would run past 22 December). The 1970-72
 * formats (Metropolitano one table; Nacional zones of 10-14 and knock-out) are not modelled (placeholder, D30). Its edition sits in the {@code argentine-nacional} competition
 * record, so the history lists it with its table and champion.</li>
 * </ol>
 * Zone, final and Nacional matches are league matches (the club rows of the Primera table count them; they go back to
 * zero after the final and after the Nacional), tagged by bracket path ({@code MZ}, {@code MSF}, {@code MF},
 * {@code NAC}; interzonal {@code MZI}). Promotion and relegation: the pyramid's links read the Primera edition's final
 * table (ER66-06c: the printed counts per year, 1967-72; the Reclasificatorio is not played).
 */
public final class SplitYear {

    /** DC-06w (D80): the first tournament's competition id of {@code year}'s split (the Metropolitano), or null */
    public static String metroId(String league, int year) {
        ForeignLeagues.Split s = ForeignLeagues.split(league, year);
        return s != null ? s.first() : null;
    }

    /** DC-06w (D80): the second tournament's competition id of {@code year}'s split (the Nacional), or null */
    public static String nacionalId(String league, int year) {
        ForeignLeagues.Split s = ForeignLeagues.split(league, year);
        return s != null ? s.second() : null;
    }

    /**
     * ARG67-01b: the Metropolitano's zones in {@code year} (the split block's {@code zones}), or -1 with no split
     */
    static int zones(String league, int year) {
        ForeignLeagues.Split s = ForeignLeagues.split(league, year);
        return s != null ? s.firstZones(year) : -1;
    }

    /**
     * ASM-17b: the zones of {@code league}'s split in {@code year} as a passed format row says (its sections, when it
     * has more than one), else the data's; -1 with no split.
     */
    static int zones(SaveGame game, String league, int year) {
        int data = zones(league, year);
        FormatProposal.Proposal row = data < 0 ? null : FormatProposal.row(game, league, year);
        return row != null && row.sections() > 1 ? row.sections() : data;
    }

    /** ASM-17b: places that go on from a zone: a passed row's {@code qualify} when it has one, else the data's */
    private static int zoneQualify(SaveGame game, ForeignLeagues.Split split, String league, int year) {
        FormatProposal.Proposal row = FormatProposal.row(game, league, year);
        return row != null && row.qualify() > 0 ? row.qualify() : zoneQualify(split, year);
    }

    /** ARG67-13: how many of each zone go on to the knock-out in {@code year} (the zones stage's {@code qualify}) */
    private static int zoneQualify(ForeignLeagues.Split split, int year) {
        ForeignLeagues.Split.Stage z = split.first(year, ForeignLeagues.Split.ZONES);
        return z != null && z.qualify() > 0 ? z.qualify() : 2;
    }

    static final String ZONE = "MZ";
    /** ER66-06c: an interzonal match (a zone match for both zones' tables: it starts with {@link #ZONE}) */
    static final String INTERZONAL = "MZI";
    static final String SEMI = "MSF";
    static final String FINAL = "MF";
    public static final String NAC = "NAC";

    static final int[] POINTS = { 2, 1, 0 };
    static final List<TieBreaker> ORDER = List.of(TieBreaker.POINTS, TieBreaker.GOAL_AVERAGE, TieBreaker.GOALS_SCORED,
            TieBreaker.LOTS);

    private SplitYear() {
    }

    /**
     * NAC67-02 (D31, D80): true while the league's season being played is a split year's first tournament (its zones):
     * the split's own step ({@link #daily}) keeps its table and names its champion after the knock-out stages the data
     * lists (semi-finals, the final), so the ordinary league completion (a "champion" from a zone table, its prize and
     * a vote) never runs for it.
     */
    public static boolean ownsCompletion(SaveGame game, League league) {
        if (league == null || league.getDataId() == null) {
            return false;
        }
        CompetitionEdition e = LeagueSections.playing(league, game != null ? game.getGameDate() : null);
        if (e == null || e.getStartDate() == null) {
            return false;
        }
        int year = e.getStartDate().getYear();
        return splits(league, year) && !e.getSections().isEmpty()
                && e.getSections().size() == zones(game, league.getDataId(), year);
    }

    /** @return true when the league's season of {@code year} is played as the Metropolitano and the Nacional */
    public static boolean splits(League league, int year) {
        return league != null && league.getDataId() != null && ForeignLeagues.split(league.getDataId(), year) != null;
    }

    // ------------------------------------------------------------------------------------------------ the year opens

    /**
     * The Primera's new edition of a split year (in place of its double round robin): the Metropolitano's zones and
     * their matches in every club's fixtures.
     */
    public static List<Match> open(SaveGame game, League primera, CompetitionEdition edition, int year) {
        ForeignLeagues.Split split = ForeignLeagues.split(primera.getDataId(), year);
        List<Match> made = new ArrayList<>();
        if (game == null || split == null || primera.getLeagueClubs() == null) {
            return made;
        }
        List<Long> seeded = seededOrder(primera);
        int zoneCount = zones(game, primera.getDataId(), year);
        // PACK-ARG68 (D85, D80): the year's zones stage lists its printed zones (members): each club in its printed
        // zone, a club the game's own moves brought up to the smaller zone; no members: the snake by the table before
        List<List<Long>> zones = zonesOf(game, split.first(year, ForeignLeagues.Split.ZONES), seeded, zoneCount);
        List<CupSection> sections = new ArrayList<>();
        LocalDate opening = split.firstOpening(year);
        LocalDate last = opening;
        Long metroId = competitionId(game, split.first());
        List<List<List<long[]>>> zoneDays = new ArrayList<>();
        for (int z = 0; z < zoneCount; z++) {
            ForeignLeagues.Split.Stage table = split.first(year, ForeignLeagues.Split.ROUND_ROBIN);
            // ARG67-14: a single table plays the block's legs (1970: one, 1971-72: two); zones play home and away
            CupSection section = new CupSection(z + 1, zones.get(z), zoneCount == 1 && table != null ? table.legs() : 2,
                    zoneQualify(game, split, primera.getDataId(), year));
            section.setRows(table(game, section.getClubIds(), List.of()));
            sections.add(section);
            List<List<long[]>> days = CupGroups.matchdays(section);
            zoneDays.add(days);
            int n = 1;
            for (int d = 0; d < days.size(); d++) {
                LocalDate day = roundDay(split, opening, year, d, days.size(), zoneCount == 1);
                last = day.isAfter(last) ? day : last;
                for (long[] f : days.get(d)) {
                    made.add(match(game, f[0], f[1], day, metroId, edition.getId(), ZONE + (z + 1) + "M" + n++));
                }
            }
        }
        int n = 1;
        for (long[] f : interzonal(zones, zoneDays)) {
            LocalDate day = opening.plusWeeks(f[2]);
            made.add(match(game, f[0], f[1], day, metroId, edition.getId(), INTERZONAL + n++));
        }
        edition.setSections(sections);
        edition.setStartDate(opening.atStartOfDay());
        edition.setEndDate(last.plusDays(7).atTime(23, 0)); // the final's day
        schedule(game, made);
        Log.info(Log.ENGINE_AUTHORITY, "SplitYear", edition.getName() + ": Metropolitano zones of "
                + zones.get(0).size() + (zones.size() > 1 ? " and " + zones.get(1).size() : "") + ", " + made.size()
                + " matches from " + opening);
        return made;
    }

    /**
     * The day of round {@code round} of the first tournament: a Sunday a week; a single table that would run into the
     * Nacional's opening plays Sunday and Wednesday (the 1971 and 1972 double rounds, es Wikipedia: matches in midweek;
     * the days are placeholder, D30).
     */
    private static LocalDate roundDay(ForeignLeagues.Split split, LocalDate opening, int year, int round, int rounds,
            boolean singleTable) {
        if (singleTable && opening.plusWeeks(rounds - 1L).isAfter(split.secondOpening(year).minusWeeks(2))) {
            return opening.plusWeeks(round / 2).plusDays(round % 2 == 0 ? 0 : 3);
        }
        return opening.plusWeeks(round);
    }

    /**
     * ER66-06c: the interzonal match of each round (RSSSF arg67 "Intergroup": one a round, 22 rounds, each club two,
     * home and away against the same club, e.g. Racing v Independiente rounds 10 and 21; es Wikipedia: "un partido por
     * fecha llamado interzonal"). An odd zone rests one club a round: the two clubs resting meet, the first leg at the
     * first zone's club on even rounds (the other's on odd), the return the other way round. Pairs by the schedule:
     * the real pairs were the derbies ("los respectivos clasicos"), not modelled (placeholder, D30). Even or unequal
     * zones rest nobody on some rounds: no interzonal then.
     *
     * @return {home, away, round index} per interzonal match
     */
    static List<long[]> interzonal(List<List<Long>> zones, List<List<List<long[]>>> zoneDays) {
        List<long[]> out = new ArrayList<>();
        if (zones.size() != 2 || zoneDays.size() != 2 || zoneDays.get(0).size() != zoneDays.get(1).size()) {
            return out;
        }
        int days = zoneDays.get(0).size();
        int half = days / 2;
        for (int d = 0; d < days; d++) {
            Long a = resting(zones.get(0), zoneDays.get(0).get(d));
            Long b = resting(zones.get(1), zoneDays.get(1).get(d));
            if (a == null || b == null) {
                continue;
            }
            int leg = d < half ? d : d - half;
            boolean aHome = (leg % 2 == 0) == (d < half);
            out.add(aHome ? new long[] { a, b, d } : new long[] { b, a, d });
        }
        return out;
    }

    /** the one club of the zone with no match on the day, or null (none, or more than one) */
    private static Long resting(List<Long> zone, List<long[]> day) {
        List<Long> idle = new ArrayList<>(zone);
        for (long[] f : day) {
            idle.remove(Long.valueOf(f[0]));
            idle.remove(Long.valueOf(f[1]));
        }
        return idle.size() == 1 ? idle.get(0) : null;
    }

    /** the clubs by the last final table of the league (best first), the rest by id */
    private static List<Long> seededOrder(League league) {
        List<Long> out = new ArrayList<>();
        List<Long> members = new ArrayList<>();
        for (Club c : league.getLeagueClubs()) {
            if (c != null && c.getId() != null && !members.contains(c.getId())) {
                members.add(c.getId());
            }
        }
        CompetitionEdition before = null;
        for (CompetitionEdition e : league.getEditions() != null ? league.getEditions() : List.<CompetitionEdition>of()) {
            if (e != null && !e.getFinalStandings().isEmpty()) {
                before = e;
            }
        }
        if (before != null) {
            List<LeagueStandingRow> rows = new ArrayList<>(before.getFinalStandings());
            rows.sort(Comparator.comparing(r -> r.getPosition() != null ? r.getPosition() : Integer.MAX_VALUE));
            for (LeagueStandingRow r : rows) {
                if (members.contains(r.getClubId()) && !out.contains(r.getClubId())) {
                    out.add(r.getClubId());
                }
            }
        }
        List<Long> rest = new ArrayList<>(members);
        rest.removeAll(out);
        rest.sort(Comparator.naturalOrder());
        out.addAll(rest);
        return out;
    }

    // ------------------------------------------------------------------------------------------------ every day

    /** Runs each split year of the career on: zone tables, semi-finals, the final, the Nacional and its champion. */
    public static void daily(SaveGame game, MessageManager messages) {
        daily(game, messages, com.rndmodgames.futtoboru.game.Futtoboru.randomOf(null));
    }

    /** As {@link #daily(SaveGame, MessageManager)}, the game's root source for the extra time and kicks of a level tie. */
    public static void daily(SaveGame game, MessageManager messages, RandomSource random) {
        if (game == null || game.getMainAuthority() == null) {
            return;
        }
        for (ForeignLeagueManifest.Entry entry : ForeignLeagueManifest.entries()) {
            if (entry.split() != null) {
                daily(game, Leagues.byDataId(game, entry.id()), messages, random);
            }
        }
    }

    private static void daily(SaveGame game, League primera, MessageManager messages, RandomSource random) {
        if (primera == null || primera.getEditions() == null) {
            return;
        }
        for (CompetitionEdition edition : new ArrayList<>(primera.getEditions())) {
            if (edition == null || edition.getStartDate() == null || edition.getSections().size() != zones(
                    game, primera.getDataId(), edition.getStartDate().getYear())) {
                continue;
            }
            try {
                step(game, primera, edition, messages, random);
            } catch (RuntimeException e) {
                Log.error(Log.ENGINE_AUTHORITY, "SplitYear", "Split year " + edition.getName() + " failed", e);
            }
        }
    }

    private static void step(SaveGame game, League primera, CompetitionEdition metro, MessageManager messages,
            RandomSource random) {
        int year = metro.getStartDate().getYear();
        boolean regionalPlayed = regionalPlayed(game, primera, year, random);
        List<Match> zone = matches(game, metro.getSections(), m -> metro.getId().equals(m.getCompetitionEditionId())
                && m.getBracketPath() != null && m.getBracketPath().startsWith(ZONE));
        zoneTables(game, metro.getSections(), zone);
        if (zone.isEmpty() || !allPlayed(zone)) {
            return;
        }
        List<LeagueStandingRow> merged = merged(metro.getSections());
        if (metro.getFinalStandings().isEmpty()) {
            metro.setFinalStandings(merged); // the pyramid's moves read it (the finalists go first after the final)
        }
        List<Match> ko = matches(game, metro.getSections(), m -> metro.getId().equals(m.getCompetitionEditionId())
                && m.getBracketPath() != null && (m.getBracketPath().startsWith(SEMI) || m.getBracketPath().equals(FINAL)));
        LocalDate lastZoneDay = lastDay(zone);
        List<Match> semis = new ArrayList<>();
        Match fin = null;
        for (Match m : ko) {
            if (m.getBracketPath().equals(FINAL)) {
                fin = m;
            } else {
                semis.add(m);
            }
        }
        semis.sort(Comparator.comparing(Match::getBracketPath));
        Long metroId = competitionId(game, metroId(primera.getDataId(), year));
        // ARG67-13: the year's stage list says which knock-out rounds the Metropolitano plays
        ForeignLeagues.Split split = ForeignLeagues.split(primera.getDataId(), year);
        boolean hasSemis = split.first(year, ForeignLeagues.Split.SEMI_FINALS) != null;
        boolean hasFinal = split.first(year, ForeignLeagues.Split.FINAL) != null;
        int qualify = zoneQualify(game, split, primera.getDataId(), year);
        if (hasSemis && semis.isEmpty()) {
            List<Long> a = top(metro.getSections().get(0), qualify);
            List<Long> b = top(metro.getSections().get(1), qualify);
            List<Match> made = new ArrayList<>();
            ForeignLeagues.Split.Stage semiStage = split.first(year, ForeignLeagues.Split.SEMI_FINALS);
            LocalDate day = lastZoneDay.plusDays(3);
            made.add(match(game, a.get(0), b.get(1), printedDay(semiStage, 0, year, lastZoneDay, day), metroId, metro.getId(), SEMI + "1"));
            made.add(match(game, b.get(0), a.get(1), printedDay(semiStage, 1, year, lastZoneDay, day), metroId, metro.getId(), SEMI + "2"));
            for (int i = 0; i < made.size(); i++) { // PACK-ARG67Z: a printed ground is the tie's neutral ground
                String ground = semiStage.groundOf(i);
                if (ground != null) {
                    made.get(i).setVenue(neutralGround(game, merged, made.get(i).getHomeClubId(),
                            made.get(i).getAwayClubId(), ground));
                }
            }
            schedule(game, made);
            return;
        }
        String semiTie = tieOf(split.first(year, ForeignLeagues.Split.SEMI_FINALS));
        String finalTie = tieOf(split.first(year, ForeignLeagues.Split.FINAL));
        for (Match sm : semis) { // PACK-ARG67Z: a level semi-final is played on as its stage's tie rule says
            settle(game, sm, semiTie, random);
        }
        if (hasSemis && !allPlayed(semis)) {
            return;
        }
        if (hasFinal && fin == null) {
            Long w1;
            Long w2;
            LocalDate when;
            if (hasSemis) {
                w1 = knockOutWinner(semis.get(0), merged, semiTie);
                w2 = knockOutWinner(semis.get(1), merged, semiTie);
                when = lastZoneDay.plusDays(7);
            } else { // no semi-finals: the zones' winners meet
                w1 = top(metro.getSections().get(0), 1).get(0);
                w2 = top(metro.getSections().get(1), 1).get(0);
                when = lastZoneDay.plusDays(3);
            }
            ForeignLeagues.Split.Stage finalStage = split.first(year, ForeignLeagues.Split.FINAL);
            LocalDate lastSemi = semis.isEmpty() ? lastZoneDay : lastDay(semis);
            Match f = match(game, w1, w2, printedDay(finalStage, 0, year, lastSemi, when), metroId, metro.getId(), FINAL);
            String finalGround = finalStage != null && finalStage.groundOf(0) != null ? finalStage.groundOf(0)
                    : split.finalGroundClub();
            f.setVenue(neutralGround(game, merged, w1, w2, finalGround));
            schedule(game, List.of(f));
            return;
        }
        if (hasFinal && !Boolean.TRUE.equals(fin.getIsPlayed())) {
            return;
        }
        if (hasFinal && metro.getChampionsId() == null) {
            settle(game, fin, finalTie, random);
        }
        if (metro.getChampionsId() == null) {
            Long champion = hasFinal ? knockOutWinner(fin, merged, finalTie) : merged.get(0).getClubId();
            Long runnerUp = !hasFinal ? merged.get(1).getClubId()
                    : champion.equals(fin.getHomeClubId()) ? fin.getAwayClubId() : fin.getHomeClubId();
            metro.setChampionsId(champion);
            metro.setRunnersUpId(runnerUp);
            List<Long> first = new ArrayList<>(List.of(champion, runnerUp));
            for (Match s : semis) {
                Long loser = knockOutWinner(s, merged, semiTie).equals(s.getHomeClubId()) ? s.getAwayClubId() : s.getHomeClubId();
                first.add(loser);
            }
            metro.setFinalStandings(reorder(merged, first));
            resetRows(game, primera);
            Honours.titleWon(game, game.getClubById(champion));
            // NAC67-02: the league's prize goes to the final's winner and loser, once the final is played
            DatabaseLoader db = DatabaseLoader.getInstance();
            Leagues.Prizes prizes = Leagues.prizesOf(db != null ? db.getGameData() : null,
                    Leagues.declaredIdOf(game, primera),
                    com.rndmodgames.futtoboru.engine.AuthorityManager.LEAGUE_CHAMPION_PRIZE,
                    com.rndmodgames.futtoboru.engine.AuthorityManager.LEAGUE_RUNNER_UP_PRIZE);
            com.rndmodgames.futtoboru.engine.finances.PrizeIncome.book(game.getClubById(champion), prizes.champion());
            com.rndmodgames.futtoboru.engine.finances.PrizeIncome.book(game.getClubById(runnerUp), prizes.runnerUp());
            letter(game, messages, LanguageModLoader.format("split_metro_champion_title", year, name(game, champion)),
                    metroText(game, year, champion, runnerUp, hasFinal ? fin : null));
        }
        CompetitionEdition nacional = nacionalOf(game, primera.getDataId(), year);
        List<Long> petit = List.of();
        ForeignLeagues.Split.Stage mini = split.first(year, ForeignLeagues.Split.MINI_LEAGUE);
        if (nacional == null && mini != null) { // ARG67-14: the Petit Torneo is played before the Nacional opens
            List<Match> pm = matches(game, metro.getSections(), m -> metro.getId().equals(m.getCompetitionEditionId())
                    && m.getBracketPath() != null && m.getBracketPath().startsWith(MINI));
            if (pm.isEmpty()) {
                openMini(game, metro, metroId, merged, mini, lastZoneDay);
                return;
            }
            if (!allPlayed(pm)) {
                return;
            }
            petit = miniQualifiers(game, pm, merged, mini);
        }
        if (nacional == null) {
            // ARG67-05a: the Nacional waits for the Torneo Regional's groups; ARG67-23: and a league's mini-tournament
            if (regionalPlayed && !miniPending(game, nacionalRule(split.second(), year), year)) {
                openNacional(game, primera.getDataId(), metro, year, petit, messages);
            }
            return;
        }
        if (nacional.getChampionsId() != null) {
            return;
        }
        if (!nacional.getSections().isEmpty()) { // ARG67-14: zones, then the knock-out
            stepZonedNacional(game, primera, nacional, split, year, messages, random);
            return;
        }
        List<Match> nac = matches(game, sectionsOf(nacional), m -> nacional.getId().equals(m.getCompetitionEditionId())
                && m.getBracketPath() != null && m.getBracketPath().startsWith(NAC));
        List<LeagueStandingRow> rows = table(game, nacional.getParticipantClubsIds(),
                played(nac, nacional.getParticipantClubsIds()));
        if (nac.isEmpty() || !allPlayed(nac)) {
            return;
        }
        // ARG67-13: a playoff stage (1968: the clubs level at the top; 1969: those level for second), only when tied
        ForeignLeagues.Split.Stage playoff = split.second(year, ForeignLeagues.Split.PLAYOFF);
        List<Long> tied = playoff != null ? tiedAt(rows, playoff.position()) : List.of();
        if (tied.size() >= 2) {
            List<Match> po = matches(game, sectionsOf(nacional), m -> nacional.getId().equals(m.getCompetitionEditionId())
                    && m.getBracketPath() != null && m.getBracketPath().startsWith(PLAYOFF));
            if (po.isEmpty()) {
                openPlayoff(game, nacional, split.second(), tied, playoff, lastDay(nac));
                return;
            }
            if (!allPlayed(po)) {
                return;
            }
            rows = withPlayoff(rows, table(game, tied, played(po, tied)), playoff.position());
        }
        nacional.setFinalStandings(rows);
        nacional.setChampionsId(rows.get(0).getClubId());
        nacional.setRunnersUpId(rows.size() > 1 ? rows.get(1).getClubId() : null);
        nacionalDecided(game, primera, split.second(), year, rows, messages);
    }

    /**
     * NAC67-32: the Metropolitano champion letter. A final that ended level says so and names who went through and by
     * what (the better place in the zone table, {@link #winner}); only a decided final says "beat".
     */
    public static String metroText(SaveGame game, int year, Long champion, Long runnerUp, Match fin) {
        if (fin != null && n(fin.getHomeGoals()) == n(fin.getAwayGoals())) {
            return LanguageModLoader.format("split_metro_champion_drawn", year, name(game, champion),
                    name(game, runnerUp), fin.getHomeGoals() + "-" + fin.getAwayGoals());
        }
        return LanguageModLoader.format("split_metro_champion_text", year, name(game, champion), name(game, runnerUp),
                fin != null ? fin.getHomeGoals() + "-" + fin.getAwayGoals() : "-");
    }

    /**
     * NAC67-23 (D31): the Nacional is decided ({@code rows} its final table, champion first): the Primera's rows go
     * back to zero, the title is counted, the champion and the runner-up get the league's prizes (the Nacional's own
     * when its record has them), and the letter names the champion, its points, the runner-up, the prize and the
     * continental places of next year the data gives the Nacional's champion and runner-up ({@code qualification.json}).
     */
    static void nacionalDecided(SaveGame game, League primera, String nacionalId, int year,
            List<LeagueStandingRow> rows, MessageManager messages) {
        Long champion = rows.get(0).getClubId();
        Long runnerUp = rows.size() > 1 ? rows.get(1).getClubId() : null;
        resetRows(game, primera);
        Honours.titleWon(game, game.getClubById(champion));
        Leagues.Prizes prizes = nacionalPrizes(game, primera, nacionalId);
        com.rndmodgames.futtoboru.engine.finances.PrizeIncome.book(game.getClubById(champion), prizes.champion());
        if (runnerUp != null) {
            com.rndmodgames.futtoboru.engine.finances.PrizeIncome.book(game.getClubById(runnerUp), prizes.runnerUp());
        }
        letter(game, messages, LanguageModLoader.format("split_nacional_champion_title", year, name(game, champion)),
                nacionalText(game, nacionalId, year, rows, prizes));
        // NAC67-29: the player's own place, the board's verdict and next season's road
        com.rndmodgames.futtoboru.engine.committee.RouteGoals.stageEnded(game, nacionalId, year, rows,
                game.getGameDate() != null ? game.getGameDate() : LocalDate.of(year, 12, 31).atStartOfDay(), // SEASON-WINDOW-OK: a calendar year, not a season
                messages, club -> nextRoad(game, nacionalId, year, rows, club));
    }

    /**
     * NAC67-29: the road the data gives a club's final place into next year ({@code qualification.json} rules of
     * {@code year + 1} with a place edge on the stage that holds this place): "Your 4th place takes the club to the
     * Copa of 1968."; null when no rule names it.
     */
    static String nextRoad(SaveGame game, String stageId, int year, List<LeagueStandingRow> rows, Club club) {
        int place = 0;
        for (LeagueStandingRow r : rows) {
            if (r.getClubId().equals(club.getId())) {
                place = r.getPosition() != null ? r.getPosition() : rows.indexOf(r) + 1;
            }
        }
        for (Qualification.Rule r : Qualification.rulesAt(year + 1)) {
            for (Qualification.Edge e : r.edges()) {
                if (e != null && stageId.equals(e.competition()) && Qualification.LEAGUE_PLACE.equals(e.source())
                        && e.places() != null && e.places().contains(place)) {
                    return LanguageModLoader.format("split_stage_next_road", place, targetName(game, r.to(), year + 1),
                            year + 1);
                }
            }
        }
        return null;
    }

    /** NAC67-23: the Nacional's prizes: its own record's, else its league's (the Metropolitano's), else the default */
    static Leagues.Prizes nacionalPrizes(SaveGame game, League primera, String nacionalId) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        GameData data = db != null ? db.getGameData() : null;
        Leagues.Prizes league = Leagues.prizesOf(data, Leagues.declaredIdOf(game, primera),
                com.rndmodgames.futtoboru.engine.AuthorityManager.LEAGUE_CHAMPION_PRIZE,
                com.rndmodgames.futtoboru.engine.AuthorityManager.LEAGUE_RUNNER_UP_PRIZE);
        return data != null && data.get(GameData.COMPETITION, nacionalId) != null
                ? Leagues.prizesOf(data, nacionalId, league.champion(), league.runnerUp()) : league;
    }

    /** NAC67-23: the Nacional champion letter's text */
    static String nacionalText(SaveGame game, String nacionalId, int year, List<LeagueStandingRow> rows,
            Leagues.Prizes prizes) {
        Long champion = rows.get(0).getClubId();
        Long runnerUp = rows.size() > 1 ? rows.get(1).getClubId() : null;
        StringBuilder text = new StringBuilder(LanguageModLoader.format("split_nacional_champion_text", year,
                name(game, champion), rows.get(0).getPoints(), runnerUp != null ? name(game, runnerUp) : "-"));
        text.append(' ').append(LanguageModLoader.format("split_nacional_prize", name(game, champion),
                com.rndmodgames.futtoboru.engine.finances.Money.format(prizes.champion())));
        if (runnerUp != null && prizes.runnerUp() != null && prizes.runnerUp().signum() > 0) {
            text.append(' ').append(LanguageModLoader.format("split_nacional_prize_runner_up", name(game, runnerUp),
                    com.rndmodgames.futtoboru.engine.finances.Money.format(prizes.runnerUp())));
        }
        for (String place : places(game, nacionalId, year, champion, runnerUp)) {
            text.append(' ').append(place);
        }
        return text.toString();
    }

    /**
     * NAC67-23: the places of next year's competitions ({@code qualification.json} rules of {@code year + 1}) whose
     * edges name the Nacional's champion or runner-up: "The Copa Libertadores 1968 takes Independiente (champions)
     * and Estudiantes (runners-up)."; none when no rule names them.
     */
    static List<String> places(SaveGame game, String nacionalId, int year, Long champion, Long runnerUp) {
        List<String> out = new ArrayList<>();
        for (Qualification.Rule r : Qualification.rulesAt(year + 1)) {
            List<String> who = new ArrayList<>();
            for (Qualification.Edge e : r.edges()) {
                if (e == null || !nacionalId.equals(e.competition())) {
                    continue;
                }
                if (Qualification.CHAMPION.equals(e.source())) {
                    who.add(LanguageModLoader.format("split_nacional_place_champion", name(game, champion)));
                } else if (Qualification.RUNNER_UP.equals(e.source()) && runnerUp != null) {
                    who.add(LanguageModLoader.format("split_nacional_place_runner_up", name(game, runnerUp)));
                }
            }
            if (!who.isEmpty()) {
                out.add(LanguageModLoader.format("split_nacional_places", targetName(game, r.to(), year + 1),
                        year + 1, joinWho(who, LanguageModLoader.getValue("split_nacional_places_and"))));
            }
        }
        return out;
    }

    /** NAC67-28: "a (champions) and b (runners-up)": a .properties value loses its leading space, so it is put back */
    static String joinWho(List<String> who, String and) {
        return String.join(" " + (and == null ? "and" : and.trim()) + " ", who);
    }

    /** the name of a qualification target: the game's cup, else the continental record's of the year, else the data's */
    private static String targetName(SaveGame game, String dataId, int year) {
        for (Competition c : game.getAllCups() != null ? game.getAllCups() : List.<Competition>of()) {
            if (c != null && dataId.equals(c.getDataId()) && c.getName() != null) {
                return c.getName();
            }
        }
        DatabaseLoader db = DatabaseLoader.getInstance();
        GameData data = db != null ? db.getGameData() : null;
        com.rndmodgames.futtoboru.system.data.ContinentalCompetitions.Competition cont = data != null
                && data.continental() != null ? data.continental().get(dataId) : null;
        if (cont != null) {
            com.rndmodgames.futtoboru.system.data.ContinentalCompetitions.Competition at = cont.at(String.valueOf(year));
            return at != null && at.name() != null ? at.name() : cont.name();
        }
        String name = competitionName(game, dataId);
        return name != null ? name : dataId;
    }

    /**
     * ER66-06c: each zone's table from its own and its interzonal matches (RSSSF arg67 prints every club on 22 matches:
     * 20 in the zone and its 2 interzonal ones, which count in each club's own zone table).
     */
    static void zoneTables(SaveGame game, List<CupSection> sections, List<Match> zone) {
        List<Long> all = new ArrayList<>();
        for (CupSection s : sections) {
            all.addAll(s.getClubIds());
        }
        List<LeagueStandingRow> full = table(game, all, played(zone, all));
        for (CupSection s : sections) {
            List<LeagueStandingRow> own = new ArrayList<>();
            for (LeagueStandingRow r : full) {
                if (s.getClubIds().contains(r.getClubId())) {
                    own.add(r);
                }
            }
            s.setRows(renumber(own));
        }
    }

    // ------------------------------------------------------------------------------------------------ the Regional

    /** ARG67-05a: a Torneo Regional group match's bracket path starts with this (then the group letter) */
    static final String REGIONAL = "RG";

    /**
     * ARG67-05a (D80): the Torneo Regional the Nacional of {@code year} takes its group winners from: the competition
     * its rule's {@code STAGE GW} edge names (no id in Java), or null when no Regional feeds that year.
     */
    static String regionalId(String nacional, int year) {
        Qualification.Rule r = nacionalRule(nacional, year);
        if (r == null) {
            return null;
        }
        for (Qualification.Edge e : r.edges(Qualification.STAGE)) {
            if (e.competition() != null && Qualification.GROUP_WINNERS.equals(e.stage())) {
                return e.competition();
            }
        }
        return null;
    }

    /** a groups stage's rules: the legs, the points of a win/draw/loss, the table order and the places that go through */
    record RegionalStage(int legs, int[] points, List<TieBreaker> order, int qualify) {
    }

    /** the competition's dated {@code stages} block of {@code year}; the placeholder defaults when it has none */
    static RegionalStage regionalStage(String regional, int year) {
        int legs = 2;
        int qualify = 1;
        int[] points = POINTS;
        List<TieBreaker> order = ORDER;
        DatabaseLoader db = DatabaseLoader.getInstance();
        GameData data = db != null ? db.getGameData() : null;
        DataRecord c = data != null ? data.get(GameData.COMPETITION, regional) : null;
        JsonValue blocks = c != null ? c.raw("stages") : null;
        for (JsonValue b = blocks != null ? blocks.child : null; b != null; b = b.next) {
            if (!"groups".equals(b.getString("kind", null)) || year < seasonYear(b.getString("from", null), Integer.MIN_VALUE)
                    || year > seasonYear(b.getString("until", null), Integer.MAX_VALUE)) {
                continue;
            }
            // ARG67-05b: the year's LAST groups block is the stage that decides the Nacional places (the earlier
            // stages of a 1968-72 format are data of record); a later block replaces an earlier one whole
            points = POINTS;
            order = ORDER;
            legs = b.getInt("legs", 2) == 1 ? 1 : 2;
            qualify = Math.max(1, b.getInt("qualify", 1));
            JsonValue p = b.get("points");
            if (p != null && p.isArray() && p.size == 3) {
                points = new int[] { p.getInt(0), p.getInt(1), p.getInt(2) };
            }
            JsonValue o = b.get("order");
            if (o != null && o.isArray()) {
                List<TieBreaker> words = new ArrayList<>();
                for (JsonValue w = o.child; w != null; w = w.next) {
                    try {
                        words.add(TieBreaker.valueOf(w.asString()));
                    } catch (IllegalArgumentException e) {
                        // an unknown word: the table falls through to the next one
                    }
                }
                if (!words.isEmpty()) {
                    order = words;
                }
            }
        }
        return new RegionalStage(legs, points, order, qualify);
    }

    private static int seasonYear(String key, int none) {
        try {
            return key != null && key.length() >= 4 ? Integer.parseInt(key.substring(0, 4)) : none;
        } catch (NumberFormatException e) {
            return none;
        }
    }

    /** ARG68-01: true once the Regional's groups of {@code year} are drawn (its edition holds sections) */
    public static boolean groupsDrawn(SaveGame game, String regional, int year) {
        CompetitionEdition e = regionalOf(game, regional, year);
        return e != null && e.getSections() != null && !e.getSections().isEmpty();
    }

    /** @return the Torneo Regional's edition of {@code year}, or null */
    static CompetitionEdition regionalOf(SaveGame game, String regional, int year) {
        Competition record = regional != null ? competition(game, regional) : null;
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

    /**
     * ARG67-05a: the Regional's group winners of {@code year} (its competition id to the winners, group A first), empty
     * with no Regional edition or before its groups are played.
     */
    static Map<String, List<Long>> regionalWinners(SaveGame game, String nacional, int year) {
        String id = regionalId(nacional, year);
        CompetitionEdition ed = id != null ? regionalOf(game, id, year) : null;
        if (ed == null || ed.getFinalStandings().isEmpty()) {
            return Map.of();
        }
        List<Long> winners = new ArrayList<>();
        for (CupSection s : ed.getSections()) {
            winners.addAll(top(s, s.getQualify()));
        }
        return Map.of(id, winners);
    }

    /**
     * ARG67-05a: runs the year's Torneo Regional alongside the Metropolitano and keeps its group tables. Its entrants
     * are the qualification rows of the Regional ({@code INVITATION} edges, each with its group in {@code stage});
     * every club of the rows that is in the world plays its group, home and away, on Sundays ending the week before
     * the Nacional's qualification day (placeholder: no 1967 date is printed). Group by group, the first of each goes
     * on (the stages block's {@code qualify}) and enters the Nacional by its {@code STAGE GW} edge.
     *
     * @return true when the Nacional of the year may open: no Regional feeds it, or its groups are all played
     */
    static boolean regionalPlayed(SaveGame game, League primera, int year, RandomSource random) {
        ForeignLeagues.Split split = ForeignLeagues.split(primera.getDataId(), year);
        String id = split != null ? regionalId(split.second(), year) : null;
        Qualification.Rule entry = id != null ? Qualification.at(id, year) : null;
        Competition record = entry != null ? competition(game, id) : null;
        if (record == null) {
            return true;
        }
        RegionalBracket bracket = RegionalBracket.at(id, year);
        if (bracket != null) { // ARG67-28: a staged knockout with entry stages (1970), not groups
            LocalDate by = nacionalRule(split.second(), year).qualificationDate(year);
            return bracket.step(game, record, entry, year, by != null ? by : split.secondOpening(year),
                    d -> worldClub(game, d), random);
        }
        CompetitionEdition ed = regionalOf(game, id, year);
        if (ed != null && !ed.getFinalStandings().isEmpty()) {
            return true;
        }
        RegionalStage stage = regionalStage(id, year);
        if (ed == null) {
            LocalDate by = nacionalRule(split.second(), year).qualificationDate(year);
            ed = openRegional(game, record, entry, year, stage, by != null ? by : split.secondOpening(year));
            if (ed == null) {
                return true; // nobody of the entry is in the world
            }
        }
        if (!openDeferred(game, record, entry, year, stage, ed)) {
            return false; // ARG67-23: a group waits for its league's mini-tournament and final
        }
        final CompetitionEdition edition = ed;
        List<Match> played = matches(game, edition.getSections(),
                m -> edition.getId().equals(m.getCompetitionEditionId()));
        for (CupSection s : edition.getSections()) {
            s.setRows(CupGroups.table(s.getClubIds(), played(played, s.getClubIds()), stage.points(), stage.order(),
                    c -> name(game, c)));
        }
        if (!allPlayed(played)) {
            return false;
        }
        List<LeagueStandingRow> finals = new ArrayList<>();
        for (CupSection s : edition.getSections()) {
            finals.addAll(s.getRows());
        }
        edition.setFinalStandings(renumber(finals));
        return true;
    }

    /**
     * ARG67-20: the Regional's groups (group stage {@code G<letter>} to its clubs, in group order) from its entry rule:
     * the clubs an {@code INVITATION} edge names that are in the world, then the clubs a {@code LEAGUE_PLACE} edge
     * earns (its league's places in the season it reads, {@link Qualification#resolve}), each into the edge's group.
     * Every club placed is put in {@code picks} with the edge that placed it (the route goals read them).
     */
    public static Map<String, List<Long>> regionalGroups(Qualification.Rule entry, int year, Function<String, Long> club,
            Qualification.Outcomes world, Map<Long, Qualification.Edge> picks) {
        return regionalGroups(entry, year, club, world, picks, new java.util.TreeSet<>());
    }

    /**
     * ARG67-23: as above; a group {@code PLAYOFF} edge whose mini-tournament is still to be decided in this world
     * ({@link Qualification#miniPlayoff}, {@link Qualification.Outcomes#seasonPending}) puts its group in
     * {@code pending} and names nobody yet; a decided one names its winner (history's holder where the world plays none).
     */
    public static Map<String, List<Long>> regionalGroups(Qualification.Rule entry, int year, Function<String, Long> club,
            Qualification.Outcomes world, Map<Long, Qualification.Edge> picks, java.util.Set<String> pending) {
        Map<String, List<Long>> groups = new java.util.TreeMap<>();
        for (Qualification.Edge e : entry.edges(Qualification.INVITATION)) {
            if (!isGroup(e.stage()) || e.clubs() == null) {
                continue;
            }
            for (String d : e.clubs()) {
                Long c = club.apply(d);
                if (c != null) {
                    groups.computeIfAbsent(e.stage(), k -> new ArrayList<>()).add(c);
                    picks.putIfAbsent(c, e);
                }
            }
        }
        List<Qualification.Edge> earned = new ArrayList<>();
        for (Qualification.Edge e : entry.edges()) {
            if (!isGroup(e.stage())) {
                continue;
            }
            if (Qualification.miniPlayoff(e)) {
                if (world.seasonPending(e.competition(), Qualification.miniSeason(e, year))) {
                    pending.add(e.stage());
                    continue;
                }
                earned.add(e);
            } else if (Qualification.LEAGUE_PLACE.equals(e.source())) {
                earned.add(e);
            }
        }
        if (!earned.isEmpty()) {
            Qualification.Rule leagues = new Qualification.Rule(entry.to(), entry.from(), entry.until(),
                    entry.qualificationDay(), earned, entry.constraints(), entry.excludeIfIn(), entry.fallback(), null,
                    entry.closed());
            Qualification.resolve(leagues, world, year, c -> !picks.containsKey(c), 0).picks().forEach((c, e) -> {
                groups.computeIfAbsent(e.stage(), k -> new ArrayList<>()).add(c);
                picks.putIfAbsent(c, e);
            });
        }
        return groups;
    }

    /** a group stage of the Regional: {@code G} then its letter */
    private static boolean isGroup(String stage) {
        return stage != null && stage.length() >= 2;
    }

    /** the Regional's edition: its groups from the rows' clubs that are in the world, and their home-and-away matches */
    private static CompetitionEdition openRegional(SaveGame game, Competition record, Qualification.Rule entry, int year,
            RegionalStage stage, LocalDate by) {
        Map<Long, Qualification.Edge> picks = new java.util.LinkedHashMap<>();
        java.util.Set<String> pending = new java.util.TreeSet<>();
        Map<String, List<Long>> groups = regionalGroups(entry, year, d -> worldClub(game, d),
                new com.rndmodgames.futtoboru.engine.cup.QualificationWorld(game, null, null, null, null), picks, pending);
        groups.keySet().removeAll(pending); // ARG67-23: such a group opens once its place is decided (openDeferred)
        if (pending.isEmpty()) {
            com.rndmodgames.futtoboru.engine.committee.RouteGoals.settle(game, entry, year, picks); // ARG67-10b
        }
        if (groups.isEmpty() && pending.isEmpty()) {
            return null;
        }
        List<CupSection> sections = new ArrayList<>();
        List<List<List<long[]>>> days = new ArrayList<>();
        List<Long> clubs = new ArrayList<>();
        int rounds = 0;
        for (Map.Entry<String, List<Long>> g : groups.entrySet()) {
            CupSection s = new CupSection(g.getKey().charAt(1) - 'A' + 1, g.getValue(), stage.legs(), stage.qualify());
            s.setRows(CupGroups.table(g.getValue(), List.of(), stage.points(), stage.order(), c -> name(game, c)));
            sections.add(s);
            days.add(CupGroups.matchdays(s));
            rounds = Math.max(rounds, days.get(days.size() - 1).size());
            clubs.addAll(g.getValue());
        }
        // Sundays, the last the week before the Nacional's qualification day; none in the past (a career begun late)
        LocalDate last = by.minusDays(7).with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.SUNDAY));
        LocalDate first = last.minusWeeks(Math.max(0, rounds - 1));
        LocalDate today = game.getGameDate() != null ? game.getGameDate().toLocalDate() : first;
        if (!first.isAfter(today)) {
            long weeks = (java.time.temporal.ChronoUnit.DAYS.between(first, today) / 7) + 1;
            first = first.plusWeeks(weeks);
            last = last.plusWeeks(weeks);
        }
        CompetitionEdition ed = new CompetitionEdition();
        ed.setId(game.getIdAllocator().nextId());
        ed.setName(record.getName() + " " + year);
        ed.getParticipantClubsIds().addAll(clubs);
        ed.setParticipantClubs(clubs.size());
        List<Match> made = new ArrayList<>();
        for (int i = 0; i < sections.size(); i++) {
            int n = 1;
            String letter = String.valueOf((char) ('A' + sections.get(i).getNumber() - 1));
            for (int d = 0; d < days.get(i).size(); d++) {
                LocalDate day = first.plusWeeks(d);
                for (long[] f : days.get(i).get(d)) {
                    made.add(match(game, f[0], f[1], day, record.getId(), ed.getId(), REGIONAL + letter + "M" + n++));
                }
            }
        }
        ed.setSections(sections);
        ed.setStartDate(first.atStartOfDay());
        ed.setEndDate(last.atTime(23, 0));
        if (record.getEditions() == null) {
            record.setEditions(new ArrayList<>());
        }
        record.getEditions().add(ed);
        schedule(game, made);
        Log.info(Log.ENGINE_AUTHORITY, "SplitYear", ed.getName() + ": " + sections.size() + " groups, " + clubs.size()
                + " clubs, " + made.size() + " matches from " + first);
        return ed;
    }

    /**
     * ARG67-23: opens the Regional's groups that waited for a league's mini-tournament once it is decided: their clubs
     * play home and away twice a week (Sundays and Wednesdays) from the next Sunday, and the route objectives are
     * settled once every group is known.
     *
     * @return true when no group waits any more
     */
    static boolean openDeferred(SaveGame game, Competition record, Qualification.Rule entry, int year,
            RegionalStage stage, CompetitionEdition ed) {
        java.util.Set<Integer> open = new java.util.HashSet<>();
        for (CupSection s : ed.getSections()) {
            open.add(s.getNumber());
        }
        Map<Long, Qualification.Edge> picks = new java.util.LinkedHashMap<>();
        java.util.Set<String> pending = new java.util.TreeSet<>();
        Map<String, List<Long>> groups = regionalGroups(entry, year, d -> worldClub(game, d),
                new com.rndmodgames.futtoboru.engine.cup.QualificationWorld(game, null, null, null, null), picks, pending);
        if (!pending.isEmpty()) {
            return false;
        }
        List<CupSection> sections = new ArrayList<>(ed.getSections());
        List<Match> made = new ArrayList<>();
        LocalDate today = game.getGameDate() != null ? game.getGameDate().toLocalDate()
                : ed.getStartDate().toLocalDate();
        LocalDate end = ed.getEndDate() != null ? ed.getEndDate().toLocalDate() : today;
        boolean added = false;
        for (Map.Entry<String, List<Long>> g : groups.entrySet()) {
            int number = g.getKey().charAt(1) - 'A' + 1;
            if (open.contains(number)) {
                continue;
            }
            added = true;
            CupSection s = new CupSection(number, g.getValue(), stage.legs(), stage.qualify());
            s.setRows(CupGroups.table(g.getValue(), List.of(), stage.points(), stage.order(), c -> name(game, c)));
            sections.add(s);
            for (Long c : g.getValue()) {
                if (!ed.getParticipantClubsIds().contains(c)) {
                    ed.getParticipantClubsIds().add(c);
                }
            }
            LocalDate day = today.plusDays(3)
                    .with(java.time.temporal.TemporalAdjusters.nextOrSame(java.time.DayOfWeek.SUNDAY));
            int n = 1;
            String letter = g.getKey().substring(1);
            for (List<long[]> matchday : CupGroups.matchdays(s)) {
                for (long[] f : matchday) {
                    made.add(match(game, f[0], f[1], day, record.getId(), ed.getId(), REGIONAL + letter + "M" + n++));
                }
                end = day.isAfter(end) ? day : end;
                day = day.plusDays(day.getDayOfWeek() == java.time.DayOfWeek.SUNDAY ? 3 : 4);
            }
            Log.info(Log.ENGINE_AUTHORITY, "SplitYear", ed.getName() + ": group " + g.getKey()
                    + " opens after its league's mini-tournament, " + g.getValue().size() + " clubs");
        }
        if (!added) {
            return true;
        }
        sections.sort(Comparator.comparingInt(CupSection::getNumber));
        ed.setSections(sections);
        ed.setParticipantClubs(ed.getParticipantClubsIds().size());
        ed.setEndDate(end.atTime(23, 0));
        schedule(game, made);
        com.rndmodgames.futtoboru.engine.committee.RouteGoals.settle(game, entry, year, picks); // once all are known
        return true;
    }

    // ------------------------------------------------------------------------------------------------ the Nacional

    /** ARG67-13: the playoff's matches (the Nacional's own round robin is {@link #NAC}) */
    static final String PLAYOFF = "NPO";

    /**
     * ARG67-13: the clubs level on points with the club at {@code position} (1-based) in the table, in table order,
     * when that club starts its points group; else empty (the place is not in dispute)
     */
    static List<Long> tiedAt(List<LeagueStandingRow> rows, int position) {
        List<Long> out = new ArrayList<>();
        if (position < 1 || position > rows.size()) {
            return out;
        }
        int points = n(rows.get(position - 1).getPoints());
        if (position > 1 && n(rows.get(position - 2).getPoints()) == points) {
            return out;
        }
        for (LeagueStandingRow r : rows) {
            if (n(r.getPoints()) == points) {
                out.add(r.getClubId());
            }
        }
        return out;
    }

    /**
     * ARG67-13: the Nacional's table with the playoff's order in the places the tied clubs held: those above them
     * stay, then the playoff's table, then the rest.
     */
    static List<LeagueStandingRow> withPlayoff(List<LeagueStandingRow> rows, List<LeagueStandingRow> playoff,
            int position) {
        List<Long> first = new ArrayList<>();
        for (int i = 0; i < position - 1; i++) {
            first.add(rows.get(i).getClubId());
        }
        for (LeagueStandingRow r : playoff) {
            first.add(r.getClubId());
        }
        return reorder(rows, first);
    }

    /** ARG67-13: the playoff's matches, {@code legs} between each two clubs, three days apart after the last round */
    private static void openPlayoff(SaveGame game, CompetitionEdition nacional, String nacionalId, List<Long> tied,
            ForeignLeagues.Split.Stage stage, LocalDate lastRound) {
        Long competition = competitionId(game, nacionalId);
        List<List<long[]>> days = CupGroups.matchdays(new CupSection(1, tied, 1, 1));
        List<Match> made = new ArrayList<>();
        LocalDate day = lastRound;
        int n = 1;
        for (int leg = 0; leg < Math.max(1, stage.legs()); leg++) {
            for (List<long[]> d : days) {
                day = day.plusDays(3);
                for (long[] f : d) {
                    made.add(match(game, leg % 2 == 0 ? f[0] : f[1], leg % 2 == 0 ? f[1] : f[0], day, competition,
                            nacional.getId(), PLAYOFF + n++));
                }
            }
        }
        nacional.setEndDate(day.atTime(23, 0));
        schedule(game, made);
        Log.info(Log.ENGINE_AUTHORITY, "SplitYear", nacional.getName() + ": playoff of " + tied.size() + " clubs, "
                + made.size() + " matches");
    }

    /** ARG67-14: the mini-league's matches (the 1970 Petit Torneo) */
    static final String MINI = "MP";
    static final String NAC_ZONE = "NZ";
    static final String NAC_SEMI = "NSF";
    static final String NAC_FINAL = "NF";

    /** ARG67-14: the clubs at the mini-league's table places (the Petit: places 13-16), weekly rounds after the table */
    private static void openMini(SaveGame game, CompetitionEdition metro, Long metroId, List<LeagueStandingRow> merged,
            ForeignLeagues.Split.Stage mini, LocalDate lastZoneDay) {
        List<Long> clubs = new ArrayList<>();
        for (int i = Math.max(0, mini.position() - 1); i < merged.size() && clubs.size() < mini.clubs(); i++) {
            clubs.add(merged.get(i).getClubId());
        }
        if (clubs.size() < 2) {
            return;
        }
        List<List<long[]>> days = CupGroups.matchdays(new CupSection(1, clubs, 1, 1));
        List<Match> made = new ArrayList<>();
        int n = 1;
        LocalDate day = lastZoneDay;
        for (List<long[]> d : days) {
            day = day.plusWeeks(1);
            for (long[] f : d) {
                made.add(match(game, f[0], f[1], day, metroId, metro.getId(), MINI + n++));
            }
        }
        metro.setEndDate(day.atTime(23, 0));
        schedule(game, made);
        Log.info(Log.ENGINE_AUTHORITY, "SplitYear", metro.getName() + ": mini-league of " + clubs.size() + " clubs, "
                + made.size() + " matches");
    }

    /** ARG67-14: the mini-league's best {@code qualify} clubs by its own table, in order */
    private static List<Long> miniQualifiers(SaveGame game, List<Match> mini, List<LeagueStandingRow> merged,
            ForeignLeagues.Split.Stage stage) {
        List<Long> clubs = new ArrayList<>();
        for (Match m : mini) {
            for (Long id : new Long[] { m.getHomeClubId(), m.getAwayClubId() }) {
                if (!clubs.contains(id)) {
                    clubs.add(id);
                }
            }
        }
        List<Long> out = new ArrayList<>();
        for (LeagueStandingRow r : table(game, clubs, played(mini, clubs))) {
            if (out.size() < stage.qualify()) {
                out.add(r.getClubId());
            }
        }
        return out;
    }

    /**
     * ARG67-01b (D85, D80): the Nacional's entry rule of {@code year}: its {@code qualification.json} row (ER66-06c:
     * six of each Metropolitano zone, 1969 a 13th, then the interior's clubs by the interim {@code INVITATION} edge
     * until the Torneo Regional is played, ARG67-05), else the target's first row (a year with no row of its own).
     */
    static Qualification.Rule nacionalRule(String nacional, int year) {
        Qualification.Rule r = Qualification.at(nacional, year);
        return r != null ? r : Qualification.first(nacional);
    }

    /**
     * ARG67-01b: the Nacional's clubs, in entry order, as the rule's edges name them from the finished Metropolitano
     * (its zone tables and the merged table); with no rule at all, the merged table's top {@code fallbackSize}.
     *
     * @param club a club data id to its game id when it is in the world, else null
     */
    static List<Long> nacionalClubs(CompetitionEdition metro, String metroId, Qualification.Rule rule, int year,
            int fallbackSize, Function<String, Long> club) {
        return nacionalClubs(metro, metroId, rule, year, fallbackSize, club, List.of(), Map.of());
    }

    /** ARG67-14: as above, with the Petit's qualifiers as the Metropolitano's {@code PT} stage */
    static List<Long> nacionalClubs(CompetitionEdition metro, String metroId, Qualification.Rule rule, int year,
            int fallbackSize, Function<String, Long> club, List<Long> petit) {
        return nacionalClubs(metro, metroId, rule, year, fallbackSize, club, petit, Map.of());
    }

    /**
     * ARG67-05a: as above, with the group winners of the Torneo Regional the rule's {@code STAGE GW} edge reads (the
     * Regional's competition id to its winners, group A first).
     */
    static List<Long> nacionalClubs(CompetitionEdition metro, String metroId, Qualification.Rule rule, int year,
            int fallbackSize, Function<String, Long> club, Map<String, List<Long>> groupWinners) {
        return nacionalClubs(metro, metroId, rule, year, fallbackSize, club, List.of(), groupWinners);
    }

    /** ARG67-14 + ARG67-05a: the Petit's qualifiers and the Regional's group winners */
    static List<Long> nacionalClubs(CompetitionEdition metro, String metroId, Qualification.Rule rule, int year,
            int fallbackSize, Function<String, Long> club, List<Long> petit, Map<String, List<Long>> groupWinners) {
        return nacionalClubs(metro, metroId, rule, year, fallbackSize, club, petit, groupWinners, null);
    }

    /** ARG67-23: as above, with the save's world for a league mini-tournament's winner ({@code PLAYOFF} edges) */
    static List<Long> nacionalClubs(CompetitionEdition metro, String metroId, Qualification.Rule rule, int year,
            int fallbackSize, Function<String, Long> club, List<Long> petit, Map<String, List<Long>> groupWinners,
            Qualification.Outcomes rest) {
        if (rule == null) {
            List<Long> out = new ArrayList<>();
            for (LeagueStandingRow r : merged(metro.getSections())) {
                if (out.size() < fallbackSize) {
                    out.add(r.getClubId());
                }
            }
            return out;
        }
        return Qualification.resolve(rule, new MetroOutcomes(metro, metroId, club, petit, groupWinners, rest), year,
                id -> true, 0).clubs();
    }

    /** ARG67-01b: what the Nacional's qualification graph reads: the finished Metropolitano edition only. */
    private static final class MetroOutcomes implements Qualification.Outcomes {

        private final CompetitionEdition metro;
        private final String metroId;
        private final Function<String, Long> club;
        private final Map<String, List<Long>> groupWinners;

        private final List<Long> petit;
        /** ARG67-23: the save's world, for a league mini-tournament's winner (null: none) */
        private final Qualification.Outcomes rest;

        MetroOutcomes(CompetitionEdition metro, String metroId, Function<String, Long> club, List<Long> petit,
                Map<String, List<Long>> groupWinners) {
            this(metro, metroId, club, petit, groupWinners, null);
        }

        MetroOutcomes(CompetitionEdition metro, String metroId, Function<String, Long> club, List<Long> petit,
                Map<String, List<Long>> groupWinners, Qualification.Outcomes rest) {
            this.rest = rest;
            this.petit = petit;
            this.metro = metro;
            this.metroId = metroId;
            this.club = club;
            this.groupWinners = groupWinners;
        }

        @Override
        public Long holder(String competition, LocalDate by) {
            return null;
        }

        @Override
        public Long seasonWinner(String competition, int seasonYear) {
            return rest != null ? rest.seasonWinner(competition, seasonYear) : null;
        }

        @Override
        public boolean seasonPending(String competition, int seasonYear) {
            return rest != null && rest.seasonPending(competition, seasonYear);
        }

        @Override
        public List<Long> finalists(String competition, LocalDate by) {
            return List.of();
        }

        /** the merged zone tables (not the final standings, whose finalists go first) */
        @Override
        public List<Long> table(String competition, LocalDate by) {
            List<Long> out = new ArrayList<>();
            if (metroId != null && metroId.equals(competition)) {
                for (LeagueStandingRow r : merged(metro.getSections())) {
                    out.add(r.getClubId());
                }
            }
            return out;
        }

        @Override
        public List<Long> table(String pyramid, int level, LocalDate by) {
            return List.of();
        }

        @Override
        public List<List<Long>> sections(String competition, LocalDate by) {
            List<List<Long>> out = new ArrayList<>();
            if (metroId != null && metroId.equals(competition)) {
                for (CupSection s : metro.getSections()) {
                    out.add(top(s, Integer.MAX_VALUE));
                }
            }
            return out;
        }

        @Override
        public List<Long> reached(String competition, String stage, LocalDate by) {
            if (Qualification.GROUP_WINNERS.equals(stage)) {
                return groupWinners.getOrDefault(competition, List.of());
            }
            return metroId != null && metroId.equals(competition) && "PT".equals(stage) ? petit : List.of();
        }

        @Override
        public java.util.Set<Long> entrants(String competition) {
            return java.util.Set.of();
        }

        @Override
        public Long club(String dataId) {
            return club.apply(dataId);
        }

        @Override
        public String town(Long club) {
            return null;
        }
    }

    /** ARG67-23: true while a {@code PLAYOFF} edge of the row waits for a league mini-tournament the save still plays */
    static boolean miniPending(SaveGame game, Qualification.Rule rule, int year) {
        if (rule == null) {
            return false;
        }
        for (Qualification.Edge e : rule.edges(Qualification.PLAYOFF)) {
            if (Qualification.miniPlayoff(e)
                    && LeagueMiniTournaments.pending(game, e.competition(), Qualification.miniSeason(e, year))) {
                return true;
            }
        }
        return false;
    }

    /** a club data id to its game id when the club is in the save, else null */
    private static Long worldClub(SaveGame game, String dataId) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        Club data = db != null && dataId != null ? db.getClubByDataId(dataId) : null;
        Club c = data != null && data.getId() != null ? game.getClubById(data.getId()) : null;
        return c != null ? c.getId() : null;
    }

    private static void openNacional(SaveGame game, String league, CompetitionEdition metro, int year,
            List<Long> petit, MessageManager messages) {
        Competition record = competition(game, nacionalId(league, year));
        ForeignLeagues.Split split = ForeignLeagues.split(league, year);
        if (record == null || split == null) {
            return;
        }
        Qualification.Rule entry = nacionalRule(split.second(), year);
        Map<String, List<Long>> winners = regionalWinners(game, split.second(), year);
        Qualification.Outcomes world = new com.rndmodgames.futtoboru.engine.cup.QualificationWorld(game, null, null,
                null, null);
        List<Long> clubs = nacionalClubs(metro, split.first(), entry, year, split.secondClubs(year),
                d -> worldClub(game, d), petit, winners, world);
        // ARG67-10b: each club's route objective to this competition is settled by the entry just made
        if (entry != null) {
            com.rndmodgames.futtoboru.engine.committee.RouteGoals.settle(game, entry, year, Qualification.resolve(entry,
                    new MetroOutcomes(metro, split.first(), d -> worldClub(game, d), petit, winners, world), year,
                    id -> true, 0).picks());
        }
        CompetitionEdition ed = new CompetitionEdition();
        ed.setId(game.getIdAllocator().nextId());
        ed.setName(record.getName() + " " + year);
        ed.getParticipantClubsIds().addAll(clubs);
        ed.setParticipantClubs(clubs.size());
        LocalDate opening = split.secondOpening(year);
        if (split.secondZones(year) >= 1 && clubs.size() >= 4) { // ARG67-14: zones, then the knock-out
            openZonedNacional(game, record, ed, split, clubs, year);
            stageOpened(game, record, ed, clubs, year, split.secondZones(year), messages);
            return;
        }
        CupSection all = new CupSection(1, clubs, 1, 1);
        List<List<long[]>> days = CupGroups.matchdays(all);
        List<Match> made = new ArrayList<>();
        int n = 1;
        LocalDate lastDay = opening;
        for (int d = 0; d < days.size(); d++) {
            LocalDate day = split.secondRoundDay(year, d, days.size());
            lastDay = day.isAfter(lastDay) ? day : lastDay;
            for (long[] f : days.get(d)) {
                made.add(match(game, f[0], f[1], day, record.getId(), ed.getId(), NAC + "M" + n++));
            }
        }
        ed.setStartDate(opening.atStartOfDay());
        ed.setEndDate(lastDay.atTime(23, 0));
        if (record.getEditions() == null) {
            record.setEditions(new ArrayList<>());
        }
        record.getEditions().add(ed);
        schedule(game, made);
        Log.info(Log.ENGINE_AUTHORITY, "SplitYear", ed.getName() + ": " + clubs.size() + " clubs, "
                + made.size() + " matches from " + opening);
        stageOpened(game, record, ed, clubs, year, 0, messages);
    }

    /**
     * NAC67-26 (D31): a split-year stage has opened. Its clubs' route objectives for it are met and the board sets
     * its stage aim ({@link com.rndmodgames.futtoboru.engine.committee.RouteGoals#stageOpened}); the player's club, when
     * one of them, gets the opening letter: the format, the number of clubs, the dates and its first fixture.
     */
    static void stageOpened(SaveGame game, Competition record, CompetitionEdition ed, List<Long> clubs, int year,
            int zones, MessageManager messages) {
        java.time.LocalDateTime now = game.getGameDate() != null ? game.getGameDate()
                : LocalDate.of(year, 1, 1).atStartOfDay(); // SEASON-WINDOW-OK: a calendar year, not a season
        com.rndmodgames.futtoboru.engine.committee.RouteGoals.stageOpened(game, record.getDataId(), year, clubs, now);
        Club mine = game.getCurrentClub();
        if (messages == null || mine == null || !clubs.contains(mine.getId())) {
            return;
        }
        Match first = null;
        for (Match m : mine.getScheduledMatches() != null ? mine.getScheduledMatches() : List.<Match>of()) {
            if (ed.getId().equals(m.getCompetitionEditionId()) && m.getMatchDateTime() != null
                    && (first == null || m.getMatchDateTime().isBefore(first.getMatchDateTime()))) {
                first = m;
            }
        }
        String format = zones >= 1 ? LanguageModLoader.format("split_stage_format_zones", zones)
                : LanguageModLoader.getValue("split_stage_format_robin");
        StringBuilder text = new StringBuilder(LanguageModLoader.format("split_stage_opens_text", record.getName(), year,
                clubs.size(), format, GameFormat.mediumDate(ed.getStartDate().toLocalDate()),
                GameFormat.mediumDate(ed.getEndDate().toLocalDate())));
        if (first != null) {
            text.append(' ').append(LanguageModLoader.format("split_stage_first_match", name(game, first.getHomeClubId()),
                    name(game, first.getAwayClubId()), GameFormat.mediumDate(first.getMatchDateTime().toLocalDate())));
        }
        ClubCommittee c = mine.getCommittee();
        if (c != null && c.getStageAim() != null) {
            text.append(' ').append(LanguageModLoader.format("split_stage_aim", c.getStageAim().place, clubs.size()));
        }
        letter(game, messages, MSG_SPLIT_STAGE, LanguageModLoader.format("split_stage_opens_title", record.getName(), year),
                text.toString());
    }

    /**
     * ARG67-14: the zoned Nacional of 1970-72: the clubs in entry order dealt in a snake into the stage's zones (the
     * printed groups were drawn by region, not modelled: placeholder, D30), each zone one round robin from the
     * opening; the intergroup matches the pages print are not modelled (placeholder).
     */
    private static void openZonedNacional(SaveGame game, Competition record, CompetitionEdition ed,
            ForeignLeagues.Split split, List<Long> clubs, int year) {
        int zoneCount = split.secondZones(year);
        ForeignLeagues.Split.Stage zs = split.second(year, ForeignLeagues.Split.ZONES);
        List<List<Long>> zones = zonesOf(game, zs, clubs, zoneCount);
        LocalDate opening = split.secondOpening(year);
        List<CupSection> sections = new ArrayList<>();
        List<Match> made = new ArrayList<>();
        LocalDate lastDay = opening;
        int rounds = 0;
        List<List<List<long[]>>> all = new ArrayList<>();
        for (int z = 0; z < zoneCount; z++) {
            CupSection section = new CupSection(z + 1, zones.get(z), zs.legs() == 2 ? 2 : 1, zs.qualify() > 0 ? zs.qualify() : 2);
            section.setRows(table(game, section.getClubIds(), List.of()));
            sections.add(section);
            List<List<long[]>> days = CupGroups.matchdays(section);
            all.add(days);
            rounds = Math.max(rounds, days.size());
        }
        for (int z = 0; z < zoneCount; z++) {
            int n = 1;
            for (int d = 0; d < all.get(z).size(); d++) {
                LocalDate day = split.secondRoundDay(year, d, rounds);
                lastDay = day.isAfter(lastDay) ? day : lastDay;
                for (long[] f : all.get(z).get(d)) {
                    made.add(match(game, f[0], f[1], day, record.getId(), ed.getId(), NAC_ZONE + (z + 1) + "M" + n++));
                }
            }
        }
        ed.setSections(sections);
        ed.setStartDate(opening.atStartOfDay());
        ed.setEndDate(lastDay.plusDays(14).atTime(23, 0)); // the knock-out's days
        if (record.getEditions() == null) {
            record.setEditions(new ArrayList<>());
        }
        record.getEditions().add(ed);
        schedule(game, made);
        Log.info(Log.ENGINE_AUTHORITY, "SplitYear", ed.getName() + ": zones of " + zones.get(0).size() + ".. clubs, "
                + made.size() + " matches from " + opening);
    }

    /**
     * ARG67-15: the clubs of the zoned Nacional split into its zones: the stage's listed {@code members} (data, as
     * printed) place each club of the field in its zone; a field club no zone lists goes to the smallest zone (a
     * substitute for a club outside the world), a listed club not in the field is skipped with a note; a stage with
     * no members deals the clubs in a snake by entry order (placeholder).
     */
    static List<List<Long>> zonesOf(SaveGame game, ForeignLeagues.Split.Stage stage, List<Long> clubs, int zoneCount) {
        List<List<Long>> zones = new ArrayList<>();
        for (int z = 0; z < zoneCount; z++) {
            zones.add(new ArrayList<>());
        }
        List<List<String>> members = stage != null ? stage.members() : List.of();
        if (members.size() != zoneCount) {
            for (int i = 0; i < clubs.size(); i++) {
                int round = i / zoneCount;
                int at = i % zoneCount;
                zones.get(round % 2 == 0 ? at : zoneCount - 1 - at).add(clubs.get(i));
            }
            return zones;
        }
        Map<Long, Integer> zoneOf = new HashMap<>();
        for (int z = 0; z < zoneCount; z++) {
            for (String dataId : members.get(z)) {
                Long id = worldClub(game, dataId);
                if (id == null || !clubs.contains(id)) {
                    Log.info(Log.ENGINE_AUTHORITY, "SplitYear", "zone " + (z + 1) + ": " + dataId
                            + " is not in the field (outside the world or not qualified): skipped");
                } else {
                    zoneOf.put(id, z);
                }
            }
        }
        List<Long> unlisted = new ArrayList<>();
        for (Long c : clubs) { // the field's order inside each zone (the entry order)
            Integer z = zoneOf.get(c);
            if (z != null) {
                zones.get(z).add(c);
            } else {
                unlisted.add(c);
            }
        }
        for (Long c : unlisted) {
            List<Long> smallest = zones.get(0);
            for (List<Long> zone : zones) {
                if (zone.size() < smallest.size()) {
                    smallest = zone;
                }
            }
            smallest.add(c);
        }
        return zones;
    }

    /**
     * ARG67-15: each zone's final places of a zoned Nacional, best first, one list per zone (the stage result the
     * knock-out, ARG67-16, reads); empty before the zones are played.
     */
    public static List<List<Long>> zonePlaces(CompetitionEdition nacional) {
        List<List<Long>> out = new ArrayList<>();
        if (nacional == null || nacional.getSections() == null) {
            return out;
        }
        for (CupSection s : nacional.getSections()) {
            out.add(s.getRows() == null ? List.of() : top(s, s.getClubIds().size()));
        }
        return out;
    }

    /**
     * PACK-ARG67Z: the printed day ({@code MM-dd}) of the {@code i}-th tie of a knock-out stage in {@code year}, when it
     * falls after {@code after} (the career's own zone days may run later than the sourced ones); else {@code fallback}
     */
    private static LocalDate printedDay(ForeignLeagues.Split.Stage st, int i, int year, LocalDate after,
            LocalDate fallback) {
        String d = st != null ? st.dayOf(i) : null;
        if (d == null) {
            return fallback;
        }
        LocalDate day = LocalDate.of(year, Integer.parseInt(d.substring(0, 2)), Integer.parseInt(d.substring(3, 5)));
        return day.isAfter(after) ? day : fallback;
    }

    /** ARG67-16: the tie rule a knock-out stage prints ({@code table} when none) */
    private static String tieOf(ForeignLeagues.Split.Stage st) {
        return st != null && st.tie() != null ? st.tie() : ForeignLeagues.Split.TIE_TABLE;
    }

    /**
     * ARG67-16: the club a printed pairing token names: {@code A1} the first zone's winner, {@code B2} the second
     * zone's runner-up, {@code SF1} the first semi-final's winner; {@code side} 0 is the home club of "X-Y"
     */
    private static Long pairClub(List<CupSection> sections, List<Match> semis, List<LeagueStandingRow> merged,
            String pair, int side, String semiTie) {
        String token = pair.split("-")[side];
        if (token.startsWith("SF")) {
            return knockOutWinner(semis.get(Integer.parseInt(token.substring(2)) - 1), merged, semiTie);
        }
        int zone = Math.min(token.charAt(0) - 'A', sections.size() - 1);
        int place = Integer.parseInt(token.substring(1));
        return top(sections.get(zone), place).get(place - 1);
    }

    /** FIX-KO-TIES: the replay of a drawn knock-out match is the same path with this suffix */
    static final String REPLAY_SUFFIX = "R";

    /**
     * FIX-KO-TIES: the steps of a stage's tie rule, in order: {@code extra-time}, {@code replay}, {@code penalties}
     * joined by {@code +} (kicks from the mark); {@code table}/{@code goals-for} (none) leave a level match to the club
     * higher in the table (placeholder, D30)
     */
    static List<String> tieWords(String tie) {
        List<String> out = new ArrayList<>();
        if (tie != null) {
            for (String w : tie.split("\\+")) {
                String t = w.trim();
                if (ForeignLeagues.Split.TIE_EXTRA_TIME.equals(t) || ForeignLeagues.Split.TIE_REPLAY.equals(t)
                        || ForeignLeagues.Split.TIE_PENALTIES.equals(t)) {
                    out.add(t);
                }
            }
        }
        return out;
    }

    private static boolean level(Match m) {
        return n(m.getHomeGoals()) == n(m.getAwayGoals());
    }

    /**
     * FIX-KO-TIES: plays out a level knock-out match as the stage's tie rule says, once (a settled match is left as it
     * is): extra time through the cup's own extra time, kicks from the mark through the cup's shoot-out (both clubs'
     * sheets; the instant result for the AI and the player alike, as every cup tie). Penalties belong to the stage's
     * data, which prints them only for years that have them.
     *
     * @return true when the rule says a replay and the match is not one already
     */
    static boolean settle(SaveGame game, Match m, String tie, RandomSource random) {
        if (!Boolean.TRUE.equals(m.getIsPlayed()) || m.getHomeGoals() == null || m.getAwayGoals() == null) {
            return false;
        }
        boolean isReplay = m.getBracketPath() != null && m.getBracketPath().endsWith(REPLAY_SUFFIX);
        for (String word : tieWords(tie)) {
            if (!level(m) || m.getShootoutHome() != null) {
                return false;
            }
            if (ForeignLeagues.Split.TIE_EXTRA_TIME.equals(word)) {
                if (!Boolean.TRUE.equals(m.getExtraTime())) {
                    CupBracketManager.playExtraTime(game, m, random);
                }
            } else if (ForeignLeagues.Split.TIE_PENALTIES.equals(word)) {
                PenaltyShootout.record(m, PenaltyShootout.playAfter(game, m, random));
                return false;
            } else if (!isReplay) { // replay
                return true;
            }
        }
        return false;
    }

    /**
     * FIX-KO-TIES: settles {@code m} ({@link #settle}) and, when the rule says a replay, fixes it a week on at the same
     * ground; true when it did
     */
    private static boolean settleOrReplay(SaveGame game, Match m, String tie, RandomSource random, Long competition,
            Long edition, CompetitionEdition nac) {
        if (!settle(game, m, tie, random)) {
            return false;
        }
        LocalDate day = m.getMatchDateTime().toLocalDate().plusDays(7);
        Match r = match(game, m.getHomeClubId(), m.getAwayClubId(), day, competition, edition,
                m.getBracketPath() + REPLAY_SUFFIX);
        r.setVenue(m.getVenue());
        schedule(game, List.of(r));
        nac.setEndDate(day.atTime(23, 0));
        return true;
    }

    /**
     * ARG67-16: the winner of a knock-out match: the club that scored more (extra time included), else the kicks from
     * the mark ({@link #settle}), else the club higher in the table (placeholder, D30). No coin.
     */
    static Long knockOutWinner(Match m, List<LeagueStandingRow> table, String tie) {
        if (level(m) && m.getShootoutHome() != null && m.getShootoutAway() != null
                && !m.getShootoutHome().equals(m.getShootoutAway())) {
            return m.getShootoutHome() > m.getShootoutAway() ? m.getHomeClubId() : m.getAwayClubId();
        }
        return winner(m, table);
    }

    /** ARG67-14: the zoned Nacional's days: zone tables, the semi-final(s), the final, the champion */
    private static void stepZonedNacional(SaveGame game, League primera, CompetitionEdition nac,
            ForeignLeagues.Split split, int year, MessageManager messages, RandomSource random) {
        List<CupSection> sections = nac.getSections();
        List<Match> zone = matches(game, sections, m -> nac.getId().equals(m.getCompetitionEditionId())
                && m.getBracketPath() != null && m.getBracketPath().startsWith(NAC_ZONE));
        zoneTables(game, sections, zone);
        if (zone.isEmpty() || !allPlayed(zone)) {
            return;
        }
        List<LeagueStandingRow> merged = merged(sections);
        Long competition = competitionId(game, nacionalId(primera.getDataId(), year));
        List<Match> ko = matches(game, sections, m -> nac.getId().equals(m.getCompetitionEditionId())
                && m.getBracketPath() != null
                && (m.getBracketPath().startsWith(NAC_SEMI) || m.getBracketPath().startsWith(NAC_FINAL)));
        List<Match> semis = new ArrayList<>();
        Match fin = null;
        Map<String, Match> replays = new HashMap<>();
        for (Match m : ko) {
            String path = m.getBracketPath();
            if (path.endsWith(REPLAY_SUFFIX)) { // FIX-KO-TIES: the replay stands in for the drawn match
                replays.put(path.substring(0, path.length() - 1), m);
            } else if (path.equals(NAC_FINAL)) {
                fin = m;
            } else {
                semis.add(m);
            }
        }
        semis.sort(Comparator.comparing(Match::getBracketPath));
        for (int i = 0; i < semis.size(); i++) {
            semis.set(i, replays.getOrDefault(semis.get(i).getBracketPath(), semis.get(i)));
        }
        if (fin != null) {
            fin = replays.getOrDefault(NAC_FINAL, fin);
        }
        ForeignLeagues.Split.Stage semiStage = split.second(year, ForeignLeagues.Split.SEMI_FINALS);
        boolean two = semiStage != null;
        if (!two) {
            semiStage = split.second(year, ForeignLeagues.Split.SEMI_FINAL);
        }
        boolean one = !two && semiStage != null;
        ForeignLeagues.Split.Stage finalStage = split.second(year, ForeignLeagues.Split.FINAL);
        String semiTie = tieOf(semiStage);
        String finalTie = tieOf(finalStage);
        LocalDate lastZoneDay = lastDay(zone);
        if ((two || one) && semis.isEmpty()) {
            List<Match> made = new ArrayList<>();
            LocalDate day = lastZoneDay.plusDays(7);
            List<String> pairs = !semiStage.pairs().isEmpty() ? semiStage.pairs()
                    : two ? List.of("A1-B2", "B1-A2") : List.of("A2-B1"); // the default shapes when no pairs are printed
            int n = 1;
            for (String p : pairs) {
                Match sm = match(game, pairClub(sections, semis, merged, p, 0, semiTie),
                        pairClub(sections, semis, merged, p, 1, semiTie), day, competition, nac.getId(), NAC_SEMI + n++);
                if (ForeignLeagues.Split.VENUE_NEUTRAL.equals(semiStage.venue())) {
                    sm.setVenue(neutralGround(game, merged, sm.getHomeClubId(), sm.getAwayClubId(), null));
                }
                made.add(sm);
            }
            schedule(game, made);
            return;
        }
        for (Match sm : semis) { // FIX-KO-TIES: a level semi-final is played on as its stage's tie rule says
            if (settleOrReplay(game, sm, semiTie, random, competition, nac.getId(), nac)) {
                return;
            }
        }
        if (!allPlayed(semis)) {
            return;
        }
        if (fin == null) {
            LocalDate when = lastZoneDay.plusDays((two || one) ? 10 : 7);
            String pair = finalStage != null && !finalStage.pairs().isEmpty() ? finalStage.pairs().get(0)
                    : two ? "SF1-SF2" : one ? "A1-SF1" : "A1-B1";
            Long w1 = pairClub(sections, semis, merged, pair, 0, semiTie);
            Long w2 = pairClub(sections, semis, merged, pair, 1, semiTie);
            Match f = match(game, w1, w2, when, competition, nac.getId(), NAC_FINAL);
            if (finalStage == null || ForeignLeagues.Split.VENUE_NEUTRAL.equals(finalStage.venue())
                    || finalStage.venue() == null) {
                f.setVenue(neutralGround(game, merged, w1, w2, null));
            }
            schedule(game, List.of(f));
            nac.setEndDate(when.atTime(23, 0));
            return;
        }
        if (!Boolean.TRUE.equals(fin.getIsPlayed())) {
            return;
        }
        if (settleOrReplay(game, fin, finalTie, random, competition, nac.getId(), nac)) {
            return;
        }
        Long champion = knockOutWinner(fin, merged, finalTie);
        Long runnerUp = champion.equals(fin.getHomeClubId()) ? fin.getAwayClubId() : fin.getHomeClubId();
        List<Long> first = new ArrayList<>(List.of(champion, runnerUp));
        for (Match s : semis) {
            first.add(knockOutWinner(s, merged, semiTie).equals(s.getHomeClubId()) ? s.getAwayClubId() : s.getHomeClubId());
        }
        List<LeagueStandingRow> rows = reorder(merged, first);
        nac.setFinalStandings(rows);
        nac.setChampionsId(champion);
        nac.setRunnersUpId(runnerUp);
        nacionalDecided(game, primera, split.second(), year, rows, messages);
    }

    /** @return the Nacional's edition of {@code year}, or null */
    public static CompetitionEdition nacionalOf(SaveGame game, String league, int year) {
        Competition record = competition(game, nacionalId(league, year));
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

    /**
     * FIX-ARGREV-07 (D31): the name of the tournament the league is playing on {@code today} in a split year (the
     * Metropolitano until the Nacional opens, then the Nacional), or null in a year played as one table. The table,
     * the Home card and the matches then carry the same name.
     */
    public static String playingName(SaveGame game, League league, LocalDate today) {
        if (game == null || league == null || today == null || league.getDataId() == null) {
            return null;
        }
        StageTables.View stage = StageTables.second(game, league, today); // NAC67-19: decided, until the next opens
        if (stage != null) {
            return stage.name();
        }
        int year = today.getYear();
        ForeignLeagues.Split split = ForeignLeagues.split(league.getDataId(), year);
        if (split == null) {
            return null;
        }
        for (Competition c : game.getAllLeagues() != null ? game.getAllLeagues() : List.<Competition>of()) {
            if (c == null || !split.second().equals(c.getDataId()) || c.getEditions() == null) {
                continue; // the Nacional's record, only when the game holds it (a screen never adds one)
            }
            for (CompetitionEdition e : c.getEditions()) {
                if (e != null && e.getStartDate() != null && e.getStartDate().getYear() == year
                        && !today.isBefore(e.getStartDate().toLocalDate())) {
                    return competitionName(game, split.second());
                }
            }
        }
        return metropolitanoOf(game, league.getDataId(), year) != null ? competitionName(game, split.first()) : null;
    }

    /**
     * NAC67-14: the size of the stage the league is playing on {@code today} when it is the Nacional (its own 16 clubs,
     * not the division's 22; NAC67-19: until the next edition opens; NAC67-21: a stage league's latest edition, see
     * {@link StageTables}), else the division's clubs; the Competitions row counts it
     */
    public static int playingSize(SaveGame game, League league, LocalDate today) {
        int all = league != null && league.getLeagueClubs() != null ? league.getLeagueClubs().size() : 0;
        StageTables.View stage = StageTables.of(game, league, today); // NAC67-18/19/21: the stage's own clubs
        if (stage != null) {
            return stage.clubs().size();
        }
        if (game == null || league == null || today == null || league.getDataId() == null) {
            return all;
        }
        ForeignLeagues.Split split = ForeignLeagues.split(league.getDataId(), today.getYear());
        if (split == null) {
            return all;
        }
        for (Competition c : game.getAllLeagues() != null ? game.getAllLeagues() : List.<Competition>of()) {
            if (c == null || !split.second().equals(c.getDataId()) || c.getEditions() == null) {
                continue;
            }
            for (CompetitionEdition e : c.getEditions()) {
                if (e != null && e.getStartDate() != null && e.getStartDate().getYear() == today.getYear()
                        && !today.isBefore(e.getStartDate().toLocalDate()) && !e.getParticipantClubsIds().isEmpty()) {
                    return e.getParticipantClubsIds().size();
                }
            }
        }
        return all;
    }

    /** the game's name of a competition, else the database's; never adds a record (read by the screens) */
    private static String competitionName(SaveGame game, String dataId) {
        for (Competition c : game.getAllLeagues() != null ? game.getAllLeagues() : List.<Competition>of()) {
            if (c != null && dataId.equals(c.getDataId()) && c.getName() != null) {
                return c.getName();
            }
        }
        DatabaseLoader db = DatabaseLoader.getInstance();
        Competition data = db != null ? db.getCompetitionByDataId(dataId) : null;
        return data != null ? data.getName() : null;
    }

    /** @return the Primera's (Metropolitano's) edition of {@code year}, or null */
    public static CompetitionEdition metropolitanoOf(SaveGame game, String league, int year) {
        League primera = Leagues.byDataId(game, league);
        if (primera == null || primera.getEditions() == null) {
            return null;
        }
        for (CompetitionEdition e : primera.getEditions()) {
            if (e != null && e.getStartDate() != null && e.getStartDate().getYear() == year
                    && e.getSections().size() == zones(game, league, year)) {
                return e;
            }
        }
        return null;
    }

    private static List<CupSection> sectionsOf(CompetitionEdition nacional) {
        if (!nacional.getSections().isEmpty()) {
            return nacional.getSections();
        }
        return List.of(new CupSection(1, nacional.getParticipantClubsIds(), 1, 1));
    }

    // ------------------------------------------------------------------------------------------------ helpers

    /** the game's record of the competition (added from the data the first time: it is founded in 1967) */
    static Competition competition(SaveGame game, String dataId) {
        if (dataId == null) {
            return null; // DC-06w: no split that year, no competition
        }
        if (game.getAllLeagues() == null) {
            game.setAllLeagues(new ArrayList<>());
        }
        for (Competition c : game.getAllLeagues()) {
            if (c != null && dataId.equals(c.getDataId())) {
                return c;
            }
        }
        DatabaseLoader db = DatabaseLoader.getInstance();
        Competition data = db != null ? db.getCompetitionByDataId(dataId) : null;
        if (data == null) {
            return null;
        }
        Competition copy = data.copyForGame();
        copy.setEditions(new ArrayList<>()); // the game's own editions only (D17)
        game.getAllLeagues().add(copy);
        return copy;
    }

    private static Long competitionId(SaveGame game, String dataId) {
        Competition c = competition(game, dataId);
        return c != null ? c.getId() : null;
    }

    static Match match(SaveGame game, long home, long away, LocalDate day, Long competitionId, Long editionId,
            String path) {
        Match m = new Match();
        m.setId(game.getIdAllocator().nextId());
        m.setHomeClubId(home);
        m.setAwayClubId(away);
        m.setCompetitionId(competitionId);
        m.setCompetitionEditionId(editionId);
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setBracketPath(path);
        m.setMatchDateTime(day.atTime(SeasonCalendar.KICK_OFF));
        m.setProposeDateTime(m.getMatchDateTime());
        m.setIsProposed(false);
        m.setIsAccepted(true);
        m.setIsPlayed(false);
        return m;
    }

    static void schedule(SaveGame game, List<Match> made) {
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
        clearDays(game, made);
    }

    /** FIX-NAC67-E: why a club's own match was moved for a stage of the split year ({@link Match#getPostponedWhy()}) */
    public static final String WHY_STAGE = "stage";

    /**
     * FIX-NAC67-E (D31): a stage match (a Torneo Regional group, the Nacional) dated on a day one of its clubs already
     * plays another competitive match of another competition (the Liga Cordobesa's Sunday) moves that match to a free
     * day by the rearranging rule ({@link com.rndmodgames.futtoboru.engine.temporal.Postponements#postponeFor}), so no
     * club plays twice a day. A continental tie keeps its day (its own calendar re-fixes around it); friendlies are
     * called off by the clash check.
     */
    static void clearDays(SaveGame game, List<Match> made) {
        LocalDate today = game.getGameDate() != null ? game.getGameDate().toLocalDate() : null;
        if (today == null) {
            return;
        }
        java.util.Set<Long> stage = new java.util.HashSet<>();
        for (Match m : made) {
            stage.add(m.getId());
        }
        for (Match m : made) {
            LocalDate day = m.getMatchDateTime().toLocalDate();
            for (Long id : new Long[] { m.getHomeClubId(), m.getAwayClubId() }) {
                Club c = game.getClubById(id);
                for (Match other : c != null && c.getScheduledMatches() != null ? new ArrayList<>(c.getScheduledMatches())
                        : List.<Match>of()) {
                    if (other == null || stage.contains(other.getId()) || Boolean.TRUE.equals(other.getIsPlayed())
                            || other.getMatchDateTime() == null || !day.equals(other.getMatchDateTime().toLocalDate())
                            || other.getMatchType() == null || other.getMatchType() == Match.FRIENDLY_MATCH
                            || other.isContinental()
                            || (other.getCompetitionId() != null && other.getCompetitionId().equals(m.getCompetitionId()))) {
                        continue;
                    }
                    LocalDate to = com.rndmodgames.futtoboru.engine.temporal.Postponements.postponeFor(game, other,
                            day.isAfter(today) ? day : today, WHY_STAGE); // a later free day, as a match put off
                    Log.info(Log.ENGINE_SCHEDULING, "SplitYear", "Match " + other.getId() + " of " + c.getName()
                            + " moved from " + day + " to " + to + ": a stage match that day (" + m.getBracketPath() + ")");
                }
            }
        }
    }

    /** the matches of the sections' clubs that pass {@code filter}, each once */
    private static List<Match> matches(SaveGame game, List<CupSection> sections,
            java.util.function.Predicate<Match> filter) {
        Map<Long, Match> out = new LinkedHashMap<>();
        for (CupSection s : sections) {
            for (Long id : s.getClubIds()) {
                Club c = game.getClubById(id);
                if (c == null) {
                    continue;
                }
                for (List<Match> list : Arrays.asList(c.getScheduledMatches(), c.getPlayedMatches())) {
                    for (Match m : list != null ? list : List.<Match>of()) {
                        if (m != null && m.getId() != null && filter.test(m)) {
                            out.putIfAbsent(m.getId(), m);
                        }
                    }
                }
            }
        }
        return new ArrayList<>(out.values());
    }

    private static boolean allPlayed(List<Match> list) {
        for (Match m : list) {
            if (!Boolean.TRUE.equals(m.getIsPlayed())) {
                return false;
            }
        }
        return true;
    }

    private static LocalDate lastDay(List<Match> list) {
        LocalDate last = null;
        for (Match m : list) {
            LocalDate d = m.getMatchDateTime().toLocalDate();
            last = last == null || d.isAfter(last) ? d : last;
        }
        return last;
    }

    private static List<CupGroups.Result> played(List<Match> list, List<Long> clubs) {
        List<CupGroups.Result> out = new ArrayList<>();
        for (Match m : list) {
            if (Boolean.TRUE.equals(m.getIsPlayed()) && m.getHomeGoals() != null && m.getAwayGoals() != null
                    && clubs.contains(m.getHomeClubId())) {
                out.add(new CupGroups.Result(m.getHomeClubId(), m.getAwayClubId(), m.getHomeGoals(), m.getAwayGoals()));
            }
        }
        return out;
    }

    private static List<LeagueStandingRow> table(SaveGame game, List<Long> clubs, List<CupGroups.Result> results) {
        Function<Long, String> name = id -> name(game, id);
        return CupGroups.table(clubs, results, POINTS, ORDER, name);
    }

    private static List<Long> top(CupSection s, int n) {
        List<Long> out = new ArrayList<>();
        List<LeagueStandingRow> rows = new ArrayList<>(s.getRows());
        rows.sort(Comparator.comparing(r -> r.getPosition() != null ? r.getPosition() : Integer.MAX_VALUE));
        for (LeagueStandingRow r : rows) {
            if (out.size() < n) {
                out.add(r.getClubId());
            }
        }
        return out;
    }

    /** both zones' rows as one table: points, then goal average, goals scored, club id (the zone tables' order) */
    static List<LeagueStandingRow> merged(List<CupSection> sections) {
        List<LeagueStandingRow> all = new ArrayList<>();
        for (CupSection s : sections) {
            all.addAll(s.getRows());
        }
        all.sort(Comparator.comparingInt((LeagueStandingRow r) -> -n(r.getPoints()))
                .thenComparingDouble(r -> -average(r)).thenComparingInt(r -> -n(r.getGoalsFor()))
                .thenComparing(LeagueStandingRow::getClubId));
        return renumber(all);
    }

    private static List<LeagueStandingRow> reorder(List<LeagueStandingRow> table, List<Long> first) {
        List<LeagueStandingRow> out = new ArrayList<>();
        for (Long id : first) {
            for (LeagueStandingRow r : table) {
                if (id.equals(r.getClubId()) && !out.contains(r)) {
                    out.add(r);
                }
            }
        }
        for (LeagueStandingRow r : table) {
            if (!out.contains(r)) {
                out.add(r);
            }
        }
        return renumber(out);
    }

    private static List<LeagueStandingRow> renumber(List<LeagueStandingRow> rows) {
        List<LeagueStandingRow> out = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            LeagueStandingRow r = rows.get(i);
            out.add(LeagueStandingRow.of(i + 1, r.getClubId(), n(r.getPlayed()), n(r.getWon()), n(r.getDrawn()),
                    n(r.getLost()), n(r.getGoalsFor()), n(r.getGoalsAgainst()), n(r.getPoints())));
        }
        return out;
    }

    private static double average(LeagueStandingRow r) {
        int against = n(r.getGoalsAgainst());
        return against == 0 ? n(r.getGoalsFor()) * 1000.0 : n(r.getGoalsFor()) / (double) against;
    }

    private static int n(Integer v) {
        return v != null ? v : 0;
    }

    /** the winner of a one-match tie; a draw goes to the club higher in the Metropolitano table (placeholder, D30) */
    static Long winner(Match m, List<LeagueStandingRow> table) {
        int h = n(m.getHomeGoals());
        int a = n(m.getAwayGoals());
        if (h != a) {
            return h > a ? m.getHomeClubId() : m.getAwayClubId();
        }
        for (LeagueStandingRow r : table != null ? table : List.<LeagueStandingRow>of()) {
            if (r.getClubId().equals(m.getHomeClubId()) || r.getClubId().equals(m.getAwayClubId())) {
                return r.getClubId();
            }
        }
        return m.getHomeClubId();
    }

    /**
     * The final ground's club's ground (the split block's {@code finalGroundClub}: El Gasometro, San Lorenzo's, in
     * 1967) unless that club plays the final; then the best non-finalist's ground
     */
    private static String neutralGround(SaveGame game, List<LeagueStandingRow> table, Long a, Long b,
            String finalGroundClub) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        Club data = db != null && finalGroundClub != null ? db.getClubByDataId(finalGroundClub) : null;
        Club host = data != null && data.getId() != null ? game.getClubById(data.getId()) : null;
        if (host == null || host.getId().equals(a) || host.getId().equals(b)) {
            host = null;
            for (LeagueStandingRow r : table) {
                if (!r.getClubId().equals(a) && !r.getClubId().equals(b)) {
                    host = game.getClubById(r.getClubId());
                    break;
                }
            }
        }
        return host != null && host.getStadium() != null ? host.getStadium().getDataId() : null;
    }

    private static void resetRows(SaveGame game, League primera) {
        for (Club c : primera.getLeagueClubs()) {
            if (c != null) {
                Leagues.resetTableRow(c);
            }
        }
    }

    private static String name(SaveGame game, Long id) {
        Club c = id != null ? game.getClubById(id) : null;
        return c != null ? c.getName() : String.valueOf(id);
    }

    private static void letter(SaveGame game, MessageManager messages, String title, String text) {
        letter(game, messages, MSG_SPLIT_CHAMPION, title, text);
    }

    private static void letter(SaveGame game, MessageManager messages, String type, String title, String text) {
        if (messages == null) {
            return;
        }
        Message msg = new Message();
        msg.setCategory(MessageCategory.LEAGUE);
        msg.setMessageType(type);
        msg.setPriority(MessagePriority.NORMAL);
        msg.setTitle(title);
        msg.setPlainTextMessage(text);
        msg.setIsRead(false);
        msg.setIsDeleted(false);
        messages.deliverMessage(msg);
    }

    /** the letter that names a split year's champion */
    public static final String MSG_SPLIT_CHAMPION = "SPLIT_CHAMPION";
    /** NAC67-26: the letter that opens a split year's stage for the player's club */
    public static final String MSG_SPLIT_STAGE = "SPLIT_STAGE";
}
