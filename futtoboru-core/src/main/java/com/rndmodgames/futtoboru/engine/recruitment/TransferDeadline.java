package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.MonthDay;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.era.PostwarRules;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.team.TeamSelector;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-06 (D73, docs/design/TRANSFERS_ABROAD.md 5.3): the transfer deadline. The era parameter
 * {@code league.transferDeadline} (MM-DD, empty = none; the Football League's from 1965-66, event
 * {@code league-1965-transfer-deadline}) is read for a competition through the scoped read {@link EraRules#at(LocalDate,
 * String, String)}, so it reaches only the competitions its event names (the League and its family; never a cup or a
 * friendly). A man whose latest registration with his club was signed after the deadline of the running season may
 * not play in that competition this season: the team sheet at kick-off leaves him out and fills his place (every
 * club alike, D31), the editor names him with a why line, and AI clubs stop buying once their league's deadline has
 * passed. Before the event no competition has a deadline and nothing changes (no draw, no pick moves).
 */
public final class TransferDeadline {

    private static final Map<EraProfile, Map<String, Map<LocalDate, Optional<MonthDay>>>> CACHE =
            new ConcurrentHashMap<>();

    private TransferDeadline() {
    }

    /** The deadline's day of the year in {@code competition} (a data id) on {@code day}, or null for none. */
    static MonthDay monthDay(String competition, LocalDate day) {
        if (competition == null || day == null) {
            return null; // a friendly: no competition rule reaches it
        }
        EraProfile profile = EraRules.profile();
        return CACHE.computeIfAbsent(profile, p -> new ConcurrentHashMap<>())
                .computeIfAbsent(competition, c -> new ConcurrentHashMap<>())
                .computeIfAbsent(day, d -> Optional.ofNullable(
                        PostwarRules.transferDeadline(EraRules.at(d, null, competition))))
                .orElse(null);
    }

    /** The country whose season calendar {@code competition} follows (null: the career's). */
    private static String countryOf(String competition) {
        return EraRules.competitionScope(competition)[0];
    }

    /**
     * The deadline of the season holding {@code day} in {@code competition}, or null when the competition has none
     * on that day (every competition before its event).
     */
    public static LocalDate deadline(String competition, LocalDate day) {
        MonthDay md = monthDay(competition, day);
        if (md == null) {
            return null;
        }
        String country = countryOf(competition);
        int season = ContractCalendar.seasonOf(country, day);
        LocalDate start = ContractCalendar.nextSeasonStart(country, season - 1).toLocalDate();
        LocalDate end = ContractCalendar.seasonEnd(country, season).toLocalDate();
        LocalDate at = md.atYear(season);
        return !at.isBefore(start) && !at.isAfter(end) ? at : md.atYear(season + 1);
    }

    /** The data id of {@code club}'s league, or null (a club in no league). */
    public static String leagueOf(SaveGame game, Club club) {
        if (game == null || club == null) {
            return null;
        }
        return Leagues.dataIdOf(game, Leagues.of(game, club));
    }

    /** The deadline of {@code club}'s league in the season holding {@code day}, or null. */
    public static LocalDate deadlineFor(SaveGame game, Club club, LocalDate day) {
        return deadline(leagueOf(game, club), day);
    }

    /** True when {@code club}'s league deadline of the running season has passed on {@code day} (AI clubs stop buying). */
    public static boolean passed(SaveGame game, Club club, LocalDate day) {
        LocalDate d = deadlineFor(game, club, day);
        return d != null && day.isAfter(d);
    }

    /**
     * The day {@code p} signed for {@code club}: his latest registration with it that is not refused and was a new
     * signing (not an amateur of the squad turning professional); null for a man of the start squad.
     */
    public static LocalDateTime signed(SaveGame game, Club club, Player p) {
        if (game == null || club == null || club.getId() == null || p == null || p.getId() == null
                || game.getRegistrations() == null) {
            return null;
        }
        LocalDateTime last = null;
        for (Registration r : game.getRegistrations()) {
            if (r != null && p.getId().equals(r.getPlayer()) && club.getId().equals(r.getClub())
                    && !Registration.REFUSED.equals(r.getStatus()) && !r.isSettled() && r.getSigned() != null
                    && (last == null || r.getSigned().isAfter(last))) {
                last = r.getSigned();
            }
        }
        return last;
    }

    /**
     * True when {@code p} may not play for {@code club} in {@code competition} on {@code day}: he signed after the
     * competition's deadline of that season.
     */
    public static boolean barred(SaveGame game, Club club, Player p, String competition, LocalDate day) {
        LocalDate d = deadline(competition, day);
        return d != null && signedAfter(game, club, p, competition, d, day);
    }

    private static boolean signedAfter(SaveGame game, Club club, Player p, String competition, LocalDate deadline,
            LocalDate day) {
        LocalDateTime when = signed(game, club, p);
        if (when == null) {
            return false;
        }
        LocalDate signedDay = when.toLocalDate();
        String country = countryOf(competition);
        return signedDay.isAfter(deadline)
                && ContractCalendar.seasonOf(country, signedDay) == ContractCalendar.seasonOf(country, day);
    }

    /** {@link #barred(SaveGame, Club, Player, String, LocalDate)} for {@code match}'s competition and day. */
    public static boolean barred(SaveGame game, Club club, Player p, Match match) {
        LocalDate day = dayOf(match, game);
        return barred(game, club, p, EraRules.competitionOf(game, match), day);
    }

    /** The deadline that bars men from {@code match} (its competition, its season), or null. */
    public static LocalDate deadlineOf(Match match, SaveGame game) {
        return deadline(EraRules.competitionOf(game, match), dayOf(match, game));
    }

    /** The ids of {@code club}'s men barred from {@code match}, in squad order (empty before any deadline). */
    public static Set<Long> barredIds(SaveGame game, Club club, Match match) {
        Set<Long> out = new LinkedHashSet<>();
        if (match == null || club == null || club.getPlayers() == null) {
            return out;
        }
        String competition = EraRules.competitionOf(game, match);
        LocalDate day = dayOf(match, game);
        LocalDate d = deadline(competition, day);
        if (d == null) {
            return out;
        }
        for (Player p : club.getPlayers()) {
            if (p != null && p.getId() != null && signedAfter(game, club, p, competition, d, day)) {
                out.add(p.getId());
            }
        }
        return out;
    }

    /** {@code club}'s fit men who may play {@code match}, in squad order. */
    public static List<Player> eligible(SaveGame game, Club club, Match match) {
        Set<Long> barred = barredIds(game, club, match);
        List<Player> out = new ArrayList<>();
        for (Player p : TeamSheets.available(club)) {
            if (!barred.contains(p.getId())) {
                out.add(p);
            }
        }
        return out;
    }

    /**
     * Kick-off (every club, D31): the men of {@code sheet} barred from {@code match} leave it, their places are
     * filled from the fit men who may play (the committee's fill, no draw), and they leave the bench. Nothing is
     * touched when nobody is barred.
     */
    public static void enforce(TeamSheet sheet, Match match, Club club, SaveGame game) {
        if (sheet == null) {
            return;
        }
        Set<Long> barred = barredIds(game, club, match);
        if (barred.isEmpty()) {
            return;
        }
        boolean cleared = false;
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Long id = sheet.getPlayerId(s);
            if (id != null && barred.contains(id)) {
                sheet.setPlayerId(s, null);
                cleared = true;
            }
        }
        if (cleared) {
            List<Player> fit = new ArrayList<>();
            for (Player p : TeamSheets.available(club)) {
                if (!barred.contains(p.getId())) {
                    fit.add(p);
                }
            }
            TeamSelector.fillEmpty(sheet, fit, null);
        }
        if (sheet.getPenaltyTakerId() != null && barred.contains(sheet.getPenaltyTakerId())) {
            sheet.setPenaltyTakerId(null);
        }
    }

    /** Drops the barred men from {@code sheet}'s bench (after the bench is named). */
    public static void enforceBench(TeamSheet sheet, Match match, Club club, SaveGame game) {
        if (sheet == null || sheet.getBench() == null || sheet.getBench().isEmpty()) {
            return;
        }
        Set<Long> barred = barredIds(game, club, match);
        if (barred.isEmpty()) {
            return;
        }
        List<Long> bench = new ArrayList<>(sheet.getBench());
        if (bench.removeIf(barred::contains)) {
            sheet.setBench(bench);
        }
    }

    /** The why line of a barred man: "Tom Smith signed after the transfer deadline (17 Mar 1966): ..." */
    public static String whyLine(Player p, LocalDate deadline) {
        return LanguageModLoader.format("trf06_barred_why", TeamSheets.nameOf(p),
                deadline != null ? GameFormat.mediumDate(deadline) : "");
    }

    /**
     * The calendar strip of the transfer screens: the deadline of {@code club}'s league this season and the days to
     * it, or that it has passed; null when the league has none (every season before its event).
     */
    public static String stripLine(SaveGame game, Club club, LocalDate day) {
        LocalDate d = day != null ? deadlineFor(game, club, day) : null;
        if (d == null) {
            return null;
        }
        if (day.isAfter(d)) {
            return LanguageModLoader.format("trf06_strip_passed", GameFormat.mediumDate(d));
        }
        long days = ChronoUnit.DAYS.between(day, d);
        return days == 0 ? LanguageModLoader.format("trf06_strip_today", GameFormat.mediumDate(d))
                : LanguageModLoader.format("trf06_strip_ahead", GameFormat.mediumDate(d), days);
    }

    /**
     * POL-05: the year the deadline rule of {@code competition} took effect (the effective year of the era event that
     * last set it as of {@code day}), or null when there is no deadline then.
     */
    public static Integer ruleYear(String competition, LocalDate day) {
        if (monthDay(competition, day) == null) {
            return null;
        }
        EraProfile profile = EraRules.profile();
        List<String> applied = EraRules.at(day, null, competition).appliedEvents();
        for (int i = applied.size() - 1; i >= 0; i--) {
            for (EraProfile.Event e : profile.events()) {
                if (e.id().equals(applied.get(i)) && e.effective() != null) {
                    for (EraProfile.Effect f : e.effects()) {
                        if (PostwarRules.TRANSFER_DEADLINE.equals(f.param())) {
                            return e.effective().getYear();
                        }
                    }
                }
            }
        }
        return null;
    }

    /**
     * POL-05: the deadline of {@code club}'s league in the season holding {@code day}, with the year its rule began,
     * for the calendar and the Fixtures screen; null before the rule exists (no deadline, no line).
     */
    public static Marker marker(SaveGame game, Club club, LocalDate day) {
        String competition = leagueOf(game, club);
        LocalDate d = day != null ? deadline(competition, day) : null;
        if (d == null) {
            return null;
        }
        Integer year = ruleYear(competition, day);
        int since = year != null ? year : d.getYear();
        return new Marker(d, since, whyOf(d, since));
    }

    /** POL-05: a deadline day, the year its rule began and its why line in words. */
    public record Marker(LocalDate date, int sinceYear, String why) {
    }

    /** "Registrations close 17 Mar: the League's deadline (1965)". */
    public static String whyOf(LocalDate deadline, int sinceYear) {
        return LanguageModLoader.format("pol05_why", GameFormat.mediumDate(deadline), sinceYear);
    }

    /** POL-05: the deadline markers of the season holding {@code today} and the next one (none before the rule). */
    public static List<Marker> markers(SaveGame game, Club club, LocalDate today) {
        List<Marker> out = new ArrayList<>();
        if (today == null) {
            return out;
        }
        for (int years = 0; years <= 1; years++) {
            Marker m = marker(game, club, today.plusYears(years));
            if (m != null && out.stream().noneMatch(o -> o.date().equals(m.date()))) {
                out.add(m);
            }
        }
        return out;
    }

    private static LocalDate dayOf(Match match, SaveGame game) {
        LocalDateTime when = match != null && match.getMatchDateTime() != null ? match.getMatchDateTime()
                : game != null ? game.getGameDate() : null;
        return when != null ? when.toLocalDate() : null;
    }
}
