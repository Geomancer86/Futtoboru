package com.rndmodgames.futtoboru.engine.temporal;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.cup.NeutralVenues;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * POST-01: a frozen or flooded ground postpones the match. On the morning of a match day each fixture's ground is
 * looked at under the day's own seeded weather ({@link MatchWeather}, the same draw the match would be played on):
 * a frozen ground or a waterlogged one may be unfit, decided on its own stream
 * {@code root.fork("postpone:" + date + ":" + ground)} so every match on that ground and day shares the verdict and
 * the played matches' weather and results do not move. Real postponement lists are never read (D17).
 *
 * <p>Who calls it off: the home club's committee in the morning, or the referee on the day (a draw). What follows,
 * every club alike (the AI clubs and the player's, D31):
 * <ul>
 * <li>a League match is rearranged by the League's rule (placeholder, D30): the first Monday-Thursday or Saturday at
 * least {@link #NOTICE_DAYS} ahead, not a cup day of the calendar, on which both clubs are free and rested (no match the
 * day before or after), before the league closes; no rested day: any free day; none at all: the first free day
 * after the closing (the fixture is never lost, so every pair still meets twice; the season's edition then ends on
 * that day);</li>
 * <li>a cup tie is played on the next day both clubs are free (not a Sunday), before the next round when it can;</li>
 * <li>a friendly is cancelled.</li>
 * </ul>
 * No gate is taken on the day (the match is not played; tickets sold for it stand for the new day). A match the
 * weather has already put off {@link #MAX_POSTPONEMENTS} times is played whatever the ground. The player's club gets a
 * letter with the why line whenever it is one of the two clubs, at home or away.
 */
public final class Postponements {

    public static final String MSG_POSTPONED = "MATCH_POSTPONED";

    /** placeholder (D30): share of frozen grounds found unfit. */
    static final double FROST_UNFIT = 0.5;
    /** placeholder (D30): share of waterlogged grounds found unfit. */
    static final double FLOOD_UNFIT = 0.3;
    /** placeholder (D30): share of call-offs made by the home committee in the morning (else the referee on the day). */
    static final double CLUB_CALLS = 0.6;
    /** WEATHER-01 placeholder (D30): a ground with drains and cover is found unfit this share as often. */
    static final double DRAINED_UNFIT = 0.5;
    /** placeholder (D30): the League's rule gives this many days' notice of a rearranged match. */
    static final int NOTICE_DAYS = 2;
    /** placeholder (D30): a cup tie is replayed within this many days. */
    static final int CUP_WINDOW_DAYS = 14;
    /** placeholder (D30): after this many postponements the match is played on whatever ground. */
    static final int MAX_POSTPONEMENTS = 2;

    /** What made the ground unfit. */
    public enum Cause {
        FROST("frost"), FLOOD("flood");

        public final String id;

        Cause(String id) {
            this.id = id;
        }
    }

    /** A ground found unfit: why, and whether the home committee or the referee said so. */
    public record CallOff(Cause cause, boolean byReferee, boolean hardFrost) {

        public CallOff(Cause cause, boolean byReferee) {
            this(cause, byReferee, false);
        }
    }

    /** placeholder (D30): the winter share of frozen grounds before the era multiplier (MatchWeather's 10 %). */
    static final double WINTER_FROST_SHARE = 0.10;

    /** FROST-01: the era's frost multiplier on a date (weather.frostShare, 1 when the era sets none); tests stub it. */
    static volatile java.util.function.ToDoubleFunction<LocalDate> frostShare = EraRules::frostShare;

    /** A match put off today: the match, why, and its new date (null: a friendly, cancelled). */
    public record Postponed(Match match, CallOff callOff, LocalDate from, LocalDateTime newDate) {
    }

    private Postponements() {
    }

    /**
     * The verdict on {@code ground} on {@code date} under its seeded weather, null when it is fit. Only a frozen or a
     * waterlogged ground can be called off.
     */
    public static CallOff calledOff(RandomSource root, LocalDate date, String ground) {
        return calledOff(root, date, ground, 1.0);
    }

    /** WEATHER-01: the same verdict with the ground's unfit odds scaled (drainage: {@link #DRAINED_UNFIT}); 1 changes nothing. */
    public static CallOff calledOff(RandomSource root, LocalDate date, String ground, double unfitFactor) {
        if (root == null || date == null || ground == null) {
            return null;
        }
        Ground g = groundOn(root, date, ground);
        CallOff c = verdict(g.weather(), root.fork("postpone:" + date + ":" + ground), unfitFactor);
        return c != null && g.hardFrost() && c.cause() == Cause.FROST ? new CallOff(c.cause(), c.byReferee(), true) : c;
    }

    /** The ground's weather on a date with FROST-01's hard-winter freeze applied, and whether that freeze made it. */
    record Ground(MatchWeather weather, boolean hardFrost) {
    }

    /**
     * TR-3a: the weather of {@code ground} on {@code date} as the day's matches and calls-off see it (FROST-01's extra
     * frosts in a hard winter included), so the training ground freezes on the days the match grounds do.
     */
    public static MatchWeather weatherOn(RandomSource root, LocalDate date, String ground) {
        return groundOn(root, date, ground).weather();
    }

    static Ground groundOn(RandomSource root, LocalDate date, String ground) {
        MatchWeather weather = MatchWeather.of(root, date, ground);
        double share = frostShare.applyAsDouble(date);
        boolean hard = false;
        if (share > 1.0 && weather.surface() != Surface.FROZEN && isWinter(date)) {
            // FROST-01: a hard winter freezes the extra grounds on a stream of its own, so every date outside the
            // window (share 1) draws exactly as before and no played match's weather moves
            double extra = Math.min(1.0, WINTER_FROST_SHARE * (share - 1.0) / (1.0 - WINTER_FROST_SHARE));
            if (root.fork("hardfrost:" + date + ":" + ground).nextDouble() < extra) {
                weather = new MatchWeather(Surface.FROZEN, PitchConditions.DRY);
                hard = true;
            }
        } else if (share > 1.0 && weather.surface() == Surface.FROZEN) {
            hard = true;
        }
        return new Ground(weather, hard);
    }

    /** ARG-PLAY-2b: the deep winter of the career's hemisphere ({@link Climate}: June to August in Argentina) */
    private static boolean isWinter(LocalDate d) {
        return Climate.isDeepWinter(d);
    }

    /** The verdict for a known weather, drawing from {@code rng}. */
    static CallOff verdict(MatchWeather weather, RandomSource rng) {
        return verdict(weather, rng, 1.0);
    }

    /** WEATHER-01: what can make a ground unfit: frost on a frozen one, flood on a waterlogged one; null for the rest. */
    static Cause causeOf(MatchWeather weather) {
        if (weather.surface() == Surface.FROZEN) {
            return Cause.FROST;
        }
        return weather.surface() == Surface.MUDDY && weather.wetness() >= PitchConditions.WATERLOGGED ? Cause.FLOOD
                : null;
    }

    static CallOff verdict(MatchWeather weather, RandomSource rng, double unfitFactor) {
        Cause cause = causeOf(weather);
        if (cause == null) {
            return null;
        }
        double unfit = (cause == Cause.FROST ? FROST_UNFIT : FLOOD_UNFIT) * unfitFactor;
        if (rng.nextDouble() >= unfit) {
            return null;
        }
        return new CallOff(cause, rng.nextDouble() >= CLUB_CALLS);
    }

    /** The ground key a match is played on (the key {@link MatchWeather} draws from). */
    static String groundOf(Match match, Club home) {
        return NeutralVenues.isNeutral(match) ? match.getVenue() : MatchWeather.groundOf(home);
    }

    /**
     * The morning of {@code today}: every match of the day whose ground is unfit is put off, rearranged or cancelled;
     * the player's club gets its letters.
     *
     * @param letters where the player's letters go (null: none)
     * @return the matches put off today, in match id order
     */
    public static List<Postponed> daily(SaveGame game, LocalDate today, RandomSource root, Consumer<Message> letters) {
        List<Postponed> out = new ArrayList<>();
        if (game == null || today == null || root == null || game.getAllClubs() == null) {
            return out;
        }
        for (Match match : todaysMatches(game, today)) {
            Club home = game.getClubById(match.getHomeClubId());
            Club away = game.getClubById(match.getAwayClubId());
            if (home == null || away == null) {
                continue;
            }
            int before = match.getPostponements() != null ? match.getPostponements() : 0;
            if (before >= MAX_POSTPONEMENTS) {
                continue;
            }
            boolean cup = match.getMatchType() != null && match.getMatchType() == Match.CUP_MATCH;
            Club me = game.getCurrentClub();
            if (letters != null && me != null && me.getId().equals(home.getId()) && !NeutralVenues.isNeutral(match)
                    && !(cup && cupCannotWait(game, match, today))) {
                // WEATHER-01: the player's own ground is frozen or waterlogged: the secretary makes the call
                Ground g = groundOn(root, today, groundOf(match, home));
                Cause cause = causeOf(g.weather());
                if (cause != null) {
                    GroundCalls.open(game, match, home, away, cause, g.hardFrost() && cause == Cause.FROST, today,
                            letters);
                    continue;
                }
            }
            CallOff callOff = calledOff(root, today, groundOf(match, home), drainFactor(match, home));
            if (callOff == null) {
                continue;
            }
            if (match.getMatchType() != null && match.getMatchType() == Match.CUP_MATCH
                    && cupCannotWait(game, match, today)) {
                Log.info(Log.ENGINE_SCHEDULING, "Postponements", home.getName() + " v " + away.getName() + " on "
                        + today + ": ground unfit (" + callOff.cause().id + ") but played, the next round cannot wait");
                continue;
            }
            Postponed p = putOff(game, match, home, away, callOff, today, before);
            out.add(p);
            Log.info(Log.ENGINE_SCHEDULING, "Postponements", home.getName() + " v " + away.getName() + " on " + today
                    + " called off (" + callOff.cause().id + (callOff.byReferee() ? ", referee" : ", home club")
                    + ") -> " + (p.newDate() != null ? p.newDate().toLocalDate() : "cancelled"));
            Club mine = game.getCurrentClub();
            if (letters != null && mine != null && (mine == home || mine == away
                    || mine.getId().equals(home.getId()) || mine.getId().equals(away.getId()))) {
                letters.accept(letter(game, p, home, away));
            }
        }
        return out;
    }

    /** ASM-23b: why a league match was put off while the players are on strike ({@link Match#getPostponedWhy()}). */
    public static final String STRIKE_WHY = "strike";
    public static final String MSG_STRIKE = "MATCH_STRIKE";

    /**
     * ASM-23b: while the players of a country are on strike ({@link com.rndmodgames.futtoboru.engine.era.Consequences#strikeCountries})
     * each League match of its clubs due today is put off by the League's rearranging rule, at most the row's
     * {@code strikeCap} times per match (then it is played: the fixture is never lost). Every club alike (D31); the
     * player's club gets a letter with the why when it is one of the two.
     *
     * @return the matches put off today
     */
    public static List<Match> strikeDaily(SaveGame game, LocalDate today, Consumer<Message> letters) {
        List<Match> out = new ArrayList<>();
        if (game == null || today == null || game.getAllClubs() == null) {
            return out;
        }
        java.util.Set<String> countries = com.rndmodgames.futtoboru.engine.era.Consequences.strikeCountries(game, today);
        if (countries.isEmpty()) {
            return out;
        }
        for (Match match : todaysMatches(game, today)) {
            Club home = game.getClubById(match.getHomeClubId());
            Club away = game.getClubById(match.getAwayClubId());
            String country = home == null || home.getCountry() == null ? null : home.getCountry().getDataId();
            if (away == null || match.getMatchType() == null || match.getMatchType() != Match.LEAGUE_MATCH
                    || country == null || !countries.contains(country)) {
                continue;
            }
            int before = match.getPostponements() != null ? match.getPostponements() : 0;
            if (before >= com.rndmodgames.futtoboru.engine.era.Consequences.strikeCap(country, today)) {
                continue;
            }
            LocalDateTime from = match.getMatchDateTime();
            LocalDate day = postponeFor(game, match, today, STRIKE_WHY);
            if (day == null) {
                continue;
            }
            out.add(match);
            Club mine = game.getCurrentClub();
            if (letters != null && mine != null && (mine.getId().equals(home.getId()) || mine.getId().equals(away.getId()))) {
                Message m = new Message();
                m.setCategory(MessageCategory.MATCH);
                m.setMessageType(MSG_STRIKE);
                m.setPriority(MessagePriority.NORMAL);
                m.setTitle(LanguageModLoader.format("msg_postponed_title", name(home), name(away),
                        GameFormat.mediumDate(from.toLocalDate())));
                m.setPlainTextMessage(LanguageModLoader.getValue("asm23b_strike_why") + "\n\n"
                        + LanguageModLoader.format("msg_postponed_league", GameFormat.weekdayDate(day)));
                m.setIsRead(false);
                m.setIsDeleted(false);
                letters.accept(m);
            }
        }
        return out;
    }

    /** WEATHER-01: the factor on a home ground's unfit odds: {@link #DRAINED_UNFIT} with drains and cover, else 1. */
    static double drainFactor(Match match, Club home) {
        return !NeutralVenues.isNeutral(match) && com.rndmodgames.futtoboru.engine.grounds.GroundWorks.built(home,
                com.rndmodgames.futtoboru.engine.grounds.GroundWorks.DRAINAGE) ? DRAINED_UNFIT : 1.0;
    }

    /** The day's unplayed matches with both clubs known, each once, in id order. */
    static List<Match> todaysMatches(SaveGame game, LocalDate today) {
        Map<Long, Match> found = new LinkedHashMap<>();
        for (Club club : game.getAllClubs()) {
            if (club == null || club.getScheduledMatches() == null) {
                continue;
            }
            for (Match m : club.getScheduledMatches()) {
                if (m != null && m.getId() != null && !Boolean.TRUE.equals(m.getIsPlayed())
                        && m.getMatchDateTime() != null && m.getMatchDateTime().toLocalDate().equals(today)
                        && m.getHomeClubId() != null && m.getAwayClubId() != null) {
                    found.putIfAbsent(m.getId(), m);
                }
            }
        }
        List<Match> list = new ArrayList<>(found.values());
        list.sort(Comparator.comparing(Match::getId));
        return list;
    }

    static Postponed putOff(SaveGame game, Match match, Club home, Club away, CallOff callOff, LocalDate today,
            int before) {
        LocalDateTime from = match.getMatchDateTime();
        if (match.getMatchType() == null || match.getMatchType() == Match.FRIENDLY_MATCH) {
            home.getScheduledMatches().remove(match);
            away.getScheduledMatches().remove(match);
            // FIN-OD (D31): a friendly called off is not played again: its takings are handed back
            com.rndmodgames.futtoboru.engine.finances.GateRefund.refund(match, home, away);
            return new Postponed(match, callOff, today, null);
        }
        LocalDate day = match.getMatchType() == Match.LEAGUE_MATCH ? leagueDate(game, match, today)
                : cupDate(game, match, today);
        LocalDateTime newDate = day.atTime(from.toLocalTime());
        if (match.getPostponedFrom() == null) {
            match.setPostponedFrom(from);
        }
        match.setPostponements(before + 1);
        match.setPostponedWhy(callOff.cause().id);
        match.setMatchDateTime(newDate);
        if (match.getMatchType() == Match.LEAGUE_MATCH) {
            stretchSeason(game, match, from, newDate);
        }
        return new Postponed(match, callOff, today, newDate);
    }

    /**
     * W-10b: a League or cup match put off for a reason that is not the weather (a death at a club, see
     * {@code Hazards}); the same rearranging rule as a frozen ground. A friendly is not touched.
     *
     * @param why the reason, kept in {@link Match#getPostponedWhy()} (for example "bereavement")
     * @return the new day, or null when the match was not put off (played, a friendly, or no type)
     */
    public static LocalDate postponeFor(SaveGame game, Match match, LocalDate today, String why) {
        if (game == null || match == null || match.getMatchDateTime() == null || Boolean.TRUE.equals(match.getIsPlayed())
                || match.getMatchType() == null || match.getMatchType() == Match.FRIENDLY_MATCH) {
            return null;
        }
        LocalDateTime from = match.getMatchDateTime();
        LocalDate day = match.getMatchType() == Match.LEAGUE_MATCH ? leagueDate(game, match, today)
                : cupDate(game, match, today);
        LocalDateTime newDate = day.atTime(from.toLocalTime());
        if (match.getPostponedFrom() == null) {
            match.setPostponedFrom(from);
        }
        match.setPostponements((match.getPostponements() != null ? match.getPostponements() : 0) + 1);
        match.setPostponedWhy(why);
        match.setMatchDateTime(newDate);
        if (match.getMatchType() == Match.LEAGUE_MATCH) {
            stretchSeason(game, match, from, newDate);
        }
        return day;
    }

    /**
     * FIX-RED: a League match rearranged after its season's closing (no free day before it) still belongs to that
     * season: the edition's end moves to the new day, so the season's table, its fixture count and the edition's
     * matches all keep it (it used to fall outside the edition: the season counted one match short).
     */
    static void stretchSeason(SaveGame game, Match match, LocalDateTime from, LocalDateTime newDate) {
        if (game.getMainAuthority() == null || game.getMainAuthority().getLeagues() == null || from == null) {
            return;
        }
        for (com.rndmodgames.futtoboru.data.League league : com.rndmodgames.futtoboru.engine.season.Leagues.all(game)) {
            if (league == null || league.getEditions() == null || !lists(league, match.getHomeClubId())
                    || !lists(league, match.getAwayClubId())) {
                continue;
            }
            for (com.rndmodgames.futtoboru.data.CompetitionEdition e : league.getEditions()) {
                if (e != null && e.getStartDate() != null && e.getEndDate() != null && !from.isBefore(e.getStartDate())
                        && !from.isAfter(e.getEndDate()) && newDate.isAfter(e.getEndDate())) {
                    e.setEndDate(newDate.toLocalDate().atTime(23, 59));
                    Log.info(Log.ENGINE_SCHEDULING, "Postponements", league.getName() + ": season stretched to "
                            + newDate.toLocalDate() + " for rearranged match " + match.getId());
                }
            }
        }
    }

    private static boolean lists(com.rndmodgames.futtoboru.data.League league, Long clubId) {
        if (league.getLeagueClubs() == null || clubId == null) {
            return false;
        }
        for (Club c : league.getLeagueClubs()) {
            if (c != null && clubId.equals(c.getId())) {
                return true;
            }
        }
        return false;
    }

    /** True on a day the League's rule allows a rearranged match: Monday to Thursday or Saturday. */
    static boolean leagueWeekday(LocalDate d) {
        DayOfWeek w = d.getDayOfWeek();
        return w != DayOfWeek.FRIDAY && w != DayOfWeek.SUNDAY;
    }

    /**
     * FIX-APRIL-WINDOW: the calendar of the season a match is played in: an April match belongs to the season still
     * being played (forDate would send it to the next season, whose closing is a year away).
     */
    static SeasonCalendar seasonOfMatch(Match match, LocalDate today) {
        return SeasonCalendar.forSeason(SeasonCalendar.playedSeasonOf(
                match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : today),
                SeasonCalendar.activeCountry());
    }

    /**
     * The League's rule (placeholder, D30): the first allowed day from {@code today + NOTICE_DAYS} to the closing on
     * which both clubs are free and rested; else free; else the first free day after the closing.
     */
    public static LocalDate leagueDate(SaveGame game, Match match, LocalDate today) {
        SeasonCalendar calendar = seasonOfMatch(match, today);
        LocalDate closing = calendar.leagueClosing();
        Set<LocalDate> blocked = calendar.leagueBlockedDates();
        LocalDate first = today.plusDays(NOTICE_DAYS);
        for (boolean rested : new boolean[] { true, false }) {
            for (LocalDate d = first; !d.isAfter(closing); d = d.plusDays(1)) {
                if (leagueWeekday(d) && !blocked.contains(d) && free(game, match, d, rested)) {
                    return d;
                }
            }
        }
        LocalDate d = closing.isBefore(first) ? first : closing.plusDays(1);
        while (!leagueWeekday(d) || !free(game, match, d, false)) {
            d = d.plusDays(1); // the first free day after the closing
        }
        Log.warn(Log.ENGINE_SCHEDULING, "Postponements", "No free day before the closing for match " + match.getId()
                + "; rearranged for " + d);
        return d;
    }

    /**
     * A cup tie: the next day both clubs are free (not a Sunday) within {@link #CUP_WINDOW_DAYS}, before the next
     * round's tie when one is dated; else the first free day.
     */
    public static LocalDate cupDate(SaveGame game, Match tie, LocalDate today) {
        LocalDate next = nextRoundDay(game, tie);
        LocalDate fallback = null;
        for (int i = 1; i <= CUP_WINDOW_DAYS; i++) {
            LocalDate d = today.plusDays(i);
            if (d.getDayOfWeek() == DayOfWeek.SUNDAY || !free(game, tie, d, false)) {
                continue;
            }
            if (next == null || d.isBefore(next)) {
                return d;
            }
            if (fallback == null) {
                fallback = d;
            }
        }
        if (fallback != null) {
            return fallback;
        }
        LocalDate d = today.plusDays(CUP_WINDOW_DAYS + 1);
        while (d.getDayOfWeek() == DayOfWeek.SUNDAY || !free(game, tie, d, false)) {
            d = d.plusDays(1);
        }
        return d;
    }

    /**
     * The date of the tie the winner goes on to (null when none is dated). A replay's winner goes on through the tie
     * it replays (ECS-CAREER2: the next round names the first tie as its parent, never the replay).
     */
    static LocalDate nextRoundDay(SaveGame game, Match tie) {
        Set<Long> ids = new java.util.HashSet<>();
        for (Match m = tie; m != null && m.getId() != null && ids.add(m.getId()); ) {
            boolean replay = com.rndmodgames.futtoboru.engine.cup.CupBracketManager.isFollowUp(m); // C2-10: or a second leg
            m = replay && m.getParentMatch1Id() != null ? matchOf(game, m, m.getParentMatch1Id()) : null;
        }
        for (Club club : game.getAllClubs()) {
            if (club == null || club.getScheduledMatches() == null) {
                continue;
            }
            for (Match m : club.getScheduledMatches()) {
                if (m != null && m.getMatchDateTime() != null && !Boolean.TRUE.equals(m.getIsPlayed())
                        && !ids.contains(m.getId())
                        && !com.rndmodgames.futtoboru.engine.cup.CupBracketManager.isFollowUp(m) // a replay of the tie
                        && (ids.contains(m.getParentMatch1Id()) || ids.contains(m.getParentMatch2Id()))) {
                    return m.getMatchDateTime().toLocalDate();
                }
            }
        }
        return null;
    }

    /** The match {@code id} among the matches of the clubs of {@code tie} (a replay is between the same clubs). */
    private static Match matchOf(SaveGame game, Match tie, Long id) {
        for (Long clubId : new Long[] { tie.getHomeClubId(), tie.getAwayClubId() }) {
            Club c = game.getClubById(clubId);
            if (c == null) {
                continue;
            }
            for (List<Match> list : java.util.Arrays.asList(c.getPlayedMatches(), c.getScheduledMatches())) {
                for (Match m : list != null ? list : List.<Match>of()) {
                    if (m != null && id.equals(m.getId())) {
                        return m;
                    }
                }
            }
        }
        return null;
    }

    /**
     * ECS-CAREER2 (placeholder rule, D30): a cup tie with no free day left before the next round is played on the day
     * whatever the ground (the next round, drawn or to be drawn, cannot wait for it).
     */
    static boolean cupCannotWait(SaveGame game, Match tie, LocalDate today) {
        LocalDate next = nextRoundDay(game, tie);
        return next != null && !cupDate(game, tie, today).isBefore(next);
    }

    /** Both clubs have no other match that day (and, when {@code rested}, none the day before or after). */
    static boolean free(SaveGame game, Match match, LocalDate d, boolean rested) {
        for (Long id : new Long[] { match.getHomeClubId(), match.getAwayClubId() }) {
            if (!SeasonCalendar.isFree(game, id, d)) {
                return false;
            }
            if (rested && (!SeasonCalendar.isFree(game, id, d.minusDays(1))
                    || !SeasonCalendar.isFree(game, id, d.plusDays(1)))) {
                return false;
            }
        }
        return true;
    }

    /** The player's letter: why the ground was unfit, who called it off, the new date or the cancellation. */
    static Message letter(SaveGame game, Postponed p, Club home, Club away) {
        Match match = p.match();
        String ground = groundName(game, match, home);
        String why = LanguageModLoader.format(whyKey(p.callOff()), ground, name(home));
        String what;
        if (p.newDate() == null) {
            what = LanguageModLoader.getValue("msg_postponed_friendly");
        } else if (match.getMatchType() == Match.LEAGUE_MATCH) {
            what = LanguageModLoader.format("msg_postponed_league", GameFormat.weekdayDate(p.newDate().toLocalDate()));
        } else {
            what = LanguageModLoader.format("msg_postponed_cup", GameFormat.weekdayDate(p.newDate().toLocalDate()));
        }
        Message m = new Message();
        m.setCategory(MessageCategory.MATCH);
        m.setMessageType(MSG_POSTPONED);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("msg_postponed_title", name(home), name(away),
                GameFormat.mediumDate(p.from())));
        if (p.callOff().hardFrost()) {
            why += " " + LanguageModLoader.getValue("msg_postponed_hard_frost");
        }
        m.setPlainTextMessage(why + "\n\n" + what + "\n\n" + LanguageModLoader.getValue("msg_postponed_gate"));
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    static String whyKey(CallOff c) {
        if (c.cause() == Cause.FROST) {
            return c.byReferee() ? "msg_postponed_frost_referee" : "msg_postponed_frost_club";
        }
        return c.byReferee() ? "msg_postponed_flood_referee" : "msg_postponed_flood_club";
    }

    private static String name(Club c) {
        return c.getName() != null ? c.getName() : String.valueOf(c.getId());
    }

    private static String groundName(SaveGame game, Match match, Club home) {
        Stadium s = NeutralVenues.isNeutral(match) ? NeutralVenues.stadiumOf(match, game) : home.getStadium();
        if (s != null && s.getName() != null) {
            return s.getName();
        }
        return LanguageModLoader.format("msg_postponed_ground_of", name(home));
    }
}
