package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.era.PostwarRules;
import com.rndmodgames.futtoboru.engine.team.TeamSelector;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-12 (D73, TRANSFERS_ABROAD 2.1, 2.2 and 5.4): the foreign rules of the team sheet, read for a club's match.
 * <ul>
 * <li><b>Residency:</b> under {@code RESIDENCY(n)} (England 1931-78) a foreign man on the books plays only once he has
 * lived {@code n} years in the country ({@link Residency}).</li>
 * <li><b>Foreigners per sheet:</b> the era parameter {@code league.foreignOnField} of the match's competition (0 = no
 * limit), else the club's market row {@code foreignOnField} (Italy and Spain, placeholders): at most that many
 * foreigners in the eleven. A closed market (Italy from 1966, Spain 1962-73) registers no new men; those already on
 * the books stay and play within the limit.</li>
 * </ul>
 * Who is foreign is the body's own count ({@code foreignCounts}: citizen, oriundo, colonial, home-nations); a man whose
 * nationality is not known counts as the club's own. A country with no market row on the day, a friendly (no
 * competition) and every season before a rule read nothing, so domestic and pre-rule play is unchanged. Every club
 * alike (D31): the sheet frozen at kick-off drops a man the rules refuse and fills his place, as the transfer
 * deadline does; the player's editor refuses him with the why line.
 */
public final class ForeignSheet {

    static final String KEY = "trf12_";

    private ForeignSheet() {
    }

    // ------------------------------------------------------------------------------------------------ who

    /** @return the market row of the club's country on {@code day}, or null (no foreign rule at all) */
    static TransferMarkets.Market market(Club club, LocalDate day) {
        return club == null || day == null ? null
                : TransferMarkets.of(TransferMarkets.all(), ContractCalendar.countryOf(club), day);
    }

    /** @return true when {@code club}'s body counts the man as a foreigner on {@code day} (false with no market row) */
    public static boolean foreigner(Player p, Club club, LocalDate day) {
        return foreigner(p, club, market(club, day));
    }

    static boolean foreigner(Player p, Club club, TransferMarkets.Market m) {
        if (p == null || m == null) {
            return false;
        }
        String country = ContractCalendar.countryOf(club);
        List<String> counts = m.foreignCounts() == null || m.foreignCounts().isEmpty() ? List.of("citizen")
                : m.foreignCounts();
        return !TransferGates.ownMan(p, country, counts, country);
    }

    /** @return true when a residency rule keeps the man off the sheet on {@code day} (his years not yet run) */
    public static boolean residencyBarred(Player p, Club club, LocalDate day) {
        TransferMarkets.Market m = market(club, day);
        if (m == null || !"RESIDENCY".equals(m.foreignImport()) || !foreigner(p, club, m)) {
            return false;
        }
        int n = m.foreignYears() != null ? m.foreignYears() : 0;
        return !Residency.served(p, club, ContractCalendar.countryOf(club), n, day);
    }

    /** @return the most foreigners {@code club} may field in {@code match}, 0 for no limit */
    public static int limit(SaveGame game, Club club, Match match) {
        String competition = match != null ? EraRules.competitionOf(game, match) : null;
        return limit(club, dayOf(match, game), competition);
    }

    /**
     * FIX-QUOTA: the most foreigners {@code club} may field on {@code day} in {@code competition} (a data id; null: a
     * friendly, no competition rule reaches it), 0 for no limit. The instant result's substitutions read it here.
     */
    public static int limit(Club club, LocalDate day, String competition) {
        if (competition == null || day == null) {
            return 0;
        }
        int era = PostwarRules.foreignOnField(EraRules.at(day, null, competition));
        if (era > 0) {
            return era;
        }
        TransferMarkets.Market m = market(club, day);
        return m != null && m.foreignOnField() != null ? Math.max(0, m.foreignOnField()) : 0;
    }

    /** FIX-QUOTA: who {@code club}'s body counts as a foreigner on {@code day} (nobody with no market row). */
    public static java.util.function.Predicate<Player> foreignerTest(Club club, LocalDate day) {
        TransferMarkets.Market m = market(club, day);
        return m == null ? p -> false : p -> foreigner(p, club, m);
    }

    /**
     * FIX-QUOTA: the editor's Auto-pick and Best (the player's club) fill within the rules of {@code match}: the men
     * a residency rule keeps out leave and the foreigners beyond the limit give way to home men, as at kick-off.
     * Nothing changes with no match or no rule.
     */
    public static void fitWithin(TeamSheet sheet, Club club, SaveGame game, Match match) {
        if (match != null) {
            enforce(sheet, match, club, game);
        }
    }

    // ------------------------------------------------------------------------------------------------ the sheet

    /** The ids of {@code club}'s men a residency rule keeps out of {@code match}, in squad order. */
    public static Set<Long> barredIds(SaveGame game, Club club, Match match) {
        Set<Long> out = new LinkedHashSet<>();
        LocalDate day = dayOf(match, game);
        if (club == null || club.getPlayers() == null || day == null) {
            return out;
        }
        TransferMarkets.Market m = market(club, day);
        if (m == null || !"RESIDENCY".equals(m.foreignImport())) {
            return out;
        }
        for (Player p : club.getPlayers()) {
            if (p != null && p.getId() != null && residencyBarred(p, club, day)) {
                out.add(p.getId());
            }
        }
        return out;
    }

    /**
     * @return the places of {@code sheet} holding a foreigner beyond the limit for {@code match}, in place order (the
     *         first foreigners named keep their places); empty with no limit
     */
    public static List<Integer> overQuota(TeamSheet sheet, Club club, SaveGame game, Match match) {
        List<Integer> out = new ArrayList<>();
        int limit = sheet != null ? limit(game, club, match) : 0;
        if (limit <= 0) {
            return out;
        }
        LocalDate day = dayOf(match, game);
        TransferMarkets.Market m = market(club, day);
        Map<Long, Player> squad = TeamSheets.squadById(club);
        int held = 0;
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Long id = sheet.getPlayerId(s);
            Player p = id != null ? squad.get(id) : null;
            if (p != null && foreigner(p, club, m)) {
                held++;
                if (held > limit) {
                    out.add(s);
                }
            }
        }
        return out;
    }

    /** @return the number of foreigners in {@code sheet}'s eleven, leaving out place {@code skip} (-1: none) */
    static int foreignersOn(TeamSheet sheet, Club club, TransferMarkets.Market m, int skip) {
        Map<Long, Player> squad = TeamSheets.squadById(club);
        int n = 0;
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Long id = s == skip ? null : sheet.getPlayerId(s);
            Player p = id != null ? squad.get(id) : null;
            if (p != null && foreigner(p, club, m)) {
                n++;
            }
        }
        return n;
    }

    /**
     * The editor's check (the player's club): may {@code p} take place {@code slot} of {@code sheet} for
     * {@code match}?
     *
     * @return null when he may, else the why line naming the rule and the body
     */
    public static String refusal(TeamSheet sheet, Club club, SaveGame game, Match match, int slot, Player p) {
        LocalDate day = dayOf(match, game);
        if (p == null || day == null) {
            return null;
        }
        if (residencyBarred(p, club, day)) {
            return residencyLine(p, club, day);
        }
        int limit = limit(game, club, match);
        if (limit > 0) {
            TransferMarkets.Market m = market(club, day);
            if (foreigner(p, club, m) && foreignersOn(sheet, club, m, slot) >= limit) {
                return quotaLine(p, club, day, limit);
            }
        }
        return null;
    }

    /** The why line of a man on the sheet the foreign rules keep out of {@code match} (residency first). */
    public static String whyLine(Player p, Club club, SaveGame game, Match match) {
        LocalDate day = dayOf(match, game);
        return residencyBarred(p, club, day) ? residencyLine(p, club, day)
                : quotaLine(p, club, day, limit(game, club, match));
    }

    static String residencyLine(Player p, Club club, LocalDate day) {
        TransferMarkets.Market m = market(club, day);
        int n = m != null && m.foreignYears() != null ? m.foreignYears() : 0;
        int lived = Math.min(n, Residency.years(p, club, ContractCalendar.countryOf(club), day));
        return LanguageModLoader.format(KEY + "residency_why", TeamSheets.nameOf(p), TransferGates.body(club, day), n,
                lived);
    }

    static String quotaLine(Player p, Club club, LocalDate day, int limit) {
        return LanguageModLoader.format(KEY + "quota_why", TeamSheets.nameOf(p), TransferGates.body(club, day), limit);
    }

    // ------------------------------------------------------------------------------------------------ kick-off

    /**
     * Kick-off (every club, D31): the men a residency rule keeps out leave {@code sheet}, then the foreigners beyond
     * the limit (the last named first); their places are filled from the fit men who may play, never past the limit.
     * Nothing is touched when no rule bites.
     */
    public static void enforce(TeamSheet sheet, Match match, Club club, SaveGame game) {
        if (sheet == null || club == null) {
            return;
        }
        Set<Long> barred = barredIds(game, club, match);
        List<Integer> over = overQuota(sheet, club, game, match);
        if (barred.isEmpty() && over.isEmpty()) {
            return;
        }
        boolean cleared = false;
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Long id = sheet.getPlayerId(s);
            if (id != null && (barred.contains(id) || over.contains(s))) {
                sheet.setPlayerId(s, null);
                cleared = true;
            }
        }
        if (cleared) {
            LocalDate day = dayOf(match, game);
            TransferMarkets.Market m = market(club, day);
            int limit = limit(game, club, match);
            Set<Long> deadline = TransferDeadline.barredIds(game, club, match);
            boolean room = limit <= 0 || foreignersOn(sheet, club, m, -1) < limit;
            List<Player> fit = new ArrayList<>();
            for (Player p : TeamSheets.available(club)) {
                if (!barred.contains(p.getId()) && !deadline.contains(p.getId()) && !sheet.isSelected(p.getId())
                        && (room || !foreigner(p, club, m))) {
                    fit.add(p);
                }
            }
            TeamSelector.fillEmpty(sheet, fit, null);
            // the fill may have named more foreigners than the room left: they go, home men fill behind them
            List<Integer> again = overQuota(sheet, club, game, match);
            if (!again.isEmpty()) {
                for (int s : again) {
                    sheet.setPlayerId(s, null);
                }
                fit.removeIf(p -> foreigner(p, club, m) || sheet.isSelected(p.getId()));
                TeamSelector.fillEmpty(sheet, fit, null);
            }
        }
        if (sheet.getPenaltyTakerId() != null && !sheet.isSelected(sheet.getPenaltyTakerId())) {
            sheet.setPenaltyTakerId(null);
        }
    }

    /** Drops the men a residency rule keeps out from {@code sheet}'s bench (after the bench is named). */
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

    private static LocalDate dayOf(Match match, SaveGame game) {
        LocalDateTime when = match != null && match.getMatchDateTime() != null ? match.getMatchDateTime()
                : game != null ? game.getGameDate() : null;
        return when != null ? when.toLocalDate() : null;
    }
}
