package com.rndmodgames.futtoboru.engine.club;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.Ladder;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * MGR-02 (D73, docs/design/MANAGER_CAREER.md §2.4, §3, §5): a club's rung on the role ladder on a date, and who holds
 * each power there. Reads MGR-01's {@link Ladder} ({@code roles/ladder.json}).
 *
 * <ul>
 * <li>The date a club reaches a rung: its own sourced date when the data has one ({@link Ladder#clubFrom}); else the
 * country's first date plus a seeded per-club delay, bigger clubs earlier ({@link #sizeBand}: the ground; mean lag
 * {@link #MEAN_LAG_YEARS} at the middle band, placeholder D30). The base {@code secretary} rung has no delay.</li>
 * <li>Historical: sourced dates are exact. Living: they move a little, up to {@link #LIVING_JITTER_MONTHS} months
 * either way (seeded). Sandbox: free, a world option {@code rung:<club>} sets any rung on any date; without it the club
 * follows the Living dates.</li>
 * <li>A club never holds a higher rung before a lower one; the rung of a club whose country has no ladder row, or
 * before the country's first date, is {@code secretary} (every club has a top post).</li>
 * <li>{@link #holderOf}: the rung's holder of the power; where the rung leaves it club by club (the {@code or} of
 * {@code select} on the secretary-manager rung), the club's sourced choice, else a seeded per-club pick.</li>
 * </ul>
 * Draw-free apart from {@code fork("mgr:rung:<club>")} (sub-streams per rung and power), so the same seed gives the
 * same dates on every run. FIX-STARTPOST: the size is the club's ground, not its stature: the New Game card reads it
 * before any club has a stature, and the game reads the same number, so the card names the post the game gives. MGR-03b
 * latches the rung on the club
 * ({@link Club#getRung}, {@link TopPost}): once set, {@link #rungOf} never reads lower, so a club never steps back.
 */
public final class ClubRoles {

    /** placeholder (D30): the mean years a club without a sourced date lags behind its country's first date */
    public static final double MEAN_LAG_YEARS = 10;
    /** placeholder (D30): lag factor by size band 1 (smallest ground) .. 5 (biggest); bigger clubs earlier */
    static final double[] BAND_FACTOR = { 1.5, 1.25, 1.0, 0.75, 0.5 };
    /** placeholder (D30): the ground capacities between the size bands (ClubStature's ground scale, 2,000 to 20,000) */
    static final int[] GROUND_CUTS = { 2000, 6500, 11000, 15500 };
    /** the size band of a club whose ground is unknown: the middle */
    static final int MIDDLE_BAND = 3;
    /** placeholder (D30): how far Living moves a sourced date, in months either way */
    public static final int LIVING_JITTER_MONTHS = 24;
    /** placeholder (D30): the chance a club-by-club power falls to the top post when nothing is sourced */
    static final double TOP_POST_CHANCE = 0.5;
    /** Sandbox world-option prefix: {@code rung:<club>} = the rung the player set for that club */
    public static final String SANDBOX_RUNG_KEY = "rung:";
    /** the base rung */
    public static final String BASE = "secretary";
    /** the top rung (MGR-07: a manager's club engages a secretary for the paperwork) */
    public static final String MANAGER = "manager";

    private final Ladder ladder;
    private final WorldMode mode;
    private final Map<String, String> world;
    private final RandomSource root;

    public ClubRoles(Ladder ladder, WorldMode mode, Map<String, String> world, RandomSource root) {
        this.ladder = ladder;
        this.mode = mode != null ? mode : WorldMode.DEFAULT;
        this.world = world != null ? world : Collections.<String, String>emptyMap();
        this.root = root;
    }

    /** @return true for the {@code manager} rung */
    public static boolean isManager(String rung) {
        return MANAGER.equals(rung);
    }

    /** @return the ladder these roles read (MGR-03: the rung's dated label) */
    public Ladder ladder() {
        return ladder;
    }

    /** @return the roles of this game: the loaded ladder, its world mode and options, its random root */
    public static ClubRoles of(SaveGame game, RandomSource root) {
        return new ClubRoles(Ladder.of(DatabaseLoader.getInstance().getGameData()), WorldOptions.worldMode(game),
                game != null ? game.getWorld() : null, root);
    }

    /**
     * @return the club's rung on the date: {@code secretary}, {@code secretary-manager} or {@code manager}; never below
     *         the club's latched rung (a Sandbox override aside)
     */
    public String rungOf(Club club, LocalDate date) {
        if (mode == WorldMode.SANDBOX) {
            String set = world.get(SANDBOX_RUNG_KEY + key(club));
            if (set != null && Ladder.RUNGS.contains(set)) {
                return set;
            }
        }
        if (DatabaseLoader.getInstance().isSecretaryRun(club.getDataId(), date)) {
            return BASE; // CLUB-NOMGR: the pack says this club is run by its secretary and committee
        }
        String best = BASE;
        for (String rung : Ladder.RUNGS) {
            LocalDate from = rungFrom(club, rung);
            if (from != null && !from.isAfter(date)) {
                best = rung;
            }
        }
        // MGR-03b: a club that has latched a rung (TopPost) never reads a lower one
        String latched = club.getRung();
        if (latched != null && Ladder.RUNGS.indexOf(latched) > Ladder.RUNGS.indexOf(best)) {
            return latched;
        }
        return best;
    }

    /**
     * @return the date the club reaches the rung (in this world mode), or null when its country never has the rung;
     *         never before the club's date for a lower rung
     */
    public LocalDate rungFrom(Club club, String rung) {
        String country = country(club);
        if (country == null) {
            return null;
        }
        LocalDate floor = null;
        LocalDate date = null;
        for (String r : Ladder.RUNGS) {
            date = ownDate(club, country, r);
            if (date != null && floor != null && date.isBefore(floor)) {
                date = floor;
            }
            if (r.equals(rung)) {
                return date;
            }
            if (date != null) {
                floor = date;
            }
        }
        return null;
    }

    /** The rung's date for this club before the rank-order floor. */
    private LocalDate ownDate(Club club, String country, String rung) {
        LocalDate countryFrom = ladder.rungFrom(country, rung);
        if (countryFrom == null) {
            return null;
        }
        String key = key(club);
        LocalDate sourced = ladder.clubFrom(country, key, rung);
        RandomSource rng = root.fork("mgr:rung:" + key).fork(rung);
        if (sourced != null) {
            if (mode == WorldMode.HISTORICAL) {
                return sourced;
            }
            return sourced.plusMonths(rng.fork("living").nextInt(-LIVING_JITTER_MONTHS, LIVING_JITTER_MONTHS + 1));
        }
        if (BASE.equals(rung)) {
            return countryFrom;
        }
        double years = 2 * MEAN_LAG_YEARS * BAND_FACTOR[sizeBand(club) - 1] * rng.fork("delay").nextDouble();
        return countryFrom.plusDays(Math.round(years * 365.25));
    }

    /**
     * FIX-STARTPOST: the club's size for its rung delay, 1..5, from its ground's capacity (the middle band when it has
     * none). Data the New Game card and the game share, so both read the same date.
     */
    public static int sizeBand(Club club) {
        Integer capacity = club.getStadium() != null ? club.getStadium().getCapacity() : null;
        if (capacity == null || capacity <= 0) {
            return MIDDLE_BAND;
        }
        int band = 1;
        for (int cut : GROUND_CUTS) {
            if (capacity >= cut) {
                band++;
            }
        }
        return band;
    }

    /** @return who holds the power at the club on the date (a {@link Ladder#HOLDERS} id), or null when unknown */
    public String holderOf(Club club, String power, LocalDate date) {
        String rung = rungOf(club, date);
        Ladder.Power p = ladder.power(rung, power);
        if (p == null) {
            return null;
        }
        if (p.or() == null) {
            return p.holder();
        }
        String country = country(club);
        String sourced = "select".equals(power) && country != null ? ladder.clubSelect(country, key(club)) : null;
        if (sourced != null && (sourced.equals(p.holder()) || sourced.equals(p.or()))) {
            return sourced;
        }
        boolean top = root.fork("mgr:rung:" + key(club)).fork("power:" + rung + ":" + power)
                .nextDouble() < TOP_POST_CHANCE;
        String topSide = "top-post".equals(p.or()) ? p.or() : p.holder();
        String other = topSide.equals(p.or()) ? p.holder() : p.or();
        return top ? topSide : other;
    }

    /** @return the club's ladder country (its data id), or null */
    private static String country(Club club) {
        return club.getCountry() != null ? club.getCountry().getDataId() : null;
    }

    /** @return the club's stable key: its data id, else its runtime id */
    static String key(Club club) {
        return club.getDataId() != null ? club.getDataId() : String.valueOf(club.getId());
    }
}
