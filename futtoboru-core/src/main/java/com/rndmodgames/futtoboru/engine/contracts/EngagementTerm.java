package com.rndmodgames.futtoboru.engine.contracts;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.recruitment.TransferMarkets;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-04 (D73, TRANSFERS_ABROAD 4): how many seasons an engagement runs. The club's market row
 * ({@link TransferMarkets.Market#maxSeasons()}, data {@code contractYears}) sets the longest term of its era: 1 before
 * the multi-season era (every engagement of 1888 to 1963 in England, so play there is unchanged), up to 3 after it.
 * A man's term inside that limit follows his age (no draw, the same rule for the player's club and every AI club,
 * D31): a young or prime man signs for the longest term, a man near the end of his days for one or two seasons.
 * <p>
 * The engagement's {@code season} stays the season running; {@code lastSeason} is the last one it covers. The 1 May
 * rollover moves a man with seasons left on to the next season on the same terms ({@link #carryOn}); only a man in his
 * last season is on the retained list.
 */
public final class EngagementTerm {

    /** From this age a man is offered at most two seasons (placeholder, D30) */
    public static final int SHORTER_FROM_AGE = 29;
    /** From this age a man is offered one season only (placeholder, D30) */
    public static final int ONE_SEASON_FROM_AGE = 31;

    private EngagementTerm() {
    }

    /** @return the longest engagement {@code club} may sign on {@code day}, in seasons (1 before the era allows more) */
    public static int maxSeasons(Club club, LocalDate day) {
        if (day == null) {
            return 1;
        }
        TransferMarkets.Market m = TransferMarkets.forClub(club, day);
        return m != null ? m.maxSeasons() : 1;
    }

    /** @return the seasons a man of {@code age} is offered when the era allows {@code max}: 1 to {@code max} */
    public static int seasonsFor(int age, int max) {
        if (max <= 1 || age >= ONE_SEASON_FROM_AGE) {
            return 1;
        }
        return age >= SHORTER_FROM_AGE ? Math.min(2, max) : max;
    }

    /** @return the seasons {@code club} offers {@code p} on {@code day} (1 before the multi-season era) */
    public static int seasonsFor(Club club, Player p, LocalDate day) {
        int max = maxSeasons(club, day);
        if (max <= 1) {
            return 1;
        }
        int age = p != null && p.getPerson() != null && p.getPerson().getBirthDate() != null
                ? ContractTerms.age(p, day) : 25;
        return seasonsFor(age, max);
    }

    /**
     * Sets the term of a new engagement from its first season: {@code seasons} from {@code c.getSeason()} (1 leaves it a
     * one-season engagement exactly as before TRF-04: no field is written).
     */
    public static void apply(PlayerContract c, int seasons) {
        if (c == null || c.getSeason() == null || seasons <= 1) {
            return;
        }
        c.setTermSeasons(seasons);
        c.setLastSeason(c.getSeason() + seasons - 1);
    }

    /**
     * Sets the term {@code club} gives {@code p} for an engagement signed on {@code day}; an amateur, free to go at any
     * season's end, is engaged for one season.
     */
    public static void apply(PlayerContract c, Club club, Player p, LocalDate day) {
        if (c != null && !c.isAmateur()) {
            apply(c, seasonsFor(club, p, day));
        }
    }

    /**
     * A new game's engagement in a multi-season era: the term {@code club} gives {@code p}, signed in an earlier summer
     * so the squad's engagements do not all end together: the seasons left are 1 to the term, by the man's id (no draw).
     */
    public static void applyStaggered(PlayerContract c, Club club, Player p, LocalDate day) {
        if (c == null || c.isAmateur() || c.getSeason() == null) {
            return;
        }
        int seasons = seasonsFor(club, p, day);
        if (seasons <= 1) {
            return;
        }
        long id = c.getPlayerId() != null ? c.getPlayerId() : 0L;
        int left = 1 + (int) Math.floorMod(id, (long) seasons);
        c.setTermSeasons(seasons);
        c.setLastSeason(c.getSeason() + left - 1);
    }

    /**
     * The seasons offered at the retained list: the secretary's choice ({@code offeredSeasons}) inside the era's limit,
     * else the era's term for him.
     */
    public static int offered(PlayerContract c, Club club, Player p, LocalDate day) {
        if (c != null && c.isAmateur()) {
            return 1;
        }
        int max = maxSeasons(club, day);
        Integer chosen = c != null ? c.getOfferedSeasons() : null;
        if (chosen != null) {
            return Math.max(1, Math.min(max, chosen));
        }
        return seasonsFor(club, p, day);
    }

    /**
     * The rollover for a man with seasons left: his engagement moves on to {@code next} on the same terms (the same
     * object, so nothing else that holds it changes), running from {@code start} to {@code end}.
     */
    public static void carryOn(PlayerContract c, int next, LocalDateTime start, LocalDateTime end) {
        c.setSeason(next);
        c.setStartDate(start);
        c.setEndDate(end);
        c.clearRetainedList();
    }

    /** @return true when {@code c} runs past {@code season} (a multi-season engagement with seasons left) */
    public static boolean runsOn(PlayerContract c, int season) {
        return c != null && c.getSeason() != null && c.getSeason() == season && !c.endsWith(season);
    }

    /** @return the line for a man's term ("1 season left", "3 seasons left") */
    public static String leftLine(PlayerContract c, int running) {
        int left = c != null ? c.seasonsLeft(running) : 1;
        return LanguageModLoader.format(left == 1 ? "trf04_season_left" : "trf04_seasons_left", left);
    }
}
