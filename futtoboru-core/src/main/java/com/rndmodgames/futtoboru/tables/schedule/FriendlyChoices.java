package com.rndmodgames.futtoboru.tables.schedule;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;

/**
 * FC-01d: what the arrange panel offers, as plain data: the club's open Saturdays and the likely opponents (same
 * league first, then nearest by pool region). The ranks are placeholders (D30): the game has no coordinates yet, so
 * "near" is the same region, then the same area, then the same country. Nothing here changes the game.
 */
public final class FriendlyChoices {

    /** How many Saturdays ahead the panel looks (placeholder, D30). */
    public static final int SATURDAYS_AHEAD = 10;

    /** Same pool region. */
    public static final int NEAR = 0;
    /** Same area, other region. */
    public static final int AREA = 1;
    /** Same country. */
    public static final int COUNTRY = 2;
    /** Anywhere else (or unknown). */
    public static final int FAR = 3;

    /** All clubs, only the club's league, or only its region. */
    public enum Filter {
        ALL, LEAGUE, REGION
    }

    /** A likely opponent: the club, whether it plays in the same league and how near it is ({@link #NEAR}..{@link #FAR}). */
    public record Opponent(Club club, boolean sameLeague, int nearness, String region) {
    }

    private FriendlyChoices() {
    }

    /**
     * The next {@link #SATURDAYS_AHEAD} Saturdays that {@code own} could invite on: at least
     * {@link FriendlyArranger#MIN_NOTICE_DAYS} ahead, with no league or cup match (nor a pending offer) for the club.
     */
    public static List<LocalDate> openSaturdays(Club own, LocalDate today) {
        List<LocalDate> days = new ArrayList<>();
        if (own == null || today == null) {
            return days;
        }
        LocalDate day = today.plusDays(FriendlyArranger.MIN_NOTICE_DAYS);
        while (day.getDayOfWeek() != DayOfWeek.SATURDAY) {
            day = day.plusDays(1);
        }
        for (int i = 0; i < SATURDAYS_AHEAD; i++, day = day.plusDays(7)) {
            if (!engaged(own, day)) {
                days.add(day);
            }
        }
        return days;
    }

    private static boolean engaged(Club own, LocalDate day) {
        for (Match m : own.getScheduledMatches()) {
            if (m != null && !Boolean.TRUE.equals(m.getIsPlayed()) && onDay(m, day)
                    && FriendlyArranger.isClubFixture(own, m)) {
                return true;
            }
        }
        for (Match m : own.getProposedMatches()) {
            if (m != null && onDay(m, day)) {
                return true;
            }
        }
        return false;
    }

    private static boolean onDay(Match m, LocalDate day) {
        return m.getMatchDateTime() != null && m.getMatchDateTime().toLocalDate().equals(day);
    }

    /** The clubs of {@code candidates} that pass {@code filter}, same league then nearest first, then by name. */
    public static List<Opponent> opponents(Club own, List<Club> candidates, Filter filter) {
        return opponents(own, candidates, filter, CandidatePools::regionOf);
    }

    /**
     * As above with the region lookup given (tests). FIX-ARG65-POOLS: a club with no pool region is near a club of its
     * own country ({@link #COUNTRY}); when no club is in the club's region the REGION filter shows its country's clubs
     * instead ({@link #regionFallsBack} tells the screen to say so).
     */
    public static List<Opponent> opponents(Club own, List<Club> candidates, Filter filter,
            Function<Club, PoolRegion> regionOf) {
        List<Opponent> out = new ArrayList<>();
        if (own == null || candidates == null) {
            return out;
        }
        PoolRegion mine = regionOf.apply(own);
        List<Opponent> country = new ArrayList<>();
        for (Club club : candidates) {
            if (club == null || club == own) {
                continue;
            }
            PoolRegion theirs = regionOf.apply(club);
            Opponent o = new Opponent(club, sameLeague(own, club), nearness(own, club, mine, theirs),
                    theirs != null ? theirs.name() : null);
            if (filter == Filter.REGION && o.nearness() <= COUNTRY) {
                country.add(o);
            }
            if (filter == Filter.LEAGUE && !o.sameLeague() || filter == Filter.REGION && o.nearness() != NEAR) {
                continue;
            }
            out.add(o);
        }
        if (filter == Filter.REGION && out.isEmpty()) {
            out.addAll(country); // FIX-ARG65-POOLS: no club in the region: the country's
        }
        out.sort(Comparator.comparing((Opponent o) -> !o.sameLeague()).thenComparingInt(Opponent::nearness)
                .thenComparing(o -> o.club().getName() != null ? o.club().getName() : ""));
        return out;
    }

    /** @return true when the REGION filter finds no club in the club's region and shows its country's clubs instead */
    public static boolean regionFallsBack(Club own, List<Club> candidates) {
        return regionFallsBack(own, candidates, CandidatePools::regionOf);
    }

    /** As above with the region lookup given (tests). */
    public static boolean regionFallsBack(Club own, List<Club> candidates, Function<Club, PoolRegion> regionOf) {
        if (own == null || candidates == null) {
            return false;
        }
        PoolRegion mine = regionOf.apply(own);
        for (Club club : candidates) {
            if (club != null && club != own && nearness(own, club, mine, regionOf.apply(club)) == NEAR) {
                return false;
            }
        }
        return !opponents(own, candidates, Filter.REGION, regionOf).isEmpty();
    }

    private static boolean sameLeague(Club a, Club b) {
        return a.getCurrentLeague() != null && a.getCurrentLeague() == b.getCurrentLeague();
    }

    /** As {@link #nearness(PoolRegion, PoolRegion)}; a club with no region: its country's (FIX-ARG65-POOLS). */
    static int nearness(Club own, Club club, PoolRegion mine, PoolRegion theirs) {
        if (mine != null && theirs != null) {
            return nearness(mine, theirs);
        }
        String a = countryOf(own, mine);
        String b = countryOf(club, theirs);
        return a != null && a.equals(b) ? COUNTRY : FAR;
    }

    private static String countryOf(Club club, PoolRegion region) {
        if (region != null && region.country() != null) {
            return region.country();
        }
        return club != null && club.getCountry() != null ? club.getCountry().getDataId() : null;
    }

    static int nearness(PoolRegion mine, PoolRegion theirs) {
        if (mine == null || theirs == null) {
            return FAR;
        }
        if (mine.dataId().equals(theirs.dataId())) {
            return NEAR;
        }
        if (mine.area() != null && mine.area().equals(theirs.area())) {
            return AREA;
        }
        return mine.country() != null && mine.country().equals(theirs.country()) ? COUNTRY : FAR;
    }
}
