package com.rndmodgames.futtoboru.engine.foreign;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.DetailChange;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Detail;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetailWords;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * LD-11 (D73, docs/design/LEAGUE_DETAIL.md section 3.4): changing a league's detail in a running game. The World tab
 * asks for a change ({@link #request}); it is <b>pending until that league's next season</b> (a season never changes
 * depth halfway) and is then applied on the league's rollover:
 * <ul>
 * <li>a league of the game: when {@code AuthorityManager} makes its next season ({@link #atRollover}, before the LD-10
 * crossing);</li>
 * <li>a background league of the foreign manifest: on the opening day of its next season ({@link #daily}).</li>
 * </ul>
 * Applying writes the league's hand change into the world ({@link WorldOptions#leagueDetailOverrides}, keyed by the
 * league's data id, so {@link LeagueDetail} answers the new detail) and takes its clubs up or down through
 * {@link DetailMaterialiser} ({@code raiseLeague}, {@code raiseToFull}, {@code lowerLeague}). Every change, pending or
 * applied, is a row of the save's {@code detailLedger}.
 */
public final class DetailChanges {

    private DetailChanges() {
    }

    /** a league the World tab lists: its data id, shown name, detail now and its pending change (or null) */
    public record Row(String league, String name, Detail detail, DetailChange pending) {
    }

    // ------------------------------------------------------------------------------------------------ the list

    /** @return the game's leagues (not lapsed), then the manifest's background leagues the game has no league for */
    public static List<Row> rows(SaveGame game) {
        List<Row> out = new ArrayList<>();
        if (game == null) {
            return out;
        }
        List<String> seen = new ArrayList<>();
        for (League l : Leagues.all(game)) {
            String id = l == null || l.isLapsed() ? null : Leagues.dataIdOf(game, l);
            if (id == null || seen.contains(id)) {
                continue;
            }
            seen.add(id);
            String declared = Leagues.declaredIdOf(game, l);
            if (declared != null) {
                seen.add(declared);
            }
            out.add(new Row(id, nameOf(game, id), current(game, id), pending(game, id)));
        }
        for (ForeignLeagueManifest.Entry e : ForeignLeagueManifest.entries()) {
            if (!seen.contains(e.id())) {
                out.add(new Row(e.id(), nameOf(game, e.id()), current(game, e.id()), pending(game, e.id())));
            }
        }
        return out;
    }

    /** @return the league's detail in this game now (LD-03 resolver: preset, then hand changes) */
    public static Detail current(SaveGame game, String league) {
        return LeagueDetail.of(game, league).detail();
    }

    /** @return the league's change waiting for its rollover, or null */
    public static DetailChange pending(SaveGame game, String league) {
        for (DetailChange c : game.getDetailLedger()) {
            if (c.isPending() && c.getLeague().equals(league)) {
                return c;
            }
        }
        return null;
    }

    /** @return the detail one step up ({@code dir} > 0) or down from {@code d}; null past Full or Off */
    public static Detail step(Detail d, int dir) {
        int i = d.ordinal() - Integer.signum(dir); // FULL is first
        Detail[] all = Detail.values();
        return i < 0 || i >= all.length ? null : all[i];
    }

    // ------------------------------------------------------------------------------------------------ asking

    /**
     * Asks for the league to run at {@code to} from its next season. A change already pending for the league is moved
     * to the new target; a target equal to the detail now drops the pending change.
     *
     * @return the pending change, or null when nothing is left pending
     */
    public static DetailChange request(SaveGame game, String league, Detail to, LocalDate today, String by) {
        DetailChange open = pending(game, league);
        Detail now = open != null ? Detail.parse(open.getFrom()) : current(game, league);
        if (to == null || to == now) {
            if (open != null) {
                game.getDetailLedger().remove(open);
            }
            return null;
        }
        if (open != null) {
            open.setTo(to.id());
            return open;
        }
        int season = nextSeason(game, league, today);
        DetailChange c = new DetailChange(league, nameOf(game, league), now.id(), to.id(), season,
                seasonLabel(game, league, season), today, by);
        game.getDetailLedger().add(c);
        return c;
    }

    /**
     * @return the start year of the league's next season: a league of the game, the one after its latest edition
     *         (already made or not, a made season is never changed); a background league, the first season whose
     *         opening is after today
     */
    public static int nextSeason(SaveGame game, String league, LocalDate today) {
        League l = Leagues.byDataId(game, league);
        if (l != null) {
            CompetitionEdition last = latest(l);
            return last != null ? last.getStartDate().getYear() + 1 : today.getYear() + 1;
        }
        ForeignLeagueManifest.Entry e = ForeignLeagueManifest.entry(league);
        if (e == null) {
            return today.getYear() + 1;
        }
        int y = Math.max(e.firstYear(), today.getYear() - 1);
        while (!e.rules().opening(y).isAfter(today)) {
            y++;
        }
        return y;
    }

    /** @return the season's label on the league's calendar ("1890-91", or "1894" for a calendar-year league) */
    public static String seasonLabel(SaveGame game, String league, int year) {
        League l = Leagues.byDataId(game, league);
        if (l != null) {
            CompetitionEdition last = latest(l);
            boolean oneYear = last != null && last.getEndDate() != null
                    && last.getStartDate().getYear() == last.getEndDate().getYear();
            return oneYear ? String.valueOf(year) : Season.label(year);
        }
        ForeignLeagueManifest.Entry e = ForeignLeagueManifest.entry(league);
        return e != null ? e.seasonLabel(year) : Season.label(year);
    }

    /** @return the league's shown name: the game league's, else the manifest's word, else its id in words */
    public static String nameOf(SaveGame game, String league) {
        League l = game != null ? Leagues.byDataId(game, league) : null;
        if (l != null && l.getName() != null) {
            return l.getName();
        }
        ForeignLeagueManifest.Entry e = ForeignLeagueManifest.entry(league);
        if (e != null && e.textKey() != null) {
            String word = LanguageModLoader.getValue(e.textKey());
            if (word != null && !word.equals(e.textKey())) {
                return word;
            }
        }
        return LeagueDetailWords.placeOf(league);
    }

    // ------------------------------------------------------------------------------------------------ applying

    /**
     * The rollover hook of a league of the game, called when its {@code startYear} season is made: its pending change
     * for that season (or an earlier one) is applied, with the league's clubs.
     *
     * @return the changes applied (empty in nearly every rollover)
     */
    public static List<DetailChange> atRollover(SaveGame game, League league, int startYear,
            Supplier<DetailCrossing.Env> env, LocalDate day) {
        if (game == null || league == null || game.getDetailLedger().isEmpty()) {
            return Collections.emptyList();
        }
        String id = Leagues.dataIdOf(game, league);
        DetailChange c = id == null ? null : pending(game, id);
        if (c == null || c.getSeason() > startYear) {
            return Collections.emptyList();
        }
        List<Club> clubs = league.getLeagueClubs() == null ? List.of() : new ArrayList<>(league.getLeagueClubs());
        apply(game, c, env.get(), clubs, day);
        return List.of(c);
    }

    /** the live game's rollover hook: the game's seed and the player's men */
    public static List<DetailChange> atRollover(SaveGame game, League league, int startYear,
            com.rndmodgames.futtoboru.engine.random.RandomSource root, LocalDate day) {
        return atRollover(game, league, startYear, () -> DetailCrossing.Env.live(game, root, day), day);
    }

    /**
     * The day loop's step: a background league (no league of its own in the game) applies its pending change on the
     * opening day of the season it waits for; a league of the game waits for {@link #atRollover}.
     *
     * @return the changes applied today
     */
    public static List<DetailChange> daily(SaveGame game, LocalDate today, Supplier<DetailCrossing.Env> env) {
        if (game == null || today == null || game.getDetailLedger().isEmpty()) {
            return Collections.emptyList();
        }
        List<DetailChange> done = new ArrayList<>();
        DetailCrossing.Env made = null;
        for (DetailChange c : new ArrayList<>(game.getDetailLedger())) {
            if (!c.isPending() || Leagues.byDataId(game, c.getLeague()) != null || !due(c, today)) {
                continue;
            }
            made = made != null ? made : env.get();
            apply(game, c, made, clubsOf(game, c.getLeague(), c.getSeason()), today);
            done.add(c);
        }
        return done;
    }

    /** the live game's step */
    public static List<DetailChange> daily(SaveGame game, LocalDate today,
            com.rndmodgames.futtoboru.engine.random.RandomSource root) {
        return daily(game, today, () -> DetailCrossing.Env.live(game, root, today));
    }

    /**
     * a background league's change is due on its season's opening day (a league outside the manifest: the career's
     * season start, 1 July; 1 January on the calendar year)
     */
    static boolean due(DetailChange c, LocalDate today) {
        ForeignLeagueManifest.Entry e = ForeignLeagueManifest.entry(c.getLeague());
        LocalDate opening = e != null ? e.rules().opening(c.getSeason())
                : com.rndmodgames.futtoboru.engine.contracts.SeasonWindow.startOfSeason(c.getSeason(),
                        java.time.Month.JULY);
        return !today.isBefore(opening);
    }

    /**
     * Applies one change: the league's hand change in the world, then its clubs one step at a time (up: squads, then
     * records; down: records folded, then the dormant pool), and the ledger row is marked applied on {@code day}.
     */
    static void apply(SaveGame game, DetailChange c, DetailCrossing.Env env, List<Club> clubs, LocalDate day) {
        Detail from = Detail.parse(c.getFrom());
        Detail to = Detail.parse(c.getTo());
        Map<String, Detail> overrides = new TreeMap<>(WorldOptions.leagueDetailOverrides(game));
        overrides.put(c.getLeague(), to);
        WorldOptions.recordLeagueDetail(game, WorldOptions.leagueDetail(game), overrides,
                WorldOptions.leagueDetailPlayable(game));
        String season = String.valueOf(c.getSeason());
        if (from != null && to != null && to.stars() > from.stars()) {
            List<Club> real = new ArrayList<>();
            List<String> ids = new ArrayList<>();
            for (Club club : clubs) {
                if (club.getDataId() == null) {
                    continue;
                }
                ids.add(club.getDataId());
                if (club.getId() != null) {
                    real.add(club);
                }
            }
            if (to.canBePlayable()) {
                DetailMaterialiser.raiseToFull(game, env.root(), env.data(), c.getLeague(), season, from, to, real,
                        env.world());
                if (DetailMaterialiser.crossesUp(from, to)) { // clubs with no record yet: their squads at least
                    for (Club club : clubs) {
                        if (club.getId() == null && club.getDataId() != null) {
                            DetailMaterialiser.materialise(game, env.root(), env.data(), c.getLeague(), season,
                                    club.getDataId(), env.world().names().apply(club.getDataId()));
                        }
                    }
                }
            } else {
                DetailMaterialiser.raiseLeague(game, env.root(), env.data(), c.getLeague(), season, from, to, ids,
                        env.world().names());
            }
        } else if (from != null && to != null && to.stars() < from.stars()) {
            List<Club> withIds = new ArrayList<>();
            for (Club club : clubs) {
                if (club.getDataId() != null) {
                    withIds.add(club);
                }
            }
            DetailMaterialiser.lowerLeague(game, c.getLeague(), season, from, to, withIds, env.kept(), env.world());
        }
        c.setApplied(day);
    }

    /** a background league's clubs of a season: the database's records, else a record with the data id and name only */
    static List<Club> clubsOf(SaveGame game, String league, int year) {
        List<Club> out = new ArrayList<>();
        if (ForeignLeagueManifest.entry(league) == null) {
            return out;
        }
        long seed = game.getSeed() != null ? game.getSeed() : 0L;
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        for (String id : ForeignLeagues.season(league, seed, year).clubs()) {
            Club club = db != null ? db.getClubByDataId(id) : null;
            if (club == null) {
                club = new Club();
                club.setDataId(id);
                club.setName(ForeignLeagues.clubName(league, id, year));
            }
            out.add(club);
        }
        return out;
    }

    private static CompetitionEdition latest(League league) {
        CompetitionEdition best = null;
        if (league.getEditions() != null) {
            for (CompetitionEdition e : league.getEditions()) {
                if (e != null && e.getStartDate() != null
                        && (best == null || e.getStartDate().isAfter(best.getStartDate()))) {
                    best = e;
                }
            }
        }
        return best;
    }

    // ------------------------------------------------------------------------------------------------ words

    /** @return "From 1894: Scores (2 stars) to Squads (3 stars)" */
    public static String pendingLine(DetailChange c) {
        return LanguageModLoader.format("ld11_pending_line", c.getSeasonLabel(), words(c.getFrom()), words(c.getTo()));
    }

    /** @return "1 March 1894, Argentine League: Scores (2 stars) to Squads (3 stars), by you" (pending: "from 1894") */
    public static String ledgerLine(DetailChange c) {
        String when = c.isPending() ? LanguageModLoader.format("ld11_ledger_waits", c.getSeasonLabel())
                : com.rndmodgames.localization.GameFormat.longDate(c.getApplied());
        String by = LanguageModLoader.getValue(DetailChange.BY_AUTO.equals(c.getBy()) ? "ld11_by_auto" : "ld11_by_player");
        return LanguageModLoader.format("ld11_ledger_line", when, c.getName(), words(c.getFrom()), words(c.getTo()), by);
    }

    private static String words(String id) {
        Detail d = Detail.parse(id);
        return d == null ? String.valueOf(id) : LeagueDetailWords.detailWithStars(d);
    }
}
