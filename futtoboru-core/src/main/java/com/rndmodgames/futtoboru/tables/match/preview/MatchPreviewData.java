package com.rndmodgames.futtoboru.tables.match.preview;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather;
import com.rndmodgames.futtoboru.engine.team.TeamRatings;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * F-08: the data lookups of the Match Preview, headless (no libGDX) so they are unit tested: the expected eleven in
 * its shape with a rating each, the last results of a side, the kick-off forecast and the kit sprite path.
 */
public final class MatchPreviewData {

    /** Results shown per side. */
    public static final int FORM_LENGTH = 5;

    private MatchPreviewData() {
    }

    /**
     * One place of the expected eleven. {@code player} is null for an empty place; {@code out} says why he cannot
     * play (BUG-02; {@link Availability.Reason#AVAILABLE} when he can).
     */
    public record Line(Position slot, Player player, double rating, Availability.Reason out) {

        /** A place whose man can play. */
        public Line(Position slot, Player player, double rating) {
            this(slot, player, rating, Availability.Reason.AVAILABLE);
        }

        /** @return true when a man is in the place but cannot play (the committee replaces him at kick-off) */
        public boolean unavailable() {
            return player != null && out != Availability.Reason.AVAILABLE;
        }
    }

    /**
     * PT-C01-3: which side the committee thinks the stronger, from its view of the two elevens (STARS-02); UNKNOWN
     * when it has seen nothing of a side.
     */
    public enum Favourite {
        HOME, AWAY, EVEN, UNKNOWN
    }

    /** PT-C01-3: within this share of the stronger side's overall the sides are "evenly matched" (D30: placeholder). */
    public static final double EVEN_MARGIN = 0.03;

    /**
     * PT-C01-3, STARS-02: the four cuts between a side's five strength words (attribute scale, pivot 11; D30:
     * placeholder), also the cuts of its stars ({@code PerceptionStars.onScale}).
     */
    static final double[] STRENGTH_CUTS = { 8.5, 10.5, 12.5, 14.5 };
    private static final String[] STRENGTH_KEYS = { "preview_strength_weak", "preview_strength_ordinary",
            "preview_strength_good", "preview_strength_strong", "preview_strength_great" };

    /** REV88-06: the bundle key for a side's league place: no "9 of 12" before the table has a match in it */
    public static String placeKey(com.rndmodgames.futtoboru.tables.main.HomeDashboard.LeaguePosition place) {
        return place == null ? "preview_place_none" : place.played() <= 0 ? "preview_place_unplayed" : "preview_place";
    }

    /** PT-C01-3: the word for a side's strength ("a weak side" ... "a very strong side"), as a bundle key. */
    public static String strengthKey(double overall) {
        return STRENGTH_KEYS[PerceptionStars.band(overall, STRENGTH_CUTS) - 1];
    }

    /**
     * STARS-02 (D46): how our club sees a side, never its true strength. Our own eleven we know fully (each man's
     * rating in his place, R-04: exact). Another club's is our judges' view of each man ({@code judge}, e.g.
     * {@code ClubJudges.quality}): the mean of their ranges, a man never seen counting the whole scale (so the less
     * seen, the wider the view), the estimate over those seen; unseen when no man was seen. Empty places are left
     * out. Reads the ranges only: no new number, no draw.
     */
    public static Perception.Range sideView(List<Line> eleven, boolean own, Function<Player, Perception.Range> judge) {
        double lo = 0;
        double hi = 0;
        double centre = 0;
        int men = 0;
        int seen = 0;
        for (Line l : eleven) {
            if (l.player() == null) {
                continue;
            }
            men++;
            Perception.Range r = own ? Perception.exact((float) l.rating()) : judge.apply(l.player());
            if (r == null || !r.seen()) {
                lo += Perception.MIN;
                hi += Perception.MAX;
                continue;
            }
            lo += r.lo();
            hi += r.hi();
            centre += r.centre();
            seen++;
        }
        if (seen == 0) {
            return Perception.UNSEEN;
        }
        return Perception.seen((float) (lo / men), (float) (hi / men), (float) (centre / seen));
    }

    /** STARS-02: the stars of a side's view, on the strength words' cuts */
    public static PerceptionStars.Rating sideStars(Perception.Range view) {
        return PerceptionStars.onScale(view, STRENGTH_CUTS);
    }

    /** STARS-02: the word of a side's view ("a good side"), "no opinion" when unseen, as a bundle key */
    public static String sideKey(Perception.Range view) {
        return view != null && view.seen() ? strengthKey(view.centre()) : "perceive_no_opinion";
    }

    /**
     * PT-C01-3, STARS-02: the committee's view of who is stronger, from its views of the sides (their estimates):
     * EVEN within {@link #EVEN_MARGIN}, UNKNOWN when a side was never seen.
     */
    public static Favourite favourite(Perception.Range home, Perception.Range away) {
        if (home == null || away == null || !home.seen() || !away.seen()) {
            return Favourite.UNKNOWN;
        }
        double h = home.centre();
        double a = away.centre();
        double top = Math.max(h, a);
        if (top <= 0 || Math.abs(h - a) <= top * EVEN_MARGIN) {
            return Favourite.EVEN;
        }
        return h > a ? Favourite.HOME : Favourite.AWAY;
    }

    /**
     * REV65-15 (D46): how sure the committee is of its forecast, 1 to 5 (0: it has seen too little of a side to say):
     * the wider of the two views' ranges against the whole scale, so a side seen by few eyes makes a rough guess.
     */
    public static int forecastSure(Perception.Range home, Perception.Range away) {
        if (home == null || away == null || !home.seen() || !away.seen()) {
            return 0;
        }
        double wide = Math.max(home.hi() - home.lo(), away.hi() - away.lo());
        double share = Math.min(1.0, Math.max(0.0, wide / (Perception.MAX - Perception.MIN)));
        return Math.max(1, Math.min(5, 5 - (int) Math.floor(share * 5)));
    }

    /** REV65-15: the bundle key of the words of a forecast's sureness (1 to 5) */
    public static String forecastSureKey(int sure) {
        return "preview_forecast_sure_" + Math.max(1, Math.min(5, sure));
    }

    /** Bundle keys of the kick-off forecast: sky ("Heavy rain") and ground ("ground soft"). */
    public record Forecast(String skyKey, String groundKey) {
    }

    /**
     * BUG-03: the match the preview shows. A {@code chosen} match (a click in the Calendar) while it is not played
     * (a cup tie not drawn yet shows its clubs as undecided); otherwise the club's first playable match: both clubs known, not played, dated today or
     * earlier. Null when there is none.
     */
    public static Match previewMatch(Club club, LocalDate today, Match chosen) {
        if (chosen != null && !Boolean.TRUE.equals(chosen.getIsPlayed())) {
            return chosen;
        }
        if (club == null || club.getScheduledMatches() == null || today == null) {
            return null;
        }
        for (Match m : club.getScheduledMatches()) {
            if (m == null || m.getHomeClubId() == null || m.getAwayClubId() == null
                    || Boolean.TRUE.equals(m.getIsPlayed()) || m.getMatchDateTime() == null) {
                continue;
            }
            // FIX-CLUBMSG (A-01): a drawn tie of a later round, listed by every entrant, is not our match unless we
            // play in it; otherwise the preview would show another club's fixture as the manager's "next match".
            if (!m.getHomeClubId().equals(club.getId()) && !m.getAwayClubId().equals(club.getId())) {
                continue;
            }
            if (!m.getMatchDateTime().toLocalDate().isAfter(today)) {
                return m;
            }
        }
        return null;
    }

    /** BUG-03: true for a match dated after {@code today}: its preview is read-only (no Play, no Watch). */
    public static boolean isFuture(Match match, LocalDate today) {
        return match != null && match.getMatchDateTime() != null && today != null
                && match.getMatchDateTime().toLocalDate().isAfter(today);
    }

    /** The eleven of {@code sheet} in shape order (keeper first) with the rating each has in his place. */
    public static List<Line> eleven(TeamSheet sheet, Club club) {
        List<Line> out = new ArrayList<>();
        if (sheet == null) {
            return out;
        }
        Map<Long, Player> squad = TeamSheets.squadById(club);
        for (int slot = 0; slot < sheet.getShape().slots().size(); slot++) {
            Position pos = sheet.position(slot);
            Player p = squad.get(sheet.getPlayerId(slot));
            out.add(new Line(pos, p, p == null ? 0 : TeamRatings.inSlot(p, pos), TeamSheets.reasonOut(p)));
        }
        return out;
    }

    /** CON-01: true when the men of the expected eleven are on average below the condition pivot ("jaded"). */
    public static boolean jaded(List<Line> eleven, com.rndmodgames.futtoboru.engine.training.TrainingRules rules) {
        List<Player> men = new ArrayList<>();
        for (Line l : eleven) {
            if (l.player() != null) {
                men.add(l.player());
            }
        }
        return com.rndmodgames.futtoboru.engine.training.Training.isJaded(men, rules);
    }

    /** The forecast keys for a kick-off weather. */
    public static Forecast forecast(MatchWeather w) {
        String sky;
        if (w.wetness() >= 0.7) {
            sky = "weather_heavy_rain";
        } else if (w.wetness() >= 0.3) {
            sky = "weather_rain";
        } else if (w.wetness() >= 0.1) {
            sky = "weather_drizzle";
        } else if (w.wetness() >= 0.03) {
            sky = "weather_overcast";
        } else {
            sky = "weather_fair";
        }
        String ground = switch (w.surface()) {
            case DRY -> "weather_ground_firm";
            case WET -> "weather_ground_soft";
            case MUDDY -> "weather_ground_heavy";
            case FROZEN -> "weather_ground_frozen";
        };
        return new Forecast(sky, ground);
    }

    /**
     * The last {@link #FORM_LENGTH} played results of {@code club}, oldest first, as 'W', 'D' or 'L' (played matches
     * with a score only).
     */
    public static List<Character> recentForm(Club club) {
        List<Character> out = new ArrayList<>();
        if (club == null || club.getPlayedMatches() == null || club.getId() == null) {
            return out;
        }
        List<Match> played = new ArrayList<>();
        for (Match m : club.getPlayedMatches()) {
            if (m != null && m.getHomeGoals() != null && m.getAwayGoals() != null && m.getMatchDateTime() != null
                    && (club.getId().equals(m.getHomeClubId()) || club.getId().equals(m.getAwayClubId()))) {
                played.add(m);
            }
        }
        played.sort(Comparator.comparing(Match::getMatchDateTime));
        for (Match m : played.subList(Math.max(0, played.size() - FORM_LENGTH), played.size())) {
            boolean home = club.getId().equals(m.getHomeClubId());
            int mine = home ? m.getHomeGoals() : m.getAwayGoals();
            int theirs = home ? m.getAwayGoals() : m.getHomeGoals();
            out.add(mine > theirs ? 'W' : mine == theirs ? 'D' : 'L');
        }
        return out;
    }

    /** "1888-89" for a date (the season starts in July); ARG-PLAY-2b: "1893" on a calendar-year career. */
    public static String seasonOf(LocalDate date) {
        if (date == null) {
            return null;
        }
        return SeasonWindow.label(date, java.time.Month.JULY); // "1899-00": two digits, no machine locale
    }

    /** Asset path of the club's kit sheet for the date's season, or null for a club without a data id. */
    public static String kitPath(Club club, LocalDate date) {
        if (club == null || club.getDataId() == null || club.getDataId().isBlank() || date == null) {
            return null;
        }
        return "art/match/kits/" + seasonOf(date) + "/" + club.getDataId() + "_1x.png";
    }

    /**
     * The most frequent opaque colour of RGBA8888 pixels (the shirt is the biggest area of a kit sheet), as
     * 0xRRGGBBAA; 0 when there is none.
     */
    public static int dominantColour(int[] rgba8888) {
        Map<Integer, Integer> counts = new HashMap<>();
        int best = 0;
        int bestCount = 0;
        for (int px : rgba8888) {
            if ((px & 0xff) < 0xff) {
                continue;
            }
            int n = counts.merge(px, 1, Integer::sum);
            if (n > bestCount) {
                bestCount = n;
                best = px;
            }
        }
        return best;
    }
}
