package com.rndmodgames.futtoboru.engine.temporal;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ExhibitionPlan;
import com.rndmodgames.futtoboru.data.FriendlyTerms;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.temporal.ExhibitionKinds.Kind;
import com.rndmodgames.futtoboru.engine.temporal.ExhibitionKinds.Rules;
import com.rndmodgames.futtoboru.match.ecs.view.AtmosphereEra;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * E-05 (MATCH_ERA_ATMOSPHERE.md 3.3, 3.4): the game layer of the lamp-lit exhibition night. The same gates serve the
 * player's arrange form and the AI clubs (D31): the era gate ({@code pitch-lamps} for an exhibition), the lamp kinds
 * in range, month and weekday, notice, one a season per club, the league-wide cap, the host's purse. A refused night
 * never reaches a match: only {@link ExhibitionPlan#abandonAtMinute()} does, and that is fixed here at acceptance.
 */
public final class ExhibitionArranger {

    /** Why an exhibition cannot be offered ({@code key} is the bundle text of the arrange form). */
    public enum Refusal {
        NONE(null),
        NOT_OFFERED("exhibition_error_not_offered"),
        NOT_HOST("exhibition_error_host"),
        WRONG_DAY("exhibition_error_day"),
        SHORT_NOTICE("exhibition_error_notice"),
        HAS_ONE("exhibition_error_has_one"),
        LEAGUE_CAP("exhibition_error_cap"),
        NO_MONEY("exhibition_error_money");

        public final String key;

        Refusal(String key) {
            this.key = key;
        }
    }

    /** Pence in a shilling. */
    private static final int PENCE_A_SHILLING = 12;

    private ExhibitionArranger() {
    }

    /** The season an exhibition on {@code day} belongs to. */
    static int seasonOf(LocalDate day) {
        return ContractCalendar.seasonOf(day);
    }

    /** The hire fee of {@code kind} in pounds. */
    public static BigDecimal hirePounds(Kind kind) {
        return BigDecimal.valueOf(kind.hireShillings()).divide(BigDecimal.valueOf(20), 2,
                java.math.RoundingMode.HALF_UP);
    }

    /** Distinct exhibition fixtures (proposed, scheduled or played) of {@code season}, by match id. */
    static int count(SaveGame g, int season, Long hostId) {
        Set<Long> seen = new HashSet<>();
        for (Club c : g.getAllClubs()) {
            if (c == null) {
                continue;
            }
            for (var list : java.util.List.of(nz(c.getProposedMatches()), nz(c.getScheduledMatches()),
                    nz(c.getPlayedMatches()))) {
                for (Match m : list) {
                    if (m != null && m.getExhibition() != null && m.getMatchDateTime() != null
                            && seasonOf(m.getMatchDateTime().toLocalDate()) == season
                            && (hostId == null || hostId.equals(m.getHomeClubId()))) {
                        seen.add(m.getId()); // one fixture sits in several lists: counted once by id
                    }
                }
            }
        }
        return seen.size();
    }

    private static java.util.List<Match> nz(java.util.List<Match> l) {
        return l == null ? java.util.List.of() : l;
    }

    /**
     * May {@code host} stage {@code kind} at home on {@code date}? Checks in the order of 3.4: the era gate and the
     * kinds in range, the month and weekday, notice, the club's one a season, the league-wide cap, the purse (no
     * overdraft shortcut: the balance must cover the hire).
     */
    /** D80 DC-03a2: the country whose era rows say whether the pitch lamps are lit: the host club's, else the game's home */
    static String lampsCountry(SaveGame g, Club host) {
        String country = com.rndmodgames.futtoboru.engine.country.CountryContext.of(host);
        return country != null ? country : com.rndmodgames.futtoboru.engine.country.CountryContext.home(g);
    }

    public static Refusal check(SaveGame g, GameData data, Club host, Club visitor, LocalDate date, Kind kind,
            boolean hostAtHome) {
        ExhibitionKinds ex = data.exhibitions();
        Rules rules = ex.rules();
        if (rules == null || kind == null || date == null || host == null) {
            return Refusal.NOT_OFFERED;
        }
        if (!hostAtHome) {
            return Refusal.NOT_HOST;
        }
        AtmosphereEra era = data.atmosphere();
        if (!era.allow("pitch-lamps", date, lampsCountry(g, host), Set.of("friendly", "exhibition")).allowed()
                || ex.availableOn(date).stream().noneMatch(k -> k.id().equals(kind.id()))) {
            return Refusal.NOT_OFFERED;
        }
        if (!ex.dateFits(date)) {
            return Refusal.WRONG_DAY;
        }
        LocalDate today = g.getGameDate().toLocalDate();
        if (!ex.noticeEnough(today, date)) {
            return Refusal.SHORT_NOTICE;
        }
        int season = seasonOf(date);
        if (count(g, season, host.getId()) >= rules.perClubPerSeason()) {
            return Refusal.HAS_ONE;
        }
        if (count(g, season, null) >= rules.leaguePerSeason()) {
            return Refusal.LEAGUE_CAP;
        }
        BigDecimal balance = com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(host);
        if (balance.compareTo(hirePounds(kind)) < 0) {
            return Refusal.NO_MONEY;
        }
        return Refusal.NONE;
    }

    /**
     * Turns a just-written friendly offer into an exhibition: the evening kick-off, the lamp plan (no failure yet:
     * it is drawn when the offer is accepted) and the visitors' guarantee x {@code guaranteeMultiplier}.
     */
    public static void attach(Match match, Kind kind, Rules rules) {
        LocalDate day = match.getMatchDateTime().toLocalDate();
        match.setMatchDateTime(day.atTime(rules.kickOffHour(), rules.kickOffMinute()));
        match.setKickOffHour(rules.kickOffHour());
        match.setExhibition(new ExhibitionPlan(kind.id(), kind.lampCount(), kind.hireShillings()));
        match.setOccasion(Occasions.GALA); // E-06: an exhibition night is a gala evening
        FriendlyTerms t = match.getFriendlyTerms();
        if (t != null) {
            match.setFriendlyTerms(new FriendlyTerms(
                    (int) Math.round(t.getGuaranteeShillings() * rules.guaranteeMultiplier()), t.getSharePercent()));
        }
    }

    /** The stream root of a game: its own seed, so a late settle (no app at hand) still draws the same night. */
    static RandomSource rootOf(SaveGame g) {
        return RandomSource.seeded(g.getSeed() != null ? g.getSeed() : 0L);
    }

    /** S9: an AI club's exhibition: the evening and the lamp kind it hires. */
    public record AiNight(LocalDate date, Kind kind) {
    }

    /**
     * S9 (D31): does {@code host}, about to fix a home friendly near {@code day}, hold it under lamps instead? The roll
     * is {@code rules.aiChance()} on {@code fork("exhibition:<club>:<day>")}, so no other stream moves and a friendly
     * that never rolls a night is the same as before. A success needs the same gates as the player's ({@link #check}:
     * era, kinds in range, month and weekday, notice, one a season, the league cap, the purse): the evening is the first
     * Monday to Thursday after {@code day} on which both clubs are free and the gates pass.
     *
     * @return the evening and kind, or null for an ordinary friendly
     */
    public static AiNight aiRoll(SaveGame g, GameData data, RandomSource root, Club host, Club visitor,
            LocalDate day) {
        Rules rules = data.exhibitions().rules();
        if (rules == null || host == null || host.getId() == null || visitor == null || day == null
                || data.exhibitions().availableOn(day).isEmpty()) {
            return null;
        }
        RandomSource r = root.fork("exhibition:" + host.getId() + ":" + day);
        if (r.nextDouble() >= rules.aiChance()) {
            return null;
        }
        List<Kind> kinds = data.exhibitions().availableOn(day);
        Kind kind = kinds.get(r.nextInt(kinds.size()));
        for (int i = 1; i <= 7; i++) {
            LocalDate evening = day.plusDays(i);
            if (check(g, data, host, visitor, evening, kind, true) == Refusal.NONE
                    && !FriendlyArranger.hasMatchOn(host, evening, null)
                    && !FriendlyArranger.hasMatchOn(visitor, evening, null)) {
                return new AiNight(evening, kind);
            }
        }
        return null;
    }

    /**
     * An exhibition offer was accepted: draws the lamp failure ({@link ExhibitionPlans#draw}, a fork), and books the
     * deposit (the hire x {@code depositShare}) off the host's balance. The other half is paid on the day.
     * Does nothing for a match without a plan, or one already drawn.
     */
    public static void onAccepted(SaveGame g, GameData data, Match match) {
        ExhibitionPlan plan = match.getExhibition();
        ExhibitionKinds ex = data.exhibitions();
        if (plan == null || plan.getDepositPaidShillings() > 0 || ex.rules() == null) {
            return;
        }
        Kind kind = ex.kind(plan.getKindId());
        if (kind == null) {
            return;
        }
        ExhibitionPlan drawn = ExhibitionPlans.draw(rootOf(g), match, kind, ex.rules());
        plan.setFailure(drawn.getFailure(), drawn.getFailureMinute(), drawn.getFailureLamps());
        int deposit = (int) Math.round(plan.getHireShillings() * ex.rules().depositShare());
        plan.setDepositPaidShillings(deposit);
        Club host = g.getClubById(match.getHomeClubId());
        LocalDateTime now = g.getGameDate();
        if (host != null && deposit > 0) {
            Shortlists.book(host, deposit * PENCE_A_SHILLING, now);
        }
        Log.info(Log.ENGINE_SCHEDULING, "ExhibitionArranger", "Exhibition " + match.getId() + " accepted: "
                + plan.getKindId() + ", failure " + plan.getFailure() + ", deposit " + deposit + "s");
    }
}
