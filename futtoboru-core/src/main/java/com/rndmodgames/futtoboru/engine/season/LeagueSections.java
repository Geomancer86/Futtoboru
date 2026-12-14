package com.rndmodgames.futtoboru.engine.season;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.era.FormatProposal;
import com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * RS-01 (producer 7 Dec): a league division played in regional sections, all from data. A season's data edition may
 * hold {@code sections} ({@code [{id, name, clubs}]}: every participant in one) and a {@code sectionOutcome}
 * ({@code champion}: {@code play-off} = the section winners meet for the division's title; {@code sections} = each
 * section's winner is its own). Each section is its own home-and-away round robin and its own table; the division's
 * season is over when every section has played out (and the play-off, if any, is won). The same path for every
 * club, AI and player alike (D31). Third Division North/South will be data in the same shape.
 * <p>
 * The sections live on the season's {@link CompetitionEdition} ({@link CompetitionEdition#getSections()}, named),
 * so a save carries them with the edition; a season whose data edition has no sections is one table, as before.
 */
public final class LeagueSections {

    /** the section winners meet for the division's title */
    public static final String PLAY_OFF = "play-off";
    /** each section's winner is its own champion; the edition's champion is the first section's */
    public static final String OWN = "sections";
    /** placeholder (D30): days from the last section match to the play-off (the next Saturday at least this far on) */
    static final int PLAY_OFF_GAP_DAYS = 2;
    /** placeholder (D30): a drawn play-off is replayed the Saturday after */
    static final int REPLAY_GAP_DAYS = 7;
    /** an edition this far from a season's opening is not that season's */
    private static final long SAME_SEASON_DAYS = 150;

    private LeagueSections() {
    }

    /** One section as the data writes it. */
    public record Spec(String id, String name, List<String> clubs) {
    }

    /** A division's sections and its champion rule (null rule: each section's own). */
    public record Plan(List<Spec> sections, String champion) {
        public boolean splits() {
            return sections.size() > 1;
        }
    }

    private static final Plan NONE = new Plan(List.of(), null);

    /** The plan of an edition's {@code sections} and {@code sectionOutcome} JSON (either may be null). */
    public static Plan parse(JsonValue sections, JsonValue outcome) {
        List<Spec> out = new ArrayList<>();
        if (sections != null && sections.isArray()) {
            for (JsonValue s = sections.child; s != null; s = s.next) {
                List<String> clubs = new ArrayList<>();
                JsonValue cs = s.get("clubs");
                for (JsonValue c = cs != null ? cs.child : null; c != null; c = c.next) {
                    clubs.add(c.asString());
                }
                out.add(new Spec(s.getString("id", null), s.getString("name", null), clubs));
            }
        }
        String champion = outcome != null ? outcome.getString("champion", null) : null;
        return new Plan(out, champion);
    }

    /** The plan of one data edition (its references resolved through the aliases). */
    public static Plan of(DataRecord edition) {
        if (edition == null) {
            return NONE;
        }
        Plan raw = parse(edition.raw("sections"), edition.raw("sectionOutcome"));
        List<Spec> resolved = new ArrayList<>();
        for (int i = 0; i < raw.sections().size(); i++) {
            Spec s = raw.sections().get(i);
            List<String> ids = edition.refs("sections[" + i + "].clubs");
            resolved.add(new Spec(s.id(), s.name(), ids.isEmpty() ? s.clubs() : ids));
        }
        return new Plan(resolved, raw.champion());
    }

    /** The plan of the league's data edition for the season that opens on {@code seasonStart} (none: no plan). */
    public static Plan forSeason(DatabaseLoader db, League league, LocalDate seasonStart) {
        if (db == null || league == null || league.getDataId() == null || seasonStart == null) {
            return NONE;
        }
        GameData data = db.getGameData();
        String label = SeasonCalendar.forDate(seasonStart, league.getCountryDataId()).label();
        DataRecord season = data != null ? data.get(GameData.SEASON, label) : null;
        if (season == null) {
            return NONE;
        }
        for (DataRecord e : season.children()) {
            if (league.getDataId().equals(e.ref("competition"))) {
                return of(e);
            }
        }
        return NONE;
    }

    /**
     * ASM-17b: the plan a passed format row gives the league's season starting in {@code year} (a body voted its
     * sections): the league's clubs dealt in a snake over the row's sections, the champion by a play-off for two
     * sections, each section's own for more. Null when no row covers the season (the data's plan holds); an empty
     * plan (one table) when the row has a single section.
     */
    public static Plan fromFormat(SaveGame game, League league, int year) {
        FormatProposal.Proposal row = league == null || league.getDataId() == null ? null
                : FormatProposal.row(game, league.getDataId(), year);
        if (row == null || league.getLeagueClubs() == null) {
            return null;
        }
        int n = row.sections();
        if (n < 2) {
            return NONE;
        }
        List<List<String>> deal = new ArrayList<>();
        for (int k = 0; k < n; k++) {
            deal.add(new ArrayList<>());
        }
        int i = 0;
        for (Club c : league.getLeagueClubs()) {
            if (c == null || c.getDataId() == null) {
                continue;
            }
            int at = i % n;
            deal.get((i / n) % 2 == 0 ? at : n - 1 - at).add(c.getDataId()); // the snake: 1 A, 2 B, 3 B, 4 A...
            i++;
        }
        List<Spec> specs = new ArrayList<>();
        for (int k = 0; k < n; k++) {
            specs.add(new Spec("format-" + (k + 1), null, deal.get(k)));
        }
        return new Plan(specs, n == 2 ? PLAY_OFF : OWN);
    }

    /**
     * FIX-NAC67-H: the plan a league's dated format ({@link LeagueFormat}) gives a season that has no data sections:
     * the league's clubs dealt in a snake over the stage's zones (as {@link #fromFormat}: placeholder, D30, the real
     * zone lists are the data edition's {@code sections}), a play-off for two zones, each zone's own for more.
     */
    public static Plan fromStage(League league, LeagueFormat.Stage stage) {
        if (league == null || stage == null || !stage.zones() || league.getLeagueClubs() == null) {
            return NONE;
        }
        int n = stage.groups();
        List<List<String>> deal = new ArrayList<>();
        for (int k = 0; k < n; k++) {
            deal.add(new ArrayList<>());
        }
        int i = 0;
        for (Club c : league.getLeagueClubs()) {
            if (c == null || c.getDataId() == null) {
                continue;
            }
            int at = i % n;
            deal.get((i / n) % 2 == 0 ? at : n - 1 - at).add(c.getDataId());
            i++;
        }
        List<Spec> specs = new ArrayList<>();
        for (int k = 0; k < n; k++) {
            specs.add(new Spec("stage-" + (k + 1), null, deal.get(k)));
        }
        return new Plan(specs, n == 2 ? PLAY_OFF : OWN);
    }

    /**
     * Puts the plan's sections on the edition, each with the league's clubs it names (a club not in the league is
     * left out, a section left with fewer than two clubs is dropped). Fewer than two sections: the edition stays one
     * table.
     *
     * @return true when the edition is now in sections
     */
    public static boolean attach(CompetitionEdition edition, League league, Plan plan) {
        if (edition == null || league == null || plan == null || !plan.splits() || league.getLeagueClubs() == null) {
            return false;
        }
        List<CupSection> made = new ArrayList<>();
        for (Spec spec : plan.sections()) {
            List<Long> ids = new ArrayList<>();
            for (String dataId : spec.clubs()) {
                for (Club c : league.getLeagueClubs()) {
                    if (c != null && c.getId() != null && dataId != null && dataId.equals(c.getDataId())
                            && !ids.contains(c.getId())) {
                        ids.add(c.getId());
                    }
                }
            }
            if (ids.size() >= 2) {
                CupSection s = new CupSection(made.size() + 1, ids, 2, 1);
                s.setDataId(spec.id());
                s.setName(spec.name());
                made.add(s);
            }
        }
        if (made.size() < 2) {
            return false;
        }
        edition.setSections(made);
        edition.setSectionChampionRule(plan.champion());
        edition.setSectionPlayOffMatchId(null);
        return true;
    }

    /** The league's edition for the season opening on {@code seasonStart}: the open edition nearest that day. */
    public static CompetitionEdition editionFor(League league, LocalDateTime seasonStart) {
        if (league == null || league.getEditions() == null || seasonStart == null) {
            return null;
        }
        CompetitionEdition best = null;
        long bestGap = Long.MAX_VALUE;
        for (CompetitionEdition e : league.getEditions()) {
            if (e == null || e.getStartDate() == null || !e.getFinalStandings().isEmpty()) {
                continue;
            }
            long gap = Math.abs(ChronoUnit.DAYS.between(e.getStartDate().toLocalDate(), seasonStart.toLocalDate()));
            if (gap <= SAME_SEASON_DAYS && gap < bestGap) {
                best = e;
                bestGap = gap;
            }
        }
        return best;
    }

    /**
     * The season being played: the first edition with no final table yet that has started by {@code now} (the
     * edition the season's completion closes), or null.
     */
    public static CompetitionEdition playing(League league, LocalDateTime now) {
        if (league == null || league.getEditions() == null) {
            return null;
        }
        for (CompetitionEdition e : league.getEditions()) {
            if (e == null || !e.getFinalStandings().isEmpty()) {
                continue;
            }
            if (e.getStartDate() == null || now == null || !e.getStartDate().isAfter(now)) {
                return e;
            }
        }
        return null;
    }

    /** The sections of the season being played (empty: one table). */
    public static List<CupSection> sections(League league, LocalDateTime now) {
        CompetitionEdition e = playing(league, now);
        return e == null || e.getSections().size() < 2 ? List.of() : e.getSections();
    }

    /** The league's clubs of each section, in section order (empty: one table). */
    public static List<List<Club>> groups(League league, LocalDateTime now) {
        List<List<Club>> out = new ArrayList<>();
        for (CupSection s : sections(league, now)) {
            out.add(clubsOf(league, s));
        }
        return out;
    }

    /** The league's clubs a section holds, in the section's order. */
    public static List<Club> clubsOf(League league, CupSection section) {
        List<Club> out = new ArrayList<>();
        if (league == null || league.getLeagueClubs() == null || section == null) {
            return out;
        }
        for (Long id : section.getClubIds()) {
            for (Club c : league.getLeagueClubs()) {
                if (c != null && id.equals(c.getId()) && !out.contains(c)) {
                    out.add(c);
                }
            }
        }
        return out;
    }

    /** A view of one section as a league of its own (same ids, rules and country; its clubs only): its table. */
    public static League part(League league, List<Club> clubs) {
        League view = new League();
        view.setId(league.getId());
        view.setDataId(league.getDataId());
        view.setName(league.getName());
        view.setLevel(league.getLevel());
        view.setCountryDataId(league.getCountryDataId());
        view.setRules(league.getRules());
        view.setLeagueClubs(new ArrayList<>(clubs));
        return view;
    }

    /** FIX-ARGREV-07b: the club's own section as a league of its own, with the section's printed name. */
    public record Zone(League view, String name) {
    }

    /**
     * FIX-ARGREV-07b: the section of a division in sections that holds {@code club} on {@code now} (its table is the
     * one place, target and result strip count in), or null for an unsectioned league or a club in none.
     */
    public static Zone zoneOf(League league, Club club, LocalDateTime now) {
        if (league == null || club == null || club.getId() == null) {
            return null;
        }
        // before the season's first day the edition has not started: the one nearest the day is the one coming
        CompetitionEdition e = playing(league, now) != null ? playing(league, now) : editionFor(league, now);
        if (e == null || e.getSections().size() < 2) {
            return null;
        }
        for (CupSection s : e.getSections()) {
            List<Club> clubs = clubsOf(league, s);
            for (Club c : clubs) {
                if (club.getId().equals(c.getId())) {
                    return new Zone(part(league, clubs), nameOf(s));
                }
            }
        }
        return null;
    }

    /**
     * REV-NAC67: the club's place and the table's size when the final order {@code ordered} (zones one after the other)
     * belongs to an edition in sections: the place within its own section and the section's size; else the order's own.
     */
    public static int[] placeInSection(CompetitionEdition e, List<Long> ordered, Long clubId) {
        int overall = ordered.indexOf(clubId) + 1;
        if (e == null || clubId == null || e.getSections() == null || e.getSections().size() < 2 || overall <= 0) {
            return new int[] { overall, ordered.size() };
        }
        for (CupSection s : e.getSections()) {
            if (s.getClubIds().contains(clubId)) {
                int place = 0;
                for (Long id : ordered) {
                    if (s.getClubIds().contains(id)) {
                        place++;
                    }
                    if (clubId.equals(id)) {
                        break;
                    }
                }
                return new int[] { place, s.getClubIds().size() };
            }
        }
        return new int[] { overall, ordered.size() };
    }

    /** A section's printed name, else "Zone A", "Zone B" by its number. */
    public static String nameOf(CupSection s) {
        return s.getName() != null ? s.getName()
                : com.rndmodgames.localization.LanguageModLoader.format("league_section_name",
                        String.valueOf((char) ('A' + Math.max(0, Math.min(25, s.getNumber() - 1)))));
    }

    /** The section views of the season being played (empty: one table). */
    public static List<League> parts(League league, LocalDateTime now) {
        List<League> out = new ArrayList<>();
        for (List<Club> g : groups(league, now)) {
            out.add(part(league, g));
        }
        return out;
    }

    /** The final order of a division in sections: each section's table in turn (empty: one table). */
    public static List<Club> finalOrder(League league, LocalDateTime now, LeagueStandingsManager manager) {
        List<Club> out = new ArrayList<>();
        for (League p : parts(league, now)) {
            out.addAll(manager.calculateStandings(p));
        }
        return out;
    }

    /** Keeps each section's final table on its section (the history shows the sections as they ended). */
    public static void keepTables(League league, LocalDateTime now, LeagueStandingsManager manager) {
        for (CupSection s : sections(league, now)) {
            List<Club> table = manager.calculateStandings(part(league, clubsOf(league, s)));
            List<LeagueStandingRow> rows = new ArrayList<>();
            for (int i = 0; i < table.size(); i++) {
                rows.add(LeagueStandingRow.of(i + 1, table.get(i)));
            }
            s.setRows(rows);
        }
    }

    /** The winner of each section by its table now (null for an empty section). */
    static List<Club> winners(League league, LocalDateTime now, LeagueStandingsManager manager) {
        List<Club> out = new ArrayList<>();
        for (League p : parts(league, now)) {
            List<Club> t = manager.calculateStandings(p);
            out.add(t.isEmpty() ? null : t.get(0));
        }
        return out;
    }

    /**
     * Called each day before the division's completion check: while every section has played out but the play-off
     * between the section winners ({@link #PLAY_OFF}) is not won, the season waits; the play-off is scheduled (and a
     * drawn one replayed) here, on the next Saturday after the last match (placeholder dates, D30).
     *
     * @return true while the division's season must wait for its play-off
     */
    public static boolean waitsForPlayOff(SaveGame game, League league, LeagueStandingsManager manager) {
        if (game == null || league == null) {
            return false;
        }
        LocalDateTime now = game.getGameDate();
        CompetitionEdition e = playing(league, now);
        if (e == null || e.getSections().size() < 2 || !PLAY_OFF.equals(e.getSectionChampionRule())) {
            return false;
        }
        if (!manager.isLeagueComplete(league, now, Leagues.competitionIdOf(game, league))) {
            return false; // the sections are still playing: the ordinary check says not complete
        }
        List<Club> winners = winners(league, now, manager);
        if (winners.size() < 2 || winners.get(0) == null || winners.get(1) == null) {
            return false;
        }
        Match last = find(game, e.getSectionPlayOffMatchId(), winners);
        if (last != null && Boolean.TRUE.equals(last.getIsPlayed()) && winnerOf(last) != null) {
            return false; // won: the season completes
        }
        if (last == null || Boolean.TRUE.equals(last.getIsPlayed())) { // none yet, or a draw to replay
            LocalDate from = now.toLocalDate().plusDays(last == null ? PLAY_OFF_GAP_DAYS : REPLAY_GAP_DAYS);
            LocalDate day = from.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));
            Match m = new Match();
            m.setId(game.getIdAllocator().nextId());
            m.setMatchType(Match.CUP_MATCH);
            m.setTestMatch(true); // a one-off decider, not a cup tie (the period's word for a play-off)
            m.setHomeClubId(winners.get(0).getId()); // the first section's winner's ground (placeholder, D30)
            m.setAwayClubId(winners.get(1).getId());
            m.setMatchDateTime(day.atTime(SeasonCalendar.KICK_OFF));
            m.setIsProposed(false);
            m.setIsAccepted(true);
            m.setIsPlayed(false);
            for (Club c : List.of(winners.get(0), winners.get(1))) {
                if (c.getScheduledMatches() == null) {
                    c.setScheduledMatches(new ArrayList<>());
                }
                c.getScheduledMatches().add(m);
            }
            e.setSectionPlayOffMatchId(m.getId());
        }
        return true;
    }

    /**
     * The division's champion and runner-up of the season being played when its sections decide them: the play-off
     * winner and loser ({@link #PLAY_OFF}), else the first and second sections' winners. Null when the division is
     * one table.
     */
    public static Club[] champions(SaveGame game, League league, LeagueStandingsManager manager) {
        if (game == null || league == null) {
            return null;
        }
        LocalDateTime now = game.getGameDate();
        CompetitionEdition e = playing(league, now);
        if (e == null || e.getSections().size() < 2) {
            return null;
        }
        List<Club> winners = winners(league, now, manager);
        if (winners.size() < 2) {
            return null;
        }
        if (PLAY_OFF.equals(e.getSectionChampionRule())) {
            Match m = find(game, e.getSectionPlayOffMatchId(), winners);
            Long won = m != null ? winnerOf(m) : null;
            if (won != null) {
                Club a = winners.get(0);
                Club b = winners.get(1);
                return won.equals(a.getId()) ? new Club[] { a, b } : new Club[] { b, a };
            }
        }
        return new Club[] { winners.get(0), winners.get(1) };
    }

    private static Long winnerOf(Match m) {
        if (m == null || m.getHomeGoals() == null || m.getAwayGoals() == null) {
            return null;
        }
        int h = m.getHomeGoals();
        int a = m.getAwayGoals();
        return h > a ? m.getHomeClubId() : a > h ? m.getAwayClubId() : null;
    }

    private static Match find(SaveGame game, Long matchId, List<Club> clubs) {
        if (matchId == null) {
            return null;
        }
        for (Club c : clubs) {
            if (c == null) {
                continue;
            }
            for (List<Match> list : List.of(nn(c.getScheduledMatches()), nn(c.getPlayedMatches()))) {
                for (Match m : list) {
                    if (m != null && matchId.equals(m.getId())) {
                        return m;
                    }
                }
            }
        }
        return null;
    }

    private static List<Match> nn(List<Match> l) {
        return l == null ? List.of() : l;
    }
}
